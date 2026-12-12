import com.minefield.database.MySqlConfig;
import com.minefield.database.MySqlConnectionFactory;
import java.nio.file.Path;

/** Kiểm quyền bằng chính hai danh tính của profile cung cấp, chỉ đọc metadata. */
public class CheckReleaseGrants {
    public static void main(String[] args) throws Exception {
        if (args.length > 1) throw new IllegalArgumentException("Usage: CheckReleaseGrants.java [absolute-profile-directory]");
        Path home = args.length == 0 ? MySqlConfig.releaseHome() : Path.of(args[0]);
        if (!home.isAbsolute()) throw new IllegalArgumentException("Expected an absolute profile directory");
        var runtime = MySqlConnectionFactory.recovery(MySqlConfig.loadReleaseRuntime(home), MySqlConfig.RELEASE_INITIAL);
        var recovery = MySqlConnectionFactory.recovery(MySqlConfig.loadReleaseRecovery(home), MySqlConfig.RELEASE_CANDIDATE);
        runtime.verifyReleaseAccountGrants();
        recovery.verifyReleaseAccountGrants();
        System.out.println("MYSQL_RELEASE_GRANTS_OK runtime recovery");
    }
}
