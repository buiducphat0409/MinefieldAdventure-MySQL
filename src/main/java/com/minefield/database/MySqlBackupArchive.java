package com.minefield.database;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import com.minefield.database.MySqlDataMapping.Row;
import com.minefield.database.MySqlDataMapping.Table;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.security.DigestInputStream;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** Backup logic V001 dưới dạng dữ liệu JDBC có kiểu. Archive không chứa lệnh SQL. */
public final class MySqlBackupArchive {
    private static final Gson JSON = new GsonBuilder().setStrictness(Strictness.STRICT).create();
    private static final String PAYLOAD = "tables.bin", MANIFEST = "manifest.json";
    private static final String APP = "Minefield Adventure", APP_VERSION = "1.0.0";
    private static final int FORMAT = 1, MAX_BYTES = 128 << 20, MAX_FIELD = 64 << 20;
    private static final List<String> TRIGGERS = List.of("keep_disqualified", "keep_rank_exclusion",
            "keep_admin_log_update", "keep_admin_log_delete");

    public record Journal(int step, String description, String checksum, String state, String appliedAt) {}
    public record Manifest(String id, int format, String application, String appVersion, String engine,
                           String server, int schemaVersion, String time, String source, long actor,
                           Map<String, Integer> rows, long bytes, String sha256, String digest,
                           String migrationChecksum, List<Journal> history, List<String> triggers,
                           String view, String state) {}
    public record Snapshot(Path path, Manifest manifest, long archiveBytes) {}
    private record Data(Manifest manifest, Map<String, Map<List<Object>, Row>> rows) {}
    private record Capture(String version, Instant time, List<Table> tables, Map<String, Map<List<Object>, Row>> rows,
                           List<Journal> history) {}
    private final MySqlConnectionFactory factory;

    public MySqlBackupArchive(MySqlConnectionFactory factory) { this.factory = Objects.requireNonNull(factory); }

    public static boolean unprotectedDestination(IOException failure) {
        return failure instanceof ProtectedArchiveDirectory.Unprotected;
    }

