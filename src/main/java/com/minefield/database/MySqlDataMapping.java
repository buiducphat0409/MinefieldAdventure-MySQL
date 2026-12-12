package com.minefield.database;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/** Ánh xạ theo metadata đích đã xác minh bằng định nghĩa V001. */
final class MySqlDataMapping {
    static final Set<String> CATALOG = Set.of("game_modes", "difficulty_levels", "items", "shop_items",
            "achievements", "missions", "adventure_worlds", "adventure_levels");
    private static final Pattern UUID = Pattern.compile("[0-9a-fA-F]{8}(?:-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}");
    private static final Set<String> EPOCH_COLUMNS = Set.of("progression_at");

    record Column(String name, String type, long chars, long bytes, String charset, boolean nullable,
                  boolean generated, boolean autoIncrement) {}
    record Reference(String table, List<String> columns, List<String> referenced) {}
    record Row(List<Object> values) {
        Row { values = Collections.unmodifiableList(new ArrayList<>(values)); }
    }
    record Table(String name, List<Column> columns, Map<String, List<String>> indexes, List<Reference> references) {
        List<String> primary() { return indexes.get("PRIMARY"); }
        List<Column> writable() { return columns.stream().filter(c -> !c.generated()).toList(); }
        Object get(Row row, String name) {
            for (int i = 0; i < columns.size(); i++)
                if (columns.get(i).name().equals(name)) return row.values().get(i);
            throw new IllegalStateException("Unknown mapped column " + this.name + "." + name);
        }
        List<Object> key(Row row, List<String> names) {
            return names.stream().map(name -> {
                Object value = get(row, name);
                // ascii_general_ci bỏ hoa/thường và khoảng trắng đệm cuối. utf8mb4_0900_bin giữ nguyên.
                if (this.name.equals("users") && name.equals("username") && value instanceof String s)
                    return s.replaceFirst(" +$", "").toLowerCase(Locale.ROOT);
                return value;
            }).toList();
        }
        List<Object> key(Row row) { return key(row, primary()); }
    }

    private MySqlDataMapping() {}

    static List<Table> read(Connection c) throws SQLException {
        var tables = new LinkedHashMap<String, Table>();
        for (String name : SqliteMigrationSource.TABLES)
            tables.put(name, new Table(name, new ArrayList<>(), new LinkedHashMap<>(), new ArrayList<>()));
        try (var s = c.createStatement(); var r = s.executeQuery("""
                SELECT table_name,column_name,data_type,character_maximum_length,character_octet_length,
                       character_set_name,is_nullable,extra
                FROM information_schema.columns WHERE table_schema=DATABASE()
                ORDER BY table_name,ordinal_position
                """)) {
            while (r.next()) {
                Table table = tables.get(r.getString(1));
                if (table != null) {
                    String extra = r.getString(8);
                    table.columns().add(new Column(r.getString(2), r.getString(3), r.getLong(4), r.getLong(5),
                            r.getString(6), "YES".equals(r.getString(7)), extra.contains("VIRTUAL GENERATED"),
                            extra.contains("auto_increment")));
                }
            }
        }
        try (var s = c.createStatement(); var r = s.executeQuery("""
                SELECT table_name,index_name,column_name FROM information_schema.statistics
                WHERE table_schema=DATABASE() AND non_unique=0 ORDER BY table_name,index_name,seq_in_index
                """)) {
            while (r.next()) {
                Table table = tables.get(r.getString(1));
                if (table != null)
                    table.indexes().computeIfAbsent(r.getString(2), ignored -> new ArrayList<>()).add(r.getString(3));
            }
        }
        try (var s = c.createStatement(); var r = s.executeQuery("""
                SELECT table_name,constraint_name,column_name,referenced_table_name,referenced_column_name,
                       referenced_table_schema=DATABASE() AS local_fk
                FROM information_schema.key_column_usage
                WHERE table_schema=DATABASE() AND referenced_table_name IS NOT NULL
                ORDER BY table_name,constraint_name,ordinal_position
                """)) {
            String last = "";
            Reference reference = null;
            while (r.next()) {
                Table table = tables.get(r.getString(1));
                if (table == null) continue;
                if (!r.getBoolean(6) || !tables.containsKey(r.getString(4)))
                    throw new SQLException("Unexpected foreign key target in " + table.name());
                String constraint = table.name() + "." + r.getString(2);
                if (!last.equals(constraint)) {
                    reference = new Reference(r.getString(4), new ArrayList<>(), new ArrayList<>());
                    table.references().add(reference);
                    last = constraint;
                }
                reference.columns().add(r.getString(3));
                reference.referenced().add(r.getString(5));
            }
        }
        var ordered = new ArrayList<Table>();
        var visited = new HashSet<String>();
        while (ordered.size() < tables.size()) {
            int previous = ordered.size();
            for (Table table : tables.values()) {
                if (visited.contains(table.name())) continue;
                if (table.columns().isEmpty() || table.primary() == null)
                    throw new SQLException("Missing table or primary key " + table.name());
                if (table.references().stream().allMatch(fk -> visited.contains(fk.table()))) {
                    ordered.add(table);
                    visited.add(table.name());
                }
            }
            if (previous == ordered.size()) throw new SQLException("Cycle in V001 foreign key graph");
        }
        return ordered;
    }

