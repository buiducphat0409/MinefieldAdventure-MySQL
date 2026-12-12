package com.minefield.dao;

import com.minefield.service.Admin.*;
import com.minefield.service.Analytics.LedgerPoint;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.sql.Statement;
import static com.minefield.dao.GameDao.query;
import static com.minefield.dao.GameDao.update;

/** Truy vấn quản trị chạy trong Connection đã kiểm quyền của AdminService. */
public final class AdminDao {
    private AdminDao() {}
    private static final String USER_SELECT="""
            SELECT u.id,u.username,p.display_name,u.role,p.xp,p.gold,u.locked,u.created_at,
                (SELECT max(coalesce(g.ended_at,g.started_at)) FROM game_sessions g WHERE g.user_id=u.id) AS latest,
                p.avatar
            FROM users u JOIN user_profiles p ON p.user_id=u.id
            """;
    private static final String RESULT_SELECT="""
            SELECT s.id,s.mode,s.difficulty,s.status,s.elapsed_ms,s.started_at,s.`rows`,s.cols,s.mines,
                s.rejection IS NULL AND u.locked=0,
                coalesce(s.rejection,CASE WHEN u.locked=1 THEN 'LOCKED_ACCOUNT' END),
                s.user_id,u.username,p.display_name,u.locked,s.stamp,s.daily_day,
                CASE WHEN s.mode='ADVENTURE' THEN s.campaign_stars END,s.moves,
                s.gameplay_rejection,s.rank_exclusion,s.admin_exclusion_id,a.reason,
                s.ended_at IS NOT NULL AND EXISTS(SELECT 1 FROM game_moves m WHERE m.session_id=s.id)
            FROM analytics_sessions s JOIN users u ON u.id=s.user_id JOIN user_profiles p ON p.user_id=u.id
            LEFT JOIN admin_logs a ON a.id=s.admin_exclusion_id
            """;

    public static Actor actor(Connection c,long id) throws SQLException {
        try(var q=query(c,"SELECT u.id,u.username,p.display_name FROM users u JOIN user_profiles p ON p.user_id=u.id WHERE u.id=?",
                id); var r=q.executeQuery()){
            if (!r.next()) throw new SQLException("Missing admin profile");
            return new Actor(r.getLong(1),r.getString(2),r.getString(3));
        }
    }

    public static List<Actor> actors(Connection c) throws SQLException {
        var result=new ArrayList<Actor>();
        try(var q=query(c,"""
                SELECT u.id,u.username,p.display_name FROM users u JOIN user_profiles p ON p.user_id=u.id
                WHERE u.role='ADMIN' OR EXISTS(SELECT 1 FROM admin_logs WHERE admin_id=u.id) ORDER BY u.username
                """); var r=q.executeQuery()) {
            while(r.next()) result.add(new Actor(r.getLong(1),r.getString(2),r.getString(3)));
        }
        return List.copyOf(result);
    }

    public static User user(Connection c,long id) throws SQLException {
        try(var q=query(c,USER_SELECT+" WHERE u.id=?",id); var r=q.executeQuery()) {
            return r.next()?readUser(r):null;
        }
    }

    public static List<User> users(Connection c,UserFilter filter,int size) throws SQLException {
        Integer locked=switch(filter.state()) {
            case ACTIVE -> 0;
            case LOCKED -> 1;
            case ALL -> null;
        };
        boolean mysql=GameDao.isMySql(c);
        String sort=switch(filter.sort()) {
            case LOGIN -> mysql?"LOWER(u.username),u.id":"u.username COLLATE NOCASE,u.id";
            case RECENT -> "latest DESC,u.id";
            case REGISTERED -> "u.created_at DESC,u.id";
            case XP -> "p.xp DESC,u.id";
        };
        var users=new ArrayList<User>();
        if (!mysql) LeaderboardDao.registerSearch(c);
        try(var q=query(c,USER_SELECT+"""
                 WHERE (? IS NULL OR u.locked=?) AND (? IS NULL OR u.role=?)
                 AND (%s OR %s)
                 ORDER BY
                 """.formatted(LeaderboardDao.search(mysql,"u.username"),LeaderboardDao.search(mysql,"p.display_name"))+sort+" LIMIT ? OFFSET ?",locked,locked,filter.role(),filter.role(),filter.search(),filter.search(),
                size+1,(long)filter.page()*size); var r=q.executeQuery()) {
            while(r.next()) users.add(readUser(r));
        } finally { if (!mysql) LeaderboardDao.closeSearch(c); }
        return List.copyOf(users);
    }

