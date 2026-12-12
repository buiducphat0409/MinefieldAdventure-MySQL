package com.minefield.view;

import com.minefield.Main;
import com.minefield.adventure.AdventureEngine;
import com.minefield.adventure.Campaign;
import com.minefield.adventure.LevelValidator;
import com.minefield.dao.DifficultyDao;
import com.minefield.dao.EconomyDao.Purchase;
import com.minefield.dao.GameDao;
import com.minefield.database.MySqlConfig;
import com.minefield.database.MySqlConnectionFactory;
import com.minefield.database.MySqlMigration;
import com.minefield.engine.Board;
import com.minefield.engine.GameMode;
import com.minefield.engine.GameRun;
import com.minefield.security.Passwords;
import com.minefield.service.AccountService;
import org.junit.jupiter.api.*;

import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.*;

import static com.minefield.view.MySqlAccountSwingIT.*;
import static org.junit.jupiter.api.Assertions.*;

class MySqlAnalyticsSwingIT {
    private MySqlConnectionFactory factory;
    private AccountService accounts;
    private String username;
    private char[] password;
    private long owner;
    private GameFrame frame;

    @BeforeEach void connect() throws Exception {
        factory=new MySqlConnectionFactory(MySqlConfig.load(),true);
        assertEquals("minefield_adventure_test",factory.schema());
        try(var c=factory.open();var q=GameDao.query(c,"SELECT CURRENT_USER()");var r=q.executeQuery()) {
            assertEquals("jdbc:mysql://127.0.0.1:3306/minefield_adventure_test",c.getMetaData().getURL());
            assertTrue(r.next());
            assertEquals("minefield_dev@127.0.0.1",r.getString(1));
        }
        new MySqlMigration(factory).verifyReady();
        accounts=new AccountService(factory);
        username="ui3c_"+UUID.randomUUID().toString().substring(0,12);
        password=UUID.randomUUID().toString().toCharArray();
        accounts.create(username,password.clone(),false);
        try(var c=factory.open();var q=GameDao.query(c,"SELECT id FROM users WHERE username=?",username);var r=q.executeQuery()) {
            assertTrue(r.next());
            owner=r.getLong(1);
        }
    }

    @AfterEach void close() throws Exception {
        if(frame!=null){
            edt(()->{frame.dispose();return null;});
            assertTrue(frame.awaitStorageClosed());
        }
        if(owner==0)return;
        try(var c=factory.open()) {
            c.setAutoCommit(false);
            try {
                for(String table:List.of("game_moves","saved_games"))
                    GameDao.update(c,"DELETE t FROM "+table+" t JOIN game_sessions g ON g.id=t.session_id WHERE g.user_id=?",owner);
                for(String table:List.of("item_usage_logs","transactions","user_inventory","reward_claims","user_achievements",
                        "user_missions","user_level_progress","game_sessions","user_settings","user_profiles"))
                    GameDao.update(c,"DELETE FROM "+table+" WHERE user_id=?",owner);
                GameDao.update(c,"DELETE FROM users WHERE id=? AND username=?",owner,username);
                c.commit();
            } catch(java.sql.SQLException e) { c.rollback();throw e; }
        }
        Arrays.fill(password,'\0');
    }

    @Test void socketFailureShowsConnectionMessageWithoutSavingProfile() throws Exception {
        var words=Main.messages(Locale.ENGLISH);
        var signed=accounts.login(username,password);
        accounts.language(signed,"en");
        var verifier=accounts;
        accounts=com.minefield.service.MySqlCommitProbe.withSocketTimeout(factory);
        signIn(words);
        try(var hold=factory.open()) {
            hold.setAutoCommit(false);
            try(var q=GameDao.query(hold,"SELECT id FROM users WHERE id=? FOR UPDATE",owner);var r=q.executeQuery()) {
                assertTrue(r.next());
            }
            var panel=awaitShown(frame,AccountPanel.class);
            edt(()->{
                find(panel,JTextField.class,Component::isShowing).setText("must roll back");
                button(panel,words.getString("saveProfile")).doClick();
                return null;
            });
            await(()->edt(()->find(panel,JLabel.class,label->label.isShowing()
                    && words.getString("err.mysql.connection").equals(label.getText()))!=null));
            assertEquals(username,verifier.profile(signed).displayName());
            hold.rollback();
        }
    }

