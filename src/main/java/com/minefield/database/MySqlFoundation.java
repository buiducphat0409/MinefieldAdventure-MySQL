package com.minefield.database;

import java.sql.SQLException;
import java.io.IOException;
import java.nio.file.Path;

/** Công cụ vận hành độc lập với launcher Swing trong giai đoạn chuyển đổi DAO. */
public final class MySqlFoundation {
    private MySqlFoundation() {}

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].startsWith("archive-")) {
            int result = archiveCommand(args);
            if (result != 0) System.exit(result);
            return;
        }
        if (args.length > 0 && (args[0].startsWith("data-") || args[0].startsWith("stage-"))) {
            int result = dataCommand(args);
            if (result != 0) System.exit(result);
            return;
        }
        if (args.length != 2 || !("test".equals(args[1]) || "main".equals(args[1])))
            throw new IllegalArgumentException("Usage: MySqlFoundation probe|migrate|trigger-sql test|main");
        var factory = new MySqlConnectionFactory(MySqlConfig.load(), "test".equals(args[1]));
        switch (args[0]) {
            case "probe" -> probe(factory);
            case "trigger-sql" -> printTriggerSql(factory);
            case "migrate" -> {
                new MySqlMigration(factory).initialize();
                System.out.println("MySQL V001 READY " + factory.schema());
            }
            default -> throw new IllegalArgumentException("Unknown MySQL command");
        }
    }

    private static int archiveCommand(String[] args) {
        try {
            if (args.length != 3) throw new IllegalArgumentException();
            var config = MySqlConfig.load();
            var factory = switch (args[1]) {
                case "main", "test" -> new MySqlConnectionFactory(config, args[1].equals("test"));
                case "stage", "fixture" -> staging(args[1]);
                default -> MySqlConnectionFactory.recovery(config, args[1]);
            };
            var archive = new MySqlBackupArchive(factory);
            var path = Path.of(args[2]);
            var snapshot = switch (args[0]) {
                case "archive-create" -> archive.backup(path, 0);
                case "archive-inspect" -> archive.inspect(path);
                case "archive-load" -> {
                    if (!factory.isRecovery()) throw new IllegalArgumentException();
                    var checked = archive.inspect(path);
                    archive.restore(checked);
                    yield checked;
                }
                default -> throw new IllegalArgumentException();
            };
            var m = snapshot.manifest();
            System.out.printf("%s %s target=%s tables=%d rows=%d bytes=%d SHA256=%s%n",
                    args[0], m.id(), factory.schema(), m.rows().size(),
                    m.rows().values().stream().mapToInt(Integer::intValue).sum(), m.bytes(), m.sha256());
            if (args[0].equals("archive-create")) System.out.println(snapshot.path().getFileName());
            return 0;
        } catch (IllegalArgumentException failure) {
            System.err.println("Usage: MySqlFoundation archive-create|archive-inspect|archive-load <selector> <path>");
        } catch (IOException failure) {
            System.err.println(failure instanceof DatabaseArchive.Invalid ? failure.getMessage() : "Archive I/O failed");
        } catch (SQLException failure) {
            System.err.printf("Archive database operation failed (SQLSTATE=%s, code=%d)%n",
                    failure.getSQLState(), failure.getErrorCode());
        }
        return 2;
    }

    private static int dataCommand(String[] args) {
        try {
            if (args.length == 3 && "data-prepare".equals(args[0])) {
                var output = Path.of(args[2]);
                SqliteMigrationSource.prepare(Path.of(args[1]), output);
                System.out.println("PREPARED V010 SHA256=" + DatabaseArchive.sha(output));
                return 0;
            }
            if (args.length == 2 && "data-inspect".equals(args[0])) {
                try (var source = SqliteMigrationSource.open(Path.of(args[1]))) {
                    source.inspect(System.out);
                }
                return 0;
            }
            if (args.length == 2 && args[0].startsWith("stage-")) {
                var factory = args[1].startsWith("minefield_adventure_restore_")
                        ? MySqlConnectionFactory.recovery(MySqlConfig.load(), args[1]) : staging(args[1]);
                switch (args[0]) {
                    case "stage-probe" -> probe(factory);
                    case "stage-migrate" -> {
                        new MySqlMigration(factory).initialize();
                        System.out.println("MySQL V001 READY " + factory.schema());
                    }
                    case "stage-trigger-sql" -> printTriggerSql(factory);
                    default -> throw new IllegalArgumentException();
                }
                return 0;
            }
            var mode = switch (args[0]) {
                case "data-dry-run" -> MySqlDataMigration.Mode.DRY_RUN;
                case "data-import" -> MySqlDataMigration.Mode.IMPORT;
                case "data-validate" -> MySqlDataMigration.Mode.VALIDATE;
                case "data-status" -> MySqlDataMigration.Mode.STATUS;
                default -> throw new IllegalArgumentException();
            };
            boolean write = mode == MySqlDataMigration.Mode.IMPORT;
            if (args.length != (write ? 5 : 3)) throw new IllegalArgumentException();
            var factory = !write && ("test".equals(args[1]) || "main".equals(args[1]))
                    ? new MySqlConnectionFactory(MySqlConfig.load(), "test".equals(args[1])) : staging(args[1]);
            try (var source = SqliteMigrationSource.open(Path.of(args[2]))) {
                var result = new MySqlDataMigration(factory).run(mode, source, write ? args[3] : null,
                        write ? args[4] : null);
                System.out.printf("%s target=%s source-sha256=%s target-digest-before=%s plan=%s%n",
                        result.state(), factory.schema(), result.sourceHash(), result.targetHash(), result.token());
                System.out.println("table source target-before insert update same target-only-baseline");
                for (var row : result.tables()) {
                    System.out.printf("%s %d %d %d %d %d %d%n", row.table(), row.source(), row.target(),
                            row.insert(), row.update(), row.same(), row.baselineOnly());
                }
                result.notes().forEach(note -> System.out.println("NOTE " + note));
                result.issues().forEach(issue -> System.out.println("ERROR " + issue));
                return switch (result.state()) {
                    case BLOCKED, DIFFERENT -> 2;
                    default -> 0;
                };
            }
        } catch (IllegalArgumentException failure) {
            System.err.println("Usage: MySqlFoundation data-inspect <sqlite-file>");
            System.err.println("       MySqlFoundation data-prepare <sqlite-backup> <new-v010-file>");
            System.err.println("       MySqlFoundation stage-probe|stage-migrate|stage-trigger-sql stage|fixture");
            System.err.println("       MySqlFoundation data-dry-run|data-status|data-validate stage|fixture|main|test <sqlite-file>");
            System.err.println("       MySqlFoundation data-import stage|fixture <sqlite-file> <source-sha256> <dry-run-plan>");
            return 2;
        } catch (IOException failure) {
            // Lỗi filesystem hoặc nội dung manifest không được in vì có thể chứa dữ liệu cá nhân.
            String message = failure.getClass() == IOException.class || failure instanceof DatabaseArchive.Invalid
                    ? failure.getMessage() : "Could not read verified snapshot or configuration";
            System.err.println(message);
            return 2;
        } catch (SQLException failure) {
            if (failure.getErrorCode() == 1419) {
                System.err.println("V001 needs operator-installed triggers. Use the staging trigger script.");
            } else if ("08007".equals(failure.getSQLState())) {
                System.err.println(failure.getMessage());
            } else {
                System.err.printf("Migration database operation stopped (SQLSTATE=%s, code=%d)%n",
                        failure.getSQLState(), failure.getErrorCode());
                String detail = failure.getMessage();
                if (detail != null && (detail.startsWith("MySQL: ") || detail.startsWith("MySQL V001: ")
                        || detail.startsWith("Import rejected in "))) System.err.println(detail);
            }
            return 2;
        }
    }

    private static MySqlConnectionFactory staging(String selector) throws IOException {
        String schema = switch (selector) {
            case "stage" -> "minefield_adventure_stage";
            case "fixture" -> "minefield_adventure_stage_fixture";
            default -> throw new IllegalArgumentException();
        };
        return MySqlConnectionFactory.staging(MySqlConfig.load(), schema);
    }

    private static void printTriggerSql(MySqlConnectionFactory factory) throws IOException, SQLException {
        try (var c = factory.open(); var sql = c.createStatement();
             var journal = sql.executeQuery("""
                     SELECT CURRENT_USER(), state FROM schema_history
                     WHERE version=1 AND description='triggers'
                     """)) {
            if (!journal.next() || !"STARTED".equals(journal.getString(2)))
                throw new SQLException("Trigger installation requires a pending V001 checkpoint");
            String[] account = journal.getString(1).split("@", -1);
            if (account.length != 2 || !account[0].matches("[A-Za-z0-9_]+") || account[0].equalsIgnoreCase("root")
                    || !account[1].matches("[A-Za-z0-9.%-]+"))
                throw new SQLException("Unsupported trigger definer");
            System.out.println("USE " + factory.schema() + ";");
            System.out.println("DELIMITER $$");
            for (String statement : MySqlMigration.statements(MySqlMigration.resource("V001__triggers.sql"))) {
                String ddl = statement.substring(0, statement.length() - 1);
                System.out.println(ddl.replaceFirst("CREATE TRIGGER",
                        "CREATE DEFINER='" + account[0] + "'@'" + account[1] + "' TRIGGER IF NOT EXISTS") + "$$");
                System.out.println();
            }
            System.out.println("DELIMITER ;");
        }
    }

    private static void probe(MySqlConnectionFactory factory) throws SQLException {
        try (var c = factory.open(); var sql = c.createStatement()) {
            for (String query : new String[]{
                    """
                    SELECT VERSION(), CURRENT_USER(), DATABASE(), CONNECTION_ID(),
                           @@character_set_connection, @@collation_connection,
                           @@collation_database, @@transaction_isolation, @@sql_mode,
                           @@session.time_zone, @@log_bin, @@log_bin_trust_function_creators
                    """,
                    "SHOW SESSION STATUS WHERE Variable_name IN ('Ssl_cipher','Ssl_version')",
                    "SHOW GRANTS",
                    """
                    SELECT (SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE()),
                           (SELECT COUNT(*) FROM information_schema.triggers WHERE trigger_schema=DATABASE())
                    """}) {
                try (var rows = sql.executeQuery(query)) {
                    while (rows.next()) {
                        for (int i = 1; i <= rows.getMetaData().getColumnCount(); i++)
                            System.out.print((i == 1 ? "" : " | ") + rows.getString(i));
                        System.out.println();
                    }
                }
            }
        }
    }
}
