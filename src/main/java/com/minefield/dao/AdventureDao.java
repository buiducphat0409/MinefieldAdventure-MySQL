package com.minefield.dao;

import com.minefield.adventure.*;
import java.sql.*;
import java.util.*;
import static com.minefield.dao.GameDao.*;

/** Codec Adventure v1–v4 cho ba bảng lưu trữ phiên có sẵn. */
public final class AdventureDao {
    private AdventureDao() {
    }
    public record Stored(int format, int revision, AdventureLevel level, int mines,
            AdventureEngine.Snapshot last) {
    }
    public record Loaded(AdventureEngine.Archive archive, int revision, boolean campaign, boolean linked) {
    }

    public static void write(Connection c, long owner, String id, AdventureEngine.Archive data, int expected,
            int written) throws SQLException {
        if (expected < 0 || written < 0 || written > data.turns().size() || expected == 0 && written != 0)
            throw new SQLException("Invalid Adventure revision", "40001");
        boolean mysql = isMySql(c);
        var last = data.snapshot();
        int next = Math.incrementExact(expected);
        String json = JSON.toJson(new Stored(data.format(), next, data.level(), data.level().count('*'), last));
        if (expected == 0) {
            update(c, """
                    INSERT INTO game_sessions(id,user_id,mode,status,seed,rules_version,generator_version,
                    initial_json,rank_eligible,rank_reason) VALUES(?,?,'ADVENTURE','PLAYING',0,1,1,?,0,'ADVENTURE')
                    """, id, owner, json);
        }
        boolean ended = terminal(last.state());
        String revision = "JSON_EXTRACT(initial_json,'$.revision')";
        if (mysql) revision = "CAST(" + revision + " AS UNSIGNED)";
        String mutable = mysql ? " AND status NOT IN ('WON','LOST','ABANDONED')" : "";
        int changed = update(c, """
                UPDATE game_sessions SET initial_json=?,status=?,elapsed_ms=?,
                ended_at=CASE WHEN ? THEN COALESCE(ended_at,CURRENT_TIMESTAMP) ELSE NULL END
                WHERE id=? AND user_id=? AND mode='ADVENTURE' AND %s=?%s
                """.formatted(revision, mutable), json, last.state().name(), last.elapsed(), ended,
                id, owner, expected == 0 ? next : expected);
        if (changed != 1)
            throw new SQLException("Adventure save is stale or unavailable", "40001");
        try (var q = c.prepareStatement(
                "INSERT INTO game_moves(session_id,seq,elapsed_ms,kind,payload_json) VALUES(?,?,?,?,?)")) {
            for (int i = written; i < data.turns().size(); i++) {
                var turn = data.turns().get(i);
                q.setString(1, id);
                q.setInt(2, i);
                q.setLong(3, turn.elapsed());
                q.setString(4, turn.action().name());
                q.setString(5, JSON.toJson(turn));
                q.addBatch();
            }
            q.executeBatch();
        }
        if (ended) update(c, "DELETE FROM saved_games WHERE session_id=?", id);
        else writeSlot(c, id, next, last);
    }

    public static Loaded read(Connection c, long owner, String id, boolean slot) throws SQLException {
        try (var q = query(c, """
                SELECT g.initial_json,s.snapshot_json,s.revision,g.rules_version,g.generator_version,g.level_id,g.campaign_edition
                FROM game_sessions g LEFT JOIN saved_games s ON g.id=s.session_id
                WHERE g.id=? AND g.user_id=? AND g.mode='ADVENTURE'
                """, id, owner); var r = q.executeQuery()) {
            if (!r.next() || slot && r.getString(2) == null)
                throw new SQLException("Adventure session unavailable");
            var meta = JSON.fromJson(r.getString(1), Stored.class);
            if ((meta.format() < 1 || meta.format() > 4) || meta.revision() < 1 || r.getInt(4) != 1 || r.getInt(5) != 1)
                throw new SQLException("Unsupported Adventure archive");
            if (slot && (r.getInt(3) != meta.revision()
                    || !meta.last().equals(JSON.fromJson(r.getString(2), AdventureEngine.Snapshot.class))))
                throw new SQLException("Adventure slot mismatch");
            var turns = new ArrayList<AdventureEngine.Turn>();
            try (var m = query(c,
                    "SELECT seq,elapsed_ms,kind,payload_json FROM game_moves WHERE session_id=? ORDER BY seq", id);
                    var rows = m.executeQuery()) {
                while (rows.next()) {
                    var t = JSON.fromJson(rows.getString(4), AdventureEngine.Turn.class);
                    if (rows.getInt(1) != turns.size() || rows.getLong(2) != t.elapsed()
                            || !rows.getString(3).equals(t.action().name()))
                        throw new SQLException("Invalid adventure sequence");
                    turns.add(t);
                }
            }
            return new Loaded(new AdventureEngine.Archive(meta.format(), meta.level(), turns, meta.last()), meta.revision(),r.getInt(7)==1,r.getObject(6)!=null);
        } catch (RuntimeException corrupt) {
            throw new SQLException("Invalid Adventure save", corrupt);
        }
    }
}
