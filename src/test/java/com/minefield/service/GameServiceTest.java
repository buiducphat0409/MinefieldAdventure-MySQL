package com.minefield.service;

import com.minefield.dao.GameDao;
import com.minefield.adventure.*;
import com.minefield.database.Database;
import com.minefield.engine.*;
import static com.minefield.engine.GameRun.Command.*;
import java.nio.file.Path;
import java.sql.SQLException;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class GameServiceTest {
    @TempDir
    Path temp;
    Database db;
    AccountService accounts;
    AccountService.Session player;
    GameService service;
    char[] password = "testing-account".toCharArray();
    @BeforeEach
    void setup() throws Exception {
        db = new Database(temp.resolve("state.db"));
        db.initialize();
        accounts = new AccountService(db);
        accounts.create("Explorer", password, false);
        player = accounts.login("Explorer", password);
        service = accounts.games();
    }
    @Test
    void adventureArchiveSurvivesRestartAndReplayIsReadOnly() throws Exception {
        var level = new AdventureLevel(1,"ledger",1,1,"Thử","Test",2,6,java.util.List.of("SKDT.X","*....."),
                3,1,0,90,2,java.util.Map.of(AdventureLevel.Goal.EXIT,1),java.util.Map.of(),java.util.Map.of(),8,"future","test");
        var classic=fresh(); service.writer(player,classic).save(classic.archive());
        // Fixture v0.3.0 có level_id NULL, được mở qua Service sau nâng cấp.
        var legacyId=java.util.UUID.randomUUID().toString();
        try(var c=db.open()) {
            com.minefield.dao.AdventureDao.write(c,accounts.activeId(c,player),legacyId,new AdventureEngine(level).archive(),0,0);
        }
        var opened=service.loadAdventure(player,legacyId);
        var g=opened.game();
        var move=AdventureEngine.Action.MOVE;
        g.act(AdventureEngine.Action.FLAG,AdventureLevel.Direction.SOUTH,10);
        g.act(AdventureEngine.Action.FLAG,AdventureLevel.Direction.SOUTH,20);
        g.act(move,AdventureLevel.Direction.SOUTH,30); g.act(move,AdventureLevel.Direction.NORTH,40);
        for(int i=0;i<3;i++) g.act(move,AdventureLevel.Direction.EAST,50+i);
        g.act(AdventureEngine.Action.PAUSE,null,1000);
        opened.writer().save(g.archive());
        var old=g.archive();
        var restarted=new Database(temp.resolve("state.db")); restarted.initialize();
        var auth=new AccountService(restarted);
        var signed=auth.login("Explorer",password); var api=auth.games();
        var id=opened.writer().id(); var loaded=api.loadAdventure(signed,id);
        assertEquals(old,loaded.game().archive());
        assertEquals(classic.header(),api.load(signed,classic.header().id()).game().header());
        loaded.game().act(AdventureEngine.Action.RESUME,null,1000);
        for(int i=0;i<2;i++) loaded.game().act(move,AdventureLevel.Direction.EAST,1001+i);
        loaded.writer().save(loaded.game().archive());
        assertEquals(Board.State.WON,loaded.game().state());
        assertTrue(api.list(signed,true,"","ADVENTURE","",0).isEmpty());
        var archive=api.replayAdventure(signed,id);
        assertEquals(loaded.game().snapshot(),AdventureEngine.restore(archive).snapshot());
        assertEquals(archive,api.replayAdventure(signed,id));
        assertEquals(old,g.archive());
        try(var c=db.open();var q=c.createStatement();var r=q.executeQuery("""
                SELECT (SELECT count(*) FROM transactions),(SELECT count(*) FROM reward_claims),
                (SELECT count(*) FROM user_level_progress),sum(gold),sum(xp) FROM user_profiles
                """)) {
            assertTrue(r.next()); for(int i=1;i<=5;i++) assertEquals(0,r.getInt(i));
        }
    }

    @Test
    void adventureChecksOwnerLockRevisionDeletionAndAtomicMoves() throws Exception {
        var level=AdventureLevel.catalog().get(0);
        assertThrows(AccountService.Rejected.class,()->service.startAdventure(null,level));
        var opened=service.startAdventure(player,level); var id=opened.writer().id();
        accounts.create("Other",password,false); var other=accounts.login("Other",password);
        assertThrows(SQLException.class,()->service.loadAdventure(other,id));
        assertThrows(SQLException.class,()->service.replayAdventure(other,id));
        assertThrows(SQLException.class,()->service.discardAdventure(other,id));
        var stale=service.loadAdventure(player,id); var initial=opened.game().archive();
        opened.game().act(AdventureEngine.Action.MOVE,AdventureLevel.Direction.EAST,12);
        try(var c=db.open();var s=c.createStatement()){
            s.execute("CREATE TRIGGER reject_move BEFORE INSERT ON game_moves BEGIN SELECT RAISE(ABORT,'test'); END");
        }
        assertThrows(SQLException.class,()->opened.writer().save(opened.game().archive()));
        assertEquals(initial,service.loadAdventure(player,id).game().archive());
        try(var c=db.open();var s=c.createStatement()){s.execute("DROP TRIGGER reject_move");}
        opened.writer().save(opened.game().archive());
        assertThrows(SQLException.class,()->stale.writer().save(initial));
        service.discardAdventure(player,id);
        assertEquals(Board.State.ABANDONED,service.replayAdventure(player,id).snapshot().state());
        assertThrows(SQLException.class,()->service.loadAdventure(player,id));
        try(var c=db.open()){GameDao.update(c,"UPDATE users SET locked=1 WHERE username='Explorer'");}
        assertThrows(AccountService.Rejected.class,()->service.replayAdventure(player,id));
        assertThrows(AccountService.Rejected.class,()->opened.writer().save(opened.game().archive()));
    }

    GameRun fresh() {
        return new GameRun(GameMode.CLASSIC, "BEGINNER", new Board(new BoardConfig(9, 9, 10, 42, true, false)),
                false, null, 0);
    }
    @Test
    void autosaveRestartHistoryReplayAndDeletion() throws Exception {
        var run = fresh();
        var out = service.writer(player, run);
        out.save(run.archive());
        run.execute(MARK, 8, 8);
        out.save(run.archive());
        run.execute(OPEN, 4, 4);
        run.execute(PAUSE, -1, -1);
        out.save(run.archive());
        db.initialize();
        var other = new AccountService(db);
        var who = other.login("Explorer", password);
        var api = other.games();
        var id = run.header().id();
        assertEquals(run.board().snapshot(), api.load(who, id).game().board().snapshot());
        assertEquals(1, api.list(who, true, "BEGINNER", "CLASSIC", "PAUSED", 0).size());
        assertTrue(api.list(who, false, "nothing", "", "", 0).isEmpty());
        assertTrue(api.list(who, false, "", "", "", 1).isEmpty());
        assertEquals(run.board().snapshot(), new GameRun.Replay(api.replay(who, id)).seek(run.size()).snapshot());
        api.discard(who, id);
        assertTrue(api.list(who, true, "", "", "", 0).isEmpty());
        assertEquals("ABANDONED", api.list(who, false, "", "", "", 0).get(0).status());
        assertEquals(Board.State.ABANDONED, new GameRun.Replay(api.replay(who, id)).seek(run.size() + 1).state());
    }
    @Test
    void ownerLockGuestStaleWriterAndStickyRank() throws Exception {
        var run = fresh();
        var out = service.writer(player, run);
        out.save(run.archive());
        String id = run.header().id();
        var stale = service.load(player, id);
        accounts.create("Other", password, false);
        var other = accounts.login("Other", password);
        assertThrows(SQLException.class, () -> service.load(other, id));
        assertThrows(SQLException.class, () -> service.discard(other, id));
        assertThrows(SQLException.class, () -> service.replay(other, id));
        assertThrows(AccountService.Rejected.class, () -> service.writer(null, run));
        run.execute(OPEN, 0, 0);
        run.execute(HINT, -1, -1);
        out.save(run.archive());
        assertThrows(SQLException.class, () -> stale.writer().save(stale.game().archive()));
        assertEquals("HELP", service.load(player, id).game().rankReason());
        try (var c = db.open()) {
            GameDao.update(c, "UPDATE users SET locked=1 WHERE username='Explorer'");
        }
        assertThrows(AccountService.Rejected.class, () -> out.save(run.archive()));
    }
    @Test
    void dailyAttemptIsUniqueAcrossAccountsAndConcurrentRequests() throws Exception {
        var clock = java.time.Clock.fixed(java.time.Instant.parse("2026-11-24T17:01:00Z"),
                java.time.ZoneOffset.UTC);
        var preset = new BoardConfig(2, 2, 3, 0, true, false);
        var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            java.util.concurrent.Callable<GameService.Opened> start = () -> service.daily(player, clock, preset);
            var a = pool.submit(start);
            var b = pool.submit(start);
            var first = a.get().game();
            var second = b.get().game();
            assertNotEquals(first.rankReason(), second.rankReason());
            assertEquals(first.board().snapshot().layout(), second.board().snapshot().layout());
            assertThrows(SQLException.class, () -> service.load(player, first.header().id()));
            accounts.create("Another", password, false);
            var other = accounts.login("Another", password);
            var same = service.daily(other, clock, new BoardConfig(9, 9, 10, 1, true, false)).game();
            assertNull(same.rankReason());
            assertEquals(first.board().snapshot().layout(), same.board().snapshot().layout());
            assertEquals(1, service.streak(player, clock));
            var tomorrow = java.time.Clock.offset(clock, java.time.Duration.ofDays(1));
            service.daily(player, tomorrow, preset);
            assertEquals(2, service.streak(player, tomorrow));
            assertEquals(0, service.list(player, true, "", "", "", 0).size());
        } finally {
            pool.shutdownNow();
        }
    }
    @Test
    void interruptedTimedGameCannotBeResumedOrLeftInCompetition() throws Exception {
        var run = new GameRun(GameMode.TIME_ATTACK, "BEGINNER", fresh().board(), false, null, 90_000);
        run.execute(OPEN, 0, 0);
        var out = service.writer(player, run);
        out.save(run.archive());
        assertEquals(0, service.recoverInterrupted(player));
        try (var c = db.open()) {
            GameDao.update(c, "UPDATE game_sessions SET initial_json=json_set(initial_json,'$.processId',0)");
        }
        assertEquals(1, service.recoverInterrupted(player));
        assertEquals(0, service.recoverInterrupted(player));
        assertThrows(SQLException.class, () -> service.load(player, run.header().id()));
        assertEquals("ABANDONED", service.list(player, false, "", "TIME_ATTACK", "", 0).get(0).status());
    }
    @Test
    void failedAppendRollsBackAndCorruptSaveIsRetained() throws Exception {
        var run = fresh();
        var out = service.writer(player, run);
        out.save(run.archive());
        run.execute(MARK, 1, 1);
        try (var c = db.open()) {
            GameDao.update(c,
                    "CREATE TRIGGER test_failure BEFORE INSERT ON game_moves BEGIN SELECT RAISE(ABORT,'test'); END");
            assertThrows(SQLException.class, () -> out.save(run.archive()));
            assertEquals(0, service.load(player, run.header().id()).game().size());
            GameDao.update(c, "DROP TRIGGER test_failure");
            out.save(run.archive());
            GameDao.update(c, "UPDATE saved_games SET snapshot_json='{}'");
            assertThrows(SQLException.class, () -> service.load(player, run.header().id()));
            assertEquals(1, service.list(player, true, "", "", "", 0).size());
        }
    }
}
