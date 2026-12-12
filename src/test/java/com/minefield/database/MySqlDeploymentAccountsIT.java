package com.minefield.database;

import com.minefield.service.AccountService;
import com.minefield.service.Admin;
import com.minefield.service.MigrationBusinessFixture;
import com.minefield.dao.DifficultyDao;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** Chạy một lần trên cặp catalog fixture 11A.5c mới chuẩn bị. Chỉ đọc fixture 11A.5a. */
@EnabledIfSystemProperty(named = "minefield.deployment.it", matches = "true")
class MySqlDeploymentAccountsIT {
    private static final String INITIAL = MySqlConfig.DEPLOYMENT_INITIAL;
    private static final String CANDIDATE = MySqlConfig.DEPLOYMENT_CANDIDATE;
    private static final String PLAYER = "migration-fixture-player";
    private static final String ADMIN = "migration-fixture-admin";
    private static final char[] PASSWORD = "only-for-migration-integration-fixture".toCharArray();

    @TempDir Path directory;

    @Test void rejectsOperationsOutsideDeploymentGrants() throws Exception {
        var runtime = MySqlConfig.loadRuntime();
        var loader = MySqlConfig.loadRecovery();
        requireEndpoint(runtime);
        requireEndpoint(loader);
        try (var c = MySqlConnectionFactory.recovery(runtime, INITIAL).open()) {
            verifyDenials(c);
        }
        try (var c = MySqlConnectionFactory.recovery(loader, CANDIDATE).open()) {
            denied(c, "SELECT version FROM minefield_adventure.schema_history");
            denied(c, "UPDATE admin_logs SET reason=reason WHERE FALSE");
            denied(c, "DELETE FROM admin_logs WHERE FALSE");
            denied(c, "UPDATE game_sessions SET rank_eligible=rank_eligible WHERE FALSE");
        }
    }

    @Test void verifiesRuntimePrivilegesAndRecoversViaDedicatedWriter() throws Exception {
        var sqlite = Path.of(System.getProperty("minefield.deployment.fixture"));
        var copy = Files.copy(sqlite, directory.resolve("fixture.db"));
        var runtime = MySqlConfig.loadRuntime();
        var loader = MySqlConfig.loadRecovery();
        var front = MySqlConnectionFactory.recovery(runtime, INITIAL);
        var alternate = MySqlConnectionFactory.recovery(runtime, CANDIDATE);
        var operator = MySqlConfig.load();
        requireEndpoint(runtime);
        requireEndpoint(loader);
        requireEndpoint(operator);
        new MySqlMigration(front).verifyReady();
        new MySqlMigration(alternate).verifyReady();
        assertThrows(SQLException.class, () -> new MySqlMigration(front).initialize());
        try (var c = front.open()) {
            assertEquals(1370, rejectedSql(c, "SELECT minefield_adventure_deploy.v001_triggers_json()").getErrorCode());
        }

        var original = new MySqlBackupArchive(MySqlConnectionFactory.staging(operator, "minefield_adventure_stage_fixture"))
                .backup(directory, 0);
        var writer = MySqlConnectionFactory.recovery(loader, INITIAL);
        new MySqlBackupArchive(writer).restore(original);
        MigrationBusinessFixture.verify(copy, front);
        try (var c = front.open()) { verifyGameplayTriggers(c); }

        var routeDir = Files.createDirectory(directory.resolve("route"));
        var route = new MySqlRecoveryRoute(runtime, loader, routeDir, INITIAL, CANDIDATE);
        var accounts = new AccountService(route);
        var player = accounts.login(PLAYER, PASSWORD);
        var admin = accounts.login(ADMIN, PASSWORD);
        assertNotNull(accounts.admin().dashboard(admin, Admin.Range.all()));
        assertThrows(AccountService.Rejected.class,
                () -> accounts.admin().dashboard(player, Admin.Range.all()));
        var backup = accounts.admin().mysqlBackups();
        assertThrows(AccountService.Rejected.class, () -> backup.backup(player, directory));
        var snapshot = backup.backup(admin, directory);
        assertEquals(original.manifest().digest(), snapshot.manifest().digest());
        assertEquals(23, snapshot.manifest().rows().size());
        assertThrows(java.io.IOException.class, () -> new MySqlBackupArchive(alternate).restore(snapshot));

        String login = "lp_" + UUID.randomUUID().toString().substring(0, 12);
        char[] password = UUID.randomUUID().toString().toCharArray();
        accounts.create(login, password, false);
        var fresh = accounts.login(login, password);
        accounts.language(fresh, "en");
        assertEquals("en", accounts.language(fresh));
        var difficulty = new DifficultyDao(front).presets().get("BEGINNER");
        var day = Clock.fixed(Instant.parse("2026-11-29T16:59:05Z"), ZoneOffset.UTC);
        accounts.games().daily(fresh, day, difficulty);
        accounts.games().daily(fresh, day, difficulty);
        long id = accounts.admin().users(admin, new Admin.UserFilter(login, Admin.AccountState.ALL,
                "PLAYER", Admin.UserSort.LOGIN, 0)).rows().get(0).id();
        accounts.admin().setLocked(admin, id, true, "11A.5c fixture privilege check");
        assertThrows(AccountService.Rejected.class, () -> accounts.profile(fresh));
        accounts.admin().setLocked(admin, id, false, "11A.5c fixture privilege check");

        var restored = backup.restore(admin, snapshot, "11A.5c delegated candidate restore");
        assertEquals(CANDIDATE, restored.state().catalog());
        assertEquals(1, restored.state().generation());
        assertThrows(AccountService.Rejected.class, () -> accounts.profile(player));
        assertEquals(snapshot.manifest().digest(), new MySqlBackupArchive(alternate).backup(directory, 0).manifest().digest());
        assertNotNull(new AccountService(front).login(login, password));
        assertThrows(AccountService.Rejected.class, () -> accounts.login(login, password));
        MigrationBusinessFixture.verify(copy, alternate);
    }

