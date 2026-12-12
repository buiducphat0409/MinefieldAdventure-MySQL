package com.minefield.dao;

import com.minefield.dao.EconomyDao.Kind;
import com.minefield.dao.ProgressionDao.Period;
import com.minefield.dao.ProgressionDao.Rule;
import com.minefield.service.ContentAdminService.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import static com.minefield.dao.GameDao.*;

/** Danh mục hiện hành và số liệu tổng hợp cho quản trị nội dung. */
public final class ContentAdminDao {
    private ContentAdminDao() {}

    public static List<ShopEntry> shop(Connection c)throws SQLException {
        var result=new ArrayList<ShopEntry>();
        try(var q=query(c,"""
                SELECT i.code,i.kind,i.name_vi,i.name_en,i.description_vi,i.description_en,
                    s.price,s.active,coalesce(p.quantity,0),coalesce(u.quantity,0),i.effect_json
                FROM items i JOIN shop_items s ON s.item_code=i.code
                LEFT JOIN (SELECT item_code,sum(quantity) quantity FROM transactions GROUP BY item_code) p ON p.item_code=i.code
                LEFT JOIN (SELECT item_code,count(*) quantity FROM item_usage_logs GROUP BY item_code) u ON u.item_code=i.code
                ORDER BY i.kind,i.code
                """);var r=q.executeQuery()){
            while(r.next()){
                var item=com.minefield.adventure.AdventureEngine.Item.byCode(r.getString(1)).orElse(null);
                var effect=item==null?null:EconomyDao.decodeEffect(item,r.getString(11));
                result.add(new ShopEntry(r.getString(1),Kind.valueOf(r.getString(2)),
                        new ShopEdit(r.getString(3),r.getString(4),r.getString(5),r.getString(6),r.getLong(7),r.getBoolean(8),
                                effect==null?null:effect.amount()),r.getLong(9),r.getLong(10),effect==null?0:effect.revision()));
            }
        }
        return List.copyOf(result);
    }

    /** Giữ cùng hàng giá với FOR SHARE của ShopService trước khi đọc giá hiện hành. */
    public static void lockShop(Connection c,String code) throws SQLException {
        if (isMySql(c)) {
            try (var q=query(c,"SELECT item_code FROM shop_items WHERE item_code=? FOR UPDATE",code);
                    var row=q.executeQuery()) { row.next(); }
        }
    }

    public static void lockTemplates(Connection c,String code,Period period) throws SQLException {
        if (!isMySql(c)) return;
        // Số mẫu hoạt động tối thiểu là bất biến của cả kỳ, nên khóa theo một thứ tự chung.
        String sql=period==null?"SELECT code FROM achievements WHERE code=? FOR UPDATE":
                "SELECT code FROM missions FORCE INDEX (PRIMARY) WHERE period=? ORDER BY code FOR UPDATE";
        try (var q=query(c,sql,period==null?code:period.name()); var rows=q.executeQuery()) {
            while (rows.next()) { /* Đọc hết các hàng trong phạm vi kỳ. */ }
        }
    }

    public static void editShop(Connection c,String code,ShopEdit change,String effectJson)throws SQLException {
        update(c,"UPDATE items SET name_vi=?,name_en=?,description_vi=?,description_en=?,effect_json=COALESCE(?,effect_json) WHERE code=?",
                change.nameVi(),change.nameEn(),change.descriptionVi(),change.descriptionEn(),effectJson,code);
        update(c,"UPDATE shop_items SET price=?,active=? WHERE item_code=?",change.price(),change.active(),code);
    }

