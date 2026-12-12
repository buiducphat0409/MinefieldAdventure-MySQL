package com.minefield.database;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class MySqlReleaseConfigurationTest {
    @TempDir Path home;

    @Test void separatesReleaseRuntimeRecoveryAndFixtureCatalogs() throws Exception {
        assertThrows(IOException.class, () -> MySqlConfig.loadReleaseRuntime(home));
        Files.writeString(home.resolve("runtime.local.properties"), profile("minefield_app"));
        assertThrows(IllegalArgumentException.class, () -> MySqlConfig.loadReleaseRuntime(home));
        var runtime = runtime();
        var recovery = recovery();

        var active = MySqlConnectionFactory.recovery(runtime, MySqlConfig.RELEASE_INITIAL);
        assertFalse(active.isRecovery());
        assertFalse(active.allowsArchiveSource(MySqlConfig.DEPLOYMENT_INITIAL));
        assertFalse(active.allowsArchiveSource("minefield_adventure_stage_fixture"));
        assertTrue(active.allowsArchiveSource(MySqlConfig.RELEASE_CANDIDATE));
        assertThrows(IllegalArgumentException.class, () -> MySqlConnectionFactory.recovery(recovery, MySqlConfig.RELEASE_INITIAL));
        assertTrue(MySqlConnectionFactory.recovery(recovery, MySqlConfig.RELEASE_CANDIDATE).isRecovery());
    }

    @Test void preservesOriginalCatalogAfterReleaseCutover() throws Exception {
        var directory = Files.createDirectory(home.resolve("route"));
        var file = directory.resolve("mysql-recovery-route.json");
        String initial = MySqlConfig.RELEASE_INITIAL;
        String candidate = MySqlConfig.RELEASE_CANDIDATE;
        var event = new MySqlRecoveryRoute.Event(UUID.randomUUID().toString(), 1, "2026-12-01T00:00:00Z",
                initial, candidate, "archive", "digest", "protection", "digest");
        var json = new Gson();
        Files.writeString(file, json.toJson(new MySqlRecoveryRoute.State("127.0.0.1:3306/" + candidate,
                initial, candidate, candidate, 1, event)));

        var runtime = runtime();
        var recovery = recovery();
        var route = new MySqlRecoveryRoute(runtime, recovery, directory, initial, candidate);
        assertEquals(candidate, route.active().schema());
        assertFalse(route.restoreTargetAvailable());
        assertThrows(IOException.class, route::candidateWriter);

        Files.writeString(file, json.toJson(new MySqlRecoveryRoute.State("127.0.0.1:3306/" + candidate,
                initial, candidate, candidate, 2, event)));
        assertThrows(IOException.class, route::state);
    }

    @Test void refusesMissingRouteWhenAnyRecoveryArtifactRemains() throws Exception {
        for (String name : new String[]{"mysql-recovery-invalid-PREPARED.json", "mysql-recovery-protection",
                                        ".mysql-recovery-interrupted.partial"}) {
            var directory = Files.createTempDirectory(home, "missing-route");
            Files.createFile(directory.resolve(name));
            var failure = assertThrows(MySqlRecoveryRoute.InvalidState.class, () -> route(directory));
            assertTrue(failure.getMessage().contains("local recovery evidence"));
            assertFalse(Files.exists(directory.resolve("mysql-recovery-route.json")));
        }
    }

    @Test void rejectsStaleRouteAndConflictingJournalEvenWhenRouteIsPresent() throws Exception {
        var directory = Files.createDirectory(home.resolve("journals"));
        var file = directory.resolve("mysql-recovery-route.json");
        String initial = MySqlConfig.RELEASE_INITIAL, candidate = MySqlConfig.RELEASE_CANDIDATE;
        var event = new MySqlRecoveryRoute.Event(UUID.randomUUID().toString(), 1, "2026-12-01T00:00:00Z",
                initial, candidate, "archive", "digest", "protection", "digest");
        var prepared = directory.resolve("mysql-recovery-" + event.id() + "-PREPARED.json");
        var committed = directory.resolve("mysql-recovery-" + event.id() + "-COMMITTED.json");
        var json = new Gson();
        String initialState = json.toJson(new MySqlRecoveryRoute.State(
                "127.0.0.1:3306/" + initial, initial, candidate, initial, 0, null));
        String cutover = json.toJson(new MySqlRecoveryRoute.State(
                "127.0.0.1:3306/" + candidate, initial, candidate, candidate, 1, event));
        Files.writeString(file, initialState);
        Files.writeString(prepared, json.toJson(java.util.Map.of("state", "PREPARED", "event", event)));
        assertEquals(initial, route(directory).state().catalog());
        Files.writeString(committed, json.toJson(java.util.Map.of("state", "COMMITTED", "event", event)));
        assertThrows(MySqlRecoveryRoute.InvalidState.class, () -> route(directory));
        assertEquals(initialState, Files.readString(file));
        Files.writeString(file, cutover);
        assertEquals(candidate, route(directory).state().catalog());
        Files.writeString(committed, "{");
        assertThrows(MySqlRecoveryRoute.InvalidState.class, () -> route(directory));
    }

    @Test void rejectsMissingOrFractionalGeneration() throws Exception {
        var directory = Files.createDirectory(home.resolve("invalid-generation"));
        String initial = MySqlConfig.RELEASE_INITIAL;
        var state = new Gson().toJsonTree(new MySqlRecoveryRoute.State("127.0.0.1:3306/" + initial, initial,
                MySqlConfig.RELEASE_CANDIDATE, initial, 0, null)).getAsJsonObject();
        var file = directory.resolve("mysql-recovery-route.json");
        state.remove("generation");
        Files.writeString(file, state.toString());
        assertThrows(MySqlRecoveryRoute.InvalidState.class, () -> route(directory));
        state.addProperty("generation", 0.5);
        Files.writeString(file, state.toString());
        assertThrows(MySqlRecoveryRoute.InvalidState.class, () -> route(directory));
    }

    private MySqlRecoveryRoute route(Path directory) throws Exception {
        return new MySqlRecoveryRoute(runtime(), recovery(), directory, MySqlConfig.RELEASE_INITIAL,
                MySqlConfig.RELEASE_CANDIDATE);
    }

    private MySqlConfig runtime() throws IOException {
        Files.writeString(home.resolve("runtime.local.properties"), profile("minefield_release_app"));
        return MySqlConfig.loadReleaseRuntime(home);
    }

    private MySqlConfig recovery() throws IOException {
        Files.writeString(home.resolve("recovery.local.properties"), profile("minefield_release_recover"));
        return MySqlConfig.loadReleaseRecovery(home);
    }

    private static String profile(String user) {
        return """
                DB_HOST=127.0.0.1
                DB_PORT=3306
                DB_NAME=minefield_adventure
                DB_RECOVERY_NAME=minefield_adventure_restore_release_candidate
                DB_USER=%s
                DB_PASSWORD=synthetic-for-config-test
                DB_SSL_MODE=REQUIRED
                """.formatted(user);
    }
}
