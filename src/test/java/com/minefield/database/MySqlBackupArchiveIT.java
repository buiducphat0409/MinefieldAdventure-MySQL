package com.minefield.database;

import com.minefield.service.AccountService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.SQLException;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** I/O đọc fixture 11A.5a và ghi vào đúng hai catalog recovery được cấp riêng. */
class MySqlBackupArchiveIT {
    private static final String INITIAL = "minefield_adventure_restore_test";
    private static final String CANDIDATE = "minefield_adventure_restore_candidate";
    private static final String PLAYER = "migration-fixture-player", ADMIN = "migration-fixture-admin";
    private static final char[] PASSWORD = "only-for-migration-integration-fixture".toCharArray();
    @TempDir Path temporary;

    @Test void archivesAllImportedTablesAndRejectsTamperingOnRealMySql() throws Exception {
        var archive = source();
        var snapshot = archive.backup(temporary, 0);
        assertEquals(23, snapshot.manifest().rows().size());
        assertEquals(351, snapshot.manifest().rows().values().stream().mapToInt(Integer::intValue).sum());
        assertEquals(26, snapshot.manifest().history().size());
        assertEquals(4, snapshot.manifest().triggers().size());
        assertEquals("analytics_sessions", snapshot.manifest().view());
        assertEquals("1.0.0", snapshot.manifest().appVersion());
        assertEquals(snapshot, archive.inspect(snapshot.path()));
        assertThrows(IOException.class, () -> archive.restore(snapshot));
        assertThrows(IOException.class, () -> archive.backup(temporary.resolve("missing"), 0));
        var prefix = temporary.resolve("truncated.mfmysql");
        byte[] archiveBytes = Files.readAllBytes(snapshot.path());
        Files.write(prefix, java.util.Arrays.copyOf(archiveBytes, archiveBytes.length - 30));
        assertThrows(IOException.class, () -> archive.inspect(prefix));
        for (String variation : new String[] {"sha", "engine", "extra", "0.7.0", "0.8.0", "9.0.0"}) {
            var changed = temporary.resolve(variation + ".mfmysql");
            try (var input = new ZipFile(snapshot.path().toFile());
                 var output = new ZipOutputStream(Files.newOutputStream(changed))) {
                for (var entry : input.stream().toList()) {
                    output.putNextEntry(new ZipEntry(entry.getName()));
                    try (var data = input.getInputStream(entry)) {
                        if ("manifest.json".equals(entry.getName())) {
                            String manifest = new String(data.readAllBytes(), StandardCharsets.UTF_8);
                            if ("sha".equals(variation))
                                manifest = manifest.replace(snapshot.manifest().sha256(), "0".repeat(64));
                            if ("engine".equals(variation))
                                manifest = manifest.replace("\"engine\":\"MySQL\"", "\"engine\":\"SQLite\"");
                            if (variation.matches("[0-9.]+"))
                                manifest = manifest.replace("\"appVersion\":\"1.0.0\"", "\"appVersion\":\"" + variation + "\"");
                            output.write(manifest.getBytes(StandardCharsets.UTF_8));
                        } else data.transferTo(output);
                    }
                    output.closeEntry();
                }
                if ("extra".equals(variation)) output.putNextEntry(new ZipEntry("../outside"));
            }
            if ("0.7.0".equals(variation) || "0.8.0".equals(variation)) {
                var previous = archive.inspect(changed).manifest();
                assertEquals(variation, previous.appVersion());
                assertEquals(snapshot.manifest().digest(), previous.digest());
            } else {
                assertThrows(IOException.class, () -> archive.inspect(changed));
            }
        }
        assertFalse(Files.exists(temporary.resolve("../outside")));
    }

