package com.minefield.database;

import com.google.gson.Gson;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** Kiểm route với fixture 11A.5c thật. Mọi thay đổi nằm trong thư mục route tạm. */
class MySqlRecoveryRouteIT {
    private static final String INITIAL = MySqlConfig.DEPLOYMENT_INITIAL;
    private static final String CANDIDATE = MySqlConfig.DEPLOYMENT_CANDIDATE;
    private static final String ROUTE = "mysql-recovery-route.json";
    private static final int HALTED = 41;

    @TempDir Path temporary;

    @Test void refusesNewRouteWithHistoryEvenWhenWholeLocalDirectoryIsMissing() throws Exception {
        var config = MySqlConfig.loadRuntime();
        var initial = MySqlConnectionFactory.recovery(config, INITIAL);
        assertFixture(initial);
        assertFixture(MySqlConnectionFactory.recovery(config, CANDIDATE));
        try (var connection = initial.open(); var statement = connection.createStatement();
             var rows = statement.executeQuery("""
                     SELECT 1 FROM admin_logs WHERE target='DATABASE:MYSQL' AND action='DATABASE_RESTORE' LIMIT 1
                     """)) {
            assertTrue(rows.next(), "This fixture must retain a prior restore audit");
        }
        var failure = assertThrows(MySqlRecoveryRoute.InvalidState.class, () -> open(temporary));
        assertTrue(failure.getMessage().contains("database recovery evidence"));
        assertFalse(Files.exists(temporary.resolve(ROUTE)));
    }

    @Test void refusesNewRouteWhenOnlyTheCandidateHasUsers() throws Exception {
        // Đổi vai trò trong fixture thử, không đổi catalog hay dữ liệu trên máy chủ.
        var runtime = MySqlConfig.loadRuntime();
        var source = MySqlConnectionFactory.recovery(runtime, CANDIDATE);
        var target = MySqlConnectionFactory.recovery(runtime, INITIAL);
        assertFixture(source);
        assertFixture(target);
        try (var c = source.open(); var q = c.createStatement();
             var rows = q.executeQuery("""
                     SELECT 1 FROM admin_logs WHERE target='DATABASE:MYSQL' AND action='DATABASE_RESTORE' LIMIT 1
                     """)) {
            assertFalse(rows.next(), "Source fixture for this case must have no restore audit");
        }
        try (var c = target.open(); var q = c.createStatement(); var rows = q.executeQuery("SELECT 1 FROM users LIMIT 1")) {
            assertTrue(rows.next(), "Candidate fixture for this case must contain a game account");
        }
        var failure = assertThrows(MySqlRecoveryRoute.InvalidState.class, () ->
                new MySqlRecoveryRoute(runtime, MySqlConfig.loadRecovery(), temporary, CANDIDATE, INITIAL));
        assertTrue(failure.getMessage().contains("database recovery evidence"));
        assertFalse(Files.exists(temporary.resolve(ROUTE)));
    }

    @Test void crashWindowsAndConcurrentRestartsUseThePersistedGeneration() throws Exception {
        var initial = MySqlConnectionFactory.recovery(MySqlConfig.loadRuntime(), INITIAL);
        assertFixture(initial);
        assertFixture(MySqlConnectionFactory.recovery(MySqlConfig.loadRuntime(), CANDIDATE));
        String eventId = UUID.randomUUID().toString();
        var before = initialRoute("before", initial);
        var after = initialRoute("after", initial);
        checkExit(child(before, "BEFORE_ACTIVATE", eventId), HALTED);
        checkExit(child(after, "AFTER_ACTIVATE", eventId), HALTED);

        String prefix = "mysql-recovery-" + eventId;
        assertTrue(Files.isRegularFile(after.resolve(prefix + "-PREPARED.json")));
        assertFalse(Files.exists(after.resolve(prefix + "-COMMITTED.json")));
        assertDatabase(open(before), 0, INITIAL);
        var first = child(after, "READ", eventId);
        var second = child(after, "READ", eventId);
        assertTrue(checkExit(first, 0).contains("1 " + CANDIDATE));
        assertTrue(checkExit(second, 0).contains("1 " + CANDIDATE));
        var reopened = open(after);
        assertDatabase(reopened, 1, CANDIDATE);
        reopened.maintenance(() -> { reopened.journal(reopened.state().event(), "COMMITTED"); return null; });
        assertDatabase(open(after), 1, CANDIDATE);

        for (String phase : new String[]{"PREPARED", "COMMITTED"}) {
            var journalOnly = Files.createDirectory(temporary.resolve(phase));
            String name = prefix + "-" + phase + ".json";
            Files.copy(after.resolve(name), journalOnly.resolve(name));
            assertThrows(MySqlRecoveryRoute.InvalidState.class, () -> open(journalOnly));
            assertFalse(Files.exists(journalOnly.resolve(ROUTE)));
        }
    }