    static Map<String, Map<List<Object>, Row>> rows(Connection c, List<Table> tables, boolean sqlite,
                                                    boolean lock, List<String> issues) throws SQLException {
        var result = new LinkedHashMap<String, Map<List<Object>, Row>>();
        for (Table table : tables) result.put(table.name(), rows(c, table, sqlite, lock, issues));
        return result;
    }

    private static Map<List<Object>, Row> rows(Connection c, Table table, boolean sqlite, boolean lock,
                                                List<String> issues) throws SQLException {
        List<Column> selected = sqlite ? table.writable() : table.columns();
        var fields = selected.stream().map(col -> sqlite && col.name().equals("sequence")
                ? "rowid" : quote(col.name())).toList();
        if (sqlite) verifyColumns(c, table);
        var rows = new LinkedHashMap<List<Object>, Row>();
        String sql = "SELECT " + String.join(",", fields) + " FROM " + quote(table.name())
                + " ORDER BY " + names(table.primary()) + (lock ? " FOR UPDATE" : "");
        try (var query = c.createStatement(); var found = query.executeQuery(sql)) {
            int ordinal = 0;
            while (found.next()) {
                var values = new ArrayList<Object>();
                int index = 0;
                ordinal++;
                for (Column col : table.columns()) {
                    if (sqlite && col.generated()) {
                        values.add(null);
                    } else {
                        Object value = found.getObject(++index);
                        if (!sqlite && value != null && col.type().equals("datetime"))
                            value = found.getObject(index, LocalDateTime.class);
                        if (!sqlite && value != null && col.type().equals("date"))
                            value = found.getObject(index, LocalDate.class);
                        try {
                            values.add(convert(value, col, table.name()));
                        } catch (IllegalArgumentException invalid) {
                            issues.add(table.name() + "." + col.name() + " row#" + ordinal + ": " + invalid.getMessage());
                            values.add(null);
                        }
                    }
                }
                if (sqlite) {
                    var partial = new Row(values);
                    for (int i = 0; i < table.columns().size(); i++) {
                        var col = table.columns().get(i);
                        if (col.generated()) values.set(i, generated(table, partial, col.name()));
                    }
                }
                var row = new Row(values);
                if (rows.putIfAbsent(table.key(row), row) != null)
                    issues.add(table.name() + " row#" + ordinal + ": duplicate primary key");
            }
        }
        return rows;
    }

    private static void verifyColumns(Connection c, Table table) throws SQLException {
        var actual = new HashSet<String>();
        try (var query = c.createStatement(); var found = query.executeQuery("PRAGMA table_info(" + quote(table.name()) + ")")) {
            while (found.next()) actual.add(found.getString("name"));
        }
        var expected = new HashSet<>(table.writable().stream().map(Column::name).toList());
        expected.remove("sequence");
        if (!actual.equals(expected)) throw new SQLException("SQLite/MySQL column mapping mismatch in " + table.name());
    }

    static Object generated(Table table, Row row, String name) {
        return switch (name) {
            case "active_key" -> whenTrue(table, row, "active", "level_key");
            case "active_position" -> whenTrue(table, row, "active", "position");
            case "draft_key" -> whenTrue(table, row, "draft", "level_key");
            case "official_day" -> whenTrue(table, row, "official_attempt", "daily_day");
            default -> throw new IllegalStateException("Unknown generated column " + name);
        };
    }

    private static Object whenTrue(Table table, Row row, String flag, String value) {
        return Objects.equals(table.get(row, flag), 1L) ? table.get(row, value) : null;
    }