    /** Lấy snapshot InnoDB rồi xác minh cả archive trước khi công bố. */
    public Snapshot backup(Path directory, long actor) throws IOException, SQLException {
        if (Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) directory = directory.toRealPath();
        // Gói phát hành cần thư mục do người vận hành provision. CLI migration/fixture giữ hợp đồng riêng.
        var owner = factory.releaseProfile() ? ProtectedArchiveDirectory.owner(directory) : null;
        if (!Files.isDirectory(directory) || !Files.isWritable(directory)) throw invalid("Backup directory is unavailable");
        var capture = capture();
        var id = UUID.randomUUID().toString();
        var output = directory.resolve("minefield-mysql-" + id + ".mfmysql");
        var temporary = Files.createTempFile(directory, ".minefield-mysql-", ".partial");
        try {
            if (owner != null) ProtectedArchiveDirectory.verifyFile(temporary, owner);
            var manifest = write(temporary, capture, id, actor);
            try (var channel = FileChannel.open(temporary, StandardOpenOption.WRITE)) { channel.force(true); }
            if (!manifest.equals(read(temporary, capture.tables()).manifest()))
                throw invalid("Backup read-back mismatch");
            Files.move(temporary, output, StandardCopyOption.ATOMIC_MOVE);
            return new Snapshot(output, manifest, Files.size(output));
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public Snapshot inspect(Path file) throws IOException, SQLException {
        requireArchiveName(file);
        try (var c = factory.open(); var lock = MySqlMigration.acquire(c, factory.schema())) {
            c.setReadOnly(true);
            new MySqlMigration(factory).verifyReadyLocked(c);
            var tables = MySqlDataMapping.read(c);
            var data = read(file, tables);
            var issues = new ArrayList<String>();
            MySqlDataMapping.validate(tables, data.rows(), MySqlDataMigration.checkSession(c), issues);
            if (issues.isEmpty()) MySqlDataMapping.validateJson(c, tables, data.rows(), issues);
            if (!issues.isEmpty()) throw invalid("Backup columns or JSON are incompatible");
            return new Snapshot(file, data.manifest(), Files.size(file));
        }
    }

    private Capture capture() throws IOException, SQLException {
        try (var c = factory.open(); var lock = MySqlMigration.acquire(c, factory.schema())) {
            c.setReadOnly(true);
            c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            c.setAutoCommit(false);
            var snapshotTime = Instant.now();
            new MySqlMigration(factory).verifyReadyLocked(c);
            try (var q = c.createStatement(); var r = q.executeQuery("""
                    SELECT COUNT(*) FROM information_schema.tables
                    WHERE table_schema=DATABASE() AND table_type='BASE TABLE' AND engine <> 'InnoDB'
                    """)) {
                if (!r.next() || r.getInt(1) != 0) throw invalid("Backup requires InnoDB tables");
            }
            var tables = MySqlDataMapping.read(c);
            var issues = new ArrayList<String>();
            var rows = MySqlDataMapping.rows(c, tables, false, false, issues);
            MySqlDataMapping.validate(tables, rows, Long.MAX_VALUE, issues);
            if (!issues.isEmpty()) throw invalid("Source data violates V001");
            var history = history(c);
            var capture = new Capture(c.getMetaData().getDatabaseProductVersion(), snapshotTime, tables, rows, history);
            c.rollback();
            return capture;
        }
    }

    private static List<Journal> history(Connection c) throws SQLException {
        var history = new ArrayList<Journal>();
        try (var q = c.createStatement(); var r = q.executeQuery("""
                SELECT step,description,checksum,state,applied_at
                FROM schema_history WHERE version=1 ORDER BY step
                """)) {
            while (r.next()) history.add(new Journal(r.getInt(1), r.getString(2), r.getString(3),
                    r.getString(4), r.getString(5)));
        }
        return List.copyOf(history);
    }

    private Manifest write(Path file, Capture capture, String id, long actor) throws IOException {
        var digest = sha();
        var counts = new LinkedHashMap<String, Integer>();
        try (var zip = new ZipOutputStream(new BufferedOutputStream(Files.newOutputStream(file)))) {
            zip.putNextEntry(new ZipEntry(PAYLOAD));
            var output = new DataOutputStream(new DigestOutputStream(zip, digest));
            for (var table : capture.tables()) {
                var rows = capture.rows().get(table.name());
                counts.put(table.name(), rows.size());
                field(output, table.name());
                output.writeInt(table.columns().size());
                for (var col : table.columns()) field(output, col.name());
                output.writeInt(rows.size());
                for (var row : rows.values()) {
                    for (var value : row.values()) field(output, value == null ? null : value.toString());
                }
            }
            output.flush();
            zip.closeEntry();
            var manifest = new Manifest(id, FORMAT, APP, APP_VERSION, "MySQL", capture.version(), 1,
                    capture.time().toString(), factory.schema(), actor, counts, output.size(), hex(digest),
                    MySqlDataMapping.digest(capture.rows()), capture.history().get(0).checksum(),
                    capture.history(), TRIGGERS, "analytics_sessions", "VERIFIED");
            zip.putNextEntry(new ZipEntry(MANIFEST));
            zip.write(JSON.toJson(manifest).getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            return manifest;
        }
    }

    private static void field(DataOutputStream output, String value) throws IOException {
        if (value == null) {
            output.writeInt(-1);
            return;
        }
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_FIELD || output.size() + 4L + bytes.length > MAX_BYTES)
            throw invalid("Backup exceeds the archive size limit");
        output.writeInt(bytes.length);
        output.write(bytes);
    }

    private static String field(DataInputStream input) throws IOException {
        int bytes = input.readInt();
        if (bytes == -1) return null;
        if (bytes < 0 || bytes > MAX_FIELD) throw invalid("Invalid archive field length");
        byte[] value = input.readNBytes(bytes);
        if (value.length != bytes) throw invalid("Truncated archive field");
        return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(value)).toString();
    }

    private Data read(Path file, List<Table> tables) throws IOException {
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.size(file) > MAX_BYTES + 65536L)
            throw invalid("Invalid backup file");
        try (var zip = new ZipFile(file.toFile())) {
            var meta = zip.getEntry(MANIFEST);
            var payload = zip.getEntry(PAYLOAD);
            if (zip.size() != 2 || meta == null || payload == null || meta.getSize() < 0
                    || meta.getSize() > 65536 || payload.getSize() < 0 || payload.getSize() > MAX_BYTES)
                throw invalid("Unexpected backup entries");
            Manifest manifest;
            try (var metadata = zip.getInputStream(meta)) {
                byte[] bytes = metadata.readNBytes(65537);
                if (bytes.length != meta.getSize()) throw invalid("Invalid backup manifest length");
                manifest = JSON.fromJson(StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString(),
                        Manifest.class);
            }
            validateManifest(manifest, tables, payload.getSize());
            var digest = sha();
            var data = new LinkedHashMap<String, Map<List<Object>, Row>>();
            try (var input = new DataInputStream(new DigestInputStream(
                    new LimitedInput(zip.getInputStream(payload), manifest.bytes()), digest))) {
                for (var table : tables) {
                    if (!table.name().equals(field(input)) || input.readInt() != table.columns().size())
                        throw invalid("Unexpected table mapping");
                    for (var col : table.columns())
                        if (!col.name().equals(field(input))) throw invalid("Unexpected column mapping");
                    int count = input.readInt();
                    if (count < 0 || count > manifest.bytes()/4 || count != manifest.rows().get(table.name()))
                        throw invalid("Unexpected table row count");
                    var rows = new LinkedHashMap<List<Object>, Row>();
                    for (int i = 0; i < count; i++) {
                        var values = new ArrayList<Object>();
                        for (var col : table.columns()) {
                            String field = field(input);
                            Object typed = field != null && ("bigint".equals(col.type()) || "tinyint".equals(col.type()))
                                    ? Long.valueOf(field) : field;
                            values.add(MySqlDataMapping.convert(typed, col, table.name()));
                        }
                        var row = new Row(values);
                        for (var col : table.columns())
                            if (col.generated() && !Objects.equals(table.get(row, col.name()),
                                    MySqlDataMapping.generated(table, row, col.name())))
                                throw invalid("Generated value does not match archive data");
                        if (rows.putIfAbsent(table.key(row), row) != null) throw invalid("Duplicate archive row");
                    }
                    data.put(table.name(), rows);
                }
                if (input.read() != -1) throw invalid("Unexpected payload suffix");
            }
            var issues = new ArrayList<String>();
            MySqlDataMapping.validate(tables, data, Long.MAX_VALUE, issues);
            if (!manifest.sha256().equals(hex(digest)) || !manifest.digest().equals(MySqlDataMapping.digest(data))
                    || !issues.isEmpty()) throw invalid("Backup checksum or relational validation failed");
            return new Data(manifest, data);
        } catch (DatabaseArchive.Invalid failure) {
            throw failure;
        } catch (RuntimeException | IOException failure) {
            throw invalid("Cannot read compatible MySQL backup");
        }
    }

