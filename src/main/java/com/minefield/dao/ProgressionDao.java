package com.minefield.dao;

import com.minefield.engine.PlayerLevel;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import static com.minefield.dao.GameDao.query;
import static com.minefield.dao.GameDao.update;

/** Điều kiện và trạng thái tài khoản đọc từ dữ liệu đã ghi trong cùng giao dịch. */
public final class ProgressionDao {
    private ProgressionDao() {}

    public enum Metric {
        WINS, CLASSIC, NO_GUESS, TIME_ATTACK, DAILY, EXPERT, SPEED, STREAK, DAILY_STREAK,
        ADVENTURE, CHAPTERS, STAGES, STARS, PERFECT, TREASURES, ONE_HP, UNDAMAGED,
        PURCHASES, OWNED, USES, GOLD, EQUIPPED, MISSIONS, LEVEL
    }
    public enum Period { DAY, WEEK }

    public record Rule(Metric metric, int target, String group, String nameEn, String description,
            String descriptionEn, int gold, int xp) {
        public Rule {
            if (metric == null || target < 1 || nameEn == null || descriptionEn == null
                    || gold < 0 || xp < 0 || (gold == 0 && xp == 0))
                throw new IllegalArgumentException("Invalid progression rule");
        }
    }

    public record Achievement(String code, String name, String description, String icon, Rule rule,
            long progress, String unlockedAt, boolean claimed) {}
    public record Mission(String code, String name, Period period, Rule rule, LocalDate start,
            long progress, String state) {
        public String event() { return "mission:" + code + ":" + start; }
    }
    public record Reward(String event, long gold, long xp, String timestamp) {}

    public static PlayerLevel level(Connection c, long owner) throws SQLException {
        return PlayerLevel.from(number(c, "SELECT xp FROM user_profiles WHERE user_id=?", owner));
    }

    public static boolean terminal(Connection c, long owner, String id) throws SQLException {
        return number(c, "SELECT count(*) FROM game_sessions WHERE user_id=? AND id=? AND ended_at IS NOT NULL",
                owner, id) == 1;
    }

    /** Mốc cố định tại lúc kết thúc, dùng điều kiện chính thức đã lưu ở game_sessions. */
    public static boolean recordResult(Connection c, long owner, String id, long timestamp) throws SQLException {
        return update(c, """
                UPDATE game_sessions SET progression_at=?
                WHERE user_id=? AND id=? AND progression_at IS NULL AND gold_eligible=1 AND
                  ((campaign_edition=1 AND status='WON') OR
                   (status IN ('WON','LOST') AND rank_eligible=1
                    AND mode IN ('CLASSIC','NO_GUESS','TIME_ATTACK','DAILY')
                    AND (mode<>'DAILY' OR official_attempt=1)))
                """, timestamp, owner, id) == 1;
    }

    public static List<Achievement> achievements(Connection c, long owner) throws SQLException {
        boolean mysql = GameDao.isMySql(c);
        String event = mysql ? "CONCAT('achievement:',a.code)" : "'achievement:'||a.code";
        String order = mysql ? "a.code" : "a.rowid";
        var result = new ArrayList<Achievement>();
        try (var q = query(c, """
                SELECT a.code,a.name,a.description,a.icon,coalesce(u.earned_rule_json,a.rule_json),
                    u.progress,u.unlocked_at,r.event_key
                FROM achievements a
                LEFT JOIN user_achievements u ON u.achievement=a.code AND u.user_id=?
                LEFT JOIN reward_claims r ON r.user_id=? AND r.event_key=%s
                WHERE a.active=1 OR u.unlocked_at IS NOT NULL ORDER BY %s
                """.formatted(event, order), owner, owner); var rows = q.executeQuery()) {
            while (rows.next()) result.add(new Achievement(rows.getString(1), rows.getString(2), rows.getString(3),
                    rows.getString(4), rule(rows.getString(5)), rows.getLong(6),
                    unlockedAt(rows, mysql), rows.getString(8) != null));
        }
        return List.copyOf(result);
    }

    private static String unlockedAt(ResultSet row, boolean mysql) throws SQLException {
        if (!mysql) return row.getString(7);
        LocalDateTime timestamp = row.getObject(7, LocalDateTime.class);
        return timestamp == null ? null : timestamp.toInstant(ZoneOffset.UTC).toString();
    }

