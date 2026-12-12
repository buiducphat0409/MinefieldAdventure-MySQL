package com.minefield.database;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.Strictness;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/** Định tuyến hai catalog recovery trên cùng máy, giữ lease đến khi JDBC Connection đóng. */
public final class MySqlRecoveryRoute {
    private static final Gson JSON = new GsonBuilder().setStrictness(Strictness.STRICT).create();
    private static final String ROUTE_NAME = "mysql-recovery-route.json";
    private static final String JOURNAL_PREFIX = "mysql-recovery-";
    public static final String PROTECTION_DIRECTORY = "mysql-recovery-protection";
    private static final long MAX_METADATA_BYTES = 16_384;

    public record Event(String id, long actor, String time, String previous, String target,
                        String archiveId, String sha256, String protectionId, String protectionSha256) {}
    public record State(String endpoint, String initial, String alternate, String catalog, long generation, Event event) {}
    private record Journal(String state, Event event) {}

    public static final class InvalidState extends IOException {
        private static final long serialVersionUID = 1L;
        private InvalidState(String message) { super(message); }
    }

    private final Path file;
    private final DatabaseGate gate;
    private final MySqlConnectionFactory initial;
    private final MySqlConnectionFactory alternate;
    private final MySqlConfig recoveryProfile;

    public MySqlRecoveryRoute(MySqlConfig config, Path directory, String initial, String alternate)
            throws IOException, SQLException {
        this(config, null, directory, initial, alternate);
    }

    /** Hai profile dùng cùng endpoint. Chỉ profile recovery được chuyển cho bộ nạp candidate. */
    public MySqlRecoveryRoute(MySqlConfig config, MySqlConfig recoveryProfile, Path directory,
                              String initial, String alternate) throws IOException, SQLException {
        if (config.profile != MySqlConfig.Profile.MIGRATION
                && (config.profile.writer() || recoveryProfile == null || !recoveryProfile.profile.writer()
                    || config.profile.release() != recoveryProfile.profile.release()
                    || !config.host.equals(recoveryProfile.host) || config.port != recoveryProfile.port)) {
            throw new IOException("Local MySQL runtime and recovery profiles must use the same endpoint");
        }
        if (config.profile == MySqlConfig.Profile.MIGRATION && recoveryProfile != null)
            throw new IOException("A migration route uses a single operator profile");
        if (config.profile.release() && (!MySqlConfig.RELEASE_INITIAL.equals(initial)
                || !MySqlConfig.RELEASE_CANDIDATE.equals(alternate)))
            throw new IOException("Unexpected release route catalogs");
        this.recoveryProfile = recoveryProfile;
        this.initial = MySqlConnectionFactory.recovery(config, initial);
        this.alternate = MySqlConnectionFactory.recovery(config, alternate);
        if (initial.equals(alternate) || !Files.isDirectory(directory))
            throw new IOException("Two recovery catalogs and an existing local directory are required");
        file = directory.toRealPath().resolve(ROUTE_NAME);
        gate = DatabaseGate.forFile(file);
        gate.initialize(() -> {
            if (Files.notExists(file, LinkOption.NOFOLLOW_LINKS)) {
                requireNoRecoveryFiles();
                new MySqlMigration(this.initial).verifyReady();
                new MySqlMigration(this.alternate).verifyReady();
                requireUnusedCandidate();
                publish(file, new State(this.initial.endpoint(), initial, alternate, initial, 0, null), false);
            }
            verifyJournals(state());
            return null;
        });
    }

    private void requireNoRecoveryFiles() throws IOException {
        try (var files = Files.newDirectoryStream(directory())) {
            for (Path entry : files) {
                String name = entry.getFileName().toString().toLowerCase(Locale.ROOT);
                if (name.equals(PROTECTION_DIRECTORY) && Files.isDirectory(entry, LinkOption.NOFOLLOW_LINKS)) {
                    try (var archives = Files.newDirectoryStream(entry)) {
                        if (!archives.iterator().hasNext()) continue;
                    }
                }
                if (name.startsWith(JOURNAL_PREFIX) && !name.equals(ROUTE_NAME + ".lck")
                        || name.startsWith("." + JOURNAL_PREFIX) && name.endsWith(".partial"))
                    throw new InvalidState("MySQL recovery route is missing but local recovery evidence remains");
            }
        }
    }

    /** Audit SQL được commit trên nguồn trước cutover; candidate đã nạp có tài khoản game. */
    private void requireUnusedCandidate() throws IOException, SQLException {
        if (hasRows(initial, """
                SELECT 1 FROM admin_logs WHERE target='DATABASE:MYSQL' AND action='DATABASE_RESTORE' LIMIT 1
                """) || hasRows(alternate, "SELECT 1 FROM users LIMIT 1"))
            throw new InvalidState("MySQL recovery route is missing but database recovery evidence remains");
    }

