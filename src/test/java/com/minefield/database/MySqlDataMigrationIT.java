package com.minefield.database;

import static com.minefield.database.MySqlDataMigration.Mode.*;
import static com.minefield.database.MySqlDataMigration.State.*;
import static org.junit.jupiter.api.Assertions.*;

import com.minefield.service.MigrationBusinessFixture;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

class MySqlDataMigrationIT {
    @TempDir Path temporary;

    @Test void readOnlyDryRunReportsTargetConflictsWithoutChangingItsDigest() throws Exception {
        var factory = new MySqlConnectionFactory(MySqlConfig.load(), true);
        assertEquals("minefield_adventure_test", factory.schema());
        var db = fresh();
        try (var target = factory.open(); var q = target.createStatement();
             var accounts = q.executeQuery("SELECT id,username FROM users ORDER BY id LIMIT 1");
             var c = db.open(); var insert = c.prepareStatement(
                     "INSERT INTO users(id,username,password_hash,role) VALUES(?,?,'test','PLAYER')")) {
            assertTrue(accounts.next(), "Expected a populated test schema from 11A.4");
            insert.setLong(1, accounts.getLong(1));
            insert.setString(2, "migration-source-pk-conflict");
            insert.executeUpdate();
            insert.setLong(1, 1000000000L);
            insert.setString(2, accounts.getString(2));
            insert.executeUpdate();
        }
        var migration = new MySqlDataMigration(factory);
        String hash = DatabaseArchive.sha(db.path());
        var first = run(migration, DRY_RUN, db.path());
        var second = run(migration, STATUS, db.path());
        assertEquals(BLOCKED, first.state());
        assertTrue(first.issues().stream().anyMatch(s -> s.contains("primary key/UUID")), first.issues().toString());
        assertTrue(first.issues().stream().anyMatch(s -> s.contains("index username")), first.issues().toString());
        assertEquals(first.targetHash(), second.targetHash());
        assertEquals(hash, DatabaseArchive.sha(db.path()));
    }

    @Test void checksRepresentabilityBeforeAnyDatabaseWrite() throws Exception {
        var factory = new MySqlConnectionFactory(MySqlConfig.load(), true);
        var db = fresh();
        try (var c = db.open(); var s = c.createStatement()) {
            s.execute("INSERT INTO users(id,username,password_hash,role) VALUES(123,'Tên Unicode','fixture','PLAYER')");
            s.execute("INSERT INTO users(id,username,password_hash,role,created_at) "
                    + "VALUES(124,'date-fixture','fixture','PLAYER','2026-11-30T12:13:14.1234567Z')");
            s.execute("INSERT INTO game_sessions(id,user_id,mode,status,seed,rules_version,generator_version,initial_json) "
                    + "VALUES('malformed-uuid',123,'CUSTOM','READY',1,1,1,'{}')");
        }
        var result = run(new MySqlDataMigration(factory), DRY_RUN, db.path());
        assertEquals(BLOCKED, result.state());
        assertTrue(result.issues().stream().anyMatch(s -> s.contains("users.username row#1")));
        assertTrue(result.issues().stream().anyMatch(s -> s.contains("users.created_at row#2") && s.contains("precision")));
        assertTrue(result.issues().stream().anyMatch(s -> s.contains("game_sessions.id row#1") && s.contains("UUID")));
    }

    @Test void refusesMainAndTestBeforeOpeningAWriteConnection() throws Exception {
        var config = MySqlConfig.load();
        assertThrows(IllegalArgumentException.class, () -> MySqlConnectionFactory.staging(config, config.schema));
        assertThrows(IllegalArgumentException.class, () -> MySqlConnectionFactory.staging(config, config.testSchema));
        try (var source = SqliteMigrationSource.open(fresh().path())) {
            for (boolean test : List.of(false, true)) {
                var migration = new MySqlDataMigration(new MySqlConnectionFactory(config, test));
                assertThrows(IllegalArgumentException.class,
                        () -> migration.run(IMPORT, source, source.hash(), "0".repeat(64)));
            }
        }
    }

