package com.minefield.service;

import com.minefield.adventure.AdventureEngine;
import com.minefield.adventure.Campaign;
import com.minefield.adventure.LevelValidator;
import com.minefield.dao.DifficultyDao;
import com.minefield.dao.EconomyDao;
import com.minefield.dao.GameDao;
import com.minefield.dao.ProgressionDao;
import com.minefield.dao.ProgressionDao.Achievement;
import com.minefield.dao.ProgressionDao.Mission;
import com.minefield.dao.ProgressionDao.Period;
import com.minefield.database.Database;
import com.minefield.engine.Board;
import com.minefield.engine.BoardConfig;
import com.minefield.engine.GameMode;
import com.minefield.engine.GameRun;
import com.minefield.engine.PlayerLevel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.BitSet;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static com.minefield.engine.GameRun.Command.*;
import static org.junit.jupiter.api.Assertions.*;

class ProgressionServiceTest {
    private static final char[] PASSWORD = "only-for-progression-tests".toCharArray();
    @TempDir Path work;
    Database database;
    AccountService accounts;
    AccountService.Session player;
    ProgressionService progression;
    MutableClock clock;
    private long seed = 100;

    @BeforeEach void setup() throws Exception {
        database = new Database(work.resolve("progression.db"));
        database.initialize();
        clock = new MutableClock("2026-11-29T16:59:00Z");
        accounts = new AccountService(database, clock);
        player = account("Explorer");
        progression = accounts.progression();
    }

    @Test void derivesAllThresholdsAndCapsWithoutDiscardingXp() {
        assertEquals(1, PlayerLevel.from(0).level());
        assertEquals(99, PlayerLevel.from(99).percent());
        assertEquals(2, PlayerLevel.from(100).level());
        assertEquals(3, PlayerLevel.from(300).level());
        assertEquals(0, PlayerLevel.from(300).earned());
        assertEquals(300, PlayerLevel.from(300).required());
        for (int level = 2; level <= 50; level++) {
            long threshold = PlayerLevel.threshold(level);
            assertEquals(50L * level * (level - 1), threshold);
            assertEquals(level - 1, PlayerLevel.from(threshold - 1).level());
            assertEquals(level, PlayerLevel.from(threshold).level());
        }
        assertEquals(122500, PlayerLevel.threshold(50));
        assertEquals(50, PlayerLevel.from(Long.MAX_VALUE).level());
        assertEquals(100, PlayerLevel.from(Long.MAX_VALUE).percent());
        assertEquals(Long.MAX_VALUE, PlayerLevel.from(Long.MAX_VALUE).xp());
        assertThrows(IllegalArgumentException.class, () -> PlayerLevel.from(-1));
    }

    @Test void xpIsGrantedOnceAfterSavedBoardAndPersistsAcrossLogin() throws Exception {
        var games = accounts.games();
        var run = board(GameMode.CLASSIC, "BEGINNER", false);
        var original = games.writer(player, run);
        run.execute(OPEN, 0, 0);
        var old = run.archive();
        assertNull(original.save(old));
        var continued = games.load(player, run.header().id());
        solve(continued.game());
        var win = continued.game().archive();
        var receipt = continued.writer().save(win);
        assertEquals(60, receipt.xp());
        assertEquals(60, receipt.gold());
        assertTrue(receipt.unlocked().stream().anyMatch(a -> a.code().equals("classic-1")));
        assertTrue(receipt.unlocked().stream().anyMatch(a -> a.code().equals("wins-1")));
        assertTrue(receipt.unlocked().stream().anyMatch(a -> a.code().equals("speed-30")));
        assertNull(continued.writer().save(win));
        assertThrows(SQLException.class, () -> original.save(old));
        assertThrows(SQLException.class, () -> games.writer(player, run).save(win));
        assertThrows(SQLException.class, () -> games.load(player, run.header().id()));
        assertEquals(win, games.replay(player, run.header().id()));
        accounts.logout(player);
        assertThrows(AccountService.Rejected.class, () -> progression.overview(player));
        var reopened = new AccountService(new Database(work.resolve("progression.db")), clock);
        var playerAgain = reopened.login("Explorer", PASSWORD);
        assertEquals(60, reopened.progression().overview(playerAgain).level().xp());
        assertEquals(2, reopened.progression().rewardHistory(playerAgain, 0).rows().size());
    }

