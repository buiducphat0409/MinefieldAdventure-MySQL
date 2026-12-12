package com.minefield.database;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;

/** Baseline V001 với nhật ký cho từng DDL và khóa do chính connection giữ. */
public final class MySqlMigration {
    private static final String ROOT = "/database/mysql/";
    private static final int VERSION = 1;
    private static final Pattern TRIGGER = Pattern.compile(
            "CREATE TRIGGER (\\w+) (BEFORE|AFTER) (UPDATE|DELETE|INSERT) ON (\\w+) FOR EACH ROW\\s+(.+);",
            Pattern.DOTALL);
    private static final Set<String> CATALOG = Set.of("game_modes", "difficulty_levels", "items",
            "shop_items", "achievements", "missions", "adventure_worlds", "adventure_levels");

    private final MySqlConnectionFactory factory;
    private final AfterDdl afterDdl;

    @FunctionalInterface
    interface AfterDdl {
        void run(String name) throws SQLException;
    }

    public MySqlMigration(MySqlConnectionFactory factory) {
        this(factory, name -> {});
    }

    MySqlMigration(MySqlConnectionFactory factory, AfterDdl afterDdl) {
        this.factory = factory;
        this.afterDdl = afterDdl;
    }

    private record Step(String name, String type, List<String> statements) {}
    private record Entry(String description, String checksum, String state) {}

    /** Khóa và kiểm lại toàn bộ cấu trúc trước khi trả thành công. */
    public void initialize() throws IOException, SQLException {
        if (factory.deploymentProfile()) throw problem("Migration requires the operator profile");
        run(true);
    }

    /** Xác minh schema đã chuẩn bị để khởi động desktop, chỉ đọc nhật ký và cấu trúc. */
    public void verifyReady() throws IOException, SQLException {
        run(false);
    }

    private void run(boolean migrate) throws IOException, SQLException {
        try (var c = factory.open(); var lock = acquire(c, factory.schema())) {
            runLocked(c, migrate);
        }
    }

    void verifyReadyLocked(Connection c) throws IOException, SQLException {
        runLocked(c, false);
    }

    private void runLocked(Connection c, boolean migrate) throws IOException, SQLException {
        var historyDdl = resource("history.sql");
        var baseline = resource("V001__baseline.sql");
        var catalog = resource("V001__catalog.sql");
        var triggers = resource("V001__triggers.sql");
        var definitionText = resource("V001__definitions.properties");
        var checksum = checksum(historyDdl, baseline, catalog, triggers, definitionText);
        var definitions = new Properties();
        try (var reader = new java.io.StringReader(definitionText)) { definitions.load(reader); }

        var steps = steps(baseline, catalog, triggers);


        {
            if (!factory.schema().equals(c.getCatalog())) throw problem("Unexpected JDBC catalog");
            if (factory.deploymentProfile()) {
                try (var sql = c.createStatement(); var row = sql.executeQuery("SELECT CURRENT_USER()")) {
                    if (!row.next() || !factory.deploymentIdentity().equals(row.getString(1)))
                        throw problem("Unexpected account identity");
                }
            }
            var objects = objects(c);
            var known = new HashSet<String>(Set.of("schema_history"));
            for (Step step : steps) known.addAll(objectSteps(step).stream().map(Step::name).toList());
            if (!known.containsAll(objects)) throw problem("Schema contains unmanaged objects");
            if (!objects.contains("schema_history")) {
                if (!migrate) throw problem("Schema is not ready. Run MySqlFoundation migrate.");
                if (!objects.isEmpty()) throw problem("Schema has objects without migration history");
                execute(c, historyDdl);
            }
            verifyDefinition(c, "schema_history", definitions);
            try (var csql = c.createStatement(); var rows = csql.executeQuery(
                    "SELECT version,step,description,checksum,state FROM schema_history ORDER BY version,step")) {
                int index = 0;
                var entries = new HashMap<Integer, Entry>();
                boolean pending = false;
                while (rows.next()) {
                    int step = rows.getInt("step");
                    if (rows.getInt("version") != VERSION || step != ++index || step > steps.size() || pending)
                        throw problem("Unsupported migration version or journal sequence");
                    var entry = new Entry(rows.getString("description"), rows.getString("checksum"), rows.getString("state"));
                    if (!steps.get(step - 1).name.equals(entry.description) || !checksum.equals(entry.checksum))
                        throw problem("Migration checksum or description changed at step " + step);
                    pending = "STARTED".equals(entry.state);
                    entries.put(step, entry);
                }
                // Kiểm tra toàn bộ journal trước DDL, kể cả object xuất hiện ngoài bước STARTED.
                for (int i = 0; i < steps.size(); i++) {
                    var step = steps.get(i);
                    var entry = entries.get(i + 1);
                    for (Step object : objectSteps(step)) {
                        if (objects.contains(object.name)) {
                            if (entry == null) throw problem("Object without matching checkpoint: " + object.name);
                            verify(c, object, definitions);
                        } else if (entry != null && "DONE".equals(entry.state)) {
                            throw problem("Missing object from completed checkpoint: " + object.name);
                        }
                    }
                }
                if (migrate) apply(c, steps, objects, entries, checksum, definitions);
                else if (pending || entries.size()!=steps.size())
                    throw problem("Schema is not ready. Run MySqlFoundation migrate.");
            }
        }
    }

