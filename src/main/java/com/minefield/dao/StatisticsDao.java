package com.minefield.dao;

import com.minefield.adventure.Campaign;
import com.minefield.engine.BoardConfig;
import com.minefield.engine.GameMode;
import com.minefield.engine.PlayerLevel;
import com.minefield.engine.modes.Challenges;
import com.minefield.service.Analytics.*;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import static com.minefield.dao.GameDao.query;

/** Tổng hợp có phạm vi chủ tài khoản. Các truy vấn báo cáo chỉ dùng metadata và ledger. */
public final class StatisticsDao {
    private StatisticsDao() {}
    private static final DateTimeFormatter UTC = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
            .withZone(ZoneOffset.UTC);
    static String totalsSql(Connection c) throws SQLException {
        // Biểu đồ cũ dùng Double. AVG trên BIGINT MySQL mặc định làm tròn đến bốn chữ số thập phân.
        String millis=GameDao.isMySql(c)?"(elapsed_ms * 1e0)":"elapsed_ms";
        return """
                count(*),count(CASE WHEN status='WON' THEN 1 END),count(CASE WHEN status='LOST' THEN 1 END),
                count(CASE WHEN status='ABANDONED' THEN 1 END),count(CASE WHEN ended_at IS NULL
                    AND status NOT IN ('WON','LOST','ABANDONED') THEN 1 END),
                count(CASE WHEN rejection IS NULL THEN 1 END),%s,avg(%s),
                avg(CASE WHEN status='WON' THEN %s END)
                """.formatted(sum(c,"elapsed_ms"),millis,millis);
    }

    static String sum(Connection c,String column) throws SQLException {
        return GameDao.isMySql(c)
                ? "LEAST(COALESCE(SUM("+column+"),0),9223372036854775807)"
                : "cast(total("+column+") AS INTEGER)";
    }
    private record Where(String sql, List<Object> args) {
        Object[] values() { return args.toArray(); }
    }
    public record Candidate(String id, BoardConfig board, int first) {}
    public record Proof(String id, boolean verified) {}

    /** Chỉ nạp tối đa một lô cấu hình, không nạp Snapshot hay nhật ký để cấp chứng nhận. */
    public static List<Candidate> pending(Connection c, Long owner, String difficulty, String after) throws SQLException {
        var result = new ArrayList<Candidate>();
        try (var q = query(c, """
                SELECT id,`rows`,cols,mines,seed,first_cell
                FROM analytics_sessions WHERE mode='NO_GUESS' AND status='WON' AND rank_eligible=1
                  AND rank_reason IS NULL AND rank_exclusion IS NULL AND admin_exclusion_id IS NULL
                  AND no_guess_verified IS NULL
                  AND restriction IS NULL AND ended_at IS NOT NULL AND id>?
                  AND (? IS NULL OR user_id=?) AND (? IS NULL OR difficulty=?)
                ORDER BY id LIMIT 32
                """, after,owner,owner,difficulty,difficulty); var rows=q.executeQuery()) {
            while (rows.next()) result.add(new Candidate(rows.getString(1),
                    new BoardConfig(rows.getInt(2),rows.getInt(3),rows.getInt(4),rows.getLong(5),true,false),
                    rows.getObject(6)==null ? -1 : rows.getInt(6)));
        }
        return List.copyOf(result);
    }