    @Test void modesRespectEligibilityAndDifferentXpAmounts() throws Exception {
        assertEquals(130, win(GameMode.CLASSIC, "EXPERT", false).xp());
        assertEquals(90, win(GameMode.NO_GUESS, "BEGINNER", false).xp());
        assertEquals(115, win(GameMode.TIME_ATTACK, "INTERMEDIATE", false).xp());
        assertEquals(0, win(GameMode.CLASSIC, "BEGINNER", true).xp());
        assertEquals(0, win(GameMode.CUSTOM, "BEGINNER", false).xp());
        var training = board(GameMode.TRAINING, "BEGINNER", false);
        var writer = accounts.games().writer(player, training);
        training.execute(OPEN, 0, 0);
        training.execute(UNDO, -1, -1);
        training.execute(REDO, -1, -1);
        solve(training);
        assertEquals(0, writer.save(training.archive()).xp());
        var abandoned = board(GameMode.CLASSIC, "BEGINNER", false);
        abandoned.execute(ABANDON, -1, -1);
        assertNull(accounts.games().writer(player, abandoned).save(abandoned.archive()));
        assertEquals(335, overview().level().xp());
        assertNotNull(achievement("expert").unlockedAt());
        assertEquals(1, achievement("classic-10").progress());
        assertEquals(1, achievement("timed-10").progress());
        assertThrows(AccountService.Rejected.class, () -> progression.overview(null));
    }

    @Test void officialDailyAwardsXpOnceAndUnlocksSevenConsecutiveDates() throws Exception {
        var games = accounts.games();
        var preset = new DifficultyDao(database).presets().get("BEGINNER");
        clock.set("2026-11-23T12:00:00Z");
        for (int day = 0; day < 7; day++) {
            clock.set("2026-11-" + (23 + day) + "T12:00:00Z");
            var daily = games.daily(player, clock, preset);
            solve(daily.game());
            var saved = daily.writer().save(daily.game().archive());
            assertEquals(145, (saved == null ? daily.writer().progression() : saved).xp());
            var practice = games.daily(player, clock, preset);
            solve(practice.game());
            practice.writer().save(practice.game().archive());
            assertEquals(72, practice.writer().progression().xp());
            var repeated=games.daily(player,clock,preset);
            solve(repeated.game());
            repeated.writer().save(repeated.game().archive());
            assertEquals(0,repeated.writer().progression().xp());
        }
        assertEquals(1519, overview().level().xp());
        assertNotNull(achievement("daily-streak").unlockedAt());
        assertEquals(7, achievement("daily-30").progress());
    }

    @Test void classicHelpPaysHalfWithoutCreatingAnOfficialRecord() throws Exception {
        var run=board(GameMode.CLASSIC,"BEGINNER",false);
        run.disqualify("HELP");
        solve(run);
        var writer=accounts.games().writer(player,run);
        var reward=writer.save(run.archive());
        assertEquals(30,reward.gold());
        assertEquals(30,reward.xp());
        assertEquals("HELP",writer.result().reason());
        assertTrue(accounts.statistics().records(player,GameMode.CLASSIC,0).rows().isEmpty());
        var visible=accounts.statistics().records(player,GameMode.CLASSIC,0,true).rows();
        assertEquals(run.header().id(),visible.get(0).id());
        assertEquals("HELP",visible.get(0).rejection());
        assertEquals(0,achievement("classic-10").progress());
    }

    @Test void assistedWinsInOtherModesPayHalfAndPracticeHasADailyLimit() throws Exception {
        for (var mode:List.of(GameMode.CUSTOM,GameMode.TRAINING,GameMode.NO_GUESS)) {
            for (int attempt=0;attempt<2;attempt++) {
                var run=board(mode,"BEGINNER",false);
                assertTrue(run.execute(OPEN,0,0));
                assertTrue(run.execute(HINT,-1,-1));
                solve(run);
                var change=accounts.games().writer(player,run).save(run.archive());
                assertEquals(mode==GameMode.NO_GUESS?40:attempt==0?30:0,change.gold());
                assertEquals(mode==GameMode.NO_GUESS?45:attempt==0?30:0,change.xp());
            }
        }
        var undo=board(GameMode.TRAINING,"BEGINNER",false);
        assertTrue(undo.execute(OPEN,0,0));
        assertTrue(undo.execute(HINT,-1,-1));
        assertTrue(undo.execute(UNDO,-1,-1));
        clock.set("2026-11-30T12:00:00Z");
        solve(undo);
        assertEquals(0,accounts.games().writer(player,undo).save(undo.archive()).gold());
    }