    @Test @EnabledIfSystemProperty(named = "minefield.migration.fixture", matches = ".+")
    @EnabledIfSystemProperty(named = "minefield.migration.fresh.profile", matches = ".+")
    void importsPristineSeedAcrossRollbackCrashAndUnknownCommit() throws Exception {
        var profile = Path.of(System.getProperty("minefield.migration.fresh.profile")).toRealPath();
        var factory = freshFixture(profile);
        new MySqlMigration(factory).initialize();
        var snapshot = MigrationBusinessFixture.snapshot(Path.of(System.getProperty("minefield.migration.fixture")));
        var migration = new MySqlDataMigration(factory);
        var plan = run(migration, DRY_RUN, snapshot);
        assertEquals(READY_TO_IMPORT, plan.state(), "Fault cases require pristine seed");
        assertEquals(23, plan.tables().size());
        assertTrue(plan.tables().stream().allMatch(c -> c.source() > 0), plan.tables().toString());
        assertEquals(DIFFERENT, run(migration, VALIDATE, snapshot).state());
        assertThrows(IOException.class, () -> upload(migration, snapshot, plan.sourceHash(), "0".repeat(64)));
        assertThrows(IOException.class, () -> upload(migration, snapshot, "0".repeat(64), plan.token()));
        var failed = new MySqlDataMigration(factory, phase -> {
            if (phase.equals("game_moves")) throw new SQLException("forced pre-commit failure");
        });
        assertThrows(SQLException.class, () -> upload(failed, snapshot, plan.sourceHash(), plan.token()));
        assertPristine(migration, snapshot, plan.targetHash());
        crashBeforeCommit(snapshot, plan, profile);
        assertPristine(migration, snapshot, plan.targetHash());
        var lostAck = new MySqlDataMigration(factory, phase -> {
            if (phase.equals("AFTER_COMMIT")) throw new SQLException("simulated lost commit acknowledgement");
        });
        assertEquals("08007", assertThrows(SQLException.class,
                () -> upload(lostAck, snapshot, plan.sourceHash(), plan.token())).getSQLState());
        assertEquals(MATCHED, run(migration, STATUS, snapshot).state());
        verifyMatched(factory, snapshot, migration, plan);
    }

    @Test @EnabledIfSystemProperty(named = "minefield.migration.fixture", matches = ".+")
    void matchedImportIsRepeatableWithoutReachingAnyWriteCheckpoint() throws Exception {
        var factory = MySqlConnectionFactory.staging(MySqlConfig.load(), "minefield_adventure_stage_fixture");
        assertFixture(factory, 3306);
        var snapshot = MigrationBusinessFixture.snapshot(Path.of(System.getProperty("minefield.migration.fixture")));
        var migration = new MySqlDataMigration(factory);
        var plan = run(migration, DRY_RUN, snapshot);
        assertEquals(MATCHED, plan.state(), "Use the separate, already imported 11A.5a fixture");
        verifyMatched(factory, snapshot, migration, plan);
    }

    private static void assertPristine(MySqlDataMigration migration, Path snapshot, String digest) throws Exception {
        var status = run(migration, STATUS, snapshot);
        assertEquals(READY_TO_IMPORT, status.state());
        assertEquals(digest, status.targetHash());
    }