    @Test void adventureResumeUsesTheRequestingCardAndDiscardsOldLoads() throws Exception {
        var words = Main.messages(Locale.ENGLISH);
        var player = accounts.login(username,password);
        accounts.language(player,"en");
        var opened = accounts.games().startAdventure(player,Campaign.route().get(0).level());
        var step = LevelValidator.threeStars(opened.game().level(),1000,3000,()->false).path().get(0);
        assertTrue(opened.game().act(AdventureEngine.Action.MOVE,step,1000));
        opened.writer().save(opened.game().archive());
        signIn(words);
        click(frame,words,"play");
        click(frame,words,"home.resume");
        awaitShown(frame,AdventurePanel.class);
        click(frame,words,"home");

        click(frame,words,"saves");
        var library = awaitShown(frame,LibraryPanel.class);
        await(()->edt(()->shown(library,JList.class).getModel().getSize()==1));
        click(library,words,"resume");
        awaitShown(frame,AdventurePanel.class);
        click(frame,words,"home");
        click(frame,words,"home.resume");
        awaitShown(frame,AdventurePanel.class);
        click(frame,words,"home");

        var finished = new java.util.concurrent.CountDownLatch(1);
        await(()->edt(()->find(frame,JButton.class,b->b.isShowing() && b.isEnabled()
                && b.getText().equals(words.getString("home.resume")))!=null));
        var account = edt(()->find(frame,AccountPanel.class,p->true));
        try (var hold = factory.open()) {
            hold.setAutoCommit(false);
            try (var q=GameDao.query(hold,"SELECT id FROM users WHERE id=? FOR UPDATE",owner);var row=q.executeQuery()) {
                assertTrue(row.next());
            }
            click(frame,words,"home.resume");
            click(frame,words,"saves");
            click(awaitShown(frame,LibraryPanel.class),words,"back");
            edt(()->{frame.task(()->true,ignored->finished.countDown());return null;});
            hold.rollback();
        }
        assertTrue(finished.await(5,java.util.concurrent.TimeUnit.SECONDS));
        assertNull(edt(()->shown(frame,AdventurePanel.class)));

        try (var hold = factory.open()) {
            hold.setAutoCommit(false);
            try (var q=GameDao.query(hold,"SELECT id FROM users WHERE id=? FOR UPDATE",owner);var row=q.executeQuery()) {
                assertTrue(row.next());
            }
            click(frame,words,"home.resume");
            edt(()->{account.logout();return null;});
            hold.rollback();
        }
        var signedOut = new java.util.concurrent.CountDownLatch(1);
        edt(()->{frame.task(()->true,ignored->signedOut.countDown());return null;});
        assertTrue(signedOut.await(5,java.util.concurrent.TimeUnit.SECONDS));
        assertNull(edt(()->shown(frame,AdventurePanel.class)));
    }

