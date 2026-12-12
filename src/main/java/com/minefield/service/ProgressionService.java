package com.minefield.service;

import com.minefield.adventure.Campaign;
import com.minefield.dao.EconomyDao;
import com.minefield.dao.ProgressionDao;
import com.minefield.dao.ProgressionDao.Achievement;
import com.minefield.dao.ProgressionDao.Metric;
import com.minefield.dao.ProgressionDao.Mission;
import com.minefield.dao.ProgressionDao.Period;
import com.minefield.dao.ProgressionDao.Reward;
import com.minefield.engine.GameRun;
import com.minefield.engine.GameMode;
import com.minefield.engine.Board.State;
import com.minefield.engine.PlayerLevel;
import com.minefield.engine.modes.Challenges;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Properties;

/** Phát triển người chơi từ kết quả đã được xác thực dưới khóa ghi của tài khoản. */
public final class ProgressionService {
    static final int SLOTS = 3;
    public static final String DAILY_COMPLETION_MISSION = "day-challenge";
    public static final int PAGE_SIZE = 25;
    private static final Properties XP = loadXp();
    private final AccountService accounts;
    private final Clock clock;

    ProgressionService(AccountService accounts, Clock clock) {
        this.accounts = accounts;
        this.clock = Objects.requireNonNull(clock);
    }

    /** Ảnh tiến trình cùng kỳ của người đang đăng nhập. */
    public record Overview(PlayerLevel level, int stars, int stages, LocalDate today,
            List<Achievement> achievements, List<Mission> missions) {}
    public record Change(long gold, long xp, int previousLevel, PlayerLevel level,
            List<Achievement> unlocked, List<Mission> advanced) {}
    public record Page<T>(List<T> rows, boolean next) {}

    public Overview overview(AccountService.Session session) throws SQLException {
        return accounts.playerTransaction(session,true,this::overview);
    }

    Overview overview(Connection c,long owner) throws SQLException {
        Instant now = clock.instant();
        var today = date(now);
        var missions = new ArrayList<Mission>();
        for (Period period : Period.values()) {
            var assigned=ensurePeriod(c,owner,period,today);
            for(var mission:assigned) missions.add(refreshDailyCompletion(c,owner,mission,today));
        }
        var level = ProgressionDao.level(c, owner);
        var facts = evaluate(c, owner, now, level);
        return new Overview(level, Math.toIntExact(facts.stars()), Math.toIntExact(facts.stages()), today,
                ProgressionDao.achievements(c, owner), List.copyOf(missions));
    }

    public Page<Mission> missionHistory(AccountService.Session session, int page) throws SQLException {
        return accounts.playerTransaction(session,false,
                (c,owner)->slice(missionHistory(c,owner,PAGE_SIZE+1,offset(page))));
    }

    List<Mission> missionHistory(Connection c,long owner,int limit,long offset)throws SQLException {
        var today=date(clock.instant());
        var day=effectivePeriod(c,owner,Period.DAY,today);
        var week=effectivePeriod(c,owner,Period.WEEK,today);
        return ProgressionDao.missionHistory(c,owner,limit,offset).stream().map(m->{
            var current=m.period()==Period.DAY?day:week;
            if(m.state().equals("OPEN") && m.start().isBefore(current))
                return new Mission(m.code(),m.name(),m.period(),m.rule(),m.start(),m.progress(),"EXPIRED");
            return m;
        }).toList();
    }

    private static LocalDate effectivePeriod(Connection c, long owner, Period period, LocalDate today)
            throws SQLException {
        var natural = periodStart(today, period);
        var latest = ProgressionDao.latestPeriod(c, owner, period);
        return latest != null && latest.isAfter(natural) ? latest : natural;
    }

    public Page<Reward> rewardHistory(AccountService.Session session, int page) throws SQLException {
        return accounts.playerTransaction(session, false,
                (c, owner) -> slice(ProgressionDao.rewards(c, owner, PAGE_SIZE + 1, offset(page))));
    }

    private static <T> Page<T> slice(List<T> rows) {
        return new Page<>(rows.stream().limit(PAGE_SIZE).toList(), rows.size() > PAGE_SIZE);
    }

    private static long offset(int page) {
        if (page < 0) throw new IllegalArgumentException("Negative page");
        return (long) page * PAGE_SIZE;
    }

    /** Claim thành tích đã mở. Cặp chủ và khóa sự kiện duy nhất ngăn đồng thời hai lượt nhận. */
    public Change claimAchievement(AccountService.Session session, String code) throws SQLException {
        String event="achievement:"+code;
        return accounts.confirmedPlayerWrite(session,event,(c,owner)->{
            var entry = ProgressionDao.achievements(c, owner).stream()
                    .filter(a -> a.code().equals(code) && a.unlockedAt() != null && !a.claimed())
                    .findFirst().orElseThrow(ProgressionService::unavailable);
            return claim(c,owner,event,entry.rule());
        },(c,owner,result)->claimed(c,owner,event,result));
    }

