package com.minefield.database;

import static com.minefield.database.MySqlDataMapping.names;
import static com.minefield.database.MySqlDataMapping.quote;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.minefield.database.MySqlDataMapping.Row;
import com.minefield.database.MySqlDataMapping.Table;

/** Đối chiếu hoặc nhập ảnh V010 trong một transaction InnoDB, theo cùng đồ thị khóa ngoại. */
final class MySqlDataMigration {
    enum Mode { DRY_RUN, IMPORT, VALIDATE, STATUS }
    enum State { READY_TO_IMPORT, BLOCKED, MATCHED, IMPORTED, DIFFERENT }

    record Count(String table, int source, int target, int insert, int update, int same, int baselineOnly) {}
    record Result(State state, String sourceHash, String targetHash, String token, List<Count> tables,
                  List<String> issues, List<String> notes) {}
    record Plan(Result result, List<Table> tables, Map<String, Map<List<Object>, Row>> expected,
                Map<String, Map<List<Object>, Row>> actual) {}

    @FunctionalInterface interface Checkpoint {
        void reached(String phase) throws SQLException;
    }

    private final MySqlConnectionFactory factory;
    private final Checkpoint checkpoint;

    MySqlDataMigration(MySqlConnectionFactory factory) { this(factory, phase -> {}); }

    MySqlDataMigration(MySqlConnectionFactory factory, Checkpoint checkpoint) {
        this.factory = factory;
        this.checkpoint = checkpoint;
    }

    Result run(Mode mode, SqliteMigrationSource source, String confirmedSource, String confirmedPlan)
            throws IOException, SQLException {
        boolean write = mode == Mode.IMPORT;
        if (write && !factory.isStaging()) throw new IllegalArgumentException("Import requires a dedicated staging connection");
        if (write && (!source.hash().equalsIgnoreCase(confirmedSource)
                || confirmedPlan == null || !confirmedPlan.matches("[a-f0-9]{64}")))
            throw new IOException("Source hash or Dry Run token does not match the import arguments");
        boolean committing = false;
        try (var c = factory.open(); var lock = MySqlMigration.acquire(c, factory.schema())) {
            c.setReadOnly(!write);
            c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            try (var s = c.createStatement()) {
                s.execute("SET SESSION information_schema_stats_expiry=0");
                if (write) s.execute("SET SESSION innodb_lock_wait_timeout=10");
            }
            c.setAutoCommit(false);
            try {
                new MySqlMigration(factory).verifyReadyLocked(c);
                long packet = checkSession(c);
                var plan = plan(c, source, packet, write);
                var report = plan.result();
                source.verifyUnchanged();
                if (!write || report.state() != State.READY_TO_IMPORT) {
                    if ((mode == Mode.VALIDATE || !factory.isStaging()) && report.state() == State.READY_TO_IMPORT)
                        report = withState(report, State.DIFFERENT);
                    if (report.state() == State.MATCHED) verifySequences(c, plan);
                    c.rollback();
                    return report;
                }
                if (!confirmedPlan.equals(report.token()))
                    throw new IOException("Destination changed after Dry Run. Re-run Dry Run before importing.");
                apply(c, plan, checkpoint);
                var validation = new ArrayList<String>();
                var loaded = MySqlDataMapping.rows(c, plan.tables(), false, true, validation);
                MySqlDataMapping.validate(plan.tables(), loaded, packet, validation);
                if (!validation.isEmpty() || !plan.expected().equals(loaded))
                    throw new SQLException("Read-back verification failed before COMMIT");
                new MySqlMigration(factory).verifyReadyLocked(c);
                verifySequences(c, plan);
                source.verifyUnchanged();
                checkpoint.reached("BEFORE_COMMIT");
                committing = true;
                c.commit();
                checkpoint.reached("AFTER_COMMIT");
                return withState(report, State.IMPORTED);
            } catch (IOException | SQLException | RuntimeException failure) {
                if (!committing) {
                    try { c.rollback(); } catch (SQLException rollback) { failure.addSuppressed(rollback); }
                }
                throw failure;
            }
        } catch (IOException | SQLException | RuntimeException failure) {
            if (committing)
                throw new SQLException("IMPORT_COMMIT_UNKNOWN. Reconnect and run data-status with the same source.",
                        "08007");
            throw failure;
        }
    }

    private static Result withState(Result report, State state) {
        return new Result(state, report.sourceHash(), report.targetHash(), report.token(), report.tables(),
                report.issues(), report.notes());
    }

