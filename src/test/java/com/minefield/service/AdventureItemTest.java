package com.minefield.service;

import com.minefield.adventure.AdventureEngine;
import com.minefield.adventure.AdventureEngine.Item;
import com.minefield.adventure.AdventureEngine.ItemRequest;
import com.minefield.adventure.Campaign;
import com.minefield.adventure.AdventureLevel;
import com.minefield.dao.AdventureDao;
import com.minefield.adventure.LevelValidator;
import com.minefield.dao.EconomyDao.Purchase;
import com.minefield.dao.GameDao;
import com.minefield.database.Database;
import com.minefield.engine.Board.State;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.io.TempDir;
import static com.minefield.adventure.AdventureEngine.Action.*;
import static com.minefield.adventure.AdventureLevel.Direction.*;
import static org.junit.jupiter.api.Assertions.*;

class AdventureItemTest {
    @TempDir Path temp;
    Database db;
    AccountService accounts;
    AccountService.Session player;
    GameService games;
    private static final char[] PASSWORD="test-item-only".toCharArray();

    @BeforeEach void setup() throws Exception {
        db=new Database(temp.resolve("items.db"));
        db.initialize();
        accounts=new AccountService(db);
        accounts.create("Medic",PASSWORD,false);
        player=accounts.login("Medic",PASSWORD);
        games=accounts.games();
        var reward=fresh();
        for(var dir:LevelValidator.threeStars(reward.game().level(),1000,3000,()->false).path())
            reward.game().act(MOVE,dir,0);
        reward.writer().save(reward.game().archive());
        accounts.shop().buy(player,new Purchase(UUID.randomUUID(),"heal",1,100));
    }

    private GameService.AdventureOpened fresh() throws Exception {
        return games.startAdventure(player,Campaign.route().get(0).level());
    }

    private GameService.AdventureOpened injured() throws Exception {
        var open=fresh();
        for(var d:List.of(SOUTH,SOUTH,EAST,EAST)) assertTrue(open.game().act(MOVE,d,100));
        assertEquals(2,open.game().hp());
        open.writer().save(open.game().archive());
        return open;
    }

    private static ItemRequest potion(GameService.AdventureOpened open) {
        return open.writer().itemRequest(Item.HEAL,UUID.randomUUID(),-1);
    }

    private void reject(String expected, GameService.AdventureOpened open, ItemRequest request) {
        var before=open.game().archive();
        assertEquals(expected,assertThrows(AccountService.Rejected.class,
                ()->open.writer().useItem(request,before,before.snapshot().elapsed())).getMessage());
        assertEquals(before,open.game().archive());
    }

    private int logCount() throws SQLException {
        try(var c=db.open();var q=GameDao.query(c,"SELECT count(*) FROM item_usage_logs");var row=q.executeQuery()){
            assertTrue(row.next());return row.getInt(1);
        }
    }

    @Test void consumesOnceAndRestoresHealWithoutReplenishingInventory() throws Exception {
        var open=injured();
        var original=open.game().archive();
        var request=potion(open);
        var used=open.writer().useItem(request,original,110);
        assertEquals(3,used.game().hp());
        assertEquals(2,open.game().hp());
        assertEquals(open.game().moves(),used.game().moves());
        assertEquals(0,used.owned());
        assertEquals(1,logCount());
        assertEquals(used.game().archive(),open.writer().useItem(request,original,110).game().archive());
        assertEquals(1,logCount());
        var mismatch=new ItemRequest(request.sessionId(),request.eventId(),Item.HEAL,0,request.expectedRevision());
        reject("adv.item.duplicate",open,mismatch);
        assertThrows(SQLException.class,()->open.writer().save(original));

        var reopened=new AccountService(db);
        var signed=reopened.login("Medic",PASSWORD);
        var restored=reopened.games().loadAdventure(signed,open.writer().id());
        assertEquals(used.game().archive(),restored.game().archive());
        assertEquals(0,restored.writer().itemQuantity(Item.HEAL));
        var replay=reopened.games().replayAdventure(signed,open.writer().id());
        assertEquals(restored.game().snapshot(),AdventureEngine.restore(replay).snapshot());
        assertEquals(1,replay.snapshot().assists());
        assertEquals(0,restored.writer().itemQuantity(Item.HEAL));
        assertEquals(1,logCount());
        var empty=injured();
        reject("adv.item.empty",empty,potion(empty));
    }