    private Path initialRoute(String name, MySqlConnectionFactory factory) throws Exception {
        var directory = Files.createDirectory(temporary.resolve(name));
        // Tách điểm xuất phát gen 0 của ca crash khỏi lịch sử SQL có sẵn của fixture.
        Files.writeString(directory.resolve(ROUTE), new Gson().toJson(
                new MySqlRecoveryRoute.State(factory.endpoint(), INITIAL, CANDIDATE, INITIAL, 0, null)));
        return directory;
    }

    private static MySqlRecoveryRoute open(Path directory) throws Exception {
        return new MySqlRecoveryRoute(MySqlConfig.loadRuntime(), MySqlConfig.loadRecovery(), directory, INITIAL, CANDIDATE);
    }

    private static void assertFixture(MySqlConnectionFactory factory) throws Exception {
        try (var connection = factory.open(); var q = connection.createStatement();
             var rows = q.executeQuery("SELECT @@port, CURRENT_USER(), DATABASE()")) {
            assertTrue(rows.next());
            assertEquals(3306, rows.getInt(1));
            assertEquals("minefield_app@127.0.0.1", rows.getString(2));
            assertEquals(factory.schema(), rows.getString(3));
        }
    }

    private static void assertDatabase(MySqlRecoveryRoute route, long generation, String catalog) throws Exception {
        assertEquals(generation, route.generation());
        try (var connection = route.open(); var q = connection.createStatement();
             var rows = q.executeQuery("SELECT DATABASE()")) {
            assertTrue(rows.next());
            assertEquals(catalog, rows.getString(1));
        }
    }

    private static Process child(Path directory, String phase, String eventId) throws Exception {
        String java = Path.of(System.getProperty("java.home"), "bin", "java.exe").toString();
        return new ProcessBuilder(java, "-cp", System.getProperty("surefire.test.class.path"),
                Child.class.getName(), directory.toString(), phase, eventId).redirectErrorStream(true).start();
    }

    private static String checkExit(Process child, int expected) throws Exception {
        if (!child.waitFor(30, TimeUnit.SECONDS)) {
            child.destroyForcibly();
            fail("Route fixture child timed out");
        }
        String output = new String(child.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(expected, child.exitValue(), output);
        return output;
    }

    public static final class Child {
        public static void main(String[] args) throws Exception {
            var route = open(Path.of(args[0]));
            if (args[1].equals("READ")) {
                assertDatabase(route, 1, CANDIDATE);
                System.out.println(route.generation() + " " + route.state().catalog());
                return;
            }
            var event = new MySqlRecoveryRoute.Event(args[2], 0, "2026-12-02T00:00:00Z",
                    INITIAL, CANDIDATE, "route-test", "0".repeat(64), "route-test", "0".repeat(64));
            route.maintenance(() -> route.activate(route.state(), event, phase -> {
                if (phase.equals(args[1])) Runtime.getRuntime().halt(HALTED);
            }));
            throw new AssertionError("Unreached cutover checkpoint");
        }
    }
}
