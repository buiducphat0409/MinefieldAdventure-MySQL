package com.minefield.dao;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import com.minefield.engine.Board;
import com.minefield.engine.GameRun;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Kho ván v1. Mỗi thao tác nhận connection đã xác thực chủ sở hữu từ
 * GameService.
 */
public final class GameDao {
    public static final Gson JSON = new GsonBuilder().setStrictness(Strictness.STRICT).create();
    public record Stored(int revision, GameRun.Header header, Board.Snapshot last, long processId,
            long processStart) {
    }
    public record Entry(String id, String mode, String difficulty, String status, long elapsed, String started,
            int rows, int cols, int mines, boolean eligible, String reason) {
    }
    public record Loaded(GameRun.Archive archive, int revision) {
    }

    private GameDao() {
    }

    public static PreparedStatement query(Connection c, String sql, Object... values) throws SQLException {
        var q = c.prepareStatement(sql);
        try {
            bind(q,values);
            return q;
        } catch (SQLException failure) {
            q.close();
            throw failure;
        }
    }

    static void bind(PreparedStatement statement,Object[] values) throws SQLException {
        for (int i=0;i<values.length;i++) statement.setObject(i+1,values[i]);
    }

    public static int update(Connection c, String sql, Object... values) throws SQLException {
        try (var q = query(c, sql, values)) {
            return q.executeUpdate();
        }
    }

    public static int write(Connection c, long owner, GameRun.Archive a, int expected, int written,
            boolean keepSlot, boolean official) throws SQLException {
        var h = a.header();
        var last = a.current();
        boolean mysql = isMySql(c);
        if (mysql) checkMySqlWrite(c, owner, a, expected, written);
        boolean ended = terminal(last.state());
        String reason = a.rankReason();
        int revision = expected + 1;
        String json = JSON.toJson(new Stored(revision, h, last, ProcessHandle.current().pid(),
                processStart(ProcessHandle.current())));
        if (mysql && expected == 0) {
            update(c, """
                    INSERT INTO game_sessions(id,user_id,mode,difficulty,status,seed,rules_version,generator_version,
                    initial_json,rank_eligible,rank_reason,daily_day,official_attempt,gold_eligible,elapsed_ms,ended_at)
                    VALUES(?,?,?,?,?,?,1,1,?,?,?,?,?,1,?,IF(?,CURRENT_TIMESTAMP(6),NULL))
                    """, h.id(), owner, h.mode().name(), h.difficulty(), last.state().name(),
                    h.initial().config().seed(), json, reason == null, reason, h.day(), official, last.elapsedMs(), ended);
        } else {
            if (expected == 0) {
                update(c, """
                        INSERT INTO game_sessions(id,user_id,mode,difficulty,status,seed,rules_version,generator_version,
                        initial_json,rank_eligible,rank_reason,daily_day,official_attempt,gold_eligible)
                        VALUES(?,?,?,?,?,?,1,1,?,?,?,?,?,1)
                        """, h.id(), owner, h.mode().name(), h.difficulty(), last.state().name(),
                        h.initial().config().seed(), json, reason == null ? 1 : 0, reason, h.day(), official ? 1 : 0);
            }
            String revisionMatch = "JSON_EXTRACT(initial_json,'$.revision')";
            if (mysql) revisionMatch = "CAST(" + revisionMatch + " AS UNSIGNED)";
            String mutable = mysql ? " AND status NOT IN ('WON','LOST','ABANDONED')" : "";
            int changed = update(c, """
                    UPDATE game_sessions SET initial_json=?,status=?,elapsed_ms=?,ended_at=CASE WHEN ? THEN
                    COALESCE(ended_at,CURRENT_TIMESTAMP) ELSE NULL END, rank_eligible=rank_eligible AND ?,
                    rank_reason=COALESCE(rank_reason,?) WHERE id=? AND user_id=?
                    AND %s=?%s
                    """.formatted(revisionMatch, mutable), json, last.state().name(), last.elapsedMs(), ended,
                    reason == null, reason, h.id(), owner, expected == 0 ? 1 : expected);
            if (changed != 1) throw staleRevision();
        }
        try (var q = c.prepareStatement(
                "INSERT INTO game_moves(session_id,seq,elapsed_ms,kind,payload_json) VALUES(?,?,?,?,?)")) {
            for (int i = written; i < a.moves().size(); i++) {
                var move = a.moves().get(i);
                q.setString(1, h.id());
                q.setInt(2, i);
                q.setLong(3, move.atMs());
                q.setString(4, move.kind().name());
                q.setString(5, JSON.toJson(move));
                q.addBatch();
            }
            q.executeBatch();
        }
        if (keepSlot && !ended) writeSlot(c, h.id(), revision, last);
        else update(c, "DELETE FROM saved_games WHERE session_id=?", h.id());
        return revision;
    }

