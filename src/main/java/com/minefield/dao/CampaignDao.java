package com.minefield.dao;

import com.minefield.adventure.*;
import java.sql.*;
import java.util.*;
import static com.minefield.dao.GameDao.*;

/** Danh mục phát hành và tiến trình theo chủ phiên; MySQL dùng seed V001. */
public final class CampaignDao {
    private CampaignDao() {}
    static long levelId(Connection c,AdventureLevel level) throws SQLException {
        try(var q=query(c,"SELECT id FROM adventure_levels WHERE level_key=? AND version=?",level.id(),level.version());
                var r=q.executeQuery()) {
            if(!r.next()) throw new SQLException("Missing campaign level");
            return r.getLong(1);
        }
    }
    public static void prepareCatalog(Connection c) throws SQLException {
        if (isMySql(c)) return;
        for(var stage:Campaign.route()) {
            var l=stage.level();
            update(c,"INSERT INTO adventure_worlds(id,position,name) VALUES(?,?,?) ON CONFLICT(id) DO NOTHING",
                    l.world(),l.world(),"adv.world."+l.world());
            update(c,"""
                    INSERT INTO adventure_levels(world_id,level_key,version,position,name,map_json,active)
                    VALUES(?,?,?,?,?,?,NOT EXISTS(SELECT 1 FROM adventure_levels WHERE level_key=? AND active=1))
                    ON CONFLICT(level_key,version) DO UPDATE SET active=1
                    WHERE NOT EXISTS(SELECT 1 FROM adventure_levels WHERE level_key=? AND active=1)
                    """,l.world(),l.id(),l.version(),(stage.slot()-1)%6+1,l.nameVi(),JSON.toJson(l),l.id(),l.id());
        }
    }
    public static List<Campaign.Stage> prepare(Connection c,long owner) throws SQLException {
        prepareCatalog(c);
        var route=route(c);
        unlock(c,owner,route.get(0).level());
        return route;
    }
    public static List<Campaign.Stage> route(Connection c) throws SQLException {
        var active=new HashMap<String,AdventureLevel>();
        try(var q=query(c,"SELECT level_key,map_json FROM adventure_levels WHERE position<=6 AND active=1 AND draft=0");
                var r=q.executeQuery()) {
            while(r.next())active.put(r.getString(1),JSON.fromJson(r.getString(2),AdventureLevel.class));
        }
        var route=new ArrayList<Campaign.Stage>();
        for(var stage:Campaign.route()){
            var level=active.get(stage.level().id());
            if(level==null)throw new SQLException("Missing active campaign level "+stage.level().id());
            route.add(new Campaign.Stage(stage.slot(),level));
        }
        return List.copyOf(route);
    }

    public static List<AdventureLevel> independent(Connection c) throws SQLException {
        var levels=new ArrayList<AdventureLevel>();
        try(var q=query(c,"""
                SELECT map_json FROM adventure_levels WHERE position>6 AND active=1 AND draft=0 AND publication_id IS NOT NULL
                ORDER BY world_id,position
                """);
                var rows=q.executeQuery()) {
            while(rows.next()) levels.add(JSON.fromJson(rows.getString(1),AdventureLevel.class));
        }
        return List.copyOf(levels);
    }