    private static boolean hasRows(MySqlConnectionFactory factory, String sql) throws SQLException {
        try (var c = factory.open(); var q = c.prepareStatement(sql); var rows = q.executeQuery()) {
            return rows.next();
        }
    }

    /** PREPARED có thể tồn tại trước cutover; COMMITTED không được mâu thuẫn với file route. */
    private void verifyJournals(State state) throws IOException {
        long committed = 0;
        boolean mirrored = false;
        try (var files = Files.newDirectoryStream(directory(), JOURNAL_PREFIX + "*.json")) {
            for (Path entry : files) {
                if (entry.equals(file)) continue;
                var journal = readMetadata(entry, Journal.class);
                if (!validEvent(journal.event()) || journal.state() == null
                        || !java.util.Set.of("PREPARED", "COMMITTED", "FAILED").contains(journal.state())
                        || !entry.getFileName().toString().equals(journalName(journal.event(), journal.state())))
                    throw new InvalidState("Invalid MySQL recovery journal");
                boolean current = state.event() != null && state.event().id().equals(journal.event().id());
                if (current && (!state.event().equals(journal.event()) || journal.state().equals("FAILED")))
                    throw new InvalidState("MySQL recovery journal conflicts with the active route event");
                if (journal.state().equals("COMMITTED")) {
                    committed++;
                    mirrored |= current;
                }
            }
        }
        if (committed > state.generation() - (state.event() != null && !mirrored ? 1 : 0))
            throw new InvalidState("MySQL recovery route is older than its committed journal");
    }

    public Path directory() { return file.getParent(); }
    public boolean releaseDeployment() { return initial.releaseProfile(); }

    public boolean usesReleaseRegistration() { return initial.usesReleaseRegistration(); }

    public <T> T maintenance(Database.Maintenance<T> work) throws IOException, SQLException { return gate.exclusive(work); }

    public <T> T shared(Database.Maintenance<T> work) throws IOException, SQLException {
        gate.acquire(false);
        try { return work.run(); }
        finally { gate.release(false); }
    }

    public State state() throws IOException {
        var metadata = readMetadata(file, JsonObject.class);
        var generation = metadata.get("generation");
        if (generation == null || !generation.isJsonPrimitive() || !generation.getAsJsonPrimitive().isNumber()
                || !generation.getAsString().matches("0|[1-9][0-9]{0,18}"))
            throw new InvalidState("Invalid MySQL recovery generation");
        State state;
        try { state = JSON.fromJson(metadata, State.class); }
        catch (RuntimeException invalid) { throw new InvalidState("Invalid MySQL recovery route"); }
        var expected = state.generation() % 2 == 0 ? initial : alternate;
        if (state.generation() < 0 || !expected.schema().equals(state.catalog())
                || !expected.endpoint().equals(state.endpoint())
                || !initial.schema().equals(state.initial()) || !alternate.schema().equals(state.alternate())
                || (state.event() == null) != (state.generation() == 0)
                || state.event() != null && (!validEvent(state.event()) || !state.catalog().equals(state.event().target()))
                || initial.releaseProfile() && state.generation() > 1)
            throw new InvalidState("Unexpected MySQL recovery route");
        return state;
    }

