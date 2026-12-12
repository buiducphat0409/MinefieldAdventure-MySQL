package com.minefield.service;

import com.minefield.adventure.Campaign;
import com.minefield.dao.DifficultyDao;
import com.minefield.dao.GameDao;
import com.minefield.database.Database;
import com.minefield.engine.*;
import com.minefield.engine.modes.Challenges;
import com.minefield.service.Analytics.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class AnalyticsServiceTest {
    @TempDir Path temp;
    private static final char[] PASSWORD="analytics-test-only".toCharArray();
    private static final LocalDate MONDAY=LocalDate.of(2026,11,23);
    private static final String DAY_BEFORE="2026-11-22 16:59:59", DAY_FROM="2026-11-22 17:00:00";
    private static final String DAY_LAST="2026-11-23 16:59:59", DAY_AFTER="2026-11-23 17:00:00";
    private Database database;
    private AccountService accounts;
    private AccountService.Session player,other;
    private Map<String,BoardConfig> presets;
    private long seq;

    @BeforeEach void setup() throws Exception {
        initialize(new Database(temp.resolve("analytics.db")));
    }
    private void initialize(Database db) throws Exception {
        database=db;
        db.initialize();
        openAccounts();
    }
    private void openAccounts() throws Exception {
        accounts=new AccountService(database,Clock.fixed(Instant.parse("2026-11-23T12:00:00Z"),ZoneOffset.UTC));
        accounts.create("Explorer",PASSWORD,false);
        accounts.create("Ranger",PASSWORD,false);
        player=accounts.login("Explorer",PASSWORD);
        other=accounts.login("Ranger",PASSWORD);
        accounts.update(other,"Ánh Dương","forest");
        presets=new DifficultyDao(database).presets();
    }

    @Test void emptyNullableAveragesAndSessionPermissions() throws Exception {
        var dashboard=dashboard(Filter.all());
        assertEquals(0,dashboard.totals().games());
        assertNull(dashboard.totals().winRate());
        assertNull(dashboard.totals().average());
        assertNull(dashboard.totals().averageWin());
        assertEquals(new Streak(0,0),dashboard.account().wins());
        assertEquals(new Streak(0,0),dashboard.account().daily());
        assertEquals(55,dashboard.account().catalog());
        assertTrue(dashboard.activity().isEmpty());
        assertTrue(rank(GameMode.CLASSIC,"BEGINNER",null,"",0).page().rows().isEmpty());
        assertThrows(AccountService.Rejected.class,()->accounts.statistics().dashboard(null,Filter.all()));
        update("UPDATE users SET locked=1 WHERE username='Explorer'");
        assertThrows(AccountService.Rejected.class,()->accounts.statistics().dashboard(player,Filter.all()));
        assertThrows(AccountService.Rejected.class,()->rank(GameMode.CLASSIC,"BEGINNER",null,"",0));
    }

    @Test void totalsDateEdgesWeekGroupingAndStreaksUseCorrectDenominators() throws Exception {
        classic(1,"BEGINNER","WON",100,DAY_BEFORE,null);
        classic(1,"BEGINNER","WON",300,DAY_FROM,null);
        classic(1,"BEGINNER","LOST",500,DAY_LAST,null);
        classic(1,"BEGINNER","ABANDONED",900,DAY_LAST,null);
        classic(1,"BEGINNER","PLAYING",700,DAY_LAST,null);
        classic(1,"INTERMEDIATE","WON",800,DAY_AFTER,null);
        classic(1,"INTERMEDIATE","WON",200,DAY_AFTER,"HELP");
        classic(2,"BEGINNER","WON",1,DAY_FROM,null);
        var all=dashboard(Filter.all());
        assertEquals(7,all.totals().games());
        assertEquals(4,all.totals().wins());
        assertEquals(1,all.totals().losses());
        assertEquals(1,all.totals().active());
        assertEquals(1,all.totals().abandoned());
        assertEquals(3500,all.totals().elapsed());
        assertEquals(500,all.totals().average());
        assertEquals(350,all.totals().averageWin());
        assertEquals(80,all.totals().winRate());
        assertEquals(new Streak(1,2),all.account().wins());
        assertEquals(2,all.modes().size());
        assertEquals(100L,all.modes().get(0).bestWin());
        assertEquals(200L,all.modes().get(1).bestWin());
        var monday=new Filter(GameMode.CLASSIC,"BEGINNER",null,MONDAY,MONDAY,Eligibility.ALL,Bucket.WEEK);
        var report=dashboard(monday);
        assertEquals(4,report.totals().games());
        assertEquals(50,report.totals().winRate());
        assertEquals(MONDAY,report.activity().get(0).date());
        assertEquals(3,dashboard(new Filter(null,null,null,MONDAY,MONDAY,Eligibility.UNRANKED,Bucket.DAY)).totals().games());
        assertEquals(1,dashboard(new Filter(null,null,Board.State.WON,MONDAY,MONDAY,Eligibility.RANKED,Bucket.DAY))
                .totals().games());
        assertEquals(List.of(MONDAY.minusWeeks(1),MONDAY),dashboard(
                new Filter(null,null,null,null,null,Eligibility.ALL,Bucket.WEEK)).activity().stream().map(Activity::date).toList());
        assertEquals(List.of(MONDAY.withDayOfMonth(1)),dashboard(
                new Filter(null,null,null,null,null,Eligibility.ALL,Bucket.MONTH)).activity().stream().map(Activity::date).toList());
        assertThrows(IllegalArgumentException.class,()->new Filter(null,null,null,MONDAY,MONDAY.minusDays(1),
                Eligibility.ALL,Bucket.DAY));
    }

    @Test void tiesSearchPaginationAndBestPerAccount() throws Exception {
        classic(1,"BEGINNER","WON",1000,DAY_FROM,null);
        classic(1,"BEGINNER","WON",1500,DAY_FROM,null);
        classic(2,"BEGINNER","WON",1000,DAY_BEFORE,null);
        classic(2,"EXPERT","WON",500,DAY_FROM,null);
        for (int id=3;id<24;id++) {
            update("INSERT INTO users(id,username,password_hash,role) VALUES(?,?,?,'PLAYER')",id,"player"+id,"fixture");
            update("INSERT INTO user_profiles(user_id,display_name) VALUES(?,?)",id,"Player "+id);
            classic(id,"BEGINNER","WON",1000L+100*id,DAY_FROM,null);
        }
        var first=rank(GameMode.CLASSIC,"BEGINNER",null,"",0);
        assertEquals(20,first.page().rows().size());
        assertTrue(first.page().next());
        assertEquals(1,first.ownPlace());
        assertEquals(List.of(1,1,3),first.page().rows().subList(0,3).stream().map(Rank::place).toList());
        assertEquals("Ánh Dương",first.page().rows().get(0).displayName());
        assertTrue(first.page().rows().get(1).self());
        var second=rank(GameMode.CLASSIC,"BEGINNER",null,"",1);
        assertEquals(3,second.page().rows().size());
        assertFalse(second.page().next());
        assertEquals(21,second.page().rows().get(0).place());
        assertEquals(1,second.ownPlace());
        assertEquals("Ánh Dương",rank(GameMode.CLASSIC,"BEGINNER",null,"ÁNH",0).page().rows().get(0).displayName());
        var missing=rank(GameMode.CLASSIC,"BEGINNER",null,"unknown",0);
        assertEquals(1,missing.ownPlace());
        assertTrue(missing.page().rows().isEmpty());
        update("UPDATE users SET locked=1 WHERE id=2");
        assertEquals("Explorer",rank(GameMode.CLASSIC,"BEGINNER",null,"",0).page().rows().get(0).displayName());
        assertTrue(rank(GameMode.CLASSIC,"EXPERT",null,"",0).page().rows().isEmpty());
    }

    @Test void boardExclusionsAndTimeAttackRulesProduceDefensibleRecords() throws Exception {
        var ranked=classic(1,"BEGINNER","WON",1500,DAY_FROM,null);
        var hint=classic(1,"BEGINNER","WON",1,DAY_FROM,"HELP");
        var known=classic(1,"BEGINNER","WON",1,DAY_FROM,"KNOWN_BOARD");
        var undo=classic(1,"BEGINNER","WON",1,DAY_FROM,"UNDO");
        var excluded=classic(1,"BEGINNER","WON",1,DAY_FROM,null);
        var loss=classic(1,"BEGINNER","LOST",1,DAY_FROM,null);
        var dropped=classic(1,"BEGINNER","ABANDONED",1,DAY_FROM,null);
        var malformed=put(1,GameMode.CLASSIC,"BEGINNER","WON",1,DAY_FROM,null,0,
                new BoardConfig(10,10,9,121,true,false),0,null,false);
        update("UPDATE game_sessions SET rank_exclusion='reviewed' WHERE id=?",excluded);
        assertThrows(SQLException.class,()->update("UPDATE game_sessions SET rank_exclusion=NULL WHERE id=?",excluded));
        var practice=put(1,GameMode.CUSTOM,null,"WON",1,DAY_FROM,"PRACTICE",0,presets.get("BEGINNER"),0,null,false);
        var training=put(1,GameMode.TRAINING,"BEGINNER","WON",1,DAY_FROM,"PRACTICE",0,presets.get("BEGINNER"),0,null,false);
        var classic=accounts.statistics().records(player,GameMode.CLASSIC,0).rows();
        assertEquals(List.of(ranked),classic.stream().map(GameRecord::id).toList());
        var personal=accounts.statistics().records(player,GameMode.CLASSIC,0,true).rows();
        assertEquals(ranked,personal.get(0).id());
        assertEquals(java.util.Set.of(ranked,hint,known,undo,excluded,malformed),
                personal.stream().map(GameRecord::id).collect(java.util.stream.Collectors.toSet()));
        assertEquals("HELP",personal.stream().filter(r->r.id().equals(hint)).findFirst().orElseThrow().rejection());
        assertTrue(accounts.statistics().records(other,GameMode.CLASSIC,0,true).rows().isEmpty());
        var detail=accounts.statistics();
        assertEquals("HELP",detail.detail(player,hint).reason());
        assertEquals("KNOWN_BOARD",detail.detail(player,known).reason());
        assertEquals("UNDO",detail.detail(player,undo).reason());
        assertEquals("ADMIN_EXCLUDED",detail.detail(player,excluded).reason());
        assertEquals("LOST",detail.detail(player,loss).reason());
        assertEquals("ABANDONED",detail.detail(player,dropped).reason());
        assertEquals("RULES",detail.detail(player,malformed).reason());
        for (var id:List.of(practice,training)) assertEquals("PRACTICE",detail.detail(player,id).reason());
        assertThrows(SQLException.class,()->detail.detail(other,ranked));
        assertThrows(IllegalArgumentException.class,()->rank(GameMode.TRAINING,"BEGINNER",null,"",0));
        for (long limit:new long[]{90_000,120_000}) put(1,GameMode.TIME_ATTACK,"BEGINNER","WON",
                limit==90_000?1000:1,DAY_FROM,null,limit,presets.get("BEGINNER"),40,null,false);
        put(1,GameMode.TIME_ATTACK,"BEGINNER","WON",90_000,DAY_FROM,null,90_000,
                presets.get("BEGINNER"),40,null,false);
        put(1,GameMode.TIME_ATTACK,"BEGINNER","WON",10,DAY_FROM,null,90_000,
                presets.get("BEGINNER"),0,null,false);
        assertEquals(1000,rank(GameMode.TIME_ATTACK,"BEGINNER",null,"",0).page().rows().get(0).millis());
        assertEquals(1,dashboard(new Filter(GameMode.TRAINING,null,null,null,null,Eligibility.ALL,Bucket.DAY)).totals().wins());
    }

    @Test void verifiesNoGuessFromSeedAndOpeningBeforeRanking() throws Exception {
        var generated=Challenges.generate(presets.get("BEGINNER").withSeed(42),0,100,3000,()->false,n->{});
        assertNotNull(generated);
        var good=put(1,GameMode.NO_GUESS,"BEGINNER","WON",700,DAY_FROM,null,0,generated,0,null,false);
        var invalid=put(2,GameMode.NO_GUESS,"BEGINNER","WON",5,DAY_FROM,null,0,generated,-1,null,false);
        put(2,GameMode.NO_GUESS,"BEGINNER","WON",6,DAY_FROM,"HELP",0,generated,0,null,false);
        for (int i=0;i<32;i++) put(1,GameMode.NO_GUESS,"BEGINNER","WON",800+i,DAY_FROM,null,0,
                generated,0,null,false);
        assertEquals(0,scalar("SELECT count(*) FROM game_sessions WHERE no_guess_verified IS NOT NULL"));
        assertEquals(700,rank(GameMode.NO_GUESS,"BEGINNER",null,"",0).page().rows().get(0).millis());
        assertEquals(34,scalar("SELECT count(*) FROM game_sessions WHERE no_guess_verified IS NOT NULL"));
        assertEquals("NO_GUESS_UNVERIFIED",accounts.statistics().detail(other,invalid).reason());
        assertEquals(good,accounts.statistics().records(player,GameMode.NO_GUESS,0).rows().get(0).id());
    }

    @Test void dailySeparatesOfficialDatesAndComputesConsecutiveStreaks() throws Exception {
        for (int days:new int[]{-4,-3,-2,0}) {
            var date=MONDAY.plusDays(days);
            var challenge=makeDaily(date);
            put(1,GameMode.DAILY,"INTERMEDIATE","WON",100+days,DAY_FROM,null,0,
                    challenge.config(),challenge.start(),date,true);
        }
        var challenge=makeDaily(MONDAY);
        put(1,GameMode.DAILY,"INTERMEDIATE","WON",1,DAY_FROM,"DAILY_PRACTICE",0,
                challenge.config(),challenge.start(),MONDAY,false);
        put(2,GameMode.DAILY,"INTERMEDIATE","WON",2,DAY_FROM,null,0,
                challenge.config().withSeed(challenge.config().seed()+1),challenge.start(),MONDAY,true);
        assertEquals(100,rank(GameMode.DAILY,null,MONDAY,"",0).page().rows().get(0).millis());
        assertEquals(1,rank(GameMode.DAILY,null,MONDAY,"",0).page().rows().size());
        assertEquals(97,rank(GameMode.DAILY,null,MONDAY.minusDays(3),"",0).page().rows().get(0).millis());
        var reports=dashboard(Filter.all());
        assertEquals(4,reports.account().dailyWins());
        assertEquals(new Streak(1,3),reports.account().daily());
        assertEquals(4,accounts.statistics().records(player,GameMode.DAILY,0).rows().size());
    }

    @Test void adventureUsesIndependentRecordsAndRemovesExcludedContributions() throws Exception {
        var level=Campaign.route().get(0).level();
        accounts.games().campaign(player);
        long levelId=scalar("SELECT id FROM adventure_levels WHERE level_key='"+level.id()+"'");
        var star=adventure(1,levelId,1,3,300,10);
        var time=adventure(1,levelId,1,1,40,11);
        var moves=adventure(1,levelId,1,2,250,5);
        adventure(2,levelId,1,2,999,25);
        update("UPDATE user_level_progress SET wins=3,best_stars=3 WHERE user_id=1 AND level_key=?",level.id());
        var record=accounts.statistics().stages(player).get(0);
        assertEquals(star,record.starsGame());
        assertEquals(time,record.timeGame());
        assertEquals(moves,record.movesGame());
        assertEquals(3,record.stars());
        assertEquals(3,rank(GameMode.ADVENTURE,null,null,"",0).page().rows().get(0).stars());
        assertEquals(1,dashboard(Filter.all()).chapters().get(0).stages());
        update("UPDATE game_sessions SET rank_exclusion='reviewed' WHERE id=?",star);
        var table=rank(GameMode.ADVENTURE,null,null,"",0).page().rows();
        assertEquals(List.of(1,1),table.stream().map(Rank::place).toList());
        assertEquals(2,table.get(0).stars());
        assertEquals(moves,accounts.statistics().stages(player).get(0).starsGame());
    }

    @Test void rewardsGoldSpendingAndReplayUseIndependentPersistedFacts() throws Exception {
        var run=new GameRun(GameMode.CLASSIC,"BEGINNER",new Board(presets.get("BEGINNER").withSeed(42)),false,null,0);
        var writer=accounts.games().writer(player,run);
        run.execute(GameRun.Command.OPEN,0,0);
        var mines=BitSet.valueOf(Base64.getDecoder().decode(run.board().snapshot().layout()));
        for (int cell=0;cell<81;cell++) if (!mines.get(cell)) run.execute(GameRun.Command.OPEN,cell/9,cell%9);
        writer.save(run.archive());
        writer.save(run.archive());
        var report=dashboard(Filter.all());
        assertEquals(1,report.totals().games());
        var record=accounts.statistics().records(player,GameMode.CLASSIC,0).rows().get(0);
        assertEquals(run.header().id(),record.id());
        assertEquals(run.archive(),accounts.games().replay(player,record.id()));
        assertEquals(1,dashboard(Filter.all()).totals().games());
        update("UPDATE user_profiles SET gold=200 WHERE user_id=1");
        accounts.shop().buy(player,new com.minefield.dao.EconomyDao.Purchase(UUID.randomUUID(),"heal",1,100));
        var totals=dashboard(Filter.all());
        assertEquals(100,totals.account().balance());
        assertEquals(60,totals.account().earned());
        assertEquals(100,totals.account().spent());
        assertEquals(60,totals.ledger().stream().mapToLong(LedgerPoint::xp).sum());
        assertEquals(100,totals.ledger().stream().mapToLong(LedgerPoint::spent).sum());
    }

    @Test void migrationPreservesV005RowsAndDoesNotDuplicateThem() throws Exception {
        database=new Database(temp.resolve("v005.db"));
        try (var c=database.open();var sql=c.createStatement()) {
            for (String file:List.of("V001__schema.sql","V002__campaign.sql","V003__official_campaign.sql",
                    "V004__shop.sql","V005__progression.sql"))
                try (var in=Database.class.getResourceAsStream("/database/"+file)) {
                    for (String statement:new String(in.readAllBytes(),StandardCharsets.UTF_8).split("(?m)^-- @next\\h*\\r?$"))
                        sql.execute(statement.strip());
                }
            sql.execute("PRAGMA user_version=5");
        }
        openAccounts();
        var id=classic(1,"BEGINNER","WON",800,DAY_FROM,null);
        database.initialize();
        database.initialize();
        assertEquals(10,scalar("PRAGMA user_version"));
        assertEquals(23,scalar("SELECT count(*) FROM sqlite_master WHERE type='table'"));
        assertEquals(1,dashboard(Filter.all()).totals().games());
        assertEquals(id,accounts.statistics().records(player,GameMode.CLASSIC,0).rows().get(0).id());
    }

    @Test void reportReadsTwentyThousandFixturesThroughSqlAggregation() throws Exception {
        String id=classic(1,"BEGINNER","WON",1200,DAY_FROM,null);
        update("""
                WITH RECURSIVE numbers(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM numbers WHERE n<19999)
                INSERT INTO game_sessions(id,user_id,mode,difficulty,status,elapsed_ms,seed,rules_version,generator_version,
                    initial_json,rank_eligible,started_at,ended_at)
                SELECT 'sample-'||n,user_id,mode,difficulty,status,elapsed_ms+n,seed,rules_version,generator_version,
                       initial_json,rank_eligible,started_at,ended_at FROM numbers JOIN game_sessions g ON g.id=?
                """,id);
        dashboard(Filter.all());
        long start=System.nanoTime();
        var statistics=dashboard(Filter.all());
        long dashboardMs=(System.nanoTime()-start)/1_000_000;
        start=System.nanoTime();
        var ranking=rank(GameMode.CLASSIC,"BEGINNER",null,"",0);
        long ranksMs=(System.nanoTime()-start)/1_000_000;
        assertEquals(20000,statistics.totals().games());
        assertEquals(1200,ranking.page().rows().get(0).millis());
        assertEquals(1,ranking.page().rows().size());
        System.out.printf("9A_SQL_BENCHMARK rows=20000 dashboard=%dms leaderboard=%dms%n",dashboardMs,ranksMs);
    }

    @Test void assistedWinAppearsButOfficialWinTakesPriorityAndSearchKeepsRanks() throws Exception {
        char[] password="legacy-fixture-password".toCharArray();
        AccountFixtures.admin(database,"LegacyAdmin",password);
        var administrator=accounts.login("LegacyAdmin",password);
        int legacyId=Math.toIntExact(accounts.admin().actor(administrator).id());
        classic(legacyId,"BEGINNER","WON",10,DAY_FROM,null);
        classic(1,"BEGINNER","WON",110,DAY_FROM,"HELP");
        classic(1,"BEGINNER","LOST",50,DAY_FROM,null);
        classic(2,"BEGINNER","WON",200,DAY_FROM,null);
        classic(2,"BEGINNER","WON",90,DAY_FROM,"HELP");
        classic(1,"BEGINNER","WON",60,DAY_FROM,"ADMIN_EXCLUDED");
        var standings=rank(GameMode.CLASSIC,"BEGINNER",null,"",0);
        assertEquals(List.of(200L,110L),standings.page().rows().stream().map(Rank::millis).toList());
        assertNull(standings.page().rows().get(0).rejection());
        assertEquals("HELP",standings.page().rows().get(1).rejection());
        assertEquals(2,standings.ownPlace());
        assertEquals(2,rank(GameMode.CLASSIC,"BEGINNER",null,"Explorer",0).page().rows().get(0).place());
        var stats=dashboard(new Filter(GameMode.CLASSIC,"BEGINNER",null,null,null,Eligibility.ALL,Bucket.DAY));
        assertEquals(60L,stats.modes().get(0).bestWin());
    }

    private RankingPage rank(GameMode mode,String difficulty,LocalDate date,String search,int page)throws Exception {
        return accounts.leaderboard().list(player,new Ranking(mode,difficulty,date,search,page));
    }
    private Dashboard dashboard(Filter filter)throws Exception {return accounts.statistics().dashboard(player,filter);}
    private String classic(int owner,String difficulty,String state,long millis,String timestamp,String reason)throws Exception {
        return put(owner,GameMode.CLASSIC,difficulty,state,millis,timestamp,reason,0,presets.get(difficulty),0,null,false);
    }
    private String put(int owner,GameMode mode,String difficulty,String state,long millis,String stamp,String reason,
            long limit,BoardConfig config,int first,LocalDate day,boolean official)throws Exception {
        String id="session-"+ ++seq;
        String json=GameDao.JSON.toJson(Map.of("header",Map.of("limitMs",limit,"initial",Map.of("config",config)),
                "last",Map.of("first",first)));
        boolean terminal=Set.of("WON","LOST","ABANDONED").contains(state);
        update("""
                INSERT INTO game_sessions(id,user_id,mode,difficulty,status,elapsed_ms,seed,rules_version,generator_version,
                    initial_json,rank_eligible,rank_reason,started_at,ended_at,daily_day,official_attempt)
                VALUES(?,?,?,?,?,?,?,1,1,?,?,?,?,?,?,?)
                """,id,owner,mode.name(),difficulty,state,millis,config.seed(),json,reason==null?1:0,reason,stamp,
                terminal?stamp:null,day==null?null:day.toString(),official?1:0);
        return id;
    }
    private Challenges.Daily makeDaily(LocalDate date)throws Exception {
        var challenge=Challenges.daily(Clock.fixed(date.atStartOfDay(Challenges.ZONE).toInstant(),ZoneOffset.UTC),
                presets.get("INTERMEDIATE"));
        update("INSERT OR IGNORE INTO daily_challenges VALUES(?,?,?,?,?,1)",date.toString(),challenge.difficulty(),
                GameDao.JSON.toJson(challenge.config()),challenge.config().seed(),challenge.start());
        return challenge;
    }
    private String adventure(int owner,long level,int slot,int stars,int elapsed,int moves)throws Exception {
        String id="adventure-"+ ++seq;
        String result=GameDao.JSON.toJson(Map.of("slot",slot,"result",Map.of("moves",moves)));
        update("""
                INSERT INTO game_sessions(id,user_id,mode,status,elapsed_ms,seed,rules_version,generator_version,
                  initial_json,rank_reason,started_at,ended_at,level_id,campaign_edition,campaign_stars,campaign_result)
                VALUES(?,?,'ADVENTURE','WON',?,0,1,1,'{}','ADVENTURE',?,?,?,1,?,?)
                """,id,owner,elapsed,DAY_FROM,DAY_FROM,level,stars,result);
        return id;
    }
    private void update(String sql,Object... args)throws SQLException {
        try(var c=database.open()){GameDao.update(c,sql,args);}
    }
    private long scalar(String sql)throws SQLException {
        try(var c=database.open();var q=GameDao.query(c,sql);var r=q.executeQuery()){
            assertTrue(r.next());return r.getLong(1);
        }
    }
}