    @Test void dailyHintIsReplayableAndSharesThePracticeRewardLimit() throws Exception {
        var games=accounts.games();
        var preset=new DifficultyDao(database).presets().get("INTERMEDIATE");
        var daily=games.daily(player,clock,preset);
        assertTrue(daily.game().execute(HINT,-1,-1));
        assertFalse(daily.game().execute(PAUSE,-1,-1));
        solve(daily.game());
        var first=daily.writer().save(daily.game().archive());
        assertEquals(60,first.gold());
        assertEquals(72,first.xp());
        assertEquals("HELP",daily.writer().result().reason());
        assertEquals("HELP",GameRun.restore(games.replay(player,daily.game().header().id())).rankReason());
        assertEquals(0,games.streak(player,clock));
        var retry=games.daily(player,clock,preset);
        assertTrue(retry.game().execute(HINT,-1,-1));
        solve(retry.game());
        assertEquals(0,retry.writer().save(retry.game().archive()).gold());
    }

    @Test void paidDailyAutoDebitsOnceAndCompletesTheMissionAtTenPercent() throws Exception {
        sql("UPDATE missions SET active=0 WHERE period='DAY' AND code<>'day-challenge'");
        var games=accounts.games();
        var preset=new DifficultyDao(database).presets().get("INTERMEDIATE");
        var opened=games.daily(player,clock,preset);
        assertEquals("daily.autoInsufficient",assertThrows(AccountService.Rejected.class,
                opened.writer()::enableDailyAutoSolve).getMessage());
        assertEquals(0,accounts.shop().balance(player));
        sql("UPDATE user_profiles SET gold=150");
        assertEquals(0,mission(overview(),"day-challenge").progress());
        opened.writer().enableDailyAutoSolve();
        opened.writer().enableDailyAutoSolve();
        assertEquals(50,accounts.shop().balance(player));
        assertTrue(opened.game().execute(HINT,-1,-1));
        solve(opened.game());
        var win=opened.writer().save(opened.game().archive());
        assertEquals(12,win.gold());
        assertEquals(14,win.xp());
        assertEquals(62,accounts.shop().balance(player));
        var mission=mission(accounts.homeSnapshot(player).progress(),"day-challenge");
        assertEquals(1,mission.progress());
        assertEquals("COMPLETE",mission.state());
        assertEquals(0,games.streak(player,clock));
        assertEquals(1,accounts.shop().history(player,0).entries().stream().filter(e->e.goldDelta()==-100).count());
        assertEquals(100,accounts.statistics().dashboard(player,com.minefield.service.Analytics.Filter.all()).account().spent());
        assertThrows(AccountService.Rejected.class,opened.writer()::enableDailyAutoSolve);
        var retry=games.daily(player,clock,preset);
        solve(retry.game());
        assertEquals(0,retry.writer().save(retry.game().archive()).gold());
    }

    @Test void existingAssistedDailyWinCompletesTheCurrentMissionWhenHomeReloads() throws Exception {
        sql("UPDATE missions SET active=0 WHERE period='DAY'");
        var games=accounts.games();
        var opened=games.daily(player,clock,new DifficultyDao(database).presets().get("INTERMEDIATE"));
        assertTrue(opened.game().execute(HINT,-1,-1));
        solve(opened.game());
        opened.writer().save(opened.game().archive());
        sql("UPDATE missions SET active=1 WHERE code='day-challenge'");
        assertEquals(1,mission(accounts.homeSnapshot(player).progress(),"day-challenge").progress());
    }

