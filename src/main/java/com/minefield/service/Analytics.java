package com.minefield.service;

import com.minefield.engine.Board;
import com.minefield.engine.GameMode;
import com.minefield.engine.PlayerLevel;
import java.time.LocalDate;
import java.util.List;

/** Ảnh báo cáo bất biến dùng chung cho Service, DAO và Swing. */
public final class Analytics {
    private Analytics() {}
    public enum Eligibility { ALL, RANKED, UNRANKED }
    public enum Bucket { DAY, WEEK, MONTH }
    public record Filter(GameMode mode, String difficulty, Board.State result, LocalDate start, LocalDate end,
            Eligibility eligibility, Bucket bucket) {
        public Filter {
            if (eligibility == null || bucket == null || (start != null && end != null && start.isAfter(end))
                    || LocalDate.MAX.equals(end))
                throw new IllegalArgumentException("analytics.dateRange");
        }
        public static Filter all() { return new Filter(null,null,null,null,null,Eligibility.ALL,Bucket.DAY); }
    }
    public record Totals(long games, long wins, long losses, long abandoned, long active, long ranked,
            long elapsed, Double average, Double averageWin) {
        public Double winRate() { return wins + losses == 0 ? null : 100.0 * wins / (wins + losses); }
    }
    public record ModeTotals(GameMode mode, String difficulty, Totals totals, Long bestWin) {}
    public record Activity(LocalDate date, Totals totals) {}
    public record LedgerPoint(LocalDate date, long xp, long gold, long spent) {}
    public record Chapter(int chapter,int stages,int stars) {}
    public record Streak(long current, long longest) {}
    public record AccountTotals(PlayerLevel level,long balance,long earned,long spent,long achievements,
            long catalog,long missions,long claimed,long items,long dailyWins,Streak daily,Streak wins) {}
    public record Dashboard(Totals totals,List<ModeTotals> modes,List<Activity> activity,List<LedgerPoint> ledger,
            List<Chapter> chapters,AccountTotals account,List<BestPoint> trend) {}
    public record BestPoint(LocalDate date,long milliseconds) {}
    public record GameRecord(String id,GameMode mode,String difficulty,String group,long millis,String timestamp,
            String rejection) {}
    public record StageRecord(String key,String nameVi,String nameEn,int chapter,int slot,int stars,
            Long millis,Integer moves,String starsGame,String timeGame,String movesGame) {}
    public record Page<T>(List<T> rows, boolean next) {
        public static <T> Page<T> of(List<T> rows,int size) {
            return new Page<>(rows.stream().limit(size).toList(),rows.size()>size);
        }
    }
    public record Ranking(GameMode mode,String difficulty,LocalDate day,String search,int page) {}
    public record Rank(int place,String avatar,String displayName,int level,long millis,int stars,int stages,
            String timestamp,boolean self,String rejection) {}
    public record RankingPage(Page<Rank> page,Integer ownPlace) {}
}
