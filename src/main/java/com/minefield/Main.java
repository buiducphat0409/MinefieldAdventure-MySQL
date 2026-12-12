package com.minefield;

import com.minefield.dao.DifficultyDao;
import com.minefield.database.Database;
import com.minefield.database.MySqlConfig;
import com.minefield.database.MySqlConnectionFactory;
import com.minefield.database.MySqlMigration;
import com.minefield.database.MySqlRecoveryRoute;
import java.nio.file.Files;
import java.nio.file.Path;
import com.minefield.engine.BoardConfig;
import com.minefield.i18n.Messages;
import com.minefield.view.GameFrame;
import com.minefield.view.GameStyle;
import com.minefield.service.AccountService;
import java.awt.GraphicsEnvironment;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.*;

/** Launcher mặc định mở GameFrame qua hồ sơ MySQL phát hành. */
public final class Main {
    private Main() {}

    /** Dùng tiếng Việt trong bundle gốc kể cả khi Windows đặt ngôn ngữ mặc định là tiếng Anh. */
    public static ResourceBundle messages(Locale locale) {
        return Messages.forLocale(locale);
    }

    public static void main(String[] args) {
        var locale = Locale.forLanguageTag(System.getProperty("minefield.language", "vi"));
        var words = messages(locale);
        String option = args.length == 0 ? "" : args[0];
        boolean releaseCheck = args.length == 1 && "--mysql-release-check".equals(option);
        boolean runtimeCheck = args.length == 1 && "--mysql-runtime-check".equals(option);
        boolean sqliteCheck = args.length == 1 && "--check".equals(option);
        JWindow splash=null;
        try {
            if (!GraphicsEnvironment.isHeadless() && (args.length==0 || option.equals("--mysql-runtime-test")
                    || option.equals("--mysql-runtime-recovery") || option.equals("--mysql-recovery") || option.equals("--mysql-test"))) {
                var pending=new java.util.concurrent.FutureTask<JWindow>(() -> splash(words));
                SwingUtilities.invokeAndWait(pending);
                splash=pending.get();
            }
            if (args.length == 0 || releaseCheck) {
                var home = MySqlConfig.releaseHome();
                var runtime = MySqlConfig.loadReleaseRuntime(home);
                var recovery = MySqlConfig.loadReleaseRecovery(home);
                var route = new MySqlRecoveryRoute(runtime, recovery, Files.createDirectories(home.resolve("route")),
                        MySqlConfig.RELEASE_INITIAL, MySqlConfig.RELEASE_CANDIDATE);
                var presets = readyPresets(route, true);
                if (releaseCheck) System.out.println("MySQL release V001 READY " + route.state().catalog());
                else show(presets, words, new AccountService(route),splash);
                return;
            }
            if (option.startsWith("--mysql-runtime")) {
                var config = MySqlConfig.loadRuntime();
                if ("--mysql-runtime-recovery".equals(option) && args.length == 2) {
                    var route = new MySqlRecoveryRoute(config, MySqlConfig.loadRecovery(), Path.of(args[1]),
                            MySqlConfig.DEPLOYMENT_INITIAL, MySqlConfig.DEPLOYMENT_CANDIDATE);
                    show(readyPresets(route, true), words, new AccountService(route),splash);
                    return;
                }
                if (args.length != 1 || !("--mysql-runtime-test".equals(option) || "--mysql-runtime-check".equals(option)))
                    throw new IllegalArgumentException("Use --mysql-runtime-test, --mysql-runtime-check or --mysql-runtime-recovery <directory>");
                var factory = new MySqlConnectionFactory(config, false);
                new MySqlMigration(factory).verifyReady();
                if (runtimeCheck) {
                    System.out.println("MySQL runtime V001 READY " + factory.schema());
                    return;
                }
                show(new DifficultyDao(factory).presets(), words, new AccountService(factory),splash);
                return;
            }
            if (args.length > 0 && "--mysql-recovery".equals(args[0])) {
                if (args.length != 4) throw new IllegalArgumentException("--mysql-recovery <directory> <initial> <candidate>");
                var route = new MySqlRecoveryRoute(MySqlConfig.load(), Path.of(args[1]), args[2], args[3]);
                show(readyPresets(route, false), words, new AccountService(route),splash);
                return;
            }
            if (args.length==1 && "--mysql-test".equals(args[0])) {
                var factory=new MySqlConnectionFactory(MySqlConfig.load(),true);
                new MySqlMigration(factory).verifyReady();
                show(new DifficultyDao(factory).presets(), words, new AccountService(factory),splash);
                return;
            }
            if (sqliteCheck) {
                var db = new Database(Database.defaultFile());
                db.initialize();
                var presets = new DifficultyDao(db).presets();
                System.out.println("SQLite OK | Classic presets: " + String.join(", ", presets.keySet()));
                return;
            }
            throw new IllegalArgumentException("Unknown launcher option");
        } catch (Exception failure) {
            String status = sqliteCheck ? "dbError" : runtimeFailure(failure);
            var logger = Logger.getLogger(Main.class.getName());
            if (sqliteCheck) logger.log(Level.SEVERE, "SQLite diagnostic failed", failure);
            else logger.severe(status);
            if (!releaseCheck && !runtimeCheck && !sqliteCheck && !GraphicsEnvironment.isHeadless()) {
                try { showStartupError(words,status,splash); }
                catch(InterruptedException interrupted) { Thread.currentThread().interrupt(); }
                catch(java.lang.reflect.InvocationTargetException dialogFailed) { logger.severe("Startup dialog unavailable"); }
            }
            System.exit(1);
        }
    }

