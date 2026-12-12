package com.minefield.dao;

import com.minefield.adventure.AdventureLevel;
import com.minefield.adventure.Campaign;
import com.minefield.service.AdventureAdminService.Version;
import com.minefield.service.AdventureAdminService.Validation;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import static com.minefield.dao.GameDao.*;

/** Bản nháp có thể cập nhật, cấu hình đã phát hành giữ nguyên để phục vụ archive. */
public final class AdventureAdminDao {
    private AdventureAdminDao() {}

    public static List<Version> versions(Connection c,String key) throws SQLException {
        var rows=new ArrayList<Version>();
        try(var q=query(c,"""
                SELECT id,position,map_json,active,draft,no_guess,validation_json,publication_id
                FROM adventure_levels WHERE (? IS NULL OR level_key=?) AND (active=1 OR draft=1 OR
                  version=1 OR publication_id IS NOT NULL OR EXISTS
                    (SELECT 1 FROM game_sessions WHERE level_id=adventure_levels.id AND campaign_edition=1))
                ORDER BY world_id,position,version DESC
                """,key,key);var r=q.executeQuery()){
            while(r.next()){
                var level=JSON.fromJson(r.getString(3),AdventureLevel.class);
                int position=r.getInt(2);
                rows.add(new Version(r.getLong(1),position<=6?(level.world()-1)*6+position:0,level,r.getBoolean(4),
                        r.getBoolean(5),r.getBoolean(6),JSON.fromJson(r.getString(7),Validation.class),
                        r.getObject(8)==null?null:r.getLong(8)));
            }
        }
        return List.copyOf(rows);
    }

    /** Phiên bản gốc là hàng ổn định để tuần tự hóa mọi lần sửa/kiểm/phát hành của màn. */
    public static void lockLevel(Connection c,String key) throws SQLException {
        if (!isMySql(c)) return;
        try (var q=query(c,"SELECT id FROM adventure_levels WHERE level_key=? AND version=1 FOR UPDATE",key);
                var row=q.executeQuery()) {
            if (!row.next()) throw new SQLException("Missing campaign level","02000");
        }
    }

    public static void lockChapter(Connection c,int id) throws SQLException {
        if (!isMySql(c)) return;
        try (var q=query(c,"SELECT id FROM adventure_worlds WHERE id=? FOR UPDATE",id);
                var row=q.executeQuery()) {
            if (!row.next()) throw new SQLException("Missing chapter","02000");
        }
    }

    public static int nextVersion(Connection c,String key)throws SQLException {
        try(var q=query(c,"SELECT max(version) FROM adventure_levels WHERE level_key=?",key);var r=q.executeQuery()){
            r.next();
            return Math.incrementExact(r.getInt(1));
        }
    }

    public static void insertDraft(Connection c,AdventureLevel level,int position,boolean noGuess)throws SQLException {
        update(c,"""
                INSERT INTO adventure_levels(world_id,level_key,version,position,name,map_json,active,draft,no_guess)
                VALUES(?,?,?,?,?,?,0,1,?)
                """,level.world(),level.id(),level.version(),position,level.nameVi(),JSON.toJson(level),noGuess);
    }

    public static int position(Connection c,long rowId)throws SQLException {
        try(var q=query(c,"SELECT position FROM adventure_levels WHERE id=?",rowId);var rows=q.executeQuery()) {
            if(!rows.next()) throw new SQLException("Missing Adventure version","02000");
            return rows.getInt(1);
        }
    }

    public static int nextIndependentPosition(Connection c,int world)throws SQLException {
        try(var q=query(c,"SELECT COALESCE(MAX(position),6) FROM adventure_levels WHERE world_id=? AND position>6",world);
                var rows=q.executeQuery()) {
            rows.next();
            return Math.incrementExact(rows.getInt(1));
        }
    }

    public static void setIndependentActive(Connection c,long id,boolean active)throws SQLException {
        if(update(c,"UPDATE adventure_levels SET active=? WHERE id=? AND position>6 AND draft=0 AND active<>?",active,id,active)!=1)
            throw new SQLException("Stale independent Adventure version","40001");
    }

    public static void editDraft(Connection c,long id,AdventureLevel l,boolean noGuess)throws SQLException {
        update(c,"UPDATE adventure_levels SET name=?,map_json=?,no_guess=?,validation_json=NULL WHERE id=? AND draft=1",
                l.nameVi(),JSON.toJson(l),noGuess,id);
    }

    public static void validation(Connection c,long id,Validation value)throws SQLException {
        update(c,"UPDATE adventure_levels SET validation_json=? WHERE id=? AND draft=1",JSON.toJson(value),id);
    }

    public static void publish(Connection c,String key,long draft,long audit)throws SQLException {
        update(c,"UPDATE adventure_levels SET active=0 WHERE level_key=? AND active=1",key);
        if(update(c,"UPDATE adventure_levels SET active=1,draft=0,publication_id=? WHERE id=? AND draft=1",audit,draft)!=1)
            throw new SQLException("Stale Adventure draft");
    }

    public static void editChapter(Connection c,Campaign.Chapter chapter)throws SQLException {
        update(c,"UPDATE adventure_worlds SET name_vi=?,name_en=?,description=?,theme=? WHERE id=?",
                chapter.nameVi(),chapter.nameEn(),chapter.description(),chapter.theme(),chapter.id());
    }
}