    @Test @EnabledIfSystemProperty(named = "minefield.recovery.it", matches = "true")
    void restoresAndSwitchesRouteWithCrashProtectionAndRevokesSessions() throws Exception {
        var config = MySqlConfig.load();
        var front = MySqlConnectionFactory.recovery(config, INITIAL);
        var candidate = MySqlConnectionFactory.recovery(config, CANDIDATE);
        var original = source().backup(temporary, 0);
        new MySqlBackupArchive(front).restore(original);
        var root = Files.createDirectory(temporary.resolve("route"));
        var route = new MySqlRecoveryRoute(config, root, INITIAL, CANDIDATE);
        var generationZero = Files.readAllBytes(root.resolve("mysql-recovery-route.json"));
        var accounts = new AccountService(route);
        var user = accounts.login(PLAYER, PASSWORD);
        var admin = accounts.login(ADMIN, PASSWORD);
        var maintenance = accounts.admin().mysqlBackups();
        assertThrows(AccountService.Rejected.class, () -> maintenance.backup(user, temporary));
        assertThrows(AccountService.Rejected.class, () -> maintenance.inspect(null, original.path()));
        var selected = maintenance.backup(admin, temporary);
        assertEquals(selected, maintenance.inspect(admin, selected.path()));
        var beforeWrite = new MySqlBackupArchive(front).backup(temporary, 0);
        try (var c = route.open(); var statement = c.createStatement()) {
            c.setAutoCommit(false);
            assertEquals(2, statement.executeUpdate("UPDATE user_profiles SET gold=gold+1"));
            assertTrue(statement.executeUpdate("UPDATE user_inventory SET quantity=quantity+1") > 0);
            assertEquals(beforeWrite.manifest().digest(),
                    new MySqlBackupArchive(front).backup(temporary, 0).manifest().digest());
            c.rollback();
        }
        var prior = accounts.profile(user);
        accounts.update(user, "After backup", prior.avatar());

        // Candidate chưa commit không được phục vụ. Retry sau COMMIT thiếu ACK phải khớp.
        assertEquals(71, runChild("BEFORE_COMMIT", selected.path()));
        assertEquals(INITIAL, route.state().catalog());
        assertEquals(72, runChild("AFTER_COMMIT", selected.path()));
        assertEquals(INITIAL, route.state().catalog());
        new MySqlBackupArchive(candidate).restore(selected);
        assertEquals(73, runChild("BEFORE_ACTIVATE", root));
        assertEquals(INITIAL, route.state().catalog());

        var child = child("LEASE", root);
        try {
            assertTimeoutPreemptively(Duration.ofSeconds(15), () -> {
                while (!Files.exists(root.resolve("lease-ready"))) Thread.sleep(30);
            });
            assertThrows(AccountService.Rejected.class, () -> maintenance.restore(admin, selected, "Busy check"));
            assertEquals(INITIAL, route.state().catalog());
        } finally {
            child.destroyForcibly();
            assertTrue(child.waitFor(15, TimeUnit.SECONDS));
        }

        var restored = maintenance.restore(admin, selected, "Approved recovery integration test");
        assertEquals(CANDIDATE, restored.state().catalog());
        assertEquals(1, restored.state().generation());
        assertTrue(Files.isRegularFile(restored.protection().path()));
        assertTrue(Files.isRegularFile(root.resolve("mysql-recovery-" + restored.state().event().id() + "-PREPARED.json")));
        assertTrue(Files.isRegularFile(root.resolve("mysql-recovery-" + restored.state().event().id() + "-COMMITTED.json")));
        assertThrows(AccountService.Rejected.class, () -> accounts.profile(user));
        var reopened = new AccountService(new MySqlRecoveryRoute(config, root, INITIAL, CANDIDATE));
        var newSession = reopened.login(PLAYER, PASSWORD);
        assertEquals(prior, reopened.profile(newSession));
        assertNotNull(reopened.login(ADMIN, PASSWORD));
        var oldAccounts = new AccountService(front);
        assertEquals("After backup", oldAccounts.profile(oldAccounts.login(PLAYER, PASSWORD)).displayName());
        assertEquals(selected.manifest().digest(),
                new MySqlBackupArchive(candidate).backup(temporary, 0).manifest().digest());

        // Chỉ kiểm file điều khiển thứ hai. Hai catalog đã phục hồi giữ nguyên.
        var interrupted = Files.createDirectory(temporary.resolve("interrupted-route"));
        // Giữ route đã xác nhận. B-05 chặn suy diễn generation 0 khi MySQL đã có dấu restore.
        Files.write(interrupted.resolve("mysql-recovery-route.json"), generationZero);
        assertEquals(74, runChild("AFTER_ACTIVATE", interrupted));
        var recovered = new MySqlRecoveryRoute(config, interrupted, INITIAL, CANDIDATE).state();
        assertEquals(CANDIDATE, recovered.catalog());
        assertFalse(Files.exists(interrupted.resolve("mysql-recovery-" + recovered.event().id() + "-COMMITTED.json")));
    }

    private static MySqlBackupArchive source() throws Exception {
        return new MySqlBackupArchive(MySqlConnectionFactory.staging(MySqlConfig.load(),
                "minefield_adventure_stage_fixture"));
    }

    private static int runChild(String action, Path path) throws Exception {
        var process = child(action, path);
        try {
            assertTrue(process.waitFor(45, TimeUnit.SECONDS));
            return process.exitValue();
        } finally {
            if (process.isAlive()) process.destroyForcibly();
        }
    }

    private static Process child(String action, Path path) throws IOException {
        var java = Path.of(System.getProperty("java.home"), "bin", "java");
        return new ProcessBuilder(java.toString(),
                "-Dminefield.mysql.config=" + System.getProperty("minefield.mysql.config", "config/migration.local.properties"),
                "-cp", System.getProperty("java.class.path"), Child.class.getName(), action, path.toString())
                .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
    }

    public static final class Child {
        public static void main(String[] args) throws Exception {
            var config = MySqlConfig.load();
            var path = Path.of(args[1]);
            if (args[0].equals("LEASE")) {
                var route = new MySqlRecoveryRoute(config, path, INITIAL, CANDIDATE);
                try (var connection = route.open()) {
                    if (!INITIAL.equals(connection.getCatalog())) throw new SQLException("Unexpected active catalog");
                    Files.createFile(path.resolve("lease-ready"));
                    TimeUnit.SECONDS.sleep(30);
                }
                return;
            }
            if (args[0].endsWith("_ACTIVATE")) {
                var route = new MySqlRecoveryRoute(config, path, INITIAL, CANDIDATE);
                route.maintenance(() -> {
                    var previous = route.state();
                    var target = route.candidate();
                    var archive = new MySqlBackupArchive(target).backup(path, 0);
                    var protection = new MySqlBackupArchive(route.active()).backup(path, 0);
                    var event = MySqlRecoveryRoute.event(0, previous.catalog(), target.schema(),
                            archive.manifest(), protection.manifest());
                    return route.activate(previous, event, phase -> {
                        if (phase.equals(args[0])) Runtime.getRuntime().halt(phase.equals("BEFORE_ACTIVATE") ? 73 : 74);
                    });
                });
                return;
            }
            var archive = new MySqlBackupArchive(MySqlConnectionFactory.recovery(config, CANDIDATE));
            archive.restore(archive.inspect(path), phase -> {
                if (phase.equals(args[0])) Runtime.getRuntime().halt(phase.equals("BEFORE_COMMIT") ? 71 : 72);
            });
        }
    }
}
