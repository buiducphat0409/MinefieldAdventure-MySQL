package com.minefield.database;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Cấu hình JDBC bên ngoài artifact. Mật khẩu chỉ được truyền qua thuộc tính DriverManager. */
public final class MySqlConfig {
    enum Profile {
        MIGRATION, RUNTIME, RECOVERY, RELEASE_RUNTIME, RELEASE_RECOVERY;

        boolean release() { return this == RELEASE_RUNTIME || this == RELEASE_RECOVERY; }
        boolean writer() { return this == RECOVERY || this == RELEASE_RECOVERY; }
    }
    public static final String DEPLOYMENT_INITIAL = "minefield_adventure_restore_lp_test";
    public static final String DEPLOYMENT_CANDIDATE = "minefield_adventure_restore_lp_candidate";
    public static final String RELEASE_INITIAL = "minefield_adventure";
    public static final String RELEASE_CANDIDATE = "minefield_adventure_restore_release_candidate";
    final String host, schema, testSchema, user, password, tls, trustStore, trustPassword;
    final int port, connectTimeout, socketTimeout;
    final Profile profile;

    private MySqlConfig(Properties p, Profile profile) {
        this.profile = profile;
        host = required(p, "DB_HOST");
        if (!host.matches("[A-Za-z0-9.-]+")) throw invalid("DB_HOST");
        try {
            port = Integer.parseInt(required(p, "DB_PORT"));
        } catch (NumberFormatException e) {
            throw invalid("DB_PORT");
        }
        if (port < 1 || port > 65535) throw invalid("DB_PORT");
        schema = schema(required(p, "DB_NAME"));
        String peerKey = profile.release() ? "DB_RECOVERY_NAME" : "DB_TEST_NAME";
        testSchema = schema(required(p, peerKey));
        if (schema.equalsIgnoreCase(testSchema)) throw invalid(peerKey);
        user = required(p, "DB_USER");
        password = required(p, "DB_PASSWORD");
        if (profile != Profile.MIGRATION && (!(profile.release() ? RELEASE_INITIAL : DEPLOYMENT_INITIAL).equals(schema)
                || !(profile.release() ? RELEASE_CANDIDATE : DEPLOYMENT_CANDIDATE).equals(testSchema)
                || !profileUser(profile).equals(user))) throw invalid("deployment catalog or user");
        boolean loopback = host.equalsIgnoreCase("localhost") || host.equals("127.0.0.1");
        tls = p.getProperty("DB_SSL_MODE", loopback ? "REQUIRED" : "VERIFY_IDENTITY");
        if (!tls.equals("VERIFY_IDENTITY") && !(tls.equals("REQUIRED") && loopback))
            throw invalid("DB_SSL_MODE");
        trustStore = p.getProperty("DB_TRUSTSTORE_URL", "");
        trustPassword = p.getProperty("DB_TRUSTSTORE_PASSWORD", "");
        connectTimeout = timeout(p, "DB_CONNECT_TIMEOUT_MS", 5000);
        socketTimeout = timeout(p, "DB_SOCKET_TIMEOUT_MS", 20000);
    }

    /** File chọn bằng -Dminefield.mysql.config; biến môi trường DB_* ghi đè từng khóa. */
    public static MySqlConfig load() throws IOException {
        var file = Path.of(System.getProperty("minefield.mysql.config", "config/migration.local.properties"));
        var props = read(file, false);
        for (String key : new String[]{"DB_HOST","DB_PORT","DB_NAME","DB_TEST_NAME","DB_USER",
                "DB_PASSWORD","DB_SSL_MODE","DB_TRUSTSTORE_URL","DB_TRUSTSTORE_PASSWORD",
                "DB_CONNECT_TIMEOUT_MS","DB_SOCKET_TIMEOUT_MS"}) {
            String value = System.getenv(key);
            if (value != null) props.setProperty(key, value);
        }
        return from(props);
    }

    /** Profile kiểm chứng ứng dụng với account SQL hạn quyền, đọc riêng từ file local. */
    public static MySqlConfig loadRuntime() throws IOException { return deployment(Profile.RUNTIME, "runtime"); }

