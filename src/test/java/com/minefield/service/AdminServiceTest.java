package com.minefield.service;

import com.minefield.adventure.AdventureEngine;
import com.minefield.adventure.Campaign;
import com.minefield.adventure.LevelValidator;
import com.minefield.dao.DifficultyDao;
import com.minefield.dao.EconomyDao;
import com.minefield.dao.GameDao;
import com.minefield.database.Database;
import com.minefield.engine.*;
import com.minefield.service.Admin.*;
import com.minefield.service.Analytics.Bucket;
import com.minefield.service.Analytics.Ranking;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.*;
import java.util.Base64;
import java.util.BitSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class AdminServiceTest {
    private static final char[] PASSWORD="test-only-admin-passphrase".toCharArray();
    private static final LocalDate TODAY=LocalDate.of(2026,11,26);
    private static final Clock CLOCK=Clock.fixed(Instant.parse("2026-11-26T12:00:00Z"),ZoneOffset.UTC);
    @TempDir Path temp;
    Database db;
    AccountService accounts;
    AccountService.Session owner,player,other;
    AdminService admin;
    long seed=48;

    @BeforeEach void setup()throws Exception {
        db=new Database(temp.resolve("admin.db"));
        db.initialize();
        accounts=new AccountService(db,CLOCK);admin=accounts.admin();
        owner=create("Operator",true);
        player=create("Explorer",false);
        other=create("Ranger",false);
    }

    @Test void authenticatesEveryAdministratorEntryPoint()throws Exception {
        assertEquals("Operator",admin.actor(owner).username());
        assertThrows(AccountService.Rejected.class,()->accounts.create("SecondAdmin",PASSWORD,true));
        for(var denied:new AccountService.Session[]{player,null,new AccountService(db,CLOCK).login("Operator",PASSWORD)}) {
            assertThrows(AccountService.Rejected.class,()->admin.actor(denied));
            assertThrows(AccountService.Rejected.class,()->admin.dashboard(denied,Range.all()));
            assertThrows(AccountService.Rejected.class,()->admin.users(denied,users("",0)));
            assertThrows(AccountService.Rejected.class,()->admin.player(denied,2));
            assertThrows(AccountService.Rejected.class,()->admin.history(denied,2,0));
            assertThrows(AccountService.Rejected.class,()->admin.missions(denied,2,0));
            assertThrows(AccountService.Rejected.class,()->admin.records(denied,2,GameMode.CLASSIC,0));
            assertThrows(AccountService.Rejected.class,()->admin.setLocked(denied,2,true,"fixture"));
            assertThrows(AccountService.Rejected.class,()->admin.results(denied,resultFilter(null,"",0)));
            assertThrows(AccountService.Rejected.class,()->admin.published(denied,ranking()));
            assertThrows(AccountService.Rejected.class,()->admin.exclude(denied,"absent","fixture"));
            assertThrows(AccountService.Rejected.class,()->admin.restore(denied,"absent",1,"fixture"));
            assertThrows(AccountService.Rejected.class,()->admin.replay(denied,"absent"));
            assertThrows(AccountService.Rejected.class,()->admin.result(denied,"absent"));
            assertThrows(AccountService.Rejected.class,()->admin.logs(denied,logs()));
            assertThrows(AccountService.Rejected.class,()->admin.actors(denied));
        }
        assertEquals("admin.selfLock",assertThrows(AccountService.Rejected.class,
                ()->admin.setLocked(owner,1,true,"self check")).getMessage());
        assertEquals(0,scalar("SELECT count(*) FROM admin_logs"));
        sql("UPDATE users SET locked=1 WHERE id=1");
        assertThrows(AccountService.Rejected.class,()->admin.dashboard(owner,Range.all()));
        assertThrows(AccountService.Rejected.class,()->admin.setLocked(owner,2,true,"locked actor"));
    }

    @Test void locksRevokesOldSessionsAndKeepsPlayerDataAcrossUnlock()throws Exception {
        String win=win(player,"BEGINNER",400,null);
        sql("UPDATE user_profiles SET gold=280 WHERE user_id=2");
        accounts.shop().buy(player,new EconomyDao.Purchase(UUID.randomUUID(),"heal",1,100));
        var saved=new GameRun(GameMode.CLASSIC,"BEGINNER",new Board(config("BEGINNER")),false,null,0);
        accounts.games().writer(player,saved).save(saved.archive());
        var before=admin.player(owner,2);
        var another=new AccountService(db,CLOCK);
        var otherSession=another.login("Explorer",PASSWORD);
        admin.setLocked(owner,2,true,"  Verified request  ");
        assertTrue(admin.player(owner,2).user().locked());
        assertTrue(admin.published(owner,ranking()).page().rows().isEmpty());
        assertThrows(AccountService.Rejected.class,()->accounts.login("Explorer",PASSWORD));
        assertThrows(AccountService.Rejected.class,()->accounts.shop().balance(player));
        assertThrows(AccountService.Rejected.class,()->another.games().load(otherSession,saved.header().id()));
        assertEquals(2,admin.history(owner,2,0).rows().size());
        assertEquals(1,admin.player(owner,2).inventory().get(0).owned());
        assertEquals("admin.noReplay",assertThrows(AccountService.Rejected.class,
                ()->admin.replay(owner,saved.header().id())).getMessage());
        assertNotNull(admin.replay(owner,win).board());
        admin.setLocked(owner,2,false,"Request resolved");
        assertThrows(AccountService.Rejected.class,()->accounts.profile(player));
        assertThrows(AccountService.Rejected.class,()->another.profile(otherSession));
        var renewed=accounts.login("Explorer",PASSWORD);
        assertEquals(before.user().xp(),accounts.profile(renewed).xp());
        assertEquals(before.user().gold(),accounts.profile(renewed).gold());
        assertEquals(before.inventory(),admin.player(owner,2).inventory());
        assertEquals(before.achievements(),admin.player(owner,2).achievements());
        assertNotNull(accounts.games().load(renewed,saved.header().id()));
        assertEquals(400,admin.published(owner,ranking()).page().rows().get(0).millis());
        var audit=admin.logs(owner,logs()).rows();
        assertEquals(List.of("USER_UNLOCK","USER_LOCK"),audit.stream().map(Audit::action).toList());
        assertEquals("Verified request",audit.get(1).reason());
        assertEquals("{\"locked\":false}",audit.get(1).before());
        assertEquals("{\"locked\":true}",audit.get(1).after());
        assertEquals("2",audit.get(1).subject());
        assertEquals("COMMITTED",audit.get(1).outcome());
        assertFalse(audit.toString().contains("test-only-admin-passphrase"));
        assertFalse(audit.toString().contains("pbkdf2"));
        assertThrows(SQLException.class,()->sql("UPDATE admin_logs SET reason='edit'"));
    }

    @Test void adminKeepsManagementRightsAndCannotUsePlayerFeatures() throws Exception {
        assertEquals("ADMIN",accounts.profileSnapshot(owner).profile().role());
        assertNull(accounts.profileSnapshot(owner).progress());
        var preset=config("BEGINNER");
        var run=new GameRun(GameMode.CLASSIC,"BEGINNER",new Board(preset),false,null,0);
        var games=accounts.games();
        assertEquals("err.playerOnly",assertThrows(AccountService.Rejected.class,
                ()->games.writer(owner,run).save(run.archive())).getMessage());
        assertEquals("err.playerOnly",assertThrows(AccountService.Rejected.class,
                ()->games.daily(owner,CLOCK,preset)).getMessage());
        assertEquals("err.playerOnly",assertThrows(AccountService.Rejected.class,
                ()->accounts.shop().balance(owner)).getMessage());
        assertEquals("err.playerOnly",assertThrows(AccountService.Rejected.class,
                ()->accounts.progression().overview(owner)).getMessage());
        assertEquals("err.playerOnly",assertThrows(AccountService.Rejected.class,
                ()->accounts.statistics().dashboard(owner,Analytics.Filter.all())).getMessage());
        assertEquals("err.playerOnly",assertThrows(AccountService.Rejected.class,
                ()->accounts.leaderboard().list(owner,ranking())).getMessage());
        assertEquals("admin.playerOnly",assertThrows(AccountService.Rejected.class,
                ()->admin.player(owner,admin.actor(owner).id())).getMessage());
        assertEquals(2,admin.users(owner,new UserFilter("",AccountState.ALL,"PLAYER",UserSort.LOGIN,0)).rows().size());
        assertEquals(0,scalar("SELECT count(*) FROM game_sessions"));
        accounts.lightMode(owner,true);
        assertTrue(accounts.profileSnapshot(owner).light());
        assertEquals(2,admin.dashboard(owner,Range.all()).players());
    }

    @Test void dashboardDistinguishesLifetimeStateFromDatedEvents()throws Exception {
        var blank=admin.dashboard(owner,Range.all());
        assertEquals(2,blank.players());
        assertEquals(2,blank.active());
        assertEquals(0,blank.games().games());
        assertNull(blank.games().winRate());
        assertTrue(blank.activity().isEmpty());
        assertEquals(new Economy(0,0,0,0,0),blank.economy());
        String first=win(player,"BEGINNER",400,null);
        String second=win(other,"BEGINNER",800,null);
        sql("UPDATE users SET created_at='2026-11-25 16:59:59' WHERE id=2");
        sql("UPDATE users SET created_at='2026-11-25 17:00:00' WHERE id=3");
        sql("UPDATE game_sessions SET ended_at='2026-11-25 17:01:00' WHERE id=?",first);
        sql("UPDATE game_sessions SET ended_at='2026-11-25 16:59:59' WHERE id=?",second);
        sql("UPDATE reward_claims SET created_at='2026-11-25 17:03:00' WHERE user_id=2");
        sql("UPDATE reward_claims SET created_at='2026-11-25 16:59:59' WHERE user_id=3");
        sql("UPDATE user_profiles SET gold=250 WHERE user_id=2");
        accounts.shop().buy(player,new EconomyDao.Purchase(UUID.randomUUID(),"heal",1,100));
        sql("UPDATE transactions SET created_at='2026-11-25 17:17:00'");
        admin.setLocked(owner,2,true,"Test eligibility change");
        var filtered=admin.dashboard(owner,new Range(TODAY,TODAY,Bucket.DAY));
        assertEquals(2,filtered.players());
        assertEquals(1,filtered.active());
        assertEquals(1,filtered.locked());
        assertEquals(1,filtered.registrations());
        assertEquals(List.of(new Registration(TODAY,1)),filtered.registrationSeries());
        assertEquals(1,filtered.games().games());
        assertEquals(1,filtered.games().wins());
        assertEquals(0,filtered.games().ranked());
        assertEquals(100,filtered.games().winRate());
        assertEquals(TODAY,filtered.activity().get(0).date());
        assertEquals(GameMode.CLASSIC,filtered.modes().get(0).mode());
        assertEquals(new Economy(60,210,100,1,0),filtered.economy());
        assertEquals(60,filtered.ledger().get(0).gold());
        assertEquals(100,filtered.ledger().get(0).spent());
        assertEquals(1,admin.dashboard(owner,Range.all()).games().ranked());
    }

    @Test void searchesVietnameseNamesAndPaginatesSortsAndFilters()throws Exception {
        accounts.update(player,"Ánh Dương","forest");
        for(int id=4;id<=25;id++){
            sql("INSERT INTO users(id,username,password_hash,role) VALUES(?,?,?,'PLAYER')",id,"fixture"+id,"fixture-only");
            sql("INSERT INTO user_profiles(user_id,display_name,xp) VALUES(?,?,?)",id,"Runner "+id,id*100);
        }
        assertEquals(20,admin.users(owner,users("",0)).rows().size());
        assertTrue(admin.users(owner,users("",0)).next());
        assertEquals(5,admin.users(owner,users("",1)).rows().size());
        assertEquals("Ánh Dương",admin.users(owner,users("ÁNH",0)).rows().get(0).displayName());
        assertTrue(admin.users(owner,users("' OR 1=1",0)).rows().isEmpty());
        assertEquals(25,admin.users(owner,new UserFilter("",AccountState.ALL,"PLAYER",UserSort.XP,0)).rows().get(0).id());
        admin.setLocked(owner,3,true,"Suspend Ranger");
        assertEquals("Ranger",admin.users(owner,new UserFilter("",AccountState.LOCKED,"PLAYER",UserSort.LOGIN,0))
                .rows().get(0).username());
        assertEquals(1,admin.users(owner,new UserFilter("",AccountState.ACTIVE,"ADMIN",UserSort.LOGIN,0)).rows().size());
        assertEquals("admin.missing",assertThrows(AccountService.Rejected.class,()->admin.player(owner,999)).getMessage());
    }

    @Test void auditFailureRollsBackLockAndRankingWrites()throws Exception {
        var game=win(player,"BEGINNER",200,null);
        failAudit("USER_LOCK");
        assertThrows(SQLException.class,()->admin.setLocked(owner,2,true,"should roll back"));
        assertFalse(admin.player(owner,2).user().locked());
        assertNotNull(accounts.profile(player));
        assertEquals(0,scalar("SELECT count(*) FROM admin_logs"));
        sql("DROP TRIGGER fail_audit");
        failAudit("RESULT_EXCLUDE");
        assertThrows(SQLException.class,()->admin.exclude(owner,game,"should roll back"));
        assertTrue(admin.result(owner,game).entry().eligible());
        sql("DROP TRIGGER fail_audit");
        admin.exclude(owner,game,"review");
        long decision=admin.result(owner,game).decision();
        failAudit("RESULT_RESTORE");
        assertThrows(SQLException.class,()->admin.restore(owner,game,decision,"should roll back"));
        assertEquals(decision,admin.result(owner,game).decision());
        assertEquals(1,scalar("SELECT count(*) FROM admin_logs"));
        assertThrows(AccountService.Rejected.class,()->admin.restore(owner,game,decision+100,"wrong decision"));
        assertThrows(AccountService.Rejected.class,()->admin.setLocked(owner,3,true," "));
        assertThrows(AccountService.Rejected.class,()->admin.setLocked(owner,3,true,"line\nline"));
    }

    @Test void moderationRecomputesBestAndKeepsReplayAndRewards()throws Exception {
        String best=win(player,"BEGINNER",100,null);
        String next=win(player,"BEGINNER",350,null);
        long before=accounts.profile(player).gold();
        long xp=accounts.profile(player).xp();
        long rewards=scalar("SELECT count(*) FROM reward_claims");
        assertEquals(best,admin.records(owner,2,GameMode.CLASSIC,0).rows().get(0).id());
        admin.exclude(owner,best,"Manual review");
        var hidden=admin.result(owner,best);
        assertNull(hidden.gameplayReason());
        assertEquals("Manual review",hidden.adminReason());
        assertEquals("ADMIN_EXCLUDED",hidden.entry().reason());
        assertEquals(next,admin.records(owner,2,GameMode.CLASSIC,0).rows().get(0).id());
        assertEquals(350,admin.published(owner,ranking()).page().rows().get(0).millis());
        assertEquals(best,admin.replay(owner,best).board().header().id());
        assertThrows(SQLException.class,()->accounts.games().replay(other,best));
        assertEquals(2,admin.history(owner,2,0).rows().size());
        admin.restore(owner,best,hidden.decision(),"Reviewed and verified");
        assertEquals(best,admin.records(owner,2,GameMode.CLASSIC,0).rows().get(0).id());
        assertEquals(100,admin.published(owner,ranking()).page().rows().get(0).millis());
        assertEquals(before,accounts.profile(player).gold());
        assertEquals(xp,accounts.profile(player).xp());
        assertEquals(rewards,scalar("SELECT count(*) FROM reward_claims"));
        assertEquals("RESULT_RESTORE",admin.logs(owner,logs()).rows().get(0).action());
    }

    @Test void restoreLeavesGameplayDisqualificationsAndLegacyExclusionsIntact()throws Exception {
        String game=win(player,"BEGINNER",100,null);
        String usedHelp=win(player,"BEGINNER",50,"HELP");
        assertThrows(AccountService.Rejected.class,()->admin.exclude(owner,usedHelp,"Already ineligible"));
        assertThrows(AccountService.Rejected.class,()->admin.restore(owner,usedHelp,123,"Invalid"));
        admin.exclude(owner,game,"Check game");
        long id=admin.result(owner,game).decision();
        sql("UPDATE game_sessions SET rank_eligible=0,rank_reason='HELP' WHERE id=?",game);
        assertEquals("HELP",admin.result(owner,game).gameplayReason());
        admin.restore(owner,game,id,"Gameplay decision retained");
        assertEquals("HELP",admin.result(owner,game).entry().reason());
        assertTrue(admin.published(owner,ranking()).page().rows().isEmpty());
        sql("UPDATE game_sessions SET rank_exclusion='Legacy decision' WHERE id=?",usedHelp);
        assertEquals("Legacy decision",admin.result(owner,usedHelp).inheritedReason());
        assertThrows(AccountService.Rejected.class,()->admin.restore(owner,usedHelp,id,"Legacy"));
        assertEquals(1,admin.results(owner,new ResultFilter(null,GameMode.CLASSIC,"BEGINNER","explorer",
                Range.all(),Moderation.EXCLUDED,0)).rows().size());
    }

    @Test void adventureModerationKeepsCampaignProgressAndReplay()throws Exception {
        var level=Campaign.route().get(0).level();
        var opened=accounts.games().startAdventure(player,level);
        for(var direction:LevelValidator.threeStars(level,100_000,3_000,()->false).path())
            opened.game().act(AdventureEngine.Action.MOVE,direction,opened.game().elapsed()+1000);
        opened.writer().save(opened.game().archive());
        String id=opened.writer().id();
        long gold=accounts.profile(player).gold();
        var ranking=new Ranking(GameMode.ADVENTURE,null,null,"",0);
        assertEquals(3,admin.published(owner,ranking).page().rows().get(0).stars());
        assertEquals(3,admin.player(owner,2).stages().get(0).stars());
        admin.exclude(owner,id,"Adventure review");
        assertTrue(admin.published(owner,ranking).page().rows().isEmpty());
        assertTrue(admin.player(owner,2).stages().isEmpty());
        assertEquals(3,admin.player(owner,2).campaign().get(0).stars());
        assertEquals(1,admin.dashboard(owner,Range.all()).chapters().get(0).stages());
        assertEquals(Board.State.WON,admin.replay(owner,id).adventure().snapshot().state());
        admin.restore(owner,id,admin.result(owner,id).decision(),"Adventure verified");
        assertEquals(3,admin.published(owner,ranking).page().rows().get(0).stars());
        assertEquals(gold,accounts.profile(player).gold());
    }

    @Test void concurrentAdminsCannotLockEachOtherOut()throws Exception {
        sql("UPDATE users SET role='ADMIN' WHERE id=3");
        var second=new AccountService(db,CLOCK);
        var ranger=second.login("Ranger",PASSWORD);
        var gate=new CountDownLatch(1);
        var pool=Executors.newFixedThreadPool(2);
        try {
            var a=pool.submit(()->lockAt(gate,admin,owner,3));
            var b=pool.submit(()->lockAt(gate,second.admin(),ranger,1));
            gate.countDown();
            assertEquals(1,(a.get(10,TimeUnit.SECONDS)?1:0)+(b.get(10,TimeUnit.SECONDS)?1:0));
        }finally{pool.shutdownNow();}
        assertEquals(1,scalar("SELECT count(*) FROM users WHERE role='ADMIN' AND locked=0"));
        assertEquals(1,scalar("SELECT count(*) FROM admin_logs"));
    }

    @Test void upgradesV006AndPreservesOldAuditAndExclusions()throws Exception {
        db=new Database(temp.resolve("legacy.db"));
        try(var c=db.open();var sql=c.createStatement()){
            for(String file:List.of("V001__schema.sql","V002__campaign.sql","V003__official_campaign.sql",
                    "V004__shop.sql","V005__progression.sql","V006__analytics.sql")){
                try(var in=Database.class.getResourceAsStream("/database/"+file)){
                    for(String step:new String(in.readAllBytes(),StandardCharsets.UTF_8).split("(?m)^-- @next\\h*\\r?$"))
                        sql.execute(step.strip());
                }
            }
            sql.execute("PRAGMA user_version=6");
        }
        accounts=new AccountService(db,CLOCK);admin=accounts.admin();
        owner=create("Operator",true);player=create("Explorer",false);
        var run=new GameRun(GameMode.CLASSIC,"BEGINNER",new Board(config("BEGINNER")),false,null,0);
        solve(run);
        var archive=run.archive();
        try(var c=db.open()){
            GameDao.write(c,2,archive,0,0,false,false);
            GameDao.update(c,"UPDATE game_sessions SET rank_exclusion='Existing decision' WHERE id=?",run.header().id());
            GameDao.update(c,"INSERT INTO admin_logs(admin_id,action,target,reason) VALUES(1,'LEGACY','GAME:old','Preserve')");
        }
        db.initialize();db.initialize();
        assertEquals(10,scalar("PRAGMA user_version"));
        assertEquals(23,scalar("SELECT count(*) FROM sqlite_master WHERE type='table'"));
        var log=admin.logs(owner,logs()).rows().get(0);
        assertEquals("LEGACY",log.action());
        assertEquals("Preserve",log.reason());
        assertEquals("{}",log.before());
        assertEquals("Existing decision",admin.result(owner,run.header().id()).inheritedReason());
        assertEquals(archive,admin.replay(owner,run.header().id()).board());
        assertTrue(admin.published(owner,ranking()).page().rows().isEmpty());
    }

    @Test void filtersAndPaginatesAuditWithoutSavingFailedOperations()throws Exception {
        for(int i=0;i<22;i++) admin.setLocked(owner,2,i%2==0,"Review "+i);
        assertEquals(20,admin.logs(owner,logs()).rows().size());
        assertTrue(admin.logs(owner,logs()).next());
        var second=admin.logs(owner,new AuditFilter("",1L,null,Range.all(),1));
        assertEquals(2,second.rows().size());
        assertEquals(2,second.rows().get(0).id());
        assertFalse(second.next());
        assertEquals(11,admin.logs(owner,new AuditFilter("REVIEW",1L,Action.USER_LOCK,Range.all(),0)).rows().size());
        assertTrue(admin.logs(owner,new AuditFilter("",null,null,new Range(TODAY.plusYears(5),null,Bucket.DAY),0))
                .rows().isEmpty());
        assertThrows(AccountService.Rejected.class,()->admin.setLocked(owner,2,false,"no change"));
        assertEquals(22,scalar("SELECT count(*) FROM admin_logs"));
    }

    private AccountService.Session create(String name,boolean isAdmin)throws Exception{
        if (isAdmin) AccountFixtures.admin(db, name, PASSWORD);
        else accounts.registerPlayer(name, PASSWORD);
        return accounts.login(name, PASSWORD);
    }
    private String win(AccountService.Session who,String tier,long elapsed,String reason)throws Exception{
        var run=new GameRun(GameMode.CLASSIC,tier,new Board(config(tier)),false,null,0);
        solve(run);
        if(reason!=null)run.disqualify(reason);
        accounts.games().writer(who,run).save(run.archive());
        sql("UPDATE game_sessions SET elapsed_ms=? WHERE id=?",elapsed,run.header().id());
        return run.header().id();
    }
    private BoardConfig config(String tier)throws SQLException{
        return new DifficultyDao(db).presets().get(tier).withSeed(seed++);
    }
    private static void solve(GameRun run){
        run.execute(GameRun.Command.OPEN,0,0);
        var config=run.board().config();
        var mines=BitSet.valueOf(Base64.getDecoder().decode(run.board().snapshot().layout()));
        for(int i=0;i<config.rows()*config.cols();i++)
            if(!mines.get(i))run.execute(GameRun.Command.OPEN,i/config.cols(),i%config.cols());
        assertEquals(Board.State.WON,run.board().state());
    }
    private void failAudit(String action)throws SQLException{
        sql("CREATE TRIGGER fail_audit BEFORE INSERT ON admin_logs WHEN NEW.action='"+action+
                "' BEGIN SELECT RAISE(ABORT,'test audit'); END");
    }
    private boolean lockAt(CountDownLatch gate,AdminService a,AccountService.Session actor,long id)throws Exception{
        assertTrue(gate.await(10,TimeUnit.SECONDS));
        try{a.setLocked(actor,id,true,"Concurrent request");return true;}
        catch(AccountService.Rejected denied){assertEquals("err.session",denied.getMessage());return false;}
    }
    private static UserFilter users(String text,int page){return new UserFilter(text,AccountState.ALL,null,UserSort.LOGIN,page);}
    private static ResultFilter resultFilter(GameMode mode,String search,int page){
        return new ResultFilter(null,mode,null,search,Range.all(),Moderation.ALL,page);
    }
    private static AuditFilter logs(){return new AuditFilter("",null,null,Range.all(),0);}
    private static Ranking ranking(){return new Ranking(GameMode.CLASSIC,"BEGINNER",null,"",0);}
    private void sql(String statement,Object... args)throws SQLException{
        try(var c=db.open()){GameDao.update(c,statement,args);}
    }
    private long scalar(String statement)throws SQLException{
        try(var c=db.open();var q=GameDao.query(c,statement);var r=q.executeQuery()){r.next();return r.getLong(1);}
    }
}
