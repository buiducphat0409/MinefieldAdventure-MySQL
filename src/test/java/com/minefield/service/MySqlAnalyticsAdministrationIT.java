package com.minefield.service;

import com.minefield.adventure.AdventureEngine;
import com.minefield.adventure.AdventureLevel;
import com.minefield.adventure.Campaign;
import com.minefield.adventure.LevelValidator;
import com.minefield.dao.AdventureDao;
import com.minefield.dao.DifficultyDao;
import com.minefield.dao.ProgressionDao;
import com.minefield.dao.EconomyDao.Purchase;
import com.minefield.dao.GameDao;
import com.minefield.dao.LeaderboardDao;
import com.minefield.database.Database;
import com.minefield.database.MySqlConfig;
import com.minefield.database.MySqlConnectionFactory;
import com.minefield.engine.*;
import com.minefield.engine.modes.Challenges;
import com.minefield.security.Passwords;
import com.minefield.service.Admin.*;
import com.minefield.service.Analytics.*;
import com.minefield.model.AdminHistory.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class MySqlAnalyticsAdministrationIT {
    @Test void historyFiltersVietnameseDayAndPaginatesWithinOwner() throws Exception {
        var other=player(accounts,tag+"other");
        try(var c=db()) {
            for(int i=0;i<21;i++) board(c,player.id(),GameMode.CLASSIC,"BEGINNER","WON",i+10,AFTER,null,0,BOARD,0,null);
            board(c,player.id(),GameMode.CLASSIC,"BEGINNER","WON",5,BEFORE,null,0,BOARD,0,null);
            board(c,player.id(),GameMode.CLASSIC,"BEGINNER","LOST",5,AFTER,null,0,BOARD,0,null);
            board(c,player.id(),GameMode.CLASSIC,"EXPERT","WON",5,AFTER,null,0,BOARD,0,null);
            board(c,player.id(),GameMode.TRAINING,"BEGINNER","WON",5,AFTER,null,0,BOARD,0,null);
            board(c,other.id(),GameMode.CLASSIC,"BEGINNER","WON",5,AFTER,null,0,BOARD,0,null);
        }
        var filter=new GameDao.HistoryFilter("","CLASSIC","WON","BEGINNER",NEW_YEAR,NEW_YEAR);
        var first=accounts.games().history(player.session(),false,filter,0);
        var second=accounts.games().history(player.session(),false,filter,1);
        assertEquals(20,first.rows().size());
        assertTrue(first.next());
        assertEquals(List.of(10L),second.rows().stream().map(GameDao.Entry::elapsed).toList());
        assertFalse(second.next());
        assertEquals(1,accounts.games().history(other.session(),false,filter,0).rows().size());
        assertThrows(IllegalArgumentException.class,()->new GameDao.HistoryFilter("","","","",NEW_YEAR,NEW_YEAR.minusDays(1)));
    }

    @Test void controlPreferencesSurviveAnotherServiceWithoutCrossingOwners() throws Exception {
        var other=player(accounts,tag+"other");
        var a=new com.minefield.model.ControlSettings(40,com.minefield.model.ControlSettings.Movement.WASD,"E","G","Q","P",true);
        var b=new com.minefield.model.ControlSettings(22,com.minefield.model.ControlSettings.Movement.ARROWS,"W","A","S","D",false);
        accounts.controls(player.session(),a);
        accounts.controls(other.session(),b);
        var reopened=new AccountService(factory,CLOCK);
        assertEquals(a,reopened.profileSnapshot(reopened.login(player.name(),password)).controls());
        assertEquals(b,reopened.profileSnapshot(reopened.login(other.name(),password)).controls());
        assertThrows(IllegalArgumentException.class,()->new com.minefield.model.ControlSettings(48,
                com.minefield.model.ControlSettings.Movement.WASD,"W","G","G","P",false));
    }
    @TempDir Path temp;
    private static final Clock CLOCK=Clock.fixed(Instant.parse("2027-01-01T00:00:00Z"),ZoneOffset.UTC);
    private static final LocalDate NEW_YEAR=LocalDate.of(2027,1,1);
    private static final String BEFORE="2026-12-31 16:59:59";
    private static final String AFTER="2026-12-31 17:00:00";
    private static final BoardConfig BOARD=new BoardConfig(9,9,10,42,true,false);
    private final String tag="it"+UUID.randomUUID().toString().substring(0,8);
    private final char[] password=UUID.randomUUID().toString().toCharArray();
    private final List<UserFixture> users=new ArrayList<>();
    private final List<AdminFixture> admins=new ArrayList<>();
    private final List<LocalDate> days=new ArrayList<>();
    private MySqlConnectionFactory factory;
    private AccountService accounts;
    private UserFixture player;

    private record UserFixture(String name,long id,AccountService.Session session) {}
    private record AdminFixture(long id,AccountService.Session session) {}

    @BeforeEach void open() throws Exception {
        factory=new MySqlConnectionFactory(MySqlConfig.load(),true);
        try (var c=db()) {
            assertEquals("8.0.46",text(c,"SELECT VERSION()"));
            assertTrue(text(c,"SELECT @@SESSION.sql_mode").contains("ONLY_FULL_GROUP_BY"));
        }
        accounts=new AccountService(factory,CLOCK);
        player=player(accounts,tag+"pl");
    }

    private Connection db() throws SQLException {
        assertEquals("minefield_adventure_test",factory.schema());
        var c=factory.open();
        try {
            assertEquals("jdbc:mysql://127.0.0.1:3306/minefield_adventure_test",c.getMetaData().getURL());
            assertEquals(factory.schema(),c.getCatalog());
            assertEquals("minefield_dev@127.0.0.1",text(c,"SELECT CURRENT_USER()"));
            return c;
        } catch (SQLException|AssertionError failure) {
            c.close();
            throw failure;
        }
    }

    private UserFixture player(AccountService service,String name) throws Exception {
        service.create(name,password.clone(),false);
        try (var c=db()) {
            var p=new UserFixture(name,number(c,"SELECT id FROM users WHERE username=?",name),service.login(name,password.clone()));
            users.add(p);
            return p;
        }
    }

    /** Audit bất biến cần giữ FK tới actor. Hai username cố định chỉ dùng trong schema test. */
    private AdminFixture admin(AccountService service,int slot) throws Exception {
        String name="mf11a3c_audit_"+slot;
        try (var c=db()) {
            GameDao.update(c,"""
                    INSERT INTO users(username,password_hash,role,locked) VALUES(?,?,'ADMIN',0)
                    ON DUPLICATE KEY UPDATE password_hash=?,role='ADMIN',locked=0
                    """,name,Passwords.encode(password),Passwords.encode(password));
            long id=number(c,"SELECT id FROM users WHERE username=?",name);
            GameDao.update(c,"""
                    INSERT INTO user_profiles(user_id,display_name) VALUES(?,?)
                    ON DUPLICATE KEY UPDATE user_profiles.user_id=user_profiles.user_id
                    """,id,name);
            GameDao.update(c,"INSERT IGNORE INTO user_settings(user_id) VALUES(?)",id);
            var actor=new AdminFixture(id,service.login(name,password.clone()));
            admins.add(actor);
            return actor;
        }
    }

    @AfterEach void cleanup() throws Exception {
        if (users.isEmpty() && admins.isEmpty()) return;
        try (var c=db()) {
            c.setAutoCommit(false);
            try {
                for (var p:users) {
                    for (String table:List.of("game_moves","saved_games"))
                        GameDao.update(c,"DELETE t FROM "+table+" t JOIN game_sessions g ON t.session_id=g.id WHERE g.user_id=?",p.id());
                    for (String table:List.of("item_usage_logs","transactions","user_inventory","reward_claims","user_achievements",
                            "user_missions","user_level_progress","game_sessions","user_settings","user_profiles"))
                        GameDao.update(c,"DELETE FROM "+table+" WHERE user_id=?",p.id());
                    GameDao.update(c,"DELETE FROM users WHERE id=? AND username=?",p.id(),p.name());
                }
                for (var a:admins) GameDao.update(c,"UPDATE users SET locked=1,password_hash=? WHERE id=?",
                        Passwords.encode(UUID.randomUUID().toString().toCharArray()),a.id());
                for (var d:days) GameDao.update(c,"DELETE FROM daily_challenges WHERE day=? AND NOT EXISTS "
                        +"(SELECT 1 FROM game_sessions WHERE daily_day=?)",d,d);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    @Test void sevenModesAndVietnameseDatesMatchSqliteWithSameFacts() throws Exception {
        var mysql=accounts.statistics();
        assertEquals(new Totals(0,0,0,0,0,0,0,null,null),mysql.dashboard(player.session(),Filter.all()).totals());
        var sqlite=new Database(temp.resolve("analytics-parity.db"));
        sqlite.initialize();
        var local=new AccountService(sqlite,CLOCK);
        local.create(player.name(),password.clone(),false);
        var signed=local.login(player.name(),password.clone());
        local.games().campaign(signed);
        try (var a=db();var b=sqlite.open()) {
            long localOwner=number(b,"SELECT id FROM users WHERE username=?",player.name());
            var challenge=Challenges.daily(CLOCK,new BoardConfig(16,16,40,0,true,false));
            days.add(NEW_YEAR);
            for (var c:List.of(a,b)) {
                long owner=c==a?player.id():localOwner;
                GameDao.update(c,"""
                        INSERT INTO daily_challenges(day,difficulty,config_json,seed,start_cell,generator_version)
                        VALUES(?,?,?,?,?,1)
                        """,NEW_YEAR.toString(),challenge.difficulty(),GameDao.JSON.toJson(challenge.config()),
                        challenge.config().seed(),challenge.start());
                board(c,owner,GameMode.CLASSIC,"BEGINNER","WON",1000,BEFORE,null,0,BOARD,0,null);
                board(c,owner,GameMode.CLASSIC,"BEGINNER","WON",2000,AFTER,null,0,BOARD,0,null);
                board(c,owner,GameMode.CLASSIC,"BEGINNER","LOST",4000,AFTER,null,0,BOARD,0,null);
                board(c,owner,GameMode.CUSTOM,null,"WON",3000,AFTER,"PRACTICE",0,BOARD,0,null);
                board(c,owner,GameMode.TRAINING,"BEGINNER","ABANDONED",400,AFTER,"HELP",0,BOARD,0,null);
                board(c,owner,GameMode.NO_GUESS,"BEGINNER","PLAYING",200,AFTER,null,0,BOARD,0,null);
                board(c,owner,GameMode.TIME_ATTACK,"BEGINNER","WON",60000,AFTER,null,90000,BOARD,40,null);
                board(c,owner,GameMode.DAILY,challenge.difficulty(),"WON",8000,AFTER,null,0,challenge.config(),challenge.start(),NEW_YEAR);
                var level=Campaign.route().get(0).level();
                long levelId=number(c,"SELECT id FROM adventure_levels WHERE level_key=? AND active=1",level.id());
                stage(c,owner,levelId,3,8000,8,true);
                stage(c,owner,levelId,3,100,2,false);
            }
        }
        for(var bucket:Bucket.values()) {
            Filter date=new Filter(null,null,null,NEW_YEAR,NEW_YEAR,Eligibility.ALL,bucket);
            var expected=local.statistics().dashboard(signed,date);
            var actual=mysql.dashboard(player.session(),date);
            assertEquals(expected,actual);
            assertEquals(9,actual.totals().games());
            assertEquals(7,actual.modes().stream().map(ModeTotals::mode).distinct().count());
            assertEquals(1,actual.totals().abandoned());
            assertEquals(1,actual.totals().active());
        }
        var mode=new Filter(GameMode.CLASSIC,"BEGINNER",null,null,null,Eligibility.ALL,Bucket.MONTH);
        assertEquals(local.statistics().dashboard(signed,mode),mysql.dashboard(player.session(),mode));
        var daily=new Ranking(GameMode.DAILY,null,NEW_YEAR,tag,0);
        assertEquals(8000,accounts.leaderboard().list(player.session(),daily).page().rows().get(0).millis());
        assertEquals(new Streak(1,1),mysql.dashboard(player.session(),Filter.all()).account().daily());
        assertEquals(3,mysql.stages(player.session()).get(0).stars());
    }

    @Test void rankedTiesUnicodePaginationAndNoGuessProof() throws Exception {
        String search="đội "+tag;
        accounts.update(player.session(),"ĐỘI "+tag+" A","forest");
        var names=new TreeMap<String,Integer>();
        var ownerIds=new ArrayList<Long>();
        try (var c=db()) {
            for (int i=0;i<21;i++) {
                String name=tag+"rank"+i;
                GameDao.update(c,"INSERT INTO users(username,password_hash,role) VALUES(?,?,'PLAYER')",name,"fixture");
                long owner=number(c,"SELECT id FROM users WHERE username=?",name);
                users.add(new UserFixture(name,owner,null));
                ownerIds.add(owner);
                String display="Đội "+tag+" "+i;
                names.put(display,i);
                GameDao.update(c,"INSERT INTO user_profiles(user_id,display_name) VALUES(?,?)",owner,display);
                board(c,owner,GameMode.CLASSIC,"BEGINNER","WON",i==0?1000:1100+i,BEFORE,null,0,BOARD,0,null);
            }
            board(c,player.id(),GameMode.CLASSIC,"BEGINNER","WON",1000,AFTER,null,0,BOARD,0,null);
            var config=Challenges.generate(BOARD,0,100,3000,()->false,n->{});
            assertNotNull(config);
            String good=board(c,player.id(),GameMode.NO_GUESS,"BEGINNER","WON",800,AFTER,null,0,config,0,null);
            String bad=board(c,ownerIds.get(0),GameMode.NO_GUESS,"BEGINNER","WON",50,AFTER,null,0,config,-1,null);
            var proof=accounts.leaderboard().list(player.session(),new Ranking(GameMode.NO_GUESS,"BEGINNER",null,search,0));
            assertEquals(List.of(800L),proof.page().rows().stream().map(Rank::millis).toList());
            assertEquals(1,number(c,"SELECT no_guess_verified FROM game_sessions WHERE id=?",good));
            assertEquals(0,number(c,"SELECT no_guess_verified FROM game_sessions WHERE id=?",bad));
        }
        var first=accounts.leaderboard().list(player.session(),new Ranking(GameMode.CLASSIC,"BEGINNER",null,search,0));
        var next=accounts.leaderboard().list(player.session(),new Ranking(GameMode.CLASSIC,"BEGINNER",null,search,1));
        assertEquals(20,first.page().rows().size());
        assertTrue(first.page().next());
        assertEquals(2,next.page().rows().size());
        assertFalse(next.page().next());
        assertEquals(first.ownPlace(),next.ownPlace());
        assertEquals(List.of(0,0,2),first.page().rows().subList(0,3).stream().map(r->r.place()-first.ownPlace()).toList());
        assertTrue(first.page().rows().get(1).self());
        assertTrue(accounts.leaderboard().list(player.session(),new Ranking(GameMode.CLASSIC,"BEGINNER",null,"doi "+tag,0))
                .page().rows().isEmpty());
        assertThrows(IllegalArgumentException.class,()->accounts.leaderboard().list(player.session(),
                new Ranking(GameMode.CUSTOM,null,null,"",0)));
    }

    @Test void realWinFlowsToDashboardRankAndImmutableReplay() throws Exception {
        var run=win();
        String id=run.header().id();
        assertEquals(1,accounts.statistics().dashboard(player.session(),Filter.all()).totals().wins());
        assertEquals(id,accounts.statistics().records(player.session(),GameMode.CLASSIC,0).rows().get(0).id());
        assertTrue(accounts.leaderboard().list(player.session(),new Ranking(GameMode.CLASSIC,"BEGINNER",null,tag,0))
                .page().rows().get(0).self());
        var actor=admin(accounts,1);
        var service=accounts.admin();
        var before=accounts.profile(player.session());
        assertEquals(run.archive(),service.replay(actor.session(),id).board());
        assertEquals(run.archive(),accounts.games().replay(player.session(),id));
        assertEquals(before,accounts.profile(player.session()));
        var dashboard=service.dashboard(actor.session(),Range.all());
        assertTrue(dashboard.games().wins()>0);
        assertTrue(dashboard.modes().stream().anyMatch(m->m.mode()==GameMode.CLASSIC));
        assertTrue(dashboard.economy().issued()>=before.gold());
        assertEquals(5,dashboard.chapters().size());
        assertEquals(8,service.content().shop(actor.session()).size());
        assertEquals(55,service.content().templates(actor.session(),false).size());
        assertTrue(service.content().templates(actor.session(),true).size()>=13);
        assertEquals(30,service.adventure().catalog(actor.session()).versions().stream().filter(AdventureAdminService.Version::active).count());
        assertEquals(1,service.history(actor.session(),player.id(),0).rows().size());
        assertThrows(AccountService.Rejected.class,()->service.actor(player.session()));
        assertThrows(AccountService.Rejected.class,()->service.dashboard(null,Range.all()));
    }

    @Test void limitedNoGuessProofRemainsPendingUntilARetryCanVerifyIt() throws Exception {
        var config = Challenges.generate(BOARD.withSeed(176), 0, 100, 3000, () -> false, n -> {});
        assertNotNull(config);
        var board = new Board(config);
        board.reveal(0, 0);
        assertEquals(Board.State.PLAYING, board.state());
        var ranking = new Ranking(GameMode.NO_GUESS,"BEGINNER",null,tag,0);
        try (var c = db()) {
            String id = board(c,player.id(),GameMode.NO_GUESS,"BEGINNER","WON",800,AFTER,null,0,config,0,null);
            var cancelled = new StatisticsService(accounts, CLOCK, (b,first,deadline,cancel) ->
                    Challenges.prove(b, first, deadline, () -> true));
            assertThrows(CancellationException.class, () -> cancelled.verifyNoGuess(player.session(),false,null));
            assertNull(text(c,"SELECT no_guess_verified FROM game_sessions WHERE id=?",id));
            var limited = new StatisticsService(accounts, CLOCK, (b,first,deadline,cancel) -> {
                int[] polls = {0};
                var verdict = Challenges.prove(b, first, deadline, () -> {
                    if (++polls[0] == 2) {
                        long until = System.nanoTime() + 450_000_000L;
                        while (System.nanoTime() < until)
                            java.util.concurrent.locks.LockSupport.parkNanos(until - System.nanoTime());
                    }
                    return cancel.getAsBoolean();
                });
                assertTrue(deadline - System.nanoTime() > 1_000_000L);
                assertEquals(Challenges.Verdict.INCONCLUSIVE, verdict);
                return verdict;
            });
            limited.verifyNoGuess(player.session(),false,null);
            assertNull(text(c,"SELECT no_guess_verified FROM game_sessions WHERE id=?",id));
            assertEquals("NO_GUESS_UNVERIFIED",GameDao.detail(c,player.id(),id).reason());
            assertTrue(LeaderboardDao.rank(c,player.id(),ranking,20).page().rows().isEmpty());
            assertEquals(List.of(800L),accounts.leaderboard().list(player.session(),ranking).page().rows().stream()
                    .map(Rank::millis).toList());
            assertEquals(1,number(c,"SELECT no_guess_verified FROM game_sessions WHERE id=?",id));
        }
    }

    @Test void dailyStreakAndDashboardAgreeAcrossModerationAndRestore() throws Exception {
        var preset = new BoardConfig(16,16,40,0,true,false);
        String middle = null;
        try (var c = db()) {
            for (int offset = -2; offset <= 0; offset++) {
                var clock = Clock.offset(CLOCK,Duration.ofDays(offset));
                var challenge = Challenges.daily(clock,preset);
                var day = LocalDate.parse(challenge.day());
                GameDao.update(c,"""
                        INSERT INTO daily_challenges(day,difficulty,config_json,seed,start_cell,generator_version)
                        VALUES(?,?,?,?,?,1) ON DUPLICATE KEY UPDATE day=day
                        """,challenge.day(),challenge.difficulty(),GameDao.JSON.toJson(challenge.config()),
                        challenge.config().seed(),challenge.start());
                days.add(day);
                String id = board(c,player.id(),GameMode.DAILY,challenge.difficulty(),"WON",8000,AFTER,null,0,
                        challenge.config(),challenge.start(),day);
                if (offset == -1) middle = id;
            }
        }
        var actor = admin(accounts,1);
        var service = accounts.admin();
        assertDailyStreak(3,3);
        var before = accounts.profile(player.session());
        service.exclude(actor.session(),middle,tag);
        assertDailyStreak(1,2);
        assertTrue(accounts.leaderboard().list(player.session(),new Ranking(GameMode.DAILY,null,NEW_YEAR.minusDays(1),tag,0))
                .page().rows().isEmpty());
        var decision = service.result(actor.session(),middle).decision();
        service.restore(actor.session(),middle,decision,tag);
        assertDailyStreak(3,3);
        assertEquals(1,accounts.leaderboard().list(player.session(),new Ranking(GameMode.DAILY,null,NEW_YEAR.minusDays(1),tag,0))
                .page().rows().size());
        assertEquals(before,accounts.profile(player.session()));
    }

    private void assertDailyStreak(int streak, int wins) throws SQLException {
        assertEquals(streak,accounts.games().streak(player.session(),CLOCK));
        var metrics = accounts.statistics().dashboard(player.session(),Filter.all()).account();
        assertEquals(new Streak(streak,streak),metrics.daily());
        assertEquals(wins,metrics.dailyWins());
    }

    @Test void terminalWriterUsesSameRankingReasonAsHistoryAndLeaderboard() throws Exception {
        var classic = new Ranking(GameMode.CLASSIC,"BEGINNER",null,tag,0);
        for (String expectation : List.of("LOST","HELP","WON")) {
            var game = new GameRun(GameMode.CLASSIC,"BEGINNER",new Board(BOARD),false,null,0);
            var writer = accounts.games().writer(player.session(),game);
            if (expectation.equals("LOST")) {
                game.execute(GameRun.Command.OPEN,0,0);
                int mine = BitSet.valueOf(Base64.getDecoder().decode(game.board().snapshot().layout())).nextSetBit(0);
                game.execute(GameRun.Command.OPEN,mine / BOARD.cols(),mine % BOARD.cols());
            } else {
                if (expectation.equals("HELP")) {
                    game.execute(GameRun.Command.OPEN,0,0);
                    assertTrue(game.execute(GameRun.Command.HINT,-1,-1));
                }
                solve(game);
            }
            writer.save(game.archive());
            assertResultMatchesHistory(writer, game, expectation.equals("WON") ? null : expectation);
            assertEquals(expectation.equals("WON") ? 1 : 0,
                    accounts.leaderboard().list(player.session(),classic).page().rows().size());
        }
        var preset = new BoardConfig(16,16,40,0,true,false);
        var ranking = new Ranking(GameMode.DAILY,null,NEW_YEAR,tag,0);
        days.add(NEW_YEAR);
        for (String reason : java.util.Arrays.asList(null,"DAILY_PRACTICE")) {
            var opened = accounts.games().daily(player.session(),CLOCK,preset);
            solve(opened.game());
            opened.writer().save(opened.game().archive());
            assertResultMatchesHistory(opened.writer(),opened.game(),reason);
            assertEquals(1,accounts.leaderboard().list(player.session(),ranking).page().rows().size());
        }
    }

    private void assertResultMatchesHistory(GameService.Writer writer, GameRun game, String reason) throws SQLException {
        var detail = accounts.games().detail(player.session(),game.header().id());
        assertEquals(detail,writer.result());
        assertEquals(reason,detail.reason());
        assertEquals(reason==null,detail.eligible());
    }

    @Test void revokeAcrossServicesAndRollbackWhenAuditFails() throws Exception {
        var actor=admin(accounts,1);
        var service=accounts.admin();
        var other=new AccountService(factory,CLOCK);
        var active=other.login(player.name(),password.clone());
        var filter=new UserFilter(tag,AccountState.ALL,null,UserSort.LOGIN,0);
        assertEquals(player.id(),service.users(actor.session(),filter).rows().get(0).id());
        String fail=tag+"-audit-denied";
        String check="it_"+tag;
        try (var c=db();var q=c.createStatement()) {
            q.execute("ALTER TABLE admin_logs ADD CONSTRAINT "+check+" CHECK (reason<>'"+fail+"')");
        }
        try {
            assertThrows(SQLException.class,()->service.setLocked(actor.session(),player.id(),true,fail));
            assertEquals(player.name(),other.profile(active).username());
            try (var c=db()) {
                assertEquals(0,number(c,"SELECT locked FROM users WHERE id=?",player.id()));
                assertEquals(0,number(c,"SELECT count(*) FROM admin_logs WHERE reason=?",fail));
            }
        } finally {
            try (var c=db();var q=c.createStatement()) {q.execute("ALTER TABLE admin_logs DROP CHECK "+check);}
        }
        service.setLocked(actor.session(),player.id(),true,tag);
        assertThrows(AccountService.Rejected.class,()->other.profile(active));
        assertThrows(AccountService.Rejected.class,()->other.shop().overview(active));
        assertThrows(AccountService.Rejected.class,()->accounts.login(player.name(),password.clone()));
        service.setLocked(actor.session(),player.id(),false,tag);
        assertThrows(AccountService.Rejected.class,()->other.statistics().dashboard(active,Filter.all()));
        assertNotNull(other.login(player.name(),password.clone()));
        var audit=service.logs(actor.session(),new AuditFilter(tag,actor.id(),null,Range.all(),0)).rows();
        assertEquals(List.of("USER_UNLOCK","USER_LOCK"),audit.stream().map(Audit::action).toList());
        assertThrows(AccountService.Rejected.class,()->service.setLocked(actor.session(),actor.id(),true,tag));
    }

    @Test void decisionIdAndGameplayTriggerSurviveConcurrentModeration() throws Exception {
        String winner=win().header().id();
        String assisted;
        try(var c=db()) {
            assisted=board(c,player.id(),GameMode.CLASSIC,"BEGINNER","WON",1,AFTER,"HELP",0,BOARD,0,null);
            GameDao.update(c,"UPDATE game_sessions SET rank_exclusion='historical' WHERE id=?",assisted);
        }
        var a=admin(accounts,1);
        var another=new AccountService(factory,CLOCK);
        var b=admin(another,2);
        assertEquals(Set.of("ok","admin.conflict"),new HashSet<>(race(
                ()->outcome(()->accounts.admin().exclude(a.session(),winner,tag)),
                ()->outcome(()->another.admin().exclude(b.session(),winner,tag)))));
        var service=accounts.admin();
        var excluded=service.result(a.session(),winner);
        assertNotNull(excluded.decision());
        assertTrue(accounts.leaderboard().list(player.session(),new Ranking(GameMode.CLASSIC,"BEGINNER",null,tag,0))
                .page().rows().isEmpty());
        service.restore(a.session(),winner,excluded.decision(),tag);
        assertThrows(AccountService.Rejected.class,()->service.restore(a.session(),winner,excluded.decision(),tag));
        assertEquals(1,accounts.leaderboard().list(player.session(),new Ranking(GameMode.CLASSIC,"BEGINNER",null,tag,0))
                .page().rows().size());
        assertEquals("HELP",service.result(a.session(),assisted).gameplayReason());
        try(var c=db()) {
            assertThrows(SQLException.class,()->GameDao.update(c,"UPDATE game_sessions SET rank_exclusion=NULL WHERE id=?",assisted));
            assertThrows(SQLException.class,()->GameDao.update(c,"UPDATE game_sessions SET rank_eligible=1 WHERE id=?",assisted));
            assertThrows(SQLException.class,()->GameDao.update(c,"UPDATE admin_logs SET reason='changed' WHERE id=?",excluded.decision()));
            assertThrows(SQLException.class,()->GameDao.update(c,"DELETE FROM admin_logs WHERE id=?",excluded.decision()));
        }
    }

    @Test void checkedDraftPublishesOnceAndOldArchivesKeepVersion() throws Exception {
        var actor=admin(accounts,1);
        var second=new AccountService(factory,CLOCK);
        admin(second,2);
        var editor=accounts.admin().adventure();
        var games=accounts.games();
        var before=editor.catalog(actor.session()).versions().stream().filter(v->v.slot()==1 && v.active()).findFirst().orElseThrow();
        assertFalse(editor.catalog(actor.session()).versions().stream().anyMatch(v->v.draft() && v.slot()==1));
        var old=games.startAdventure(player.session(),before.level());
        var saved=games.startAdventure(player.session(),before.level());
        var solution=LevelValidator.threeStars(before.level(),100_000,3000,()->false);
        walk(old.game(),solution.path());
        assertTrue(old.writer().save(old.game().archive()).firstWin());
        var input=GameDao.JSON.toJsonTree(before.level()).getAsJsonObject();
        input.addProperty("moves",1);
        AdventureAdminService.Version draft=null;
        try {
            draft=editor.save(actor.session(),before,input.toString(),true,tag);
            assertEquals(LevelValidator.Verdict.INVALID,editor.validate(actor.session(),draft,()->false,n->{}).verdict());
            var invalid=draft(editor,actor);
            assertEquals("admin.levelProof",outcome(()->editor.publish(actor.session(),invalid,tag)));
            var edited=GameDao.JSON.toJsonTree(draft.level()).getAsJsonObject();
            edited.addProperty("moves",before.level().moves());
            edited.addProperty("nameVi","Lối thử "+tag);
            var fixed=editor.save(actor.session(),invalid,edited.toString(),true,tag);
            assertTrue(editor.validate(actor.session(),fixed,()->false,n->{}).publishable());
            var verified=draft(editor,actor);
            edited.addProperty("nameEn","Changed after verification");
            var changed=editor.save(actor.session(),verified,edited.toString(),true,tag);
            assertEquals("admin.conflict",outcome(()->editor.publish(actor.session(),verified,tag)));
            assertEquals("admin.levelProof",outcome(()->editor.publish(actor.session(),changed,tag)));
            assertTrue(editor.validate(actor.session(),changed,()->false,n->{}).publishable());
            var checked=draft(editor,actor);
            List<Campaign.Stage> observedRoute;
            try(var c=db()) { observedRoute=com.minefield.dao.CampaignDao.route(c); }
            var reader=shortWaitService();
            var reading=reader.login(player.name(),password);
            var active=reader.games().startAdventure(reading,before.level());
            walk(active.game(),solution.path());
            MySqlCommitProbe.Operation overlap=()->{
                assertEquals(before.level(),reader.games().replayAdventure(reading,saved.writer().id()).level());
                try { assertEquals(before.level(),reader.games().loadAdventure(reading,saved.writer().id()).game().level()); }
                catch(SQLException busy) { assertEquals(1205,busy.getErrorCode()); }
                try { assertFalse(active.writer().save(active.game().archive()).firstWin()); }
                catch(SQLException busy) { assertEquals(1205,busy.getErrorCode()); }
            };
            var probeOne=new MySqlCommitProbe(this::db,true,false);
            var probeTwo=new MySqlCommitProbe(this::db,true,false);
            probeOne.beforeCommit=overlap;
            probeTwo.beforeCommit=overlap;
            var one=new AccountService(probeOne,CLOCK);
            var two=new AccountService(probeTwo,CLOCK);
            var signedOne=one.login("mf11a3c_audit_1",password);
            var signedTwo=two.login("mf11a3c_audit_2",password);
            var results=race(()->outcome(()->one.admin().adventure().publish(signedOne,checked,tag)),
                    ()->outcome(()->two.admin().adventure().publish(signedTwo,checked,tag)));
            assertNotEquals(probeOne.armed,probeTwo.armed);
            assertFalse(active.writer().save(active.game().archive()).firstWin());
            assertEquals(Set.of("ok","admin.conflict"),new HashSet<>(results));
            try(var c=db()) {
                var observed=com.minefield.dao.CampaignDao.list(c,player.id(),observedRoute).get(0);
                assertEquals(before.level(),observed.stage().level());
                assertEquals(old.game().elapsed(),observed.bestMs());
            }
            var current=games.campaign(player.session());
            assertEquals(checked.level(),current.get(0).stage().level());
            assertEquals(3,current.get(0).stars());
            assertTrue(current.get(1).unlocked());
            assertNull(current.get(0).bestMs());
            var record=accounts.statistics().stages(player.session()).get(0);
            assertTrue(Set.of(old.writer().id(),active.writer().id()).contains(record.starsGame()));
            assertNull(record.timeGame());
            assertEquals(old.game().archive(),accounts.admin().replay(actor.session(),old.writer().id()).adventure());
            assertEquals(before.level(),games.replayAdventure(player.session(),old.writer().id()).level());
            var restored=games.loadAdventure(player.session(),saved.writer().id());
            assertEquals(before.level(),restored.game().level());
            walk(restored.game(),solution.path());
            assertFalse(restored.writer().save(restored.game().archive()).firstWin());
            assertEquals(0,restored.writer().progression().gold());
            var published=games.startAdventure(player.session(),checked.level());
            walk(published.game(),solution.path());
            assertFalse(published.writer().save(published.game().archive()).firstWin());
            var next=accounts.statistics().stages(player.session()).get(0);
            assertEquals(published.writer().id(),next.timeGame());
            assertEquals(published.writer().id(),next.movesGame());
            assertEquals(1,accounts.leaderboard().list(player.session(),new Ranking(GameMode.ADVENTURE,null,null,tag,0))
                    .page().rows().get(0).stages());
        } finally {
            if(draft!=null) {
                try(var c=db()) {
                    c.setAutoCommit(false);
                    try {
                        for(String child:List.of("game_moves","saved_games"))
                            GameDao.update(c,"DELETE t FROM "+child+" t JOIN game_sessions g ON g.id=t.session_id WHERE g.level_id=? AND g.user_id=?",
                                    draft.rowId(),player.id());
                        GameDao.update(c,"DELETE FROM game_sessions WHERE level_id=? AND user_id=?",draft.rowId(),player.id());
                        GameDao.update(c,"DELETE FROM user_level_progress WHERE last_level_id=? AND user_id=?",draft.rowId(),player.id());
                        GameDao.update(c,"DELETE FROM adventure_levels WHERE id=? AND level_key=?",draft.rowId(),before.level().id());
                        GameDao.update(c,"UPDATE adventure_levels SET active=1 WHERE id=?",before.rowId());
                        c.commit();
                    } catch(SQLException failure) {c.rollback();throw failure;}
                }
            }
        }
    }

    @Test void priceChangesAndDelistingSerializeWithRealPurchaseAndUsage() throws Exception {
        for(int i=0;i<6;i++) win();
        var actor=admin(accounts,1);
        var service=accounts.admin();
        var shop=accounts.shop();
        var catalog=service.content();
        var source=shopItem(catalog,actor,"heal");
        var original=source.edit();
        var changed=new ContentAdminService.ShopEdit("Bình máu "+tag,"MySQL potion","Phục hồi","Heals",original.price()+5,true);
        var oldOrder=new Purchase(UUID.randomUUID(),"heal",1,original.price());
        var buying=shortWaitService();
        var signed=buying.login(player.name(),password);
        var fault=new MySqlCommitProbe(this::db,true,false);
        var editing=new AccountService(fault,CLOCK);
        var editor=editing.login("mf11a3c_audit_1",password);
        fault.beforeCommit=()->assertEquals(1205,assertThrows(SQLException.class,()->buying.shop().buy(signed,new Purchase(UUID.randomUUID(),"heal",1,original.price()))).getErrorCode());
        try {
            var race=race(()->outcome(()->editing.admin().content().editShop(editor,source,changed,tag)),
                    ()->outcome(()->shop.buy(player.session(),oldOrder)));
            assertEquals("ok",race.get(0));
            assertTrue(Set.of("ok","shop.changed").contains(race.get(1)));
            assertEquals("shop.changed",outcome(()->shop.buy(player.session(),new Purchase(UUID.randomUUID(),"heal",1,original.price()))));
            var accepted=new Purchase(UUID.randomUUID(),"heal",1,changed.price());
            shop.buy(player.session(),accepted);
            var retired=new ContentAdminService.ShopEdit(changed.nameVi(),changed.nameEn(),changed.descriptionVi(),
                    changed.descriptionEn(),changed.price(),false);
            var quoted=shopItem(catalog,actor,"heal");
            var lastOrder=new Purchase(UUID.randomUUID(),"heal",1,changed.price());
            var delisting=race(()->outcome(()->catalog.editShop(actor.session(),quoted,retired,tag)),
                    ()->outcome(()->shop.buy(player.session(),lastOrder)));
            assertEquals("ok",delisting.get(0));
            assertTrue(Set.of("ok","shop.unavailable").contains(delisting.get(1)));
            assertEquals("shop.unavailable",outcome(()->shop.buy(player.session(),new Purchase(UUID.randomUUID(),"heal",1,changed.price()))));
            var trial=new AdventureLevel(1,"admin-it-use",1,1,"Thử","Fixture",2,3,List.of("S*X","T.."),3,1,0,60,1,
                    Map.of(AdventureLevel.Goal.EXIT,1),Map.of(),Map.of(),5,"fixture","test");
            String id=UUID.randomUUID().toString();
            accounts.transaction(player.session(),true,(c,owner)->{
                AdventureDao.write(c,owner,id,new AdventureEngine(trial).archive(),0,0);
                return null;
            });
            var run=accounts.games().loadAdventure(player.session(),id);
            assertTrue(run.game().act(AdventureEngine.Action.MOVE,AdventureLevel.Direction.EAST,5));
            run.writer().save(run.game().archive());
            var use=run.writer().itemRequest(AdventureEngine.Item.HEAL,UUID.randomUUID(),-1);
            var used=run.writer().useItem(use,run.game().archive(),10);
            assertEquals(3,used.game().hp());
            var orders=service.data().history(actor.session(),new HistoryFilter(History.TRANSACTIONS,tag,"PURCHASE","heal",null,null,true,0)).rows();
            assertTrue(orders.stream().anyMatch(row->row.id().equals(accepted.id().toString()) && row.unitPrice()==changed.price()));
            if("ok".equals(race.get(1)))
                assertTrue(orders.stream().anyMatch(row->row.id().equals(oldOrder.id().toString()) && row.unitPrice()==original.price()));
            var usage=service.data().history(actor.session(),new HistoryFilter(History.USAGE,tag,null,"heal",null,null,false,0)).rows();
            assertEquals(id,usage.get(0).session());
        } finally {
            try(var c=db()) {
                c.setAutoCommit(false);
                try {
                    // Giá/tên gốc có metadata NULL, dùng SQL fixture để trả đúng seed.
                    GameDao.update(c,"UPDATE items SET name_vi=?,name_en=?,description_vi=?,description_en=? WHERE code='heal'",
                            original.nameVi(),original.nameEn(),original.descriptionVi(),original.descriptionEn());
                    GameDao.update(c,"UPDATE shop_items SET price=?,active=? WHERE item_code='heal'",original.price(),original.active());
                    c.commit();
                } catch(SQLException e) {c.rollback();throw e;}
            }
        }
    }

    @Test void itemEffectEditsKeepOldArchivesAndRetriesWhileNewUsesTakeTheNewRevision() throws Exception {
        var actor=admin(accounts,1);
        var catalog=accounts.admin().content();
        var playerSession=player.session();
        var firstHeal=shopItem(catalog,actor,"heal");
        var firstTime=shopItem(catalog,actor,"extra-time");
        var originals=new LinkedHashMap<ContentAdminService.ShopEntry,String>();
        try (var c=db()) {
            for (var item:List.of(firstHeal,firstTime))
                originals.put(item,text(c,"SELECT effect_json FROM items WHERE code=?",item.code()));
            GameDao.update(c,"UPDATE user_profiles SET gold=2000 WHERE user_id=?",player.id());
        }
        for (var item:originals.keySet())
            accounts.shop().buy(playerSession,new Purchase(UUID.randomUUID(),item.code(),2,item.edit().price()));
        try {
            var oldRun=effectTrial();
            var oldHeal=oldRun.writer().itemRequest(AdventureEngine.Item.HEAL,UUID.randomUUID(),-1);
            var originalArchive=oldRun.game().archive();
            var healed=oldRun.writer().useItem(oldHeal,originalArchive,10);
            assertEquals(2,healed.game().hp());
            var oldTime=oldRun.writer().itemRequest(AdventureEngine.Item.EXTRA_TIME,UUID.randomUUID(),-1);
            var old=oldRun.writer().useItem(oldTime,healed.game().archive(),12).game();
            assertEquals(40_000,old.timeLimitMillis());
            assertEquals(3,old.archive().format());

            assertThrows(AccountService.Rejected.class,()->catalog.editShop(playerSession,firstHeal,effectEdit(firstHeal,2),tag));
            assertThrows(AccountService.Rejected.class,()->catalog.editShop(actor.session(),firstHeal,effectEdit(firstHeal,0),tag));
            catalog.editShop(actor.session(),firstHeal,effectEdit(firstHeal,2),tag);
            catalog.editShop(actor.session(),firstTime,effectEdit(firstTime,50),tag);
            assertEquals(firstHeal.effectRevision()+1,shopItem(catalog,actor,"heal").effectRevision());
            assertThrows(AccountService.Rejected.class,()->catalog.editShop(actor.session(),firstHeal,effectEdit(firstHeal,3),tag));
            assertEquals(old.archive(),accounts.games().loadAdventure(playerSession,oldRun.writer().id()).game().archive());
            assertEquals(old.archive(),accounts.games().replayAdventure(playerSession,oldRun.writer().id()));
            var retried=oldRun.writer().useItem(oldHeal,originalArchive,99);
            assertEquals(old.archive(),retried.game().archive());
            assertEquals(1,retried.owned());

            var next=effectTrial();
            var newHeal=next.writer().itemRequest(AdventureEngine.Item.HEAL,UUID.randomUUID(),-1);
            var fresh=next.writer().useItem(newHeal,next.game().archive(),10).game();
            assertEquals(3,fresh.hp());
            var newTime=next.writer().itemRequest(AdventureEngine.Item.EXTRA_TIME,UUID.randomUUID(),-1);
            var extended=next.writer().useItem(newTime,fresh.archive(),12).game();
            assertEquals(60_000,extended.timeLimitMillis());
            assertEquals(4,extended.archive().format());
            assertEquals(extended.archive(),accounts.games().replayAdventure(playerSession,next.writer().id()));
            assertEquals(extended.archive(),accounts.games().loadAdventure(playerSession,next.writer().id()).game().archive());
            try (var c=db()) {
                var receipt=com.minefield.dao.EconomyDao.itemUsage(c,player.id(),next.writer().id(),newTime.eventId());
                assertEquals(new AdventureEngine.ItemEffect(firstTime.effectRevision()+1,50),receipt.turn().itemUse().effect());
                assertEquals(4,number(c,"SELECT COUNT(*) FROM item_usage_logs WHERE user_id=?",player.id()));
            }
        } finally {
            try (var c=db()) {
                for (var original:originals.entrySet()) {
                    var item=original.getKey(); var edit=item.edit();
                    GameDao.update(c,"UPDATE items SET name_vi=?,name_en=?,description_vi=?,description_en=?,effect_json=? WHERE code=?",
                            edit.nameVi(),edit.nameEn(),edit.descriptionVi(),edit.descriptionEn(),original.getValue(),item.code());
                }
            }
        }
    }

    private GameService.AdventureOpened effectTrial() throws Exception {
        String id=UUID.randomUUID().toString();
        var level=new AdventureLevel(1,"effect-trial",1,1,"Thử","Fixture",2,3,List.of("S*X","..."),3,2,0,10,1,
                Map.of(AdventureLevel.Goal.EXIT,1),Map.of(),Map.of(),0,"practice","test");
        try (var c=db()) {
            AdventureDao.write(c,player.id(),id,new AdventureEngine(level).archive(),0,0);
        }
        var run=accounts.games().loadAdventure(player.session(),id);
        assertTrue(run.game().act(AdventureEngine.Action.MOVE,AdventureLevel.Direction.EAST,5));
        run.writer().save(run.game().archive());
        return run;
    }

    private static ContentAdminService.ShopEdit effectEdit(ContentAdminService.ShopEntry item,int amount) {
        return new ContentAdminService.ShopEdit("Vật phẩm","Item","Mô tả","Description",item.edit().price(),item.edit().active(),amount);
    }

    @Test void standaloneLevelsHaveTheirOwnPublicationAndDoNotChangeCampaignProgress() throws Exception {
        var actor=admin(accounts,1);
        var content=accounts.admin().adventure();
        var games=accounts.games();
        var user=player.session();
        var official=content.catalog(actor.session()).versions().stream().filter(v->v.slot()==1 && v.active()).findFirst().orElseThrow();
        var officialRun=games.startAdventure(user,official.level());
        var officialSave=games.startAdventure(user,official.level());
        var firstProof=LevelValidator.threeStars(official.level(),100_000,3000,()->false);
        for (var move:firstProof.path()) assertTrue(officialRun.game().act(AdventureEngine.Action.MOVE,move,officialRun.game().elapsed()+1000));
        assertEquals(3,officialRun.writer().save(officialRun.game().archive()).stars());
        var campaignBefore=games.campaign(user);
        var playerBefore=accounts.profile(user);
        String key=tag+"-level", copyKey=tag+"-copy";
        var json=GameDao.JSON.toJsonTree(official.level()).getAsJsonObject();
        json.addProperty("id",key);
        json.addProperty("nameEn","MySQL standalone");
        try {
            assertThrows(AccountService.Rejected.class,()->content.create(user,json.toString(),false,tag));
            assertThrows(AccountService.Rejected.class,()->content.copy(actor.session(),official,official.level().id(),1,tag));
            assertThrows(AccountService.Rejected.class,()->content.setActive(actor.session(),official,false,tag));
            var draft=content.create(actor.session(),json.toString(),false,tag);
            var copy=content.copy(actor.session(),official,copyKey,2,tag);
            assertTrue(copy.independent());
            assertEquals(official.level().tiles(),copy.level().tiles());
            assertEquals(2,copy.level().world());
            assertFalse(games.independentAdventure(user).contains(draft.level()));
            assertThrows(AccountService.Rejected.class,()->content.publish(actor.session(),draft,tag));
            assertTrue(content.validate(actor.session(),draft,()->false,phase->{}).publishable());
            content.publish(actor.session(),standaloneVersion(content,actor,key,1),tag);
            assertTrue(content.validate(actor.session(),copy,()->false,phase->{}).publishable());
            content.publish(actor.session(),standaloneVersion(content,actor,copyKey,1),tag);
            var active=standaloneVersion(content,actor,key,1);
            var trial=games.startIndependentAdventure(user,active.level());
            assertFalse(trial.writer().campaign());
            assertTrue(trial.game().act(AdventureEngine.Action.MOVE,firstProof.path().get(0),1000));
            trial.writer().save(trial.game().archive());

            var fault=new MySqlCommitProbe(this::db,false,false);
            fault.armed=false;
            var other=new AccountService(fault,CLOCK);
            var otherSession=other.login("mf11a3c_audit_1",password);
            fault.armed=true;
            assertThrows(SQLException.class,()->other.admin().adventure().setActive(otherSession,active,false,tag));
            assertTrue(standaloneVersion(content,actor,key,1).active());
            try (var c=db()) {
                assertEquals(0,number(c,"SELECT COUNT(*) FROM admin_logs WHERE target=? AND action='LEVEL_DISABLE'","LEVEL:"+key));
            }

            content.setActive(actor.session(),active,false,tag);
            assertThrows(AccountService.Rejected.class,()->games.startIndependentAdventure(user,active.level()));
            assertTrue(games.independentAdventure(user).stream().noneMatch(l->l.id().equals(key)));
            assertTrue(games.independentAdventure(user).stream().anyMatch(l->l.id().equals(copyKey)));
            assertEquals(trial.game().archive(),games.loadAdventure(user,trial.writer().id()).game().archive());
            assertEquals(trial.game().archive(),games.replayAdventure(user,trial.writer().id()));
            content.setActive(actor.session(),standaloneVersion(content,actor,key,1),true,tag);
            var latest=standaloneVersion(content,actor,key,1);
            json.addProperty("nameEn","MySQL standalone version two");
            var edited=content.save(actor.session(),latest,json.toString(),false,tag);
            assertTrue(content.validate(actor.session(),edited,()->false,phase->{}).publishable());
            var verified=standaloneVersion(content,actor,key,2);
            fault.armed=true;
            assertThrows(SQLException.class,()->other.admin().adventure().publish(otherSession,verified,tag));
            assertTrue(standaloneVersion(content,actor,key,1).active());
            assertTrue(standaloneVersion(content,actor,key,2).draft());
            content.publish(actor.session(),verified,tag);
            assertThrows(AccountService.Rejected.class,()->content.setActive(actor.session(),standaloneVersion(content,actor,key,1),true,tag));
            var next=games.startIndependentAdventure(user,standaloneVersion(content,actor,key,2).level());
            for (var move:firstProof.path()) assertTrue(next.game().act(AdventureEngine.Action.MOVE,move,next.game().elapsed()+1000));
            assertNull(next.writer().save(next.game().archive()));
            assertEquals("ADVENTURE_TRIAL",games.detail(user,next.writer().id()).reason());
            assertEquals(1,games.replayAdventure(user,trial.writer().id()).level().version());
            assertEquals(2,games.replayAdventure(user,next.writer().id()).level().version());
            assertEquals(30,campaignBefore.size());
            assertTrue(campaignBefore.get(1).unlocked());
            assertEquals(campaignBefore,games.campaign(user));
            assertEquals(officialSave.game().archive(),games.loadAdventure(user,officialSave.writer().id()).game().archive());
            assertEquals(playerBefore,accounts.profile(user));
            try (var c=db()) {
                assertEquals(1,number(c,"SELECT COUNT(*) FROM admin_logs WHERE target=? AND action='LEVEL_DISABLE'","LEVEL:"+key));
                assertEquals(1,number(c,"SELECT COUNT(*) FROM admin_logs WHERE target=? AND action='LEVEL_COPY'","LEVEL:"+copyKey));
            }
        } finally {
            try (var c=db()) {
                GameDao.update(c,"DELETE FROM adventure_levels WHERE position>6 AND level_key IN (?,?)",key,copyKey);
            }
        }
    }

    private AdventureAdminService.Version standaloneVersion(AdventureAdminService service,AdminFixture actor,String id,int version)
            throws SQLException {
        return service.catalog(actor.session()).versions().stream()
                .filter(v->v.level().id().equals(id) && v.level().version()==version).findFirst().orElseThrow();
    }

    @Test void earnedAchievementAndAssignedMissionRetainRewardDuringAdminChanges() throws Exception {
        var actor=admin(accounts,1);
        var admin=accounts.admin();
        var catalog=admin.content();
        var progression=accounts.progression();
        var mission=progression.overview(player.session()).missions().stream()
                .filter(m->m.code().equals("day-logic")).findFirst().orElseThrow();
        win();
        var achievement=progression.overview(player.session()).achievements().stream()
                .filter(a->a.code().equals("wins-1")).findFirst().orElseThrow();
        assertNotNull(achievement.unlockedAt());
        var certified=new GameRun(GameMode.NO_GUESS,"BEGINNER",new Board(BOARD),false,null,0);
        solve(certified);
        accounts.games().writer(player.session(),certified).save(certified.archive());
        assertEquals("COMPLETE",progression.missionHistory(player.session(),0).rows().stream()
                .filter(m->m.event().equals(mission.event())).findFirst().orElseThrow().state());
        for(boolean missions:new boolean[]{false,true}) {
            String code=missions?mission.code():achievement.code();
            var original=template(catalog,actor,missions,code);
            String table=missions?"missions":"achievements";
            String ruleJson;
            try(var c=db()){ruleJson=text(c,"SELECT rule_json FROM "+table+" WHERE code=?",code);}
            var r=original.edit().rule();
            var changed=new ContentAdminService.TemplateEdit("Mốc "+tag,new ProgressionDao.Rule(r.metric(),r.target(),
                    r.group(),r.nameEn(),r.description(),r.descriptionEn(),r.gold()+17,r.xp()+19),false);
            try {
                var probe=new MySqlCommitProbe(this::db,true,false);
                var editing=new AccountService(probe,CLOCK);
                var editingSession=editing.login("mf11a3c_audit_1",password);
                var claiming=shortWaitService();
                var signed=claiming.login(player.name(),password);
                Callable<Long> claim=()->missions ? claiming.progression().claimMission(signed,code,mission.start()).gold()
                        : claiming.progression().claimAchievement(signed,code).gold();
                var granted=new java.util.concurrent.atomic.AtomicReference<Long>();
                probe.beforeCommit=()->{
                    try { granted.set(claim.call()); }
                    catch (SQLException busy) { assertEquals(1205,busy.getErrorCode()); }
                };
                editing.admin().content().editTemplate(editingSession,original,changed,tag);
                if (granted.get()==null) granted.set(claim.call());
                assertEquals(missions?mission.rule().gold():achievement.rule().gold(),granted.get().longValue());
                assertThrows(AccountService.Rejected.class,()->{
                    if(missions)progression.claimMission(player.session(),code,mission.start());
                    else progression.claimAchievement(player.session(),code);
                });
                var claims=admin.data().history(actor.session(),new HistoryFilter(History.REWARDS,tag,
                        missions?"MISSION":"ACHIEVEMENT",code,null,null,false,0)).rows();
                assertEquals(1,claims.size());
                assertEquals(granted.get(),claims.get(0).gold());
            } finally {
                // Hoàn nguyên cả nội dung văn bản gốc của rule_json, kể cả thứ tự khóa JSON.
                try(var c=db()) {
                    if(missions)GameDao.update(c,"UPDATE missions SET name=?,rule_json=?,active=? WHERE code=?",
                            original.edit().name(),ruleJson,original.edit().active(),code);
                    else GameDao.update(c,"UPDATE achievements SET name=?,description=?,rule_json=?,active=? WHERE code=?",
                            original.edit().name(),r.description(),ruleJson,original.edit().active(),code);
                }
            }
        }
    }

    @Test void realDeadlockDiscardsVictimsEarlierWrite() throws Exception {
        var other=player(accounts,tag+"dl");
        var bothLocked=new CyclicBarrier(2);
        var codes=race(()->crossLock(player,other,bothLocked),()->crossLock(other,player,bothLocked));
        assertEquals(Set.of(0,1213),new HashSet<>(codes));
        try (var c=db()) {
            assertEquals(codes.get(0)==0?7:0,number(c,"SELECT xp FROM user_profiles WHERE user_id=?",player.id()));
            assertEquals(codes.get(1)==0?7:0,number(c,"SELECT xp FROM user_profiles WHERE user_id=?",other.id()));
        }
    }

    private int crossLock(UserFixture first,UserFixture second,CyclicBarrier bothLocked) throws SQLException {
        try {
            accounts.transaction(first.session(),true,(c,owner)->{
                GameDao.update(c,"UPDATE user_profiles SET xp=xp+7 WHERE user_id=?",owner);
                try { bothLocked.await(5,TimeUnit.SECONDS); }
                catch (Exception barrier) { throw new AssertionError(barrier); }
                try (var q=GameDao.query(c,"SELECT id FROM users WHERE id=? FOR UPDATE",second.id());
                     var row=q.executeQuery()) { assertTrue(row.next()); }
                return null;
            });
            return 0;
        } catch (SQLException victim) {
            assertEquals("40001",victim.getSQLState());
            return victim.getErrorCode();
        }
    }

    @Test void lockWaitRollsBackEarlierUpdateAndReleasesOwner() throws Exception {
        var other=player(accounts,tag+"to");
        try (var holder=db()) {
            holder.setAutoCommit(false);
            GameDao.update(holder,"UPDATE user_profiles SET xp=xp+1 WHERE user_id=?",other.id());
            SQLException timeout=assertThrows(SQLException.class,()->accounts.transaction(player.session(),true,(c,owner)->{
                GameDao.update(c,"SET SESSION innodb_lock_wait_timeout=1");
                GameDao.update(c,"UPDATE user_profiles SET gold=gold+9 WHERE user_id=?",owner);
                GameDao.update(c,"UPDATE user_profiles SET xp=xp+1 WHERE user_id=?",other.id());
                return null;
            }));
            assertEquals(1205,timeout.getErrorCode());
            assertEquals("40001",timeout.getSQLState()); // Connector/J 9.7 ánh xạ cả 1205 và 1213.
            holder.rollback();
        }
        assertEquals(0,accounts.shop().balance(player.session()));
        accounts.update(player.session(),"released","ice");
        assertEquals("released",accounts.profile(player.session()).displayName());
    }

    @Test void preCommitConnectionCloseRollsBackWorkAndLeavesNoSuccess() throws Exception {
        var broken=new java.util.concurrent.atomic.AtomicReference<Connection>();
        var failure=assertThrows(SQLException.class,()->accounts.transaction(player.session(),true,(c,owner)->{
            broken.set(c);
            GameDao.update(c,"UPDATE user_profiles SET gold=gold+17 WHERE user_id=?",owner);
            c.close();
            return number(c,"SELECT gold FROM user_profiles WHERE user_id=?",owner);
        }));
        assertNotEquals("08007",failure.getSQLState());
        assertTrue(broken.get().isClosed());
        assertEquals(0,accounts.shop().balance(player.session()));
    }

    @Test void reportSnapshotSurvivesWriterCommitBetweenQueries() throws Exception {
        accounts.transaction(player.session(),false,(c,owner)->{
            assertTrue(c.isReadOnly());
            assertEquals(Connection.TRANSACTION_REPEATABLE_READ,c.getTransactionIsolation());
            assertEquals(0,number(c,"SELECT xp FROM user_profiles WHERE user_id=?",owner));
            try (var writer=db()) {
                assertEquals(1,GameDao.update(writer,"UPDATE user_profiles SET xp=xp+23 WHERE user_id=?",owner));
            }
            assertEquals(0,number(c,"SELECT xp FROM user_profiles WHERE user_id=?",owner));
            return null;
        });
        assertEquals(23,accounts.profile(player.session()).xp());
    }

    @Test void unacknowledgedTerminalSaveRestoresWriterAndRewardsOnce() throws Exception {
        var fault=new MySqlCommitProbe(this::db,true,false);
        var service=new AccountService(fault,CLOCK);
        var signed=service.login(player.name(),password);
        var board=new GameRun(GameMode.CLASSIC,"BEGINNER",new Board(BOARD),false,null,0);
        var writer=service.games().writer(signed,board);
        solve(board);
        var archive=board.archive();
        var result=writer.save(archive);
        assertNotNull(result);
        assertTrue(result.gold()>0 && result.xp()>0);
        assertEquals(archive,service.games().replay(signed,board.header().id()));
        var balances=accounts.profile(player.session());
        assertNull(writer.save(archive));
        assertEquals(result.gold(),balances.gold());
        assertEquals(result.xp(),balances.xp());
        assertEquals(balances,accounts.profile(player.session()));
    }

    private AccountService shortWaitService() {
        return new AccountService(()->{
            var c=db();
            try { GameDao.update(c,"SET SESSION innodb_lock_wait_timeout=1"); return c; }
            catch(SQLException failure) { c.close(); throw failure; }
        },CLOCK);
    }

    @Test void moderationAndRevocationMeetAnUncommittedGameResult() throws Exception {
        var fault=new MySqlCommitProbe(this::db,true,false);
        var playing=new AccountService(fault,CLOCK);
        var session=playing.login(player.name(),password);
        var adminService=shortWaitService();
        var admin=admin(adminService,1);
        var run=new GameRun(GameMode.CLASSIC,"BEGINNER",new Board(BOARD),false,null,0);
        var writer=playing.games().writer(session,run);
        solve(run);
        var profileReader=adminService.login(player.name(),password);
        fault.beforeCommit=()->{
            assertEquals(1205,assertThrows(SQLException.class,()->adminService.profileSnapshot(profileReader)).getErrorCode());
            assertEquals(1205,assertThrows(SQLException.class,()->adminService.admin()
                    .setLocked(admin.session(),player.id(),true,tag)).getErrorCode());
            assertEquals(1205,assertThrows(SQLException.class,()->adminService.admin()
                    .exclude(admin.session(),run.header().id(),tag)).getErrorCode());
            assertEquals(0,accounts.profile(player.session()).xp());
        };
        var result=writer.save(run.archive());
        var snapshot=adminService.profileSnapshot(profileReader);
        assertEquals(result.xp(),snapshot.progress().level().xp());
        assertEquals(result.gold(),snapshot.profile().gold());
        assertEquals(result.xp(),accounts.profile(player.session()).xp());
        adminService.admin().exclude(admin.session(),run.header().id(),tag);
        adminService.admin().setLocked(admin.session(),player.id(),true,tag);
        adminService.admin().setLocked(admin.session(),player.id(),false,tag);
        assertThrows(AccountService.Rejected.class,()->playing.shop().buy(session,
                new Purchase(UUID.randomUUID(),"heal",1,100)));
        var fresh=accounts.login(player.name(),password);
        assertEquals(result.xp(),accounts.profile(fresh).xp());
        assertEquals(run.archive(),accounts.games().replay(fresh,run.header().id()));
    }

    @Test void staleChapterEditorCannotOverwriteNewerText() throws Exception {
        var first=admin(accounts,1);
        var second=admin(accounts,2);
        var service=accounts.admin().adventure();
        var initial=service.catalog(first.session()).chapters().get(0);
        var updated=new Campaign.Chapter(initial.id(),"Chương thử","Chapter",tag,"Forest");
        var stale=new Campaign.Chapter(initial.id(),"Chương cũ",tag,"Original description","Forest");
        try {
            service.chapter(first.session(),initial,updated,tag);
            assertEquals("admin.conflict",outcome(()->service.chapter(second.session(),initial,stale,tag)));
            assertEquals(updated,service.catalog(second.session()).chapters().get(0));
        } finally {
            try(var c=db()) { com.minefield.dao.AdventureAdminDao.editChapter(c,initial); }
        }
    }

    @Test void registrationAndRewardUseDurableReceipts() throws Exception {
        var fault=new MySqlCommitProbe(this::db,true,false);
        var recovering=new AccountService(fault,CLOCK);
        var registered=player(recovering,tag+"reg");
        assertFalse(fault.armed);
        assertEquals(registered.name(),recovering.profile(registered.session()).username());
        win();
        var session=recovering.login(player.name(),password);
        fault.armed=true;
        var reward=recovering.progression().claimAchievement(session,"wins-1");
        assertFalse(fault.armed);
        assertThrows(AccountService.Rejected.class,()->recovering.progression().claimAchievement(session,"wins-1"));
        try(var c=db()) {
            assertEquals(reward.gold(),number(c,"SELECT gold FROM reward_claims WHERE user_id=? AND event_key='achievement:wins-1'",player.id()));
        }
    }

    @Test void disconnectedPurchaseKeepsIdentityAcrossReconnect() throws Exception {
        for(int i=0;i<4;i++) win();
        var order=new Purchase(UUID.randomUUID(),"heal",1,100);
        var fault=new MySqlCommitProbe(this::db,true,true);
        var original=new AccountService(fault,CLOCK);
        var session=original.login(player.name(),password);
        long initial=accounts.shop().balance(player.session());
        var unknown=assertThrows(AccountService.CommitUnknown.class,()->original.shop().buy(session,order));
        assertEquals(order.id().toString(),unknown.reference());
        var restarted=new AccountService(factory,CLOCK);
        var fresh=restarted.login(player.name(),password);
        assertEquals(initial-100,restarted.shop().buy(fresh,order).gold());
        try(var c=db()) {
            assertEquals(1,number(c,"SELECT quantity FROM user_inventory WHERE user_id=? AND item_code='heal'",player.id()));
        }
    }

    @Test void csvCanBeReconciledByAuditIdAfterRecoveryWasOffline() throws Exception {
        var fault=new MySqlCommitProbe(this::db,true,true);
        var service=new AccountService(fault,CLOCK);
        var actor=admin(service,1);
        var csv=temp.resolve("pending.csv");
        var ranking=new Ranking(GameMode.CLASSIC,"BEGINNER",null,tag,0);
        var unknown=assertThrows(AccountService.CommitUnknown.class,()->service.admin().csv().export(
                actor.session(),AdminCsvService.Report.LEADERBOARD,ranking,0,true,csv));
        assertTrue(Files.readString(csv).contains("display_name"));
        assertTrue(unknown.reference().startsWith("audit:"));
        try(var c=db()) {
            assertEquals(1,number(c,"SELECT COUNT(*) FROM admin_logs WHERE id=? AND admin_id=? AND action='CSV_EXPORT'",
                    Long.parseLong(unknown.reference().substring(6)),actor.id()));
        }
    }

    @Test void missingAuditAfterOwnerLockRemovesUncommittedCsv() throws Exception {
        var fault=new MySqlCommitProbe(this::db,false,false);
        var service=new AccountService(fault,CLOCK);
        var actor=admin(service,1);
        var csv=temp.resolve("missing.csv");
        var filter=new Ranking(GameMode.CLASSIC,"BEGINNER",null,tag,0);
        var failure=assertThrows(java.sql.SQLTransactionRollbackException.class,()->service.admin().csv().export(
                actor.session(),AdminCsvService.Report.LEADERBOARD,filter,0,true,csv));
        assertEquals("40000",failure.getSQLState());
        assertFalse(Files.exists(csv));
    }

    @Test void socketTimeoutBeforeCommitUndoesEarlierUpdates() throws Exception {
        var other=player(accounts,tag+"net");
        try(var held=db()) {
            held.setAutoCommit(false);
            GameDao.update(held,"UPDATE user_profiles SET xp=xp+1 WHERE user_id=?",other.id());
            var failed=assertThrows(SQLException.class,()->accounts.transaction(player.session(),true,(c,owner)->{
                GameDao.update(c,"UPDATE user_profiles SET gold=gold+13 WHERE user_id=?",owner);
                c.setNetworkTimeout(Runnable::run,350);
                GameDao.update(c,"UPDATE user_profiles SET xp=xp+1 WHERE user_id=?",other.id());
                return null;
            }));
            assertTrue(failed.getSQLState().startsWith("08"));
            assertNotEquals("08007",failed.getSQLState());
            held.rollback();
        }
        accounts.update(player.session(),"lock released","ice");
        assertEquals(0,accounts.profile(player.session()).gold());
        assertEquals(0,accounts.profile(other.session()).xp());
    }

    @Test void confirmedCommitSurvivesPhysicalCloseError() throws Exception {
        AccountService.MySqlConnections closable=()->{
            var c=db();
            boolean[] committed={false};
            return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class},(proxy,method,args)->{
                try {
                    Object value=method.invoke(c,args);
                    if(method.getName().equals("commit")) committed[0]=true;
                    if(method.getName().equals("close") && committed[0]) throw new SQLException("Fixture close","08006");
                    return value;
                } catch(java.lang.reflect.InvocationTargetException failure) { throw failure.getCause(); }
            });
        };
        var service=new AccountService(closable,CLOCK);
        var signed=service.login(player.name(),password);
        service.update(signed,"saved","ice");
        assertEquals("saved",accounts.profile(player.session()).displayName());
    }

    @Test void lostCommitReplyKeepsAuditedCsv() throws Exception {
        var fault=new MySqlCommitProbe(this::db,true,false);
        var service=new AccountService(fault,CLOCK);
        var actor=admin(service,1);
        var filter=new Ranking(GameMode.CLASSIC,"BEGINNER",null,tag,0);
        var csv=temp.resolve("ack.csv");
        assertEquals(0,service.admin().csv().export(actor.session(),AdminCsvService.Report.LEADERBOARD,filter,0,true,csv));
        assertFalse(fault.armed);
        assertTrue(Files.readString(csv).contains("display_name"));
    }

    @Test void purchaseReconcilesAckLossAndRejectsDifferentPayload() throws Exception {
        for (int i=0;i<4;i++) win();
        var fault=new MySqlCommitProbe(this::db,true,false);
        var service=new AccountService(fault,CLOCK);
        var session=service.login(player.name(),password);
        var shop=service.shop();
        var item=shop.overview(session).items().stream().filter(i->i.code().equals("heal")).findFirst().orElseThrow();
        var order=new Purchase(UUID.randomUUID(),item.code(),1,item.price());
        long before=shop.balance(session);
        assertEquals(before-item.price(),shop.buy(session,order).gold());
        assertFalse(fault.armed);
        assertEquals(before-item.price(),accounts.shop().buy(player.session(),order).gold());
        assertThrows(AccountService.Rejected.class,()->shop.buy(session,new Purchase(order.id(),item.code(),2,item.price())));
        try(var c=db()) {
            assertEquals(1,number(c,"SELECT COUNT(*) FROM transactions WHERE user_id=? AND id=?",player.id(),order.id().toString()));
            assertEquals(1,number(c,"SELECT quantity FROM user_inventory WHERE user_id=? AND item_code=?",player.id(),item.code()));
        }
    }

    @Test void unavailableRecoveryDistinguishesUnknownFromRollback() throws Exception {
        for(boolean committed:List.of(false,true)) {
            var fault=new MySqlCommitProbe(this::db,committed,true);
            var service=new AccountService(fault,CLOCK);
            var session=service.login(player.name(),password);
            var failure=assertThrows(SQLException.class,()->service.motion(session,AccountService.Motion.REDUCED));
            assertEquals("08007",failure.getSQLState());
            assertEquals(committed?AccountService.Motion.REDUCED:AccountService.Motion.FULL,accounts.motion(player.session()));
            assertFalse(fault.armed);
        }
    }

    @Test void csvRankingAndHistoryAreAuditedAndDoNotOverwrite() throws Exception {
        var actor=admin(accounts,1);
        var service=accounts.admin();
        var filter=new Ranking(GameMode.CLASSIC,"BEGINNER",null,tag,0);
        accounts.update(player.session(),"=Đội "+tag+", \"đỏ\"","forest");
        win();
        Path output=temp.resolve("ranking.csv");
        assertEquals(1,service.csv().export(actor.session(),AdminCsvService.Report.LEADERBOARD,filter,0,true,output));
        String csv=Files.readString(output);
        assertTrue(csv.startsWith("\uFEFFplace,display_name,"));
        assertTrue(csv.contains("'=Đội "+tag));
        assertTrue(csv.contains("\"\"đỏ\"\""));
        assertTrue(csv.contains("CLASSIC,BEGINNER,"));
        assertThrows(java.nio.file.FileAlreadyExistsException.class,
                ()->service.csv().export(actor.session(),AdminCsvService.Report.LEADERBOARD,filter,0,true,output));
        assertThrows(AccountService.Rejected.class,
                ()->service.csv().export(player.session(),AdminCsvService.Report.LEADERBOARD,filter,0,true,temp.resolve("denied.csv")));
        assertEquals(csv,Files.readString(output));
        assertEquals(1,service.csv().export(actor.session(),AdminCsvService.Report.RESULTS,
                new ResultFilter(player.id(),null,null,"",Range.all(),Moderation.ALL,0),0,false,temp.resolve("results.csv")));
        assertTrue(service.logs(actor.session(),new AuditFilter("REPORT:LEADERBOARD",actor.id(),Action.CSV_EXPORT,Range.all(),0))
                .rows().stream().anyMatch(a->a.outcome().equals("COMMITTED")));
    }

    private static ContentAdminService.Template template(ContentAdminService service,AdminFixture actor,boolean missions,String code)
            throws SQLException {
        return service.templates(actor.session(),missions).stream().filter(t->t.code().equals(code)).findFirst().orElseThrow();
    }
    private static ContentAdminService.ShopEntry shopItem(ContentAdminService service,AdminFixture actor,String code)
            throws SQLException {
        return service.shop(actor.session()).stream().filter(i->i.code().equals(code)).findFirst().orElseThrow();
    }
    private static AdventureAdminService.Version draft(AdventureAdminService editor,AdminFixture actor)throws SQLException {
        return editor.catalog(actor.session()).versions().stream().filter(v->v.slot()==1 && v.draft()).findFirst().orElseThrow();
    }
    private static void walk(AdventureEngine game,List<AdventureLevel.Direction> path) {
        for(var direction:path)
            assertTrue(game.act(AdventureEngine.Action.MOVE,direction,game.elapsed()+100));
    }

    @Test void aSecondJvmCannotReuseSessionAfterLockAndUnlock() throws Exception {
        var a=admin(accounts,1);
        var javaPath=Path.of(System.getProperty("java.home"),"bin","java").toString();
        var command=new ArrayList<>(List.of(javaPath));
        String config=System.getProperty("minefield.mysql.config");
        if(config!=null)command.add("-Dminefield.mysql.config="+config);
        command.addAll(List.of("-cp",System.getProperty("java.class.path"),SessionProbe.class.getName(),player.name()));
        var child=new ProcessBuilder(command).start();
        var reader=Executors.newSingleThreadExecutor();
        try(var out=new BufferedReader(new InputStreamReader(child.getInputStream(),StandardCharsets.UTF_8));
            var in=new OutputStreamWriter(child.getOutputStream(),StandardCharsets.UTF_8)) {
            in.write(password);
            in.write('\n');
            in.flush();
            assertEquals("SIGNED",reader.submit(out::readLine).get(15,TimeUnit.SECONDS));
            accounts.admin().setLocked(a.session(),player.id(),true,tag);
            in.write("locked\n");
            in.flush();
            assertEquals("err.session",reader.submit(out::readLine).get(15,TimeUnit.SECONDS));
            accounts.admin().setLocked(a.session(),player.id(),false,tag);
            in.write("unlocked\n");
            in.flush();
            assertEquals("err.session",reader.submit(out::readLine).get(15,TimeUnit.SECONDS));
            assertTrue(child.waitFor(15,TimeUnit.SECONDS));
            assertEquals(0,child.exitValue());
        } finally {
            reader.shutdownNow();
            if(child.isAlive())child.destroyForcibly();
        }
    }

    public static class SessionProbe {
        public static void main(String[] args) throws Exception {
            var factory=new MySqlConnectionFactory(MySqlConfig.load(),true);
            if(!"minefield_adventure_test".equals(factory.schema()))throw new IllegalStateException("Unexpected test schema");
            var accounts=new AccountService(factory);
            try(var input=new BufferedReader(new InputStreamReader(System.in,StandardCharsets.UTF_8))) {
                var password=input.readLine().toCharArray();
                AccountService.Session session;
                try {session=accounts.login(args[0],password);}
                finally {Arrays.fill(password,'\0');}
                System.out.println("SIGNED");
                for(int i=0;i<2;i++) {
                    if(input.readLine()==null)throw new IllegalStateException("Control pipe closed");
                    System.out.println(outcome(()->accounts.statistics().dashboard(session,Filter.all())));
                }
            }
        }
    }

    @Test void twentyThousandRowsAggregateThroughSqlAndExplainRelevantQueries() throws Exception {
        try(var c=db()) {
            String one=board(c,player.id(),GameMode.CLASSIC,"BEGINNER","WON",1200,AFTER,null,0,BOARD,0,null);
            assertEquals(19_999,GameDao.update(c,"""
                    INSERT INTO game_sessions(id,user_id,mode,difficulty,status,elapsed_ms,seed,rules_version,generator_version,
                        initial_json,rank_eligible,started_at,ended_at)
                    WITH digit AS (SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL
                        SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9),
                    numbers AS (SELECT a.n+10*b.n+100*d.n+1000*e.n+10000*f.n AS n
                        FROM digit a CROSS JOIN digit b CROSS JOIN digit d CROSS JOIN digit e CROSS JOIN digit f WHERE f.n<=1)
                    SELECT UUID(),user_id,mode,difficulty,status,elapsed_ms+n,seed,rules_version,generator_version,
                        initial_json,rank_eligible,started_at,ended_at
                    FROM game_sessions JOIN numbers ON n>0 WHERE id=?
                    """,one));
            var plans=new LinkedHashMap<String,String>();
            plans.put("owner_dates",text(c,"""
                    EXPLAIN FORMAT=JSON SELECT count(*) FROM analytics_sessions
                    WHERE user_id=? AND ((ended_at IS NOT NULL AND ended_at>=? AND ended_at<?)
                        OR (ended_at IS NULL AND started_at>=? AND started_at<?))
                    """,player.id(),AFTER,"2027-01-01 17:00:00",AFTER,"2027-01-01 17:00:00"));
            plans.put("history",text(c,"""
                    EXPLAIN FORMAT=JSON SELECT id,status FROM analytics_sessions
                    WHERE user_id=? ORDER BY started_at DESC,sequence DESC LIMIT 20
                    """,player.id()));
            plans.put("dashboard",text(c,"""
                    EXPLAIN FORMAT=JSON SELECT s.mode,count(*),count(CASE WHEN s.rejection IS NULL AND u.locked=0 THEN 1 END)
                    FROM analytics_sessions s JOIN users u ON u.id=s.user_id GROUP BY s.mode
                    """));
            plans.put("rank",text(c,"""
                    EXPLAIN FORMAT=JSON WITH attempts AS (
                        SELECT s.user_id,s.elapsed_ms,row_number() OVER(
                            PARTITION BY s.user_id ORDER BY s.elapsed_ms,s.ended_at,s.id) AS pick
                        FROM analytics_sessions s JOIN users u ON u.id=s.user_id AND u.locked=0
                        WHERE s.mode='CLASSIC' AND s.status='WON' AND s.rank_eligible=1 AND s.rejection IS NULL
                        AND s.difficulty='BEGINNER' AND s.daily_day IS NULL
                    )
                    SELECT user_id,rank() OVER(ORDER BY elapsed_ms) FROM attempts WHERE pick=1
                    """));
            assertTrue(plans.get("owner_dates").contains("analytics_by_owner_date"));
            assertTrue(plans.get("history").contains("history_by_user"));
            plans.forEach((label,plan)->{
                assertTrue(plan.contains("query_block"));
                System.out.println("11A3C_EXPLAIN "+label+" "+plan.replaceAll("\\s+"," "));
            });
        }
        var filter=new Filter(GameMode.CLASSIC,"BEGINNER",null,NEW_YEAR,NEW_YEAR,Eligibility.ALL,Bucket.DAY);
        long start=System.nanoTime();
        assertEquals(20_000,accounts.statistics().dashboard(player.session(),filter).totals().games());
        long dashboardMs=(System.nanoTime()-start)/1_000_000;
        start=System.nanoTime();
        var ranking=accounts.leaderboard().list(player.session(),new Ranking(GameMode.CLASSIC,"BEGINNER",null,tag,0));
        assertEquals(1,ranking.page().rows().size());
        assertEquals(1200,ranking.page().rows().get(0).millis());
        System.out.printf("11A3C_MYSQL_SAMPLE rows=20000 dashboard=%dms leaderboard=%dms%n",
                dashboardMs,(System.nanoTime()-start)/1_000_000);
    }

    @Test void concurrentAdminsCannotLockEachOtherAndDashboardUsesHalfOpenDates() throws Exception {
        var a=admin(accounts,1);
        var second=new AccountService(factory,CLOCK);
        var b=admin(second,2);
        try(var c=db()) {
            board(c,player.id(),GameMode.CLASSIC,"BEGINNER","WON",1000,BEFORE,null,0,BOARD,0,null);
            board(c,player.id(),GameMode.CLASSIC,"BEGINNER","WON",1000,AFTER,null,0,BOARD,0,null);
        }
        var range=new Range(NEW_YEAR,NEW_YEAR,Bucket.MONTH);
        var service=accounts.admin();
        var f=new ResultFilter(player.id(),GameMode.CLASSIC,"BEGINNER",tag,range,Moderation.ALL,0);
        assertEquals(1,service.results(a.session(),f).rows().size());
        assertTrue(service.dashboard(a.session(),range).activity().stream().allMatch(row->row.date().equals(NEW_YEAR)));
        assertEquals(Set.of("ok","err.session"),new HashSet<>(race(
                ()->outcome(()->service.setLocked(a.session(),b.id(),true,tag)),
                ()->outcome(()->second.admin().setLocked(b.session(),a.id(),true,tag)))));
        try(var c=db()) {
            assertEquals(1,number(c,"SELECT count(*) FROM users WHERE id IN (?,?) AND locked=0",a.id(),b.id()));
            assertEquals(1,number(c,"SELECT count(*) FROM admin_logs WHERE reason=? AND action='USER_LOCK'",tag));
        }
    }

    @Test void failedModerationAndCsvAuditRollBackBothChanges() throws Exception {
        var actor=admin(accounts,1);
        var service=accounts.admin();
        String id=win().header().id();
        service.exclude(actor.session(),id,tag);
        var decision=service.result(actor.session(),id).decision();
        String refusal=tag+"-deny-restore";
        String constraint="it_"+tag;
        var missing=new UserFilter(tag+"nobody",AccountState.ALL,null,UserSort.LOGIN,0);
        var report=AdminCsvService.Report.USERS;
        assertThrows(java.io.IOException.class,()->service.csv().export(actor.session(),report,
                missing,0,true,temp.resolve("missing").resolve("users.csv")));
        Path output=temp.resolve("users.csv");
        try(var c=db();var statement=c.createStatement()) {
            statement.execute("ALTER TABLE admin_logs ADD CONSTRAINT "+constraint+" CHECK (reason<>'"+refusal
                    +"' AND NOT (admin_id="+actor.id()+" AND target='REPORT:USERS' AND JSON_EXTRACT(after_json,'$.rows')=0))");
        }
        try {
            assertThrows(SQLException.class,()->service.restore(actor.session(),id,decision,refusal));
            assertEquals(decision,service.result(actor.session(),id).decision());
            assertThrows(SQLException.class,()->service.csv().export(actor.session(),report,missing,0,true,output));
            assertFalse(Files.exists(output));
            try(var files=Files.list(temp)) {
                assertTrue(files.noneMatch(file->file.getFileName().toString().startsWith(".minefield-csv-")));
            }
        } finally {
            try(var c=db();var statement=c.createStatement()) {
                statement.execute("ALTER TABLE admin_logs DROP CHECK "+constraint);
            }
        }
        service.restore(actor.session(),id,decision,tag);
        assertNull(service.result(actor.session(),id).decision());
        assertEquals(1,service.csv().export(actor.session(),report,
                new UserFilter(tag,AccountState.ALL,"PLAYER",UserSort.REGISTERED,0),0,false,output));
        assertFalse(Files.readString(output).contains("password"));
    }

    private GameRun win() throws Exception {
        var game=new GameRun(GameMode.CLASSIC,"BEGINNER",new Board(new DifficultyDao(factory).presets().get("BEGINNER").withSeed(42)),false,null,0);
        var writer=accounts.games().writer(player.session(),game);
        solve(game);
        writer.save(game.archive());
        return game;
    }

    private static void solve(GameRun game) {
        if (game.board().state() == Board.State.READY) game.execute(GameRun.Command.OPEN,0,0);
        var mines=BitSet.valueOf(Base64.getDecoder().decode(game.board().snapshot().layout()));
        int cols=game.board().snapshot().config().cols();
        for(int i=0;i<game.board().snapshot().config().rows()*cols;i++)
            if(!mines.get(i) && !GameDao.terminal(game.board().state()))game.execute(GameRun.Command.OPEN,i/cols,i%cols);
        assertEquals(Board.State.WON,game.board().state());
    }

    private static String board(Connection c,long user,GameMode mode,String tier,String status,long elapsed,String stamp,
            String reason,long limit,BoardConfig config,int first,LocalDate day)throws SQLException {
        String id=UUID.randomUUID().toString();
        String json=GameDao.JSON.toJson(Map.of("header",Map.of("limitMs",limit,"initial",Map.of("config",config)),
                "last",Map.of("first",first)));
        boolean ended=Set.of("WON","LOST","ABANDONED").contains(status);
        GameDao.update(c,"""
                INSERT INTO game_sessions(id,user_id,mode,difficulty,status,elapsed_ms,seed,rules_version,generator_version,
                    initial_json,rank_eligible,rank_reason,started_at,ended_at,daily_day,official_attempt)
                VALUES(?,?,?,?,?,?,?,1,1,?,?,?,?,?,?,?)
                """,id,user,mode.name(),tier,status,elapsed,config.seed(),json,reason==null?1:0,reason,stamp,
                ended?stamp:null,day==null?null:day.toString(),day==null?0:1);
        return id;
    }

    private static void stage(Connection c,long owner,long level,int stars,long elapsed,int moves,boolean official)throws SQLException {
        GameDao.update(c,"""
                INSERT INTO game_sessions(id,user_id,mode,status,elapsed_ms,seed,rules_version,generator_version,
                  initial_json,rank_reason,started_at,ended_at,level_id,campaign_edition,campaign_stars,campaign_result)
                VALUES(?,?,'ADVENTURE','WON',?,0,1,1,'{}','ADVENTURE',?,?,?, ?,?,?)
                """,UUID.randomUUID().toString(),owner,elapsed,AFTER,AFTER,level,official?1:0,stars,
                GameDao.JSON.toJson(Map.of("slot",1,"result",Map.of("moves",moves))));
    }

    @FunctionalInterface private interface Operation { void run() throws Exception; }
    private static String outcome(Operation operation) throws Exception {
        try {operation.run();return "ok";} catch (AccountService.Rejected e) {return e.getMessage();}
    }

    private static <T> List<T> race(Callable<T> first,Callable<T> second) throws Exception {
        var executor=Executors.newFixedThreadPool(2);
        try {
            var go=new CyclicBarrier(2);
            var one=executor.submit(()->{go.await();return first.call();});
            var two=executor.submit(()->{go.await();return second.call();});
            return List.of(one.get(20,TimeUnit.SECONDS),two.get(20,TimeUnit.SECONDS));
        } finally {executor.shutdownNow();}
    }

    private static String text(Connection c,String query,Object... args)throws SQLException {
        try(var q=GameDao.query(c,query,args);var r=q.executeQuery()){
            assertTrue(r.next());
            return r.getString(1);
        }
    }

    private static long number(Connection c,String query,Object... args)throws SQLException {
        return Long.parseLong(text(c,query,args));
    }
}
