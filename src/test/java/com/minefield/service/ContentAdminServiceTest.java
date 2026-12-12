package com.minefield.service;

import com.minefield.dao.EconomyDao;
import com.minefield.dao.EconomyDao.Purchase;
import com.minefield.dao.GameDao;
import com.minefield.dao.ProgressionDao.Metric;
import com.minefield.dao.ProgressionDao.Period;
import com.minefield.dao.ProgressionDao.Rule;
import com.minefield.database.Database;
import com.minefield.service.ContentAdminService.*;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ContentAdminServiceTest {
    @TempDir Path temp;
    Database db;
    AccountService accounts;
    AccountService.Session owner,player;
    ContentAdminService content;

    @BeforeEach void setup()throws Exception{
        db=new Database(temp.resolve("content.db"));db.initialize();
        accounts=new AccountService(db,Clock.fixed(Instant.parse("2026-11-26T09:00:00Z"),ZoneOffset.UTC));
        var password="test-content-password".toCharArray();
        AccountFixtures.admin(db, "Operator", password);accounts.create("Explorer",password,false);
        owner=accounts.login("Operator",password);player=accounts.login("Explorer",password);
        content=accounts.admin().content();
        try(var c=db.open()){EconomyDao.grant(c,2,"test-grant",50_000,0);}
    }

    @Test void priceChangesRejectStaleOrdersAndRetainInventoryAndLedger()throws Exception{
        assertEquals(8,content.shop(owner).size());
        assertEquals(55,content.templates(owner,false).size());
        assertEquals(13,content.templates(owner,true).size());
        assertThrows(AccountService.Rejected.class,()->content.shop(player));
        var item=shield();
        long cost=item.edit().price();
        var shop=accounts.shop();
        var prior=new Purchase(UUID.randomUUID(),item.code(),1,cost);
        shop.buy(player,prior);
        assertThrows(AccountService.Rejected.class,()->content.editShop(owner,item,edit(-1,true),"Negative"));
        content.editShop(owner,item,edit(cost+1,true),"New price");
        var outdated=new Purchase(UUID.randomUUID(),item.code(),1,cost);
        var stale=assertThrows(AccountService.Rejected.class,()->shop.buy(player,outdated));
        assertEquals("shop.changed",stale.getMessage());
        var changed=shield();assertEquals(cost+1,changed.edit().price());
        content.editShop(owner,changed,edit(cost+1,false),"Stop selling");
        assertEquals("shop.unavailable",assertThrows(AccountService.Rejected.class,()->shop.buy(player,
                new Purchase(UUID.randomUUID(),item.code(),1,cost+1))).getMessage());
        assertEquals(1,shop.overview(player).items().stream().filter(i->i.code().equals(item.code())).findFirst().orElseThrow().owned());
        try(var c=db.open()){
            assertEquals(prior,EconomyDao.previous(c,2,prior.id()));
            GameDao.update(c,"CREATE TRIGGER fail_shop_audit BEFORE INSERT ON admin_logs WHEN NEW.action='ITEM_EDIT' "
                    +"BEGIN SELECT RAISE(ABORT,'test'); END");
        }
        var disabled=shield();
        assertThrows(SQLException.class,()->content.editShop(owner,disabled,edit(1,true),"Audit fails"));
        assertEquals(disabled,shield());
    }

    @Test void unlockedAchievementKeepsOriginalClaimAfterDisableAndRewardEdit()throws Exception{
        var progression=accounts.progression();
        var unlocked=progression.overview(player).achievements().stream()
                .filter(a->a.unlockedAt()!=null && a.rule().metric()==Metric.GOLD).findFirst().orElseThrow();
        var source=content.templates(owner,false).stream().filter(t->t.code().equals(unlocked.code())).findFirst().orElseThrow();
        var rule=source.edit().rule();
        content.editTemplate(owner,source,change(rule,rule.metric(),rule.target()+1,0,1,false),"Disable old target");
        var claim=progression.claimAchievement(player,unlocked.code());
        assertEquals(rule.gold(),claim.gold());assertEquals(rule.xp(),claim.xp());
        assertThrows(AccountService.Rejected.class,()->progression.claimAchievement(player,unlocked.code()));
    }

    @Test void editingAndDisablingTemplateKeepsAssignedRuleAndRejectsMissingSlots()throws Exception{
        var progression=accounts.progression();
        var mission=progression.overview(player).missions().stream().filter(m->m.period()==Period.DAY).findFirst().orElseThrow();
        var source=template(mission.code());
        var rule=source.edit().rule();
        assertThrows(AccountService.Rejected.class,()->content.editTemplate(owner,source,
                change(rule,Metric.MISSIONS,2,55,20,true),"Unsupported condition"));
        assertThrows(AccountService.Rejected.class,()->content.createMission(owner,"extra-daily",Period.DAY,
                change(rule,Metric.DAILY,2,55,20,true),"Impossible day"));
        content.editTemplate(owner,source,change(rule,Metric.CLASSIC,1,55,20,false),"Replace for new assignments");
        try(var c=db.open()){
            GameDao.update(c,"UPDATE user_missions SET progress=?,state='COMPLETE' WHERE user_id=2 AND mission=? AND period_start=?",
                    rule.target(),mission.code(),mission.start().toString());
        }
        var history=progression.missionHistory(player,0).rows().stream().filter(m->m.code().equals(mission.code())).findFirst().orElseThrow();
        assertEquals(rule,history.rule());
        assertEquals(rule.gold(),progression.claimMission(player,mission.code(),mission.start()).gold());
        assertThrows(AccountService.Rejected.class,()->progression.claimMission(player,mission.code(),mission.start()));
        for(var candidate:content.templates(owner,true).stream().filter(t->t.period()==Period.DAY && t.edit().active()).limit(3).toList()){
            var next=candidate.edit().rule();
            content.editTemplate(owner,candidate,change(next,next.metric(),next.target(),next.gold(),next.xp(),false),"Retire template");
        }
        var last=content.templates(owner,true).stream().filter(t->t.period()==Period.DAY && t.edit().active()).findFirst().orElseThrow();
        var next=last.edit().rule();
        var rejected=assertThrows(AccountService.Rejected.class,()->content.editTemplate(owner,last,
                change(next,next.metric(),next.target(),next.gold(),next.xp(),false),"Too few choices"));
        assertEquals("admin.missionMinimum",rejected.getMessage());
        assertTrue(template(last.code()).edit().active());
        content.createMission(owner,"extra-daily",Period.DAY,change(rule,Metric.DAILY,1,10,20,true),"New day template");
        assertEquals(Metric.DAILY,template("extra-daily").edit().rule().metric());
    }

    private ShopEntry shield()throws Exception{
        return content.shop(owner).stream().filter(i->i.code().equals("shield")).findFirst().orElseThrow();
    }
    private Template template(String code)throws Exception{
        return content.templates(owner,true).stream().filter(i->i.code().equals(code)).findFirst().orElseThrow();
    }
    private static ShopEdit edit(long price,boolean active){
        return new ShopEdit("Khiên thử","Test shield","Bảo vệ","Protection",price,active);
    }
    private static TemplateEdit change(Rule rule,Metric metric,int target,int gold,int xp,boolean active){
        return new TemplateEdit("Nội dung thử",new Rule(metric,target,rule.group(),"Test entry",
                rule.description(),rule.descriptionEn(),gold,xp),active);
    }
}