    private static String runtimeFailure(Exception failure) {
        if (failure instanceof MySqlRecoveryRoute.InvalidState) return "db.mysqlRecoveryRoute";
        if (failure instanceof java.sql.SQLException sql) {
            return switch (sql.getErrorCode()) {
                case 1045 -> "db.mysqlAuthentication";
                case 1044, 1049, 1142, 1146, 1356, 1449 -> "db.mysqlSchema";
                default -> java.util.Objects.toString(sql.getSQLState(), "").startsWith("08")
                        ? "db.mysqlConnection" : "db.mysqlSchema";
            };
        }
        return "db.mysqlConfiguration";
    }

    private static Map<String, BoardConfig> readyPresets(MySqlRecoveryRoute route, boolean deployment)
            throws java.io.IOException, java.sql.SQLException {
        return route.shared(() -> {
            var current = route.active();
            new MySqlMigration(current).verifyReady();
            current.verifyReleaseAccountGrants();
            if (deployment && route.restoreTargetAvailable()) {
                var recovery = route.candidateWriter();
                new MySqlMigration(recovery).verifyReady();
                recovery.verifyReleaseAccountGrants();
            }
            return new DifficultyDao(current).presets();
        });
    }
    private static JWindow splash(ResourceBundle words) {
        var window=new JWindow();
        var panel=new JPanel(new java.awt.BorderLayout(8,12));
        panel.setBorder(BorderFactory.createEmptyBorder(24,24,24,24));
        var title=new JLabel("Minefield Adventure",SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(24f));
        panel.add(title,java.awt.BorderLayout.NORTH);
        panel.add(new JLabel(words.getString("startup.loading"),SwingConstants.CENTER));
        var progress=new JProgressBar();
        progress.setIndeterminate(true);
        panel.add(progress,java.awt.BorderLayout.SOUTH);
        window.setContentPane(panel);
        window.pack();
        window.setLocationRelativeTo(null);
        window.setVisible(true);
        return window;
    }

    private static void showStartupError(ResourceBundle words,String status,JWindow splash)
            throws InterruptedException,java.lang.reflect.InvocationTargetException {
        SwingUtilities.invokeAndWait(()->{
            if(splash!=null) splash.dispose();
            JOptionPane.showMessageDialog(null,words.getString(status),"Minefield Adventure",JOptionPane.ERROR_MESSAGE);
        });
    }

    private static void show(Map<String,BoardConfig> presets, ResourceBundle words, AccountService accounts,JWindow splash)
            throws InterruptedException,java.lang.reflect.InvocationTargetException {
        GameStyle.preload();
        SwingUtilities.invokeAndWait(() -> {
            GameStyle.install(false, false);
            new GameFrame(presets, words, accounts).setVisible(true);
            if(splash!=null) splash.dispose();
        });
    }
}
