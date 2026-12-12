package com.minefield.service;

import com.minefield.dao.AdminDao;
import com.minefield.adventure.AdventureEngine.Item;
import com.minefield.dao.GameDao;
import com.minefield.dao.ContentAdminDao;
import com.minefield.dao.EconomyDao.Kind;
import com.minefield.dao.ProgressionDao;
import com.minefield.dao.ProgressionDao.Metric;
import com.minefield.dao.ProgressionDao.Period;
import com.minefield.dao.ProgressionDao.Rule;
import com.minefield.service.Admin.Action;
import java.sql.SQLException;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static com.minefield.service.AdminService.*;
import static com.minefield.service.AdventureAdminService.label;

/** Chỉnh cấu hình có kiểu, giữ dữ liệu giao dịch và cấu hình thưởng của từng kỳ. */
public final class ContentAdminService {
    public record ShopEdit(String nameVi,String nameEn,String descriptionVi,String descriptionEn,long price,boolean active,
            Integer effectAmount) {
        public ShopEdit(String nameVi,String nameEn,String descriptionVi,String descriptionEn,long price,boolean active) {
            this(nameVi,nameEn,descriptionVi,descriptionEn,price,active,null);
        }
    }
    public record ShopEntry(String code,Kind kind,ShopEdit edit,long purchased,long used,long effectRevision) {}
    public record TemplateEdit(String name,Rule rule,boolean active) {}
    public record Template(String code,Period period,TemplateEdit edit,long ongoing,long completed,long claimed) {}

    private static final Set<Metric> MISSION_METRICS=Set.of(Metric.WINS,Metric.CLASSIC,Metric.NO_GUESS,
            Metric.TIME_ATTACK,Metric.DAILY,Metric.ADVENTURE,Metric.PERFECT,Metric.TREASURES);
    private final AccountService accounts;

    ContentAdminService(AccountService accounts){this.accounts=accounts;}

    public List<ShopEntry> shop(AccountService.Session session)throws SQLException {
        return accounts.adminTransaction(session,false,(c,a)->ContentAdminDao.shop(c));
    }
    public List<Template> templates(AccountService.Session session,boolean mission)throws SQLException {
        var today=accounts.statistics().today();
        return accounts.adminTransaction(session,false,(c,a)->ContentAdminDao.templates(c,mission,today.toString(),
                ProgressionService.periodStart(today,Period.WEEK).toString()));
    }

    public void editShop(AccountService.Session session,ShopEntry source,ShopEdit change,String why)throws SQLException {
        accounts.adminTransaction(session,true,(c,a)->{
            ContentAdminDao.lockShop(c,source.code());
            var current=ContentAdminDao.shop(c).stream().filter(i->i.code().equals(source.code())).findFirst()
                    .orElseThrow(()->rejected("admin.missing"));
            if(!current.edit().equals(source.edit()) || current.effectRevision()!=source.effectRevision())
                throw rejected("admin.conflict");
            if(change.price()<0 || change.price()>Long.MAX_VALUE/ShopService.MAX_QUANTITY)throw rejected("admin.price");
            var item=Item.byCode(source.code()).orElse(null);
            Integer amount=change.effectAmount()==null?current.edit().effectAmount():change.effectAmount();
            if (amount!=null && (item==null || amount<1 || amount>item.maximum())) throw rejected("admin.itemEffect");
            var valid=new ShopEdit(label(change.nameVi(),120),label(change.nameEn(),120),
                    label(change.descriptionVi(),800),label(change.descriptionEn(),800),change.price(),change.active(),amount);
            long revision=current.effectRevision();
            String effectJson=null;
            if (!java.util.Objects.equals(current.edit().effectAmount(),amount)) {
                revision=Math.incrementExact(revision);
                effectJson=GameDao.JSON.toJson(Map.of("effect",item.name(),item.parameter(),amount,"revision",revision));
            }
            ContentAdminDao.editShop(c,source.code(),valid,effectJson);
            AdminDao.audit(c,a,Action.ITEM_EDIT,"ITEM:"+source.code(),source.code(),reason(why),
                    Map.of("item",current.edit(),"effectRevision",current.effectRevision()),
                    Map.of("item",valid,"effectRevision",revision));
            return null;
        });
    }