    @Test void validatesFullPausedTerminalModeAndOwner() throws Exception {
        var full=fresh();
        reject("adv.item.full",full,potion(full));
        var open=injured();
        open.game().act(PAUSE,null,111);open.writer().save(open.game().archive());
        reject("adv.item.state",open,potion(open));
        open.game().act(RESUME,null,111);open.game().act(ABANDON,null,115);open.writer().save(open.game().archive());
        reject("adv.item.state",open,potion(open));
        var won=fresh();
        for(var dir:LevelValidator.validate(won.game().level(),false,1000,3000,()->false).path())
            won.game().act(MOVE,dir,100);
        won.writer().save(won.game().archive());
        reject("adv.item.state",won,potion(won));
        // Ván Adventure v1 độc lập có giới hạn giờ, giống một bản lưu cũ.
        var timedLevel=new AdventureLevel(1,"timed",1,1,"Thử","Test",1,3,List.of("S*X"),
                3,1,0,1,0,Map.of(AdventureLevel.Goal.EXIT,1),Map.of(),Map.of(),5,"fixture","test");
        var timed=new AdventureEngine(timedLevel);
        String timedId=UUID.randomUUID().toString();
        try(var c=db.open()){AdventureDao.write(c,accounts.activeId(c,player),timedId,timed.archive(),0,0);}
        var lost=games.loadAdventure(player,timedId);
        lost.game().act(MOVE,EAST,100);
        lost.game().advance(1000);
        assertEquals(State.LOST,lost.game().state());
        lost.writer().save(lost.game().archive());
        reject("adv.item.state",lost,potion(lost));
        var classic=new com.minefield.engine.GameRun(com.minefield.engine.GameMode.CLASSIC,"BEGINNER",
                new com.minefield.engine.Board(new com.minefield.dao.DifficultyDao(db).presets().get("BEGINNER")),
                false,null,0);
        games.writer(player,classic).save(classic.archive());
        assertThrows(SQLException.class,()->games.loadAdventure(player,classic.header().id()));
        var other=injured();
        reject("adv.item.stale",other,potion(full));
        var unsupportedTarget=other.writer().itemRequest(Item.SHIELD,UUID.randomUUID(),0);
        reject("adv.item.invalid",other,unsupportedTarget);
        accounts.create("Elsewhere",PASSWORD,false);
        var stranger=accounts.login("Elsewhere",PASSWORD);
        assertThrows(SQLException.class,()->games.loadAdventure(stranger,other.writer().id()));
        assertThrows(AccountService.Rejected.class,()->games.loadAdventure(null,other.writer().id()));
        try(var c=db.open()){GameDao.update(c,"UPDATE users SET locked=1 WHERE username='Medic'");}
        assertThrows(AccountService.Rejected.class,()->other.writer().useItem(potion(other),other.game().archive(),120));
        assertEquals(0,logCount());
    }

    @Test void failureWritingSnapshotRollsBackLogStockJournalAndLeavesWriterUsable() throws Exception {
        var open=injured();
        var before=open.game().archive();
        var request=potion(open);
        try(var c=db.open();var stmt=c.createStatement()){
            stmt.execute("CREATE TRIGGER fail_item_snapshot BEFORE UPDATE ON saved_games BEGIN SELECT RAISE(ABORT,'test snapshot'); END");
        }
        assertThrows(SQLException.class,()->open.writer().useItem(request,before,110));
        assertEquals(before,open.game().archive());
        assertEquals(before,games.loadAdventure(player,open.writer().id()).game().archive());
        assertEquals(1,open.writer().itemQuantity(Item.HEAL));
        assertEquals(0,logCount());
        try(var c=db.open();var stmt=c.createStatement()){stmt.execute("DROP TRIGGER fail_item_snapshot");}
        assertEquals(3,open.writer().useItem(request,before,110).game().hp());
        assertEquals(1,logCount());
    }

    @Test void twoSessionsCompetingForLastPotionCommitOnlyOneEffect() throws Exception {
        var first=injured();
        var second=injured();
        var gate=new CountDownLatch(1);
        var pool=Executors.newFixedThreadPool(2);
        try {
            var a=pool.submit(()->tryPotion(first,gate));
            var b=pool.submit(()->tryPotion(second,gate));
            gate.countDown();
            assertEquals(1,a.get()+b.get());
        } finally {
            pool.shutdownNow();
        }
        int hp1=games.loadAdventure(player,first.writer().id()).game().hp();
        int hp2=games.loadAdventure(player,second.writer().id()).game().hp();
        assertEquals(5,hp1+hp2);
        assertEquals(0,first.writer().itemQuantity(Item.HEAL));
        assertEquals(1,logCount());
    }