    /** Khóa phiên bản được chọn đến khi slot đã commit để bật/tắt/phát hành tuần tự với Start. */
    public static boolean isIndependentActive(Connection c,AdventureLevel level) throws SQLException {
        String lock=isMySql(c)?" FOR SHARE":"";
        try(var q=query(c,"""
                SELECT map_json FROM adventure_levels
                WHERE level_key=? AND version=? AND position>6 AND active=1 AND draft=0 AND publication_id IS NOT NULL
                """+lock,level.id(),level.version());var rows=q.executeQuery()) {
            return rows.next() && level.equals(JSON.fromJson(rows.getString(1),AdventureLevel.class));
        }
    }
    public static List<Campaign.Chapter> chapters(Connection c) throws SQLException {
        var result=new ArrayList<Campaign.Chapter>();
        try(var q=query(c,"SELECT id,name_vi,name_en,description,theme FROM adventure_worlds ORDER BY position");
                var r=q.executeQuery()){
            while(r.next())result.add(new Campaign.Chapter(r.getInt(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5)));
        }
        return List.copyOf(result);
    }
    private static void unlock(Connection c,long owner,AdventureLevel l) throws SQLException {
        String conflict = isMySql(c) ? "ON DUPLICATE KEY UPDATE" : "ON CONFLICT(user_id,level_key) DO UPDATE SET";
        update(c, """
                INSERT INTO user_level_progress(user_id,level_key,last_level_id,unlocked) VALUES(?,?,?,1)
                %s unlocked=1
                """.formatted(conflict), owner, l.id(), levelId(c,l));
    }
    public static List<Campaign.Progress> list(Connection c,long owner,List<Campaign.Stage> route) throws SQLException {
        var result=new ArrayList<Campaign.Progress>();
        var chapters=chapters(c);
        var byKey=new HashMap<String,Campaign.Stage>();
        for(var stage:route)byKey.put(stage.level().id(),stage);
        // Giữ chính phiên bản đã đọc ở route dù Admin phát hành giữa hai SELECT ở READ COMMITTED.
        String versions=String.join(",",Collections.nCopies(route.size(),"(?,?)"));
        var params=new ArrayList<Object>(List.of(owner,owner,owner));
        for(var stage:route) {
            params.add(stage.level().id());
            params.add(stage.level().version());
        }
        boolean mysql = isMySql(c);
        String order = mysql ? "g.sequence" : "g.rowid";
        String moves = resultMoves(c, "campaign_result");
        try(var q=query(c,"""
                WITH saves AS (
                    SELECT l.level_key,g.id,row_number() OVER(
                        PARTITION BY l.level_key ORDER BY s.updated_at DESC,%s DESC) latest
                    FROM game_sessions g JOIN saved_games s ON s.session_id=g.id
                    JOIN adventure_levels l ON l.id=g.level_id WHERE g.user_id=? AND g.campaign_edition=1
                ), best AS (
                    SELECT level_id,min(elapsed_ms) elapsed,min(%s) moves
                    FROM game_sessions WHERE user_id=? AND campaign_edition=1 AND status='WON' GROUP BY level_id
                )
                SELECT a.level_key,p.unlocked,p.attempts,p.wins,p.best_stars,b.elapsed,b.moves,p.first_win_at,s.id
                FROM adventure_levels a LEFT JOIN user_level_progress p ON p.user_id=? AND p.level_key=a.level_key
                LEFT JOIN best b ON b.level_id=a.id LEFT JOIN saves s ON s.level_key=a.level_key AND s.latest=1
                WHERE (a.level_key,a.version) IN (%s) AND a.draft=0 ORDER BY a.world_id,a.position
                """.formatted(order,moves,versions),params.toArray());var r=q.executeQuery()){
            while(r.next()){
                var stage=byKey.get(r.getString(1));
                if(stage==null)continue;
                var chapter=chapters.stream().filter(x->x.id()==stage.level().world()).findFirst().orElseThrow();
                result.add(new Campaign.Progress(stage,r.getBoolean(2),r.getInt(3),r.getInt(4),r.getInt(5),
                        r.getObject(6)==null?null:r.getLong(6),r.getObject(7)==null?null:r.getInt(7),
                        r.getString(8),r.getString(9),chapter));
            }
        }
        result.sort(Comparator.comparingInt(p->p.stage().slot()));
        return List.copyOf(result);
    }
    public static void begin(Connection c,long owner,String session,AdventureLevel level) throws SQLException {
        long id=levelId(c,level);
        if(update(c,"UPDATE user_level_progress SET attempts=attempts+1,last_level_id=? WHERE user_id=? AND level_key=? AND unlocked=1",
                id,owner,level.id())!=1) throw new SQLException("Campaign level locked");
        update(c,"UPDATE game_sessions SET level_id=?,campaign_edition=1,gold_eligible=1 WHERE id=? AND user_id=?",id,session,owner);
    }
    /** Dấu kết quả trên UUID phiên, kỷ lục và mở khóa cùng commit hoặc cùng rollback. */
    public static Campaign.Completion finish(Connection c,long owner,String session,AdventureLevel level,
            AdventureEngine.Result result) throws SQLException {
        var route=route(c);
        int index=route.stream().filter(s->s.level().id().equals(level.id())).findFirst()
                .orElseThrow(()->new SQLException("Campaign layout mismatch")).slot()-1;
        int stars=Campaign.stars(level,result);
        if(stars==0) throw new SQLException("Expected a winning result");
        var next=index+1<route.size()?route.get(index+1).level():null;
        Campaign.Completion receipt;
        try(var q=query(c,"""
                SELECT g.campaign_result,p.wins,p.best_stars,
                  (SELECT min(h.elapsed_ms) FROM game_sessions h WHERE h.user_id=g.user_id AND h.level_id=g.level_id
                   AND h.campaign_edition=1 AND h.status='WON' AND h.campaign_result IS NOT NULL AND h.id<>g.id),
                  (SELECT min(%s) FROM game_sessions h
                   WHERE h.user_id=g.user_id AND h.level_id=g.level_id AND h.campaign_edition=1 AND h.status='WON' AND h.id<>g.id)
                FROM game_sessions g JOIN user_level_progress p ON p.user_id=g.user_id AND p.level_key=?
                JOIN adventure_levels l ON l.id=g.level_id AND l.level_key=p.level_key
                WHERE g.id=? AND g.user_id=? AND g.campaign_edition=1 AND p.unlocked=1 AND l.version=? AND l.draft=0
                """.formatted(resultMoves(c, "h.campaign_result")),level.id(),session,owner,level.version());var r=q.executeQuery()){
            if(!r.next()) throw new SQLException("Campaign progress unavailable");
            if(r.getString(1)!=null) return JSON.fromJson(r.getString(1),Campaign.Completion.class);
            boolean first=r.getInt(2)==0;
            Long ms=r.getObject(4)==null?null:r.getLong(4);
            Integer moves=r.getObject(5)==null?null:r.getInt(5);
            receipt=new Campaign.Completion(session,index+1,result,stars,Math.max(0,stars-r.getInt(3)),
                    first,first && (next==null || next.world()!=level.world()),first && next==null,ms,moves,
                    ms==null?result.elapsed():Math.min(ms,result.elapsed()),
                    moves==null?result.moves():Math.min(moves,result.moves()),next==null?null:next.id());
        }
        update(c,"UPDATE game_sessions SET campaign_stars=?,campaign_result=? WHERE id=? AND user_id=?",
                stars,JSON.toJson(receipt),session,owner);
        update(c,"""
                UPDATE user_level_progress SET wins=wins+1,best_stars=%s(best_stars,?),best_ms=?,best_moves=?,
                first_win_at=coalesce(first_win_at,CURRENT_TIMESTAMP) WHERE user_id=? AND level_key=?
                """.formatted(isMySql(c) ? "GREATEST" : "MAX"),stars,receipt.bestMs(),receipt.bestMoves(),owner,level.id());
        if(next!=null && receipt.firstWin()) unlock(c,owner,next);
        return receipt;
    }

    private static String resultMoves(Connection c, String column) throws SQLException {
        String extract = "JSON_EXTRACT(" + column + ",'$.result.moves')";
        return isMySql(c) ? "CAST(JSON_UNQUOTE(" + extract + ") AS UNSIGNED)" : extract;
    }

    /** Biên nhận đã commit cho một lần gửi lại cùng archive terminal. */
    public static Campaign.Completion receipt(Connection c, long owner, String session) throws SQLException {
        try (var q = query(c, "SELECT campaign_result FROM game_sessions WHERE id=? AND user_id=?", session, owner);
             var r = q.executeQuery()) {
            if (!r.next()) throw new SQLException("Adventure session unavailable", "02000");
            return JSON.fromJson(r.getString(1), Campaign.Completion.class);
        }
    }

    /** Bản lưu của tuyến thử được chơi tiếp sau khi người chơi mở đúng màn chính thức. */
    public static void requireUnlocked(Connection c,long owner,AdventureLevel level) throws SQLException {
        try(var q=query(c,"SELECT 1 FROM user_level_progress WHERE user_id=? AND level_key=? AND unlocked=1",
                owner,level.id());var r=q.executeQuery()){
            if(!r.next()) throw new SQLException("Campaign level locked");
        }
    }
}