    private static final class LimitedInput extends FilterInputStream {
        private long remaining;
        LimitedInput(InputStream in, long size) { super(in); remaining = size; }
        @Override public int read() throws IOException {
            int value = super.read();
            if (value >= 0 && --remaining < 0) throw invalid("Payload exceeds declared length");
            if (value < 0 && remaining != 0) throw invalid("Truncated payload");
            return value;
        }
        @Override public int read(byte[] bytes, int offset, int length) throws IOException {
            if (remaining == 0 && length > 0) return read();
            int read = super.read(bytes, offset, (int) Math.min(length, remaining));
            if (read > 0) remaining -= read;
            return read;
        }
    }

    private void validateManifest(Manifest m, List<Table> tables, long bytes) throws IOException {
        String checksum = MySqlMigration.checksum();
        // Đọc lại archive phát hành trước dùng cùng định dạng và schema V001.
        if (m == null || m.format() != FORMAT || !APP.equals(m.application())
                || !(APP_VERSION.equals(m.appVersion()) || "0.8.0".equals(m.appVersion()) || "0.7.0".equals(m.appVersion()))
                || !"MySQL".equals(m.engine()) || m.schemaVersion() != 1 || !"VERIFIED".equals(m.state())
                || m.bytes() != bytes || !checksum.equals(m.migrationChecksum()) || !TRIGGERS.equals(m.triggers())
                || !"analytics_sessions".equals(m.view()) || !m.server().matches("8\\.0\\.[0-9]+")
                || !factory.allowsArchiveSource(m.source()) || m.actor() < 0
                || !m.sha256().matches("[a-f0-9]{64}") || !m.digest().matches("[a-f0-9]{64}")
                || !m.rows().keySet().equals(new HashSet<>(tables.stream().map(Table::name).toList()))
                || m.history().size() != 26) throw invalid("Invalid backup manifest");
        UUID.fromString(m.id());
        Instant.parse(m.time());
        var definitions = MySqlMigration.checkpoints();
        for (int i = 0; i < definitions.size(); i++) {
            var step = m.history().get(i);
            if (step.step() != i + 1 || !definitions.get(i).equals(step.description())
                    || !checksum.equals(step.checksum()) || !"DONE".equals(step.state()) || step.appliedAt() == null)
                throw invalid("Invalid backup migration journal");
        }
    }