    /** Nhiệm vụ hoàn thành giữ quyền nhận thưởng sau khi kỳ đã kết thúc. */
    public Change claimMission(AccountService.Session session, String code, LocalDate start) throws SQLException {
        String event="mission:"+code+":"+start;
        return accounts.confirmedPlayerWrite(session,event,(c,owner)->{
            if (start == null) throw unavailable();
            var mission = ProgressionDao.mission(c, owner, code, start);
            if (mission == null || !ProgressionDao.claim(c, owner, mission)) throw unavailable();
            return claim(c,owner,mission.event(),mission.rule());
        },(c,owner,result)->claimed(c,owner,event,result));
    }

    private static boolean claimed(Connection c,long owner,String event,Change result) throws SQLException {
        try (var q=com.minefield.dao.GameDao.query(c,
                "SELECT 1 FROM reward_claims WHERE user_id=? AND event_key=? AND gold=? AND xp=?",
                owner,event,result.gold(),result.xp()); var rows=q.executeQuery()) {
            return rows.next();
        }
    }

    private Change claim(Connection c, long owner, String key, ProgressionDao.Rule rule) throws SQLException {
        var before = ProgressionDao.level(c, owner);
        if (!EconomyDao.grant(c, owner, key, rule.gold(), rule.xp())) throw unavailable();
        var after = ProgressionDao.level(c, owner);
        return new Change(rule.gold(), rule.xp(), before.level(), after,
                evaluate(c, owner, clock.instant(), after).unlocked(), List.of());
    }

    private static AccountService.Rejected unavailable() {
        return new AccountService.Rejected("progress.unavailable");
    }

    Change noReward(Connection c, long owner) throws SQLException {
        var level = ProgressionDao.level(c, owner);
        return new Change(0, 0, level.level(), level, List.of(), List.of());
    }

    Change boardResult(Connection c, long owner, GameRun.Archive archive,
            long gold, boolean firstResult, boolean paidAuto) throws SQLException {
        var state = archive.current().state();
        if (state != State.WON && state != State.LOST) return null;
        if (firstResult && state==State.WON && ShopService.halfReward(archive)) {
            var before = ProgressionDao.level(c, owner);
            long xp = gold==0 ? 0 : archive.header().mode().undoAllowed()
                    ? amount("PRACTICE") : boardXp(archive.header()) / (paidAuto ? 10 : 2);
            if (xp > 0 && !EconomyDao.grant(c, owner, "xp:game:" + archive.header().id(), 0, xp)) {
                throw new SQLException("Duplicate gameplay progression");
            }
            var advanced=new ArrayList<Mission>();
            if(archive.header().mode()==GameMode.DAILY){
                var today=date(clock.instant());
                for(var mission:ensurePeriod(c,owner,Period.DAY,today)){
                    var updated=refreshDailyCompletion(c,owner,mission,today);
                    if(updated!=mission) advanced.add(updated);
                }
            }
            return new Change(gold, xp, before.level(), ProgressionDao.level(c, owner), List.of(), List.copyOf(advanced));
        }
        return result(c, owner, archive.header().id(), gold,
                state == State.WON ? boardXp(archive.header()) : 0, firstResult);
    }

    private static Mission refreshDailyCompletion(Connection c,long owner,Mission mission,LocalDate today)
            throws SQLException {
        if (mission.period()!=Period.DAY || !DAILY_COMPLETION_MISSION.equals(mission.code())
                || mission.rule().metric()!=Metric.DAILY || mission.progress()!=0 || !mission.state().equals("OPEN")
                || !ProgressionDao.dailyCompleted(c,owner,today)) return mission;
        ProgressionDao.advance(c,owner,mission,1);
        return new Mission(mission.code(),mission.name(),mission.period(),mission.rule(),mission.start(),1,
                mission.rule().target()==1?"COMPLETE":"OPEN");
    }

    Change adventureResult(Connection c, long owner, Campaign.Completion receipt, long gold, boolean firstResult)
            throws SQLException {
        long xp = (receipt.firstWin() ? amount("ADVENTURE.first") : 0)
                + (long) receipt.gainedStars() * amount("ADVENTURE.star")
                + (receipt.chapterCompleted() ? amount("ADVENTURE.chapter") : 0)
                + (receipt.campaignCompleted() ? amount("ADVENTURE.campaign") : 0);
        return result(c, owner, receipt.sessionId(), gold, xp, firstResult);
    }

    private Change result(Connection c, long owner, String session, long gold, long xp, boolean firstResult)
            throws SQLException {
        if (!firstResult) return null;
        var before = ProgressionDao.level(c, owner);
        Instant now = clock.instant();
        if (!ProgressionDao.recordResult(c, owner, session, now.toEpochMilli()))
            return new Change(gold, 0, before.level(), before, List.of(), List.of());
        if (xp > 0 && !EconomyDao.grant(c, owner, "xp:game:" + session, 0, xp))
            throw new SQLException("Duplicate gameplay progression");
        var advanced = updateMissions(c, owner, date(now));
        var after = ProgressionDao.level(c, owner);
        return new Change(gold, xp, before.level(), after, evaluate(c, owner, now, after).unlocked(), advanced);
    }