    private static void requireEndpoint(MySqlConfig config) {
        assertEquals(Integer.getInteger("minefield.deployment.fixture.port", 3306), config.port);
        assertEquals("127.0.0.1", config.host);
    }

    private static void verifyDenials(Connection c) throws SQLException {
        try (var query = c.createStatement(); var result = query.executeQuery("SHOW GRANTS")) {
            while (result.next()) {
                String grant = result.getString(1);
                assertTrue(grant.startsWith("GRANT USAGE ON *.*") || grant.matches(
                        "GRANT (?:SELECT|INSERT|UPDATE(?: \\(`day`\\))?|DELETE|SHOW VIEW)"
                        + "(?:, (?:SELECT|INSERT|UPDATE(?: \\(`day`\\))?|DELETE|SHOW VIEW))* ON `"
                        + "(?:minefield_adventure_restore_lp_test|minefield_adventure_restore_lp_candidate|minefield_adventure_deploy)"
                        + "`\\.`[a-z0-9_]+` TO .+"));
                assertFalse(grant.contains("GRANT OPTION"));
            }
        }
        String sentinel = "lp_denial_" + UUID.randomUUID().toString().replace("-", "");
        denied(c, "CREATE DATABASE " + sentinel);
        denied(c, "DROP DATABASE " + sentinel);
        denied(c, "CREATE TABLE " + sentinel + " (id INT)");
        denied(c, "ALTER TABLE " + sentinel + " ADD COLUMN value INT");
        denied(c, "DROP TABLE " + sentinel);
        denied(c, "SHOW CREATE TRIGGER keep_disqualified");
        // Với binary log, máy chủ có thể từ chối CREATE TRIGGER tại cổng 1419 trước khi kiểm quyền bảng.
        var trigger = rejectedSql(c, "CREATE TRIGGER " + sentinel + " BEFORE INSERT ON admin_logs FOR EACH ROW SET @unprivileged=1");
        assertTrue(Set.of(1142, 1227, 1419).contains(trigger.getErrorCode()),
                () -> "Unexpected CREATE TRIGGER rejection: " + trigger.getErrorCode());
        denied(c, "CREATE USER '" + sentinel.substring(0, 30) + "'@'127.0.0.1' ACCOUNT LOCK");
        denied(c, "GRANT SELECT ON " + INITIAL + ".schema_history TO 'minefield_app'@'127.0.0.1'");
        denied(c, "SELECT version FROM minefield_adventure.schema_history");
        denied(c, "UPDATE admin_logs SET reason=reason WHERE FALSE");
        denied(c, "DELETE FROM admin_logs WHERE FALSE");
        try (var q = c.createStatement(); var row = q.executeQuery("SHOW SESSION STATUS LIKE 'Ssl_version'")) {
            assertTrue(row.next() && Set.of("TLSv1.2", "TLSv1.3").contains(row.getString(2)));
        }
    }

    private static void denied(Connection c, String sql) {
        var error = rejectedSql(c, sql);
        assertTrue(Set.of(1044, 1142, 1143, 1227).contains(error.getErrorCode()),
                () -> "Expected an authorization error, got " + error.getErrorCode());
    }

    private static SQLException rejectedSql(Connection c, String sql) {
        return assertThrows(SQLException.class, () -> {
            try (var q = c.createStatement()) { q.execute(sql); }
        });
    }

    private static void verifyGameplayTriggers(Connection c) throws SQLException {
        c.setAutoCommit(false);
        try (var q = c.createStatement()) {
            assertEquals("45000", assertThrows(SQLException.class, () -> q.executeUpdate(
                    "UPDATE game_sessions SET rank_eligible=1 WHERE rank_eligible=0 LIMIT 1")).getSQLState());
            assertEquals(1, q.executeUpdate("""
                    UPDATE game_sessions SET rank_exclusion='11A.5c rollback probe'
                    WHERE rank_exclusion IS NULL ORDER BY sequence LIMIT 1
                    """));
            assertEquals("45000", assertThrows(SQLException.class, () -> q.executeUpdate(
                    "UPDATE game_sessions SET rank_exclusion=NULL WHERE rank_exclusion='11A.5c rollback probe'")).getSQLState());
        } finally {
            c.rollback();
        }
    }
}