    public static void saveProofs(Connection c, List<Proof> proofs) throws SQLException {
        try (var statement=c.prepareStatement("""
                UPDATE game_sessions SET no_guess_verified=? WHERE id=? AND mode='NO_GUESS'
                  AND status='WON' AND rank_eligible=1 AND rank_reason IS NULL
                  AND rank_exclusion IS NULL AND admin_exclusion_id IS NULL AND no_guess_verified IS NULL
                """)) {
            for (var proof:proofs) {
                statement.setBoolean(1,proof.verified());
                statement.setString(2,proof.id());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    public static Dashboard dashboard(Connection c,long owner,Filter filter,LocalDate today) throws SQLException {
        var where=where(c,owner,filter);
        boolean trend=filter.difficulty()!=null && (filter.mode()==GameMode.CLASSIC || filter.mode()==GameMode.NO_GUESS
                || filter.mode()==GameMode.TIME_ATTACK);
        var scope="""
                SELECT mode,difficulty,stamp,status,ended_at,elapsed_ms,rejection
                FROM analytics_sessions
                """+where.sql();
        var reports=summarize(c,scope,where.values(),filter.bucket(),true,trend);
        return new Dashboard(reports.totals(),reports.modes(),reports.activity(),ledger(c,owner,filter),
                chapters(c,owner),account(c,owner,today),reports.trend());
    }

    record Reports(Totals totals,List<ModeTotals> modes,List<Activity> activity,List<BestPoint> trend) {}

    /** Gom nhiều biểu đồ từ một tập metadata. Không đọc archive hoặc dựng lại luật nhiều lần. */
    static Reports summarize(Connection c,String scope,Object[] args,Bucket grouping,boolean byDifficulty,boolean trend)
            throws SQLException {
        boolean mysql=GameDao.isMySql(c);
        // LIMIT giữ CTE MySQL ở dạng materialized. Từng phép tổng hợp đọc cùng kết quả của view V001.
        String with="WITH report_scope AS "+(mysql?"(":"MATERIALIZED (")+scope
                +(mysql?" LIMIT 18446744073709551615) ":") ");
        String totals=totalsSql(c);
        String bucket=bucket(c,"stamp",grouping);
        String modes=byDifficulty?"mode,difficulty":"mode,NULL";
        String best=byDifficulty ? "min(CASE WHEN status='WON' AND ended_at IS NOT NULL THEN elapsed_ms END)" : "NULL";
        String sql=with+"SELECT 0 AS section,NULL AS game_mode,NULL AS tier,NULL AS period_day,"+totals
                +",NULL AS best FROM report_scope"
                +" UNION ALL SELECT 1,"+modes+",NULL,"+totals+","+best+" FROM report_scope GROUP BY mode"
                +(byDifficulty?",difficulty":"")
                +" UNION ALL SELECT 2,NULL,NULL,"+bucket+","+totals+",NULL FROM report_scope GROUP BY "+bucket;
        if (trend) {
            sql+=" UNION ALL SELECT 3,NULL,NULL,"+bucket+",0,0,0,0,0,0,0,NULL,NULL,"
                    +"min(min(elapsed_ms)) OVER(ORDER BY "+bucket+") FROM report_scope WHERE rejection IS NULL GROUP BY "+bucket;
        }
        Totals overview=null;
        var byMode=new ArrayList<ModeTotals>();
        var activity=new ArrayList<Activity>();
        var trends=new ArrayList<BestPoint>();
        try(var q=query(c,sql+" ORDER BY section,game_mode,tier,period_day",args);var rows=q.executeQuery()) {
            while(rows.next()) switch(rows.getInt(1)) {
                case 0 -> overview=totals(rows,5);
                case 1 -> byMode.add(new ModeTotals(GameMode.valueOf(rows.getString(2)),rows.getString(3),
                        totals(rows,5),optionalLong(rows,14)));
                case 2 -> activity.add(new Activity(LocalDate.parse(rows.getString(4)),totals(rows,5)));
                case 3 -> trends.add(new BestPoint(LocalDate.parse(rows.getString(4)),rows.getLong(14)));
                default -> throw new SQLException("Unknown report section");
            }
        }
        return new Reports(overview,List.copyOf(byMode),List.copyOf(activity),List.copyOf(trends));
    }

    static Totals totals(ResultSet r,int i) throws SQLException {
        return new Totals(r.getLong(i),r.getLong(i+1),r.getLong(i+2),r.getLong(i+3),r.getLong(i+4),
                r.getLong(i+5),r.getLong(i+6),optionalDouble(r,i+7),optionalDouble(r,i+8));
    }
    private static Long optionalLong(ResultSet r,int i) throws SQLException {
        long n=r.getLong(i);
        return r.wasNull()?null:n;
    }

    private static Double optionalDouble(ResultSet r,int i) throws SQLException {
        double value=r.getDouble(i);
        return r.wasNull()?null:value;
    }

    private static Where where(Connection c,long owner,Filter f) throws SQLException {
        var sql=new StringBuilder(" WHERE user_id=?");
        var args=new ArrayList<Object>();
        args.add(owner);
        add(sql,args," AND mode=?",f.mode()==null?null:f.mode().name());
        add(sql,args," AND difficulty=?",f.difficulty());
        add(sql,args," AND status=?",f.result()==null?null:f.result().name());
        String start=boundary(f.start()), end=boundary(f.end()==null?null:f.end().plusDays(1));
        if (GameDao.isMySql(c) && (start!=null || end!=null)) {
            // COALESCE trong view dùng để hiển thị. So sánh cột gốc để optimizer dùng được index.
            sql.append(" AND ((ended_at IS NOT NULL");
            add(sql,args," AND ended_at>=?",start);
            add(sql,args," AND ended_at<?",end);
            sql.append(") OR (ended_at IS NULL");
            add(sql,args," AND started_at>=?",start);
            add(sql,args," AND started_at<?",end);
            sql.append("))");
        } else {
            add(sql,args," AND stamp>=?",start);
            add(sql,args," AND stamp<?",end);
        }
        switch (f.eligibility()) {
            case RANKED -> sql.append(" AND rejection IS NULL");
            case UNRANKED -> sql.append(" AND rejection IS NOT NULL");
            default -> {}
        }
        return new Where(sql.toString(),args);
    }

    private static void add(StringBuilder sql,List<Object> args,String condition,Object value) {
        if (value!=null) {
            sql.append(condition);
            args.add(value);
        }
    }

    public static String boundary(LocalDate date) {
        return date==null?null:UTC.format(date.atStartOfDay(Challenges.ZONE).toInstant());
    }

    static String bucket(Connection c,String stamp,Bucket bucket) throws SQLException {
        // Mốc dữ liệu sau khi phát hành ở UTC+07. Khoảng lọc dùng ZoneId ở Java.
        if (GameDao.isMySql(c)) {
            String day="DATE(DATE_ADD("+stamp+", INTERVAL 7 HOUR))";
            return switch (bucket) {
                case DAY -> day;
                case WEEK -> "DATE_SUB("+day+", INTERVAL WEEKDAY("+day+") DAY)";
                case MONTH -> "DATE_SUB("+day+", INTERVAL (DAYOFMONTH("+day+")-1) DAY)";
            };
        }
        return switch (bucket) {
            case DAY -> "date("+stamp+",'+7 hours')";
            case WEEK -> "date("+stamp+",'+7 hours','-6 days','weekday 1')";
            case MONTH -> "date("+stamp+",'+7 hours','start of month')";
        };
    }

    private static List<LedgerPoint> ledger(Connection c,long owner,Filter filter) throws SQLException {
        var out=new ArrayList<LedgerPoint>();
        String key=bucket(c,"stamp",filter.bucket());
        var sql=new StringBuilder("""
                WITH events AS (
                    SELECT created_at AS stamp,xp,gold,%s AS spent FROM reward_claims WHERE user_id=?
                    UNION ALL SELECT created_at,0,0,quantity*unit_price FROM transactions WHERE user_id=?
                ) SELECT
                """.formatted(EconomyDao.dailyAutoSpending())).append(key).append("""
                ,%s,%s,%s FROM events WHERE 1=1
                """.formatted(sum(c,"xp"),sum(c,"gold"),sum(c,"spent")));
        var args=new ArrayList<Object>();
        args.add(owner); args.add(owner);
        add(sql,args," AND stamp>=?",boundary(filter.start()));
        add(sql,args," AND stamp<?",boundary(filter.end()==null?null:filter.end().plusDays(1)));
        try (var q=query(c,sql+" GROUP BY 1 ORDER BY 1",args.toArray());var rows=q.executeQuery()) {
            while (rows.next()) out.add(new LedgerPoint(LocalDate.parse(rows.getString(1)),rows.getLong(2),
                    rows.getLong(3),rows.getLong(4)));
        }
        return List.copyOf(out);
    }

    /** Đọc Campaign theo một tài khoản hoặc toàn hệ thống khi người gọi quản trị truyền null. */
    public static List<Chapter> chapters(Connection c,Long owner) throws SQLException {
        var out=new ArrayList<Chapter>();
        try (var q=query(c,"""
                SELECT w.position,count(CASE WHEN p.wins>0 THEN 1 END),coalesce(sum(p.best_stars),0)
                FROM adventure_worlds w JOIN adventure_levels l ON l.world_id=w.id AND l.active=1 AND l.position<=6
                LEFT JOIN user_level_progress p ON p.level_key=l.level_key AND (? IS NULL OR p.user_id=?)
                GROUP BY w.position ORDER BY w.position
                """,owner,owner);var rows=q.executeQuery()) {
            while (rows.next()) out.add(new Chapter(rows.getInt(1),rows.getInt(2),rows.getInt(3)));
        }
        if (out.isEmpty()) return List.of();
        return List.copyOf(out);
    }

    private static AccountTotals account(Connection c,long owner,LocalDate today) throws SQLException {
        try (var q=query(c,"""
                SELECT xp,gold,
                  (SELECT %s FROM reward_claims WHERE user_id=?),
                  (SELECT %s FROM (
                     SELECT quantity*unit_price AS cost FROM transactions WHERE user_id=?
                     UNION ALL SELECT %s FROM reward_claims WHERE user_id=?
                  ) AS spending),
                  (SELECT count(*) FROM user_achievements a JOIN achievements d ON d.code=a.achievement
                     WHERE a.user_id=? AND a.unlocked_at IS NOT NULL AND d.active=1),
                  (SELECT count(*) FROM achievements WHERE active=1),
                  (SELECT count(*) FROM user_missions WHERE user_id=? AND state IN ('COMPLETE','CLAIMED')),
                  (SELECT count(*) FROM user_missions WHERE user_id=? AND state='CLAIMED'),
                  (SELECT count(*) FROM item_usage_logs WHERE user_id=?)
                FROM user_profiles WHERE user_id=?
                """.formatted(sum(c,"gold"),sum(c,"cost"),EconomyDao.dailyAutoSpending()),
                owner,owner,owner,owner,owner,owner,owner,owner);
                var row=q.executeQuery()) {
            if (!row.next()) throw new SQLException("Missing report profile");
            var daily = dailyResults(c, owner, today);
            return new AccountTotals(PlayerLevel.from(row.getLong(1)),row.getLong(2),row.getLong(3),row.getLong(4),
                    row.getLong(5),row.getLong(6),row.getLong(7),row.getLong(8),row.getLong(9),daily.wins(),
                    daily.streak(),winStreak(c,owner));
        }
    }

    public record DailyResults(long wins, Streak streak) {}

    /** Cả màn Daily và báo cáo dùng các ngày thắng chính thức còn hợp lệ sau kiểm duyệt. */
    public static DailyResults dailyResults(Connection c, long owner, LocalDate today) throws SQLException {
        String island = GameDao.isMySql(c)
                ? "DATEDIFF(daily_day,'1970-01-01')-CAST(row_number() OVER(ORDER BY daily_day) AS SIGNED)"
                : "julianday(daily_day)-row_number() OVER(ORDER BY daily_day)";
        try (var q=query(c,"""
                WITH dates AS (
                   SELECT daily_day,%s AS island FROM analytics_sessions
                   WHERE user_id=? AND mode='DAILY' AND rejection IS NULL AND daily_day<=?
                ), series AS (SELECT count(*) AS n,max(daily_day) AS last_day FROM dates GROUP BY island)
                SELECT coalesce(sum(n),0),coalesce(max(CASE WHEN last_day>=? THEN n END),0),coalesce(max(n),0) FROM series
                """.formatted(island),owner,today.toString(),today.minusDays(1).toString());var d=q.executeQuery()) {
            d.next();
            return new DailyResults(d.getLong(1), new Streak(d.getLong(2),d.getLong(3)));
        }
    }

    private static Streak winStreak(Connection c,long owner) throws SQLException {
        try (var q=query(c,"""
                WITH finished AS (
                    SELECT status,sum(status='LOST') OVER(ORDER BY stamp,sequence) AS series
                    FROM analytics_sessions WHERE user_id=? AND mode<>'ADVENTURE'
                      AND ((status='WON' AND rejection IS NULL) OR (status='LOST' AND restriction IS NULL
                          AND rank_exclusion IS NULL AND admin_exclusion_id IS NULL))
                ), streaks AS (SELECT series,count(*) AS size FROM finished WHERE status='WON' GROUP BY series)
                SELECT coalesce(max(CASE WHEN series=(SELECT max(series) FROM finished) THEN size END),0),
                  coalesce(max(size),0) FROM streaks
                """,owner);var r=q.executeQuery()) {
            r.next();
            return new Streak(r.getLong(1),r.getLong(2));
        }
    }

    public static List<GameRecord> personal(Connection c,long owner,GameMode mode,int limit,long offset)
            throws SQLException {
        return personal(c,owner,mode,limit,offset,false);
    }

    /** Chọn kỷ lục riêng cho kết quả chính thức và mỗi lý do ngoài bảng hạng. */
    public static List<GameRecord> personal(Connection c,long owner,GameMode mode,int limit,long offset,
            boolean includeUnofficial) throws SQLException {
        var result=new ArrayList<GameRecord>();
        try (var q=query(c,"""
                WITH best AS (
                    SELECT id,mode,difficulty,daily_day,elapsed_ms,ended_at,rejection,row_number() OVER(
                      PARTITION BY difficulty,daily_day,rejection ORDER BY elapsed_ms,ended_at,id) AS pick
                    FROM analytics_sessions WHERE user_id=? AND mode=? AND status='WON' AND ended_at IS NOT NULL
                        AND (?=1 OR rejection IS NULL)
                ) SELECT id,mode,difficulty,daily_day,elapsed_ms,ended_at,rejection FROM best WHERE pick=1
                ORDER BY daily_day DESC,CASE difficulty WHEN 'BEGINNER' THEN 0 WHEN 'INTERMEDIATE' THEN 1
                  WHEN 'EXPERT' THEN 2 ELSE 3 END,CASE WHEN rejection IS NULL THEN 0 ELSE 1 END,id LIMIT ? OFFSET ?
                """,owner,mode.name(),includeUnofficial?1:0,limit,offset);var rows=q.executeQuery()) {
            while (rows.next()) result.add(new GameRecord(rows.getString(1),GameMode.valueOf(rows.getString(2)),
                    rows.getString(3),rows.getString(4),rows.getLong(5),rows.getString(6),rows.getString(7)));
        }
        return List.copyOf(result);
    }

    /** Ba cửa sổ độc lập giữ đúng UUID của số sao, thời gian, và lượt tốt nhất. */
    public static List<StageRecord> stages(Connection c,long owner) throws SQLException {
        var result=new ArrayList<StageRecord>();
        try (var q=query(c,"""
                WITH versions AS (
                    SELECT s.*,NOT EXISTS(SELECT 1 FROM adventure_levels old JOIN adventure_levels current
                          ON current.level_key=old.level_key AND current.active=1
                          WHERE old.id=s.level_id AND current.id<>old.id) AS current_layout
                    FROM analytics_sessions s WHERE user_id=? AND mode='ADVENTURE' AND rejection IS NULL
                ), best AS (
                    SELECT id,slot,campaign_stars,elapsed_ms,moves,current_layout,
                     row_number() OVER(PARTITION BY slot ORDER BY campaign_stars DESC,ended_at,id) AS by_star,
                     row_number() OVER(PARTITION BY slot ORDER BY current_layout DESC,elapsed_ms,ended_at,id) AS by_time,
                     row_number() OVER(PARTITION BY slot ORDER BY current_layout DESC,moves,ended_at,id) AS by_move
                    FROM versions
                ) SELECT slot,max(campaign_stars),min(CASE WHEN current_layout THEN elapsed_ms END),
                    min(CASE WHEN current_layout THEN moves END),max(CASE WHEN by_star=1 THEN id END),
                    max(CASE WHEN current_layout AND by_time=1 THEN id END),
                    max(CASE WHEN current_layout AND by_move=1 THEN id END)
                FROM best GROUP BY slot ORDER BY slot
                """,owner);var rows=q.executeQuery()) {
            var bundled=Campaign.route();
            var route=gameCatalogPresent(c)?CampaignDao.route(c):bundled;
            while (rows.next()) {
                int slot=rows.getInt(1);
                var level=route.get(slot-1).level();
                result.add(new StageRecord(level.id(),level.nameVi(),level.nameEn(),level.world(),slot,
                        rows.getInt(2),rows.getObject(3)==null?null:rows.getLong(3),
                        rows.getObject(4)==null?null:rows.getInt(4),rows.getString(5),rows.getString(6),rows.getString(7)));
            }
        }
        return List.copyOf(result);
    }
    private static boolean gameCatalogPresent(Connection c)throws SQLException {
        try(var q=query(c,"SELECT 1 FROM adventure_levels WHERE publication_id IS NOT NULL LIMIT 1");var r=q.executeQuery()){
            return r.next();
        }
    }
}