    private static <T> T readMetadata(Path path, Class<T> type) throws IOException {
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || Files.size(path) > MAX_METADATA_BYTES)
            throw new InvalidState("Invalid MySQL recovery metadata file");
        try {
            var decoded = JSON.fromJson(Files.readString(path), type);
            if (decoded != null) return decoded;
        } catch (RuntimeException invalid) {
            throw new InvalidState("Invalid MySQL recovery metadata");
        }
        throw new InvalidState("Empty MySQL recovery metadata");
    }

    private boolean validEvent(Event event) {
        if (event == null || event.id() == null) return false;
        try {
            return UUID.fromString(event.id()).toString().equals(event.id())
                    && (initial.schema().equals(event.previous()) && alternate.schema().equals(event.target())
                        || alternate.schema().equals(event.previous()) && initial.schema().equals(event.target()));
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    public MySqlConnectionFactory active() throws IOException { return factory(state().catalog()); }

    public MySqlConnectionFactory candidate() throws IOException {
        return state().catalog().equals(initial.schema()) ? alternate : initial;
    }

    /** Catalog phát hành ban đầu được bảo toàn sau lần đổi sang candidate. */
    public boolean restoreTargetAvailable() throws IOException {
        return !initial.releaseProfile() || initial.schema().equals(state().catalog());
    }

    /** Factory nạp dữ liệu vào đích khác catalog đang phục vụ tại thời điểm gọi. */
    public MySqlConnectionFactory candidateWriter() throws IOException {
        if (!restoreTargetAvailable()) throw new IOException("No inactive release recovery candidate");
        var target = candidate();
        return recoveryProfile == null ? target : MySqlConnectionFactory.recovery(recoveryProfile, target.schema());
    }

    private MySqlConnectionFactory factory(String catalog) throws IOException {
        if (initial.schema().equals(catalog)) return initial;
        if (alternate.schema().equals(catalog)) return alternate;
        throw new IOException("Unexpected recovery catalog");
    }

    public long generation() throws SQLException { return checkedState().generation(); }

    private State checkedState() throws SQLException {
        try { return state(); }
        catch (IOException failure) { throw new SQLException("Cannot read MySQL recovery route", "08006"); }
    }

    /** Mọi DAO của launcher recovery đi qua lease này, gồm mở kết nối để đối chiếu COMMIT. */
    public Connection open() throws SQLException {
        gate.acquire(false);
        Connection connection = null;
        try {
            connection = factory(checkedState().catalog()).open();
            return leased(connection);
        } catch (IOException | SQLException | RuntimeException | Error failure) {
            if (connection != null) {
                try { connection.close(); } catch (SQLException cleanup) { failure.addSuppressed(cleanup); }
            }
            try { gate.release(false); } catch (SQLException cleanup) { failure.addSuppressed(cleanup); }
            if (failure instanceof IOException) throw new SQLException("Invalid active recovery catalog", "08006");
            if (failure instanceof SQLException sql) throw sql;
            if (failure instanceof RuntimeException runtime) throw runtime;
            throw (Error) failure;
        }
    }

    private Connection leased(Connection delegate) {
        var released = new java.util.concurrent.atomic.AtomicBoolean();
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(), new Class<?>[] {Connection.class},
                (proxy, method, args) -> {
                    boolean close = method.getName().equals("close") || method.getName().equals("abort");
                    if (close && !released.compareAndSet(false, true)) return null;
                    try {
                        return method.invoke(delegate, args);
                    } catch (InvocationTargetException wrapped) {
                        throw wrapped.getCause();
                    } finally {
                        if (close) gate.release(false);
                    }
                });
    }

    /** File route là điểm commit của cutover. Event PREPARED và audit nguyên trạng được giữ ngoài candidate. */
    public State activate(State previous, Event event) throws IOException, SQLException {
        return activate(previous, event, phase -> {});
    }

    State activate(State previous, Event event, MySqlDataMigration.Checkpoint checkpoint)
            throws IOException, SQLException {
        if (!gate.owner()) throw new IllegalStateException("Exclusive recovery maintenance is required");
        if (!validEvent(event) || !restoreTargetAvailable() || !previous.equals(state())
                || !previous.catalog().equals(event.previous())
                || previous.event() != null && previous.event().id().equals(event.id())
                || !candidate().schema().equals(event.target()))
            throw new IOException("Recovery route changed before activation");
        if (previous.event() != null) journal(previous.event(), "COMMITTED");
        journal(event, "PREPARED");
        var next = new State(factory(event.target()).endpoint(), previous.initial(), previous.alternate(), event.target(),
                Math.addExact(previous.generation(), 1), event);
        checkpoint.reached("BEFORE_ACTIVATE");
        try {
            publish(file, next, true);
        } catch (IOException failure) {
            if (!next.equals(state())) throw failure;
        }
        checkpoint.reached("AFTER_ACTIVATE");
        try { journal(event, "COMMITTED"); }
        catch (IOException delayed) {
            // Route đã commit nguyên tử. Lần đổi đích tiếp theo ghi bù bản sao nhật ký trước khi thay route.
        }
        return next;
    }

    public void journal(Event event, String outcome) throws IOException {
        if (!gate.owner()) throw new IllegalStateException("Exclusive recovery maintenance is required");
        if (!validEvent(event) || !java.util.Set.of("PREPARED", "COMMITTED", "FAILED").contains(outcome))
            throw new IllegalArgumentException("Unexpected recovery state");
        var path = directory().resolve(journalName(event, outcome));
        var expected = new Journal(outcome, event);
        if (Files.notExists(path, LinkOption.NOFOLLOW_LINKS)) publish(path, expected, false);
        else if (!expected.equals(readMetadata(path, Journal.class)))
            throw new InvalidState("Existing MySQL recovery journal differs from the requested event");
    }

    private static String journalName(Event event, String outcome) {
        return JOURNAL_PREFIX + event.id() + "-" + outcome + ".json";
    }

    public static Event event(long actor, String previous, String target,
                              MySqlBackupArchive.Manifest backup, MySqlBackupArchive.Manifest protection) {
        return new Event(UUID.randomUUID().toString(), actor, Instant.now().toString(),
                previous, target, backup.id(), backup.sha256(), protection.id(), protection.sha256());
    }

    private static void publish(Path path, Object value, boolean replace) throws IOException {
        var staged = Files.createTempFile(path.getParent(), ".mysql-recovery-", ".partial");
        try {
            try (var file = FileChannel.open(staged, StandardOpenOption.WRITE)) {
                DatabaseArchive.write(file, JSON.toJson(Objects.requireNonNull(value)) + "\n");
                file.force(true);
            }
            if (replace) Files.move(staged, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            else Files.move(staged, path, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(staged);
        }
    }
}