    @Test void blockedTerminalSaveKeepsEdtResponsiveAndResultPending() throws Exception {
        var words=Main.messages(Locale.ENGLISH);
        var session=accounts.login(username,password);
        accounts.language(session,"en");
        signIn(words);
        var config=new DifficultyDao(factory).presets().get("BEGINNER").withSeed(42);
        var run=new GameRun(GameMode.CLASSIC,"BEGINNER",new Board(config),false,null,0);
        run.execute(GameRun.Command.OPEN,0,0);
        var mines=BitSet.valueOf(Base64.getDecoder().decode(run.archive().current().layout()));
        var archive=run.archive();
        int last=-1;
        for (int i=0;i<config.rows()*config.cols();i++) {
            if (mines.get(i) || run.board().face(i/config.cols(),i%config.cols())==Board.Face.OPEN) continue;
            archive=run.archive();
            run.execute(GameRun.Command.OPEN,i/config.cols(),i%config.cols());
            if (run.board().state()==Board.State.WON) { last=i; break; }
        }
        assertTrue(last>=0);
        int cell=last;
        var almost=GameRun.restore(archive);
        var writer=accounts.games().writer(session,almost);
        writer.save(archive);
        var begin=GameFrame.class.getDeclaredMethod("begin",GameRun.class,com.minefield.service.GameService.Writer.class);
        begin.setAccessible(true);
        var controller=GameFrame.class.getDeclaredField("controller");
        controller.setAccessible(true);
        var result=GameFrame.class.getDeclaredField("resultLine");
        result.setAccessible(true);
        try(var hold=factory.open()) {
            hold.setAutoCommit(false);
            try(var q=GameDao.query(hold,"SELECT id FROM users WHERE id=? FOR UPDATE",owner);var r=q.executeQuery()){
                assertTrue(r.next());
            }
            edt(()->{
                begin.invoke(frame,almost,writer);
                var active=(com.minefield.controller.GameController)controller.get(frame);
                assertTrue(active.command(GameRun.Command.OPEN,cell/config.cols(),cell%config.cols()));
                return null;
            });
            // Một lượt EDT mới chạy được trong khi worker phải chờ hàng users của chính fixture.
            assertFalse(edt(()->((JLabel)result.get(frame)).isShowing()));
            assertEquals(0,accounts.profile(session).gold());
            hold.rollback();
        }
        await(()->edt(()->((JLabel)result.get(frame)).isShowing()));
        assertTrue(accounts.profile(session).gold()>0);
        assertEquals(Board.State.WON,accounts.games().replay(session,almost.header().id()).current().state());
    }

    @Test void blockedAutosavesKeepOnePendingAndCloseDrainsTheTerminalJournal() throws Exception {
        var words = Main.messages(Locale.ENGLISH);
        var session = accounts.login(username,password);
        accounts.language(session,"en");
        var config = new DifficultyDao(factory).presets().get("BEGINNER").withSeed(42);
        var game = new GameRun(GameMode.CLASSIC,"BEGINNER",new Board(config),false,null,0);
        game.execute(GameRun.Command.OPEN,0,0);
        var mines = BitSet.valueOf(Base64.getDecoder().decode(game.archive().current().layout()));
        GameRun.Archive almostWon = null;
        int last = -1;
        for (int i=0;i<config.rows()*config.cols();i++) {
            if (mines.get(i) || game.board().face(i/config.cols(),i%config.cols())==Board.Face.OPEN) continue;
            almostWon = game.archive();
            game.execute(GameRun.Command.OPEN,i/config.cols(),i%config.cols());
            if (game.board().state()==Board.State.WON) { last=i; break; }
        }
        assertTrue(last>=0);
        int row = last/config.cols(), col = last%config.cols();
        var playable = GameRun.restore(almostWon);
        accounts.games().writer(session,playable).save(almostWon);
        String id = playable.header().id();
        signIn(words);
        click(frame,words,"play");
        click(frame,words,"home.resume");
        awaitShown(frame,BoardCanvas.class);
        var field=GameFrame.class.getDeclaredField("controller");
        field.setAccessible(true);
        var active=edt(()->(com.minefield.controller.GameController)field.get(frame));
        var heartbeats=new long[6];
        GameRun.Archive expected;
        long drainStarted;
        try (var hold = factory.open()) {
            hold.setAutoCommit(false);
            try (var q=GameDao.query(hold,"SELECT id FROM users WHERE id=? FOR UPDATE",owner);var r=q.executeQuery()) {
                assertTrue(r.next());
            }
            for (int batch=0;batch<heartbeats.length;batch++) {
                edt(()->{
                    for (int i=0;i<20;i++) assertTrue(active.command(GameRun.Command.MARK,row,col));
                    assertEquals(2,frame.automaticStorageWork());
                    return null;
                });
                long posted=System.nanoTime();
                heartbeats[batch]=edt(()->System.nanoTime()-posted);
            }
            expected=edt(()->{
                assertTrue(active.command(GameRun.Command.OPEN,row,col));
                assertEquals(2,frame.automaticStorageWork());
                frame.dispatchEvent(new java.awt.event.WindowEvent(frame,java.awt.event.WindowEvent.WINDOW_CLOSING));
                assertTrue(frame.isDisplayable());
                return active.run().archive();
            });
            assertEquals(0,accounts.profile(session).gold());
            drainStarted=System.nanoTime();
            hold.rollback();
        }
        await(()->edt(()->!frame.isDisplayable()));
        assertTrue(frame.awaitStorageClosed());
        double drainMillis=(System.nanoTime()-drainStarted)/1_000_000.0;
        Arrays.sort(heartbeats);
        System.out.printf(Locale.ROOT,"autosave commands=121 active=1 pending=1 heartbeat_ms_min=%.2f median=%.2f max=%.2f drain_ms=%.2f%n",
                heartbeats[0]/1_000_000.0,heartbeats[heartbeats.length/2]/1_000_000.0,
                heartbeats[heartbeats.length-1]/1_000_000.0,drainMillis);
        var again=accounts.login(username,password);
        var stored=accounts.games().replay(again,id);
        assertEquals(expected.moves(),stored.moves());
        assertEquals(expected.current(),stored.current());
        assertEquals(Board.State.WON,stored.current().state());
        assertTrue(accounts.games().detail(again,id).eligible());
        assertTrue(accounts.profile(again).gold()>0);
        try (var c=factory.open(); var q=GameDao.query(c,"""
                SELECT JSON_EXTRACT(initial_json,'$.revision'),
                       (SELECT COUNT(*) FROM game_moves WHERE session_id=g.id),
                       (SELECT COUNT(*) FROM saved_games WHERE session_id=g.id)
                FROM game_sessions g WHERE id=? AND user_id=?
                """,id,owner); var r=q.executeQuery()) {
            assertTrue(r.next());
            assertEquals(3,r.getInt(1));
            assertEquals(expected.moves().size(),r.getInt(2));
            assertEquals(0,r.getInt(3));
        }
    }

