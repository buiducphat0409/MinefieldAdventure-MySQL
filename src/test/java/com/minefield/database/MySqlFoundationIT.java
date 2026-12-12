package com.minefield.database;

import com.google.gson.Gson;
import com.minefield.adventure.AdventureLevel;
import com.minefield.adventure.Campaign;
import org.junit.jupiter.api.Test;

import java.net.ServerSocket;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class MySqlFoundationIT {
    private static final int TEST_PORT = Integer.getInteger("minefield.mysql.it.port", 3306);
    private static final String TEST_URL = "jdbc:mysql://127.0.0.1:" + TEST_PORT + "/minefield_adventure_test";
    private static final String ACCOUNT = "minefield_dev@127.0.0.1";

    private final MySqlConnectionFactory test = new MySqlConnectionFactory(MySqlConfig.load(), true);

    MySqlFoundationIT() throws Exception {}

    private Connection fixture() throws SQLException {
        assertEquals(TEST_URL, test.url());
        Connection c = test.open();
        try {
            assertEquals("minefield_adventure_test", c.getCatalog());
            assertEquals(ACCOUNT, scalar(c, "SELECT CURRENT_USER()"));
            c.setAutoCommit(false);
            return c;
        } catch (SQLException | AssertionError e) {
            c.close();
            throw e;
        }
    }

    @Test
    void validatesRequiredSettingsAndProtectsErrorMessages() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> MySqlConfig.from(new Properties()));
        Properties p = settings();
        p.setProperty("DB_HOST", "localhost/?password=should-not-appear");
        var error = assertThrows(IllegalArgumentException.class, () -> MySqlConfig.from(p));
        assertFalse(error.getMessage().contains("should-not-appear"));
        p.setProperty("DB_HOST", "127.0.0.1");
        p.setProperty("DB_SSL_MODE", "DISABLED");
        assertThrows(IllegalArgumentException.class, () -> MySqlConfig.from(p));
    }

    @Test
    void authenticatesBothSchemasOverTlsAndClosesConnection() throws Exception {
        for (boolean useTest : new boolean[]{true, false}) {
            var factory = new MySqlConnectionFactory(MySqlConfig.load(), useTest);
            var c = factory.open();
            try (c) {
                assertTrue(scalar(c, "SELECT VERSION()").startsWith("8.0.46"));
                assertEquals(ACCOUNT, scalar(c, "SELECT CURRENT_USER()"));
                assertEquals(factory.schema(), scalar(c, "SELECT DATABASE()"));
                assertTrue(Integer.parseInt(scalar(c, "SELECT CONNECTION_ID()")) > 0);
                assertEquals("utf8mb4", scalar(c, "SELECT @@character_set_connection"));
                assertEquals("+00:00", scalar(c, "SELECT @@session.time_zone"));
                assertEquals(Connection.TRANSACTION_READ_COMMITTED, c.getTransactionIsolation());
                try (var s = c.createStatement(); var rows = s.executeQuery("SHOW SESSION STATUS LIKE 'Ssl_cipher'")) {
                    assertTrue(rows.next());
                    assertFalse(rows.getString(2).isBlank());
                }
            }
            assertTrue(c.isClosed());
        }
    }

    @Test
    void rejectsWrongPasswordAndUsesBoundedNetworkTimeout() throws Exception {
        var p = settings();
        p.setProperty("DB_PASSWORD", "known-invalid-credential-" + java.util.UUID.randomUUID());
        var wrongPassword = new MySqlConnectionFactory(MySqlConfig.from(p), true);
        var denied = assertThrows(SQLException.class, wrongPassword::open);
        assertEquals(1045, denied.getErrorCode());
        assertFalse(denied.getMessage().contains("known-invalid-credential"));
        try (var silentServer = new ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress())) {
            p.setProperty("DB_PORT", Integer.toString(silentServer.getLocalPort()));
            var stalled = new MySqlConnectionFactory(MySqlConfig.from(p), true);
            assertTimeoutPreemptively(Duration.ofSeconds(27), () -> assertThrows(SQLException.class, stalled::open));
        }
        int closedPort;
        try (var listener = new ServerSocket(0)) { closedPort = listener.getLocalPort(); }
        p.setProperty("DB_PORT", Integer.toString(closedPort));
        var offline = new MySqlConnectionFactory(MySqlConfig.from(p), true);
        assertTimeoutPreemptively(Duration.ofSeconds(8), () -> assertThrows(SQLException.class, offline::open));
    }

    @Test
    void requiresServerIdentityWhenConfiguredAndReportsUnknownSchema() throws Exception {
        var p = settings();
        p.setProperty("DB_SSL_MODE", "VERIFY_IDENTITY");
        // Truststore local intentionally absent. The public JVM trust roots do not trust the local certificate.
        var actual = MySqlConfig.load();
        p.setProperty("DB_PASSWORD", actual.password);
        var noTrust = new MySqlConnectionFactory(MySqlConfig.from(p), true);
        assertThrows(SQLException.class, noTrust::open);
        p.setProperty("DB_NAME", "mf_absent_" + java.util.UUID.randomUUID().toString().replace("-", ""));
        p.remove("DB_SSL_MODE");
        var missing = new MySqlConnectionFactory(MySqlConfig.from(p), false);
        // With schema-scoped grants the server can deny access before disclosing its existence.
        assertTrue(java.util.Set.of(1044, 1049).contains(assertThrows(SQLException.class, missing::open).getErrorCode()));
    }

    @Test
    void baselineAndSeedsMatchTheReleasedCatalog() throws Exception {
        try (var c = fixture()) {
            assertEquals("23", scalar(c, """
                    SELECT COUNT(*) FROM information_schema.tables
                    WHERE table_schema=DATABASE() AND engine='InnoDB'
                      AND table_collation='utf8mb4_0900_bin' AND table_name<>'schema_history'
                    """));
            assertEquals("25", scalar(c, "SELECT COUNT(*) FROM schema_history WHERE version=1 AND state='DONE' AND description<>'triggers'"));
            assertEquals("1", scalar(c, "SELECT COUNT(DISTINCT checksum) FROM schema_history"));
            assertEquals("7", scalar(c, "SELECT COUNT(*) FROM game_modes"));
            assertEquals("4", scalar(c, "SELECT COUNT(*) FROM difficulty_levels"));
            assertEquals("5", scalar(c, "SELECT COUNT(*) FROM adventure_worlds"));
            assertEquals("30", scalar(c, "SELECT COUNT(*) FROM adventure_levels WHERE active=1"));
            assertEquals("8", scalar(c, "SELECT COUNT(*) FROM items"));
            assertEquals("8", scalar(c, "SELECT COUNT(*) FROM shop_items"));
            assertEquals("55", scalar(c, "SELECT COUNT(*) FROM achievements"));
            assertEquals("7", scalar(c, "SELECT COUNT(*) FROM missions WHERE period='DAY'"));
            assertEquals("6", scalar(c, "SELECT COUNT(*) FROM missions WHERE period='WEEK'"));
            try (var s = c.createStatement(); var r = s.executeQuery("SELECT id,map_json FROM adventure_levels ORDER BY id")) {
                for (var stage : Campaign.route()) {
                    assertTrue(r.next());
                    assertEquals(stage.slot(), r.getInt(1));
                    assertEquals(stage.level(), new Gson().fromJson(r.getString(2), AdventureLevel.class));
                }
                assertFalse(r.next());
            }
            assertEquals("1", scalar(c, """
                    SELECT COUNT(*) FROM information_schema.views WHERE table_schema=DATABASE()
                      AND table_name='analytics_sessions' AND security_type='INVOKER'
                    """));
            c.rollback();
        }
    }

    @Test
    void checksUsernameForeignKeysNumericBoundsAndGeneratedKeys() throws Exception {
        try (var c = fixture(); var s = c.createStatement()) {
            String username = "MfIT_" + Long.toUnsignedString(System.nanoTime());
            long user = user(c, username);
            assertTrue(user > 0);
            assertEquals(1062, reject(s, "INSERT INTO users(username,password_hash,role) VALUES ('"
                    + username.toLowerCase(java.util.Locale.ROOT) + "','test-digest','PLAYER')"));
            assertEquals(1452, reject(s, """
                    INSERT INTO user_profiles(user_id,display_name) VALUES(-1,'Không tồn tại')
                    """));
            assertEquals(3819, reject(s, "INSERT INTO user_profiles(user_id,display_name,gold) VALUES("
                    + user + ",'Người chơi',-1)"));
            execute(s, "INSERT INTO user_profiles(user_id,display_name) VALUES(" + user + ",'Người chơi Việt')");
            assertEquals("Người chơi Việt", scalar(c, "SELECT display_name FROM user_profiles WHERE user_id=" + user));
            c.rollback();
            assertEquals("0", scalar(c, "SELECT COUNT(*) FROM users WHERE id=" + user));
        }
    }

    @Test
    void enforcesPartialUniquenessAndValidatesSnapshotAndAnalytics() throws Exception {
        try (var c = fixture(); var s = c.createStatement()) {
            long user = user(c, "mf_" + Long.toUnsignedString(System.nanoTime()));
            String day = "2099-03-01";
            execute(s, "INSERT INTO daily_challenges VALUES('" + day + "','BEGINNER','{}',1,40,1)");
            String a = session(s, user, day, 1);
            assertEquals(1062, assertThrows(SQLException.class, () -> session(s, user, day, 1)).getErrorCode());
            String b = session(s, user, day, 0);
            String third = session(s, user, day, 0);
            assertEquals("DAILY_PRACTICE", scalar(c, "SELECT rejection FROM analytics_sessions WHERE id='" + b + "'"));
            assertEquals("RULES", scalar(c, "SELECT rejection FROM analytics_sessions WHERE id='" + a + "'"));
            assertTrue(Long.parseLong(scalar(c, "SELECT sequence FROM game_sessions WHERE id='" + third + "'"))
                    > Long.parseLong(scalar(c, "SELECT sequence FROM game_sessions WHERE id='" + b + "'")));
            assertEquals(1062, reject(s, """
                    INSERT INTO adventure_levels(world_id,level_key,version,position,name,map_json,active)
                    VALUES(1,'forest',200,1,'Trùng','{}',1)
                    """));
            assertEquals(1062, reject(s, """
                    INSERT INTO adventure_levels(world_id,level_key,version,position,name,map_json,active)
                    VALUES(1,'mf_other',1,1,'Trùng vị trí','{}',1)
                    """));
            execute(s, """
                    INSERT INTO adventure_levels(world_id,level_key,version,position,name,map_json,draft)
                    VALUES(1,'forest',200,1,'Nháp','{}',1)
                    """);
            assertEquals(1062, reject(s, """
                    INSERT INTO adventure_levels(world_id,level_key,version,position,name,map_json,draft)
                    VALUES(1,'forest',201,1,'Nháp thứ hai','{}',1)
                    """));
            String snapshot = "{\"layout\":\"" + "Việt".repeat(80_000) + "\"}";
            try (var p = c.prepareStatement("INSERT INTO saved_games(session_id,revision,snapshot_json) VALUES(?,0,?)")) {
                p.setString(1, b);
                p.setString(2, snapshot);
                assertEquals(1, p.executeUpdate());
            }
            assertEquals(snapshot, scalar(c, "SELECT snapshot_json FROM saved_games WHERE session_id='" + b + "'"));
            c.rollback();
        }
    }

    @Test
    void requiresAllTriggersAndCanReplayCompletedMigration() throws Exception {
        assertEquals(TEST_URL, test.url());
        new MySqlMigration(test).initialize();
        try (var c = fixture(); var s = c.createStatement()) {
            assertEquals("26", scalar(c, "SELECT COUNT(*) FROM schema_history WHERE state='DONE'"));
            assertEquals("4", scalar(c, "SELECT COUNT(*) FROM information_schema.triggers WHERE trigger_schema=DATABASE()"));
            long user = user(c, "mf_" + Long.toUnsignedString(System.nanoTime()));
            execute(s, "INSERT INTO daily_challenges VALUES('2099-03-02','BEGINNER','{}',1,40,1)");
            String id = session(s, user, "2099-03-02", 0);
            execute(s, "UPDATE game_sessions SET rank_eligible=0, rank_exclusion='TEST' WHERE id='" + id + "'");
            assertEquals(1644, reject(s, "UPDATE game_sessions SET rank_eligible=1 WHERE id='" + id + "'"));
            assertEquals(1644, reject(s, "UPDATE game_sessions SET rank_exclusion=NULL WHERE id='" + id + "'"));
            execute(s, "INSERT INTO admin_logs(admin_id,action,target,reason) VALUES(" + user + ",'TEST','TEST','TEST')");
            assertEquals(1644, reject(s, "UPDATE admin_logs SET reason='changed' WHERE admin_id=" + user));
            assertEquals(1644, reject(s, "DELETE FROM admin_logs WHERE admin_id=" + user));
            c.rollback();
        }
    }


    @Test
    void rejectsNewerVersionAndTamperedJournal() throws Exception {
        var migration = new MySqlMigration(test);
        try (var c = fixture(); var s = c.createStatement()) {
            String checksum = scalar(c, "SELECT checksum FROM schema_history WHERE version=1 AND step=1");
            try {
                execute(s, "UPDATE schema_history SET checksum=REPEAT('0',64) WHERE version=1 AND step=1");
                c.commit();
                assertTrue(assertThrows(SQLException.class, migration::initialize).getMessage().contains("checksum"));
            } finally {
                try (var p = c.prepareStatement("UPDATE schema_history SET checksum=? WHERE version=1 AND step=1")) {
                    p.setString(1, checksum);
                    p.executeUpdate();
                    c.commit();
                }
            }
            try {
                execute(s, "UPDATE schema_history SET version=99999 WHERE version=1 AND step=1");
                c.commit();
                assertTrue(assertThrows(SQLException.class, migration::initialize).getMessage().contains("Unsupported"));
            } finally {
                execute(s, "UPDATE schema_history SET version=1 WHERE version=99999 AND step=1");
                c.commit();
            }
        }
    }

    @Test
    void refusesUnexpectedObjectAndReleasesAdvisoryLock() throws Exception {
        var migration = new MySqlMigration(test);
        try (var c = fixture(); var s = c.createStatement()) {
            execute(s, "CREATE TABLE mf_11a2_drift_fixture(id INT PRIMARY KEY) ENGINE=InnoDB");
            try {
                assertTrue(assertThrows(SQLException.class, migration::initialize).getMessage().contains("unmanaged"));
                var hash = java.security.MessageDigest.getInstance("SHA-256");
                String hex = java.util.HexFormat.of().formatHex(hash.digest(test.schema()
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8)));
                assertEquals("1", scalar(c, "SELECT IS_FREE_LOCK('minefield:migration:" + hex.substring(0, 40) + "')"));
            } finally {
                execute(s, "DROP TABLE mf_11a2_drift_fixture");
            }
        }
    }

    @Test
    void commitsAndPreservesCatalogEditsAcrossAnotherMigrationAttempt() throws Exception {
        try (var c = fixture(); var s = c.createStatement()) {
            long price = Long.parseLong(scalar(c, "SELECT price FROM shop_items WHERE item_code='shield'"));
            long changed = price + 1;
            try {
                execute(s, "UPDATE shop_items SET price=" + changed + " WHERE item_code='shield'");
                c.commit();
                var migration = new MySqlMigration(test);
                try {
                    migration.initialize();
                } catch (SQLException e) {
                    // Exercise journal idempotency even when the operator still needs to install the triggers.
                    assertEquals(1419, e.getErrorCode());
                }
                try (var reader = fixture()) {
                    assertEquals(Long.toString(changed), scalar(reader, "SELECT price FROM shop_items WHERE item_code='shield'"));
                    reader.rollback();
                }
            } finally {
                execute(s, "UPDATE shop_items SET price=" + price + " WHERE item_code='shield' AND price=" + changed);
                c.commit();
            }
        }
    }

    private Properties settings() throws Exception {
        var conf = MySqlConfig.load();
        var p = new Properties();
        p.setProperty("DB_HOST", conf.host);
        p.setProperty("DB_PORT", Integer.toString(conf.port));
        p.setProperty("DB_NAME", conf.schema);
        p.setProperty("DB_TEST_NAME", conf.testSchema);
        p.setProperty("DB_USER", conf.user);
        p.setProperty("DB_PASSWORD", "invalid");
        return p;
    }

    private static long user(Connection c, String name) throws SQLException {
        try (var s = c.prepareStatement("INSERT INTO users(username,password_hash,role) VALUES(?,'test-digest','PLAYER')",
                Statement.RETURN_GENERATED_KEYS)) {
            s.setString(1, name);
            s.executeUpdate();
            try (var r = s.getGeneratedKeys()) { assertTrue(r.next()); return r.getLong(1); }
        }
    }

    private static String session(Statement sql, long user, String day, int official) throws SQLException {
        String id = java.util.UUID.randomUUID().toString();
        execute(sql, """
                INSERT INTO game_sessions(id,user_id,mode,difficulty,daily_day,official_attempt,status,
                seed,rules_version,generator_version,initial_json,rank_eligible)
                VALUES('%s',%d,'DAILY','BEGINNER','%s',%d,'PLAYING',1,1,1,'{}',1)
                """.formatted(id, user, day, official));
        return id;
    }

    private static void execute(Statement sql, String ddl) throws SQLException { sql.executeUpdate(ddl); }

    private static int reject(Statement sql, String query) {
        return assertThrows(SQLException.class, () -> execute(sql, query)).getErrorCode();
    }

    private static String scalar(Connection c, String query) throws SQLException {
        try (var s = c.createStatement(); var r = s.executeQuery(query)) {
            assertTrue(r.next());
            return r.getString(1);
        }
    }
}
