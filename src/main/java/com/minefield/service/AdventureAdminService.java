package com.minefield.service;

import com.minefield.adventure.*;
import com.minefield.dao.AdventureAdminDao;
import com.minefield.dao.AdminDao;
import com.minefield.dao.CampaignDao;
import com.minefield.dao.GameDao;
import com.minefield.service.Admin.Action;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import static com.minefield.adventure.LevelValidator.Verdict.*;
import static com.minefield.service.AdminService.*;

/** Điều phối tạo, kiểm chứng và phát hành phiên bản Adventure có audit. */
public final class AdventureAdminService {
    public record Version(long rowId,int slot,AdventureLevel level,boolean active,boolean draft,boolean noGuess,
            Validation validation,Long publication) {
        public boolean independent() { return slot==0; }
    }
    public record Catalog(List<Campaign.Chapter> chapters,List<Version> versions) {}
    public record Validation(AdventureLevel level,boolean noGuess,LevelValidator.Report physical,
            LevelValidator.Report stars,LevelValidator.Report inference,boolean engineReplay) {
        public boolean publishable() {
            return physical.verdict()==VALID && stars!=null && stars.verdict()==VALID && engineReplay
                    && inference!=null && (inference.verdict()==VALID || !noGuess && inference.verdict()==INCONCLUSIVE);
        }
        public LevelValidator.Verdict verdict(){
            if(publishable())return VALID;
            if(physical.verdict()==INVALID || stars!=null && (stars.verdict()==INVALID
                    || stars.verdict()==VALID && !engineReplay) && !cancelled()
                    || noGuess && inference!=null && inference.verdict()==INVALID)return INVALID;
            return INCONCLUSIVE;
        }
        public boolean cancelled() {
            return java.util.stream.Stream.of(physical,stars,inference).filter(java.util.Objects::nonNull)
                    .anyMatch(r->r.reason().equals("cancelled"));
        }
    }

    private final AccountService accounts;
    AdventureAdminService(AccountService accounts){this.accounts=accounts;}

    public Catalog catalog(AccountService.Session session)throws SQLException {
        return accounts.adminTransaction(session,!accounts.isMySql(),(c,actor)->{
            CampaignDao.prepareCatalog(c);
            return new Catalog(CampaignDao.chapters(c).stream().filter(w->w.id()>=1&&w.id()<=5).toList(),
                    AdventureAdminDao.versions(c,null));
        });
    }

    public Version create(AccountService.Session session,String json,boolean noGuess,String why)throws SQLException {
        return accounts.adminTransaction(session,true,(c,actor)->{
            var level=parse(json);
            var draft=withIdentity(level,level.id(),level.world(),1);
            return insertIndependent(c,actor,draft,noGuess,Action.LEVEL_CREATE,Map.of(),why);
        });
    }

    public Version copy(AccountService.Session session,Version source,String key,int world,String why)throws SQLException {
        return accounts.adminTransaction(session,true,(c,actor)->{
            var observed=find(c,source);
            if (!observed.equals(source)) throw rejected("admin.conflict");
            var draft=withIdentity(observed.level(),key,world,1);
            return insertIndependent(c,actor,draft,observed.noGuess(),Action.LEVEL_COPY,
                    Map.of("source",observed.level().id(),"version",observed.level().version()),why);
        });
    }

    private static Version insertIndependent(Connection c,long actor,AdventureLevel level,boolean noGuess,
            Action action,Map<String,?> before,String why)throws SQLException {
        String key=level.id();
        CampaignDao.prepareCatalog(c);
        AdventureAdminDao.lockChapter(c,level.world());
        if (Campaign.route().stream().anyMatch(stage->stage.level().id().equals(key))
                || !AdventureAdminDao.versions(c,key).isEmpty()) throw rejected("admin.level.idTaken");
        try {
            AdventureAdminDao.insertDraft(c,level,AdventureAdminDao.nextIndependentPosition(c,level.world()),noGuess);
        } catch (SQLException duplicate) {
            if (duplicate.getErrorCode()==1062 || duplicate.getErrorCode()==19) {
                if (!AdventureAdminDao.versions(c,key).isEmpty()) throw rejected("admin.level.idTaken");
                throw rejected("admin.conflict");
            }
            throw duplicate;
        }
        AdminDao.audit(c,actor,action,"LEVEL:"+key,key,reason(why),before,Map.of("level",level,"noGuess",noGuess));
        return AdventureAdminDao.versions(c,key).stream().filter(Version::draft).findFirst().orElseThrow();
    }