    static void writeSlot(Connection c, String id, int revision, Object snapshot) throws SQLException {
        String upsert = isMySql(c)
                ? "AS incoming ON DUPLICATE KEY UPDATE revision=incoming.revision,"
                    + "snapshot_json=incoming.snapshot_json,updated_at=CURRENT_TIMESTAMP(6)"
                : "ON CONFLICT(session_id) DO UPDATE SET revision=excluded.revision,"
                    + "snapshot_json=excluded.snapshot_json,updated_at=CURRENT_TIMESTAMP";
        update(c, "INSERT INTO saved_games(session_id,revision,snapshot_json) VALUES(?,?,?) " + upsert,
                id, revision, JSON.toJson(snapshot));
    }

    static boolean isMySql(Connection c) throws SQLException {
        return "MySQL".equals(c.getMetaData().getDatabaseProductName());
    }

    private static SQLException staleRevision() {
        return new SQLException("Stale game revision", "40001");
    }

    // Xác minh tiền tố đã lưu trước khi thêm lệnh. UPDATE kèm revision là trọng tài cuối cùng.
    private static void checkMySqlWrite(Connection c, long owner, GameRun.Archive next, int expected,
            int written) throws SQLException {
        try {
            String id = next.header().id();
            if (!java.util.UUID.fromString(id).toString().equals(id) || expected < 0 || written < 0
                    || written > next.moves().size() || expected == 0 && written != 0)
                throw new IllegalArgumentException();
        } catch (IllegalArgumentException invalid) {
            throw new SQLException("Invalid game data", "22000");
        }
        if (expected == 0) return;
        var previous = read(c, owner, next.header().id(), false);
        if (previous.revision() != expected || terminal(previous.archive().current().state())
                || !previous.archive().header().equals(next.header())
                || !previous.archive().moves().equals(next.moves().subList(0, written)))
            throw staleRevision();
    }

    public static long processStart(ProcessHandle process) {
        return process.info().startInstant().map(java.time.Instant::toEpochMilli).orElse(0L);
    }

    public static boolean terminal(Board.State state) {
        return state == Board.State.WON || state == Board.State.LOST || state == Board.State.ABANDONED;
    }

    public static Loaded read(Connection c, long owner, String id, boolean slot) throws SQLException {
        String sql = """
                SELECT g.initial_json,g.rank_reason,g.rank_eligible,s.snapshot_json,s.revision,g.generator_version,g.rules_version
                FROM game_sessions g LEFT JOIN saved_games s ON s.session_id=g.id WHERE g.id=? AND g.user_id=?
                """;
        try (var q = query(c, sql, id, owner); var row = q.executeQuery()) {
            if (!row.next() || slot && row.getString(4) == null)
                throw new SQLException("Game unavailable", "02000");
            if (row.getInt(6) != 1 || row.getInt(7) != 1)
                throw new SQLException("Unsupported rules");
            var meta = JSON.fromJson(row.getString(1), Stored.class);
            if (meta.revision() < 1 || !id.equals(meta.header().id()))
                throw new IllegalArgumentException();
            var last = meta.last();
            if (slot && (meta.revision() != row.getInt(5)
                    || !last.equals(JSON.fromJson(row.getString(4), Board.Snapshot.class))))
                throw new IllegalArgumentException("Snapshot mismatch");
            if (slot && terminal(last.state()))
                throw new IllegalArgumentException("Terminal game has a save slot");
            List<GameRun.Move> moves = new ArrayList<>();
            try (var m = query(c,
                    "SELECT seq,kind,elapsed_ms,payload_json FROM game_moves WHERE session_id=? ORDER BY seq", id);
                    var records = m.executeQuery()) {
                while (records.next()) {
                    var move = JSON.fromJson(records.getString(4), GameRun.Move.class);
                    if (records.getInt(1) != moves.size() || !move.kind().name().equals(records.getString(2))
                            || move.atMs() != records.getLong(3))
                        throw new IllegalArgumentException("Invalid sequence");
                    moves.add(move);
                }
            }
            String reason = row.getString(2);
            if (!row.getBoolean(3) && reason == null)
                reason = "INELIGIBLE";
            return new Loaded(new GameRun.Archive(meta.header(), moves, last, reason), meta.revision());
        } catch (RuntimeException corrupt) {
            throw new SQLException("Invalid save format", "22000");
        }
    }

