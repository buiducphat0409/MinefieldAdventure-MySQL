import com.minefield.database.MySqlConfig;
import com.minefield.database.MySqlConnectionFactory;
import com.minefield.database.MySqlMigration;
import com.minefield.service.AccountService;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

/** Kiểm hai vai trò trên staging từ hồ sơ demo SQLite cục bộ. Chỉ in vai trò và trạng thái. */
public final class VerifyMigratedDemoAccounts {
    private static final Pattern DEMO = Pattern.compile(
            "(?m)^\\| [^|]+\\| `(demo-player|demo-admin)` \\| `([^`]+)` \\| (PLAYER|ADMIN) \\|");

    public static void main(String[] args) {
        try {
            if (args.length != 1) throw new IllegalArgumentException();
            var mysql = MySqlConnectionFactory.staging(MySqlConfig.load(), "minefield_adventure_stage");
            new MySqlMigration(mysql).verifyReady();
            var accounts = new AccountService(mysql);
            var rows = DEMO.matcher(Files.readString(Path.of(args[0]), StandardCharsets.UTF_8));
            var roles = new HashSet<String>();
            while (rows.find()) {
                String role = rows.group(3);
                char[] password = rows.group(2).toCharArray();
                try {
                    if (!roles.add(role)) throw new IllegalStateException();
                    var session = accounts.login(rows.group(1), password);
                    try {
                        if (!role.equals(accounts.profile(session).role())) throw new IllegalStateException();
                    } finally { accounts.logout(session); }
                } finally { Arrays.fill(password, '\0'); }
            }
            if (!roles.equals(Set.of("PLAYER", "ADMIN"))) throw new IllegalStateException();
            System.out.println("MIGRATED_DEMO PLAYER=AVAILABLE ADMIN=AVAILABLE");
        } catch (Exception failure) {
            System.err.println("MIGRATED_DEMO login verification failed");
            System.exit(1);
        }
    }
}