    public void setActive(AccountService.Session session,Version source,boolean active,String why)throws SQLException {
        accounts.adminTransaction(session,true,(c,actor)->{
            String key=source.level().id();
            AdventureAdminDao.lockLevel(c,key);
            var now=find(c,source);
            if (!now.equals(source) || !now.independent() || now.active()==active || !latestPublished(c,now))
                throw rejected("admin.conflict");
            AdventureAdminDao.setIndependentActive(c,now.rowId(),active);
            AdminDao.audit(c,actor,active?Action.LEVEL_ENABLE:Action.LEVEL_DISABLE,"LEVEL:"+key,key,reason(why),
                    Map.of("version",now.level().version(),"active",!active),
                    Map.of("version",now.level().version(),"active",active));
            return null;
        });
    }

    private static boolean latestPublished(Connection c,Version source)throws SQLException {
        return AdventureAdminDao.versions(c,source.level().id()).stream().filter(v->!v.draft() && v.publication()!=null)
                .findFirst().map(v->v.rowId()==source.rowId()).orElse(false);
    }

    private static AdventureLevel withIdentity(AdventureLevel source,String key,int world,int version) {
        var l=new AdventureLevel(source.format(),key,world,version,label(source.nameVi(),120),label(source.nameEn(),120),
                source.rows(),source.cols(),source.tiles(),source.hp(),source.damage(),source.moves(),source.seconds(),
                source.radius(),source.required(),source.optional(),source.stars(),source.treasureValue(),source.reward(),
                label(source.author(),120));
        try { l.check(); } catch (IllegalArgumentException invalid) { throw rejected("admin.levelJson"); }
        return l;
    }

    public void chapter(AccountService.Session session,Campaign.Chapter change,String why)throws SQLException {
        var observed=catalog(session).chapters().stream().filter(chapter->chapter.id()==change.id())
                .findFirst().orElseThrow(()->rejected("admin.missing"));
        chapter(session,observed,change,why);
    }

    public void chapter(AccountService.Session session,Campaign.Chapter observed,Campaign.Chapter change,String why)throws SQLException {
        accounts.adminTransaction(session,true,(c,actor)->{
            AdventureAdminDao.lockChapter(c,change.id());
            var before=CampaignDao.chapters(c).stream().filter(w->w.id()==change.id()).findFirst()
                    .orElseThrow(()->rejected("admin.missing"));
            if (!before.equals(observed)) throw rejected("admin.conflict");
            var after=new Campaign.Chapter(before.id(),label(change.nameVi(),120),label(change.nameEn(),120),
                    label(change.description(),800),label(change.theme(),120));
            String key=Integer.toString(before.id());
            AdventureAdminDao.editChapter(c,after);
            AdminDao.audit(c,actor,Action.CHAPTER_EDIT,"CHAPTER:"+key,key,reason(why),
                    Map.of("chapter",before),Map.of("chapter",after));
            return null;
        });
    }

    /** JSON phải dùng đúng cấu trúc engine. ID, chương, phần thưởng và phiên bản do service quản lý. */
    public Version save(AccountService.Session session,Version source,String json,boolean noGuess,String why)throws SQLException {
        return accounts.adminTransaction(session,true,(c,actor)->{
            AdventureAdminDao.lockLevel(c,source.level().id());
            var before=find(c,source);
            if(!before.equals(source) || !before.active() && !before.draft()
                    && !(before.independent() && latestPublished(c,before))) throw rejected("admin.conflict");
            String key=before.level().id();
            if(!before.draft() && AdventureAdminDao.versions(c,key).stream().anyMatch(Version::draft))
                throw rejected("admin.conflict");
            var edited=parse(json);
            var base=before.level();
            if(!edited.id().equals(key) || edited.world()!=base.world() || edited.version()!=base.version()
                    || edited.treasureValue()!=base.treasureValue() || !edited.reward().equals(base.reward()))
                throw rejected("admin.level.fixedFields");
            int version=before.draft()?base.version():AdventureAdminDao.nextVersion(c,key);
            var saved=new AdventureLevel(edited.format(),key,base.world(),version,label(edited.nameVi(),120),
                    label(edited.nameEn(),120),edited.rows(),edited.cols(),edited.tiles(),edited.hp(),edited.damage(),
                    edited.moves(),edited.seconds(),edited.radius(),edited.required(),edited.optional(),edited.stars(),
                    base.treasureValue(),base.reward(),label(edited.author(),120));
            if(before.draft()) AdventureAdminDao.editDraft(c,before.rowId(),saved,noGuess);
            else AdventureAdminDao.insertDraft(c,saved,AdventureAdminDao.position(c,before.rowId()),noGuess);
            AdminDao.audit(c,actor,Action.LEVEL_DRAFT,"LEVEL:"+key,key,reason(why),
                    Map.of("level",base,"noGuess",before.noGuess()),Map.of("level",saved,"noGuess",noGuess));
            return AdventureAdminDao.versions(c,key).stream().filter(Version::draft).findFirst().orElseThrow();
        });
    }