    List<Achievement> economyChanged(Connection c, long owner) throws SQLException {
        return evaluate(c, owner, clock.instant(), ProgressionDao.level(c, owner)).unlocked();
    }

    private record Evaluation(long stars, long stages, List<Achievement> unlocked) {}

    private static Evaluation evaluate(Connection c, long owner, Instant now, PlayerLevel level) throws SQLException {
        var facts = ProgressionDao.achievementMetrics(c, owner, level.level());
        var unlocked = new ArrayList<Achievement>();
        for (var entry : ProgressionDao.achievements(c, owner)) {
            if (entry.unlockedAt() != null) continue;
            var rule = entry.rule();
            long value = facts.getOrDefault(rule.metric(), 0L);
            if (rule.metric() == Metric.SPEED) {
                long limit = rule.target() * 1000L;
                boolean fast = entry.code().equals("speed-30") ? value < limit : value <= limit;
                value = fast ? rule.target() : 0;
            }
            value = Math.min(value, rule.target());
            String stamp = value == rule.target() ? now.toString() : null;
            if (value != entry.progress() || stamp != null) ProgressionDao.saveAchievement(c, owner, entry, value, stamp);
            if (stamp != null) unlocked.add(new Achievement(entry.code(), entry.name(), entry.description(),
                    entry.icon(), rule, value, stamp, false));
        }
        return new Evaluation(facts.get(Metric.STARS), facts.get(Metric.STAGES), List.copyOf(unlocked));
    }

    private static List<Mission> updateMissions(Connection c, long owner, LocalDate today) throws SQLException {
        var changed = new ArrayList<Mission>();
        for (Period period : Period.values()) {
            var missions = ensurePeriod(c, owner, period, today);
            if (missions.isEmpty()) continue;
            var start = periodStart(today, period);
            var facts = ProgressionDao.missionMetrics(c, owner, epoch(start), epoch(periodEnd(start, period)));
            for (var mission : missions) {
                long progress = Math.min(mission.rule().target(), facts.getOrDefault(mission.rule().metric(), 0L));
                if (!mission.state().equals("OPEN") || progress <= mission.progress()) continue;
                ProgressionDao.advance(c, owner, mission, progress);
                changed.add(new Mission(mission.code(), mission.name(), period, mission.rule(), start, progress,
                        progress == mission.rule().target() ? "COMPLETE" : "OPEN"));
            }
        }
        return List.copyOf(changed);
    }

    private static List<Mission> ensurePeriod(Connection c, long owner, Period period, LocalDate today)
            throws SQLException {
        var start = periodStart(today, period);
        var latest = ProgressionDao.latestPeriod(c, owner, period);
        if (latest != null && start.isBefore(latest)) return List.of();
        if (!start.equals(latest)) {
            var definitions = ProgressionDao.definitions(c, period);
            long ordinal = period == Period.DAY ? start.toEpochDay() : Math.floorDiv(start.toEpochDay(), 7);
            for (int i = 0; i < Math.min(SLOTS, definitions.size()); i++) {
                var definition = definitions.get(Math.floorMod(ordinal + i, definitions.size()));
                ProgressionDao.assign(c, owner, definition, start);
            }
        }
        return ProgressionDao.periodMissions(c, owner, period, start);
    }

    public static LocalDate periodStart(LocalDate date, Period period) {
        return period == Period.DAY ? date : date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    public static LocalDate periodEnd(LocalDate start, Period period) {
        return period == Period.DAY ? start.plusDays(1) : start.plusWeeks(1);
    }

    private static LocalDate date(Instant instant) {
        return instant.atZone(Challenges.ZONE).toLocalDate();
    }

    private static long epoch(LocalDate date) {
        return date.atStartOfDay(Challenges.ZONE).toInstant().toEpochMilli();
    }

    private static long boardXp(GameRun.Header header) {
        String line = XP.getProperty(header.mode().name());
        if (line == null) return 0;
        int tier = switch (Objects.toString(header.difficulty(), "")) {
            case "BEGINNER" -> 0;
            case "INTERMEDIATE" -> 1;
            case "EXPERT" -> 2;
            case "MASTER" -> 3;
            default -> 4;
        };
        return nonnegative(line.split(",", -1)[tier]);
    }

    private static int amount(String name) {
        return nonnegative(XP.getProperty(name));
    }

    private static int nonnegative(String value) {
        int amount = Integer.parseInt(value.strip());
        if (amount < 0) throw new IllegalArgumentException("Negative XP reward");
        return amount;
    }

    private static Properties loadXp() {
        var result = new Properties();
        try (var resource = Objects.requireNonNull(ProgressionService.class.getResourceAsStream("/progression/xp.properties"));
                var reader = new InputStreamReader(resource, StandardCharsets.UTF_8)) {
            result.load(reader);
            return result;
        } catch (IOException failure) {
            throw new java.io.UncheckedIOException("XP configuration", failure);
        }
    }
}