    static String checksum() throws IOException {
        return checksum(resource("history.sql"), resource("V001__baseline.sql"), resource("V001__catalog.sql"),
                resource("V001__triggers.sql"), resource("V001__definitions.properties"));
    }

    private static String checksum(String... resources) {
        return sha(String.join(String.valueOf((char) 0), resources));
    }

    static List<String> checkpoints() throws IOException {
        return steps(resource("V001__baseline.sql"), resource("V001__catalog.sql"), resource("V001__triggers.sql"))
                .stream().map(Step::name).toList();
    }

    private static List<Step> steps(String baseline, String catalog, String triggers) {
        var steps = new ArrayList<Step>();
        for (String ddl : statements(baseline)) {
            boolean view = ddl.startsWith("CREATE SQL SECURITY INVOKER VIEW ");
            steps.add(new Step(ddl.split("\\s+")[view ? 5 : 2], view ? "VIEW" : "TABLE", List.of(ddl)));
        }
        steps.add(new Step("catalog", "DATA", statements(catalog)));
        steps.add(new Step("triggers", "TRIGGERS", statements(triggers)));
        return steps;
    }

    private void apply(Connection c, List<Step> steps, Set<String> objects, Map<Integer, Entry> entries,
                       String checksum, Properties definitions) throws SQLException {
        for (int i = 0; i < steps.size(); i++) {
            var step = steps.get(i);
            int ordinal = i + 1;
            var entry = entries.get(ordinal);
            if (entry != null && "DONE".equals(entry.state)) continue;
            if (entry == null) {
                try (var q = c.prepareStatement("""
                        INSERT INTO schema_history(version,step,description,checksum,state)
                        VALUES(?,?,?,?,'STARTED')
                        """)) {
                    q.setInt(1, VERSION);
                    q.setInt(2, ordinal);
                    q.setString(3, step.name);
                    q.setString(4, checksum);
                    q.executeUpdate();
                }
            }
            if (step.type.equals("DATA")) {
                seed(c, step, ordinal);
            } else {
                for (Step object : objectSteps(step)) {
                    if (!objects.contains(object.name)) {
                        try {
                            execute(c, object.statements.get(0));
                        } catch (SQLException e) {
                            if (e.getErrorCode() == 1419 && object.type.equals("TRIGGER"))
                                throw new SQLException("Trigger " + object.name
                                        + " requires an operator with permission to install triggers under binary logging",
                                        e.getSQLState(), e.getErrorCode());
                            throw e;
                        }
                        afterDdl.run(object.name);
                    }
                    verify(c, object, definitions);
                }
                done(c, ordinal);
            }
        }
    }

    private static List<Step> objectSteps(Step step) {
        return switch (step.type) {
            case "DATA" -> List.of();
            case "TRIGGERS" -> step.statements.stream()
                    .map(ddl -> new Step(ddl.split("\\s+")[2], "TRIGGER", List.of(ddl))).toList();
            default -> List.of(step);
        };
    }