    /** Kiểm chứng ngoài transaction ghi, sau đó đối chiếu cấu hình và quyền trước khi lưu chứng cứ. */
    public Validation validate(AccountService.Session session,Version draft,BooleanSupplier cancel,
            IntConsumer progress)throws SQLException {
        var observed=accounts.adminTransaction(session,false,(c,actor)->requireDraft(c,draft));
        var level=observed.level();
        progress.accept(2);
        var physical=LevelValidator.validate(level,2,100_000,3000,cancel);
        LevelValidator.Report stars=null,inference=null;
        boolean replay=false;
        if(physical.verdict()==VALID){
            progress.accept(3);
            stars=LevelValidator.threeStars(level,100_000,3000,cancel);
            if(stars.verdict()==VALID){
                var game=new AdventureEngine(level);
                long elapsed=0;
                // Dùng cùng nhịp kiểm thử 7B.2 để chứng minh cả giới hạn thời gian thực.
                for(var direction:stars.path()){
                    if(cancel.getAsBoolean() || Thread.currentThread().isInterrupted())break;
                    game.act(AdventureEngine.Action.MOVE,direction,elapsed+=1000);
                }
                replay=Campaign.stars(level,game.result())==3;
                progress.accept(4);
                inference=LevelValidator.validate(level,4,100_000,3000,cancel);
            }
        }
        var report=new Validation(level,observed.noGuess(),physical,stars,inference,replay);
        if(report.cancelled() || cancel.getAsBoolean() || Thread.currentThread().isInterrupted())return report;
        accounts.adminTransaction(session,true,(c,actor)->{
            AdventureAdminDao.lockLevel(c,observed.level().id());
            var current=requireDraft(c,observed);
            String key=level.id();
            AdventureAdminDao.validation(c,current.rowId(),report);
            AdminDao.audit(c,actor,Action.LEVEL_VALIDATE,"LEVEL:"+key,key,"Level Validator",Map.of(),
                    Map.of("version",level.version(),"physical",physical.verdict().name(),"publishable",report.publishable()),
                    report.publishable()?Admin.Outcome.COMMITTED:Admin.Outcome.DENIED);
            return null;
        });
        return report;
    }

    public void publish(AccountService.Session session,Version draft,String why)throws SQLException {
        accounts.adminTransaction(session,true,(c,actor)->{
            AdventureAdminDao.lockLevel(c,draft.level().id());
            var now=requireDraft(c,draft);
            var proof=now.validation();
            if(proof==null || !proof.publishable() || !proof.level().equals(now.level()) || proof.noGuess()!=now.noGuess())
                throw rejected("admin.levelProof");
            String key=now.level().id();
            var current=AdventureAdminDao.versions(c,key).stream().filter(Version::active).findFirst();
            if (current.isEmpty() && !now.independent()) throw rejected("admin.conflict");
            long audit=AdminDao.audit(c,actor,Action.LEVEL_PUBLISH,"LEVEL:"+key,key,reason(why),
                    current.<Map<String,Object>>map(v->Map.of("version",v.level().version())).orElse(Map.of()),Map.of("version",now.level().version(),
                        "noGuess",now.noGuess(),"validation",proof));
            AdventureAdminDao.publish(c,key,now.rowId(),audit);
            return null;
        });
    }

    public static AdventureLevel parse(String json) {
        if(json==null || json.length()>30_000)throw rejected("admin.levelJson");
        try {
            return AdventureLevel.decode(GameDao.JSON.fromJson(json,com.google.gson.JsonObject.class),GameDao.JSON);
        } catch(RuntimeException invalid){throw rejected("admin.levelJson");}
    }

    private static Version find(Connection c,Version source)throws SQLException {
        return AdventureAdminDao.versions(c,source.level().id()).stream().filter(v->v.rowId()==source.rowId())
                .findFirst().orElseThrow(()->rejected("admin.missing"));
    }
    private static Version requireDraft(Connection c,Version source)throws SQLException {
        var now=find(c,source);
        if(!now.draft() || !now.equals(source))throw rejected("admin.conflict");
        return now;
    }
    static String label(String value,int max){
        if(value==null || value.isBlank() || value.length()>max || value.chars().anyMatch(Character::isISOControl))
            throw rejected("admin.invalid");
        return value.strip();
    }
}