    /** Profile nạp candidate, chỉ đọc khi người vận hành chọn launcher recovery hạn quyền. */
    public static MySqlConfig loadRecovery() throws IOException { return deployment(Profile.RECOVERY, "recovery"); }

    /** Tìm thư mục hồ sơ phát hành độc lập với working directory của JAR hoặc EXE. */
    public static Path releaseHome() throws IOException {
        String override = System.getProperty("minefield.mysql.release.home");
        if (override != null) {
            var path = Path.of(override);
            if (path.isAbsolute()) return path.normalize();
            throw new IOException("The MySQL release home must be an absolute directory");
        }
        String local = System.getenv("LOCALAPPDATA");
        if (local == null || local.isBlank() || !Path.of(local).isAbsolute())
            throw new IOException("No local application data directory is available");
        return Path.of(local, "MinefieldAdventure", "mysql");
    }

    /** Chỉ đọc file runtime của vùng phát hành. */
    public static MySqlConfig loadReleaseRuntime(Path home) throws IOException {
        return new MySqlConfig(read(home.resolve("runtime.local.properties"), true), Profile.RELEASE_RUNTIME);
    }

    /** Chỉ đọc file cấp quyền nạp candidate của vùng phát hành. */
    public static MySqlConfig loadReleaseRecovery(Path home) throws IOException {
        return new MySqlConfig(read(home.resolve("recovery.local.properties"), true), Profile.RELEASE_RECOVERY);
    }

    private static MySqlConfig deployment(Profile profile, String name) throws IOException {
        var file = Path.of(System.getProperty("minefield.mysql." + name + ".config", "config/" + name + ".local.properties"));
        return new MySqlConfig(read(file, true), profile);
    }

    private static Properties read(Path file, boolean required) throws IOException {
        var props = new Properties();
        if (required && !Files.isRegularFile(file)) throw new IOException("Missing local MySQL deployment configuration");
        if (Files.exists(file)) {
            try (var in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                try {
                    props.load(in);
                } catch (IllegalArgumentException e) {
                    throw new IOException("Invalid MySQL properties file");
                }
            }
        }
        return props;
    }

    static MySqlConfig from(Properties p) { return new MySqlConfig(p, Profile.MIGRATION); }

    static MySqlConfig bootstrapOperator(int port, char[] password) {
        var settings = new Properties();
        settings.setProperty("DB_HOST", "127.0.0.1");
        settings.setProperty("DB_PORT", Integer.toString(port));
        settings.setProperty("DB_NAME", RELEASE_INITIAL);
        settings.setProperty("DB_TEST_NAME", "minefield_adventure_test");
        settings.setProperty("DB_USER", "minefield_dev");
        settings.setProperty("DB_PASSWORD", new String(password));
        return from(settings);
    }

    private static String profileUser(Profile profile) {
        return switch (profile) {
            case RUNTIME -> "minefield_app";
            case RECOVERY -> "minefield_recover";
            case RELEASE_RUNTIME -> "minefield_release_app";
            case RELEASE_RECOVERY -> "minefield_release_recover";
            case MIGRATION -> throw new IllegalArgumentException("Expected an application profile");
        };
    }

    private static int timeout(Properties p, String key, int fallback) {
        try {
            int value = Integer.parseInt(p.getProperty(key, Integer.toString(fallback)));
            if (value >= 1000 && value <= 120000) return value;
        } catch (NumberFormatException ignored) { }
        throw invalid(key);
    }

    private static String required(Properties p, String key) {
        String value = p.getProperty(key);
        if (value == null || value.isBlank()) throw invalid(key);
        return value;
    }

    private static String schema(String value) {
        if (!value.matches("[a-z][a-z0-9_]{0,63}")) throw invalid("DB_NAME/DB_TEST_NAME");
        return value;
    }

    private static IllegalArgumentException invalid(String key) {
        return new IllegalArgumentException("Invalid or missing MySQL setting: " + key);
    }
}