    private static void verifyMatched(MySqlConnectionFactory factory, Path snapshot, MySqlDataMigration migration,
            MySqlDataMigration.Result plan) throws Exception {
        var matched = run(migration, VALIDATE, snapshot);
        assertEquals(MATCHED, matched.state(), matched.issues().toString());
        var idempotent = new MySqlDataMigration(factory, phase -> fail("MATCHED reached a write checkpoint"));
        var go = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var a = pool.submit(() -> { go.await(); return upload(idempotent, snapshot, plan.sourceHash(), plan.token()); });
            var b = pool.submit(() -> { go.await(); return upload(idempotent, snapshot, plan.sourceHash(), plan.token()); });
            go.countDown();
            assertEquals(MATCHED, a.get(35, TimeUnit.SECONDS).state());
            assertEquals(MATCHED, b.get(35, TimeUnit.SECONDS).state());
        } finally { pool.shutdownNow(); }
        try (var source = SqliteMigrationSource.open(snapshot); var target = factory.open()) {
            var revisions = savedRevisions(source.connection());
            assertFalse(revisions.isEmpty(), "Fixture must cover saved UUIDs and revisions");
            assertEquals(revisions, savedRevisions(target));
        }
        MigrationBusinessFixture.verify(snapshot, factory);
        assertEquals(matched.targetHash(), run(migration, VALIDATE, snapshot).targetHash());
        assertEquals(plan.sourceHash(), DatabaseArchive.sha(snapshot));
    }

    private record SavedRevision(String id, long revision) {}

    private static List<SavedRevision> savedRevisions(Connection c) throws SQLException {
        var saved = new java.util.ArrayList<SavedRevision>();
        try (var q = c.createStatement(); var rows = q.executeQuery(
                "SELECT session_id,revision FROM saved_games ORDER BY session_id")) {
            while (rows.next()) saved.add(new SavedRevision(rows.getString(1), rows.getLong(2)));
        }
        return List.copyOf(saved);
    }

    private static void crashBeforeCommit(Path source, MySqlDataMigration.Result plan, Path profile) throws Exception {
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", System.getProperty("surefire.test.class.path", System.getProperty("java.class.path")),
                Crash.class.getName(), source.toString(), plan.sourceHash(), plan.token(), profile.toString())
                .redirectErrorStream(true).start();
        try {
            assertTrue(process.waitFor(45, TimeUnit.SECONDS));
            assertEquals(71, process.exitValue(), "Child JVM did not reach BEFORE_COMMIT");
        } finally {
            if (process.isAlive()) process.destroyForcibly();
        }
    }

    public static final class Crash {
        public static void main(String[] args) throws Exception {
            var migration = new MySqlDataMigration(freshFixture(Path.of(args[3])), phase -> {
                if (phase.equals("BEFORE_COMMIT")) Runtime.getRuntime().halt(71);
            });
            upload(migration, Path.of(args[0]), args[1], args[2]);
        }
    }

    private static MySqlConnectionFactory freshFixture(Path profile) throws Exception {
        var properties = new java.util.Properties();
        try (var reader = Files.newBufferedReader(profile)) { properties.load(reader); }
        var config = MySqlConfig.from(properties);
        assertEquals("127.0.0.1", config.host);
        assertEquals(33318, config.port, "Fault cases must use the isolated server");
        assertEquals("minefield_dev", config.user);
        var factory = MySqlConnectionFactory.staging(config, "minefield_adventure_stage_fixture");
        assertFixture(factory, 33318);
        return factory;
    }

    private static void assertFixture(MySqlConnectionFactory factory, int port) throws SQLException {
        try (var c = factory.open(); var q = c.createStatement(); var row = q.executeQuery(
                "SELECT @@port,CURRENT_USER(),DATABASE()")) {
            assertTrue(row.next());
            assertEquals(port, row.getInt(1));
            assertEquals("minefield_dev@127.0.0.1", row.getString(2));
            assertEquals("minefield_adventure_stage_fixture", row.getString(3));
        }
    }

    private static MySqlDataMigration.Result run(MySqlDataMigration migration, MySqlDataMigration.Mode mode, Path file)
            throws IOException, SQLException {
        try (var source = SqliteMigrationSource.open(file)) {
            return migration.run(mode, source, null, null);
        }
    }

    private static MySqlDataMigration.Result upload(MySqlDataMigration migration, Path file, String hash, String token)
            throws IOException, SQLException {
        try (var source = SqliteMigrationSource.open(file)) {
            return migration.run(IMPORT, source, hash, token);
        }
    }

    private Database fresh() throws Exception {
        var db = new Database(temporary.resolve("source.db"));
        db.initialize();
        return db;
    }
}