    static Object convert(Object value, Column col, String table) {
        if (value == null) {
            if (!col.nullable()) throw new IllegalArgumentException("required value is NULL");
            return null;
        }
        return switch (col.type()) {
            case "bigint", "tinyint" -> {
                if (!(value instanceof Integer || value instanceof Long || value instanceof Short || value instanceof Byte))
                    throw new IllegalArgumentException("expected integral value");
                long number = ((Number) value).longValue();
                if (col.type().equals("tinyint") && number != 0 && number != 1)
                    throw new IllegalArgumentException("expected Boolean flag in 0..1");
                if (col.autoIncrement() && (number <= 0 || number == Long.MAX_VALUE))
                    throw new IllegalArgumentException("identity outside positive AUTO_INCREMENT range");
                if (EPOCH_COLUMNS.contains(col.name()) && number < 0)
                    throw new IllegalArgumentException("negative epoch milliseconds");
                yield number;
            }
            case "date" -> {
                try {
                    LocalDate date = value instanceof LocalDate d ? d : LocalDate.parse((String) value);
                    checkYear(date.getYear());
                    yield date;
                } catch (RuntimeException bad) {
                    throw new IllegalArgumentException("invalid MySQL DATE");
                }
            }
            case "datetime" -> {
                try {
                    LocalDateTime date = value instanceof LocalDateTime d ? d : timestamp((String) value);
                    checkYear(date.getYear());
                    if (date.getNano() % 1000 != 0) throw new IllegalArgumentException();
                    yield date;
                } catch (RuntimeException bad) {
                    throw new IllegalArgumentException("invalid UTC DATETIME(6) or precision loss");
                }
            }
            case "varchar", "text", "longtext" -> {
                if (!(value instanceof String s)) throw new IllegalArgumentException("expected TEXT");
                if (!StandardCharsets.UTF_8.newEncoder().canEncode(s)
                        || ("ascii".equals(col.charset()) && !StandardCharsets.US_ASCII.newEncoder().canEncode(s)))
                    throw new IllegalArgumentException("unrepresentable character");
                if (s.codePointCount(0, s.length()) > col.chars()
                        || s.getBytes(StandardCharsets.UTF_8).length > col.bytes())
                    throw new IllegalArgumentException("text length exceeds V001 column");
                if (col.chars() == 36 && (col.name().equals("session_id") || col.name().equals("id"))
                        && !UUID.matcher(s).matches())
                    throw new IllegalArgumentException("invalid UUID");
                if (table.equals("users") && col.name().equals("username")
                        && !s.matches("[A-Za-z0-9_.-]{3,32}"))
                    throw new IllegalArgumentException("username outside AccountService format");
                yield s;
            }
            default -> throw new IllegalArgumentException("unsupported V001 column type");
        };
    }

    private static LocalDateTime timestamp(String value) {
        String iso = value.replace(' ', 'T');
        try { return LocalDateTime.parse(iso); }
        catch (java.time.format.DateTimeParseException ignored) {
            return OffsetDateTime.parse(iso).withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime();
        }
    }

    private static void checkYear(int year) {
        if (year < 1000 || year > 9999) throw new IllegalArgumentException();
    }

    static void validate(List<Table> tables, Map<String, Map<List<Object>, Row>> data, long packet, List<String> issues) {
        var lookups = new HashMap<String, Table>();
        for (Table table : tables) lookups.put(table.name(), table);
        for (Table table : tables) {
            var keys = new LinkedHashMap<String, Set<List<Object>>>();
            table.indexes().keySet().forEach(index -> keys.put(index, new HashSet<>()));
            int ordinal = 0;
            for (Row row : data.get(table.name()).values()) {
                String at = table.name() + " row#" + ++ordinal + ": ";
                for (var index : table.indexes().entrySet()) {
                    var key = table.key(row, index.getValue());
                    if (!key.contains(null) && !keys.get(index.getKey()).add(key))
                        issues.add(at + "duplicate under V001 index " + index.getKey());
                }
                for (Reference fk : table.references()) {
                    var key = table.key(row, fk.columns());
                    if (key.contains(null)) continue;
                    if (!fk.referenced().equals(lookups.get(fk.table()).primary()))
                        throw new IllegalStateException("Unsupported non-primary-key V001 reference " + fk.table());
                    if (!data.get(fk.table()).containsKey(key))
                        issues.add(at + "missing foreign key " + fk.table());
                }
                long bytes = 256;
                for (Column col : table.writable()) {
                    Object value = table.get(row, col.name());
                    // PreparedStatement có thể mã hóa escape ở client. Tính trần bảo thủ cho một lệnh.
                    bytes += value instanceof String s ? 2L * s.getBytes(StandardCharsets.UTF_8).length + 16 : 32;
                }
                if (bytes >= packet) issues.add(at + "record exceeds bounded MySQL packet budget");
            }
        }
    }