    public static List<Entry> list(Connection c, long owner, boolean slots, String search, String mode,
            String state, int page) throws SQLException {
        return list(c,owner,slots,new HistoryFilter(search,mode,state,"",null,null),page,20);
    }

    public record HistoryFilter(String search,String mode,String state,String difficulty,
            java.time.LocalDate start,java.time.LocalDate end) {
        public HistoryFilter {
            if (java.time.LocalDate.MAX.equals(end) || start!=null && end!=null && end.isBefore(start))
                throw new IllegalArgumentException("Invalid history dates");
        }
    }

    public static List<Entry> list(Connection c,long owner,boolean slots,HistoryFilter filter,int page,int limit)
            throws SQLException {
        String searchColumns = isMySql(c)
                ? "CONCAT(g.id,' ',g.mode,' ',COALESCE(g.difficulty,''),' ',g.started_at)"
                : "g.id||' '||g.mode||' '||COALESCE(g.difficulty,'')||' '||g.started_at";
        String sql = """
                SELECT g.id,g.mode,g.difficulty,g.status,g.elapsed_ms,g.started_at,g.`rows`,g.cols,g.mines,
                       g.rejection IS NULL,g.rejection
                FROM analytics_sessions g
                """
                + (slots ? " JOIN saved_games s ON s.session_id=g.id " : "")
                + """
                        WHERE g.user_id=? AND (?='' OR g.mode=?) AND (?='' OR g.status=?)
                        AND (?='' OR g.difficulty=?) AND (? IS NULL OR g.started_at>=?)
                        AND (? IS NULL OR g.started_at<?)
                        AND INSTR(LOWER(%s),LOWER(?))>0
                        ORDER BY g.started_at DESC,g.sequence DESC LIMIT ? OFFSET ?
                        """.formatted(searchColumns);
        List<Entry> result = new ArrayList<>();
        var from=StatisticsDao.boundary(filter.start());
        var until=StatisticsDao.boundary(filter.end()==null?null:filter.end().plusDays(1));
        try (var q = query(c, sql, owner, filter.mode(),filter.mode(),filter.state(),filter.state(),
                filter.difficulty(),filter.difficulty(),from,from,until,until,filter.search(),limit,20L*page);
                var r = q.executeQuery()) {
            while (r.next())
                result.add(entry(r));
        }
        return List.copyOf(result);
    }

    public static Entry detail(Connection c,long owner,String id) throws SQLException {
        try (var q=query(c,"""
                SELECT id,mode,difficulty,status,elapsed_ms,started_at,`rows`,cols,mines,rejection IS NULL,rejection
                FROM analytics_sessions WHERE user_id=? AND id=?
                """,owner,id);var r=q.executeQuery()) {
            if (!r.next()) throw new SQLException("Game unavailable", "02000");
            return entry(r);
        }
    }

    static Entry entry(ResultSet r) throws SQLException {
        return new Entry(r.getString(1),r.getString(2),r.getString(3),r.getString(4),r.getLong(5),
                r.getString(6),r.getInt(7),r.getInt(8),r.getInt(9),r.getBoolean(10),r.getString(11));
    }
}
