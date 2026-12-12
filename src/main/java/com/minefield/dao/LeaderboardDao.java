package com.minefield.dao;

import com.minefield.engine.GameMode;
import com.minefield.engine.PlayerLevel;
import com.minefield.service.Analytics.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Locale;
import org.sqlite.Function;
import static com.minefield.dao.GameDao.query;

/** Xếp hạng trước khi tìm tên và phân trang, với một dòng cho mỗi tài khoản. */
public final class LeaderboardDao {
    private LeaderboardDao() {}
    public static RankingPage rank(Connection c,long owner,Ranking filter,int size) throws SQLException {
        return rank(c,owner,filter,size,false);
    }

    public static RankingPage rank(Connection c,long owner,Ranking filter,int size,boolean includePractice) throws SQLException {
        boolean adventure=filter.mode()==GameMode.ADVENTURE;
        // Dùng phép so sánh NULL-safe theo dialect để Daily giữ độ khó lấy từ thử thách.
        boolean mysql=GameDao.isMySql(c);
        String same=mysql?"<=>":"IS";
        String source=adventure?"""
                WITH per_stage AS (
                    SELECT s.user_id,s.slot,max(s.campaign_stars) AS stars FROM analytics_sessions s
                    JOIN users u ON u.id=s.user_id AND u.locked=0 AND u.role='PLAYER'
                    WHERE s.mode='ADVENTURE' AND s.status='WON' AND s.rejection IS NULL GROUP BY s.user_id,s.slot
                ), winners AS (
                    SELECT user_id,0 AS elapsed_ms,null AS ended_at,sum(stars) AS stars,count(*) AS stages,NULL AS rejection
                    FROM per_stage GROUP BY user_id
                )
                """:"""
                WITH attempts AS (
                    SELECT s.user_id,s.elapsed_ms,s.ended_at,s.rejection,row_number() OVER(
                       PARTITION BY s.user_id ORDER BY CASE WHEN s.rejection IS NULL THEN 0 ELSE 1 END,
                           s.elapsed_ms,s.ended_at,s.id) AS pick
                    FROM analytics_sessions s JOIN users u ON u.id=s.user_id AND u.locked=0 AND u.role='PLAYER'
                    WHERE s.mode=? AND s.status='WON' AND s.ended_at IS NOT NULL
                      AND ((s.rank_eligible=1 AND s.rejection IS NULL)
                          OR (?=1 AND s.rejection IN ('HELP','KNOWN_BOARD','DAILY_PRACTICE')))
                      AND s.difficulty %s coalesce(?,s.difficulty) AND s.daily_day %s ?
                ), winners AS (
                    SELECT user_id,elapsed_ms,ended_at,0 AS stars,0 AS stages,rejection FROM attempts WHERE pick=1
                )
                """.formatted(same,same);
        String criteria=adventure?"stars DESC,stages DESC":"CASE WHEN rejection IS NULL THEN 0 ELSE 1 END,elapsed_ms";
        String sql=source+", ranked AS (SELECT *,rank() OVER(ORDER BY "+criteria+"""
                ) AS place FROM winners), page AS (
                    SELECT r.*,p.display_name,p.avatar,p.xp FROM ranked r JOIN user_profiles p ON p.user_id=r.user_id
                    WHERE %s ORDER BY r.place,r.ended_at,r.user_id LIMIT ? OFFSET ?
                )
                SELECT p.*, (SELECT place FROM ranked WHERE user_id=?) AS own_place
                FROM (SELECT 1) anchor LEFT JOIN page p ON 1 ORDER BY p.place,p.ended_at,p.user_id
                """.formatted(search(mysql,"p.display_name"));
        if (!mysql) registerSearch(c);
        var args=new ArrayList<>();
        if (!adventure) {
            args.add(filter.mode().name());
            args.add(includePractice?1:0);
            args.add(filter.difficulty());
            args.add(filter.day()==null?null:filter.day().toString());
        }
        args.add(filter.search()); args.add(size+1); args.add((long)filter.page()*size); args.add(owner);
        var ranks=new ArrayList<Rank>();
        Integer own=null;
        try (var q=query(c,sql,args.toArray());var r=q.executeQuery()) {
            while (r.next()) {
                int place=r.getInt("own_place");
                if (!r.wasNull()) own=place;
                if (r.getObject("user_id")!=null) ranks.add(new Rank(r.getInt("place"),r.getString("avatar"),
                        r.getString("display_name"),PlayerLevel.from(r.getLong("xp")).level(),r.getLong("elapsed_ms"),
                        r.getInt("stars"),r.getInt("stages"),r.getString("ended_at"),r.getLong("user_id")==owner,
                        r.getString("rejection")));
            }
        } finally {
            if (!mysql) closeSearch(c);
        }
        return new RankingPage(Page.of(ranks,size),own);
    }

    static String search(boolean mysql,String column) {
        return mysql ? "LOCATE(LOWER(CONVERT(? USING utf8mb4)) COLLATE utf8mb4_0900_bin,"
                +"LOWER(CONVERT("+column+" USING utf8mb4)) COLLATE utf8mb4_0900_bin)>0" : "display_contains("+column+",?)";
    }

    static void closeSearch(Connection c) throws SQLException {
        Function.destroy(c,"display_contains");
    }

    static void registerSearch(Connection c)throws SQLException {
        // SQLite lower() chỉ xử lý ASCII, trong khi tên hiển thị có thể là tiếng Việt.
        Function.create(c,"display_contains",new Function() {
            @Override protected void xFunc() throws SQLException {
                result(value_text(0).toLowerCase(Locale.ROOT).contains(value_text(1).toLowerCase(Locale.ROOT))?1:0);
            }
        },2,Function.FLAG_DETERMINISTIC);
    }
}
