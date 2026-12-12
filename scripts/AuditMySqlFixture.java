import com.minefield.database.MySqlConfig;
import com.minefield.database.MySqlConnectionFactory;
import com.minefield.database.MySqlMigration;
import com.minefield.database.MySqlRecoveryRoute;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Read-only MySQL observations and a local routing drill on the two 11A.5c fixture catalogs. */
public class AuditMySqlFixture {
    private static final String INITIAL = MySqlConfig.DEPLOYMENT_INITIAL;
    private static final String CANDIDATE = MySqlConfig.DEPLOYMENT_CANDIDATE;

    public static void main(String[] args) throws Exception {
        var runtime = MySqlConfig.loadRuntime();
        var recovery = MySqlConfig.loadRecovery();
        for (String schema : List.of(INITIAL, CANDIDATE)) {
            inspect(runtime, schema, "minefield_app@127.0.0.1");
            inspect(recovery, schema, "minefield_recover@127.0.0.1");
        }

        Path scratch = Files.createTempDirectory(Files.createDirectories(Path.of(".cache")), "10b1b-route-");
        System.out.println("scratch=" + scratch);
        Path original = Files.createDirectory(scratch.resolve("complete"));
        var route = new MySqlRecoveryRoute(runtime, recovery, original, INITIAL, CANDIDATE);
        checkConnection(route, INITIAL, 0);
        // Synthetic event tests only the routing component. No archive or SQL write is involved.
        var event = new MySqlRecoveryRoute.Event(UUID.randomUUID().toString(), 0, Instant.now().toString(),
                INITIAL, CANDIDATE, "audit-fixture", "0".repeat(64), "audit-fixture", "0".repeat(64));
        route.maintenance(() -> route.activate(route.state(), event));
        checkConnection(new MySqlRecoveryRoute(runtime, recovery, original, INITIAL, CANDIDATE), CANDIDATE, 1);

        Path partial = Files.createDirectory(scratch.resolve("journal-only"));
        for (String phase : List.of("PREPARED", "COMMITTED")) {
            String name = "mysql-recovery-" + event.id() + "-" + phase + ".json";
            Files.copy(original.resolve(name), partial.resolve(name));
        }
        MySqlRecoveryRoute reopened;
        try {
            reopened = new MySqlRecoveryRoute(runtime, recovery, partial, INITIAL, CANDIDATE);
        } catch (IOException refused) {
            System.out.println("Partial routing metadata refused at startup");
            return;
        }
        if (reopened.state().generation() == 0) {
            checkConnection(reopened, INITIAL, 0);
            System.out.println("B-05 REPRODUCED: journal-only restart serves initial catalog");
            System.exit(5);
        }
        checkConnection(reopened, CANDIDATE, 1);
    }

    private static void checkConnection(MySqlRecoveryRoute route, String schema, long generation)
            throws SQLException, IOException {
        try (var connection = route.open(); var query = connection.createStatement();
             var row = query.executeQuery("SELECT DATABASE()")) {
            if (!row.next() || !schema.equals(row.getString(1)) || generation != route.state().generation())
                throw new IllegalStateException("Routing state and physical connection disagree");
            System.out.printf("generation=%d database=%s%n", generation, schema);
        }
    }

    private static void inspect(MySqlConfig profile, String schema, String identity) throws Exception {
        var factory = MySqlConnectionFactory.recovery(profile, schema);
        try (var connection = factory.open(); var query = connection.createStatement()) {
            connection.setReadOnly(true);
            connection.setAutoCommit(false);
            try (var row = query.executeQuery("SELECT @@port, CURRENT_USER(), DATABASE(), VERSION(), CURRENT_ROLE()")) {
                if (!row.next() || row.getInt(1) != 3306 || !identity.equals(row.getString(2))
                        || !schema.equals(row.getString(3)))
                    throw new IllegalStateException("Unexpected fixture endpoint, identity or catalog");
                System.out.printf("fixture=%s user=%s port=3306 version=%s role=%s%n",
                        schema, identity, row.getString(4), row.getString(5));
            }
            try (var row = query.executeQuery("SHOW SESSION STATUS LIKE 'Ssl_version'")) {
                if (!row.next() || !row.getString(2).startsWith("TLS"))
                    throw new IllegalStateException("Expected encrypted fixture connection");
                System.out.println("transport=" + row.getString(2));
            }
            try (var rows = query.executeQuery("SHOW GRANTS")) {
                int grants = 0;
                while (rows.next()) grants++;
                System.out.println("grantRows=" + grants);
            }
            try (var row = query.executeQuery("SELECT COUNT(*) FROM schema_history WHERE version=1 AND state='DONE'")) {
                if (!row.next() || row.getInt(1) != 26) throw new IllegalStateException("Unexpected V001 journal");
            }
            connection.rollback();
        }
        new MySqlMigration(factory).verifyReady();
        System.out.println("V001 READY, 26 DONE");
    }
}