    @Test void aLossBreaksEligibleWinStreakAndKnownWinDoesNotRepairIt() throws Exception {
        for (int i = 0; i < 2; i++) win(GameMode.CLASSIC, "BEGINNER", false);
        var losing = board(GameMode.CLASSIC, "BEGINNER", false);
        losing.execute(OPEN, 0, 0);
        var mine = mines(losing).nextSetBit(0);
        int cols = losing.board().config().cols();
        losing.execute(OPEN, mine / cols, mine % cols);
        assertEquals(Board.State.LOST, losing.board().state());
        var loss = accounts.games().writer(player, losing).save(losing.archive());
        assertEquals(0, loss.gold());
        assertEquals(0, loss.xp());
        clock.set("2026-11-29T16:59:01Z");
        win(GameMode.CLASSIC, "BEGINNER", true);
        assertEquals(2, achievement("streak-10").progress());
        for (int i = 0; i < 10; i++) win(GameMode.CLASSIC, "BEGINNER", false);
        assertNotNull(achievement("streak-10").unlockedAt());
        assertEquals(12, achievement("classic-50").progress());
    }

    @Test void missionRolloverPreservesClaimAndExpiresIncompleteRows() throws Exception {
        var initial = overview();
        assertEquals(6, initial.missions().size());
        assertEquals(3, initial.missions().stream().filter(m -> m.period() == Period.DAY).count());
        assertEquals(LocalDate.parse("2026-11-23"), initial.missions().stream()
                .filter(m -> m.period() == Period.WEEK).findFirst().orElseThrow().start());
        var before = mission(initial, "day-logic");
        assertThrows(AccountService.Rejected.class, () -> progression.claimMission(player, before.code(), before.start()));
        var win = win(GameMode.NO_GUESS, "BEGINNER", false);
        assertTrue(win.unlocked().stream().anyMatch(a -> a.code().equals("logic-1")));
        assertTrue(win.advanced().stream().anyMatch(m -> m.code().equals(before.code()) && m.state().equals("COMPLETE")));
        clock.set("2026-11-29T17:00:00Z"); // Thứ Hai 00:00 ở Việt Nam.
        var after = overview();
        assertEquals(LocalDate.parse("2026-11-30"), after.today());
        assertTrue(after.missions().stream().allMatch(m -> m.start().equals(after.today()) && m.progress() == 0));
        var other = account("Other");
        assertThrows(AccountService.Rejected.class, () -> progression.claimMission(other, before.code(), before.start()));
        assertEquals(0, progression.overview(other).level().xp());
        var history = progression.missionHistory(player, 0).rows();
        assertTrue(history.stream().anyMatch(m -> m.start().equals(before.start()) && m.state().equals("EXPIRED")));
        var reward = progression.claimMission(player, before.code(), before.start());
        assertEquals(35, reward.gold());
        assertEquals(65, reward.xp());
        assertEquals(2, reward.level().level());
        assertThrows(AccountService.Rejected.class, () -> progression.claimMission(player, before.code(), before.start()));
        assertEquals(1, achievement("missions-10").progress());
        clock.set("2026-11-29T16:00:00Z");
        assertTrue(overview().missions().isEmpty());
        win(GameMode.TIME_ATTACK, "BEGINNER", false);
        assertTrue(progression.missionHistory(player, 0).rows().stream()
                .anyMatch(m -> m.code().equals("day-timed") && m.progress() == 0 && m.state().equals("EXPIRED")));
        clock.set("2026-12-22T18:00:00Z");
        assertTrue(overview().missions().stream().allMatch(m -> m.progress() == 0));
        assertTrue(progression.missionHistory(player, 0).rows().stream().anyMatch(m -> m.state().equals("CLAIMED")));
    }

    @Test void campaignAwardsMilestonesAndAllThreeStarTotalsFromEngine() throws Exception {
        clock.set("2026-12-14T12:00:00Z");
        var games = accounts.games();
        int expected = 0;
        for (var stage : Campaign.route()) {
            var first = adventure(stage, games);
            expected += 175 + (stage.slot() % 6 == 0 ? 150 : 0) + (stage.slot() == 30 ? 350 : 0);
            assertEquals(expected, first.writer().progression().level().xp());
            if (stage.slot() == 1) {
                first.writer().save(first.game().archive());
                games.replayAdventure(player, first.writer().id());
                var repeat = adventure(stage, games);
                assertEquals(0, repeat.writer().progression().xp());
                assertEquals(0, repeat.writer().progression().gold());
                assertEquals(1, mission(overview(), "week-perfection").progress());
                assertEquals(2, mission(overview(), "week-exploration").progress());
            }
        }
        var result = overview();
        assertEquals(6350, result.level().xp());
        assertEquals(90, result.stars());
        assertEquals(30, result.stages());
        for (String code : new String[]{"chapter-1", "chapter-2", "chapter-3", "chapter-4", "campaign",
                "stars-90", "unscathed", "treasure-1", "treasure-20"})
            assertNotNull(achievement(code).unlockedAt(), code);
        assertEquals("COMPLETE", mission(result, "week-perfection").state());
    }