    @Test void leavingWaitsForSaveAndFailedCloseCanBeRetried() throws Exception {
        var words=Main.messages(Locale.ENGLISH);
        var verifier=accounts;
        var player=verifier.login(username,password);
        verifier.language(player,"en");
        var config=new DifficultyDao(factory).presets().get("BEGINNER").withSeed(42);
        var game=new GameRun(GameMode.CLASSIC,"BEGINNER",new Board(config),false,null,0);
        game.execute(GameRun.Command.OPEN,0,0);
        verifier.games().writer(player,game).save(game.archive());
        int cell=java.util.stream.IntStream.range(0,config.rows()*config.cols())
                .filter(i->game.board().face(i/config.cols(),i%config.cols())==Board.Face.HIDDEN).findFirst().orElseThrow();
        accounts=com.minefield.service.MySqlCommitProbe.withSocketTimeout(factory);
        signIn(words);
        click(frame,words,"play");
        click(frame,words,"home.resume");
        awaitShown(frame,BoardCanvas.class);
        var controller=GameFrame.class.getDeclaredField("controller");
        controller.setAccessible(true);
        var active=edt(()->(com.minefield.controller.GameController)controller.get(frame));
        try (var hold=factory.open()) {
            lockOwner(hold);
            edt(()->{
                assertTrue(active.command(GameRun.Command.MARK,cell/config.cols(),cell%config.cols()));
                button(frame,words.getString("home")).doClick();
                frame.dispatchEvent(new java.awt.event.WindowEvent(frame,java.awt.event.WindowEvent.WINDOW_CLOSING));
                assertNotNull(shown(frame,BoardCanvas.class));
                return null;
            });
            await(()->edt(()->Arrays.stream(WindowList.dialogs()).anyMatch(JDialog::isShowing)));
            assertEquals(game.size(),verifier.games().replay(player,game.header().id()).moves().size());
            hold.rollback();
        }
        edt(()->{for(var dialog:WindowList.dialogs())if(dialog.isShowing())dialog.dispose();return null;});
        assertTrue(edt(()->frame.isEnabled() && shown(frame,BoardCanvas.class)!=null));

        try (var hold=factory.open()) {
            lockOwner(hold);
            edt(()->{
                button(frame,words.getString("home")).doClick();
                frame.dispatchEvent(new java.awt.event.WindowEvent(frame,java.awt.event.WindowEvent.WINDOW_CLOSING));
                assertTrue(frame.isDisplayable());
                return null;
            });
            hold.rollback();
        }
        await(()->edt(()->!frame.isDisplayable()));
        assertTrue(frame.awaitStorageClosed());
        var signedAgain=verifier.login(username,password);
        var reopened=verifier.games().load(signedAgain,game.header().id());
        assertEquals(Board.Face.FLAG,reopened.game().board().face(cell/config.cols(),cell%config.cols()));
        assertEquals(game.size()+1,reopened.game().size());
    }

