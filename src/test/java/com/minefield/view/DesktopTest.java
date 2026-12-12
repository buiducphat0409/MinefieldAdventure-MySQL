package com.minefield.view;

import com.formdev.flatlaf.FlatDarkLaf;
import com.minefield.Main;
import com.minefield.dao.DifficultyDao;
import com.minefield.database.Database;
import com.minefield.engine.Board;
import com.minefield.engine.GameMode;
import com.minefield.engine.GameRun;
import com.minefield.service.AccountService;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.MouseEvent;
import java.nio.file.Path;
import java.util.Base64;
import java.util.BitSet;
import java.util.Locale;
import java.util.ResourceBundle;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class DesktopTest {
    @TempDir
    Path temp;

    @Test void formatsDatesAndDurationsIndependentlyOfHostZone() {
        assertEquals("31/12/2026 23:59:59",DisplayFormat.timestamp("2026-12-31 16:59:59.999999"));
        assertEquals("23:59:59",DisplayFormat.dailyFinishedAt("2026-12-31 16:59:59","2026-12-31"));
        assertEquals("01/01/2027 00:00:00",DisplayFormat.dailyFinishedAt("2026-12-31 17:00:00","2026-12-31"));
        assertEquals("01/01/2027 00:00:00",DisplayFormat.timestamp("2026-12-31T17:00:00Z"));
        assertEquals("01/01/2027 00:00:00",DisplayFormat.timestamp("2027-01-01T00:00:00+07:00"));
        assertEquals("29/02/2024",DisplayFormat.storedDate("2024-02-29"));
        assertEquals(java.time.LocalDate.of(2024,2,29),DisplayFormat.parseDate(" 29/02/2024 "));
        assertThrows(java.time.format.DateTimeParseException.class,()->DisplayFormat.parseDate("29/02/2025"));
        assertEquals("—",DisplayFormat.timestamp(null));
        assertEquals("0 s",DisplayFormat.seconds(0L));
        assertEquals("0.007 s",DisplayFormat.seconds(7L));
        assertEquals("91.259 s",DisplayFormat.seconds(91259L));
        assertEquals("—",DisplayFormat.seconds(null));
    }

    @Test void startupSplashHandsOffToGameOrLocalizedError() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        var words=Main.messages(Locale.ENGLISH);
        var splash=Main.class.getDeclaredMethod("splash",ResourceBundle.class);
        var show=Main.class.getDeclaredMethod("show",java.util.Map.class,ResourceBundle.class,AccountService.class,JWindow.class);
        var error=Main.class.getDeclaredMethod("showStartupError",ResourceBundle.class,String.class,JWindow.class);
        splash.setAccessible(true);show.setAccessible(true);error.setAccessible(true);
        var db=new Database(temp.resolve("startup.db"));db.initialize();
        var waiting=onEdt(()->(JWindow)splash.invoke(null,words));
        GameFrame opened=null;
        try {
            assertNotNull(onEdt(()->visible(waiting,JLabel.class,words.getString("startup.loading"))));
            assertTrue(onEdt(()->visible(waiting,JProgressBar.class,null).isIndeterminate()));
            show.invoke(null,new DifficultyDao(db).presets(),words,new AccountService(db),waiting);
            assertFalse(onEdt(waiting::isDisplayable));
            opened=onEdt(()->java.util.Arrays.stream(java.awt.Window.getWindows()).filter(GameFrame.class::isInstance)
                    .map(GameFrame.class::cast).filter(GameFrame::isShowing).findFirst().orElseThrow());
        } finally {
            GameFrame frame=opened;
            onEdt(()->{waiting.dispose();if(frame!=null)frame.dispose();return null;});
            if(frame!=null)assertTrue(frame.awaitStorageClosed());
        }
        var vi=Main.messages(Locale.forLanguageTag("vi"));
        var failing=onEdt(()->(JWindow)splash.invoke(null,vi));
        var notice=new java.util.concurrent.FutureTask<>(()->error.invoke(null,vi,"db.mysqlConfiguration",failing));
        new Thread(notice,"startup-error-fixture").start();
        try {
            awaitCondition(()->onEdt(()->java.util.Arrays.stream(java.awt.Window.getWindows())
                    .anyMatch(w->visible(w,JLabel.class,vi.getString("db.mysqlConfiguration"))!=null)));
            assertFalse(onEdt(failing::isDisplayable));
        } finally {
            onEdt(()->{for(var window:java.awt.Window.getWindows())
                if(window instanceof JDialog && window.isShowing())window.dispose();failing.dispose();return null;});
            notice.get(5,java.util.concurrent.TimeUnit.SECONDS);
        }
    }

    @Test void localeAndControlsFollowAccountIntoHomeShopAndBoard() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        var db=new Database(temp.resolve("locale-controls.db"));db.initialize();
        var auth=new AccountService(db);
        String password="locale-controls-test";
        auth.create("Navigator",password.toCharArray(),false);
        var player=auth.login("Navigator",password.toCharArray());
        var vi=Main.messages(Locale.forLanguageTag("vi"));var en=Main.messages(Locale.ENGLISH);
        auth.language(player,"en");
        auth.controls(player,new com.minefield.model.ControlSettings(40,com.minefield.model.ControlSettings.Movement.WASD,
                "E","G","Q","P",true));
        var presets=new DifficultyDao(db).presets();
        var frame=onEdt(()->{var window=new GameFrame(presets,vi,auth);window.setVisible(true);return window;});
        try {
            onEdt(()->{
                fill(frame,vi.getString("username"),"Navigator");fill(frame,vi.getString("password"),password);
                visible(frame,JButton.class,vi.getString("login")).doClick();return null;
            });
            awaitLabel(frame,en.getString("displayName"));
            onEdt(()->{
                frame.validate();
                var left=visible(frame,JButton.class,en.getString("saveProfile"));
                var right=visible(frame,JButton.class,en.getString("changePassword"));
                var account=visible(frame,AccountPanel.class,null);
                assertNotNull(account);
                var scroll=visible(account,JScrollPane.class,null);
                assertNotNull(left);
                assertNotNull(right);
                assertNotNull(scroll);
                assertSame(left.getParent(),right.getParent());
                assertEquals(left.getY(),right.getY());
                assertTrue(left.getX()<right.getX());
                assertEquals(left.getSize(),right.getSize());
                assertFalse(scroll.getVerticalScrollBar().isVisible(),
                        ()->"Profile content "+scroll.getViewport().getViewSize()+" exceeds "+scroll.getViewport().getExtentSize());
                return null;
            });
            click(frame,en.getString("play"));awaitLabel(frame,en.getString("mode"));
            click(frame,en.getString("shop.STORE"));awaitLabel(frame,en.getString("shop.gold"));
            click(frame,en.getString("back"));awaitLabel(frame,en.getString("mode"));
            click(frame,en.getString("start"));awaitLabel(frame,en.getString("state.READY"));
            onEdt(()->{
                var canvas=visible(frame,BoardCanvas.class,null);
                assertEquals(360,canvas.getPreferredSize().width);
                assertEquals("E",canvas.getInputMap(JComponent.WHEN_FOCUSED).get(KeyStroke.getKeyStroke("E")));
                assertNull(canvas.getInputMap(JComponent.WHEN_FOCUSED).get(KeyStroke.getKeyStroke("UP")));
                return null;
            });
            click(frame,en.getString("home"));awaitLabel(frame,en.getString("mode"));
            click(frame,en.getString("history"));
            awaitLabel(frame,en.getString("analytics.start"));
            onEdt(()->{fill(frame,en.getString("analytics.start"),"invalid-date");return null;});
            click(frame,en.getString("filter"));awaitLabel(frame,en.getString("invalid"));
            click(frame,en.getString("back"));awaitLabel(frame,en.getString("mode"));
            click(frame,en.getString("account"));awaitLabel(frame,en.getString("displayName"));
            awaitEnabledButton(frame,en.getString("settings.language"));
            SwingUtilities.invokeLater(()->visible(frame,JButton.class,en.getString("settings.language")).doClick());
            answerDialog(frame,"Tiếng Việt");
            awaitLabel(frame,vi.getString("displayName"));
            click(frame,vi.getString("play"));awaitLabel(frame,vi.getString("mode"));
            SwingUtilities.invokeLater(()->visible(frame,JButton.class,vi.getString("settings.controls")).doClick());
            awaitCondition(()->onEdt(()->{
                var dialog=visibleDialog(frame);
                if(dialog==null)return false;
                var tile=visible(dialog,JLabel.class,vi.getString("tile"));
                if(tile==null)return false;
                ((JComboBox<?>)tile.getLabelFor()).setSelectedItem("28");
                return true;
            }));
            answerDialog(frame,JOptionPane.OK_OPTION);
            awaitCondition(()->auth.profileSnapshot(player).controls().tile()==28);
            click(frame,vi.getString("shop.STORE"));awaitLabel(frame,vi.getString("shop.gold"));
            click(frame,vi.getString("back"));awaitLabel(frame,vi.getString("mode"));
            click(frame,vi.getString("account"));awaitLabel(frame,vi.getString("displayName"));
            awaitEnabledButton(frame,vi.getString("logout"));
            click(frame,vi.getString("logout"));
            awaitLabel(frame,vi.getString("username"));
            loginForAdmin(frame,vi,"Navigator",password);
            assertEquals(28,onEdt(frame::controls).tile());
            awaitEnabledButton(frame,vi.getString("settings.language"));
            SwingUtilities.invokeLater(()->visible(frame,JButton.class,vi.getString("settings.language")).doClick());
            answerDialog(frame,"English");
            awaitLabel(frame,en.getString("displayName"));
            awaitEnabledButton(frame,en.getString("logout"));
            click(frame,en.getString("logout"));
            awaitEnabledButton(frame,vi.getString("guest"));
            click(frame,vi.getString("guest"));
            assertEquals(com.minefield.model.ControlSettings.DEFAULT,onEdt(frame::controls));
        } finally {
            onEdt(()->{for(var window:frame.getOwnedWindows())window.dispose();frame.dispose();return null;});
            assertTrue(frame.awaitStorageClosed());
        }
    }

    private static <T> T onEdt(java.util.concurrent.Callable<T> task) throws Exception {
        var result = new java.util.concurrent.FutureTask<>(task);
        SwingUtilities.invokeAndWait(result);
        return result.get();
    }

    private static void awaitLabel(GameFrame frame, String text) throws Exception {
        long deadline = System.nanoTime() + 10_000_000_000L;
        do {
            if (onEdt(() -> visible(frame, JLabel.class, text) != null))
                return;
            Thread.sleep(25);
        } while (System.nanoTime() < deadline);
        fail("Timed out waiting for " + text + " in " + onEdt(() -> visibleLabels(frame)));
    }

    private static String visibleLabels(Component c) {
        if (!c.isShowing()) return "";
        if (c instanceof JLabel label) return " ["+label.getText()+"]";
        StringBuilder out=new StringBuilder();
        if(c instanceof Container group) for(var child:group.getComponents()) out.append(visibleLabels(child));
        return out.toString();
    }

    private static void awaitEnabledButton(GameFrame frame, String text) throws Exception {
        long deadline=System.nanoTime()+5_000_000_000L;
        while(System.nanoTime()<deadline){
            if(onEdt(()->{
                var button=visible(frame,JButton.class,text);
                return button!=null && button.isEnabled();
            })) return;
            Thread.sleep(25);
        }
        fail("Timed out waiting for enabled button "+text);
    }

    private static void fill(GameFrame frame, String label, String text) {
        var field = (JTextField) visible(frame, JLabel.class, label).getLabelFor();
        field.setText(text);
    }

    @ParameterizedTest
    @ValueSource(strings = {"en", "vi"})
    void progressionShowsCommittedAdventureAndClaimsMissionInBothLanguages(String language) throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        var db = new Database(temp.resolve("progression-ui.db"));
        db.initialize();
        try (var c = db.open()) {
            com.minefield.dao.GameDao.update(c, "UPDATE missions SET active=0 WHERE period='DAY' AND code<>'day-star'");
        }
        var auth = new AccountService(db);
        String password = "progression-ui-password";
        auth.create("Explorer", password.toCharArray(), false);
        var player = auth.login("Explorer", password.toCharArray());
        var stage = com.minefield.adventure.Campaign.route().get(0).level();
        auth.games().startAdventure(player, stage);
        var path = com.minefield.adventure.LevelValidator.threeStars(stage, 1000, 3000, () -> false).path();
        var words = Main.messages(Locale.forLanguageTag(language));
        var presets = new DifficultyDao(db).presets();
        var frame = onEdt(() -> {
            FlatDarkLaf.setup();
            var window = new GameFrame(presets, words, auth);
            window.setVisible(true);
            return window;
        });
        try {
            signInProgression(frame, words, password);
            awaitLabel(frame, words.getString("progress.title.rookie"));
            click(frame, words.getString("play"));
            awaitLabel(frame, words.getString("mode"));
            awaitXpBar(frame, 0);
            click(frame, words.getString("saves"));
            awaitLabel(frame, words.getString("page") + " 1 · 1");
            click(frame, words.getString("resume"));
            awaitLabel(frame, language.equals("en") ? stage.nameEn() : stage.nameVi());
            for (var direction : path) adventureKey(frame, switch (direction) {
                case NORTH -> "UP";
                case EAST -> "RIGHT";
                case SOUTH -> "DOWN";
                case WEST -> "LEFT";
            });
            awaitLabel(frame, "★ 3/3");
            awaitXpBar(frame, 37);
            assertTrue(onEdt(() -> visible(frame, JTextArea.class, null).getText().contains("140 Gold · 175 XP")));
            click(frame, words.getString("home"));
            awaitLabel(frame, words.getString("shop.gold") + " 140");
            awaitXpBar(frame, 37);
            click(frame, words.getString("progress.center"));
            var achievements = awaitTable(frame, words.getString("progress.state.COMPLETE"));
            assertEquals(55, (int) onEdt(achievements::getRowCount));
            SwingUtilities.invokeAndWait(() -> {
                var search = visible(frame, JTextField.class, null);
                search.setText(language.equals("en") ? "First stage" : "Màn đầu tiên");
            });
            assertEquals(1, (int) onEdt(achievements::getRowCount));
            SwingUtilities.invokeAndWait(() -> {
                var tabs = visible(frame,JTabbedPane.class,null);
                tabs.setSelectedIndex(tabs.indexOfTab(words.getString("progress.daily")));
            });
            var missions = awaitTable(frame, words.getString("progress.state.COMPLETE"));
            SwingUtilities.invokeAndWait(() -> missions.setRowSelectionInterval(0, 0));
            awaitEnabledButton(frame, words.getString("progress.claim"));
            click(frame, words.getString("progress.claim"));
            awaitLabel(frame, "30 Gold · 55 XP");
            awaitXpBar(frame, 65);
            awaitTable(frame, words.getString("progress.state.CLAIMED"));
            capture(frame, "progression-" + language + ".png");
            assertEquals(230, auth.profile(player).xp());
            assertEquals(170, auth.shop().balance(player));
            click(frame, words.getString("home"));
            click(frame, words.getString("account"));
            awaitLabel(frame, "XP 230");
            click(frame, words.getString("logout"));
            signInProgression(frame, words, password);
            awaitLabel(frame, "XP 230");
        } finally {
            SwingUtilities.invokeAndWait(frame::dispose);
        }
    }

    private static void signInProgression(GameFrame frame, java.util.ResourceBundle words, String password)
            throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            fill(frame, words.getString("username"), "Explorer");
            fill(frame, words.getString("password"), password);
            visible(frame, JButton.class, words.getString("login")).doClick();
        });
        awaitLabel(frame, words.getString("displayName"));
    }

    @ParameterizedTest
    @ValueSource(strings={"en","vi"})
    void analyticsFiltersRanksAndReplaysInBothLanguages(String language) throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        var db=new Database(temp.resolve("analytics-ui.db"));
        db.initialize();
        var auth=new AccountService(db);
        String password="analytics-ui-test";
        auth.create("Explorer",password.toCharArray(),false);
        var session=auth.login("Explorer",password.toCharArray());
        var presets=new DifficultyDao(db).presets();
        analyticsBoard(auth,session,presets.get("BEGINNER").withSeed(111));
        var words=Main.messages(Locale.forLanguageTag(language));
        var frame=onEdt(()->{
            if (language.equals("en")) com.formdev.flatlaf.FlatLightLaf.setup();
            else FlatDarkLaf.setup();
            var w=new GameFrame(presets,words,auth);
            w.setSize(language.equals("en")?1366:1920,language.equals("en")?768:1080);
            w.setVisible(true);
            return w;
        });
        try {
            signInProgression(frame,words,password);
            click(frame,words.getString("analytics.statistics"));
            String games=words.getString("analytics.games")+"  ";
            awaitLabel(frame,games+"1");
            analyticsBoard(auth,session,presets.get("BEGINNER").withSeed(222));
            click(frame,words.getString("analytics.refresh"));
            awaitLabel(frame,games+"2");
            SwingUtilities.invokeAndWait(()->{
                var label=visible(frame,JLabel.class,words.getString("mode"));
                ((JComboBox<?>) label.getLabelFor()).setSelectedItem(com.minefield.engine.GameMode.TRAINING);
            });
            awaitLabel(frame,games+"0");
            SwingUtilities.invokeAndWait(()->{
                var label=visible(frame,JLabel.class,words.getString("mode"));
                var selector=(JComboBox<?>) label.getLabelFor();
                selector.setSelectedItem(com.minefield.engine.GameMode.ADVENTURE);
                selector.setSelectedItem(com.minefield.engine.GameMode.CLASSIC);
            });
            awaitLabel(frame,games+"2");
            SwingUtilities.invokeAndWait(()->{
                var main=visible(frame,JTabbedPane.class,null);
                var graphs=visible(main.getSelectedComponent(),JTabbedPane.class,null);
                graphs.setSelectedIndex(graphs.indexOfTab(words.getString("analytics.activity")));
                assertNotNull(visible(frame,StatisticsChart.class,null));
            });
            capture(frame,"analytics-"+language+".png");
            selectAnalyticsTab(frame,words.getString("analytics.leaderboard"));
            awaitTable(frame,"Explorer");
            awaitLabel(frame,words.getString("analytics.own")+" 1");
            capture(frame,"leaderboard-"+language+".png");
            selectAnalyticsTab(frame,words.getString("analytics.records"));
            awaitTable(frame,words.getString("mode.CLASSIC"));
            analyticsBoard(auth,session,presets.get("BEGINNER").withSeed(333),"HELP");
            click(frame,words.getString("analytics.refresh"));
            awaitTable(frame,words.getString("rankNo")+" · "+words.getString("reason.HELP"));
            auth.registerPlayer("Helper",password.toCharArray());
            analyticsBoard(auth,auth.login("Helper",password.toCharArray()),presets.get("BEGINNER").withSeed(444),"HELP");
            selectAnalyticsTab(frame,words.getString("analytics.leaderboard"));
            var publicRows=awaitTable(frame,words.getString("practice")+" · "+words.getString("reason.HELP"));
            assertEquals("Explorer",onEdt(()->publicRows.getValueAt(0,2)));
            assertEquals("Helper",onEdt(()->publicRows.getValueAt(1,2)));
            selectAnalyticsTab(frame,words.getString("analytics.records"));
            awaitTable(frame,words.getString("mode.CLASSIC"));
            var best=auth.statistics().records(session,com.minefield.engine.GameMode.CLASSIC,0).rows().get(0);
            click(frame,words.getString("replay"));
            awaitLabel(frame,best.id());
            assertNotNull(onEdt(()->visible(frame,JSlider.class,null)));
            click(frame,words.getString("back"));
            awaitTable(frame,words.getString("mode.CLASSIC"));
            click(frame,words.getString("back"));
            awaitLabel(frame,words.getString("displayName"));
            awaitEnabledButton(frame,words.getString("saveProfile"));
        } finally {
            SwingUtilities.invokeAndWait(frame::dispose);
            assertTrue(frame.awaitStorageClosed());
        }
    }

    private static void selectAnalyticsTab(GameFrame frame,String label) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var tabs=visible(frame,JTabbedPane.class,null);
            tabs.setSelectedIndex(tabs.indexOfTab(label));
        });
    }

    private static void analyticsBoard(AccountService auth,AccountService.Session session,
            com.minefield.engine.BoardConfig config) throws Exception {
        analyticsBoard(auth,session,config,null);
    }

    private static void analyticsBoard(AccountService auth,AccountService.Session session,
            com.minefield.engine.BoardConfig config,String rejection) throws Exception {
        var run=new com.minefield.engine.GameRun(com.minefield.engine.GameMode.CLASSIC,"BEGINNER",
                new com.minefield.engine.Board(config),false,null,0);
        if(rejection!=null) run.disqualify(rejection);
        run.execute(com.minefield.engine.GameRun.Command.OPEN,0,0);
        var mines=java.util.BitSet.valueOf(java.util.Base64.getDecoder().decode(run.board().snapshot().layout()));
        for (int cell=0;cell<81;cell++) if (!mines.get(cell))
            run.execute(com.minefield.engine.GameRun.Command.OPEN,cell/9,cell%9);
        auth.games().writer(session,run).save(run.archive());
    }

    @Test void playerRecoversPasswordThroughSwingWithoutAdmin() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        var db=new Database(temp.resolve("recovery-ui.db"));
        db.initialize();
        var auth=new AccountService(db);
        String password="recovery-ui-original",next="recovery-ui-replacement";
        auth.registerPlayer("Explorer",password.toCharArray());
        var presets=new DifficultyDao(db).presets();
        var words=Main.messages(Locale.forLanguageTag("vi"));
        var frame=onEdt(()->{
            FlatDarkLaf.setup();
            var window=new GameFrame(presets,words,auth);
            window.setVisible(true);
            return window;
        });
        try {
            loginForAdmin(frame,words,"Explorer",password);
            click(frame,words.getString("recovery.code"));
            onEdt(()->{fill(frame,words.getString("oldPassword"),password);return null;});
            SwingUtilities.invokeLater(()->visible(frame,JButton.class,words.getString("recovery.generate")).doClick());
            var code=new java.util.concurrent.atomic.AtomicReference<String>();
            awaitCondition(()->onEdt(()->{
                var dialog=visibleDialog(frame);
                if(dialog==null)return false;
                var field=visible(dialog,JTextField.class,null);
                if(field==null || field.getText().isEmpty())return false;
                code.set(field.getText());
                return true;
            }));
            answerDialog(frame,JOptionPane.OK_OPTION);
            click(frame,words.getString("logout"));
            click(frame,words.getString("recovery.forgot"));
            onEdt(()->{
                fill(frame,words.getString("username"),"Explorer");
                fill(frame,words.getString("recovery.code"),code.get());
                fill(frame,words.getString("passwordNew"),next);
                fill(frame,words.getString("confirmPassword"),next);
                return null;
            });
            click(frame,words.getString("recovery.reset"));
            awaitLabel(frame,words.getString("passwordChangedSignIn"));
            loginForAdmin(frame,words,"Explorer",next);
        } finally {
            SwingUtilities.invokeAndWait(()->{
                for(var window:frame.getOwnedWindows())window.dispose();
                frame.dispose();
            });
        }
    }

    @ParameterizedTest
    @ValueSource(strings={"en","vi"})
    void administratorLocksModeratesAuditsAndReplaysFromSwing(String language)throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        var db=new Database(temp.resolve("admin-ui.db"));
        db.initialize();
        var auth=new AccountService(db);
        String password="isolated-admin-ui";
        com.minefield.service.AccountFixtures.admin(db, "Operator", password.toCharArray());
        auth.create("Explorer",password.toCharArray(),false);
        if (language.equals("en")) {
            var operator = auth.login("Operator", password.toCharArray());
            auth.lightMode(operator, true);
            auth.logout(operator);
        }
        var guestPlayer=auth.login("Explorer",password.toCharArray());
        var operator=auth.login("Operator",password.toCharArray());
        var presets=new DifficultyDao(db).presets();
        analyticsBoard(auth,guestPlayer,presets.get("BEGINNER").withSeed(94));
        long id=auth.admin().users(operator,new com.minefield.service.Admin.UserFilter("Explorer",
                com.minefield.service.Admin.AccountState.ALL,null,com.minefield.service.Admin.UserSort.LOGIN,0))
                .rows().get(0).id();
        String gameId=auth.admin().history(operator,id,0).rows().get(0).id();
        var words=Main.messages(Locale.forLanguageTag(language));
        var frame=onEdt(()->{
            if(language.equals("en"))com.formdev.flatlaf.FlatLightLaf.setup();
            else FlatDarkLaf.setup();
            var window=new GameFrame(presets,words,auth);
            window.setSize(language.equals("en")?1366:1440,language.equals("en")?768:810);
            window.setVisible(true);return window;
        });
        try {
            loginForAdmin(frame,words,"Operator",password);
            onEdt(()->{
                assertNull(visible(frame,JButton.class,words.getString("play")));
                assertNull(visible(frame,JButton.class,words.getString("analytics.records")));
                assertNull(visible(frame,JButton.class,words.getString("analytics.statistics")));
                return null;
            });
            click(frame,words.getString("admin.title"));
            awaitLabel(frame,words.getString("admin.players")+"   1");
            awaitLabel(frame,words.getString("analytics.games")+"   1");
            capture(frame,"admin-dashboard-"+language+".png");
            SwingUtilities.invokeAndWait(()->{
                var dashboard=visible(frame,AdminDashboardPanel.class,null);
                var charts=visible(dashboard,JTabbedPane.class,null);
                charts.setSelectedIndex(charts.indexOfTab(words.getString("analytics.activity")));
                assertNotNull(visible(dashboard,StatisticsChart.class,null));
            });
            capture(frame,"admin-activity-"+language+".png");
            selectAnalyticsTab(frame,words.getString("admin.users"));
            var users=awaitTable(frame,"Explorer");
            SwingUtilities.invokeAndWait(()->{
                assertEquals(1,users.getRowCount());
                assertEquals("Explorer",users.getValueAt(0,1));
                users.setRowSelectionInterval(0,0);
            });
            adminConfirm(frame,words.getString("admin.lock"),"Review account");
            awaitTable(frame,words.getString("admin.LOCKED"));
            assertThrows(AccountService.Rejected.class,()->auth.profile(guestPlayer));
            adminConfirm(frame,words.getString("admin.unlock"),"Account verified");
            awaitEnabledButton(frame,words.getString("admin.lock"));
            assertThrows(AccountService.Rejected.class,()->auth.profile(guestPlayer));
            click(frame,words.getString("detail"));
            awaitAdminProfile(frame,"Explorer");
            SwingUtilities.invokeAndWait(()->visible(visible(frame,AdminUsersPanel.class,null),JButton.class,
                    words.getString("back")).doClick());
            selectAnalyticsTab(frame,words.getString("admin.results"));
            awaitTable(frame,gameId);
            adminConfirm(frame,words.getString("admin.exclude"),"Review result");
            awaitTable(frame,words.getString("reason.ADMIN_EXCLUDED"));
            click(frame,words.getString("replay"));
            awaitLabel(frame,gameId);
            assertNotNull(onEdt(()->visible(frame,JSlider.class,null)));
            click(frame,words.getString("back"));
            awaitTable(frame,gameId);
            adminConfirm(frame,words.getString("admin.restore"),"Result verified");
            awaitTable(frame,words.getString("rankYes"));
            selectAnalyticsTab(frame,words.getString("admin.audit"));
            awaitTable(frame,words.getString("admin.action.RESULT_RESTORE"));
            capture(frame,"admin-audit-"+language+".png");
            selectAnalyticsTab(frame,words.getString("admin.users"));
            submitAdminForm(frame,words,"USER_CREATE",java.util.Map.of("username","DemoPlayer",
                    "passwordNew",password,"confirmPassword",password,"admin.reason","Prepare demo"));
            awaitAdminProfile(frame,"DemoPlayer");
            submitAdminForm(frame,words,"USER_BALANCE_ADJUST",java.util.Map.of("admin.goldDelta","500",
                    "admin.xpDelta","120","admin.reason","Demo balance"));
            var demo=auth.login("DemoPlayer",password.toCharArray());
            awaitCondition(()->auth.profile(demo).gold()==500 && auth.profile(demo).xp()==120);
            click(frame,words.getString("logout"));
            loginForAdmin(frame,words,"Explorer",password);
            assertNull(onEdt(()->visible(frame,JButton.class,words.getString("admin.title"))));
        } finally {
            SwingUtilities.invokeAndWait(()->{
                for(var window:frame.getOwnedWindows())window.dispose();
                frame.dispose();
            });
        }
    }

    private static void loginForAdmin(GameFrame frame,java.util.ResourceBundle words,String username,String password)
            throws Exception {
        SwingUtilities.invokeAndWait(()->{
            fill(frame,words.getString("username"),username);
            fill(frame,words.getString("password"),password);
            visible(frame,JButton.class,words.getString("login")).doClick();
        });
        awaitLabel(frame,words.getString("displayName"));
    }

    @Test
    void guestSwitchesMotionMidGameAndAccountRestoresItsOwnSetting() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        var db = new Database(temp.resolve("motion-ui.db"));
        db.initialize();
        var auth = new AccountService(db);
        String password = "isolated-motion-fixture";
        auth.create("Animator", password.toCharArray(), false);
        var words = Main.messages(Locale.ENGLISH);
        var presets = new DifficultyDao(db).presets();
        var window = onEdt(() -> {
            GameStyle.install(false, false);
            var frame = new GameFrame(presets, words, auth);
            frame.setVisible(true);
            return frame;
        });
        try {
            click(window, words.getString("guest"));
            click(window, words.getString("start"));
            var board = onEdt(() -> visible(window, BoardCanvas.class, null));
            assertNotNull(board);
            onEdt(() -> {
                board.getActionMap().get("F").actionPerformed(new ActionEvent(board, 0, ""));
                assertTrue(board.animating());
                return null;
            });
            chooseMotion(window, words, AccountService.Motion.OFF);
            awaitLabel(window, "9 mines left");
            assertFalse(onEdt(board::animating));
            onEdt(() -> {
                board.getActionMap().get("F").actionPerformed(new ActionEvent(board, 0, ""));
                assertFalse(board.animating());
                return null;
            });
            awaitLabel(window, "10 mines left");
            chooseMotion(window, words, AccountService.Motion.REDUCED);
            onEdt(() -> {
                board.getActionMap().get("F").actionPerformed(new ActionEvent(board, 0, ""));
                assertTrue(board.animating());
                visible(window, JButton.class, words.getString("home")).doClick();
                assertFalse(board.animating());
                return null;
            });
            click(window, words.getString("account"));
            loginForAdmin(window, words, "Animator", password);
            assertEquals(AccountService.Motion.FULL, onEdt(window::motion));
            chooseMotion(window, words, AccountService.Motion.REDUCED);
            click(window, words.getString("logout"));
            loginForAdmin(window, words, "Animator", password);
            assertEquals(AccountService.Motion.REDUCED, onEdt(window::motion));
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                for (var dialog : window.getOwnedWindows()) dialog.dispose();
                window.dispose();
            });
        }
    }

    private static void chooseMotion(GameFrame window, java.util.ResourceBundle words, AccountService.Motion motion)
            throws Exception {
        SwingUtilities.invokeLater(() -> visible(window, JButton.class, words.getString("settings.motion")).doClick());
        answerDialog(window, words.getString("settings.motion." + motion.name()));
        awaitCondition(() -> onEdt(window::motion) == motion);
    }

    @Test
    void appearancePersistsAcrossLoginsAndHomeResizesWithoutLosingControls() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        var db = new Database(temp.resolve("appearance-ui.db"));
        db.initialize();
        var auth = new AccountService(db);
        String password = "isolated-appearance-test";
        auth.create("Explorer", password.toCharArray(), false);
        com.minefield.service.AccountFixtures.admin(db, "Operator", password.toCharArray());
        var words = Main.messages(Locale.forLanguageTag("vi"));
        var presets = new DifficultyDao(db).presets();
        var frame = onEdt(() -> {
            GameStyle.install(false, false);
            var window = new GameFrame(presets, words, auth);
            window.setSize(1280, 720);
            window.setVisible(true);
            return window;
        });
        try {
            capture(frame, "login.png");
            loginForAdmin(frame, words, "Explorer", password);
            assertFalse(onEdt(GameStyle::light));
            SwingUtilities.invokeLater(() -> visible(frame, JButton.class,
                    words.getString("settings.appearance")).doClick());
            answerDialog(frame, words.getString("settings.light"));
            awaitLabel(frame, words.getString("saved"));
            assertTrue(onEdt(GameStyle::light));
            click(frame, words.getString("logout"));
            loginForAdmin(frame, words, "Operator", password);
            assertFalse(onEdt(GameStyle::light));
            click(frame, words.getString("logout"));
            loginForAdmin(frame, words, "Explorer", password);
            assertTrue(onEdt(GameStyle::light));
            click(frame, words.getString("play"));
            awaitLabel(frame, words.getString("mode"));
            for (int[] size : new int[][]{{1280, 720}, {1366, 768}, {1600, 900}, {1920, 1080}}) {
                onEdt(() -> {
                    var content = frame.getContentPane();
                    var original = content.getSize();
                    try {
                        content.setSize(size[0], size[1]);
                        layoutTree(content);
                        var start = visible(frame, JButton.class, words.getString("start"));
                        var modes = (JComboBox<?>) visible(frame, JLabel.class, words.getString("mode")).getLabelFor();
                        var xp = visible(frame, JProgressBar.class, null);
                        assertEquals(7, modes.getItemCount());
                        assertTrue(start.getWidth() >= start.getPreferredSize().width);
                        assertTrue(start.getHeight() >= start.getPreferredSize().height);
                        assertTrue(modes.getWidth() >= modes.getPreferredSize().width);
                        assertTrue(xp.getHeight() >= xp.getFontMetrics(xp.getFont()).getHeight());
                    } finally {
                        content.setSize(original);
                        layoutTree(content);
                    }
                    return null;
                });
            }
            capture(frame, "home.png");
            var modePopup = onEdt(() -> {
                var modes = (JComboBox<?>) visible(frame, JLabel.class, words.getString("mode")).getLabelFor();
                modes.showPopup();
                return (Component) modes.getUI().getAccessibleChild(modes, 0);
            });
            capture(modePopup, "modes.png");
            onEdt(() -> {
                var modes = (JComboBox<?>) visible(frame, JLabel.class, words.getString("mode")).getLabelFor();
                modes.hidePopup();
                return null;
            });
            click(frame, words.getString("start"));
            awaitCondition(() -> onEdt(() -> visible(frame, BoardCanvas.class, null) != null));
            onEdt(() -> {
                var status = visible(frame, JLabel.class, words.getString("state.READY"));
                assertNotNull(status);
                assertEquals(UIManager.getColor("Label.foreground"), status.getForeground());
                var board = visible(frame, BoardCanvas.class, null);
                board.dispatchEvent(new MouseEvent(board, MouseEvent.MOUSE_PRESSED, 1, 0, 214, 213, 1, false,
                        MouseEvent.BUTTON1));
                return null;
            });
            capture(frame, "classic.png");
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                for (var window : frame.getOwnedWindows()) window.dispose();
                frame.dispose();
                GameStyle.install(false, false);
            });
        }
    }

    @ParameterizedTest
    @ValueSource(strings={"en","vi"})
    void adminContentPreviewHistoryCsvAndBackupUseTheSameFrame(String language)throws Exception{
        assumeFalse(GraphicsEnvironment.isHeadless());
        var db=new Database(temp.resolve("admin-content-ui.db"));
        db.initialize();
        var auth=new AccountService(db);
        String password="isolated-content-ui";
        com.minefield.service.AccountFixtures.admin(db, "Operator", password.toCharArray());
        auth.create("Explorer",password.toCharArray(),false);
        try(var c=db.open()){
            com.minefield.dao.EconomyDao.grant(c,2,"game-fixture",1000,250);
            com.minefield.dao.GameDao.update(c,"INSERT INTO transactions(id,user_id,item_code,quantity,unit_price) "
                    +"VALUES('ui-purchase',2,'shield',1,120)");
        }
        var words=Main.messages(Locale.forLanguageTag(language));
        var presets=new DifficultyDao(db).presets();
        var frame=onEdt(()->{
            if(language.equals("en"))com.formdev.flatlaf.FlatLightLaf.setup();
            else FlatDarkLaf.setup();
            var window=new GameFrame(presets,words,auth);
            window.setSize(language.equals("en")?1366:1920,language.equals("en")?768:1080);
            window.setVisible(true);return window;
        });
        try{
            loginForAdmin(frame,words,"Operator",password);
            click(frame,words.getString("admin.title"));
            awaitLabel(frame,words.getString("admin.players")+"   1");
            selectAnalyticsTab(frame,words.getString("admin.adventure"));
            awaitTable(frame,com.minefield.adventure.Campaign.route().get(0).level().id());
            SwingUtilities.invokeLater(()->visible(frame,JButton.class,words.getString("admin.level.preview")).doClick());
            if (language.equals("vi") && System.getProperty("minefield.screenDir") != null) {
                awaitCondition(() -> onEdt(() -> visibleDialog(frame) != null));
                capture(onEdt(() -> visibleDialog(frame)), "level-editor.png");
            }
            finishAdminDialog(frame,false,null);
            selectAnalyticsTab(frame,words.getString("admin.content"));
            awaitTable(frame,"shield");
            selectAnalyticsTab(frame,words.getString("admin.history"));
            awaitTable(frame,"ui-purchase");
            SwingUtilities.invokeLater(()->visible(frame,JButton.class,words.getString("admin.export")).doClick());
            answerDialog(frame,words.getString("admin.exportAll"));
            Path csv=temp.resolve("ui-report.csv");
            submitChooser(frame,csv);
            awaitLabel(frame,words.getString("admin.exportDone")+" · 1");
            assertTrue(java.nio.file.Files.readString(csv).contains("ui-purchase"));
            selectAnalyticsTab(frame,words.getString("admin.maintenance"));
            SwingUtilities.invokeLater(()->visible(frame,JButton.class,words.getString("admin.action.DATABASE_BACKUP")).doClick());
            submitChooser(frame,temp);
            awaitEnabledButton(frame,words.getString("admin.action.DATABASE_RESTORE"));
            assertTrue(onEdt(()->visible(frame,JTextArea.class,null).getText().contains(words.getString("admin.backupHashOK"))));
            capture(frame,"admin-maintenance-"+language+".png");
            verifyAdminViewport(frame,words,language);
            SwingUtilities.invokeLater(()->visible(frame,JButton.class,words.getString("admin.action.DATABASE_RESTORE")).doClick());
            finishAdminDialog(frame,false,null);
            finishAdminDialog(frame,true,"Temporary database restore");
            finishAdminDialog(frame,false,null);
            finishAdminDialog(frame,false,null);
            awaitCondition(()->!onEdt(frame::isDisplayable));
        }finally{
            SwingUtilities.invokeAndWait(()->{
                for(var window:frame.getOwnedWindows())window.dispose();
                frame.dispose();
            });
        }
    }

    /** Kiểm kích thước layout độc lập với giới hạn vùng làm việc của Windows. */
    private static void verifyAdminViewport(GameFrame frame,java.util.ResourceBundle words,String language)throws Exception{
        int width=language.equals("en")?1366:1920;
        int height=language.equals("en")?768:1080;
        var image=onEdt(()->{
            var root=frame.getRootPane();
            var original=root.getSize();
            try{
                root.setSize(width,height);
                layoutTree(root);
                assertEquals(new java.awt.Dimension(width,height),root.getSize());
                var button=visible(root,JButton.class,words.getString("admin.action.DATABASE_RESTORE"));
                assertNotNull(button);
                var bounds=SwingUtilities.convertRectangle(button.getParent(),button.getBounds(),root);
                assertTrue(new java.awt.Rectangle(0,0,width,height).contains(bounds));
                var snapshot=new java.awt.image.BufferedImage(width,height,java.awt.image.BufferedImage.TYPE_INT_RGB);
                var graphics=snapshot.createGraphics();
                try{root.printAll(graphics);}
                finally{graphics.dispose();}
                return snapshot;
            }finally{
                root.setSize(original);
                layoutTree(root);
            }
        });
        String directory=System.getProperty("minefield.screenDir");
        if(directory!=null)javax.imageio.ImageIO.write(image,"png",
                Path.of(directory,"admin-maintenance-layout-"+language+".png").toFile());
    }

    @ParameterizedTest
    @ValueSource(strings = {"vi", "en"})
    void publishedStandaloneLevelAndEffectEditorAreReachableThroughSwing(String language) throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        var db=new Database(temp.resolve("standalone-ui.db"));
        db.initialize();
        var auth=new AccountService(db);
        String password="standalone-ui-test";
        com.minefield.service.AccountFixtures.admin(db,"Operator",password.toCharArray());
        auth.create("Explorer",password.toCharArray(),false);
        var admin=auth.login("Operator",password.toCharArray());
        var player=auth.login("Explorer",password.toCharArray());
        var words=Main.messages(Locale.forLanguageTag(language));
        var presets=new DifficultyDao(db).presets();
        var adminFrame=onEdt(()->{
            FlatDarkLaf.setup();
            var frame=new GameFrame(presets,words,auth);
            frame.setSize(1200,760);
            frame.setVisible(true);
            return frame;
        });
        try {
            loginForAdmin(adminFrame,words,"Operator",password);
            click(adminFrame,words.getString("admin.title"));
            awaitLabel(adminFrame,words.getString("admin.players")+"   1");
            selectAnalyticsTab(adminFrame,words.getString("admin.adventure"));
            awaitTable(adminFrame,com.minefield.adventure.Campaign.route().get(0).level().id());
            String add=words.getString("admin.action.LEVEL_CREATE");
            SwingUtilities.invokeLater(()->visible(adminFrame,JButton.class,add).doClick());
            awaitCondition(()->onEdt(()->{
                var dialog=adventureEditorDialog(adminFrame);
                if (dialog==null) return false;
                levelField(dialog,words.getString("admin.id")).setText("forest");
                levelField(dialog,words.getString("admin.nameVi")).setText("Standalone Swing");
                levelField(dialog,words.getString("admin.nameEn")).setText("Standalone Swing");
                levelField(dialog,words.getString("admin.reason")).setText("Fixture standalone draft");
                paintAdventureTile(dialog,0,0);
                visible(dialog,JButton.class,words.getString("admin.level.saveDraft")).doClick();
                assertNotNull(visible(dialog,JLabel.class,words.getString("admin.level.markers")));
                var palette = visible(dialog,JComboBox.class,null);
                palette.setSelectedIndex(3);
                paintAdventureTile(dialog,0,0);
                palette.setSelectedIndex(7);
                paintAdventureTile(dialog,1,0);
                visible(dialog,JButton.class,words.getString("admin.level.saveDraft")).doClick();
                return true;
            }));
            awaitCondition(()->onEdt(()->visible(adventureEditorDialog(adminFrame),JLabel.class,
                    words.getString("admin.level.idTaken"))!=null));
            onEdt(()->{
                var dialog=adventureEditorDialog(adminFrame);
                assertEquals("Standalone Swing",levelField(dialog,words.getString("admin.nameEn")).getText());
                levelField(dialog,words.getString("admin.id")).setText("swing-standalone");
                visible(dialog,JButton.class,words.getString("admin.level.saveDraft")).doClick();
                return null;
            });
            awaitTable(adminFrame,"swing-standalone");
            var stored=auth.admin().adventure().catalog(admin).versions().stream()
                    .filter(v->v.level().id().equals("swing-standalone")).findFirst().orElseThrow();
            assertEquals("S.....",stored.level().tiles().get(0));
            assertEquals("X.....",stored.level().tiles().get(1));
            assertTrue(stored.draft());
            selectFirstColumn(adminFrame,"swing-standalone");
            SwingUtilities.invokeLater(()->visible(adminFrame,JButton.class,words.getString("admin.level.save")).doClick());
            awaitCondition(()->onEdt(()->{
                var dialog=adventureEditorDialog(adminFrame);
                if (dialog==null) return false;
                assertFalse(levelField(dialog,words.getString("admin.id")).isEditable());
                levelField(dialog,words.getString("admin.nameEn")).setText("Standalone Swing edited");
                levelField(dialog,words.getString("admin.nameVi")).setText("Standalone Swing edited");
                levelField(dialog,words.getString("admin.reason")).setText("Edit fixture draft");
                visible(dialog,JTabbedPane.class,null).setSelectedIndex(2);
                var requiredChests = visible(dialog,JSpinner.class,null);
                requiredChests.setValue(1);
                var save = visible(dialog,JButton.class,words.getString("admin.level.saveDraft"));
                save.doClick();
                String goalError = java.text.MessageFormat.format(words.getString("admin.level.goalLimit"),
                        words.getString("admin.level.goal.TREASURE"),0);
                assertNotNull(visible(dialog,JLabel.class,goalError));
                requiredChests.setValue(0);
                visible(dialog,JTabbedPane.class,null).setSelectedIndex(1);
                SwingUtilities.invokeLater(() -> visible(dialog,JButton.class,words.getString("admin.level.advancedJson")).doClick());
                return true;
            }));
            awaitCondition(()->onEdt(()->{
                var parent = adventureEditorDialog(adminFrame);
                if (parent == null) return false;
                for (var child : parent.getOwnedWindows()) {
                    var json = visible(child,JTextArea.class,null);
                    if (json == null) continue;
                    String valid = json.getText();
                    var apply = visible(child,JButton.class,words.getString("admin.level.applyJson"));
                    json.setText("{");
                    apply.doClick();
                    assertNotNull(visible(child,JLabel.class,words.getString("admin.levelJson")));
                    json.setText(valid);
                    apply.doClick();
                    visible(parent,JButton.class,words.getString("admin.level.saveDraft")).doClick();
                    return true;
                }
                return false;
            }));
            awaitTable(adminFrame,"Standalone Swing edited");
            String validate=words.getString("admin.action.LEVEL_VALIDATE");
            SwingUtilities.invokeLater(()->visible(adminFrame,JButton.class,validate).doClick());
            finishAdminDialog(adminFrame,false,null);
            awaitCondition(()->auth.admin().adventure().catalog(admin).versions().stream().anyMatch(v->
                    v.level().id().equals("swing-standalone") && v.validation()!=null && v.validation().publishable()));
            awaitTable(adminFrame,"VALID");
            selectFirstColumn(adminFrame,"swing-standalone");
            adminConfirm(adminFrame,words.getString("admin.action.LEVEL_PUBLISH"),"Release fixture level");
            awaitCondition(()->auth.games().independentAdventure(player).size()==1);

            selectAnalyticsTab(adminFrame,words.getString("admin.content"));
            selectFirstColumn(adminFrame,"heal");
            SwingUtilities.invokeLater(()->visible(adminFrame,JButton.class,words.getString("admin.edit")).doClick());
            awaitCondition(()->onEdt(()->{
                var dialog=visibleDialog(adminFrame);
                if(dialog==null) return false;
                var parameter=visible(dialog,JSpinner.class,null);
                if(parameter==null) return false;
                parameter.setValue(3);
                return true;
            }));
            finishAdminDialog(adminFrame,false,null);
            finishAdminDialog(adminFrame,true,"Fixture potion amount");
            finishAdminDialog(adminFrame,false,null);
            awaitCondition(()->auth.admin().content().shop(admin).stream().anyMatch(i->i.code().equals("heal")
                    && i.edit().effectAmount()==3 && i.effectRevision()==2));
        } finally {
            SwingUtilities.invokeAndWait(()->{
                for(var dialog:adminFrame.getOwnedWindows()) dialog.dispose();
                adminFrame.dispose();
            });
            assertTrue(adminFrame.awaitStorageClosed());
        }
        var playerFrame=onEdt(()->{
            var frame=new GameFrame(presets,words,auth);
            frame.setSize(1200,760);
            frame.setVisible(true);
            return frame;
        });
        try {
            loginForAdmin(playerFrame,words,"Explorer",password);
            click(playerFrame,words.getString("play"));
            awaitLabel(playerFrame,words.getString("mode"));
            SwingUtilities.invokeAndWait(()->visible(playerFrame,JComboBox.class,null).setSelectedItem(words.getString("mode.ADVENTURE")));
            click(playerFrame,words.getString("start"));
            awaitLabel(playerFrame,"0 / 30");
            SwingUtilities.invokeLater(()->visible(playerFrame,JButton.class,words.getString("adv.independent")).doClick());
            finishAdminDialog(playerFrame,false,null);
            awaitLabel(playerFrame,"Standalone Swing edited");
            click(playerFrame,words.getString("home"));
            awaitLabel(playerFrame,words.getString("mode"));
            assertEquals("ADVENTURE",auth.homeSnapshot(player).lastSave().mode());
            assertEquals(30,auth.games().campaign(player).size());
        } finally {
            SwingUtilities.invokeAndWait(()->{
                for(var dialog:playerFrame.getOwnedWindows()) dialog.dispose();
                playerFrame.dispose();
            });
            assertTrue(playerFrame.awaitStorageClosed());
        }
    }

    private static Window adventureEditorDialog(GameFrame frame) {
        for (var window : frame.getOwnedWindows()) {
            if (visible(window, AdventureLevelEditor.class, null) != null) return window;
        }
        return null;
    }

    private static JTextField levelField(Window dialog, String name) {
        return (JTextField) visible(dialog, JLabel.class, name).getLabelFor();
    }

    private static void paintAdventureTile(Window dialog, int row, int col) {
        var map = visible(dialog, AdventureLevelEditor.TileMap.class, null);
        map.dispatchEvent(new MouseEvent(map,MouseEvent.MOUSE_PRESSED,System.currentTimeMillis(),
                0,col*32+10,row*32+10,1,false,MouseEvent.BUTTON1));
    }

    private static void selectFirstColumn(GameFrame frame,String value) throws Exception {
        var table=awaitTable(frame,value);
        SwingUtilities.invokeAndWait(()->{
            for(int row=0;row<table.getRowCount();row++) if(value.equals(table.getValueAt(row,0))) {
                table.setRowSelectionInterval(row,row);
                return;
            }
            fail("Missing row "+value);
        });
    }

    private static void layoutTree(Container parent){
        parent.doLayout();
        for(var child:parent.getComponents())if(child.isVisible()&&child instanceof Container group)layoutTree(group);
    }

    private static void answerDialog(GameFrame frame,Object choice)throws Exception{
        awaitCondition(()->onEdt(()->{
            for(var window:frame.getOwnedWindows()){
                var pane=visible(window,JOptionPane.class,null);
                if(pane!=null){pane.setValue(choice);return true;}
            }
            return false;
        }));
    }

    private static void submitAdminForm(GameFrame frame,ResourceBundle words,String action,
            java.util.Map<String,String> entries)throws Exception{
        String button=words.getString("admin.action."+action);
        awaitEnabledButton(frame,button);
        SwingUtilities.invokeLater(()->visible(frame,JButton.class,button).doClick());
        awaitCondition(()->onEdt(()->{
            var dialog=visibleDialog(frame);
            if(dialog==null)return false;
            entries.forEach((key,value)->{
                var label=visible(dialog,JLabel.class,words.getString(key));
                ((JTextField)label.getLabelFor()).setText(value);
            });
            visible(dialog,JOptionPane.class,null).setValue(JOptionPane.OK_OPTION);
            return true;
        }));
    }

    private static java.awt.Window visibleDialog(GameFrame frame) {
        for (var window : frame.getOwnedWindows())
            if (visible(window, JOptionPane.class, null) != null) return window;
        return null;
    }

    private static void submitChooser(GameFrame frame,Path path)throws Exception{
        awaitCondition(()->onEdt(()->{
            for(var window:frame.getOwnedWindows()){
                var chooser=visible(window,JFileChooser.class,null);
                if(chooser!=null){chooser.setSelectedFile(path.toFile());chooser.approveSelection();return true;}
            }
            return false;
        }));
    }

    private static void awaitCondition(java.util.concurrent.Callable<Boolean> condition)throws Exception{
        long deadline=System.nanoTime()+12_000_000_000L;
        do{
            if(condition.call())return;
            Thread.sleep(40);
        }while(System.nanoTime()<deadline);
        fail("Timed out waiting for the administrative action");
    }

    private static void adminConfirm(GameFrame frame,String button,String reason)throws Exception {
        awaitEnabledButton(frame,button);
        SwingUtilities.invokeLater(()->visible(frame,JButton.class,button).doClick());
        finishAdminDialog(frame,true,reason);
        finishAdminDialog(frame,false,null);
    }

    private static void awaitAdminProfile(GameFrame frame,String username)throws Exception{
        long end=System.nanoTime()+10_000_000_000L;
        do {
            if(onEdt(()->{
                var info=visible(frame,JTextArea.class,null);
                return info!=null && info.getText().contains(username);
            }))return;
            Thread.sleep(25);
        }while(System.nanoTime()<end);
        fail("Admin profile did not show "+username);
    }

    private static void finishAdminDialog(GameFrame frame,boolean input,String reason)throws Exception{
        long end=System.nanoTime()+10_000_000_000L;
        do {
            if(onEdt(()->{
                for(var window:frame.getOwnedWindows()){
                    var pane=visible(window,JOptionPane.class,null);
                    if(pane==null || pane.getWantsInput()!=input)continue;
                    if(input)pane.setInputValue(reason);
                    pane.setValue(JOptionPane.OK_OPTION);
                    return true;
                }
                return false;
            }))return;
            Thread.sleep(25);
        }while(System.nanoTime()<end);
        fail("Timed out waiting for admin dialog "+input);
    }

    private static void awaitXpBar(GameFrame frame, int percent) throws Exception {
        long deadline = System.nanoTime() + 10_000_000_000L;
        do {
            var value = onEdt(() -> {
                var bar = visible(frame, JProgressBar.class, null);
                return bar == null || !bar.isStringPainted() ? -1 : bar.getValue();
            });
            if (value == percent) return;
            Thread.sleep(25);
        } while (System.nanoTime() < deadline);
        fail("XP did not reach the displayed value " + percent);
    }

    private static JTable awaitTable(GameFrame frame, String value) throws Exception {
        long deadline = System.nanoTime() + 10_000_000_000L;
        do {
            var table = onEdt(() -> {
                var view = visible(frame, JTable.class, null);
                if (view == null) return null;
                for (int row = 0; row < view.getRowCount(); row++)
                    for (int column = 0; column < view.getColumnCount(); column++)
                        if (value.equals(view.getValueAt(row, column))) return view;
                return null;
            });
            if (table != null) return table;
            Thread.sleep(25);
        } while (System.nanoTime() < deadline);
        return fail("No table cell with " + value);
    }

    @ParameterizedTest
    @ValueSource(strings = {"vi", "en"})
    void playerCanRegisterSignInEditProfileAndLogOutThroughForms(String language) throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Requires a graphical desktop");
        var db = new Database(temp.resolve("forms.db"));
        db.initialize();
        var presets = new DifficultyDao(db).presets();
        var words = Main.messages(Locale.forLanguageTag(language));
        String label = language.equals("vi") ? "Mật khẩu mới" : "New password";
        String valid = "valid-2026";
        GameFrame frame = onEdt(() -> {
            FlatDarkLaf.setup();
            var window = new GameFrame(presets, words, new AccountService(db));
            window.setVisible(true);
            return window;
        });
        try {
            String oldBootstrap = language.equals("vi") ? "Khởi tạo quản trị viên đầu tiên" : "Set up the first administrator";
            assertNull(onEdt(() -> visible(frame, JButton.class, oldBootstrap)));
            click(frame, words.getString("register"));
            awaitLabel(frame, label);
            assertEquals(label, onEdt(() -> visible(frame, JLabel.class, label).getText()));
            submitRegistration(frame, words, label, valid, valid + "x");
            awaitLabel(frame, words.getString("err.confirm"));
            for (int length : new int[]{9, 129}) {
                String invalid = "a".repeat(length);
                submitRegistration(frame, words, label, invalid, invalid);
                awaitLabel(frame, words.getString("err.password"));
            }
            submitRegistration(frame, words, label, valid, valid);
            awaitLabel(frame, words.getString("created"));
            SwingUtilities.invokeAndWait(() -> {
                fill(frame, words.getString("username"), "Explorer");
                fill(frame, words.getString("password"), valid);
                visible(frame, JButton.class, words.getString("login")).doClick();
            });
            awaitLabel(frame, words.getString("displayName"));
            SwingUtilities.invokeAndWait(() -> {
                fill(frame, words.getString("displayName"), "River");
                visible(frame, JButton.class, words.getString("saveProfile")).doClick();
            });
            awaitLabel(frame, words.getString("saved"));
            assertNotNull(onEdt(() -> visible(frame, JLabel.class, "River")));
            click(frame, words.getString("changePassword"));
            awaitLabel(frame, label);
            assertEquals(label, onEdt(() -> visible(frame, JLabel.class, label).getText()));
            click(frame, words.getString("back"));
            SwingUtilities.invokeAndWait(() -> visible(frame, JButton.class, words.getString("logout")).doClick());
            assertNotNull(onEdt(() -> visible(frame, JButton.class, words.getString("login"))));
        } finally {
            SwingUtilities.invokeAndWait(frame::dispose);
        }
    }

    private static void submitRegistration(GameFrame frame, ResourceBundle words, String label,
            String password, String confirmation) throws Exception {
        awaitEnabledButton(frame, words.getString("create"));
        SwingUtilities.invokeAndWait(() -> {
            fill(frame, words.getString("username"), "Explorer");
            fill(frame, label, password);
            fill(frame, words.getString("confirmPassword"), confirmation);
            visible(frame, JButton.class, words.getString("create")).doClick();
        });
    }

    @Test
    void shopBuysWithEarnedGoldAcrossInventoryLedgerAndProfile() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        var db=new Database(temp.resolve("shopping.db"));
        db.initialize();
        var accounts=new AccountService(db);
        var password="shop-test-password".toCharArray();
        accounts.create("Shopper",password,false);
        var player=accounts.login("Shopper",password);
        var games=accounts.games();
        var level=com.minefield.adventure.Campaign.route().get(0).level();
        var started=games.startAdventure(player,level);
        for(var dir:com.minefield.adventure.LevelValidator.threeStars(level,1000,3000,()->false).path())
            started.game().act(com.minefield.adventure.AdventureEngine.Action.MOVE,dir,0);
        started.writer().save(started.game().archive());
        accounts.logout(player);
        var words=Main.messages(Locale.ENGLISH);
        var presets=new DifficultyDao(db).presets();
        var window=onEdt(()->{
            FlatDarkLaf.setup();
            var frame=new GameFrame(presets,words,accounts);
            frame.setVisible(true);
            return frame;
        });
        try {
            SwingUtilities.invokeAndWait(()->{
                fill(window,"Username","Shopper");fill(window,"Password",new String(password));
                visible(window,JButton.class,"Sign in").doClick();
            });
            awaitLabel(window,"Display name");
            click(window,words.getString("play"));
            awaitLabel(window,words.getString("mode"));
            awaitLabel(window,"Gold 140");
            click(window,words.getString("shop.STORE"));
            awaitLabel(window,"Gold 140");
            capture(window, "shop.png");
            SwingUtilities.invokeAndWait(()->fill(window,words.getString("shop.search"),"Healing potion"));
            assertEquals(1,onEdt(()->visible(window,JList.class,null).getModel().getSize()));
            SwingUtilities.invokeLater(()->visible(window,JButton.class,words.getString("shop.buy")).doClick());
            long deadline=System.nanoTime()+5_000_000_000L;
            boolean confirmed=false;
            while(System.nanoTime()<deadline && !confirmed){
                confirmed=onEdt(()->{
                    for(var dialog:java.awt.Window.getWindows()){
                        var pane=visible(dialog,JOptionPane.class,null);
                        if(pane!=null){pane.setValue(JOptionPane.OK_OPTION);return true;}
                    }
                    return false;
                });
                if(!confirmed) Thread.sleep(25);
            }
            assertTrue(confirmed);
            awaitLabel(window,words.getString("shop.purchased"));
            awaitLabel(window,"Gold 40");
            click(window,words.getString("shop.INVENTORY"));
            assertEquals(1,onEdt(()->visible(window,JList.class,null).getModel().getSize()));
            assertTrue(onEdt(()->visible(window,JTextArea.class,null).getText().contains("Owned 1")));
            capture(window, "inventory.png");
            click(window,words.getString("shop.LEDGER"));
            awaitLabel(window,"Page 1");
            assertEquals(2,onEdt(()->visible(window,JList.class,null).getModel().getSize()));
            click(window,words.getString("back"));
            awaitLabel(window,"Gold 40");
            click(window,words.getString("account"));
            awaitLabel(window,"Gold 40");
            awaitEnabledButton(window,words.getString("logout"));
            click(window,words.getString("logout"));
            awaitEnabledButton(window,words.getString("guest"));
            click(window,words.getString("guest"));
            assertNull(onEdt(()->visible(window,JButton.class,words.getString("shop.STORE"))));
        } finally {
            SwingUtilities.invokeAndWait(window::dispose);
        }
    }

    @Test
    void adventurePotionUpdatesHpAndStockThenReplaysWithoutAnotherDebit() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        var db=new Database(temp.resolve("adventure-item-ui.db"));
        db.initialize();
        var auth=new AccountService(db);
        var password="healing-example".toCharArray();
        auth.create("Healer",password,false);
        var player=auth.login("Healer",password);
        var games=auth.games();
        var level=com.minefield.adventure.Campaign.route().get(0).level();
        var reward=games.startAdventure(player,level);
        for(var dir:com.minefield.adventure.LevelValidator.threeStars(level,1000,3000,()->false).path())
            reward.game().act(com.minefield.adventure.AdventureEngine.Action.MOVE,dir,0);
        reward.writer().save(reward.game().archive());
        auth.shop().buy(player,new com.minefield.dao.EconomyDao.Purchase(java.util.UUID.randomUUID(),"heal",1,100));
        var words=Main.messages(Locale.ENGLISH);
        var presets=new DifficultyDao(db).presets();
        var frame=onEdt(()->{
            FlatDarkLaf.setup();
            var w=new GameFrame(presets,words,auth);
            w.setVisible(true);
            return w;
        });
        String use=words.getString("adv.item.use");
        try {
            SwingUtilities.invokeAndWait(()->{
                fill(frame,"Username","Healer");fill(frame,"Password","healing-example");
                visible(frame,JButton.class,"Sign in").doClick();
            });
            awaitLabel(frame,words.getString("displayName"));
            click(frame,words.getString("play"));
            awaitLabel(frame,words.getString("mode"));
            SwingUtilities.invokeAndWait(()->visible(frame,JComboBox.class,null).setSelectedItem(words.getString("mode.ADVENTURE")));
            click(frame,words.getString("start"));
            awaitLabel(frame,words.getString("adv.select"));
            SwingUtilities.invokeAndWait(()->visible(frame,JList.class,null).setSelectedIndex(0));
            click(frame,words.getString("start"));
            awaitLabel(frame,"Healing potions 1");
            assertFalse(onEdt(()->visible(frame,JButton.class,use).isEnabled()));
            SwingUtilities.invokeAndWait(()->{
                var panel=visible(frame,AdventurePanel.class,null);
                var surface=(JComponent)visible(panel,JScrollPane.class,null).getViewport().getView();
                for(var key:new String[]{"DOWN","DOWN","RIGHT","RIGHT"})
                    surface.getActionMap().get(key).actionPerformed(new ActionEvent(surface,0,key));
            });
            awaitLabel(frame,"HP 2/3");
            click(frame,words.getString("pause"));
            assertFalse(onEdt(()->visible(frame,JButton.class,use).isEnabled()));
            click(frame,words.getString("resume"));
            var animated = onEdt(() -> visible(frame, AdventurePanel.class, null));
            try (var c = db.open(); var sql = c.createStatement()) {
                sql.execute("""
                        CREATE TRIGGER fail_ui_heal BEFORE UPDATE OF quantity ON user_inventory
                        WHEN OLD.item_code='heal' AND NEW.quantity<OLD.quantity
                        BEGIN SELECT RAISE(ABORT,'fixture rollback'); END
                        """);
            }
            onEdt(() -> {
                visible(frame, JButton.class, use).doClick();
                assertFalse(animated.animating());
                return null;
            });
            awaitLabel(frame, words.getString("gameError"));
            awaitLabel(frame, "HP 2/3");
            awaitLabel(frame, "Healing potions 1");
            assertFalse(onEdt(animated::animating));
            try (var c = db.open(); var sql = c.createStatement()) { sql.execute("DROP TRIGGER fail_ui_heal"); }
            click(frame,use);
            awaitCondition(() -> onEdt(animated::animating));
            awaitLabel(frame,words.getString("adv.event.HEALED"));
            awaitLabel(frame,"HP 3/3");
            awaitLabel(frame,"Healing potions 0");
            click(frame,words.getString("home"));
            awaitLabel(frame,words.getString("mode"));
            click(frame,words.getString("saves"));
            awaitLabel(frame,words.getString("page")+" 1 · 1");
            click(frame,words.getString("resume"));
            awaitLabel(frame,"HP 3/3");
            awaitLabel(frame,"Healing potions 0");
            click(frame,words.getString("home"));
            awaitLabel(frame,words.getString("mode"));
            click(frame,words.getString("history"));
            awaitLabel(frame,words.getString("page")+" 1 · 2");
            SwingUtilities.invokeAndWait(()->{
                var rows=visible(frame,JList.class,null);
                if(rows!=null)rows.setSelectedIndex(0);
            });
            click(frame,words.getString("replay"));
            awaitLabel(frame,words.getString("adv.readonly"));
            long receiptsBefore;
            try(var c=db.open();var q=c.prepareStatement("SELECT COUNT(*) FROM item_usage_logs");var rows=q.executeQuery()) {
                assertTrue(rows.next());receiptsBefore=rows.getLong(1);
            }
            for(int i=0;i<7;i++) click(frame,words.getString("next"));
            awaitLabel(frame,words.getString("adv.event.HEALED"));
            click(frame,words.getString("prev"));
            awaitLabel(frame,"HP 2/3");
            onEdt(()->{var slider=visible(frame,JSlider.class,null);slider.setValue(slider.getMaximum());return null;});
            awaitLabel(frame,"HP 3/3");
            for(int rate=0;rate<4;rate++) {
                click(frame,words.getString("rewind"));
                awaitLabel(frame,"Moves 0");
                int speed=rate;
                onEdt(()->{ visible(frame,JComboBox.class,null).setSelectedIndex(speed); return null; });
                click(frame,words.getString("playReplay"));
                awaitLabel(frame,words.getString("adv.event.HEALED"));
            }
            assertNull(onEdt(()->visible(frame,JButton.class,use)));
            assertTrue(auth.shop().overview(player).items().stream()
                    .anyMatch(i->i.code().equals("heal") && i.owned()==0));
            try(var c=db.open();var q=c.prepareStatement("SELECT COUNT(*) FROM item_usage_logs");var rows=q.executeQuery()) {
                assertTrue(rows.next());assertEquals(receiptsBefore,rows.getLong(1));
            }
        } finally {
            SwingUtilities.invokeAndWait(frame::dispose);
        }
    }

    @Test
    void adventureToolbarUsesSixItemsAndInventoryEquipsBothCosmetics() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        var db=new Database(temp.resolve("equipment-ui.db"));
        db.initialize();
        var auth=new AccountService(db);
        var password="adventure-equipment".toCharArray();
        auth.create("Ranger",password,false);
        var player=auth.login("Ranger",password);
        var words=Main.messages(Locale.ENGLISH);
        var level=new com.minefield.adventure.AdventureLevel(1,"ui-items",1,1,"Vật phẩm","Item trial",2,3,
                java.util.List.of("S*X","T.."),3,1,0,120,1,
                java.util.Map.of(com.minefield.adventure.AdventureLevel.Goal.EXIT,1),java.util.Map.of(),
                java.util.Map.of(),5,"test","test");
        try(var c=db.open()){
            com.minefield.dao.GameDao.update(c,"UPDATE user_profiles SET gold=3000 WHERE user_id=1");
            com.minefield.dao.AdventureDao.write(c,1,java.util.UUID.randomUUID().toString(),
                    new com.minefield.adventure.AdventureEngine(level).archive(),0,0);
        }
        for(var i:auth.shop().overview(player).items())
            auth.shop().buy(player,new com.minefield.dao.EconomyDao.Purchase(java.util.UUID.randomUUID(),i.code(),1,i.price()));
        var presets=new DifficultyDao(db).presets();
        var window=onEdt(()->{
            FlatDarkLaf.setup();
            var w=new GameFrame(presets,words,auth);w.setVisible(true);return w;
        });
        try {
            SwingUtilities.invokeAndWait(()->{
                fill(window,"Username","Ranger");fill(window,"Password","adventure-equipment");
                visible(window,JButton.class,"Sign in").doClick();
            });
            awaitLabel(window,"Display name");click(window,words.getString("play"));awaitLabel(window,words.getString("mode"));
            click(window,words.getString("shop.INVENTORY"));
            awaitLabel(window,words.getString("shop.gold")+" ");
            for(String code:new String[]{"outfit-ranger","theme-dusk"}){
                SwingUtilities.invokeAndWait(()->fill(window,words.getString("shop.search"),words.getString("shop.name."+code)));
                awaitEnabledButton(window,words.getString("shop.equip"));
                click(window,words.getString("shop.equip"));awaitLabel(window,words.getString("shop.equipDone"));
                assertNotNull(onEdt(()->visible(window,JButton.class,words.getString("shop.unequip"))));
            }
            assertTrue(onEdt(window::rangerOutfit));
            assertTrue(onEdt(window::duskTheme));
            assertTrue(onEdt(GameStyle::dusk));
            capture(window, "dusk-inventory.png");
            click(window,words.getString("shop.unequip"));awaitLabel(window,words.getString("shop.unequipDone"));
            assertFalse(onEdt(window::duskTheme));
            click(window,words.getString("shop.equip"));awaitLabel(window,words.getString("shop.equipDone"));
            click(window,words.getString("back"));
            awaitLabel(window,words.getString("mode"));
            click(window,words.getString("account"));
            awaitEnabledButton(window,words.getString("logout"));
            click(window,words.getString("logout"));
            assertFalse(onEdt(GameStyle::dusk));
            assertFalse(onEdt(window::rangerOutfit));
            loginForAdmin(window,words,"Ranger","adventure-equipment");
            assertTrue(onEdt(GameStyle::dusk));
            assertTrue(onEdt(window::rangerOutfit));
            click(window,words.getString("play"));
            awaitLabel(window,words.getString("mode"));
            click(window,words.getString("saves"));awaitLabel(window,"Page 1 · 1");
            click(window,words.getString("resume"));awaitLabel(window,"Item trial");
            capture(window, "dusk-ranger.png");
            for(var pair:new String[][]{{"LANTERN","LANTERN_LIT"},{"DETECTOR","MINE_DETECTED"},
                    {"SHIELD","SHIELD_ACTIVATED"},{"EXTRA_TIME","TIME_EXTENDED"}}){
                awaitEnabledButton(window,words.getString("adv.item."+pair[0]));
                click(window,words.getString("adv.item."+pair[0]));
                awaitLabel(window,words.getString("adv.event."+pair[1]));
                awaitLabel(window,words.getString("adv.stock."+pair[0])+" 0");
            }
            assertEquals(new java.awt.Color(38,28,40),onEdt(()->visible(visible(window,AdventurePanel.class,null),
                    JScrollPane.class,null).getViewport().getView().getBackground()));
            adventureKey(window,"RIGHT");
            awaitLabel(window,words.getString("adv.event.SHIELD_SPENT"));
            awaitLabel(window,"HP 3/3");
            click(window,words.getString("adv.item.UNDO"));awaitLabel(window,words.getString("adv.event.UNDONE"));
            awaitLabel(window,"Moves 0");
            adventureKey(window,"RIGHT");awaitLabel(window,"HP 2/3");
            click(window,words.getString("adv.item.use"));awaitLabel(window,words.getString("adv.event.HEALED"));
            awaitLabel(window,"HP 3/3");awaitLabel(window,"Healing potions 0");
            assertEquals(2,auth.shop().overview(player).items().stream().filter(i->i.equipped()).count());
        }finally{SwingUtilities.invokeAndWait(window::dispose);}
    }

    private static void adventureKey(GameFrame frame,String key) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var panel=visible(frame,AdventurePanel.class,null);
            var surface=(JComponent)visible(panel,JScrollPane.class,null).getViewport().getView();
            surface.getActionMap().get(key).actionPerformed(new ActionEvent(surface,0,key));
        });
    }

    @Test
    void savedBoardSurvivesClosingAndOpeningTheDesktop() throws Exception {
        visits(0);
    }

    @Test
    void adventureSurvivesClosingAndReplaysInFreshDesktop() throws Exception {
        visits(2);
    }

    private void visits(int firstVisit) throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        var db = new Database(temp.resolve("minefield.db"));
        db.initialize();
        new AccountService(db).create("Saver", "example-only-2026".toCharArray(), false);
        for (int visit = firstVisit; visit < firstVisit + 2; visit++) {
            Path report = temp.resolve("visit-" + visit + ".log");
            String classpath = System.getProperty("surefire.test.class.path",
                    System.getProperty("java.class.path"));
            String launcher = ProcessHandle.current().info().command().orElseThrow();
            Process child = new ProcessBuilder(launcher, "-Dfile.encoding=UTF-8", "-Dminefield.language=en", "-Dminefield.data=" + temp,
                    "-cp", classpath, DesktopTest.class.getName(), Integer.toString(visit))
                    .redirectErrorStream(true).redirectOutput(report.toFile()).start();
            try {
                assertTrue(child.waitFor(35, java.util.concurrent.TimeUnit.SECONDS), "Desktop visit timed out");
                assertEquals(0, child.exitValue(), () -> readReport(report));
            } finally {
                if (child.isAlive())
                    child.destroyForcibly();
            }
        }
    }

    private static String readReport(Path path) {
        try {
            return java.nio.file.Files.readString(path);
        } catch (java.io.IOException ex) {
            return ex.toString();
        }
    }

    /**
     * Mỗi lượt mở GameFrame SQLite trong JVM riêng với cùng thư mục dữ liệu tạm.
     */
    public static void main(String[] args) throws Exception {
        int visit = Integer.parseInt(args[0]);
        var words = Main.messages(Locale.ENGLISH);
        var db = new Database(Database.defaultFile());
        db.initialize();
        var accounts = new AccountService(db);
        var presets = new DifficultyDao(db).presets();
        try (var pin = db.pin()) {
            GameStyle.preload();
            var window = onEdt(() -> {
                GameStyle.install(false, false);
                var frame = new GameFrame(presets, words, accounts);
                frame.setVisible(true);
                return frame;
            });
            exerciseVisit(visit, words, window);
        }
    }

    private static void exerciseVisit(int visit, ResourceBundle words, GameFrame window) throws Exception {
        try {
            SwingUtilities.invokeAndWait(() -> {
                fill(window, "Username", "Saver");
                fill(window, "Password", "example-only-2026");
                visible(window, JButton.class, "Sign in").doClick();
            });
            awaitLabel(window, words.getString("displayName"));
            SwingUtilities.invokeAndWait(() -> visible(window, JButton.class, words.getString("play")).doClick());
            awaitLabel(window, words.getString("mode"));
            if(visit==2) {
                SwingUtilities.invokeAndWait(()->visible(window,JComboBox.class,null).setSelectedItem(words.getString("mode.ADVENTURE")));
                click(window,words.getString("start")); awaitLabel(window,words.getString("adv.select"));
                click(window,words.getString("start")); awaitLabel(window,"Creek trail");
                // Hai JVM xác nhận binding và dữ liệu, không phụ thuộc cửa sổ có đang giữ focus của Windows.
                SwingUtilities.invokeAndWait(()->{
                    var panel=visible(window,AdventurePanel.class,null);
                    var surface=(JComponent)visible(panel,JScrollPane.class,null).getViewport().getView();
                    var key=KeyStroke.getKeyStroke("D");
                    var name=surface.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(key);
                    assertNotNull(name);
                    assertTrue(SwingUtilities.notifyAction(surface.getActionMap().get(name),key,
                            new java.awt.event.KeyEvent(surface,java.awt.event.KeyEvent.KEY_PRESSED,
                                    System.currentTimeMillis(),0,java.awt.event.KeyEvent.VK_D,'d'),surface,0));
                });
                awaitLabel(window,"Moves 1");
                click(window,words.getString("pause")); click(window,words.getString("saveGame"));
                awaitLabel(window,words.getString("gameSaved"));
            } else if(visit==3) {
                click(window,words.getString("saves")); awaitLabel(window,"Page 1 · 1");
                click(window,words.getString("resume")); awaitLabel(window,"Moves 1"); awaitLabel(window,words.getString("state.PAUSED"));
                click(window,words.getString("home")); awaitLabel(window,words.getString("mode"));
                click(window,words.getString("history")); awaitLabel(window,"Page 1 · 1");
                click(window,words.getString("replay")); awaitLabel(window,words.getString("adv.readonly"));
                click(window,words.getString("next")); awaitLabel(window,"Moves 1");
                click(window,words.getString("next")); awaitLabel(window,words.getString("state.PAUSED"));
            } else if (visit == 0) {
                SwingUtilities
                        .invokeAndWait(() -> visible(window, JButton.class, words.getString("start")).doClick());
                awaitLabel(window, words.getString("state.READY"));
                SwingUtilities.invokeAndWait(() -> {
                    var cv = visible(window, BoardCanvas.class, null);
                    cv.getActionMap().get("F").actionPerformed(new ActionEvent(cv, 0, ""));
                    cv.getActionMap().get("RIGHT").actionPerformed(new ActionEvent(cv, 0, ""));
                    cv.getActionMap().get("SPACE").actionPerformed(new ActionEvent(cv, 0, ""));
                    visible(window, JButton.class, words.getString("pause")).doClick();
                    visible(window, JButton.class, words.getString("saveGame")).doClick();
                });
                awaitLabel(window, words.getString("gameSaved"));
            } else {
                SwingUtilities
                        .invokeAndWait(() -> visible(window, JButton.class, words.getString("saves")).doClick());
                awaitLabel(window, "Page 1 · 1");
                SwingUtilities
                        .invokeAndWait(() -> visible(window, JButton.class, words.getString("resume")).doClick());
                awaitLabel(window, "9 mines left");
                awaitLabel(window, words.getString("state.PAUSED"));
            }
            SwingUtilities.invokeAndWait(() -> window.dispatchEvent(
                    new java.awt.event.WindowEvent(window, java.awt.event.WindowEvent.WINDOW_CLOSING)));
            long until = System.nanoTime() + 5_000_000_000L;
            while (onEdt(window::isDisplayable) && System.nanoTime() < until)
                Thread.sleep(20);
            assertFalse(onEdt(window::isDisplayable));
        } finally {
            SwingUtilities.invokeAndWait(window::dispose);
        }
    }

    @Test
    void fiveAdventureWorldsPlayThroughSwingToVictory() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        var db=new Database(temp.resolve("expedition.db")); db.initialize();
        var auth=new AccountService(db); auth.create("MapTester","testing-account".toCharArray(),false);
        var words=Main.messages(Locale.forLanguageTag("vi"));
        var presets=new DifficultyDao(db).presets();
        var w=onEdt(()->{
            var frame=new GameFrame(presets,words,auth);
            frame.setSize(1366,768);frame.setVisible(true); return frame;
        });
        try {
            SwingUtilities.invokeAndWait(()->{
                fill(w,words.getString("username"),"MapTester"); fill(w,words.getString("password"),"testing-account");
                visible(w,JButton.class,words.getString("login")).doClick();
            });
            awaitLabel(w,words.getString("displayName")); click(w,words.getString("play"));
            awaitLabel(w,words.getString("mode"));
            var catalog=com.minefield.adventure.AdventureLevel.catalog();
            for(int i=0;i<catalog.size();i++) {
                int index=i; var l=catalog.get(i);
                SwingUtilities.invokeAndWait(()->visible(w,JComboBox.class,null).setSelectedItem(words.getString("mode.ADVENTURE")));
                click(w,words.getString("start")); awaitLabel(w,words.getString("adv.select"));
                SwingUtilities.invokeAndWait(()->{
                    var choice=(JComboBox<?>)visible(w,JLabel.class,words.getString("adv.select")).getLabelFor();
                    assertEquals(5,choice.getItemCount());
                    if(index==0){
                        choice.setSelectedIndex(1);
                        assertFalse(visible(w,JButton.class,words.getString("start")).isEnabled());
                    }
                    choice.setSelectedIndex(index/6);
                    var list=visible(w,JList.class,null);
                    assertEquals(6,list.getModel().getSize());
                    if(index%6<5){
                        list.setSelectedIndex(index%6+1);
                        assertFalse(visible(w,JButton.class,words.getString("start")).isEnabled());
                    }
                    list.setSelectedIndex(index%6);
                    assertTrue(visible(w,JButton.class,words.getString("start")).isEnabled());
                });
                click(w,words.getString("start")); awaitLabel(w,l.nameVi());
                if (i % 6 == 0 && System.getProperty("minefield.screenDir") != null) {
                    awaitLabel(w, words.getString("adv.stock.SHIELD") + " 0");
                    capture(w, "adventure-world-" + (i / 6 + 1) + ".png");
                }
                if(i==18) capture(w,"adventure.png");
                if(i==29) capture(w,"caldera.png");
                var route=com.minefield.adventure.LevelValidator.validate(l,false,100000,3000,()->false).path();
                SwingUtilities.invokeAndWait(()->{
                    var panel=visible(w,AdventurePanel.class,null);
                    var surface=(JComponent)visible(panel,JScrollPane.class,null).getViewport().getView();
                    for(var d:route) {
                        String key=switch(d){case NORTH->"UP";case EAST->"RIGHT";case SOUTH->"DOWN";case WEST->"LEFT";};
                        surface.getActionMap().get(key).actionPerformed(new ActionEvent(surface,0,key));
                    }
                });
                awaitLabel(w,words.getString("adv.event.WON"));
                if(i==5){
                    awaitLabel(w,words.getString("campaign.record"));
                    click(w,words.getString("campaign.next"));awaitLabel(w,catalog.get(i+1).nameVi());
                    var beforeRetry = onEdt(() -> visible(w, AdventurePanel.class, null));
                    click(w,words.getString("campaign.retry"));
                    awaitCondition(() -> onEdt(() -> {
                        var afterRetry = visible(w, AdventurePanel.class, null);
                        return afterRetry != null && afterRetry != beforeRetry;
                    }));
                    awaitLabel(w,catalog.get(i+1).nameVi());
                }
                if(i==29) awaitLabel(w,words.getString("campaign.finale"));
                click(w,words.getString("campaign.map")); awaitLabel(w,words.getString("adv.select"));
                awaitLabel(w,(i+1)+" / 30");
                if(i==29) capture(w,"campaign.png");
                if(i==17) SwingUtilities.invokeAndWait(()->w.setSize(1920,1080));
                click(w,words.getString("back"));
                awaitLabel(w,words.getString("mode"));
            }
        } finally {
            SwingUtilities.invokeAndWait(w::dispose);
            assertTrue(w.awaitStorageClosed(), "Game storage worker must close before SQLite fixture cleanup");
        }
    }

    private static void click(GameFrame w, String text) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var button=visible(w,JButton.class,text);
            assertNotNull(button,()->"Missing button "+text+" in "+visibleLabels(w)); button.doClick();
        });
    }

    private static void capture(Component w, String name) throws Exception {
        String directory = System.getProperty("minefield.screenDir");
        if (directory == null)
            return;
        var img = onEdt(() -> {
            var b = new java.awt.image.BufferedImage(w.getWidth(), w.getHeight(),
                    java.awt.image.BufferedImage.TYPE_INT_RGB);
            var graphics = b.createGraphics();
            try {
                w.paint(graphics);
            } finally {
                graphics.dispose();
            }
            return b;
        });
        javax.imageio.ImageIO.write(img, "png", Path.of(directory, name).toFile());
    }

    @Test
    void trainingAnalyzesOnWorkerAndAutoSolvesWithoutGuessing() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        var db = new Database(temp.resolve("training.db"));
        db.initialize();
        var presets = new DifficultyDao(db).presets();
        var words = Main.messages(Locale.forLanguageTag("vi"));
        var w = onEdt(() -> {
            FlatDarkLaf.setup();
            var frame = new GameFrame(presets, words, new AccountService(db));
            frame.setSize(1100, 760);
            frame.setVisible(true);
            return frame;
        });
        try {
            click(w, words.getString("guest"));
            SwingUtilities.invokeAndWait(() -> {
                var modes = visible(w, JComboBox.class, null);
                assertEquals(3, modes.getItemCount());
                modes.setSelectedItem(words.getString("mode.TRAINING"));
            });
            click(w, words.getString("start"));
            click(w, words.getString("hint"));
            awaitLabel(w, "Xác suất mìn");
            capture(w, "training-analysis.png");
            click(w, words.getString("autoSolver"));
            click(w, words.getString("pauseSolver"));
            assertTrue(onEdt(() -> w.isShowing()));
            click(w, words.getString("autoSolver"));
            awaitLabel(w, words.getString("state.WON"));
            awaitLabel(w, words.getString("guestRank"));
            click(w, words.getString("undo"));
            awaitLabel(w, words.getString("state.PLAYING"));
            click(w, words.getString("same"));
            awaitLabel(w, words.getString("lessonOpen"));
            click(w, words.getString("cancelSolver"));
            awaitLabel(w, words.getString("cancelled"));
        } finally {
            SwingUtilities.invokeAndWait(w::dispose);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"vi", "en"})
    void classicLossShowsTheSameRejectionAsHistoryInBothLanguages(String language) throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        var db = new Database(temp.resolve("classic-loss.db"));
        db.initialize();
        var accounts = new AccountService(db);
        String name = "ClassicPlayer";
        String password = "classic-loss-test-only";
        accounts.registerPlayer(name,password.toCharArray());
        var player = accounts.login(name,password.toCharArray());
        var presets = new DifficultyDao(db).presets();
        var config = presets.get("BEGINNER").withSeed(42);
        var game = new GameRun(GameMode.CLASSIC,"BEGINNER",new Board(config),false,null,0);
        assertTrue(game.execute(GameRun.Command.OPEN,0,0));
        assertEquals(Board.State.PLAYING,game.board().state());
        accounts.games().writer(player,game).save(game.archive());
        int mine = BitSet.valueOf(Base64.getDecoder().decode(game.board().snapshot().layout())).nextSetBit(0);
        var words = Main.messages(Locale.forLanguageTag(language));
        var frame = onEdt(() -> {
            FlatDarkLaf.setup();
            var window = new GameFrame(presets,words,accounts);
            window.setSize(1100,760);
            window.setVisible(true);
            return window;
        });
        try {
            onEdt(() -> {
                fill(frame,words.getString("username"),name);
                fill(frame,words.getString("password"),password);
                return null;
            });
            click(frame,words.getString("login"));
            awaitEnabledButton(frame,words.getString("play"));
            click(frame,words.getString("play"));
            awaitEnabledButton(frame,words.getString("home.resume"));
            click(frame,words.getString("home.resume"));
            awaitLabel(frame,words.getString("state.PLAYING"));
            onEdt(() -> {
                var canvas = visible(frame,BoardCanvas.class,null);
                int size = canvas.getPreferredSize().width / config.cols();
                canvas.dispatchEvent(new MouseEvent(canvas,MouseEvent.MOUSE_PRESSED,System.currentTimeMillis(),0,
                        size * (mine % config.cols()) + size / 2,size * (mine / config.cols()) + size / 2,
                        1,false,MouseEvent.BUTTON1));
                return null;
            });
            String rejection = words.getString("rankNo") + " · " + words.getString("reason.LOST");
            awaitLabel(frame,rejection);
            assertNull(onEdt(() -> visible(frame,JLabel.class,words.getString("rankYes"))));
            var detail = accounts.games().detail(player,game.header().id());
            assertEquals("LOST",detail.reason());
            assertTrue(LibraryPanel.description(words,name,detail).endsWith(rejection));
        } finally {
            SwingUtilities.invokeAndWait(frame::dispose);
            assertTrue(frame.awaitStorageClosed());
        }
    }

    @Test
    void advancedModesAndReplayUseTheDesktopEntryPoints() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        var db = new Database(temp.resolve("advanced.db"));
        db.initialize();
        var accounts = new AccountService(db);
        accounts.create("Modes", "testing-account".toCharArray(), false);
        var tester=accounts.login("Modes","testing-account".toCharArray());
        try(var c=db.open()){
            com.minefield.dao.GameDao.update(c,"UPDATE user_profiles SET gold=150");
        }
        var presets = new DifficultyDao(db).presets();
        var words = Main.messages(Locale.forLanguageTag("vi"));
        var w = onEdt(() -> {
            FlatDarkLaf.setup();
            var frame = new GameFrame(presets, words, accounts);
            frame.setSize(1200, 760);
            frame.setVisible(true);
            return frame;
        });
        try {
            SwingUtilities.invokeAndWait(() -> {
                fill(w, words.getString("username"), "Modes");
                fill(w, words.getString("password"), "testing-account");
                visible(w, JButton.class, words.getString("login")).doClick();
            });
            awaitLabel(w, words.getString("displayName"));
            click(w, words.getString("play"));
            awaitLabel(w, words.getString("mode"));
            int dailyAttempt=0;
            for (String mode : new String[]{"NO_GUESS", "TIME_ATTACK", "DAILY", "DAILY"}) {
                SwingUtilities.invokeAndWait(
                        () -> visible(w, JComboBox.class, null).setSelectedItem(words.getString("mode." + mode)));
                click(w, words.getString("start"));
                awaitLabel(w, "Seed ");
                if (mode.equals("TIME_ATTACK")) {
                    awaitLabel(w, words.getString("timeLeft"));
                    assertNull(onEdt(() -> visible(w, JButton.class, words.getString("pause"))));
                    assertNull(onEdt(() -> visible(w, JButton.class, words.getString("hint"))));
                }
                if (mode.equals("DAILY")) {
                    awaitLabel(w, words.getString("streak"));
                    awaitEnabledButton(w,words.getString("stepSolver"));
                    awaitEnabledButton(w,words.getString("autoSolver"));
                    click(w,words.getString("hint"));
                    assertNull(onEdt(()->visible(w,JCheckBox.class,words.getString("allowGuess"))));
                    SwingUtilities.invokeLater(()->visible(w,JButton.class,words.getString("autoSolver")).doClick());
                    if(dailyAttempt++==0){
                        answerDialog(w,JOptionPane.CANCEL_OPTION);
                        assertEquals(150,accounts.shop().balance(tester));
                    } else {
                        answerDialog(w,JOptionPane.OK_OPTION);
                        awaitLabel(w,words.getString("daily.autoActive"));
                        assertEquals(50,accounts.shop().balance(tester));
                    }
                }
                click(w, words.getString("home"));
                awaitLabel(w, words.getString("mode"));
            }
            click(w, words.getString("history"));
            awaitLabel(w, words.getString("page") + " 1 · 4");
            capture(w, "session-history.png");
            click(w, words.getString("replay"));
            awaitLabel(w, "0 /");
            click(w, words.getString("next"));
            awaitLabel(w, "1 /");
            capture(w, "session-replay.png");
            click(w, words.getString("prev"));
            awaitLabel(w, "0 /");
            click(w, words.getString("playReplay"));
            click(w, words.getString("pause"));
            click(w, words.getString("back"));
            awaitLabel(w, words.getString("page") + " 1 · 4");
        } finally {
            SwingUtilities.invokeAndWait(w::dispose);
            assertTrue(w.awaitStorageClosed());
        }
    }

    private static <T extends Component> T visible(Component root, Class<T> type, String text) {
        if (type.isInstance(root) && root.isShowing()) {
            boolean matches = text == null || root instanceof AbstractButton b && text.equals(b.getText())
                    || root instanceof JLabel l && l.getText().contains(text);
            if (matches)
                return type.cast(root);
        }
        if (root instanceof Container group)
            for (Component child : group.getComponents()) {
                T result = visible(child, type, text);
                if (result != null)
                    return result;
            }
        return null;
    }

    @Test
    void guestCanPlayPauseRestartAndReturnHomeWithoutPersisting() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Requires a graphical desktop");
        var db = new Database(temp.resolve("smoke.db"));
        db.initialize();
        var words = Main.messages(Locale.ENGLISH);
        var presets = new DifficultyDao(db).presets();
        SwingUtilities.invokeAndWait(() -> {
            FlatDarkLaf.setup();
            var window = new GameFrame(presets, words, new AccountService(db));
            try {
                window.setSize(1366, 768);
                window.setVisible(true);
                visible(window, JButton.class, "Play as a guest").doClick();
                visible(window, JButton.class, "Start game").doClick();
                var canvas = visible(window, BoardCanvas.class, null);
                assertNotNull(canvas);
                canvas.getActionMap().get("F").actionPerformed(new ActionEvent(canvas, 0, ""));
                assertNotNull(visible(window, JLabel.class, "9 mines left"));
                canvas.dispatchEvent(new MouseEvent(canvas, MouseEvent.MOUSE_PRESSED, 1, 0, 130, 130, 1, false,
                        MouseEvent.BUTTON1));
                // Nếu lượt đầu mở hết vùng an toàn, ván đã kết thúc và nút tạm dừng được khóa.
                var pause = visible(window, JButton.class, "Pause");
                if (pause.isEnabled()) {
                    pause.doClick();
                    assertNotNull(visible(window, JLabel.class, "Paused"));
                    visible(window, JButton.class, "Resume").doClick();
                }
                visible(window, JButton.class, "Retry same board").doClick();
                visible(window, JButton.class, "New board").doClick();
                assertNotNull(visible(window, JLabel.class, "Choose your first cell"));
                visible(window, JButton.class, "Home").doClick();
                visible(window, JButton.class, "Account").doClick();
                assertNotNull(visible(window, JButton.class, "Sign in"));
            } finally {
                window.dispose();
            }
        });
        try (var c = db.open();
                var q = c.createStatement();
                var row = q.executeQuery("SELECT COUNT(*) FROM game_sessions")) {
            row.next();
            assertEquals(0, row.getInt(1));
        }
    }

    @Test
    void customSeedAndVietnameseKeyboardControlsWork() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Requires a graphical desktop");
        var db = new Database(temp.resolve("custom.db"));
        db.initialize();
        var words = Main.messages(Locale.forLanguageTag("vi"));
        assertEquals("Trang chủ", words.getString("home"));
        var presets = new DifficultyDao(db).presets();
        SwingUtilities.invokeAndWait(() -> {
            FlatDarkLaf.setup();
            var window = new GameFrame(presets, words, new AccountService(db));
            try {
                window.setSize(1000, 650);
                window.setVisible(true);
                visible(window, JButton.class, words.getString("guest")).doClick();
                visible(window, JComboBox.class, null).setSelectedItem("Custom");
                JLabel seedLabel = visible(window, JLabel.class, words.getString("seed"));
                ((JTextField) seedLabel.getLabelFor()).setText("42");
                visible(window, JButton.class, words.getString("start")).doClick();
                var canvas = visible(window, BoardCanvas.class, null);
                canvas.getActionMap().get("RIGHT").actionPerformed(new ActionEvent(canvas, 0, ""));
                canvas.getActionMap().get("SPACE").actionPerformed(new ActionEvent(canvas, 0, ""));
                assertNotNull(visible(window, JLabel.class, "Seed 42"));
                assertNotNull(visible(window, JLabel.class, words.getString("state.PLAYING")));
                String requested = System.getProperty("minefield.screenshot");
                if (requested != null) {
                    var capture = new java.awt.image.BufferedImage(window.getWidth(), window.getHeight(),
                            java.awt.image.BufferedImage.TYPE_INT_RGB);
                    var graphics = capture.createGraphics();
                    try {
                        window.paint(graphics);
                    } finally {
                        graphics.dispose();
                    }
                    try {
                        javax.imageio.ImageIO.write(capture, "png", new java.io.File(requested));
                    } catch (java.io.IOException failure) {
                        throw new AssertionError(failure);
                    }
                }
            } finally {
                window.dispose();
            }
        });
    }
}
