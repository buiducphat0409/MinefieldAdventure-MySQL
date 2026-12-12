package com.minefield.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Mỗi thao tác giữ một Connection và tự đóng bằng try-with-resources. */
public final class MySqlConnectionFactory {
    private final MySqlConfig config;
    private final String schema;
    private final boolean recovery;

    public MySqlConnectionFactory(MySqlConfig config, boolean test) {
        this(config, test ? config.testSchema : config.schema, false);
    }

    private MySqlConnectionFactory(MySqlConfig config, String schema, boolean recovery) {
        if (config.profile == MySqlConfig.Profile.RELEASE_RECOVERY && !MySqlConfig.RELEASE_CANDIDATE.equals(schema))
            throw new IllegalArgumentException("The release recovery account can only open its candidate");
        this.config = config;
        this.schema = schema;
        this.recovery = recovery;
    }

    /** Hai catalog cách ly cho ảnh bàn giao và fixture nghiệp vụ tại máy local. */
    public static MySqlConnectionFactory staging(MySqlConfig config, String schema) {
        if (config.profile != MySqlConfig.Profile.MIGRATION
                || !("minefield_adventure_stage".equals(schema) || "minefield_adventure_stage_fixture".equals(schema))
                || schema.equals(config.schema) || schema.equals(config.testSchema)
                || !("127.0.0.1".equals(config.host) || "localhost".equalsIgnoreCase(config.host))) {
            throw new IllegalArgumentException("Expected a dedicated, local MySQL staging schema");
        }
        return new MySqlConnectionFactory(config, schema, false);
    }

    String endpoint() { return config.host + ":" + config.port + "/" + schema; }

    /** Catalog riêng đã provision cho diễn tập recovery ở máy local. */
    public static MySqlConnectionFactory recovery(MySqlConfig config, String schema) {
        if (!(config.profile == MySqlConfig.Profile.MIGRATION
                ? schema.matches("minefield_adventure_restore_[a-z][a-z0-9_]{0,30}")
                    && !schema.equals(config.schema) && !schema.equals(config.testSchema)
                : schema.equals(config.schema) || schema.equals(config.testSchema))
                || !("127.0.0.1".equals(config.host) || "localhost".equalsIgnoreCase(config.host))) {
            throw new IllegalArgumentException("Expected a local recovery catalog");
        }
        return new MySqlConnectionFactory(config, schema, true);
    }

    boolean isRecovery() { return recovery && (config.profile == MySqlConfig.Profile.MIGRATION || config.profile.writer()); }

    boolean deploymentProfile() { return config.profile != MySqlConfig.Profile.MIGRATION; }

    boolean releaseProfile() { return config.profile.release(); }

    public boolean usesReleaseRegistration() { return config.profile == MySqlConfig.Profile.RELEASE_RUNTIME; }

    public boolean isBootstrapOperator() {
        return config.profile == MySqlConfig.Profile.MIGRATION
                && "minefield_dev".equals(config.user) && "127.0.0.1".equals(config.host)
                && (MySqlConfig.RELEASE_INITIAL.equals(schema) || "minefield_adventure_test".equals(schema));
    }

    /** Kiểm toàn bộ danh mục quyền của chính danh tính SQL, gồm quyền thừa và quyền thiếu. */
    public void verifyReleaseAccountGrants() throws SQLException {
        if (!releaseProfile()) return;
        String profile = usesReleaseRegistration() ? "runtime" : "recovery";
        String identity = deploymentIdentity();
        try (var connection = open(); var query = connection.createStatement()) {
            String activeRoles;
            try (var row = query.executeQuery("SELECT CURRENT_USER(), CURRENT_ROLE()")) {
                if (!row.next() || !identity.equals(row.getString(1))) throw accountGrantsNotReady();
                activeRoles = row.getString(2);
            }
            var grants = new java.util.ArrayList<String>();
            try (var rows = query.executeQuery("SHOW GRANTS")) {
                while (rows.next()) grants.add(rows.getString(1));
            }
            if (!ReleaseGrantPolicy.matches(profile, identity, activeRoles, grants)) throw accountGrantsNotReady();
        }
    }

    private static SQLException accountGrantsNotReady() {
        return new SQLException("MySQL release account privileges differ from the approved policy", "42000", 1142);
    }

    String deploymentIdentity() { return config.user + "@127.0.0.1"; }

    boolean allowsArchiveSource(String source) {
        if (releaseProfile()) return config.schema.equals(source) || config.testSchema.equals(source);
        return config.schema.equals(source) || config.testSchema.equals(source)
                || "minefield_adventure_stage".equals(source) || "minefield_adventure_stage_fixture".equals(source)
                || (source != null && source.matches("minefield_adventure_restore_[a-z][a-z0-9_]{0,30}"));
    }

    boolean isStaging() { return !schema.equals(config.schema) && !schema.equals(config.testSchema); }

    public String schema() { return schema; }

    String url() { return "jdbc:mysql://" + config.host + ":" + config.port + "/" + schema; }

    public Connection open() throws SQLException {
        var options = new Properties();
        options.setProperty("user", config.user);
        options.setProperty("password", config.password);
        options.setProperty("sslMode", config.tls);
        options.setProperty("allowPublicKeyRetrieval", "false");
        options.setProperty("autoReconnect", "false");
        options.setProperty("allowMultiQueries", "false");
        options.setProperty("connectTimeout", Integer.toString(config.connectTimeout));
        options.setProperty("socketTimeout", Integer.toString(config.socketTimeout));
        options.setProperty("connectionTimeZone", "+00:00");
        options.setProperty("forceConnectionTimeZoneToSession", "true");
        options.setProperty("characterEncoding", "UTF-8");
        if (!config.trustStore.isEmpty()) {
            options.setProperty("trustCertificateKeyStoreUrl", config.trustStore);
            options.setProperty("trustCertificateKeyStoreType", "PKCS12");
            options.setProperty("trustCertificateKeyStorePassword", config.trustPassword);
        }
        try {
            var connection = DriverManager.getConnection(url(), options);
            try {
                connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
                return connection;
            } catch (SQLException e) {
                try { connection.close(); } catch (SQLException ignored) { }
                throw e;
            }
        } catch (SQLException e) {
            String detail = switch (e.getErrorCode()) {
                case 1044, 1045 -> "authentication or access denied";
                case 1049 -> "schema does not exist";
                default -> "server, network or TLS connection failed";
            };
            // Giữ mã lỗi để chẩn đoán mà không mang chuỗi cấu hình từ driver vào log.
            throw new SQLException("MySQL: " + detail, e.getSQLState(), e.getErrorCode());
        }
    }
}