    private int tryPotion(GameService.AdventureOpened open, CountDownLatch gate) throws Exception {
        gate.await();
        try {
            open.writer().useItem(potion(open),open.game().archive(),110);
            return 1;
        } catch(AccountService.Rejected rejection) {
            assertEquals("adv.item.empty",rejection.getMessage());
            return 0;
        }
    }

    @ParameterizedTest
    @EnumSource(value=Item.class,names="HEAL",mode=EnumSource.Mode.EXCLUDE)
    void eachAdditionalItemCommitsExactlyOnceAndRollsBackOnSnapshotFailure(Item item) throws Exception {
        String code=switch (item) {
            case EXTRA_TIME -> "extra-time";
            default -> item.name().toLowerCase(java.util.Locale.ROOT);
        };
        fundPurchase(code);
        var level=new AdventureLevel(1,"item-fixture",1,1,"Thử","Fixture",2,3,List.of("S*X","T.."),
                3,1,0,60,1,Map.of(AdventureLevel.Goal.EXIT,1),Map.of(),Map.of(),5,"fixture","test");
        var game=new AdventureEngine(level);
        String session=UUID.randomUUID().toString();
        try(var c=db.open()){AdventureDao.write(c,accounts.activeId(c,player),session,game.archive(),0,0);}
        var open=games.loadAdventure(player,session);
        if(item==Item.UNDO){
            open.game().act(MOVE,SOUTH,5);
            open.writer().save(open.game().archive());
        }
        var original=open.game().archive();
        var request=open.writer().itemRequest(item,UUID.randomUUID(),-1);
        var bad=open.writer().itemRequest(item,UUID.randomUUID(),4);
        reject("adv.item.invalid",open,bad);
        assertEquals(1,open.writer().itemQuantity(item));
        try(var c=db.open();var stmt=c.createStatement()){
            stmt.execute("CREATE TRIGGER fail_effect BEFORE UPDATE ON saved_games BEGIN SELECT RAISE(ABORT,'test effect'); END");
        }
        assertThrows(SQLException.class,()->open.writer().useItem(request,original,10));
        assertEquals(original,games.loadAdventure(player,session).game().archive());
        assertEquals(1,open.writer().itemQuantity(item));
        assertEquals(0,logCount());
        try(var c=db.open();var stmt=c.createStatement()){stmt.execute("DROP TRIGGER fail_effect");}
        var used=open.writer().useItem(request,original,10);
        assertEquals(0,used.owned());
        assertEquals(3,used.game().archive().format());
        assertEquals(Map.of(item,1),used.game().result().itemsUsed());
        assertEquals(used.game().archive(),open.writer().useItem(request,original,10).game().archive());
        assertEquals(original,open.game().archive());
        var reloaded=games.loadAdventure(player,session);
        assertEquals(used.game().archive(),reloaded.game().archive());
        assertEquals(0,reloaded.writer().itemQuantity(item));
        assertEquals(used.game().archive(),games.replayAdventure(player,session));
        assertEquals(1,logCount());
        assertEquals(40,accounts.shop().balance(player));
    }

    private void fundPurchase(String code) throws Exception {
        long price=accounts.shop().overview(player).items().stream().filter(i->i.code().equals(code))
                .findFirst().orElseThrow().price();
        try(var c=db.open()){GameDao.update(c,"UPDATE user_profiles SET gold=gold+? WHERE user_id=?",price,accounts.activeId(c,player));}
        accounts.shop().buy(player,new Purchase(UUID.randomUUID(),code,1,price));
    }

