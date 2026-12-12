package com.minefield.service;

import com.minefield.adventure.AdventureEngine;
import com.minefield.adventure.LevelValidator;
import com.minefield.dao.EconomyDao;
import com.minefield.dao.EconomyDao.Purchase;
import com.minefield.dao.GameDao;
import com.minefield.database.Database;
import com.minefield.database.DatabaseArchive;
import com.minefield.service.Admin.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class BackupRestoreServiceTest {
    @TempDir Path temp;
    private static final char[] PASSWORD="backup-test-password".toCharArray();

    @Test void walSnapshotAndRestorePreserveEconomyArchivesAndRevokeAllSessions()throws Exception {
        var db=new Database(temp.resolve("actual.db"));db.initialize();
        var accounts=new AccountService(db);
        var another=new AccountService(new Database(db.path()));
        AccountFixtures.admin(db, "Operator", PASSWORD);accounts.create("PlayerOne",PASSWORD,false);
        var admin=accounts.login("Operator",PASSWORD);var player=accounts.login("PlayerOne",PASSWORD);
        var oldSession=another.login("PlayerOne",PASSWORD);
        var backups=accounts.admin().backups();
        var game=accounts.games();
        var level=game.campaign(player).get(0).stage().level();
        var replay=game.startAdventure(player,level);
        var save=game.startAdventure(player,level);
        var proof=LevelValidator.threeStars(level,100_000,3000,()->false);
        save.game().act(AdventureEngine.Action.MOVE,proof.path().get(0),33);
        save.writer().save(save.game().archive());
        for(var dir:proof.path())replay.game().act(AdventureEngine.Action.MOVE,dir,replay.game().elapsed()+50);
        replay.writer().save(replay.game().archive());
        try(var c=db.open()){EconomyDao.grant(c,2,"fixture:grant",500,777);}
        var shop=accounts.shop();
        var item=shop.overview(player).items().stream().filter(i->i.code().equals("shield")).findFirst().orElseThrow();
        shop.buy(player,new Purchase(UUID.randomUUID(),item.code(),2,item.price()));
        long gold=shop.overview(player).gold();
        long xp=accounts.profile(player).xp();
        DatabaseArchive.Snapshot snapshot;
        try(var c=db.open();var s=c.createStatement()){
            try(var r=s.executeQuery("PRAGMA journal_mode=WAL")){assertTrue(r.next());assertEquals("wal",r.getString(1));}
            GameDao.update(c,"UPDATE user_profiles SET display_name='Đã lưu trong WAL' WHERE user_id=2");
            assertTrue(Files.exists(db.path().resolveSibling("actual.db-wal")));
            snapshot=backups.backup(admin,temp);
        }
        assertEquals(snapshot,backups.inspect(admin,snapshot.path()));
        assertThrows(AccountService.Rejected.class,()->backups.inspect(player,snapshot.path()));
        accounts.update(player,"Sau bản sao","forest");
        shop.buy(player,new Purchase(UUID.randomUUID(),item.code(),1,item.price()));
        var protection=backups.restore(admin,snapshot,"Kiểm tra khôi phục WAL");
        assertTrue(Files.isRegularFile(protection.path()));
        assertThrows(AccountService.Rejected.class,()->accounts.profile(player));
        assertThrows(AccountService.Rejected.class,()->another.profile(oldSession));
        assertThrows(AccountService.Rejected.class,()->accounts.admin().actor(admin));
        var signed=accounts.login("PlayerOne",PASSWORD);
        assertEquals("Đã lưu trong WAL",accounts.profile(signed).displayName());
        assertEquals(xp,accounts.profile(signed).xp());
        assertEquals(gold,shop.overview(signed).gold());
        assertEquals(2,shop.overview(signed).items().stream().filter(i->i.code().equals("shield")).findFirst().orElseThrow().owned());
        assertEquals(1,shop.history(signed,0).entries().stream().filter(e->!e.reward()).count());
        assertEquals(save.game().archive(),game.loadAdventure(signed,save.writer().id()).game().archive());
        assertEquals(replay.game().archive(),game.replayAdventure(signed,replay.writer().id()));
        var log=accounts.admin().logs(accounts.login("Operator",PASSWORD),
                new AuditFilter("",null,Action.DATABASE_RESTORE,Range.all(),0)).rows();
        assertEquals(1,log.size());
        assertTrue(Files.readString(temp.resolve("maintenance-events.jsonl")).contains("COMMITTED"));
    }

    @Test void rejectsNonSqliteDamagedChecksumForeignSchemaAndNewerFilesBeforeTouchingLive()throws Exception{
        var db=new Database(temp.resolve("live.db"));db.initialize();
        var accounts=new AccountService(db);AccountFixtures.admin(db, "Operator", PASSWORD);
        var admin=accounts.login("Operator",PASSWORD);
        var backups=accounts.admin().backups();
        var plain=temp.resolve("text.db");Files.writeString(plain,"data");
        assertThrows(DatabaseArchive.Invalid.class,()->backups.inspect(admin,plain));
        var snapshot=backups.backup(admin,temp);
        var damaged=temp.resolve("damaged.db");Files.write(damaged,java.util.Arrays.copyOf(Files.readAllBytes(snapshot.path()),256));
        assertThrows(DatabaseArchive.Invalid.class,()->backups.inspect(admin,damaged));
        var foreign=new Database(temp.resolve("foreign.db"));
        try(var c=foreign.open();var s=c.createStatement()){
            s.execute("CREATE TABLE other(id INT)");
            s.execute("PRAGMA user_version="+Database.schemaVersion());
        }
        assertThrows(DatabaseArchive.Invalid.class,()->backups.inspect(admin,foreign.path()));
        var newer=new Database(temp.resolve("newer.db"));newer.initialize();
        try(var c=newer.open();var s=c.createStatement()){s.execute("PRAGMA user_version=99");}
        assertThrows(DatabaseArchive.Invalid.class,()->backups.inspect(admin,newer.path()));
        Path metadata=snapshot.path().resolveSibling(snapshot.path().getFileName()+".json");
        Files.writeString(metadata,Files.readString(metadata).replace(snapshot.sha256(),"0".repeat(64)));
        assertThrows(DatabaseArchive.Invalid.class,()->backups.restore(admin,snapshot,"Checksum test"));
        assertEquals("Operator",accounts.admin().actor(admin).username());
        assertFalse(Files.exists(temp.resolve("maintenance-backups")));
        assertTrue(Files.readString(temp.resolve("maintenance-events.jsonl")).contains("DENIED"));
    }
}