    public static void saveAchievement(Connection c, long owner, Achievement achievement, long progress, String at)
            throws SQLException {
        boolean mysql = GameDao.isMySql(c);
        String conflict = mysql ? "AS incoming ON DUPLICATE KEY UPDATE"
                : "ON CONFLICT(user_id,achievement) DO UPDATE SET";
        String incoming = mysql ? "incoming" : "excluded";
        Object timestamp = mysql && at != null
                ? LocalDateTime.ofInstant(Instant.parse(at), ZoneOffset.UTC) : at;
        update(c, """
                INSERT INTO user_achievements(user_id,achievement,progress,unlocked_at,earned_rule_json) VALUES(?,?,?,?,?)
                %s progress=%s.progress,
                    unlocked_at=coalesce(user_achievements.unlocked_at,%s.unlocked_at),
                    earned_rule_json=coalesce(user_achievements.earned_rule_json,%s.earned_rule_json)
                """.formatted(conflict, incoming, incoming, incoming), owner, achievement.code(), progress,
                timestamp, at == null ? null : GameDao.JSON.toJson(achievement.rule()));
    }

    public static List<Mission> definitions(Connection c, Period period) throws SQLException {
        return missionRows(c, """
                SELECT code,name,period,rule_json,NULL,0,NULL FROM missions
                WHERE active=1 AND period=? ORDER BY code
                """, period.name());
    }

    public static List<Mission> periodMissions(Connection c, long owner, Period period, LocalDate start)
            throws SQLException {
        return missionRows(c, """
                SELECT m.code,coalesce(u.assigned_name,m.name),m.period,coalesce(u.assigned_rule_json,m.rule_json),u.period_start,u.progress,u.state
                FROM user_missions u JOIN missions m ON u.mission=m.code
                WHERE u.user_id=? AND m.period=? AND u.period_start=? ORDER BY m.code
                """, owner, period.name(), start.toString());
    }

    public static List<Mission> missionHistory(Connection c, long owner, int limit, long offset) throws SQLException {
        return missionRows(c, """
                SELECT m.code,coalesce(u.assigned_name,m.name),m.period,coalesce(u.assigned_rule_json,m.rule_json),u.period_start,u.progress,u.state
                FROM user_missions u JOIN missions m ON u.mission=m.code
                WHERE u.user_id=?
                ORDER BY (u.state='COMPLETE') DESC,u.period_start DESC,m.period,m.code LIMIT ? OFFSET ?
                """, owner, limit, offset);
    }

    public static Mission mission(Connection c, long owner, String code, LocalDate start) throws SQLException {
        return missionRows(c, """
                SELECT m.code,coalesce(u.assigned_name,m.name),m.period,coalesce(u.assigned_rule_json,m.rule_json),u.period_start,u.progress,u.state
                FROM user_missions u JOIN missions m ON u.mission=m.code
                WHERE u.user_id=? AND u.mission=? AND u.period_start=?
                """, owner, code, start.toString()).stream().findFirst().orElse(null);
    }

    private static List<Mission> missionRows(Connection c, String sql, Object... args) throws SQLException {
        var result = new ArrayList<Mission>();
        try (var q = query(c, sql, args); var rows = q.executeQuery()) {
            while (rows.next()) {
                var start = rows.getString(5);
                result.add(new Mission(rows.getString(1), rows.getString(2), Period.valueOf(rows.getString(3)),
                        rule(rows.getString(4)), start == null ? null : LocalDate.parse(start),
                        rows.getLong(6), rows.getString(7)));
            }
        }
        return List.copyOf(result);
    }

    private static Rule rule(String json) throws SQLException {
        try { return GameDao.JSON.fromJson(json, Rule.class); }
        catch (RuntimeException failure) { throw new SQLException("Invalid progression catalog", failure); }
    }

    /** Mốc kỳ mới nhất của chủ phiên dùng để bỏ qua thời gian hệ thống bị quay lùi. */
    public static LocalDate latestPeriod(Connection c, long owner, Period period) throws SQLException {
        try (var q = query(c, """
                SELECT max(u.period_start) FROM user_missions u JOIN missions m ON u.mission=m.code
                WHERE u.user_id=? AND m.period=?
                """, owner, period.name()); var row = q.executeQuery()) {
            String start = row.next() ? row.getString(1) : null;
            return start == null ? null : LocalDate.parse(start);
        }
    }

    public static void assign(Connection c, long owner, Mission definition, LocalDate start) throws SQLException {
        String conflict = GameDao.isMySql(c) ? "ON DUPLICATE KEY UPDATE user_missions.user_id=user_missions.user_id"
                : "ON CONFLICT(user_id,mission,period_start) DO NOTHING";
        update(c, """
                INSERT INTO user_missions(user_id,mission,period_start,state,assigned_rule_json,assigned_name)
                VALUES(?,?,?,'OPEN',?,?)
                %s
                """.formatted(conflict),owner,definition.code(),start.toString(),
                GameDao.JSON.toJson(definition.rule()),definition.name());
    }