    @Test void abruptJvmStopBeforeCommitRollsBackAndAfterCommitSurvives() throws Exception {
        var open=injured();
        var before=open.game().archive();
        for(String phase:List.of("before","after")){
            var launcher=ProcessHandle.current().info().command().orElseThrow();
            String classpath=System.getProperty("surefire.test.class.path",System.getProperty("java.class.path"));
            var child=new ProcessBuilder(launcher,"-Dfile.encoding=UTF-8","-cp",classpath,Crash.class.getName(),
                    temp.resolve("items.db").toString(),open.writer().id(),phase).redirectErrorStream(true)
                    .redirectOutput(temp.resolve(phase+".log").toFile()).start();
            try {
                assertTrue(child.waitFor(15,java.util.concurrent.TimeUnit.SECONDS));
                assertEquals(0,child.exitValue(),()->{
                    try { return java.nio.file.Files.readString(temp.resolve(phase+".log")); }
                    catch(java.io.IOException e){ return e.toString(); }
                });
            } finally {
                if(child.isAlive())child.destroyForcibly();
            }
            var reopened=games.loadAdventure(player,open.writer().id());
            if(phase.equals("before")){
                assertEquals(before,reopened.game().archive());
                assertEquals(1,reopened.writer().itemQuantity(Item.HEAL));
                assertEquals(0,logCount());
            }else{
                assertEquals(3,reopened.game().hp());
                assertEquals(0,reopened.writer().itemQuantity(Item.HEAL));
                assertEquals(1,logCount());
            }
        }
    }

    public static final class Crash {
        public static void main(String[] args) throws Exception {
            var db=new Database(Path.of(args[0]));
            var auth=new AccountService(db);
            var session=auth.login("Medic",PASSWORD);
            var open=auth.games().loadAdventure(session,args[1]);
            if(args[2].equals("before")){
                var c=db.open();
                c.createStatement().execute("BEGIN IMMEDIATE");
                long owner=auth.activeId(c,session);
                GameDao.update(c,"UPDATE user_inventory SET quantity=quantity-1 WHERE user_id=? AND item_code='heal'",owner);
                GameDao.update(c,"INSERT INTO item_usage_logs(id,user_id,session_id,item_code,effect_json) VALUES(?,?,?,'heal','{}')",
                        UUID.randomUUID().toString(),owner,args[1]);
                GameDao.update(c,"UPDATE saved_games SET revision=revision+1 WHERE session_id=?",args[1]);
            }else{
                open.writer().useItem(potion(open),open.game().archive(),110);
            }
            Runtime.getRuntime().halt(0);
        }
    }

    @Test void cosmeticsPersistPerAccountAndKeepGoldAndQuantity() throws Exception {
        assertThrows(AccountService.Rejected.class,()->accounts.shop().equip(player,"outfit-ranger",true));
        assertThrows(AccountService.Rejected.class,()->accounts.shop().equip(player,"heal",true));
        fundPurchase("outfit-ranger");
        fundPurchase("theme-dusk");
        for(String code:List.of("outfit-ranger","theme-dusk")){
            accounts.shop().equip(player,code,true);
            accounts.shop().equip(player,code,true);
        }
        var otherAuth=new AccountService(db);
        var reopened=otherAuth.login("Medic",PASSWORD);
        assertEquals(2,otherAuth.shop().overview(reopened).items().stream().filter(i->i.equipped() && i.owned()==1).count());
        assertEquals(40,otherAuth.shop().balance(reopened));
        otherAuth.shop().equip(reopened,"theme-dusk",false);
        assertEquals(1,otherAuth.shop().overview(reopened).items().stream().filter(i->i.equipped()).count());
        var other=registerOther();
        assertThrows(AccountService.Rejected.class,()->accounts.shop().equip(other,"outfit-ranger",true));
        assertEquals(0,accounts.shop().overview(other).items().stream().filter(i->i.equipped()).count());
    }

    private AccountService.Session registerOther() throws Exception {
        accounts.create("Other",PASSWORD,false);
        return accounts.login("Other",PASSWORD);
    }

    @Test void staleWriterAndOrdinarySaveCannotApplyUnpaidEffects() throws Exception {
        var open=injured();
        var stale=games.loadAdventure(player,open.writer().id());
        var archived=open.game().archive();
        var staged=AdventureEngine.restore(archived);
        assertTrue(staged.useItem(new AdventureEngine.ItemUse(UUID.randomUUID(),Item.HEAL,-1),110));
        assertThrows(SQLException.class,()->open.writer().save(staged.archive()));
        assertEquals(1,open.writer().itemQuantity(Item.HEAL));
        var used=open.writer().useItem(potion(open),archived,110);
        reject("adv.item.stale",stale,potion(stale));
        assertThrows(SQLException.class,()->stale.writer().save(stale.game().archive()));
        assertEquals(used.game().archive(),games.loadAdventure(player,open.writer().id()).game().archive());
        assertEquals(1,logCount());
    }
}
