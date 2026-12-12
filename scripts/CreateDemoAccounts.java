import com.minefield.database.Database;
import com.minefield.dao.AccountDao;
import com.minefield.security.Passwords;
import com.minefield.service.AccountService;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/** Khởi tạo DB demo độc lập và lưu thông tin đăng nhập cục bộ ở gốc dự án. */
public class CreateDemoAccounts {
    private static final SecureRandom RANDOM = new SecureRandom();

    public static void main(String[] args) throws Exception {
        if (!Files.isRegularFile(Path.of("pom.xml"))) throw new IllegalStateException("Run from project root");
        Path record = Path.of("DEMO_ACCOUNTS.local.md");
        if (Files.exists(record)) throw new IllegalStateException("The existing local demo record requires review");
        Path root = Files.createDirectories(Path.of("data"));
        Path data = Files.createTempDirectory(root, "demo-10a1-");
        var database = new Database(data.resolve("minefield.db"));
        database.initialize();
        var accounts = new AccountService(database);
        char[] player = password();
        char[] admin = password();
        try {
            createAndCheck(accounts, "demo-player", player, "PLAYER");
            try (var connection = database.open()) {
                connection.setAutoCommit(false);
                new AccountDao().create(connection, "demo-admin", Passwords.encode(admin), "ADMIN");
                connection.commit();
            }
            check(accounts, "demo-admin", admin, "ADMIN");
            String path = data.toString().replace('\\', '/');
            String report = """
                    # Tài khoản Minefield Adventure cục bộ

                    ## Demo dùng lại được

                    | Mục đích | Username | Mật khẩu demo | Quyền | Nguồn | Tình trạng |
                    |---|---|---|---|---|---|
                    | Chơi, Shop/Inventory, tiến trình và thống kê | `demo-player` | `%s` | PLAYER | 10A.1 CreateDemoAccounts | AVAILABLE |
                    | Dashboard, Level Editor, audit, CSV và sao lưu | `demo-admin` | `%s` | ADMIN | 10A.1 CreateDemoAccounts | AVAILABLE |

                    Thư mục dữ liệu hai tài khoản là `%s`, tệp `minefield.db`. Service
                    đã đăng nhập từng tài khoản và đọc lại vai trò trước khi tạo bảng này.
                    Database mới chứa dữ liệu mặc định V010 và hồ sơ demo, với tiến trình
                    của hai vai trò bắt đầu từ trạng thái tài khoản mới.

                    Chạy Java 17 từ gốc dự án, giữ thư mục `lib` cạnh JAR.

                    ```powershell
                    java "-Dminefield.data=%s" -jar target/10a1/minefield-adventure.jar
                    ```

                    ## Fixture và smoke lịch sử

                    - Probe phát hành 0.6.0 trong `target/release-0.6.0/evidence/ReleaseLoginProbe.java`
                      sinh mật khẩu theo UUID trong bộ nhớ mỗi tiến trình. `target/9b2-release-login-probe/jar-data`
                      và `target/9b2-release-login-probe/windows-exe-data` là hai thư mục smoke
                      có DB lưu lại. Thông tin xác thực không xác định được. Trạng thái UNVERIFIED.
                    - `packaged-runtime-check` và `sqlite-v007` cùng thư mục dùng để kiểm runtime/migration.
                      Các DB `target/admin-9b1/smoke-*`, `target/analytics-9a/smoke-*`
                      và `target/progression-8b/smoke-*` là fixture lưu theo phiên kiểm thử, với khả
                      năng đăng nhập chưa được xác minh. Dùng DB demo ở trên cho lượt trình diễn.
                    - `DesktopTest`, `AccountServiceTest` và các integration test dưới `src/test/java`
                      tái tạo fixture riêng cho mỗi lần chạy qua JUnit `@TempDir`. Khi JUnit dọn thư mục
                      sau ca thử, các fixture đó hết vòng đời và chỉ có thể tái tạo bằng cách chạy lại test.
                    - Khi tạo tài khoản demo hoặc smoke dùng lại được, bổ sung kết quả kiểm đăng nhập,
                      thư mục DB, vai trò, mật khẩu thử và lệnh chạy tại đây.
                    """.formatted(new String(player), new String(admin), path, path);
            Files.writeString(record, report, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
            System.out.println("Verified PLAYER and ADMIN in " + path);
        } finally {
            Arrays.fill(player, '\0');
            Arrays.fill(admin, '\0');
        }
    }

    private static void createAndCheck(AccountService accounts, String user, char[] password, String role)
            throws Exception {
        accounts.registerPlayer(user, password);
        check(accounts, user, password, role);
    }

    private static void check(AccountService accounts, String user, char[] password, String role) throws Exception {
        var signed = accounts.login(user, password);
        try {
            if (!accounts.profile(signed).role().equals(role)) throw new IllegalStateException("Unexpected demo role");
        } finally {
            accounts.logout(signed);
        }
    }

    private static char[] password() {
        byte[] bytes = new byte[18];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes).toCharArray();
    }
}