    static long checkSession(Connection c) throws SQLException {
        try (var s = c.createStatement(); var row = s.executeQuery("""
                SELECT @@foreign_key_checks, @@unique_checks, @@sql_mode, @@max_allowed_packet, @@session.time_zone
                """)) {
            row.next();
            String mode = row.getString(3);
            if (!row.getBoolean(1) || !row.getBoolean(2)
                    || !(mode.contains("STRICT_TRANS_TABLES") || mode.contains("STRICT_ALL_TABLES"))
                    || !"+00:00".equals(row.getString(5)))
                throw new SQLException("Expected enabled FK/unique checks, strict SQL mode and UTC");
            return row.getLong(4);
        }
    }

    private Plan plan(Connection c, SqliteMigrationSource source, long packet, boolean lock)
            throws IOException, SQLException {
        var issues = new ArrayList<String>();
        var notes = new ArrayList<String>();
        if (!factory.isStaging()) notes.add("This catalog is available for read-only comparison.");
        var tables = MySqlDataMapping.read(c);
        var from = MySqlDataMapping.rows(source.connection(), tables, true, false, issues);
        MySqlDataMapping.validate(tables, from, packet, issues);
        if (issues.isEmpty()) MySqlDataMapping.validateJson(c, tables, from, issues);
        var actual = MySqlDataMapping.rows(c, tables, false, lock, issues);
        var baseline = MySqlDataMapping.seeds(tables);
        boolean pristine = actual.equals(baseline);
        var expected = new LinkedHashMap<>(from);
        boolean lazyCampaign = from.get("adventure_worlds").isEmpty() && from.get("adventure_levels").isEmpty();
        if (lazyCampaign) {
            // SQLite chỉ materialize Campaign khi mở Service. Giữ danh mục V001 nguyên thủy đã có.
            expected.put("adventure_worlds", baseline.get("adventure_worlds"));
            expected.put("adventure_levels", baseline.get("adventure_levels"));
            notes.add("SQLite Campaign was uninitialized. Expect 5 V001 worlds and 30 V001 levels as target-only seed.");
        }
        var counts = new ArrayList<Count>();
        boolean matched = actual.equals(expected);
        for (Table table : tables) {
            var incoming = from.get(table.name());
            var wanted = expected.get(table.name());
            var current = actual.get(table.name());
            int same = 0, update = 0, insert = 0;
            for (var entry : wanted.entrySet()) {
                var row = current.get(entry.getKey());
                if (row == null) {
                    insert++;
                } else if (row.equals(entry.getValue())) {
                    same++;
                } else {
                    update++;
                    boolean catalogSeed = MySqlDataMapping.CATALOG.contains(table.name());
                    if (!pristine || !catalogSeed || !sameIdentity(table, row, entry.getValue()))
                        issues.add(table.name() + ": conflicting " + (catalogSeed ? "catalog seed" : "primary key/UUID"));
                }
            }
            if (current.keySet().stream().anyMatch(key -> !wanted.containsKey(key)))
                issues.add(table.name() + ": target has additional keys");
            if (!matched && !pristine) {
                checkUniqueConflicts(table, wanted, current, issues);
                if (same > 0 && !MySqlDataMapping.CATALOG.contains(table.name()))
                    issues.add(table.name() + ": existing business rows in a nonmatching target");
            }
            if (update > 0 && pristine && MySqlDataMapping.CATALOG.contains(table.name()))
                notes.add(table.name() + ": " + update + " pristine V001 seed rows differ from the SQLite catalog");
            counts.add(new Count(table.name(), incoming.size(), current.size(), insert, update, same,
                    wanted.size() - incoming.size()));
        }
        if (!matched && !pristine) issues.add("Target differs from both exact import and pristine V001 seed");
        String digest = MySqlDataMapping.digest(actual);
        String token = MySqlDataMapping.hash("sqlite-v010/mysql-v001/import-v1\n"
                + factory.endpoint() + "\n" + source.hash() + "\n" + digest);
        State state = !issues.isEmpty() ? State.BLOCKED : matched ? State.MATCHED : State.READY_TO_IMPORT;
        return new Plan(new Result(state, source.hash(), digest, token, List.copyOf(counts),
                issues.stream().distinct().toList(), List.copyOf(notes)), tables, expected, actual);
    }

    private static boolean sameIdentity(Table table, Row older, Row incoming) {
        if (!table.name().equals("adventure_levels")) return true;
        return table.key(older, List.of("level_key", "version"))
                .equals(table.key(incoming, List.of("level_key", "version")));
    }

