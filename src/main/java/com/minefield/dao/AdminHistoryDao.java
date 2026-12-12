package com.minefield.dao;

import com.minefield.model.AdminHistory.Event;
import com.minefield.model.AdminHistory.HistoryFilter;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import static com.minefield.dao.GameDao.query;

/** Hợp nhất hình dạng bản ghi đọc. Mỗi phân hệ đọc đúng bảng lịch sử của nó. */
public final class AdminHistoryDao {
    private AdminHistoryDao() {}

    public static List<Event> list(Connection c,HistoryFilter filter,int size,long offset)throws SQLException {
        boolean mysql=GameDao.isMySql(c);
        String details=switch(filter.kind()){
            case TRANSACTIONS -> """
                SELECT x.id,x.user_id,'PURCHASE' type,x.item_code subject,x.quantity,x.unit_price,
                    -(x.quantity*x.unit_price) gold,NULL xp,NULL session_id,NULL stage,NULL period,NULl effect,x.created_at stamp,
                    'SHOP' source,'COMMITTED' status,x.%s seq
                FROM transactions x
                """;
            case USAGE -> """
                SELECT x.id,x.user_id,'USE' type,x.item_code subject,1 quantity,NULL unit_price,
                    NULL gold,NULL xp,x.session_id,l.level_key stage,NULL period,x.effect_json effect,x.created_at stamp,
                    'ADVENTURE' source,'APPLIED' status,x.%s seq
                FROM item_usage_logs x JOIN game_sessions g ON g.id=x.session_id
                LEFT JOIN adventure_levels l ON l.id=g.level_id
                """;
            case REWARDS -> """
                SELECT x.event_key id,x.user_id,upper(CASE WHEN instr(x.event_key,':')>0
                    THEN substr(x.event_key,1,instr(x.event_key,':')-1) ELSE x.event_key END) type,
                    CASE WHEN x.event_key LIKE 'mission:%%' THEN substr(x.event_key,9,length(x.event_key)-19)
                         WHEN x.event_key LIKE 'achievement:%%' THEN substr(x.event_key,13) END subject,
                    NULL quantity,NULL unit_price,x.gold,x.xp,NULL session_id,NULL stage,
                    CASE WHEN x.event_key LIKE 'mission:%%' THEN substr(x.event_key,-10) END period,
                    NULL effect,x.created_at stamp,'PROGRESSION' source,'CLAIMED' status,x.%s seq
                FROM reward_claims x WHERE x.gold>0 OR x.xp>0
                """;
        };
        details=details.formatted(mysql?"sequence":"rowid");
        String order=filter.oldest()?" ASC":" DESC";
        var events=new ArrayList<Event>();
        if (!mysql) LeaderboardDao.registerSearch(c);
        try(var q=query(c,"""
                SELECT h.id,u.username,p.display_name,h.type,h.subject,h.quantity,h.unit_price,h.gold,h.xp,
                    h.session_id,h.stage,h.period,h.effect,h.stamp,h.source,h.status
                FROM (
                """+details+"""
                ) h JOIN users u ON u.id=h.user_id JOIN user_profiles p ON p.user_id=h.user_id
                WHERE (%s OR %s)
                    AND (? IS NULL OR h.type=?) AND (? IS NULL OR h.subject=?)
                """.formatted(LeaderboardDao.search(mysql,"u.username"),LeaderboardDao.search(mysql,"p.display_name"))
                +AdminDao.dates("h.stamp")+" ORDER BY h.stamp"+order+",h.seq"+order+" LIMIT ? OFFSET ?",
                AdminDao.dateArgs(filter.start(),filter.end(),new Object[]{filter.search(),filter.search(),filter.type(),filter.type(),
                    filter.subject(),filter.subject()},size,offset));var r=q.executeQuery()){
            while(r.next())events.add(new Event(r.getString(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),
                    number(r,6),number(r,7),number(r,8),number(r,9),r.getString(10),r.getString(11),r.getString(12),
                    r.getString(13),r.getString(14),r.getString(15),r.getString(16)));
        }finally{if (!mysql) LeaderboardDao.closeSearch(c);}
        return List.copyOf(events);
    }

    private static Long number(java.sql.ResultSet r,int column)throws SQLException {
        long value=r.getLong(column);
        return r.wasNull()?null:value;
    }
}