    public static List<Template> templates(Connection c,boolean missions,String day,String week)throws SQLException {
        var rows=new ArrayList<Template>();
        String latest=GameDao.isMySql(c)
                ? "GREATEST(p.period_start,CAST(CASE WHEN d.period='DAY' THEN ? ELSE ? END AS DATE))"
                : "max(p.period_start,CASE WHEN d.period='DAY' THEN ? ELSE ? END)";
        String sql=missions?"""
                SELECT m.code,m.name,m.period,m.rule_json,m.active,coalesce(a.ongoing,0),
                    coalesce(a.completed,0),coalesce(a.claimed,0),NULL
                FROM missions m LEFT JOIN (
                    SELECT u.mission,count(DISTINCT CASE WHEN u.state='OPEN' AND u.period_start=%s THEN u.user_id END) ongoing,
                      count(DISTINCT CASE WHEN u.state IN ('COMPLETE','CLAIMED') THEN u.user_id END) completed,
                      count(DISTINCT CASE WHEN u.state='CLAIMED' THEN u.user_id END) claimed
                    FROM user_missions u JOIN missions d ON d.code=u.mission
                    JOIN (SELECT x.user_id,m.period,max(x.period_start) period_start FROM user_missions x
                      JOIN missions m ON m.code=x.mission GROUP BY x.user_id,m.period) p
                      ON p.user_id=u.user_id AND p.period=d.period
                    GROUP BY u.mission
                ) a ON a.mission=m.code ORDER BY m.period,m.code
                """.formatted(latest):"""
                SELECT a.code,a.name,NULL,a.rule_json,a.active,0,coalesce(u.total,0),coalesce(r.total,0),a.description
                FROM achievements a LEFT JOIN (SELECT achievement,count(*) total FROM user_achievements
                   WHERE unlocked_at IS NOT NULL GROUP BY achievement) u ON u.achievement=a.code
                LEFT JOIN (SELECT substr(event_key,13) code,count(*) total FROM reward_claims
                   WHERE event_key LIKE 'achievement:%' GROUP BY code) r ON r.code=a.code ORDER BY a.code
                """;
        try(var q=query(c,sql,missions?new Object[]{day,week}:new Object[0]);var r=q.executeQuery()){
            while(r.next()){
                String period=r.getString(3);
                rows.add(new Template(r.getString(1),period==null?null:Period.valueOf(period),
                        new TemplateEdit(r.getString(2),decodeRule(r.getString(4),r.getString(9)),r.getBoolean(5)),
                        r.getLong(6),r.getLong(7),r.getLong(8)));
            }
        }
        return List.copyOf(rows);
    }

    public static TemplateEdit template(Connection c,String code,boolean mission)throws SQLException {
        String sql=mission?"SELECT name,rule_json,active,NULL FROM missions WHERE code=?":
                "SELECT name,rule_json,active,description FROM achievements WHERE code=?";
        try(var q=query(c,sql,code);var r=q.executeQuery()){
            return r.next()?new TemplateEdit(r.getString(1),decodeRule(r.getString(2),r.getString(4)),r.getBoolean(3)):null;
        }
    }

    private static Rule decodeRule(String json,String description){
        var rule=JSON.fromJson(json,Rule.class);
        return description==null?rule:new Rule(rule.metric(),rule.target(),rule.group(),rule.nameEn(),description,
                rule.descriptionEn(),rule.gold(),rule.xp());
    }

    public static void editTemplate(Connection c,String code,boolean mission,TemplateEdit change)throws SQLException {
        String sql=mission?"UPDATE missions SET name=?,rule_json=?,active=? WHERE code=?":
                "UPDATE achievements SET name=?,description=?,rule_json=?,active=? WHERE code=?";
        if(mission)update(c,sql,change.name(),JSON.toJson(change.rule()),change.active(),code);
        else update(c,sql,change.name(),change.rule().description(),JSON.toJson(change.rule()),change.active(),code);
    }

    public static void createMission(Connection c,String code,Period period,TemplateEdit change)throws SQLException {
        update(c,"INSERT INTO missions(code,name,period,rule_json,active) VALUES(?,?,?,?,?)",
                code,change.name(),period.name(),JSON.toJson(change.rule()),change.active());
    }
    public static boolean hasPeriod(Connection c,String code,Period period)throws SQLException {
        try(var q=query(c,"SELECT 1 FROM missions WHERE code=? AND period=?",code,period.name());var r=q.executeQuery()){
            return r.next();
        }
    }
}
