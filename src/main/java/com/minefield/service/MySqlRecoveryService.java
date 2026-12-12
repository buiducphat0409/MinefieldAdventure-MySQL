package com.minefield.service;

import com.minefield.dao.AdminDao;
import com.minefield.database.Database;
import com.minefield.database.MySqlBackupArchive;
import com.minefield.database.MySqlBackupArchive.Snapshot;
import com.minefield.database.MySqlRecoveryRoute;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Map;

/** Biên ADMIN cho backup và cutover hai catalog recovery đã provision. */
public final class MySqlRecoveryService {
    public record Restored(MySqlRecoveryRoute.State state, Snapshot protection) {}
    private final AccountService accounts;
    private final MySqlRecoveryRoute route;

    MySqlRecoveryService(AccountService accounts) {
        this.accounts = accounts;
        route = accounts.recovery();
        if (route == null) throw AdminService.rejected("err.mysql.pending");
    }

    public Snapshot backup(AccountService.Session session, Path directory) throws SQLException, IOException {
        return route.shared(() -> {
            var actor = accounts.adminTransaction(session, false, AdminDao::actor);
            var snapshot = protectedBackup(new MySqlBackupArchive(route.active()), directory, actor.id());
            accounts.adminTransaction(session, true, (c, owner) -> {
                AdminDao.audit(c, owner, Admin.Action.DATABASE_BACKUP, "DATABASE:MYSQL", snapshot.manifest().id(),
                        "MySQL archive verified", Map.of(), info(snapshot));
                return null;
            });
            return snapshot;
        });
    }

    public Snapshot inspect(AccountService.Session session, Path file) throws SQLException, IOException {
        return route.shared(() -> {
            accounts.adminTransaction(session, false, AdminDao::actor);
            return new MySqlBackupArchive(route.active()).inspect(file);
        });
    }

    public MySqlRecoveryRoute.State status(AccountService.Session session) throws IOException, SQLException {
        return route.shared(() -> {
            accounts.adminTransaction(session, false, AdminDao::actor);
            return route.state();
        });
    }

    public Restored restore(AccountService.Session session, Snapshot selected, String reason)
            throws IOException, SQLException {
        var actor = accounts.adminTransaction(session, false, AdminDao::actor);
        String why = AdminService.reason(reason);
        if (selected == null || !selected.equals(inspect(session, selected.path())))
            throw AdminService.rejected("admin.backupChanged");
        try {
            return route.maintenance(() -> {
                if (!route.restoreTargetAvailable()) throw AdminService.rejected("admin.mysqlCandidateUnavailable");
                var current = route.state();
                var active = new MySqlBackupArchive(route.active());
                var candidate = route.candidateWriter();
                var verified = accounts.adminTransaction(session, false, AdminDao::actor);
                if (!actor.equals(verified)) throw AdminService.rejected("err.session");
                var directory = route.directory().resolve(MySqlRecoveryRoute.PROTECTION_DIRECTORY);
                if (!route.releaseDeployment()) Files.createDirectories(directory);
                var protection = protectedBackup(active, directory, actor.id());
                var event = MySqlRecoveryRoute.event(actor.id(), current.catalog(), candidate.schema(),
                        selected.manifest(), protection.manifest());
                route.journal(event, "PREPARED");
                try {
                    new MySqlBackupArchive(candidate).restore(selected);
                    requireActiveAdmin(candidate);
                    accounts.adminTransaction(session, true, (c, owner) -> {
                        AdminDao.audit(c, owner, Admin.Action.DATABASE_RESTORE, "DATABASE:MYSQL", event.id(),
                                why, info(protection), Map.of("archive", info(selected),
                                        "validatedCatalog", event.target(), "phase", "PREPARED"));
                        return null;
                    });
                    // Sau lần đổi route, phiên cũ hết hiệu lực. File route là chứng cứ commit.
                    return new Restored(route.activate(current, event), protection);
                } catch (IOException | SQLException | RuntimeException failure) {
                    try { if (current.equals(route.state())) route.journal(event, "FAILED"); }
                    catch (IOException problem) { failure.addSuppressed(problem); }
                    throw failure;
                }
            });
        } catch (SQLException failure) {
            if (Database.busy(failure)) throw AdminService.rejected("admin.dbBusy");
            throw failure;
        }
    }

    private static Snapshot protectedBackup(MySqlBackupArchive archive, Path directory, long actor)
            throws IOException, SQLException {
        try { return archive.backup(directory, actor); }
        catch (IOException failure) {
            if (MySqlBackupArchive.unprotectedDestination(failure))
                throw AdminService.rejected("admin.mysqlArchiveAcl");
            throw failure;
        }
    }

    private static void requireActiveAdmin(com.minefield.database.MySqlConnectionFactory candidate)
            throws SQLException {
        try (var c = candidate.open(); var q = c.createStatement();
             var r = q.executeQuery("SELECT 1 FROM users WHERE role='ADMIN' AND locked=0 LIMIT 1")) {
            if (!r.next()) throw AdminService.rejected("admin.badBackup");
        }
    }

    private static Map<String, ?> info(Snapshot snapshot) {
        var meta = snapshot.manifest();
        return Map.of("archiveId", meta.id(), "catalog", meta.source(), "sha256", meta.sha256(),
                "time", meta.time(), "rows", meta.rows(), "state", meta.state());
    }
}