    public void editTemplate(AccountService.Session session,Template source,TemplateEdit change,String why)throws SQLException {
        accounts.adminTransaction(session,true,(c,a)->{
            ContentAdminDao.lockTemplates(c,source.code(),source.period());
            var current=ContentAdminDao.template(c,source.code(),source.period()!=null);
            if(current==null)throw rejected("admin.missing");
            if(source.period()!=null && !ContentAdminDao.hasPeriod(c,source.code(),source.period()))
                throw rejected("admin.conflict");
            if(!current.equals(source.edit()))throw rejected("admin.conflict");
            var valid=validate(change,source.period(),current.rule());
            ContentAdminDao.editTemplate(c,source.code(),source.period()!=null,valid);
            if(source.period()!=null && ProgressionDao.definitions(c,source.period()).size()<ProgressionService.SLOTS)
                throw rejected("admin.missionMinimum");
            var action=source.period()==null?Action.ACHIEVEMENT_EDIT:Action.MISSION_EDIT;
            AdminDao.audit(c,a,action,(source.period()==null?"ACHIEVEMENT:":"MISSION:")+source.code(),
                    source.code(),reason(why),Map.of("template",current),Map.of("template",valid));
            return null;
        });
    }

    public void createMission(AccountService.Session session,String code,Period period,TemplateEdit change,
            String why)throws SQLException {
        accounts.adminTransaction(session,true,(c,a)->{
            if(code==null || !code.matches("[a-z][a-z0-9-]{2,47}") || period==null)throw rejected("admin.rule");
            ContentAdminDao.lockTemplates(c,code,period);
            if(ContentAdminDao.template(c,code,true)!=null)throw rejected("admin.conflict");
            var valid=validate(change,period,null);
            try {
                ContentAdminDao.createMission(c,code,period,valid);
            } catch (SQLException e) {
                if (accounts.isMySql() && e.getErrorCode()==1062) throw rejected("admin.conflict");
                throw e;
            }
            AdminDao.audit(c,a,Action.MISSION_EDIT,"MISSION:"+code,code,reason(why),Map.of(),
                    Map.of("period",period.name(),"template",valid));
            return null;
        });
    }

    public static List<Metric> metrics(Period period,Metric current) {
        if(period!=null)return MISSION_METRICS.stream().sorted().toList();
        var metrics=EnumSet.allOf(Metric.class);
        metrics.removeAll(Set.of(Metric.ADVENTURE,Metric.PERFECT,Metric.LEVEL,Metric.GOLD));
        if(current!=null)metrics.add(current);
        return List.copyOf(metrics);
    }

    private static TemplateEdit validate(TemplateEdit change,Period period,Rule previous) {
        var r=change.rule();
        var metric=r.metric();
        if(!metrics(period,previous==null?null:previous.metric()).contains(metric)
                || r.target()>targetLimit(metric,period) || r.gold()>100_000 || r.xp()>100_000)
            throw rejected("admin.rule");
        // Mốc LEVEL và GOLD gốc có thể cân bằng lại, không cho tăng quan hệ thưởng tự kích hoạt.
        if(previous!=null && (metric==Metric.LEVEL || metric==Metric.GOLD)
                && (r.gold()>previous.gold() || r.xp()>previous.xp()))
            throw rejected("admin.rule");
        String group=previous==null?null:previous.group();
        var rule=new Rule(metric,r.target(),group,label(r.nameEn(),120),label(r.description(),800),
                label(r.descriptionEn(),800),r.gold(),r.xp());
        return new TemplateEdit(label(change.name(),120),rule,change.active());
    }

    private static int targetLimit(Metric metric,Period period) {
        return switch(metric) {
            case DAILY -> period==Period.DAY?1:period==Period.WEEK?7:365;
            case PERFECT,STAGES -> 30;
            case CHAPTERS -> 5;
            case STARS -> 90;
            case EQUIPPED -> 2;
            case OWNED -> 8;
            case LEVEL -> 50;
            case SPEED -> 3600;
            default -> period==Period.DAY?50:period==Period.WEEK?250:100_000;
        };
    }
}
