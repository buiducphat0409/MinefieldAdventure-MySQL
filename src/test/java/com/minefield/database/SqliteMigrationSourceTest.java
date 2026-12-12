package com.minefield.database;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import com.minefield.service.MigrationBusinessFixture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SqliteMigrationSourceTest {
    @TempDir Path temporary;

    @Test void examinesAllTablesAndPreservesBytes() throws Exception {
        var db = fresh();
        String prior = DatabaseArchive.sha(db.path());
        var output = new ByteArrayOutputStream();
        try (var source = SqliteMigrationSource.open(db.path())) {
            source.inspect(new PrintStream(output, true, StandardCharsets.UTF_8));
        }
        var report = output.toString(StandardCharsets.UTF_8);
        assertEquals(23, report.lines().filter(s -> s.matches("[a-z_]+ rows=\\d+")).count());
        assertTrue(report.contains("INTEGRITY=ok FK=ok WAL=absent"));
        assertEquals(prior, DatabaseArchive.sha(db.path()));
    }

    @Test void rejectsMissingFileWithoutCreatingIt() {
        var absent = temporary.resolve("missing.db");
        assertThrows(IOException.class, () -> SqliteMigrationSource.open(absent));
        assertFalse(Files.exists(absent));
    }

    @Test void rejectsCorruptionAndFutureSchema() throws Exception {
        var invalid = Files.writeString(temporary.resolve("broken.db"), "broken");
        assertThrows(IOException.class, () -> SqliteMigrationSource.open(invalid));
        var db = fresh();
        try (var c = db.open(); var s = c.createStatement()) { s.execute("PRAGMA user_version=99"); }
        assertThrows(IOException.class, () -> SqliteMigrationSource.open(db.path()));
    }

    @Test void rejectsOrphanAndWrongApplicationSchema() throws Exception {
        var db = fresh();
        try (var c = DriverManager.getConnection("jdbc:sqlite:" + db.path()); var s = c.createStatement()) {
            s.execute("INSERT INTO user_profiles(user_id,display_name) VALUES(999,'test')");
        }
        assertEquals("SQLite foreign key check failed",
                assertThrows(IOException.class, () -> SqliteMigrationSource.open(db.path())).getMessage());
        try (var c = db.open(); var s = c.createStatement()) { s.execute("CREATE TABLE wrong_app(id INTEGER)"); }
        assertEquals("SQLite schema differs from the application schema",
                assertThrows(IOException.class, () -> SqliteMigrationSource.open(db.path())).getMessage());
    }

    @Test void validatesManifestAndDetectsSourceChanges() throws Exception {
        var db = fresh();
        var snapshot = new DatabaseArchive(db).backup(temporary);
        try (var source = SqliteMigrationSource.open(snapshot.path())) {
            // Bản sao riêng của ca thử, mô phỏng file bị thay sau khi đã đọc.
            try (var c = DriverManager.getConnection("jdbc:sqlite:" + snapshot.path()); var s = c.createStatement()) {
                s.execute("INSERT INTO users(username,password_hash,role) VALUES('test','fixture','PLAYER')");
            }
            assertThrows(IOException.class, source::verifyUnchanged);
        }
        assertThrows(IOException.class, () -> SqliteMigrationSource.open(snapshot.path()));
    }

    @Test void requiresConsistentSnapshotWhenWalHasCommittedRows() throws Exception {
        var db = fresh();
        try (var c = db.open(); var s = c.createStatement()) {
            s.execute("PRAGMA journal_mode=WAL");
            s.execute("INSERT INTO users(username,password_hash,role) VALUES('test','fixture','PLAYER')");
            assertThrows(IOException.class, () -> SqliteMigrationSource.open(db.path()));
            var snapshot = new DatabaseArchive(db).backup(temporary);
            try (var source = SqliteMigrationSource.open(snapshot.path()); var read = source.connection().createStatement();
                 var rows = read.executeQuery("SELECT COUNT(*) FROM users")) {
                assertTrue(rows.next());
                assertEquals(1, rows.getInt(1));
            }
        }
    }

    @Test void upgradesV007OnANewCopyAndPreservesSourceBytes() throws Exception {
        var old = temporary.resolve("old.db");
        try (var c = DriverManager.getConnection("jdbc:sqlite:" + old)) { Database.migrate(c, 7); }
        String original = DatabaseArchive.sha(old);
        var output = temporary.resolve("new.db");
        SqliteMigrationSource.prepare(old, output);
        try (var source = SqliteMigrationSource.open(output)) { source.verifyUnchanged(); }
        assertEquals(original, DatabaseArchive.sha(old));
        assertThrows(IOException.class, () -> SqliteMigrationSource.prepare(old, output));
    }

    @Test void businessFixturePopulatesEveryTableThroughTheApplication() throws Exception {
        var path = System.getProperty("minefield.migration.fixture");
        var snapshot = MigrationBusinessFixture.snapshot(path == null ? temporary : Path.of(path));
        try (var source = SqliteMigrationSource.open(snapshot); var query = source.connection().createStatement()) {
            for (String table : SqliteMigrationSource.TABLES) {
                try (var rows = query.executeQuery("SELECT COUNT(*) FROM " + MySqlDataMapping.quote(table))) {
                    assertTrue(rows.next());
                    assertTrue(rows.getInt(1) > 0, table);
                }
            }
        }
    }

    private Database fresh() throws Exception {
        var db = new Database(temporary.resolve("source.db"));
        db.initialize();
        return db;
    }
}
