import com.minefield.dao.GameDao;
import com.minefield.database.MySqlConfig;
import com.minefield.database.MySqlConnectionFactory;
import com.minefield.service.AccountService;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

/** Kiểm tài khoản game smoke bằng JDBC thật, chỉ ghi trong schema test. */
public class MySqlSmokeAccounts {
    private static final Path FILE = Path.of("DEMO_ACCOUNTS.local.md");
    private static final Pattern ROW = Pattern.compile("\\| (ADMIN|PLAYER) \\| (mf3a_demo_[a-z0-9_]+) \\| ([0-9a-f-]{36}) \\|");
    private record Login(String role, String username, String password) {}

    public static void main(String[] args) throws Exception {
        if (args.length != 1 || !List.of("prepare", "verify").contains(args[0]))
            throw new IllegalArgumentException("Usage: MySqlSmokeAccounts prepare|verify");
        boolean prepare = args[0].equals("prepare");
        var factory = new MySqlConnectionFactory(MySqlConfig.load(), true);
        verifyDestination(factory);
        if (prepare && Files.notExists(FILE)) {
            String suffix = UUID.randomUUID().toString().substring(0, 8);
            Files.writeString(FILE, document(List.of(
                    new Login("ADMIN", "mf3a_demo_admin_" + suffix, UUID.randomUUID().toString()),
                    new Login("PLAYER", "mf3a_demo_player_" + suffix, UUID.randomUUID().toString())),
                    "PENDING"), StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
        }
        var text = Files.readString(FILE, StandardCharsets.UTF_8);
        var logins = text.lines().map(ROW::matcher).filter(java.util.regex.Matcher::matches)
                .map(m -> new Login(m.group(1), m.group(2), m.group(3))).toList();
        if (logins.size() != 2 || !logins.get(0).role().equals("ADMIN") || !logins.get(1).role().equals("PLAYER"))
            throw new IllegalStateException("Unexpected local smoke account file");
        var service = new AccountService(factory);
        for (Login login : logins) verifyLogin(factory, service, login, prepare);
        Files.writeString(FILE, document(logins, "AVAILABLE"), StandardCharsets.UTF_8);
        System.out.println("MYSQL_SMOKE_ADMIN_AND_PLAYER_OK");
    }

    private static void verifyDestination(MySqlConnectionFactory factory) throws SQLException {
        if (!factory.schema().equals("minefield_adventure_test")) throw new IllegalStateException("Test schema required");
        try (var c = factory.open();
             var q = c.createStatement();
             var r = q.executeQuery("SELECT DATABASE(), CURRENT_USER(), @@port")) {
            if (!r.next() || !r.getString(1).equals(factory.schema())
                    || !r.getString(2).equals("minefield_dev@127.0.0.1") || r.getInt(3) != 3306
                    || !c.getMetaData().getURL().equals("jdbc:mysql://127.0.0.1:3306/minefield_adventure_test"))
                throw new IllegalStateException("Unexpected MySQL smoke destination");
        }
    }

    private static void verifyLogin(MySqlConnectionFactory factory, AccountService service, Login login,
            boolean prepare) throws Exception {
        char[] password = login.password().toCharArray();
        try {
            if (prepare) {
                boolean exists;
                try (var c = factory.open(); var q = GameDao.query(c, "SELECT 1 FROM users WHERE username=?", login.username());
                     var r = q.executeQuery()) {
                    exists = r.next();
                }
                if (!exists) service.create(login.username(), password, login.role().equals("ADMIN"));
            }
            var session = service.login(login.username(), password);
            try {
                if (!service.profile(session).role().equals(login.role()))
                    throw new IllegalStateException("Unexpected role for smoke account");
            } finally {
                service.logout(session);
            }
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private static String document(List<Login> logins, String status) {
        var sb = new StringBuilder("""
                # Tài khoản smoke riêng cho MySQL 11A.3a

                Schema minefield_adventure_test trên 127.0.0.1:3306.
                Dùng để đăng nhập thử qua AccountService. Không dùng làm tài khoản nộp hoặc phát hành.

                """);
        sb.append("Trạng thái ").append(status).append(". AVAILABLE xác nhận cả hai vai trò đã đăng nhập thành công qua JDBC.\n\n");
        sb.append("| Role | Username | Password |\n|---|---|---|\n");
        for (var login : logins)
            sb.append("| ").append(login.role()).append(" | ").append(login.username()).append(" | ")
                    .append(login.password()).append(" |\n");
        return sb.append("\nXác minh lại bằng lệnh dưới đây chạy từ thư mục gốc dự án.\n\n~~~powershell\n")
                .append("java -cp \"target/11a3a/minefield-adventure.jar;target/11a3a/lib/*\" scripts/MySqlSmokeAccounts.java verify\n")
                .append("~~~\n").toString();
    }
}
