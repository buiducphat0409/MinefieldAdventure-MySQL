package com.minefield.service;

import com.minefield.adventure.*;
import com.minefield.dao.AdventureDao;
import com.minefield.dao.GameDao;
import com.minefield.database.Database;
import com.minefield.engine.Board.State;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static com.minefield.adventure.AdventureLevel.Direction.*;
import static com.minefield.adventure.AdventureEngine.Action.MOVE;

class CampaignTest {
    @TempDir Path temp;
    Database db;
    GameService games;
    AccountService accounts;
    AccountService.Session who;
    final List<Campaign.Stage> route=Campaign.route();
    @BeforeEach void setup() throws Exception {
        db=new Database(temp.resolve("campaign.db")); db.initialize();
        accounts=new AccountService(db); accounts.create("Ranger","sample-pass-17".toCharArray(),false);
        who=accounts.login("Ranger","sample-pass-17".toCharArray()); games=accounts.games();
    }
    private GameService.AdventureOpened start(int index) throws Exception {
        return games.startAdventure(who,route.get(index).level());
    }
    private void solve(AdventureEngine game,long pace) {
        for(var dir:LevelValidator.validate(game.level(),false,100000,3000,()->false).path())
            assertTrue(game.act(MOVE,dir,game.elapsed()+pace));
        assertEquals(State.WON,game.state());
    }
    @Test void authorizationFailureAndAbandonLeaveNextLocked() throws Exception {
        assertEquals(java.util.stream.IntStream.rangeClosed(1,30).boxed().toList(),route.stream().map(Campaign.Stage::slot).toList());
        assertEquals(1,games.campaign(who).stream().filter(Campaign.Progress::unlocked).count());
        assertThrows(SQLException.class,()->start(1));
        assertThrows(AccountService.Rejected.class,()->games.campaign(null));
        var a=start(0); games.discardAdventure(who,a.writer().id());
        assertEquals(1,games.campaign(who).get(0).attempts());
        var timed=route.get(24).level();
        var run=new AdventureEngine(timed); run.advance(timed.seconds()*1000L);
        assertEquals(0,Campaign.stars(timed,run.result()));
        assertFalse(games.campaign(who).get(1).unlocked());
    }
    @Test void atomicVictoryRetriesAndRecordsAcrossLogin() throws Exception {
        var a=start(0); solve(a.game(),50);
        try(var c=db.open(); var s=c.createStatement()){
            s.execute("CREATE TRIGGER refuse_unlock BEFORE INSERT ON user_level_progress WHEN NEW.level_key='fern' BEGIN SELECT RAISE(ABORT,'test'); END");
        }
        assertThrows(SQLException.class,()->a.writer().save(a.game().archive()));
        assertEquals(State.PLAYING,games.loadAdventure(who,a.writer().id()).game().state());
        assertEquals(0,games.campaign(who).get(0).wins());
        try(var c=db.open(); var s=c.createStatement()){s.execute("DROP TRIGGER refuse_unlock");}
        a.writer().save(a.game().archive()); a.writer().save(a.game().archive());
        assertEquals(State.WON,games.replayAdventure(who,a.writer().id()).snapshot().state());
        var best=games.campaign(who).get(0);
        assertEquals(1,best.wins());assertEquals(3,best.stars());assertNotNull(best.firstWin());
        assertTrue(games.campaign(who).get(1).unlocked());assertFalse(games.campaign(who).get(2).unlocked());
        var b=start(0);
        for(var dir:List.of(SOUTH,SOUTH,EAST,EAST,WEST,WEST,NORTH,NORTH))
            assertTrue(b.game().act(MOVE,dir,b.game().elapsed()+200));
        solve(b.game(),200);b.writer().save(b.game().archive());
        assertEquals(1,Campaign.stars(b.game().level(),b.game().result()));
        var fresh=new AccountService(new Database(temp.resolve("campaign.db")));
        var saved=fresh.games().campaign(fresh.login("Ranger","sample-pass-17".toCharArray())).get(0);
        assertEquals(best.bestMs(),saved.bestMs()); assertEquals(best.bestMoves(),saved.bestMoves());
        assertEquals(best.firstWin(),saved.firstWin());assertEquals(3,saved.stars());
        assertEquals(2,saved.attempts());assertEquals(2,saved.wins());
        accounts.create("Other","sample-pass-17".toCharArray(),false);
        assertFalse(games.campaign(accounts.login("Other","sample-pass-17".toCharArray())).get(1).unlocked());
    }
    @Test void twoStarsAndLossUseActualPerLevelRules() throws Exception {
        for(int i=0;i<=12;i++){
            var a=start(i);
            if(i==12){
                var fail=start(i);
                for(int k=0;k<18;k++) fail.game().act(MOVE,k%2==0?EAST:WEST,k);
                assertEquals(State.LOST,fail.game().state());
                fail.writer().save(fail.game().archive());
                assertFalse(games.campaign(who).get(13).unlocked());
            }
            solve(a.game(),10);a.writer().save(a.game().archive());
        }
        var desert=route.get(12).level();
        var result=new AdventureEngine.Result(desert.id(),1,State.WON,AdventureEngine.Event.WON,100,14,1,2,
                desert.required().keySet(),desert.optional().keySet(),Set.of(),0,desert.reward());
        assertEquals(2,Campaign.stars(desert,result));
    }
    @Test void newLayoutKeepsTriggeredMineFlagClockAndFogAcrossReload() throws Exception {
        for(int i=0;i<28;i++){
            var a=start(i);solve(a.game(),10);a.writer().save(a.game().archive());
        }
        var a=start(28);
        var run=a.game();
        var map=run.level();
        // Dùng một nhánh thực của màn 29. Lần tìm này chỉ chọn fixture kiểm lưu mìn đã nổ.
        record Step(int cell,List<AdventureLevel.Direction> path){}
        var queue=new ArrayDeque<Step>();var seen=new HashSet<Integer>();
        queue.add(new Step(run.mission().cell(),List.of()));
        while(!queue.isEmpty()){
            var step=queue.remove();
            if(!seen.add(step.cell())) continue;
            if(map.tile(step.cell())=='*'){
                for(var d:step.path()) assertTrue(run.act(MOVE,d,run.elapsed()+300));
                break;
            }
            for(var d:AdventureLevel.Direction.values()){
                int to=map.step(step.cell(),d);
                if(to<0 || map.tile(to)=='#' || map.tile(to)=='D') continue;
                var path=new ArrayList<>(step.path());path.add(d);queue.add(new Step(to,path));
            }
        }
        assertTrue(run.observe(run.mission().cell()).triggered());
        assertEquals(map.hp()-map.damage(),run.hp());
        boolean flag=false;
        for(var d:AdventureLevel.Direction.values())
            if(run.act(AdventureEngine.Action.FLAG,d,run.elapsed())) {flag=true;break;}
        assertTrue(flag);run.act(AdventureEngine.Action.PAUSE,null,run.elapsed()+150);
        a.writer().save(run.archive());
        var loaded=games.loadAdventure(who,a.writer().id());
        assertEquals(run.archive(),loaded.game().archive());
        for(int cell=0;cell<map.size();cell++) assertEquals(run.observe(cell),loaded.game().observe(cell));
        loaded.game().act(AdventureEngine.Action.RESUME,null,run.elapsed());
        loaded.game().advance(map.seconds()*1000L);
        loaded.writer().save(loaded.game().archive());
        assertEquals(AdventureEngine.Event.LOST_TIME,games.replayAdventure(who,a.writer().id()).snapshot().reason());
        assertFalse(games.campaign(who).get(29).unlocked());
    }
    @Test void officialRouteAwardsExactlyNinetyAcrossSaveLoadAndReplay() throws Exception {
        int total=0;
        for(var stage:route){
            var opened=start(stage.slot()-1);
            var path=LevelValidator.threeStars(stage.level(),100000,3000,()->false).path();
            var playing=opened.game();
            for(int i=0;i<path.size();i++) {
                assertTrue(playing.act(MOVE,path.get(i),playing.elapsed()+1000));
                if(i==path.size()/2){
                    playing.act(AdventureEngine.Action.PAUSE,null,playing.elapsed());
                    opened.writer().save(playing.archive());
                    var snapshot=playing.archive();
                    opened=games.loadAdventure(who,opened.writer().id());
                    playing=opened.game();
                    assertEquals(snapshot,playing.archive());
                    for(int cell=0;cell<stage.level().size();cell++)
                        assertEquals(AdventureEngine.restore(snapshot).observe(cell),playing.observe(cell));
                    playing.act(AdventureEngine.Action.RESUME,null,playing.elapsed());
                }
            }
            var receipt=opened.writer().save(playing.archive());
            assertEquals(receipt,opened.writer().save(playing.archive()));
            assertTrue(receipt.firstWin()); assertEquals(3,receipt.gainedStars());
            assertEquals(stage.slot()%6==0,receipt.chapterCompleted());
            assertEquals(stage.slot()==30,receipt.campaignCompleted());
            assertEquals(playing.archive(),games.replayAdventure(who,opened.writer().id()));
            total+=3;
            var map=games.campaign(who);
            assertEquals(total,map.stream().mapToInt(Campaign.Progress::stars).sum());
            assertEquals(Math.min(stage.slot()+1,30),map.stream().filter(Campaign.Progress::unlocked).count());
        }
        assertEquals(90,total);
    }
    @Test void migratesTrialRecordsAndRestrictsOldSlotsWithoutLosingTheirJournal() throws Exception {
        var old=new Database(temp.resolve("trial.db"));
        try(var c=old.open();var sql=c.createStatement()){
            for(String file:List.of("V001__schema.sql","V002__campaign.sql")){
                try(var in=Database.class.getResourceAsStream("/database/"+file)){
                    for(String statement:new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8)
                            .split("(?m)^-- @next\\h*\\r?$")) sql.execute(statement.strip());
                }
            }
            sql.execute("PRAGMA user_version=2");
        }
        var auth=new AccountService(old);
        auth.create("Veteran","sample-pass-17".toCharArray(),false);
        var signed=auth.login("Veteran","sample-pass-17".toCharArray());
        var slot=UUID.randomUUID().toString();
        var archive=new AdventureEngine(route.get(6).level());
        archive.act(MOVE,SOUTH,123);archive.act(AdventureEngine.Action.PAUSE,null,321);
        String history=UUID.randomUUID().toString();
        var victory=new AdventureEngine(route.get(24).level());solve(victory,100);
        try(var c=old.open();var sql=c.createStatement()){
            long user=auth.activeId(c,signed);
            for(int i=0;i<30;i+=6){
                var l=route.get(i).level();
                GameDao.update(c,"INSERT INTO adventure_worlds(id,position,name) VALUES(?,?,?)",l.world(),l.world(),l.id());
                GameDao.update(c,"INSERT INTO adventure_levels(id,world_id,level_key,version,position,name,map_json,active) VALUES(?,?,?,1,1,?,?,1)",
                        i+1,l.world(),l.id(),l.nameVi(),new com.google.gson.Gson().toJson(l));
                GameDao.update(c,"INSERT INTO user_level_progress(user_id,level_key,last_level_id,unlocked,attempts,wins,best_stars,best_ms,best_moves) VALUES(?,?,?,1,3,2,3,2000,20)",
                        user,l.id(),i+1);
            }
            AdventureDao.write(c,user,slot,archive.archive(),0,0);
            AdventureDao.write(c,user,history,victory.archive(),0,0);
            GameDao.update(c,"UPDATE game_sessions SET level_id=7 WHERE id=?",slot);
            GameDao.update(c,"UPDATE game_sessions SET level_id=25,campaign_stars=2 WHERE id=?",history);
            sql.execute("CREATE TRIGGER reject_trial BEFORE UPDATE ON user_level_progress BEGIN SELECT RAISE(ABORT,'test migration'); END");
            assertThrows(SQLException.class,old::initialize);
            try(var r=sql.executeQuery("PRAGMA user_version")){assertTrue(r.next());assertEquals(2,r.getInt(1));}
            sql.execute("DROP TRIGGER reject_trial");
        }
        old.initialize();old.initialize();
        signed=auth.login("Veteran","sample-pass-17".toCharArray());
        var api=auth.games();
        var map=api.campaign(signed);
        assertEquals(1,map.stream().filter(Campaign.Progress::unlocked).count());
        assertEquals(0,map.stream().mapToInt(Campaign.Progress::stars).sum());
        assertEquals(victory.archive(),api.replayAdventure(signed,history));
        assertEquals(archive.archive(),api.replayAdventure(signed,slot));
        var owner=signed;
        assertThrows(SQLException.class,()->api.loadAdventure(owner,slot));
        for(int i=0;i<6;i++){
            var a=api.startAdventure(owner,route.get(i).level());solve(a.game(),10);a.writer().save(a.game().archive());
        }
        var restored=api.loadAdventure(owner,slot);assertFalse(restored.writer().campaign());
        assertEquals(archive.archive(),restored.game().archive());
        restored.game().act(AdventureEngine.Action.RESUME,null,321);
        restored.writer().save(restored.game().archive());
        assertFalse(api.campaign(owner).get(7).unlocked());
        try(var c=old.open();var sql=c.createStatement();
                var r=sql.executeQuery("SELECT count(*),sum(best_stars),sum(wins),sum(best_ms),sum(best_moves) FROM user_level_progress WHERE level_key LIKE 'trial:%'")){
            assertTrue(r.next());assertEquals(5,r.getInt(1));assertEquals(15,r.getInt(2));assertEquals(10,r.getInt(3));
            assertEquals(10000,r.getInt(4));assertEquals(100,r.getInt(5));
        }
    }
    @Test void migratesActualV001SessionWithoutCampaignCredit() throws Exception {
        var old=new Database(temp.resolve("old.db"));
        try(var in=Database.class.getResourceAsStream("/database/V001__schema.sql");var c=old.open();var s=c.createStatement()){
            for(String sql:new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).split("(?m)^-- @next\\h*\\r?$")) s.execute(sql.strip());
            s.execute("PRAGMA user_version=1");
        }
        var auth=new AccountService(old);auth.create("Legacy","sample-pass-17".toCharArray(),false);
        var signed=auth.login("Legacy","sample-pass-17".toCharArray());
        String id=UUID.randomUUID().toString(); var game=new AdventureEngine(route.get(6).level());
        try(var c=old.open()){AdventureDao.write(c,auth.activeId(c,signed),id,game.archive(),0,0);}
        old.initialize();
        var api=auth.games();var loaded=api.loadAdventure(signed,id);
        assertEquals(game.archive(),loaded.game().archive());
        solve(loaded.game(),1);loaded.writer().save(loaded.game().archive());
        assertEquals(State.WON,api.replayAdventure(signed,id).snapshot().state());
        assertFalse(api.campaign(signed).get(1).unlocked());
    }
}