    private static void seed(Connection c, Step step, int ordinal) throws SQLException {
        c.setAutoCommit(false);
        try {
            for (String table : CATALOG) {
                try (var sql = c.createStatement(); var rows = sql.executeQuery("SELECT 1 FROM " + table + " LIMIT 1")) {
                    if (rows.next()) throw problem("Unjournaled catalog data in " + table);
                }
            }
            for (String insert : step.statements) execute(c, insert);
            done(c, ordinal);
            c.commit();
        } catch (SQLException | RuntimeException e) {
            try { c.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
            throw e;
        }
        c.setAutoCommit(true);
    }

    private static void done(Connection c, int step) throws SQLException {
        try (var sql = c.prepareStatement("""
                UPDATE schema_history SET state='DONE', applied_at=CURRENT_TIMESTAMP(6)
                WHERE version=? AND step=? AND state='STARTED'
                """)) {
            sql.setInt(1, VERSION);
            sql.setInt(2, step);
            if (sql.executeUpdate() != 1) throw problem("Could not finish checkpoint " + step);
        }
    }

    private String triggerMetadata() {
        if (!factory.deploymentProfile()) return "information_schema.triggers";
        return factory.releaseProfile() ? "minefield_adventure_deploy.release_v001_triggers"
                : "minefield_adventure_deploy.v001_triggers";
    }

    private Set<String> objects(Connection c) throws SQLException {
        String inventory = factory.deploymentProfile() ?
                "SELECT object_name FROM minefield_adventure_deploy.%s WHERE object_schema=DATABASE()"
                        .formatted(factory.releaseProfile() ? "release_v001_objects" : "v001_objects") : """
                SELECT table_name FROM information_schema.tables WHERE table_schema=DATABASE()
                UNION ALL
                SELECT trigger_name FROM information_schema.triggers WHERE trigger_schema=DATABASE()
                UNION ALL
                SELECT routine_name FROM information_schema.routines WHERE routine_schema=DATABASE()
                UNION ALL
                SELECT event_name FROM information_schema.events WHERE event_schema=DATABASE()
                """;
        try (var sql = c.createStatement(); var rows = sql.executeQuery(inventory)) {
            var found = new HashSet<String>();
            while (rows.next()) {
                if (!found.add(rows.getString(1))) throw problem("Ambiguous schema object");
            }
            return found;
        }
    }

    private void verify(Connection c, Step step, Properties definitions) throws SQLException {
        if (!step.type.equals("TRIGGER")) {
            verifyDefinition(c, step.name, definitions);
            return;
        }
        var expected = TRIGGER.matcher(step.statements.get(0));
        if (!expected.matches()) throw problem("Invalid trigger resource " + step.name);
        try (var sql = c.prepareStatement("""
                SELECT action_timing,event_manipulation,event_object_table,action_statement,definer
                FROM %s WHERE trigger_schema=DATABASE() AND trigger_name=?
                """.formatted(triggerMetadata()))) {
            sql.setString(1, step.name);
            try (var rows = sql.executeQuery()) {
                if (!rows.next() || !expected.group(2).equals(rows.getString(1))
                        || !expected.group(3).equals(rows.getString(2)) || !expected.group(4).equals(rows.getString(3))
                        || !compact(expected.group(5)).equals(compact(rows.getString(4)))
                        || !acceptedTriggerDefiner(rows.getString(5)))
                    throw problem("Trigger definition mismatch: " + step.name);
            }
        }
    }

    private boolean acceptedTriggerDefiner(String user) {
        return factory.deploymentProfile() ? "minefield_dev@127.0.0.1".equals(user) : !user.startsWith("root@");
    }

    private static String compact(String sql) { return sql.replaceAll("\\s+", " ").strip(); }

    private static void verifyDefinition(Connection c, String name, Properties definitions) throws SQLException {
        try (var sql = c.createStatement(); var rows = sql.executeQuery("SHOW CREATE TABLE " + name)) {
            if (!rows.next()) throw problem("Missing definition for " + name);
            String value = canonicalDefinition(rows.getString(2), c.getCatalog());
            if (!sha(value).equals(definitions.getProperty(name)))
                throw problem("Schema definition differs from V001: " + name);
        }
    }

    static String canonicalDefinition(String source, String schema) {
        String value = source.replaceAll(" AUTO_INCREMENT=\\d+", "")
                .replaceFirst("DEFINER=`[^`]*`@`[^`]*` ", "")
                .replace("`" + schema + "`.", "");
        // SHOW CREATE xuất index theo thứ tự tạo. Cấu trúc và thứ tự cột trong mỗi index vẫn được kiểm.
        var lines = value.split("\\n", -1);
        var indexes = java.util.Arrays.stream(lines)
                .filter(line -> line.startsWith("  KEY ") || line.startsWith("  UNIQUE KEY "))
                .map(line -> line.endsWith(",") ? line.substring(0, line.length() - 1) : line)
                .sorted().toList();
        int next = 0;
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].startsWith("  KEY ") || lines[i].startsWith("  UNIQUE KEY ")) {
                lines[i] = indexes.get(next++) + (lines[i].endsWith(",") ? "," : "");
            }
        }
        return String.join("\n", lines);
    }

    static Lock acquire(Connection c, String schema) throws SQLException {
        String name = "minefield:migration:" + sha(schema).substring(0, 40);
        if (!lockResult(c, "SELECT GET_LOCK(?, 10)", name))
            throw problem("Could not acquire migration lock within 10 seconds");
        return new Lock(c, name);
    }

    record Lock(Connection connection, String name) implements AutoCloseable {
        @Override
        public void close() throws SQLException {
            if (!connection.isClosed() && !lockResult(connection, "SELECT RELEASE_LOCK(?)", name))
                throw problem("Migration lock ownership lost");
        }
    }

    private static boolean lockResult(Connection c, String query, String name) throws SQLException {
        try (var sql = c.prepareStatement(query)) {
            sql.setString(1, name);
            try (var rows = sql.executeQuery()) { return rows.next() && rows.getInt(1) == 1; }
        }
    }

    private static void execute(Connection c, String sql) throws SQLException {
        try (var statement = c.createStatement()) { statement.execute(sql); }
    }

    private static SQLException problem(String message) { return new SQLException("MySQL V001: " + message); }

    private static String sha(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static List<String> statements(String script) {
        return Pattern.compile("(?m)^-- @next\\h*\\r?$").splitAsStream(script).map(String::strip).toList();
    }

    static String resource(String name) throws IOException {
        try (InputStream input = MySqlMigration.class.getResourceAsStream(ROOT + name)) {
            if (input == null) throw new IOException("Missing MySQL resource: " + name);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
    }
}
