package com.minefield.database;

import com.minefield.dao.DifficultyDao;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class DatabaseTest {
    @TempDir Path temp;

    private static int number(Connection c, String query) throws Exception {
        try (var statement = c.createStatement(); var row = statement.executeQuery(query)) {
            assertTrue(row.next());
            return row.getInt(1);
        }
    }

    @Test void initializesOnceAndPreservesData() throws Exception {
        Database db = new Database(temp.resolve("sub/game.db"));
        db.initialize();
        try (var c = db.open(); var sql = c.createStatement()) {
            assertEquals(23, number(c, "SELECT COUNT(*) FROM sqlite_schema WHERE type='table'"));
            assertEquals(7, number(c, "SELECT COUNT(*) FROM game_modes"));
            sql.executeUpdate("INSERT INTO users(username,password_hash,role) VALUES('sample','test-digest','PLAYER')");
            assertThrows(SQLException.class, () -> sql.executeUpdate("INSERT INTO users(username,password_hash,role) VALUES('SamPle','test-digest','PLAYER')"));
        }
        db.initialize();
        try (var c = db.open()) {
            assertEquals(10, number(c, "PRAGMA user_version"));
            assertEquals(1, number(c, "PRAGMA foreign_keys"));
            assertEquals(1, number(c, "SELECT COUNT(*) FROM users"));
            assertEquals(0, number(c, "SELECT COUNT(*) FROM pragma_foreign_key_check"));
        }
        var presets = new DifficultyDao(db).presets();
        assertEquals(4, presets.size());
        assertEquals(99, presets.get("EXPERT").mines());
        assertEquals(30, presets.get("MASTER").cols());
    }

    @Test void refusesFutureVersionAndRollsBackPartialMigration() throws Exception {
        var db = new Database(temp.resolve("older.db"));
        try (var c = db.open(); var sql = c.createStatement()) {
            sql.execute("CREATE TABLE game_modes(original TEXT)");
            sql.execute("INSERT INTO game_modes VALUES('preserved')");
            assertThrows(SQLException.class, db::initialize);
            assertEquals(1, number(c, "SELECT COUNT(*) FROM sqlite_schema WHERE type='table'"));
            assertEquals(0, number(c, "PRAGMA user_version"));
            sql.execute("PRAGMA user_version=25");
            assertThrows(SQLException.class, db::initialize);
            assertEquals(25, number(c, "PRAGMA user_version"));
            assertEquals(1, number(c, "SELECT COUNT(*) FROM game_modes WHERE original='preserved'"));
        }
    }

    @Test void concurrentFirstLaunchSerializesMigration() throws Exception {
        var db = new Database(temp.resolve("parallel.db"));
        var workers = Executors.newFixedThreadPool(2);
        try {
            var first = workers.submit(() -> { db.initialize(); return true; });
            var second = workers.submit(() -> { db.initialize(); return true; });
            assertTrue(first.get());
            assertTrue(second.get());
            assertEquals(4, new DifficultyDao(db).presets().size());
        } finally { workers.shutdownNow(); }
    }

    @Test void keysLedgerAndRankConstraintsAreEnforced() throws Exception {
        var db = new Database(temp.resolve("rules.db"));
        db.initialize();
        try (var c = db.open(); var sql = c.createStatement()) {
            assertThrows(SQLException.class, () -> sql.execute("INSERT INTO user_profiles(user_id,display_name) VALUES(77,'X')"));
            sql.execute("INSERT INTO users(id,username,password_hash,role) VALUES(1,'p','test-digest','PLAYER')");
            sql.execute("INSERT INTO user_profiles(user_id,display_name) VALUES(1,'X')");
            assertThrows(SQLException.class, () -> sql.execute("UPDATE user_profiles SET gold=-1"));
            sql.execute("INSERT INTO items(code,name,kind,effect_json) VALUES('coat','Coat','OUTFIT','{}')");
            sql.execute("INSERT INTO user_inventory(user_id,item_code,quantity) VALUES(1,'coat',0)");
            assertThrows(SQLException.class, () -> sql.execute("UPDATE user_inventory SET equipped_slot='OUTFIT'"));
            assertThrows(SQLException.class, () -> sql.execute("UPDATE user_inventory SET quantity=-1"));
            sql.execute("INSERT INTO reward_claims(user_id,event_key,gold,xp) VALUES(1,'daily:1',10,20)");
            assertThrows(SQLException.class, () -> sql.execute("INSERT INTO reward_claims(user_id,event_key,gold,xp) VALUES(1,'daily:1',10,20)"));
            sql.execute("INSERT INTO game_sessions(id,user_id,mode,status,seed,rules_version,generator_version,initial_json,rank_eligible) VALUES('s',1,'CLASSIC','WON',1,1,1,'{}',1)");
            sql.execute("UPDATE game_sessions SET rank_eligible=0");
            assertThrows(SQLException.class, () -> sql.execute("UPDATE game_sessions SET rank_eligible=1"));
        }
    }

    @Test void independentInstancesRaceOnFreshFilesAndPreserveTheMigratedSchema() throws Exception {
        var workers = Executors.newFixedThreadPool(2);
        try {
            for (int round = 0; round < 24; round++) {
                var file = temp.resolve("fresh-" + round + ".db");
                var go = new java.util.concurrent.CyclicBarrier(2);
                java.util.concurrent.Callable<Void> launch = () -> {
                    var db = new Database(file);
                    go.await();
                    db.initialize();
                    return null;
                };
                var first = workers.submit(launch);
                var second = workers.submit(launch);
                first.get(15, java.util.concurrent.TimeUnit.SECONDS);
                second.get(15, java.util.concurrent.TimeUnit.SECONDS);
                try (var c = new Database(file).open()) {
                    assertEquals(10, number(c, "PRAGMA user_version"));
                    assertEquals(4, number(c, "SELECT COUNT(*) FROM difficulty_levels"));
                    assertEquals(0, number(c, "SELECT COUNT(*) FROM pragma_foreign_key_check"));
                }
            }
        } finally {
            workers.shutdownNow();
        }
    }
}
