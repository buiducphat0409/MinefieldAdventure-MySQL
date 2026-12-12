package com.minefield.service;

import com.minefield.adventure.AdventureEngine;
import com.minefield.adventure.LevelValidator;
import com.minefield.dao.GameDao;
import com.minefield.database.Database;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class AdventureAdminServiceTest {
    @TempDir Path temp;
    Database db;
    AccountService accounts;
    AccountService.Session owner,player;
    AdventureAdminService admin;

    @BeforeEach void setup()throws Exception {
        db=new Database(temp.resolve("admin-adventure.db"));db.initialize();
        accounts=new AccountService(db);
        var password="test-adventure-password".toCharArray();
        AccountFixtures.admin(db, "Operator", password);
        accounts.create("Explorer",password,false);
        owner=accounts.login("Operator",password);
        player=accounts.login("Explorer",password);
        admin=accounts.admin().adventure();
    }

    private AdventureAdminService.Version first()throws Exception {
        return admin.catalog(owner).versions().stream().filter(v->v.slot()==1&&v.active()).findFirst().orElseThrow();
    }

    @Test void catalogAndVersionPreserveArchivesProgressAndRewards()throws Exception {
        assertEquals(5,admin.catalog(owner).chapters().size());
        assertEquals(30,admin.catalog(owner).versions().size());
        assertThrows(AccountService.Rejected.class,()->admin.catalog(player));
        assertThrows(AccountService.Rejected.class,()->admin.catalog(null));
        var source=first();var games=accounts.games();
        var first=games.startAdventure(player,source.level());
        var oldSave=games.startAdventure(player,source.level());
        var proof=LevelValidator.threeStars(source.level(),100_000,3000,()->false);
        for(var dir:proof.path())first.game().act(AdventureEngine.Action.MOVE,dir,first.game().elapsed()+100);
        assertTrue(first.writer().save(first.game().archive()).firstWin());
        var json=GameDao.JSON.toJsonTree(source.level()).getAsJsonObject();
        json.addProperty("nameEn","Edited forest");
        var draft=admin.save(owner,source,json.toString(),true,"New title and rule check");
        assertThrows(AccountService.Rejected.class,()->admin.publish(owner,draft,"Unverified draft"));
        assertTrue(admin.validate(owner,draft,()->false,phase->{}).publishable());
        var verified=admin.catalog(owner).versions().stream().filter(AdventureAdminService.Version::draft).findFirst().orElseThrow();
        admin.publish(owner,verified,"Release tested version");
        var current=games.campaign(player);
        assertEquals(2,current.get(0).stage().level().version());
        assertEquals(3,current.get(0).stars());
        assertNull(current.get(0).bestMs());
        assertTrue(current.get(1).unlocked());
        assertEquals(source.level(),games.replayAdventure(player,first.writer().id()).level());
        var loaded=games.loadAdventure(player,oldSave.writer().id());
        assertEquals(source.level(),loaded.game().level());
        for(var dir:proof.path())loaded.game().act(AdventureEngine.Action.MOVE,dir,loaded.game().elapsed()+100);
        var receipt=loaded.writer().save(loaded.game().archive());
        assertFalse(receipt.firstWin());
        assertEquals(0,receipt.gainedStars());
        assertEquals(0,loaded.writer().progression().gold());
        assertEquals(0,loaded.writer().progression().xp());
        assertThrows(SQLException.class,()->games.startAdventure(player,source.level()));
        assertEquals("Edited forest",games.startAdventure(player,current.get(0).stage().level()).game().level().nameEn());
        assertEquals(31,admin.catalog(owner).versions().size());
    }

    @Test void cancellationAndInvalidProofCannotPublishAndAuditFailureRollsBack()throws Exception {
        var source=first();
        var json=GameDao.JSON.toJsonTree(source.level()).getAsJsonObject();
        json.addProperty("rows",0);
        assertThrows(AccountService.Rejected.class,()->admin.save(owner,source,json.toString(),false,"Malformed"));
        json.addProperty("rows",source.level().rows());
        json.addProperty("moves",1);
        var draft=admin.save(owner,source,json.toString(),false,"Short deadline");
        var phase=new AtomicInteger();
        var cancelled=admin.validate(owner,draft,()->true,phase::set);
        assertTrue(cancelled.cancelled());
        assertEquals(2,phase.get());
        var proof=admin.validate(owner,draft,()->false,phase::set);
        assertFalse(proof.publishable());
        assertEquals(LevelValidator.Verdict.INVALID,proof.stars().verdict());
        var checked=admin.catalog(owner).versions().stream().filter(AdventureAdminService.Version::draft).findFirst().orElseThrow();
        assertThrows(AccountService.Rejected.class,()->admin.publish(owner,checked,"Invalid draft"));
        try(var c=db.open();var sql=c.createStatement()){
            sql.execute("CREATE TRIGGER reject_level_audit BEFORE INSERT ON admin_logs WHEN NEW.action='LEVEL_DRAFT' "
                    +"BEGIN SELECT RAISE(ABORT,'test'); END");
        }
        assertThrows(SQLException.class,()->admin.save(owner,checked,GameDao.JSON.toJson(checked.level()),true,"Should roll back"));
        assertTrue(admin.catalog(owner).versions().contains(checked));
        accounts.logout(owner);
        assertThrows(AccountService.Rejected.class,()->admin.catalog(owner));
    }
}