    /** Kiểm parser JSON của MySQL ngay trong Dry Run, giữ biểu diễn TEXT gốc khi import. */
    static void validateJson(Connection c, List<Table> tables, Map<String, Map<List<Object>, Row>> data,
                             List<String> issues) throws SQLException {
        for (Table table : tables) {
            var fields = table.writable().stream().map(Column::name)
                    .filter(name -> name.endsWith("_json") || name.equals("campaign_result")).toList();
            if (fields.isEmpty() || data.get(table.name()).isEmpty()) continue;
            String sql = "SELECT " + String.join(",", Collections.nCopies(fields.size(), "JSON_VALID(?)"));
            try (var q = c.prepareStatement(sql)) {
                int ordinal = 0;
                for (Row candidate : data.get(table.name()).values()) {
                    ordinal++;
                    for (int i = 0; i < fields.size(); i++)
                        q.setString(i + 1, (String) table.get(candidate, fields.get(i)));
                    try (var row = q.executeQuery()) {
                        row.next();
                        for (int i = 0; i < fields.size(); i++) {
                            if (table.get(candidate, fields.get(i)) != null && !row.getBoolean(i + 1))
                                issues.add(table.name() + "." + fields.get(i) + " row#" + ordinal + ": invalid MySQL JSON");
                        }
                    }
                }
            }
        }
    }

    /** Dựng đúng seed từ tài nguyên V001 trong RAM để phân biệt seed nguyên thủy và catalog đích đã sửa. */
    static Map<String, Map<List<Object>, Row>> seeds(List<Table> tables) throws IOException, SQLException {
        try (var memory = DriverManager.getConnection("jdbc:sqlite::memory:");
             var sql = memory.createStatement()) {
            Database.migrate(memory, 10);
            for (int i = tables.size() - 1; i >= 0; i--) {
                var table = tables.get(i);
                if (CATALOG.contains(table.name())) sql.executeUpdate("DELETE FROM " + quote(table.name()));
            }
            for (String statement : MySqlMigration.statements(MySqlMigration.resource("V001__catalog.sql")))
                sql.executeUpdate(statement);
            var errors = new ArrayList<String>();
            var data = rows(memory, tables, true, false, errors);
            if (!errors.isEmpty()) throw new SQLException("Invalid baseline seed mapping: " + errors.get(0));
            return data;
        }
    }

    static String digest(Map<String, Map<List<Object>, Row>> data) {
        var digest = sha();
        for (var entry : data.entrySet()) {
            feed(digest, entry.getKey());
            var rows = new ArrayList<String>();
            for (Row row : entry.getValue().values()) {
                var rowDigest = sha();
                row.values().forEach(value -> feed(rowDigest, value));
                rows.add(HexFormat.of().formatHex(rowDigest.digest()));
            }
            rows.sort(String::compareTo);
            rows.forEach(row -> feed(digest, row));
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    static String hash(String value) {
        return HexFormat.of().formatHex(sha().digest(value.getBytes(StandardCharsets.UTF_8)));
    }

    private static MessageDigest sha() {
        try { return MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    }

    private static void feed(MessageDigest digest, Object value) {
        if (value == null) {
            digest.update((byte) 0);
        } else {
            byte[] bytes = value.toString().getBytes(StandardCharsets.UTF_8);
            digest.update((byte) 1);
            digest.update(java.nio.ByteBuffer.allocate(Integer.BYTES).putInt(bytes.length).array());
            digest.update(bytes);
        }
    }

    static String names(List<String> columns) {
        return String.join(",", columns.stream().map(MySqlDataMapping::quote).toList());
    }

    static String quote(String identifier) {
        if (identifier == null || !identifier.matches("[a-zA-Z][a-zA-Z0-9_]*"))
            throw new IllegalArgumentException("Invalid SQL identifier");
        return "`" + identifier + "`";
    }
}
