package com.minefield.service;

import com.minefield.adventure.AdventureEngine;
import com.minefield.adventure.Campaign;
import com.minefield.adventure.LevelValidator;
import com.minefield.dao.DifficultyDao;
import com.minefield.dao.EconomyDao.Purchase;
import com.minefield.dao.GameDao;
import com.minefield.database.Database;
import com.minefield.engine.Board;
import com.minefield.engine.GameMode;
import com.minefield.engine.GameRun;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.BitSet;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ShopServiceTest {
    @TempDir Path temp;
    Database db;
    AccountService accounts;
    AccountService.Session player;
    ShopService shop;
    static final char[] PASSWORD="example-only-040".toCharArray();

    @BeforeEach void setup() throws Exception {
        db=new Database(temp.resolve("shop.db"));
        db.initialize();
        accounts=new AccountService(db);
        player=register(accounts,"Explorer");
        shop=accounts.shop();
    }

    private static AccountService.Session register(AccountService auth,String name) throws Exception {
        auth.create(name,PASSWORD,false);
        return auth.login(name,PASSWORD);
    }
    private static Purchase purchase(String item,int quantity,long price){
        return new Purchase(UUID.randomUUID(),item,quantity,price);
    }
    private long owned(AccountService.Session session,String code) throws Exception {
        return shop.overview(session).items().stream().filter(i->i.code().equals(code)).findFirst().orElseThrow().owned();
    }
    private void sql(String statement,Object... params) throws Exception {
        try(var c=db.open()){GameDao.update(c,statement,params);}
    }
    private void gold(long amount) throws Exception {
        sql("UPDATE user_profiles SET gold=? WHERE display_name='Explorer'",amount);
    }
    private void reject(String key,Purchase sale) {
        assertEquals(key,assertThrows(AccountService.Rejected.class,()->shop.buy(player,sale)).getMessage());
    }

    @Test void buysOnlyOnceAndReadsLedgerAfterRestart() throws Exception {
        gold(500);
        var sale=purchase("heal",2,100);
        assertEquals(8,shop.overview(player).items().size());
        assertEquals(300,shop.buy(player,sale).gold());
        assertEquals(300,shop.buy(player,sale).gold());
        assertEquals(2,owned(player,"heal"));
        reject("shop.duplicate",new Purchase(sale.id(),"heal",3,100));
        var fresh=new AccountService(new Database(temp.resolve("shop.db")));
        var logged=fresh.login("Explorer",PASSWORD);
        var ledger=fresh.shop().history(logged,0);
        assertEquals(300,ledger.gold());
        assertEquals(1,ledger.entries().size());
        assertEquals(-200,ledger.entries().get(0).goldDelta());
        assertEquals(sale.id().toString(),ledger.entries().get(0).id());
        assertEquals(2,fresh.shop().overview(logged).items().stream().filter(i->i.code().equals("heal")).findFirst().orElseThrow().owned());
    }

    @Test void rejectsBadQuantityQuoteOverflowStockAndOverdraft() throws Exception {
        reject("shop.insufficient",purchase("heal",1,100));
        reject("shop.invalid",purchase("heal",0,100));
        reject("shop.invalid",purchase("heal",100,100));
        reject("shop.changed",purchase("heal",1,99));
        reject("shop.decorLimit",purchase("outfit-ranger",2,500));
        gold(500);
        shop.buy(player,purchase("outfit-ranger",1,500));
        reject("shop.decorLimit",purchase("outfit-ranger",1,500));
        sql("UPDATE shop_items SET active=0 WHERE item_code='outfit-ranger'");
        reject("shop.unavailable",purchase("outfit-ranger",1,500));
        assertEquals(1,owned(player,"outfit-ranger"));
        sql("UPDATE shop_items SET price=? WHERE item_code='heal'",Long.MAX_VALUE);
        reject("shop.invalid",purchase("heal",2,Long.MAX_VALUE));
        assertEquals(0,shop.balance(player));
        assertEquals(1,shop.history(player,0).entries().size());
    }

    @Test void ledgerPaginatesPurchasesInStableOrder() throws Exception {
        gold(3000);
        for(int i=0;i<26;i++) shop.buy(player,purchase("heal",1,100));
        var first=shop.history(player,0);
        var second=shop.history(player,1);
        assertEquals(25,first.entries().size());
        assertTrue(first.hasNext());
        assertEquals(1,second.entries().size());
        assertFalse(second.hasNext());
        assertFalse(first.entries().contains(second.entries().get(0)));
        assertEquals(26,owned(player,"heal"));
        assertEquals(400,second.gold());
    }

    @Test void inventoryAndBalanceRollBackIfLedgerWriteFails() throws Exception {
        gold(150);
        var sale=purchase("heal",1,100);
        sql("CREATE TRIGGER fail_purchase BEFORE INSERT ON transactions BEGIN SELECT RAISE(ABORT,'ledger test'); END");
        assertThrows(SQLException.class,()->shop.buy(player,sale));
        assertEquals(150,shop.balance(player));
        assertEquals(0,owned(player,"heal"));
        assertTrue(shop.history(player,0).entries().isEmpty());
        sql("DROP TRIGGER fail_purchase");
        assertEquals(50,shop.buy(player,sale).gold());
    }

    @Test void concurrentWritersCannotOverdrawOrConsumeTwoCopiesOfSameRequest() throws Exception {
        try(var pool=new PurchaseWorkers()) {
            gold(150);
            assertEquals(1,pool.buyBoth(purchase("heal",1,100),purchase("heal",1,100)));
            assertEquals(50,shop.balance(player));
            assertEquals(1,owned(player,"heal"));
            gold(200);
            var retry=purchase("heal",1,100);
            assertEquals(2,pool.buyBoth(retry,retry));
            assertEquals(100,shop.balance(player));
            assertEquals(2,owned(player,"heal"));
            assertEquals(2,shop.history(player,0).entries().size());
        }
    }

    private final class PurchaseWorkers implements AutoCloseable {
        private final java.util.concurrent.ExecutorService workers=Executors.newFixedThreadPool(2);
        int buyBoth(Purchase first,Purchase second) throws Exception {
            var gate=new CountDownLatch(1);
            var a=workers.submit(()->buyAfter(gate,first));
            var b=workers.submit(()->buyAfter(gate,second));
            gate.countDown();
            return a.get()+b.get();
        }
        int buyAfter(CountDownLatch gate,Purchase request) throws Exception {
            gate.await();
            try { shop.buy(player,request); return 1; }
            catch(AccountService.Rejected rejection){
                assertEquals("shop.insufficient",rejection.getMessage());
                return 0;
            }
        }
        @Override public void close() { workers.shutdownNow(); }
    }

    @Test void rejectsGuestsOtherIssuersLockedAccountsAndBorrowedPurchaseIds() throws Exception {
        var other=register(accounts,"Other");
        assertThrows(AccountService.Rejected.class,()->shop.overview(null));
        assertThrows(AccountService.Rejected.class,()->shop.buy(null,purchase("heal",1,100)));
        var outsider=new AccountService(db);
        assertThrows(AccountService.Rejected.class,()->outsider.shop().history(player,0));
        gold(300);
        var sale=purchase("heal",1,100);
        shop.buy(player,sale);
        sql("UPDATE user_profiles SET gold=300 WHERE display_name='Other'");
        assertEquals("shop.duplicate",assertThrows(AccountService.Rejected.class,()->shop.buy(other,sale)).getMessage());
        assertEquals(300,shop.balance(other));
        assertEquals(0,owned(other,"heal"));
        assertTrue(shop.history(other,0).entries().isEmpty());
        sql("UPDATE users SET locked=1 WHERE username='Explorer'");
        assertThrows(AccountService.Rejected.class,()->shop.history(player,0));
        assertThrows(AccountService.Rejected.class,()->shop.buy(player,sale));
        accounts.logout(other);
        assertThrows(AccountService.Rejected.class,()->shop.balance(other));
    }

    @Test void adventureRewardCommitsWithCampaignOnceAndSupportsSaveLoadReplay() throws Exception {
        var games=accounts.games();
        var level=Campaign.route().get(0).level();
        var started=games.startAdventure(player,level);
        String id=started.writer().id();
        var route=LevelValidator.threeStars(level,1000,3000,()->false).path();
        started.game().act(AdventureEngine.Action.MOVE,route.get(0),1000);
        started.writer().save(started.game().archive());
        var reloaded=games.loadAdventure(player,id);
        assertEquals(0,shop.balance(player));
        for(var d:route.subList(1,route.size())) reloaded.game().act(AdventureEngine.Action.MOVE,d,reloaded.game().elapsed()+1000);
        sql("CREATE TRIGGER fail_reward BEFORE INSERT ON reward_claims BEGIN SELECT RAISE(ABORT,'reward test'); END");
        assertThrows(SQLException.class,()->reloaded.writer().save(reloaded.game().archive()));
        assertEquals(Board.State.PLAYING,games.loadAdventure(player,id).game().state());
        assertFalse(games.campaign(player).get(1).unlocked());
        sql("DROP TRIGGER fail_reward");
        reloaded.writer().save(reloaded.game().archive());
        shop.buy(player,purchase("heal",1,100));
        reloaded.writer().save(reloaded.game().archive());
        assertEquals(Board.State.WON,games.replayAdventure(player,id).snapshot().state());
        var again=games.startAdventure(player,level);
        for(var d:route) again.game().act(AdventureEngine.Action.MOVE,d,again.game().elapsed()+1000);
        again.writer().save(again.game().archive());
        assertEquals(40,shop.balance(player));
        assertEquals(1,owned(player,"heal"));
        assertEquals(2,shop.history(player,0).entries().size());
        assertEquals(175,accounts.profile(player).xp());
    }

    @Test void boardVictoryGoldAndDailyPracticeHaveAnIndependentDailyLimit() throws Exception {
        var games=accounts.games();
        var preset=new DifficultyDao(db).presets().get("BEGINNER");
        for(var mode:new GameMode[]{GameMode.CLASSIC,GameMode.CUSTOM,GameMode.CLASSIC}){
            var run=new GameRun(mode,"BEGINNER",new Board(preset.withSeed(142)),false,null,0);
            var writer=games.writer(player,run);
            run.execute(GameRun.Command.OPEN,0,0);
            if(shop.balance(player)>0) run.disqualify("KNOWN_BOARD");
            solveBoard(run);
            writer.save(run.archive());
            writer.save(run.archive());
            games.replay(player,run.header().id());
            assertEquals(60,shop.balance(player));
        }
        var dailyClock=Clock.fixed(Instant.parse("2026-11-25T10:00:00Z"),ZoneOffset.UTC);
        for(int i=0;i<3;i++){
            var day=games.daily(player,dailyClock,preset);
            solveBoard(day.game());
            day.writer().save(day.game().archive());
            assertEquals(i==0?180:240,shop.balance(player));
        }
        assertEquals(3,shop.history(player,0).entries().size());
        for(var mode:new GameMode[]{GameMode.NO_GUESS,GameMode.TIME_ATTACK}){
            long before=shop.balance(player);
            var run=new GameRun(mode,"BEGINNER",new Board(preset.withSeed(143)),false,null,
                    mode==GameMode.TIME_ATTACK?90_000:0);
            var writer=games.writer(player,run);
            solveBoard(run);
            writer.save(run.archive());
            assertEquals(before+80,shop.balance(player));
        }
    }

    @Test void upgradesV003WithoutChangingBalancesOwnedItemsOrRewardingHistory() throws Exception {
        var old=new Database(temp.resolve("v003.db"));
        try(var c=old.open();var sql=c.createStatement()){
            for(var file:new String[]{"V001__schema.sql","V002__campaign.sql","V003__official_campaign.sql"}){
                try(var in=Database.class.getResourceAsStream("/database/"+file)){
                    for(var command:new String(in.readAllBytes(),StandardCharsets.UTF_8).split("(?m)^-- @next\\h*\\r?$"))
                        sql.execute(command.strip());
                }
            }
            sql.execute("PRAGMA user_version=3");
        }
        var auth=new AccountService(old);
        var signed=register(auth,"Legacy");
        var owner=1;
        var run=new GameRun(GameMode.CLASSIC,"BEGINNER",new Board(new DifficultyDao(old).presets().get("BEGINNER")),false,null,0);
        var archive=run.archive();
        try(var c=old.open()){
            GameDao.update(c,"UPDATE user_profiles SET gold=42 WHERE user_id=?",owner);
            // Codec V003 của ván đang lưu, trước khi gold_eligible xuất hiện.
            String initial=GameDao.JSON.toJson(new GameDao.Stored(1,archive.header(),archive.current(),0,0));
            GameDao.update(c,"INSERT INTO game_sessions(id,user_id,mode,difficulty,status,seed,rules_version,generator_version,initial_json,rank_eligible) VALUES(?,?,'CLASSIC','BEGINNER','READY',0,1,1,?,1)",run.header().id(),owner,initial);
            GameDao.update(c,"INSERT INTO saved_games(session_id,revision,snapshot_json) VALUES(?,1,?)",run.header().id(),GameDao.JSON.toJson(archive.current()));
            GameDao.update(c,"INSERT INTO items VALUES('heal','Saved bottle','CONSUMABLE','{}')");
            GameDao.update(c,"INSERT INTO shop_items VALUES('heal',111,1)");
            GameDao.update(c,"INSERT INTO user_inventory(user_id,item_code,quantity) VALUES(?,'heal',2)",owner);
        }
        old.initialize();
        old.initialize();
        var loaded=auth.games().load(signed,run.header().id());
        solveBoard(loaded.game());
        loaded.writer().save(loaded.game().archive());
        assertEquals(42,auth.shop().balance(signed));
        var heal=auth.shop().overview(signed).items().stream().filter(i->i.code().equals("heal")).findFirst().orElseThrow();
        assertEquals(111,heal.price());
        assertEquals(2,heal.owned());
        assertTrue(auth.shop().history(signed,0).entries().isEmpty());
    }

    private static void solveBoard(GameRun run) {
        if(run.board().state()==Board.State.READY) run.execute(GameRun.Command.OPEN,0,0);
        var board=run.board().snapshot();
        var mines=BitSet.valueOf(Base64.getDecoder().decode(board.layout()));
        int cols=board.config().cols();
        for(int i=0;i<cols*board.config().rows();i++)
            if(!mines.get(i)) run.execute(GameRun.Command.OPEN,i/cols,i%cols);
        assertEquals(Board.State.WON,run.board().state());
    }
}