    public static void advance(Connection c, long owner, Mission mission, long value) throws SQLException {
        update(c, """
                UPDATE user_missions SET progress=?,state=? WHERE user_id=? AND mission=? AND period_start=?
                AND state='OPEN' AND progress<?
                """, value, value == mission.rule().target() ? "COMPLETE" : "OPEN",
                owner, mission.code(), mission.start().toString(), value);
    }

    public static boolean claim(Connection c, long owner, Mission mission) throws SQLException {
        return update(c, """
                UPDATE user_missions SET state='CLAIMED' WHERE user_id=? AND mission=? AND period_start=?
                AND state='COMPLETE' AND progress>=?
                """, owner, mission.code(), mission.start().toString(), mission.rule().target()) == 1;
    }

    public static List<Reward> rewards(Connection c, long owner, int limit, long offset) throws SQLException {
        var result = new ArrayList<Reward>();
        try (var q = query(c, """
                SELECT event_key,gold,xp,created_at FROM reward_claims WHERE user_id=? AND (gold>0 OR xp>0)
                ORDER BY created_at DESC,%s DESC LIMIT ? OFFSET ?
                """.formatted(GameDao.isMySql(c) ? "sequence" : "rowid"), owner, limit, offset); var rows = q.executeQuery()) {
            while (rows.next()) result.add(new Reward(rows.getString(1), rows.getLong(2),
                    rows.getLong(3), rows.getString(4)));
        }
        return List.copyOf(result);
    }

    public static Map<Metric,Long> missionMetrics(Connection c, long owner, long start, long end)
            throws SQLException {
        return metrics(c, """
                SELECT count(CASE WHEN mode<>'ADVENTURE' THEN 1 END) AS WINS,
                  count(CASE WHEN mode='CLASSIC' THEN 1 END) AS CLASSIC,
                  count(CASE WHEN mode='NO_GUESS' THEN 1 END) AS NO_GUESS,
                  count(CASE WHEN mode='TIME_ATTACK' THEN 1 END) AS TIME_ATTACK,
                  count(CASE WHEN mode='DAILY' THEN 1 END) AS DAILY,
                  count(CASE WHEN mode='ADVENTURE' THEN 1 END) AS ADVENTURE,
                  count(DISTINCT CASE WHEN campaign_stars=3 THEN json_extract(campaign_result,'$.slot') END) AS PERFECT,
                  coalesce(sum(json_extract(campaign_result,'$.result.treasures')),0) AS TREASURES
                FROM game_sessions WHERE user_id=? AND progression_at>=? AND progression_at<? AND status='WON'
                """, owner, start, end);
    }

    /** Hoàn thành bàn trong ngày, kể cả lượt luyện và có trợ giúp, cho nhiệm vụ hôm nay. */
    public static boolean dailyCompleted(Connection c,long owner,java.time.LocalDate day) throws SQLException {
        return number(c,"""
                SELECT EXISTS(SELECT 1 FROM analytics_sessions WHERE user_id=? AND mode='DAILY' AND daily_day=?
                    AND status='WON' AND ended_at IS NOT NULL
                    AND (rejection IS NULL OR rejection IN ('HELP','DAILY_PRACTICE')))
                """,owner,day.toString())==1;
    }