    /** Nạp catalog recovery đã có V001. Chỉ chấp nhận seed nguyên thủy hoặc nội dung đã khớp. */
    public void restore(Snapshot selected) throws IOException, SQLException {
        restore(selected, phase -> {});
    }

    void restore(Snapshot selected, MySqlDataMigration.Checkpoint checkpoint) throws IOException, SQLException {
        if (!factory.isRecovery()) throw invalid("Restore requires a dedicated recovery catalog");
        requireArchiveName(selected.path());
        try (var c = factory.open(); var lock = MySqlMigration.acquire(c, factory.schema())) {
            c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            try (var s = c.createStatement()) { s.execute("SET SESSION information_schema_stats_expiry=0"); }
            c.setAutoCommit(false);
            new MySqlMigration(factory).verifyReadyLocked(c);
            var tables = MySqlDataMapping.read(c);
            var data = read(selected.path(), tables);
            if (!selected.manifest().equals(data.manifest())) throw invalid("Backup changed after inspection");
            var issues = new ArrayList<String>();
            long packet = MySqlDataMigration.checkSession(c);
            MySqlDataMapping.validate(tables, data.rows(), packet, issues);
            MySqlDataMapping.validateJson(c, tables, data.rows(), issues);
            var existing = MySqlDataMapping.rows(c, tables, false, true, issues);
            if (!issues.isEmpty()) throw invalid("Restore validation failed");
            var plan = new MySqlDataMigration.Plan(null, tables, data.rows(), existing);
            if (!data.rows().equals(existing)) {
                var seeds = MySqlDataMapping.seeds(tables);
                if (!seeds.equals(existing)) throw invalid("Recovery catalog already contains different data");
                for (var table : tables)
                    if (!data.rows().get(table.name()).keySet().containsAll(existing.get(table.name()).keySet()))
                        throw invalid("Backup is missing an existing V001 seed");
                MySqlDataMigration.apply(c, plan, checkpoint);
                if (!data.rows().equals(MySqlDataMapping.rows(c, tables, false, true, issues)) || !issues.isEmpty())
                    throw invalid("Restore read-back mismatch");
            }
            MySqlDataMigration.verifySequences(c, plan);
            checkpoint.reached("BEFORE_COMMIT");
            // Nếu mất ACK, chỉ candidate có thể đã commit. Lần thử lại đối chiếu toàn bộ dữ liệu.
            c.commit();
            checkpoint.reached("AFTER_COMMIT");
        }
    }

    private static void requireArchiveName(Path path) throws IOException {
        if (path == null || path.getFileName() == null
                || !path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".mfmysql"))
            throw invalid("Expected a published .mfmysql archive");
    }

    private static MessageDigest sha() {
        try { return MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException missing) { throw new IllegalStateException(missing); }
    }

    private static String hex(MessageDigest digest) { return HexFormat.of().formatHex(digest.digest()); }

    private static DatabaseArchive.Invalid invalid(String message) { return new DatabaseArchive.Invalid(message); }
}