    private static User readUser(ResultSet r) throws SQLException {
        return new User(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),r.getLong(5),r.getLong(6),
                r.getBoolean(7),r.getString(8),r.getString(9),r.getString(10));
    }

    public static long activeAdmins(Connection c) throws SQLException {
        try(var q=query(c,"""
                SELECT count(*) FROM users u JOIN user_profiles p ON p.user_id=u.id WHERE role='ADMIN' AND locked=0
                """);var r=q.executeQuery()) { r.next();return r.getLong(1); }
    }

    public static boolean setLocked(Connection c,long id,boolean locked) throws SQLException {
        return update(c,"UPDATE users SET locked=? WHERE id=? AND locked<>?",locked,id,locked)==1;
    }

    public static Result result(Connection c,String id) throws SQLException {
        try(var q=query(c,RESULT_SELECT+" WHERE s.id=?",id); var r=q.executeQuery()) {
            return r.next()?readResult(r):null;
        }
    }

    public static List<Result> results(Connection c,ResultFilter filter,boolean history,int size) throws SQLException {
        String code=filter.mode()==null?null:filter.mode().name();
        String moderation=switch(filter.moderation()) {
            case ELIGIBLE -> " AND s.rejection IS NULL AND u.locked=0";
            case GAMEPLAY -> " AND s.gameplay_rejection IS NOT NULL";
            case EXCLUDED -> " AND (s.admin_exclusion_id IS NOT NULL OR s.rank_exclusion IS NOT NULL)";
            default -> "";
        };
        String scope=history?"":" AND s.mode IN ('CLASSIC','NO_GUESS','TIME_ATTACK','DAILY','ADVENTURE')";
        var games=new ArrayList<Result>();
        boolean mysql=GameDao.isMySql(c);
        boolean nativeDates=mysql && bounded(filter.range());
        if (!mysql) LeaderboardDao.registerSearch(c);
        try(var q=query(c,RESULT_SELECT+"""
                 WHERE (? IS NULL OR s.user_id=?) AND (? IS NULL OR s.mode=?)
                 AND (? IS NULL OR s.difficulty=?) AND (%s OR %s OR %s)
                """.formatted(LeaderboardDao.search(mysql,"u.username"),LeaderboardDao.search(mysql,"p.display_name"),
                        LeaderboardDao.search(mysql,"s.id"))+scope+moderation+sessionDates(nativeDates)+" ORDER BY s.stamp DESC,s.sequence DESC LIMIT ? OFFSET ?",
                datesArgs(nativeDates,filter.range(),new Object[]{filter.owner(),filter.owner(),code,code,filter.difficulty(),
                        filter.difficulty(),filter.search(),filter.search(),filter.search()},
                        size+1,(long)filter.page()*size));var r=q.executeQuery()) {
            while(r.next()) games.add(readResult(r));
        } finally { if (!mysql) LeaderboardDao.closeSearch(c); }
        return List.copyOf(games);
    }

    private static Result readResult(ResultSet r)throws SQLException {
        return new Result(r.getString(1),r.getLong(12),r.getString(13),r.getString(14),r.getBoolean(15),GameDao.entry(r),
                r.getString(16),r.getString(17),r.getObject(18)==null?null:r.getInt(18),
                r.getObject(19)==null?null:r.getInt(19),r.getString(20),r.getString(21),
                r.getObject(22)==null?null:r.getLong(22),r.getString(23),r.getBoolean(24));
    }

    public static boolean lockResult(Connection c,String id) throws SQLException {
        if (!GameDao.isMySql(c)) return true;
        try (var q=query(c,"SELECT id FROM game_sessions WHERE id=? FOR UPDATE",id);
                var row=q.executeQuery()) {
            return row.next();
        }
    }

    public static boolean moderation(Connection c,String id,Long oldId,Long nextId) throws SQLException {
        String same=GameDao.isMySql(c)?"<=>":"IS";
        return update(c,"UPDATE game_sessions SET admin_exclusion_id=? WHERE id=? AND admin_exclusion_id "+same+" ?",
                nextId,id,oldId)==1;
    }

    /** Chỉ ghi sửa đổi đã commit. ID bản ghi khóa cũng là mốc thu hồi mọi phiên cũ. */
    public static long audit(Connection c,long actor,Action action,String target,String subject,String reason,
            Map<String,?> before,Map<String,?> after)throws SQLException {
        return audit(c,actor,action,target,subject,reason,before,after,Outcome.COMMITTED);
    }
    public static long audit(Connection c,long actor,Action action,String target,String subject,String reason,
            Map<String,?> before,Map<String,?> after,Outcome outcome)throws SQLException {
        String insert="""
                INSERT INTO admin_logs(admin_id,action,target,subject_id,reason,before_json,after_json,operation_result)
                VALUES(?,?,?,?,?,?,?,?)
                """;
        Object[] args={actor,action.name(),target,subject,reason,GameDao.JSON.toJson(before),GameDao.JSON.toJson(after),
                outcome==Outcome.COMMITTED?null:outcome.name()};
        if (GameDao.isMySql(c)) {
            try (var q=c.prepareStatement(insert,Statement.RETURN_GENERATED_KEYS)) {
                GameDao.bind(q,args);
                if (q.executeUpdate()!=1) throw new SQLException("Audit entry not written");
                try (var keys=q.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Audit ID unavailable");
                    long id=keys.getLong(1);
                    // Connection vật lý riêng của transaction. Đối soát đúng INSERT kể cả khi COMMIT mất phản hồi.
                    GameDao.update(c,"SET @minefield_audit_id=?",id);
                    return id;
                }
            }
        }
        try(var q=query(c,insert+" RETURNING id",args);
                var r=q.executeQuery()) {
            if (!r.next()) throw new SQLException("Audit entry not written");
            return r.getLong(1);
        }
    }

    public static List<Audit> logs(Connection c,AuditFilter filter,int size)throws SQLException {
        var rows=new ArrayList<Audit>();
        String action=filter.action()==null?null:filter.action().name();
        boolean mysql=GameDao.isMySql(c);
        if (!mysql) LeaderboardDao.registerSearch(c);
        try(var q=query(c,"""
                SELECT a.id,a.admin_id,u.username,a.action,a.target,a.subject_id,a.reason,
                    a.before_json,a.after_json,a.created_at,coalesce(a.operation_result,a.outcome)
                FROM admin_logs a JOIN users u ON u.id=a.admin_id
                WHERE (? IS NULL OR a.admin_id=?) AND (? IS NULL OR a.action=?)
                AND (%s OR %s OR %s)
                """.formatted(LeaderboardDao.search(mysql,"u.username"),LeaderboardDao.search(mysql,"a.target"),
                        LeaderboardDao.search(mysql,"a.reason"))+dates("a.created_at")+" ORDER BY a.created_at DESC,a.id DESC LIMIT ? OFFSET ?",
                dateArgs(filter.range(),new Object[]{filter.actor(),filter.actor(),action,action,filter.search(),
                        filter.search(),filter.search()},size+1,(long)filter.page()*size)); var r=q.executeQuery()) {
            while(r.next()) rows.add(new Audit(r.getLong(1),r.getLong(2),r.getString(3),r.getString(4),r.getString(5),
                    r.getString(6),r.getString(7),r.getString(8),r.getString(9),r.getString(10),r.getString(11)));
        } finally { if (!mysql) LeaderboardDao.closeSearch(c); }
        return List.copyOf(rows);
    }

    public static Dashboard dashboard(Connection c,Range period)throws SQLException {
        var registrations=new ArrayList<Registration>();
        long players,active,locked;
        try(var q=query(c,"SELECT count(*),count(CASE WHEN locked=0 THEN 1 END),count(CASE WHEN locked=1 THEN 1 END) FROM users WHERE role='PLAYER'");
                var r=q.executeQuery()) {
            r.next();players=r.getLong(1);active=r.getLong(2);locked=r.getLong(3);
        }
        String day=StatisticsDao.bucket(c,"created_at",period.bucket());
        try(var q=query(c,"SELECT "+day+",count(*) FROM users WHERE role='PLAYER'"+dates("created_at")+
                " GROUP BY 1 ORDER BY 1",dateArgs(period,new Object[0]));var r=q.executeQuery()) {
            while(r.next()) registrations.add(new Registration(LocalDate.parse(r.getString(1)),r.getLong(2)));
        }

        boolean nativeDates=GameDao.isMySql(c) && bounded(period);
        String scoped="""
                SELECT s.mode,s.stamp,s.status,s.ended_at,s.elapsed_ms,
                    coalesce(s.rejection,CASE WHEN u.locked=1 THEN 'LOCKED_ACCOUNT' END) AS rejection
                FROM analytics_sessions s JOIN users u ON u.id=s.user_id WHERE 1=1
                """+sessionDates(nativeDates);
        Object[] args=dateArgs(period,new Object[0]);
        var reports=StatisticsDao.summarize(c,scoped,datesArgs(nativeDates,period,new Object[0]),
                period.bucket(),false,false);
        var ledger=ledger(c,period);
        var economy=new Economy(ledger.stream().mapToLong(LedgerPoint::gold).reduce(0,AdminDao::addTotal),
                count(c,"SELECT "+StatisticsDao.sum(c,"gold")+" FROM user_profiles"),
                ledger.stream().mapToLong(LedgerPoint::spent).reduce(0,AdminDao::addTotal),
                count(c,"SELECT count(*) FROM transactions WHERE 1=1"+dates("created_at"),args),
                count(c,"SELECT count(*) FROM item_usage_logs WHERE 1=1"+dates("created_at"),args));
        long achievements=count(c,"SELECT count(*) FROM user_achievements WHERE unlocked_at IS NOT NULL"+
                dates(GameDao.isMySql(c)?"unlocked_at":"datetime(unlocked_at)"),args);
        long missions=count(c,"SELECT count(*) FROM user_missions WHERE state IN ('COMPLETE','CLAIMED')");
        long campaigns=count(c,"""
                SELECT count(*) FROM (
                    SELECT p.user_id FROM user_level_progress p JOIN adventure_levels l ON l.level_key=p.level_key AND l.active=1 AND l.position<=6
                    WHERE p.wins>0 GROUP BY p.user_id HAVING count(*)=30
                ) completed
                """);
        return new Dashboard(players,active,locked,registrations.stream().mapToLong(Registration::count).sum(),
                reports.totals(),List.copyOf(registrations),reports.activity(),reports.modes(),economy,ledger,achievements,
                missions,campaigns,StatisticsDao.chapters(c,null));
    }

    private static List<LedgerPoint> ledger(Connection c,Range period)throws SQLException {
        String day=StatisticsDao.bucket(c,"stamp",period.bucket());
        var points=new ArrayList<LedgerPoint>();
        try(var q=query(c,"""
                WITH ledger AS (
                    SELECT created_at AS stamp,gold,%s AS spent FROM reward_claims
                    UNION ALL SELECT created_at,0,quantity*unit_price FROM transactions
                ) SELECT
                """.formatted(EconomyDao.dailyAutoSpending())+day+","+StatisticsDao.sum(c,"gold")+","+StatisticsDao.sum(c,"spent")+" FROM ledger WHERE 1=1"+
                dates("stamp")+" GROUP BY 1 ORDER BY 1",dateArgs(period,new Object[0]));var r=q.executeQuery()){
            while(r.next()) points.add(new LedgerPoint(LocalDate.parse(r.getString(1)),0,r.getLong(2),r.getLong(3)));
        }
        return List.copyOf(points);
    }

    private static long addTotal(long subtotal,long amount) {
        return Long.MAX_VALUE-subtotal<amount?Long.MAX_VALUE:subtotal+amount;
    }

    private static long count(Connection c,String sql,Object... args)throws SQLException {
        try(var q=query(c,sql,args);var r=q.executeQuery()){r.next();return r.getLong(1);}
    }

    private static boolean bounded(Range range) { return range.start()!=null || range.end()!=null; }

    private static String sessionDates(boolean nativeDates) {
        if (!nativeDates) return dates("s.stamp");
        return " AND ((s.ended_at IS NOT NULL"+dates("s.ended_at")+") OR (s.ended_at IS NULL"
                +dates("s.started_at")+"))";
    }

    private static Object[] datesArgs(boolean nativeDates,Range range,Object[] first,Object... last) {
        if (nativeDates) first=dateArgs(range,first);
        return dateArgs(range,first,last);
    }

    static String dates(String column) {
        return " AND (? IS NULL OR "+column+">=?) AND (? IS NULL OR "+column+"<?)";
    }

    static Object[] dateArgs(Range range,Object[] first,Object... last) {
        return dateArgs(range.start(),range.end(),first,last);
    }

    static Object[] dateArgs(java.time.LocalDate start,java.time.LocalDate end,Object[] first,Object... last) {
        var args=new ArrayList<>(Arrays.asList(first));
        String from=StatisticsDao.boundary(start);
        String until=StatisticsDao.boundary(end==null?null:end.plusDays(1));
        args.add(from);args.add(from);args.add(until);args.add(until);
        args.addAll(Arrays.asList(last));
        return args.toArray();
    }
}