    public static Map<Metric,Long> achievementMetrics(Connection c, long owner, int level) throws SQLException {
        boolean mysql = GameDao.isMySql(c);
        String epoch = mysql ? "TIMESTAMPDIFF(MICROSECOND,'1970-01-01',ended_at) DIV 1000"
                : "unixepoch(ended_at)*1000";
        String order = mysql ? "sequence" : "rowid";
        String dailyOrdinal = mysql ? "DATEDIFF(daily_day,'1970-01-01')" : "julianday(daily_day)";
        var facts = metrics(c, """
                WITH board AS (
                    SELECT mode,difficulty,status,daily_day,elapsed_ms,sum(status='LOST') OVER (
                        ORDER BY coalesce(progression_at,%s),%s) AS series
                    FROM game_sessions WHERE user_id=? AND rank_eligible=1 AND status IN ('WON','LOST')
                      AND mode IN ('CLASSIC','NO_GUESS','TIME_ATTACK','DAILY')
                      AND (mode<>'DAILY' OR official_attempt=1)
                ), daily AS (
                    SELECT %s-row_number() OVER (ORDER BY daily_day) AS series
                    FROM board WHERE mode='DAILY' AND status='WON'
                )
                SELECT count(*) AS WINS,
                  count(CASE WHEN mode='CLASSIC' THEN 1 END) AS CLASSIC,
                  count(CASE WHEN mode='NO_GUESS' THEN 1 END) AS NO_GUESS,
                  count(CASE WHEN mode='TIME_ATTACK' THEN 1 END) AS TIME_ATTACK,
                  count(CASE WHEN mode='DAILY' THEN 1 END) AS DAILY,
                  count(CASE WHEN mode='CLASSIC' AND difficulty='EXPERT' THEN 1 END) AS EXPERT,
                  coalesce(min(CASE WHEN mode='CLASSIC' AND difficulty='BEGINNER' THEN elapsed_ms END),
                    9223372036854775807) AS SPEED,
                  coalesce((SELECT max(size) FROM (SELECT count(*) AS size FROM board
                      WHERE status='WON' GROUP BY series) AS won_runs),0) AS STREAK,
                  coalesce((SELECT max(size) FROM (SELECT count(*) AS size FROM daily GROUP BY series) AS daily_runs),0)
                      AS DAILY_STREAK
                FROM board WHERE status='WON'
                """.formatted(epoch, order, dailyOrdinal), owner);
        String chapterComplete = mysql
                ? "JSON_UNQUOTE(JSON_EXTRACT(campaign_result,'$.chapterCompleted'))='true'"
                : "JSON_EXTRACT(campaign_result,'$.chapterCompleted')=1";
        String mines = mysql ? "JSON_SEARCH(map_json,'one','%*%',NULL,'$.tiles[*]') IS NOT NULL"
                : "EXISTS (SELECT 1 FROM json_each(map_json,'$.tiles') WHERE instr(value,'*')>0)";
        String damage = mysql ? """
                SELECT 1 FROM game_moves g WHERE g.session_id=completed.id
                    AND JSON_SEARCH(g.payload_json,'one','DAMAGED',NULL,'$.effects[*].event') IS NOT NULL
                """ : """
                SELECT 1 FROM game_moves g,json_each(g.payload_json,'$.effects') effect
                    WHERE g.session_id=completed.id AND json_extract(effect.value,'$.event')='DAMAGED'
                """;
        facts.putAll(metrics(c, """
                WITH completed AS (
                    SELECT g.id,g.campaign_result,l.map_json FROM game_sessions g
                    JOIN adventure_levels l ON l.id=g.level_id WHERE g.user_id=? AND g.campaign_edition=1
                      AND g.status='WON' AND g.campaign_result IS NOT NULL
                )
                SELECT count(DISTINCT json_extract(campaign_result,'$.slot')) AS STAGES,
                  count(DISTINCT CASE WHEN %s THEN json_extract(campaign_result,'$.slot') END) AS CHAPTERS,
                  coalesce(sum(json_extract(campaign_result,'$.result.treasures')),0) AS TREASURES,
                  count(CASE WHEN json_extract(campaign_result,'$.result.hp')=1 THEN 1 END) AS ONE_HP,
                  count(CASE WHEN (%s) AND NOT EXISTS (%s) THEN 1 END) AS UNDAMAGED
                FROM completed
                """.formatted(chapterComplete, mines, damage), owner));
        String rewarded = mysql ? "LEAST(COALESCE(SUM(gold),0),9223372036854775807)"
                : "CAST(MIN(TOTAL(gold),9223372036854775807) AS INTEGER)";
        facts.putAll(metrics(c, """
                SELECT (SELECT coalesce(sum(best_stars),0) FROM user_level_progress
                          WHERE user_id=? AND level_key NOT LIKE 'trial:%%') AS STARS,
                  (SELECT count(*) FROM transactions WHERE user_id=?) AS PURCHASES,
                  (SELECT count(*) FROM user_inventory WHERE user_id=? AND quantity>0) AS OWNED,
                  (SELECT count(*) FROM item_usage_logs WHERE user_id=?) AS USES,
                  (SELECT %s FROM reward_claims WHERE user_id=?) AS GOLD,
                  (SELECT count(*) FROM user_inventory WHERE user_id=? AND equipped_slot IS NOT NULL) AS EQUIPPED,
                  (SELECT count(*) FROM user_missions WHERE user_id=? AND state IN ('COMPLETE','CLAIMED')) AS MISSIONS
                """.formatted(rewarded), owner, owner, owner, owner, owner, owner, owner));
        facts.put(Metric.LEVEL, (long) level);
        return facts;
    }

    private static Map<Metric,Long> metrics(Connection c, String sql, Object... args) throws SQLException {
        var facts = new EnumMap<Metric,Long>(Metric.class);
        try (var q = query(c, sql, args); var row = q.executeQuery()) {
            if (row.next()) {
                var columns = row.getMetaData();
                for (int i = 1; i <= columns.getColumnCount(); i++)
                    facts.put(Metric.valueOf(columns.getColumnLabel(i)), row.getLong(i));
            }
        }
        return facts;
    }

    private static long number(Connection c, String sql, Object... args) throws SQLException {
        try (var q = query(c, sql, args); ResultSet row = q.executeQuery()) {
            if (!row.next()) throw new SQLException("Missing progression data");
            return row.getLong(1);
        }
    }
}
