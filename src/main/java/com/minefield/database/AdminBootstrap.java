package com.minefield.database;

import com.minefield.i18n.Messages;
import com.minefield.service.AccountService;
import java.util.Arrays;
import java.util.Locale;

/** Điểm vào triển khai tương tác. Mật khẩu MySQL và mật khẩu game chỉ nhập tại console. */
public final class AdminBootstrap {
    private AdminBootstrap() {}

    public static void main(String[] args) {
        var words = Messages.forLocale(Locale.forLanguageTag(System.getProperty("minefield.language", "vi")));
        var console = System.console();
        if (console == null || args.length > 1) {
            System.err.println("Use an interactive console: com.minefield.database.AdminBootstrap [mysql-port]");
            System.exit(2);
            return;
        }
        char[] sqlPassword = null, password = null, confirmation = null;
        int result = 1;
        try {
            int port = args.length == 0 ? 3306 : Integer.parseInt(args[0]);
            if (port < 1 || port > 65535) throw new IllegalArgumentException("MySQL port out of range");
            sqlPassword = console.readPassword("MySQL minefield_dev@127.0.0.1, port %d: ", port);
            if (sqlPassword == null) throw new IllegalArgumentException("Cancelled");
            var operator = new MySqlConnectionFactory(MySqlConfig.bootstrapOperator(port, sqlPassword), false);
            Arrays.fill(sqlPassword, '\0');
            new MySqlMigration(operator).verifyReady();
            String username = console.readLine("%s: ", words.getString("username"));
            if (username == null) throw new IllegalArgumentException("Cancelled");
            password = console.readPassword("%s: ", words.getString("passwordNew"));
            confirmation = console.readPassword("%s: ", words.getString("confirmPassword"));
            if (password == null || confirmation == null) throw new IllegalArgumentException("Cancelled");
            if (!Arrays.equals(password, confirmation)) throw new AccountService.Rejected("err.confirm");
            AccountService.bootstrapFirstAdmin(operator, username, password);
            System.out.println("ADMIN_BOOTSTRAP_OK " + operator.schema());
            result = 0;
        } catch (AccountService.Rejected denied) {
            System.err.println(words.getString(denied.getMessage()));
        } catch (AccountService.CommitUnknown unknown) {
            System.err.println(words.getString("err.mysql.unknown"));
        } catch (Exception failure) {
            System.err.println("ADMIN_BOOTSTRAP_FAILED Check the MySQL operator account, port and V001 readiness.");
        } finally {
            if (sqlPassword != null) Arrays.fill(sqlPassword, '\0');
            if (password != null) Arrays.fill(password, '\0');
            if (confirmation != null) Arrays.fill(confirmation, '\0');
        }
        if (result != 0) System.exit(result);
    }
}