    @Test void purchasesItemsAndCosmeticsCountOnceAndLevelRewardDoesNotChain() throws Exception {
        var games = accounts.games();
        var stage = Campaign.route().get(0);
        adventure(stage, games);
        var shop = accounts.shop();
        var purchased = new EconomyDao.Purchase(java.util.UUID.randomUUID(), "heal", 1, 100);
        shop.buy(player, purchased);
        shop.buy(player, purchased);
        assertNotNull(achievement("buyer").unlockedAt());
        assertEquals(140, achievement("gold-1000").progress());
        var started = games.startAdventure(player, stage.level());
        var route = LevelValidator.threeStars(stage.level(), 1_000, 3_000, () -> false).path();
        started.game().act(AdventureEngine.Action.MOVE, route.get(0), 0);
        started.writer().save(started.game().archive());
        sql("UPDATE user_inventory SET quantity=1 WHERE item_code='heal'");
        sql("INSERT INTO user_inventory(user_id,item_code,quantity) SELECT 1,code,1 FROM items WHERE code<>'heal'");
        shop.equip(player, "outfit-ranger", true);
        assertNotNull(achievement("style").unlockedAt());
        assertNotNull(achievement("collector").unlockedAt());
        var request = started.writer().itemRequest(AdventureEngine.Item.UNDO, java.util.UUID.randomUUID(), -1);
        var prior = started.game().archive();
        var used = started.writer().useItem(request, prior, 0);
        assertEquals(0, used.owned());
        assertEquals(0, started.writer().useItem(request, prior, 0).owned());
        assertEquals(1, achievement("item-20").progress());
        assertEquals(175, overview().level().xp());
        assertNotNull(achievement("item-1").unlockedAt());
        sql("UPDATE user_profiles SET xp=? WHERE user_id=1", PlayerLevel.threshold(50) - 1);
        var reward = progression.claimAchievement(player, "buyer");
        assertEquals(49, reward.previousLevel());
        assertEquals(50, reward.level().level());
        assertTrue(reward.unlocked().stream().anyMatch(a -> a.code().equals("level-max")));
        assertFalse(achievement("level-max").claimed());
        var cap = progression.claimAchievement(player, "level-max");
        assertEquals(200, cap.xp());
        assertTrue(cap.unlocked().isEmpty());
        assertThrows(AccountService.Rejected.class, () -> progression.claimAchievement(player, "level-max"));
    }

    @Test void betterAdventureStarsRewardOnlyTheIncrease() throws Exception {
        var games = accounts.games();
        var stage = Campaign.route().get(0);
        var first = games.startAdventure(player, stage.level());
        var weakest = first.game();
        var south = com.minefield.adventure.AdventureLevel.Direction.SOUTH;
        var east = com.minefield.adventure.AdventureLevel.Direction.EAST;
        var west = com.minefield.adventure.AdventureLevel.Direction.WEST;
        var north = com.minefield.adventure.AdventureLevel.Direction.NORTH;
        for (var direction : java.util.List.of(south, south, east, east, west, west, north, north))
            assertTrue(weakest.act(AdventureEngine.Action.MOVE, direction, weakest.elapsed() + 200));
        for (var direction : LevelValidator.validate(stage.level(), false, 100_000, 3_000, () -> false).path())
            assertTrue(weakest.act(AdventureEngine.Action.MOVE, direction, weakest.elapsed() + 200));
        assertEquals(1, first.writer().save(weakest.archive()).stars());
        assertEquals(125, first.writer().progression().xp());
        assertNull(achievement("unscathed").unlockedAt());
        var improved = adventure(stage, games);
        assertEquals(50, improved.writer().progression().xp());
        assertEquals(40, improved.writer().progression().gold());
        assertEquals(175, overview().level().xp());
        assertNotNull(achievement("unscathed").unlockedAt());
    }

