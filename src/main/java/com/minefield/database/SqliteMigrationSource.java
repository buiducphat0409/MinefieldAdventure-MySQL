package com.minefield.database;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import org.sqlite.SQLiteConfig;

/** Một ảnh SQLite V010 tĩnh, chỉ đọc, kiểm tra lại byte trước khi cho phép COMMIT. */
final class SqliteMigrationSource implements AutoCloseable {
    static final List<String> TABLES = List.of(
            "users", "user_profiles", "user_settings", "game_modes", "difficulty_levels",
            "adventure_worlds", "admin_logs", "adventure_levels", "daily_challenges", "game_sessions",
            "game_moves", "saved_games", "user_level_progress", "items", "shop_items", "user_inventory",
            "transactions", "item_usage_logs", "achievements", "user_achievements", "missions",
            "user_missions", "reward_claims");

    private final Path path;
    private final String hash;
    private final boolean manifest;
    private final Connection connection;

    private SqliteMigrationSource(Path path, String hash, boolean manifest, Connection connection) {
        this.path = path;
        this.hash = hash;
        this.manifest = manifest;
        this.connection = connection;
    }

    static SqliteMigrationSource open(Path path) throws IOException, SQLException {
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("Select an existing regular SQLite snapshot");
        var real = path.toRealPath();
        guardSidecars(real);
        DatabaseArchive.header(real);
        String hash = DatabaseArchive.sha(real);
        Integer manifestVersion = DatabaseArchive.verifySnapshotMetadata(real, hash);
        var config = new SQLiteConfig();
        config.setReadOnly(true);
        config.enforceForeignKeys(true);
        config.setBusyTimeout(5000);
        // immutable tránh cả ghi SHM. Chỉ dùng với ảnh đã checkpoint, có kiểm SHA-256 hai đầu.
        var connection = DriverManager.getConnection("jdbc:sqlite:" + real.toUri() + "?immutable=1",
                config.toProperties());
        try {
            int version = DatabaseArchive.version(connection);
            if (version != 10 || (manifestVersion != null && manifestVersion != version))
                throw new IOException("Expected a verified SQLite V010 snapshot, found version " + version);
            DatabaseArchive.verify(connection, 10);
            var source = new SqliteMigrationSource(real, hash, manifestVersion != null, connection);
            source.verifyUnchanged();
            return source;
        } catch (IOException | SQLException | RuntimeException failure) {
            try { connection.close(); } catch (SQLException closing) { failure.addSuppressed(closing); }
            throw failure;
        }
    }

    /** Kiểm và nâng bản SQLite cũ trong thư mục tạm. Công bố bằng đường dẫn mới. */
    static void prepare(Path snapshot, Path output) throws IOException, SQLException {
        if (!Files.isRegularFile(snapshot, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("Select an existing regular SQLite snapshot");
        guardSidecars(snapshot);
        String originalHash = DatabaseArchive.sha(snapshot);
        var target = output.toAbsolutePath().normalize();
        if (!Files.isDirectory(target.getParent()) || Files.exists(target, LinkOption.NOFOLLOW_LINKS)
                || Files.exists(target.resolveSibling(target.getFileName() + ".json"), LinkOption.NOFOLLOW_LINKS)
                || DatabaseArchive.sidecars(target))
            throw new IOException("Select an unused output path in an existing local directory");
        var archive = new DatabaseArchive(new Database(target));
        try (var staged = archive.stage(snapshot)) {
            try (var verified = open(staged.file())) {
                verified.verifyUnchanged();
            }
            guardSidecars(snapshot);
            if (!originalHash.equals(DatabaseArchive.sha(snapshot)))
                throw new IOException("SQLite SHA-256 changed while preparing the copy");
            Files.move(staged.file(), target);
        }
    }

    private static void guardSidecars(Path file) throws IOException {
        if (DatabaseArchive.sidecars(file))
            throw new IOException("SQLite sidecar present. Create a consistent SQLite backup via VACUUM INTO.");
        try (var input = Files.newInputStream(file)) {
            byte[] header = input.readNBytes(20);
            if (header.length == 20 && (header[18] == 2 || header[19] == 2))
                throw new IOException("SQLite file uses WAL. Select a checkpointed VACUUM INTO snapshot.");
        }
    }

    void verifyUnchanged() throws IOException {
        guardSidecars(path);
        if (!hash.equals(DatabaseArchive.sha(path)))
            throw new IOException("SQLite SHA-256 changed while inspecting or importing");
    }

    String hash() { return hash; }
    Connection connection() { return connection; }

    /** Báo cấu trúc và số liệu tổng hợp. Dữ liệu văn bản, khóa chứa nội dung và hash mật khẩu không xuất ra. */
    void inspect(PrintStream out) throws IOException, SQLException {
        out.printf("SOURCE V010 SHA256=%s MANIFEST=%s INTEGRITY=ok FK=ok WAL=absent%n", hash, manifest);
        for (String name : TABLES) {
            String table = MySqlDataMapping.quote(name);
            var columns = new ArrayList<SourceColumn>();
            try (var s = connection.createStatement(); var r = s.executeQuery("PRAGMA table_info(" + table + ")")) {
                while (r.next()) columns.add(new SourceColumn(r.getString("name"), r.getString("type"),
                        r.getInt("notnull") == 1 || r.getInt("pk") > 0, r.getInt("pk"), r.getString("dflt_value")));
            }
            var stats = new ArrayList<String>(List.of("COUNT(*)"));
            for (var col : columns) {
                String id = MySqlDataMapping.quote(col.name());
                stats.add("COUNT(*)-COUNT(" + id + ")");
                if (col.key() > 0 && "INTEGER".equals(col.type())) {
                    stats.add("MIN(" + id + ")");
                    stats.add("MAX(" + id + ")");
                }
            }
            try (var s = connection.createStatement();
                 var r = s.executeQuery("SELECT " + String.join(",", stats) + " FROM " + table)) {
                r.next();
                out.printf("%s rows=%d%n", name, r.getLong(1));
                int index = 2;
                for (var col : columns) {
                    out.printf("  %s %s required=%s pk=%d null=%d default=%s",
                            col.name(), col.type(), col.required(), col.key(), r.getLong(index++), col.defaultValue());
                    if (col.key() > 0 && "INTEGER".equals(col.type()))
                        out.printf(" min=%s max=%s", r.getObject(index++), r.getObject(index++));
                    out.println();
                }
            }
            try (var s = connection.createStatement();
                 var r = s.executeQuery("PRAGMA foreign_key_list(" + table + ")")) {
                while (r.next()) out.printf("  FK %s -> %s.%s%n",
                        r.getString("from"), r.getString("table"), r.getString("to"));
            }
            try (var s = connection.createStatement();
                 var r = s.executeQuery("PRAGMA index_list(" + table + ")")) {
                while (r.next()) {
                    if (r.getInt("unique") == 1)
                        out.printf("  UNIQUE %s partial=%s%n", r.getString("name"), r.getInt("partial") == 1);
                }
            }
        }
        verifyUnchanged();
    }

    private record SourceColumn(String name, String type, boolean required, int key, String defaultValue) {}

    @Override public void close() throws SQLException { connection.close(); }
}