    @Test void adventureAutosavesDrainBeforeManualSaveItemAndClose() throws Exception {
        var words=Main.messages(Locale.ENGLISH);
        var player=accounts.login(username,password);
        accounts.language(player,"en");
        try (var c=factory.open()) {
            GameDao.update(c,"UPDATE user_profiles SET gold=3000 WHERE user_id=?",owner);
        }
        var shield=accounts.shop().overview(player).items().stream().filter(i->i.code().equals("shield")).findFirst().orElseThrow();
        accounts.shop().buy(player,new Purchase(UUID.randomUUID(),shield.code(),1,shield.price()));
        var opened=accounts.games().startAdventure(player,Campaign.route().get(0).level());
        String id=opened.writer().id();
        var path=LevelValidator.threeStars(opened.game().level(),1000,3000,()->false).path();
        assertTrue(path.size()>3);
        signIn(words);
        click(frame,words,"play");
        click(frame,words,"home.resume");
        var panel=awaitShown(frame,AdventurePanel.class);
        await(()->edt(()->button(panel,words.getString("adv.item.SHIELD")).isEnabled()));
        try (var hold=factory.open()) {
            lockOwner(hold);
            edt(()->{
                var surface=(JComponent)shown(panel,JScrollPane.class).getViewport().getView();
                moveAdventure(surface,path.get(0));
                moveAdventure(surface,path.get(1));
                assertEquals(2,frame.automaticStorageWork());
                button(panel,words.getString("saveGame")).doClick();
                moveAdventure(surface,path.get(2));
                assertEquals(2,frame.automaticStorageWork());
                button(panel,words.getString("adv.item.SHIELD")).doClick();
                frame.dispatchEvent(new java.awt.event.WindowEvent(frame,java.awt.event.WindowEvent.WINDOW_CLOSING));
                assertTrue(frame.isDisplayable());
                return null;
            });
            hold.rollback();
        }
        await(()->edt(()->!frame.isDisplayable()));
        assertTrue(frame.awaitStorageClosed());
        var reopened=accounts.games().loadAdventure(accounts.login(username,password),id);
        var journal=reopened.game().archive().turns();
        assertEquals(List.of(AdventureEngine.Action.MOVE,AdventureEngine.Action.MOVE,
                AdventureEngine.Action.MOVE,AdventureEngine.Action.USE_ITEM),journal.stream().map(AdventureEngine.Turn::action).toList());
        assertEquals(AdventureEngine.Item.SHIELD,journal.get(3).itemUse().item());
        assertTrue(reopened.game().shieldActive());
        assertEquals(0,reopened.writer().itemQuantity(AdventureEngine.Item.SHIELD));
        try (var c=factory.open();var q=GameDao.query(c,"SELECT COUNT(*) FROM item_usage_logs WHERE user_id=? AND session_id=?",owner,id);
                var rows=q.executeQuery()) {
            assertTrue(rows.next());
            assertEquals(1,rows.getLong(1));
        }
    }