    @Test void aSingleClaimCanAdvanceSeveralLevels() throws Exception {
        sql("UPDATE missions SET rule_json=json_set(rule_json,'$.xp',700) WHERE code='day-logic'");
        win(GameMode.NO_GUESS, "BEGINNER", false);
        var mission = mission(overview(), "day-logic");
        var receipt = progression.claimMission(player, mission.code(), mission.start());
        assertEquals(1, receipt.previousLevel());
        assertEquals(4, receipt.level().level());
        assertEquals(790, receipt.level().xp());
    }

    @Test void twoSessionsCanClaimMissionOnlyOnce() throws Exception {
        var otherService = new AccountService(database, clock);
        var sameOwner = otherService.login("Explorer", PASSWORD);
        win(GameMode.NO_GUESS, "BEGINNER", false);
        var mission = mission(overview(), "day-logic");
        var gate = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var first = pool.submit(() -> attemptClaim(gate, progression, player, mission));
            var second = pool.submit(() -> attemptClaim(gate, otherService.progression(), sameOwner, mission));
            gate.countDown();
            assertEquals(1, (first.get(15, TimeUnit.SECONDS) ? 1 : 0) + (second.get(15, TimeUnit.SECONDS) ? 1 : 0));
        } finally {
            pool.shutdownNow();
        }
        assertEquals(155, overview().level().xp());
        assertEquals(115, accounts.shop().balance(player));
        assertEquals("CLAIMED", mission(overview(), "day-logic").state());
        assertEquals(1, progression.rewardHistory(player, 0).rows().stream()
                .filter(r -> r.event().equals(mission.event())).count());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "BEFORE UPDATE OF xp ON user_profiles WHEN NEW.xp>OLD.xp",
        "BEFORE UPDATE ON user_missions WHEN NEW.progress>OLD.progress",
        "BEFORE INSERT ON reward_claims WHEN NEW.xp>0"
    })
    void failureRollsBackWholeResultAndCanRetry(String trigger) throws Exception {
        var run = board(GameMode.NO_GUESS, "BEGINNER", false);
        var writer = accounts.games().writer(player, run);
        writer.save(run.archive());
        solve(run);
        sql("CREATE TRIGGER force_failure " + trigger + " BEGIN SELECT RAISE(ABORT,'progression test'); END");
        assertThrows(SQLException.class, () -> writer.save(run.archive()));
        assertEquals(0, accounts.shop().balance(player));
        assertEquals(0, accounts.profile(player).xp());
        assertEquals(0, count("SELECT count(*) FROM reward_claims"));
        assertEquals(0, count("SELECT count(*) FROM game_sessions WHERE progression_at IS NOT NULL"));
        assertEquals(Board.State.READY, accounts.games().load(player, run.header().id()).game().board().state());
        assertEquals(0, mission(overview(), "day-logic").progress());
        sql("DROP TRIGGER force_failure");
        assertEquals(90, writer.save(run.archive()).xp());
        assertEquals("COMPLETE", mission(overview(), "day-logic").state());
    }

    @Test void rewardClaimRollsBackAndRejectsOverflowAndInvalidAmounts() throws Exception {
        win(GameMode.NO_GUESS, "BEGINNER", false);
        var mission = mission(overview(), "day-logic");
        sql("CREATE TRIGGER fail_claim BEFORE INSERT ON reward_claims WHEN NEW.event_key LIKE 'mission:%' "
                + "BEGIN SELECT RAISE(ABORT,'claim test'); END");
        assertThrows(SQLException.class, () -> progression.claimMission(player, mission.code(), mission.start()));
        sql("DROP TRIGGER fail_claim");
        sql("UPDATE user_profiles SET xp=?", Long.MAX_VALUE);
        assertThrows(SQLException.class, () -> progression.claimMission(player, mission.code(), mission.start()));
        assertEquals("COMPLETE", mission(overview(), "day-logic").state());
        assertEquals(Long.MAX_VALUE, overview().level().xp());
        assertEquals(80, accounts.shop().balance(player));
        try (var c = database.open()) {
            assertThrows(IllegalArgumentException.class, () -> EconomyDao.grant(c, 1, "invalid", -1, 100));
            assertThrows(IllegalArgumentException.class, () -> EconomyDao.grant(c, 1, "invalid", 1, -100));
        }
        sql("UPDATE user_profiles SET xp=90");
        assertEquals(155, progression.claimMission(player, mission.code(), mission.start()).level().xp());
    }

    @Test void forcedExitOnEitherSideOfCommitPreservesExactlyOneReward() throws Exception {
        win(GameMode.NO_GUESS, "BEGINNER", false);
        var mission = mission(overview(), "day-logic");
        crashAroundClaim(mission, "before");
        assertEquals("COMPLETE", mission(overview(), "day-logic").state());
        assertEquals(90, overview().level().xp());
        assertEquals(80, accounts.shop().balance(player));
        crashAroundClaim(mission, "after");
        assertEquals("CLAIMED", mission(overview(), "day-logic").state());
        assertEquals(155, overview().level().xp());
        assertEquals(115, accounts.shop().balance(player));
        assertThrows(AccountService.Rejected.class, () -> progression.claimMission(player, mission.code(), mission.start()));
    }

    private void crashAroundClaim(Mission mission, String phase) throws Exception {
        var executable = Path.of(System.getProperty("java.home"), "bin", "java.exe");
        if (!executable.toFile().exists()) executable = executable.resolveSibling("java");
        var log = work.resolve(phase + "-claim.log").toFile();
        var child = new ProcessBuilder(executable.toString(), "-Dfile.encoding=UTF-8", "-cp",
                System.getProperty("surefire.test.class.path", System.getProperty("java.class.path")),
                ClaimProcess.class.getName(), work.resolve("progression.db").toString(),
                mission.code(), mission.start().toString(), phase).redirectErrorStream(true).redirectOutput(log).start();
        try {
            assertTrue(child.waitFor(20, TimeUnit.SECONDS), "Child JVM did not exit");
            assertEquals(23, child.exitValue(), () -> {
                try { return java.nio.file.Files.readString(log.toPath()); }
                catch (java.io.IOException failure) { return failure.toString(); }
            });
        } finally {
            if (child.isAlive()) child.destroyForcibly().waitFor(5, TimeUnit.SECONDS);
        }
    }

    public static final class ClaimProcess {
        public static void main(String[] args) throws Exception {
            var database = new Database(Path.of(args[0]));
            var accounts = new AccountService(database, new MutableClock("2026-11-29T16:59:00Z"));
            var session = accounts.login("Explorer", PASSWORD);
            var start = LocalDate.parse(args[2]);
            if (args[3].equals("before")) {
                accounts.transaction(session, true, (c, owner) -> {
                    var mission = ProgressionDao.mission(c, owner, args[1], start);
                    if (!ProgressionDao.claim(c, owner, mission)
                            || !EconomyDao.grant(c, owner, mission.event(), mission.rule().gold(), mission.rule().xp()))
                        throw new SQLException("Failed to stage a test claim");
                    Runtime.getRuntime().halt(23);
                    return null;
                });
            } else {
                accounts.progression().claimMission(session, args[1], start);
                Runtime.getRuntime().halt(23);
            }
        }
    }

    @Test void upgradesV004AndRecognizesHistoryWithoutReplayingRewards() throws Exception {
        var old = new Database(work.resolve("legacy.db"));
        try (var c = old.open(); var sql = c.createStatement()) {
            for (var name : new String[]{"V001__schema.sql", "V002__campaign.sql",
                    "V003__official_campaign.sql", "V004__shop.sql"}) {
                try (var in = Database.class.getResourceAsStream("/database/" + name)) {
                    for (var line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("(?m)^-- @next\\h*\\r?$"))
                        sql.execute(line.strip());
                }
            }
            sql.execute("PRAGMA user_version=4");
        }
        var oldAccounts = new AccountService(old, clock);
        oldAccounts.create("Legacy", PASSWORD, false);
        var session = oldAccounts.login("Legacy", PASSWORD);
        var oldWin = board(GameMode.CLASSIC, "BEGINNER", false);
        solve(oldWin);
        var pending = board(GameMode.CLASSIC, "BEGINNER", false);
        try (var c = old.open()) {
            GameDao.write(c, 1, oldWin.archive(), 0, 0, false, false);
            GameDao.write(c, 1, pending.archive(), 0, 0, true, false);
            EconomyDao.grant(c, 1, "win:CLASSIC:" + oldWin.header().id(), 60);
            GameDao.update(c, "INSERT INTO user_inventory(user_id,item_code,quantity) VALUES(1,'heal',2)");
        }
        old.initialize();
        old.initialize();
        var upgraded = oldAccounts.progression();
        var remembered = upgraded.overview(session);
        assertEquals(55, remembered.achievements().size());
        assertTrue(remembered.achievements().stream().allMatch(a -> !a.rule().nameEn().isBlank()));
        assertTrue(remembered.achievements().stream()
                .anyMatch(a -> a.code().equals("classic-1") && a.unlockedAt() != null && !a.claimed()));
        assertTrue(remembered.missions().stream().allMatch(m -> m.progress() == 0));
        assertEquals(0, remembered.level().xp());
        assertEquals(60, oldAccounts.shop().balance(session));
        assertEquals(2, oldAccounts.shop().overview(session).items().stream().filter(i -> i.code().equals("heal"))
                .findFirst().orElseThrow().owned());
        assertEquals(oldWin.archive(), oldAccounts.games().replay(session, oldWin.header().id()));
        assertEquals(1, upgraded.rewardHistory(session, 0).rows().size());
        var active = oldAccounts.games().load(session, pending.header().id());
        solve(active.game());
        assertEquals(60, active.writer().save(active.game().archive()).xp());
    }

    private boolean attemptClaim(CountDownLatch gate, ProgressionService service, AccountService.Session owner,
            Mission mission) throws Exception {
        assertTrue(gate.await(15, TimeUnit.SECONDS));
        try {
            service.claimMission(owner, mission.code(), mission.start());
            return true;
        } catch (AccountService.Rejected denied) {
            assertEquals("progress.unavailable", denied.getMessage());
            return false;
        }
    }

    private AccountService.Session account(String username) throws Exception {
        accounts.create(username, PASSWORD, false);
        return accounts.login(username, PASSWORD);
    }

    private GameRun board(GameMode mode, String difficulty, boolean known) {
        return new GameRun(mode, difficulty, new Board(new BoardConfig(9, 9, 10, seed++, true, false)),
                known, null, mode == GameMode.TIME_ATTACK ? 90_000 : 0);
    }

    private ProgressionService.Change win(GameMode mode, String difficulty, boolean known) throws Exception {
        var run = board(mode, difficulty, known);
        solve(run);
        return accounts.games().writer(player, run).save(run.archive());
    }

    private static void solve(GameRun run) {
        if (run.board().state() == Board.State.READY) run.execute(OPEN, 0, 0);
        var config = run.board().config();
        var mines = mines(run);
        for (int cell = 0; cell < config.rows() * config.cols(); cell++) {
            if (!mines.get(cell)) run.execute(OPEN, cell / config.cols(), cell % config.cols());
        }
        assertEquals(Board.State.WON, run.board().state());
    }

    private static BitSet mines(GameRun run) {
        return BitSet.valueOf(Base64.getDecoder().decode(run.board().snapshot().layout()));
    }

    private GameService.AdventureOpened adventure(Campaign.Stage stage, GameService games) throws Exception {
        var level = stage.level();
        var started = games.startAdventure(player, level);
        for (var direction : LevelValidator.threeStars(level, 100_000, 3_000, () -> false).path())
            assertTrue(started.game().act(AdventureEngine.Action.MOVE, direction, started.game().elapsed() + 1_000));
        assertEquals(Board.State.WON, started.game().state(), "Campaign slot " + stage.slot());
        assertEquals(3, started.writer().save(started.game().archive()).stars());
        return started;
    }

    private ProgressionService.Overview overview() throws SQLException { return progression.overview(player); }

    private Achievement achievement(String code) throws SQLException {
        return overview().achievements().stream().filter(a -> a.code().equals(code)).findFirst().orElseThrow();
    }

    private static Mission mission(ProgressionService.Overview data, String code) {
        return data.missions().stream().filter(m -> m.code().equals(code)).findFirst().orElseThrow();
    }

    private void sql(String query, Object... args) throws SQLException {
        try (var c = database.open()) { GameDao.update(c, query, args); }
    }

    private long count(String sql) throws SQLException {
        try (var c = database.open(); var query = GameDao.query(c, sql); var row = query.executeQuery()) {
            assertTrue(row.next());
            return row.getLong(1);
        }
    }

    private static final class MutableClock extends Clock {
        private Instant instant;
        MutableClock(String value) { set(value); }
        void set(String value) { instant = Instant.parse(value); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return Clock.fixed(instant, zone); }
        @Override public Instant instant() { return instant; }
    }
}