    private static void checkUniqueConflicts(Table table, Map<List<Object>, Row> source,
                                             Map<List<Object>, Row> target, List<String> issues) {
        for (var index : table.indexes().entrySet()) {
            if (index.getKey().equals("PRIMARY")) continue;
            var used = new LinkedHashMap<List<Object>, List<Object>>();
            for (var row : target.entrySet()) {
                var key = table.key(row.getValue(), index.getValue());
                if (!key.contains(null)) used.put(key, row.getKey());
            }
            for (var row : source.entrySet()) {
                var key = table.key(row.getValue(), index.getValue());
                var owner = used.get(key);
                if (owner != null && !owner.equals(row.getKey()))
                    issues.add(table.name() + ": conflict under V001 index " + index.getKey());
            }
        }
    }

    static void apply(Connection c, Plan plan, Checkpoint checkpoint) throws SQLException {
        for (Table table : plan.tables()) {
            var desired = plan.expected().get(table.name());
            var actual = plan.actual().get(table.name());
            if (table.name().equals("adventure_levels")) releaseChangedLevelSlots(c, table, desired, actual);
            var fields = table.writable().stream().map(MySqlDataMapping.Column::name).toList();
            var mutable = fields.stream().filter(name -> !table.primary().contains(name)).toList();
            String insert = "INSERT INTO " + quote(table.name()) + " (" + names(fields) + ") VALUES ("
                    + String.join(",", java.util.Collections.nCopies(fields.size(), "?")) + ")";
            try (var add = c.prepareStatement(insert);
                 var update = mutable.isEmpty() ? null : c.prepareStatement("UPDATE " + quote(table.name())
                         + " SET " + assignments(mutable, ",") + " WHERE " + assignments(table.primary(), " AND "))) {
                int ordinal = 0;
                for (var entry : desired.entrySet()) {
                    ordinal++;
                    var previous = actual.get(entry.getKey());
                    if (entry.getValue().equals(previous)) continue;
                    try {
                        if (previous == null) {
                            bind(add, table, fields, entry.getValue(), 0);
                            if (add.executeUpdate() != 1) throw new SQLException("Unexpected insert count");
                        } else {
                            bind(update, table, mutable, entry.getValue(), 0);
                            bind(update, table, table.primary(), entry.getValue(), mutable.size());
                            if (update.executeUpdate() != 1) throw new SQLException("Unexpected update count");
                        }
                    } catch (SQLException e) {
                        // Connector/J có thể kèm nguyên dữ liệu của khóa hoặc cột trong thông báo lỗi.
                        throw new SQLException("Import rejected in " + table.name() + " row#" + ordinal,
                                e.getSQLState(), e.getErrorCode());
                    }
                }
            }
            checkpoint.reached(table.name());
        }
    }

    private static void releaseChangedLevelSlots(Connection c, Table table, Map<List<Object>, Row> desired,
                                                 Map<List<Object>, Row> actual) throws SQLException {
        try (var q = c.prepareStatement("UPDATE adventure_levels SET active=0,draft=0 WHERE id=?")) {
            for (var entry : actual.entrySet()) {
                if (Objects.equals(entry.getValue(), desired.get(entry.getKey()))) continue;
                bind(q, table, table.primary(), entry.getValue(), 0);
                q.executeUpdate();
            }
        }
    }

    private static String assignments(List<String> names, String separator) {
        return String.join(separator, names.stream().map(name -> quote(name) + "=?").toList());
    }

    private static void bind(PreparedStatement sql, Table table, List<String> fields, Row row, int offset)
            throws SQLException {
        for (int i = 0; i < fields.size(); i++)
            sql.setObject(offset + i + 1, table.get(row, fields.get(i)));
    }

    static void verifySequences(Connection c, Plan plan) throws SQLException {
        try (var q = c.prepareStatement("""
                SELECT AUTO_INCREMENT FROM information_schema.tables
                WHERE table_schema=DATABASE() AND table_name=?
                """)) {
            for (Table table : plan.tables()) {
                for (var field : table.columns()) {
                    if (!field.autoIncrement()) continue;
                    long max = plan.expected().get(table.name()).values().stream()
                            .mapToLong(row -> (long) table.get(row, field.name())).max().orElse(0);
                    q.setString(1, table.name());
                    try (var r = q.executeQuery()) {
                        if (!r.next() || r.getLong(1) <= max)
                            throw new SQLException("AUTO_INCREMENT does not follow imported maximum in " + table.name());
                    }
                }
            }
        }
    }
}