    private static void moveAdventure(JComponent surface, com.minefield.adventure.AdventureLevel.Direction direction) {
        String key=switch(direction) {
            case NORTH -> "UP";
            case SOUTH -> "DOWN";
            case WEST -> "LEFT";
            case EAST -> "RIGHT";
        };
        surface.getActionMap().get(key).actionPerformed(new java.awt.event.ActionEvent(surface,0,key));
    }

    private void lockOwner(java.sql.Connection hold) throws java.sql.SQLException {
        hold.setAutoCommit(false);
        try (var q=GameDao.query(hold,"SELECT id FROM users WHERE id=? FOR UPDATE",owner);var rows=q.executeQuery()) {
            assertTrue(rows.next());
        }
    }

    @Test void playerChartsRecordsReplayAndHomeUseMySqlAcrossLanguagesAndThemes() throws Exception {
        var signed=accounts.login(username,password.clone());
        var presets=new DifficultyDao(factory).presets();
        var run=new GameRun(GameMode.CLASSIC,"BEGINNER",new Board(presets.get("BEGINNER").withSeed(42)),false,null,0);
        run.execute(GameRun.Command.OPEN,0,0);
        var mines=BitSet.valueOf(Base64.getDecoder().decode(run.archive().current().layout()));
        for(int cell=0;cell<81 && run.board().state()==Board.State.PLAYING;cell++)
            if(!mines.get(cell))run.execute(GameRun.Command.OPEN,cell/9,cell%9);
        assertEquals(Board.State.WON,run.board().state());
        accounts.games().writer(signed,run).save(run.archive());
        var a=accounts.games().startAdventure(signed,Campaign.route().get(0).level());
        for(var dir:LevelValidator.threeStars(a.game().level(),100_000,3000,()->false).path())
            assertTrue(a.game().act(AdventureEngine.Action.MOVE,dir,a.game().elapsed()+100));
        assertTrue(a.writer().save(a.game().archive()).firstWin());
        accounts.shop().buy(signed,new Purchase(UUID.randomUUID(),"heal",1,100));
        accounts.motion(signed,AccountService.Motion.REDUCED);
        var vi=Main.messages(Locale.forLanguageTag("vi"));
        accounts.lightMode(signed,false);
        accounts.language(signed,"vi");
        signIn(vi);
        click(frame,vi,"analytics.statistics");
        var analytics=awaitShown(frame,AnalyticsPanel.class);
        var charts=awaitCharts(analytics,9);
        for(boolean[] theme:List.of(new boolean[]{false,false},new boolean[]{true,false},new boolean[]{false,true})) {
            edt(()->{
                GameStyle.install(theme[0],theme[1]);
                SwingUtilities.updateComponentTreeUI(frame);
                for(var chart:charts)paint(chart);
                assertEquals(theme[0],GameStyle.light());
                assertEquals(theme[1],GameStyle.dusk());
                assertNotNull(charts.get(0).getToolTipText(pointer(charts.get(0))));
                assertNotNull(charts.get(8).getToolTipText(pointer(charts.get(8))));
                return null;
            });
        }
        selectTab(analytics,vi.getString("analytics.records"));
        var record=awaitTable(analytics,1);
        edt(()->{record.setRowSelectionInterval(0,0);return null;});
        click(analytics,vi,"replay");
        var replay=awaitShown(frame,LibraryPanel.class);
        await(()->edt(()->shown(replay,BoardCanvas.class)!=null));
        click(replay,vi,"back");
        selectTab(analytics,vi.getString("analytics.leaderboard"));
        awaitTable(analytics,1);
        click(analytics,vi,"back");
        click(frame,vi,"play");
        click(frame,vi,"shop.STORE");
        var shop=awaitShown(frame,ShopPanel.class);
        await(()->edt(()->shown(shop,JList.class)!=null && shown(shop,JList.class).getModel().getSize()==8));
        click(shop,vi,"shop.INVENTORY");
        await(()->edt(()->shown(shop,JList.class).getModel().getSize()==1));
        click(shop,vi,"back");
        click(frame,vi,"progress.center");
        var progress=awaitShown(frame,ProgressionPanel.class);
        awaitTable(progress,1);
        click(progress,vi,"home");
        click(frame,vi,"history");
        var history=awaitShown(frame,LibraryPanel.class);
        await(()->edt(()->shown(history,JList.class)!=null && shown(history,JList.class).getModel().getSize()==2));
        click(history,vi,"back");
        edt(()->{
            var modes=find(frame,JComboBox.class,b->b.isShowing() && contains(b,vi.getString("mode.ADVENTURE")));
            assertNotNull(modes);
            modes.setSelectedIndex(index(modes,vi.getString("mode.ADVENTURE")));
            return null;
        });
        click(frame,vi,"start");
        var campaign=awaitShown(frame,CampaignPanel.class);
        click(campaign,vi,"start");
        awaitShown(frame,AdventurePanel.class);
        closeFrame();
        assertEquals(run.archive(),accounts.games().replay(signed,run.header().id()));
        var en=Main.messages(Locale.ENGLISH);
        accounts.language(signed,"en");
        accounts.lightMode(signed,true);
        signIn(en);
        click(frame,en,"analytics.statistics");
        var english=awaitShown(frame,AnalyticsPanel.class);
        awaitCharts(english,9);
        assertNotNull(edt(()->tabs(english,en.getString("analytics.timeTrend"))));
    }

    @Test void adminTabsLoadDashboardUsersCatalogAndScopedMaintenance() throws Exception {
        try(var c=factory.open()) {
            assertEquals(1,GameDao.update(c,"UPDATE users SET role='ADMIN',password_hash=? WHERE id=?",Passwords.encode(password),owner));
        }
        var vi=Main.messages(Locale.forLanguageTag("vi"));
        signIn(vi);
        click(frame,vi,"admin.title");
        var admin=awaitShown(frame,AdminPanel.class);
        var overview=awaitShown(admin,AdminDashboardPanel.class);
        var charts=awaitCharts(overview,7);
        edt(()->{for(var chart:charts)paint(chart);return null;});
        selectTab(admin,vi.getString("admin.users"));
        awaitTable(awaitShown(admin,AdminUsersPanel.class),1);
        selectTab(admin,vi.getString("admin.results"));
        var results=awaitShown(admin,AdminResultsPanel.class);
        await(()->edt(()->shown(results,JTable.class).getColumnCount()>0));
        selectTab(admin,vi.getString("admin.adventure"));
        var editor=awaitShown(admin,AdminAdventurePanel.class);
        var levels=awaitTable(editor,20);
        edt(()->{
            levels.setRowSelectionInterval(0,0);
            var preview=button(editor,vi.getString("admin.level.preview"));
            SwingUtilities.invokeLater(preview::doClick);
            return null;
        });
        await(()->edt(()->Arrays.stream(WindowList.dialogs()).anyMatch(d->d.isShowing())));
        edt(()->{for(var dialog:WindowList.dialogs())if(dialog.isShowing())dialog.dispose();return null;});
        assertNotNull(edt(()->button(editor,vi.getString("admin.action.LEVEL_VALIDATE"))));
        selectTab(admin,vi.getString("admin.content"));
        awaitTable(awaitShown(admin,AdminContentPanel.class),8);
        selectTab(admin,vi.getString("admin.history"));
        awaitShown(admin,AdminHistoryPanel.class);
        selectTab(admin,vi.getString("admin.audit"));
        var audit=awaitShown(admin,AdminAuditPanel.class);
        await(()->edt(()->shown(audit,JTable.class).getColumnCount()>0));
        assertNotNull(edt(()->button(audit,vi.getString("admin.export"))));
        selectTab(admin,vi.getString("admin.maintenance"));
        await(()->edt(()->find(admin,JLabel.class,l->l.isShowing() && l.getText().equals(vi.getString("admin.mysqlMaintenance")))!=null));
        assertNull(edt(()->shown(admin,AdminBackupPanel.class)));
    }

    private void signIn(ResourceBundle words) throws Exception {
        var presets=new DifficultyDao(factory).presets();
        frame=edt(()->{
            var result=new GameFrame(presets,words,accounts);
            result.setVisible(true);
            var account=shown(result,AccountPanel.class);
            find(account,JTextField.class,t->!(t instanceof JPasswordField)).setText(username);
            find(account,JPasswordField.class,c->true).setText(new String(password));
            button(account,words.getString("login")).doClick();
            return result;
        });
        await(()->edt(()->username.equals(shown(frame,AccountPanel.class).identity())));
    }
    private void closeFrame() throws Exception {
        edt(()->{frame.dispose();return null;});
        frame=null;
    }
    private static void click(Container root,ResourceBundle words,String key) throws Exception {
        String name=words.getString(key);
        await(()->edt(()->find(root,JButton.class,b->b.isShowing() && b.isEnabled() && b.getText().equals(name))!=null));
        edt(()->{find(root,JButton.class,b->b.isShowing() && b.isEnabled() && b.getText().equals(name)).doClick();return null;});
    }
    private static <T extends Component> T awaitShown(Container root,Class<T> type) throws Exception {
        await(()->edt(()->shown(root,type)!=null));
        return edt(()->shown(root,type));
    }
    private static <T extends Component> T shown(Container root,Class<T> type) {
        return find(root,type,Component::isShowing);
    }
    private static JTable awaitTable(Container root,int minimum) throws Exception {
        await(()->edt(()->find(root,JTable.class,t->t.isShowing() && t.getRowCount()>=minimum)!=null));
        return edt(()->find(root,JTable.class,t->t.isShowing() && t.getRowCount()>=minimum));
    }
    private static JTabbedPane tabs(Container root,String title) {
        return find(root,JTabbedPane.class,p->{
            for(int i=0;i<p.getTabCount();i++)if(p.getTitleAt(i).equals(title))return true;
            return false;
        });
    }
    private static void selectTab(Container root,String title) throws Exception {
        edt(()->{
            var tabs=Objects.requireNonNull(tabs(root,title),title);
            for(int i=0;i<tabs.getTabCount();i++)if(tabs.getTitleAt(i).equals(title)){tabs.setSelectedIndex(i);break;}
            return null;
        });
    }
    private static List<StatisticsChart> awaitCharts(Container root,int count) throws Exception {
        var charts=new ArrayList<StatisticsChart>();
        edt(()->{collectCharts(root,charts);return null;});
        assertEquals(count,charts.size());
        await(()->edt(()->charts.stream().allMatch(chart->Objects.toString(
                chart.getAccessibleContext().getAccessibleDescription(),"").startsWith("["))));
        return List.copyOf(charts);
    }
    private static void collectCharts(Container root,List<StatisticsChart> result) {
        for(Component child:root.getComponents()) {
            if(child instanceof StatisticsChart chart)result.add(chart);
            else if(child instanceof Container nested)collectCharts(nested,result);
        }
    }
    private static MouseEvent pointer(StatisticsChart chart) {
        return new MouseEvent(chart,MouseEvent.MOUSE_MOVED,0,0,103,100,0,false);
    }
    private static void paint(StatisticsChart chart) {
        chart.setSize(720,240);
        var image=new BufferedImage(720,240,BufferedImage.TYPE_INT_RGB);
        var g=image.createGraphics();
        try {chart.paint(g);} finally {g.dispose();}
        assertEquals(UIManager.getColor("Table.background").getRGB(),image.getRGB(1,1));
    }
    private static boolean contains(JComboBox<?> box,String item) {return index(box,item)>=0;}
    private static int index(JComboBox<?> box,String item) {
        for(int i=0;i<box.getItemCount();i++)if(item.equals(box.getItemAt(i)))return i;
        return -1;
    }
    private static final class WindowList {
        static JDialog[] dialogs() {
            return Arrays.stream(java.awt.Window.getWindows()).filter(JDialog.class::isInstance)
                    .map(JDialog.class::cast).toArray(JDialog[]::new);
        }
    }
}
