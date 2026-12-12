package com.minefield.service;

import com.minefield.adventure.AdventureEngine;
import com.minefield.adventure.AdventureLevel;
import com.minefield.adventure.Campaign;
import com.minefield.adventure.LevelValidator;
import com.minefield.dao.AdventureDao;
import com.minefield.dao.EconomyDao;
import com.minefield.dao.EconomyDao.Purchase;
import com.minefield.dao.GameDao;
import com.minefield.dao.ProgressionDao.Period;
import com.minefield.database.MySqlConfig;
import com.minefield.database.MySqlConnectionFactory;
import com.minefield.engine.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

import static com.minefield.adventure.AdventureEngine.Action.*;
import static com.minefield.adventure.AdventureLevel.Direction.*;
import static org.junit.jupiter.api.Assertions.*;

class MySqlAdventureEconomyIT {
    private final char[] password = UUID.randomUUID().toString().toCharArray();
    private final List<Player> players = new ArrayList<>();
    private final List<LocalDate> testDays = new ArrayList<>();
    private final List<Long> testLayouts = new ArrayList<>();
    private final TestClock clock = new TestClock("2026-11-29T16:59:00Z");
    private record Player(String name, long id, AccountService.Session session) {}
    private MySqlConnectionFactory factory;
    private AccountService accounts;
    private Player player;
    private long seed = 42;

    @BeforeEach
    void setup() throws Exception {
        factory = new MySqlConnectionFactory(MySqlConfig.load(), true);
        try (var c = fixture()) { assertEquals("8.0.46", scalar(c, "SELECT VERSION()")); }
        accounts = new AccountService(factory, clock);
        player = createPlayer();
    }

    private Connection fixture() throws SQLException {
        assertEquals("minefield_adventure_test", factory.schema());
        var c = factory.open();
        try {
            assertEquals("jdbc:mysql://127.0.0.1:3306/minefield_adventure_test", c.getMetaData().getURL());
            assertEquals(factory.schema(), c.getCatalog());
            assertEquals("minefield_dev@127.0.0.1", scalar(c, "SELECT CURRENT_USER()"));
            return c;
        } catch (SQLException | AssertionError failure) {
            c.close();
            throw failure;
        }
    }

    @AfterEach
    void clearOnlyFixtureOwners() throws Exception {
        if (players.isEmpty()) return;
        try (var c = fixture()) {
            c.setAutoCommit(false);
            try {
                for (var p : players) {
                    for (String table : List.of("game_moves", "saved_games"))
                        GameDao.update(c, "DELETE child FROM " + table + " child JOIN game_sessions g"
                                + " ON g.id=child.session_id WHERE g.user_id=?", p.id());
                    for (String table : List.of("item_usage_logs", "transactions", "user_inventory", "reward_claims",
                            "user_achievements", "user_missions", "user_level_progress", "game_sessions", "user_settings",
                            "user_profiles")) GameDao.update(c, "DELETE FROM " + table + " WHERE user_id=?", p.id());
                    GameDao.update(c, "DELETE FROM users WHERE id=? AND username=?", p.id(), p.name());
                }
                for (long layout : testLayouts)
                    GameDao.update(c, "DELETE FROM adventure_levels WHERE id=? AND active=0", layout);
                for (LocalDate day : testDays)
                    GameDao.update(c, """
                            DELETE FROM daily_challenges WHERE day=?
                              AND NOT EXISTS (SELECT 1 FROM game_sessions WHERE daily_day=?)
                            """, day, day);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    @Test
    void allThirtyLevelsCompleteWithNinetyStarsAndReadOnlyReplay() throws Exception {
        var games = accounts.games();
        var who = player.session();
        var map = games.campaign(who);
        assertEquals(30, map.size());
        assertEquals(5, map.stream().map(p -> p.chapter().id()).distinct().count());
        assertEquals(1, map.stream().filter(Campaign.Progress::unlocked).count());
        assertThrows(SQLException.class, () -> start(1));
        for (var stage : map) {
            var opened = start(stage.stage().slot() - 1);
            String id = opened.writer().id();
            var path = path(opened.game());
            var game = opened.game();
            int half = path.size() / 2;
            walk(game, path.subList(0, half), 1000);
            game.act(PAUSE, null, game.elapsed());
            opened.writer().save(game.archive());
            var snapshot = game.archive();
            opened = games.loadAdventure(who, id);
            assertEquals(snapshot, opened.game().archive());
            game = opened.game();
            game.act(RESUME, null, game.elapsed());
            walk(game, path.subList(half, path.size()), 1000);
            Campaign.Completion receipt;
            if (stage.stage().slot()==30) {
                var rival=start(29);
                walk(rival.game(),path(rival.game()),1100);
                var fault=new MySqlCommitProbe(this::fixture,true,false);
                var checking=new AccountService(fault,clock);
                var signed=checking.login(player.name(),password);
                // Nạp khi đã chuẩn bị, trước khi gắn lỗi vào lần save terminal.
                fault.armed=false;
                var finalWriter=checking.games().loadAdventure(signed,id).writer();
                var waiting=shortWait();
                var contender=waiting.games().loadAdventure(waiting.login(player.name(),password),rival.writer().id());
                fault.beforeCommit=()->assertEquals(1205,assertThrows(SQLException.class,
                        ()->contender.writer().save(rival.game().archive())).getErrorCode());
                fault.armed=true;
                receipt=finalWriter.save(game.archive());
                var repeated=contender.writer().save(rival.game().archive());
                assertFalse(repeated.campaignCompleted() || repeated.chapterCompleted() || repeated.firstWin());
                assertEquals(0,repeated.gainedStars());
                assertEquals(0,contender.writer().progression().xp());
            } else receipt = opened.writer().save(game.archive());
            assertTrue(receipt.firstWin());
            assertEquals(3, receipt.gainedStars());
            assertEquals(stage.stage().slot() % 6 == 0, receipt.chapterCompleted());
            assertEquals(stage.stage().slot() == 30, receipt.campaignCompleted());
            var balance = accounts.profile(who);
            assertEquals(receipt, opened.writer().save(game.archive()));
            assertEquals(game.archive(), games.replayAdventure(who, id));
            assertThrows(SQLException.class, () -> games.loadAdventure(who, id));
            assertEquals(balance, accounts.profile(who));
            assertEquals(140L * stage.stage().slot(), balance.gold());
            assertEquals(Math.min(stage.stage().slot() + 1, 30),
                    games.campaign(who).stream().filter(Campaign.Progress::unlocked).count());
        }
        var progress = accounts.progression().overview(who);
        assertEquals(90, progress.stars());
        assertEquals(30, progress.stages());
        assertEquals(5L, accounts.transaction(who, false, (c, owner) ->
                com.minefield.dao.ProgressionDao.achievementMetrics(c, owner, progress.level().level())
                        .get(com.minefield.dao.ProgressionDao.Metric.CHAPTERS)).longValue());
        assertEquals(30L * (100+3*25) + 5*150 + 350, progress.level().xp());
    }

    @Test
    void adventureArchiveOpensInFreshJvmAndRejectsOtherOwnerAndOldRevision() throws Exception {
        var a = start(0);
        var second = createPlayer();
        String id = a.writer().id();
        var stale = accounts.games().loadAdventure(player.session(), id);
        walk(a.game(), path(a.game()).subList(0, 2), 50);
        a.game().act(PAUSE, null, a.game().elapsed());
        a.writer().save(a.game().archive());
        assertThrows(SQLException.class, () -> stale.writer().save(stale.game().archive()));
        assertThrows(SQLException.class, () -> accounts.games().loadAdventure(second.session(), id));
        assertThrows(SQLException.class, () -> accounts.games().replayAdventure(second.session(), id));
        assertEquals("MYSQL_ADVENTURE_REOPEN_OK", child(Reopened.class, player.name(), id));
    }

    @Test
    void abruptJvmStopBeforeCommitRollsBackAndAfterCommitSurvives() throws Exception {
        var opened = injured();
        purchase("heal");
        String id = opened.writer().id();
        var before = opened.game().archive();
        assertEquals("MYSQL_ADVENTURE_CRASH_READY", child(Crash.class, player.name(), id, "before"));
        assertEquals(before, accounts.games().loadAdventure(player.session(), id).game().archive());
        assertEquals(1, stock("heal"));
        assertEquals(0, number("SELECT COUNT(*) FROM item_usage_logs WHERE user_id=?", player.id()));

        assertEquals("MYSQL_ADVENTURE_CRASH_READY", child(Crash.class, player.name(), id, "after"));
        assertEquals(3, accounts.games().loadAdventure(player.session(), id).game().hp());
        assertEquals(0, stock("heal"));
        assertEquals(1, number("SELECT COUNT(*) FROM item_usage_logs WHERE user_id=?", player.id()));
    }

    private String child(Class<?> entry, String... args) throws Exception {
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Dminefield.mysql.config=" + System.getProperty("minefield.mysql.config", "config/migration.local.properties"),
                "-cp", System.getProperty("surefire.test.class.path", System.getProperty("java.class.path")),
                entry.getName()));
        command.addAll(List.of(args));
        var child = new ProcessBuilder(command).redirectErrorStream(true).start();
        try {
            try (var input = child.getOutputStream()) {
                input.write((new String(password) + "\n").getBytes(StandardCharsets.UTF_8));
            }
            assertTrue(child.waitFor(20, TimeUnit.SECONDS));
            String output = new String(child.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
            assertEquals(0, child.exitValue(), output);
            return output;
        } finally {
            if (child.isAlive()) child.destroyForcibly();
        }
    }

    @Test
    void twoVictoriesShareOnlyOneFirstWinAndKeepVersionBest() throws Exception {
        var a = start(0);
        var other = new AccountService(factory, clock);
        var signed = other.login(player.name(), password);
        var b = other.games().startAdventure(signed, a.game().level());
        walk(a.game(), path(a.game()), 100);
        walk(b.game(), path(b.game()), 200);
        var receipts = race(() -> a.writer().save(a.game().archive()), () -> b.writer().save(b.game().archive()));
        assertEquals(1, receipts.stream().filter(Campaign.Completion::firstWin).count());
        assertEquals(3, receipts.stream().mapToInt(Campaign.Completion::gainedStars).sum());
        var first = accounts.games().campaign(player.session()).get(0);
        assertEquals(2, first.wins());
        assertEquals(3, first.stars());
        assertEquals(a.game().elapsed(), first.bestMs());
        assertEquals(140, accounts.shop().balance(player.session()));
        assertEquals(2, number("SELECT COUNT(*) FROM reward_claims WHERE user_id=?", player.id()));
    }


    @Test
    void newActiveLayoutKeepsOldSavesAndSplitsRecordsWithoutPayingFirstWinAgain() throws Exception {
        var first = start(0);
        walk(first.game(), List.of(SOUTH, SOUTH, EAST, EAST, WEST, WEST, NORTH, NORTH), 50);
        walk(first.game(), path(first.game()), 100);
        var firstReceipt = first.writer().save(first.game().archive());
        assertEquals(1, firstReceipt.stars());
        assertEquals(100, accounts.shop().balance(player.session()));

        var oldSlot = start(0);
        walk(oldSlot.game(), path(oldSlot.game()).subList(0, 2), 50);
        oldSlot.writer().save(oldSlot.game().archive());
        var oldLevel = oldSlot.game().level();
        long oldId = number("SELECT id FROM adventure_levels WHERE level_key=? AND version=? AND active=1",
                oldLevel.id(), oldLevel.version());
        int version = oldLevel.version() + 1000;
        var variantJson = GameDao.JSON.toJsonTree(oldLevel).getAsJsonObject();
        variantJson.addProperty("version", version);
        try (var c = fixture()) {
            c.setAutoCommit(false);
            try {
                GameDao.update(c, """
                        INSERT INTO adventure_levels(world_id,level_key,version,position,name,map_json,active)
                        SELECT world_id,level_key,?,position,name,?,0 FROM adventure_levels WHERE id=?
                        """, version, GameDao.JSON.toJson(variantJson), oldId);
                long id = Long.parseLong(scalar(c, "SELECT id FROM adventure_levels WHERE level_key=? AND version=?",
                        oldLevel.id(), version));
                testLayouts.add(id);
                GameDao.update(c, "UPDATE adventure_levels SET active=0 WHERE id=?", oldId);
                GameDao.update(c, "UPDATE adventure_levels SET active=1 WHERE id=?", id);
                c.commit();
                var variant = accounts.games().campaign(player.session()).get(0);
                assertEquals(version, variant.stage().level().version());
                assertNull(variant.bestMs());
                assertNull(variant.bestMoves());
                assertEquals(oldSlot.game().archive(),
                        accounts.games().loadAdventure(player.session(), oldSlot.writer().id()).game().archive());
                assertEquals(oldLevel,
                        accounts.games().replayAdventure(player.session(), first.writer().id()).level());
                var other = accounts.games().startAdventure(player.session(), variant.stage().level());
                walk(other.game(), path(other.game()), 300);
                var rival=shortWait();
                var signed=rival.login(player.name(),password);
                var retry=rival.games().startAdventure(signed,variant.stage().level());
                walk(retry.game(),path(retry.game()),500);
                var probe=new MySqlCommitProbe(this::fixture,true,false);
                probe.armed=false;
                var service=new AccountService(probe,clock);
                var checking=service.games().loadAdventure(service.login(player.name(),password),other.writer().id());
                probe.beforeCommit=()->assertEquals(1205,assertThrows(SQLException.class,
                        ()->retry.writer().save(retry.game().archive())).getErrorCode());
                probe.armed=true;
                var receipt=checking.writer().save(other.game().archive());
                assertEquals(0,retry.writer().save(retry.game().archive()).gainedStars());
                assertFalse(receipt.firstWin());
                assertEquals(2, receipt.gainedStars());
                assertEquals(140, accounts.shop().balance(player.session()));
                assertEquals(other.game().elapsed(), accounts.games().campaign(player.session()).get(0).bestMs());

                var worse = accounts.games().startAdventure(player.session(), variant.stage().level());
                walk(worse.game(), List.of(SOUTH, SOUTH, EAST, EAST, WEST, WEST, NORTH, NORTH), 350);
                walk(worse.game(), path(worse.game()), 350);
                assertEquals(0, worse.writer().save(worse.game().archive()).gainedStars());
                assertEquals(3, accounts.games().campaign(player.session()).get(0).stars());
                assertEquals(140, accounts.shop().balance(player.session()));
            } finally {
                c.rollback();
                if (!testLayouts.isEmpty()) {
                    GameDao.update(c, "UPDATE adventure_levels SET active=0 WHERE id=?", testLayouts.get(0));
                    GameDao.update(c, "UPDATE adventure_levels SET active=1 WHERE id=?", oldId);
                    c.commit();
                }
            }
        }
    }

    @Test
    void legacyTrialWinReplaysWithoutOfficialProgression() throws Exception {
        var opened = trial();
        walk(opened.game(), List.of(EAST, EAST), 1);
        assertEquals(Board.State.WON, opened.game().state());
        assertNull(opened.writer().save(opened.game().archive()));
        assertEquals(opened.game().archive(),
                accounts.games().replayAdventure(player.session(), opened.writer().id()));
        assertEquals(0, accounts.shop().balance(player.session()));
        var progress = accounts.progression().overview(player.session());
        assertEquals(0, progress.level().xp());
        assertEquals(0, progress.stars());
        assertEquals(0, progress.stages());
    }

    @Test
    void purchaseRacePriceCheckAndDuplicateLedgerIdAreAtomic() throws Exception {
        earn(player, 100);
        var other = new AccountService(factory, clock);
        var signed = other.login(player.name(), password);
        var a = new Purchase(UUID.randomUUID(), "heal", 1, 100);
        var b = new Purchase(UUID.randomUUID(), "heal", 1, 100);
        var results = race(() -> buy(accounts, player.session(), a), () -> buy(other, signed, b));
        assertTrue(results.contains("OK"));
        assertTrue(results.contains("shop.insufficient"));
        Purchase committed = results.get(0).equals("OK") ? a : b;
        assertEquals(20, accounts.shop().buy(player.session(), committed).gold());
        assertEquals(1, stock("heal"));
        var bOwner = createPlayer();
        earn(bOwner, 100);
        assertEquals("shop.duplicate", buy(accounts, bOwner.session(), committed));
        assertEquals(120, accounts.shop().balance(bOwner.session()));
        assertEquals(0, number("SELECT COUNT(*) FROM user_inventory WHERE user_id=?", bOwner.id()));

        try (var quote = fixture()) {
            var executor = Executors.newSingleThreadExecutor();
            quote.setAutoCommit(false);
            try {
                assertEquals(1, GameDao.update(quote, "UPDATE shop_items SET price=101 WHERE item_code='heal' AND price=100"));
                var stale = executor.submit(() -> buy(accounts, bOwner.session(),
                        new Purchase(UUID.randomUUID(), "heal", 1, 100)));
                quote.commit();
                assertEquals("shop.changed", stale.get(10, TimeUnit.SECONDS));
                assertEquals(1, GameDao.update(quote, "UPDATE shop_items SET active=0 WHERE item_code='heal' AND active=1"));
                quote.commit();
                assertEquals("shop.unavailable", buy(accounts, bOwner.session(),
                        new Purchase(UUID.randomUUID(), "heal", 1, 101)));
            } finally {
                quote.rollback();
                GameDao.update(quote, "UPDATE shop_items SET price=100,active=1 WHERE item_code='heal' AND price=101");
                quote.commit();
                executor.shutdownNow();
            }
        }
        assertEquals(120, accounts.shop().balance(bOwner.session()));
        assertEquals(1, accounts.shop().history(player.session(), 0).entries().stream().filter(e -> !e.reward()).count());
    }

    @ParameterizedTest
    @EnumSource(AdventureEngine.Item.class)
    void eachConsumableCommitsEffectJournalAndStockExactlyOnce(AdventureEngine.Item item) throws Exception {
        String code = item == AdventureEngine.Item.EXTRA_TIME ? "extra-time" : item.name().toLowerCase(Locale.ROOT);
        var a = trial();
        if (item == AdventureEngine.Item.HEAL) {
            var full = a.writer().itemRequest(item, UUID.randomUUID(), -1);
            assertEquals("adv.item.full", assertThrows(AccountService.Rejected.class,
                    () -> a.writer().useItem(full, a.game().archive(), 0)).getMessage());
            assertTrue(a.game().act(MOVE, EAST, 5));
            assertEquals(2, a.game().hp());
            a.writer().save(a.game().archive());
        }
        if (item == AdventureEngine.Item.UNDO) {
            assertTrue(a.game().act(MOVE, SOUTH, 5));
            a.writer().save(a.game().archive());
        }
        purchase(code);
        var before = a.game().archive();
        var bad = a.writer().itemRequest(item, UUID.randomUUID(), 4);
        assertEquals("adv.item.invalid", assertThrows(AccountService.Rejected.class,
                () -> a.writer().useItem(bad, before, 10)).getMessage());
        assertEquals(1, stock(code));
        var request = a.writer().itemRequest(item, UUID.randomUUID(), -1);
        var probe=new MySqlCommitProbe(this::fixture,true,false);
        probe.armed=false;
        var replaying=new AccountService(probe,clock);
        var signed=replaying.login(player.name(),password);
        var detached=replaying.games().loadAdventure(signed,a.writer().id());
        probe.armed=true;
        var used=detached.writer().useItem(request,before,10);
        assertFalse(probe.armed);
        assertEquals(0, used.owned());
        assertEquals(Map.of(item, 1), used.game().result().itemsUsed());
        assertEquals(item == AdventureEngine.Item.HEAL ? 2 : 3, used.game().archive().format());
        assertEquals(before, a.game().archive());
        assertEquals(used.game().archive(), a.writer().useItem(request, before, 10).game().archive());
        assertEquals(used.game().archive(), accounts.games().loadAdventure(player.session(), a.writer().id()).game().archive());
        assertEquals(used.game().archive(), accounts.games().replayAdventure(player.session(), a.writer().id()));
        assertEquals(1, number("SELECT count(*) FROM item_usage_logs WHERE user_id=?", player.id()));
    }

    @Test
    void snapshotFailureRollsBackUsageAndTwoWritersContestLastPotion() throws Exception {
        var a = injured();
        var b = injured();
        purchase("heal");
        var snapshot = a.game().archive();
        var operation = a.writer().itemRequest(AdventureEngine.Item.HEAL, UUID.randomUUID(), -1);
        String constraint = "mf3b_" + UUID.randomUUID().toString().replace("-", "");
        try (var c = fixture(); var s = c.createStatement()) {
            // CHECK chỉ kiểm UUID của fixture, lỗi sau khi log và lượt đã được ghi.
            s.executeUpdate("ALTER TABLE saved_games ADD CONSTRAINT " + constraint
                    + " CHECK(session_id<>'" + a.writer().id() + "' OR revision<=" + operation.expectedRevision() + ")");
            try {
                SQLException error = assertThrows(SQLException.class,
                        () -> a.writer().useItem(operation, snapshot, 100));
                assertEquals(3819, error.getErrorCode());
                assertEquals(snapshot, a.game().archive());
                assertEquals(snapshot, accounts.games().loadAdventure(player.session(), a.writer().id()).game().archive());
                assertEquals(1, stock("heal"));
                assertEquals(0, number("SELECT COUNT(*) FROM item_usage_logs WHERE user_id=?", player.id()));
            } finally {
                s.executeUpdate("ALTER TABLE saved_games DROP CHECK " + constraint);
            }
        }
        var other = new AccountService(factory, clock);
        var copy = other.games().loadAdventure(other.login(player.name(), password), b.writer().id());
        var results = race(() -> use(a, operation), () -> use(copy,
                copy.writer().itemRequest(AdventureEngine.Item.HEAL, UUID.randomUUID(), -1)));
        assertTrue(results.contains("OK"));
        assertTrue(results.contains("adv.item.empty"));
        assertEquals(0, stock("heal"));
        assertEquals(1, number("SELECT COUNT(*) FROM item_usage_logs WHERE user_id=?", player.id()));
    }

    @Test
    void duplicateUsageIdAcrossSessionsRestoresInventoryOnRollback() throws Exception {
        var a = injured();
        var b = injured();
        earn(player, 200);
        accounts.shop().buy(player.session(), new Purchase(UUID.randomUUID(), "heal", 2, 100));
        UUID token = UUID.randomUUID();
        var before = b.game().archive();
        assertEquals("OK", use(a, a.writer().itemRequest(AdventureEngine.Item.HEAL, token, -1)));
        assertEquals("adv.item.duplicate", use(b, b.writer().itemRequest(AdventureEngine.Item.HEAL, token, -1)));
        assertEquals(1, stock("heal"));
        assertEquals(before, accounts.games().loadAdventure(player.session(), b.writer().id()).game().archive());
    }

    @Test
    void cosmeticsRequireOwnershipAndSurviveAnotherAccountService() throws Exception {
        assertEquals("shop.equipDenied", assertThrows(AccountService.Rejected.class,
                () -> accounts.shop().equip(player.session(), "theme-dusk", true)).getMessage());
        purchase("outfit-ranger");
        purchase("theme-dusk");
        long balance = accounts.shop().balance(player.session());
        accounts.shop().equip(player.session(), "outfit-ranger", true);
        accounts.shop().equip(player.session(), "theme-dusk", true);
        var reopened = new AccountService(factory, clock);
        var signed = reopened.login(player.name(), password);
        assertEquals(2, reopened.shop().overview(signed).items().stream().filter(i -> i.equipped()).count());
        assertEquals(balance, reopened.shop().equip(signed, "theme-dusk", false).gold());
        assertEquals(1, stock("theme-dusk"));
        var other = createPlayer();
        assertThrows(AccountService.Rejected.class, () -> accounts.shop().equip(other.session(), "outfit-ranger", true));
    }

    @Test
    void boardRewardsModesAndDailyReplayUseRealProgression() throws Exception {
        var classic = board(GameMode.CLASSIC);
        var writer = accounts.games().writer(player.session(), classic);
        classic.execute(GameRun.Command.OPEN, 4, 4);
        writer.save(classic.archive());
        var loaded = accounts.games().load(player.session(), classic.header().id());
        solve(loaded.game());
        var win = loaded.writer().save(loaded.game().archive());
        assertEquals(60, win.gold());
        assertEquals(60, win.xp());
        assertTrue(win.unlocked().stream().anyMatch(a -> a.code().equals("classic-1")));
        assertNull(loaded.writer().save(loaded.game().archive()));
        assertEquals(loaded.game().archive(), accounts.games().replay(player.session(), classic.header().id()));
        assertEquals(60, accounts.profile(player.session()).xp());
        assertEquals(90, victory(player, GameMode.NO_GUESS).xp());
        assertEquals(85, victory(player, GameMode.TIME_ATTACK).xp());
        assertEquals(0, victory(player, GameMode.CUSTOM).xp());
        assertEquals(0, victory(player, GameMode.TRAINING).xp());
        Clock dailyClock = isolatedDaily();
        var preset = new BoardConfig(9, 9, 10, 0, true, false);
        for (int i = 0; i < 2; i++) {
            var daily = accounts.games().daily(player.session(), dailyClock, preset);
            solve(daily.game());
            var outcome = daily.writer().save(daily.game().archive());
            assertEquals(i == 0 ? 120 : 0, outcome.gold());
            assertEquals(i == 0 ? 145 : 0, outcome.xp());
        }
        assertEquals(1, accounts.games().streak(player.session(), dailyClock));
        assertEquals(55, accounts.progression().overview(player.session()).achievements().size());
        for (int level=2;level<=50;level++)
            assertEquals(level, PlayerLevel.from(50L*level*(level-1)).level());
    }

    @Test
    void oldMissionRuleAndCompletedClaimSurviveDayAndWeekBoundary() throws Exception {
        var progression = accounts.progression();
        var reopened = new AccountService(factory, clock);
        var signed = reopened.login(player.name(), password);
        var overviews = race(() -> progression.overview(player.session()), () -> reopened.progression().overview(signed));
        var before = overviews.get(0);
        assertEquals(before.missions(), overviews.get(1).missions());
        assertEquals(6, before.missions().size());
        assertEquals(6, number("SELECT COUNT(*) FROM user_missions WHERE user_id=?", player.id()));
        assertEquals(LocalDate.parse("2026-11-23"), before.missions().stream()
                .filter(m -> m.period() == Period.WEEK).findFirst().orElseThrow().start());
        var mission = before.missions().stream().filter(m -> m.code().equals("day-logic")).findFirst().orElseThrow();
        assertThrows(AccountService.Rejected.class,
                () -> progression.claimMission(player.session(), mission.code(), mission.start()));
        assertTrue(victory(player, GameMode.NO_GUESS).advanced().stream().anyMatch(m -> m.code().equals(mission.code())
                && m.state().equals("COMPLETE")));
        try (var c = fixture()) {
            String original = scalar(c, "SELECT rule_json FROM missions WHERE code=?", mission.code());
            try {
                GameDao.update(c, "UPDATE missions SET rule_json=JSON_SET(rule_json,'$.gold',900) WHERE code=?", mission.code());
                clock.set("2026-11-29T17:00:00Z");
                var next = progression.overview(player.session());
                assertEquals(LocalDate.parse("2026-11-30"), next.today());
                assertTrue(next.missions().stream().allMatch(m -> m.start().equals(next.today())));
                var receipts = race(() -> claimMission(accounts, player.session(), mission),
                        () -> claimMission(reopened, signed, mission));
                assertTrue(receipts.contains("OK"));
                assertTrue(receipts.contains("progress.unavailable"));
                assertEquals(mission.rule().gold(), number("SELECT gold FROM reward_claims WHERE user_id=? AND event_key=?",
                        player.id(), mission.event()));
                assertEquals(mission.rule().xp(), number("SELECT xp FROM reward_claims WHERE user_id=? AND event_key=?",
                        player.id(), mission.event()));
                assertTrue(progression.missionHistory(player.session(), 0).rows().stream()
                        .anyMatch(m -> m.event().equals(mission.event()) && m.state().equals("CLAIMED")));
            } finally {
                GameDao.update(c, "UPDATE missions SET rule_json=? WHERE code=?", original, mission.code());
            }
        }
        assertEquals(13, number("SELECT COUNT(*) FROM missions"));
    }

    @Test
    void onlyOneAchievementClaimSurvivesAndOverflowRollsItBack() throws Exception {
        victory(player, GameMode.CLASSIC);
        var a = achievement("wins-1");
        assertNotNull(a.unlockedAt());
        assertDoesNotThrow(() -> Instant.parse(a.unlockedAt()));
        setXp(Long.MAX_VALUE);
        assertThrows(SQLException.class, () -> accounts.progression().claimAchievement(player.session(), a.code()));
        assertEquals(0, number("SELECT COUNT(*) FROM reward_claims WHERE user_id=? AND event_key=?",
                player.id(), "achievement:" + a.code()));
        assertEquals(60, accounts.shop().balance(player.session()));
        setXp(60);
        var reopened = new AccountService(factory, clock);
        var signed = reopened.login(player.name(), password);
        var results = race(() -> claimAchievement(accounts, player.session(), a.code()),
                () -> claimAchievement(reopened, signed, a.code()));
        assertTrue(results.contains("OK"));
        assertTrue(results.contains("progress.unavailable"));
        assertEquals(60 + a.rule().xp(), reopened.profile(signed).xp());
        assertEquals(60 + a.rule().gold(), reopened.profile(signed).gold());
        assertTrue(achievement("wins-1").claimed());
        assertTrue(accounts.progression().rewardHistory(player.session(), 0).rows().stream()
                .anyMatch(r -> r.event().equals("achievement:" + a.code())));
    }

    @Test
    void progressionFailureUndoesTerminalAdventureGoldAndUnlock() throws Exception {
        var opened = start(0);
        String id = opened.writer().id();
        walk(opened.game(), path(opened.game()), 500);
        setXp(Long.MAX_VALUE);
        assertThrows(SQLException.class, () -> opened.writer().save(opened.game().archive()));
        assertEquals(Board.State.PLAYING, accounts.games().loadAdventure(player.session(), id).game().state());
        assertEquals(0, accounts.games().campaign(player.session()).get(0).wins());
        assertFalse(accounts.games().campaign(player.session()).get(1).unlocked());
        assertEquals(0, accounts.shop().balance(player.session()));
        assertEquals(0, number("SELECT COUNT(*) FROM reward_claims WHERE user_id=?", player.id()));
        setXp(0);
        assertTrue(opened.writer().save(opened.game().archive()).firstWin());
        assertEquals(140, accounts.shop().balance(player.session()));
        assertTrue(accounts.games().campaign(player.session()).get(1).unlocked());
    }

    @Test
    void boardRewardOverflowLeavesSaveSlotAndRevisionIntact() throws Exception {
        var run = board(GameMode.CLASSIC);
        run.execute(GameRun.Command.OPEN, 4, 4);
        var writer = accounts.games().writer(player.session(), run);
        var before = run.archive();
        writer.save(before);
        solve(run);
        setXp(Long.MAX_VALUE);
        assertThrows(SQLException.class, () -> writer.save(run.archive()));
        assertEquals(before, accounts.games().load(player.session(), run.header().id()).game().archive());
        assertEquals(0, accounts.shop().balance(player.session()));
        assertEquals(0, number("SELECT COUNT(*) FROM reward_claims WHERE user_id=?", player.id()));
        assertEquals(0, number("SELECT COUNT(*) FROM user_achievements WHERE user_id=?", player.id()));
        setXp(0);
        var success = writer.save(run.archive());
        assertEquals(60, success.gold());
        assertEquals(60, success.xp());
        assertNull(writer.save(run.archive()));
    }

    @Test void mismatchedBoardSnapshotCannotReplaceCommittedSlot() throws Exception {
        var game=board(GameMode.CLASSIC);
        var writer=accounts.games().writer(player.session(),game);
        var before=game.archive();
        writer.save(before);
        game.execute(GameRun.Command.OPEN,0,0);
        var current=game.archive();
        var mixed=new GameRun.Archive(current.header(),current.moves(),before.current(),current.rankReason());
        assertThrows(SQLException.class,()->writer.save(mixed));
        assertEquals(before,accounts.games().load(player.session(),game.header().id()).game().archive());
        writer.save(current);
    }

    @Test void mismatchedAdventureSnapshotCannotReplaceCommittedSlot() throws Exception {
        var opened=injured();
        var before=opened.game().archive();
        assertTrue(opened.game().act(PAUSE,null,opened.game().elapsed()));
        var current=opened.game().archive();
        var mixed=new AdventureEngine.Archive(current.format(),current.level(),current.turns(),before.snapshot());
        assertThrows(SQLException.class,()->opened.writer().save(mixed));
        assertEquals(before,accounts.games().loadAdventure(player.session(),opened.writer().id()).game().archive());
        opened.writer().save(current);
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings={"mission","claim"})
    void failedProgressionStepLeavesArchiveAndAllReceiptsRetryable(String step) throws Exception {
        var session=player.session();
        accounts.progression().overview(session);
        var game=board(GameMode.NO_GUESS);
        var writer=accounts.games().writer(session,game);
        var before=game.archive();
        writer.save(before);
        solve(game);
        boolean mission=step.equals("mission");
        String table=mission?"user_missions":"reward_claims";
        String condition=mission?"progress=0":"xp=0";
        String key="mf4_"+UUID.randomUUID().toString().replace("-","");
        try(var c=fixture();var ddl=c.createStatement()) {
            ddl.executeUpdate("ALTER TABLE "+table+" ADD CONSTRAINT "+key+
                    " CHECK(user_id<>"+player.id()+" OR "+condition+")");
            try {
                var failure=assertThrows(SQLException.class,()->writer.save(game.archive()));
                assertEquals(3819,failure.getErrorCode());
                assertEquals(before,accounts.games().replay(session,game.header().id()));
                assertEquals(0,number("SELECT COUNT(*) FROM reward_claims WHERE user_id=?",player.id()));
                assertEquals(0,accounts.profile(session).gold());
                assertEquals(0,accounts.profile(session).xp());
            } finally { ddl.executeUpdate("ALTER TABLE "+table+" DROP CHECK "+key); }
        }
        var result=writer.save(game.archive());
        assertEquals(90,result.xp());
        assertEquals(80,result.gold());
        assertNull(writer.save(game.archive()));
    }

    @Test void twoPaidVictoriesKeepBothXpAndGoldEntries() throws Exception {
        var first=board(GameMode.CLASSIC);
        var second=board(GameMode.CLASSIC);
        solve(first);
        solve(second);
        var limited=shortWait();
        var competing=limited.games().writer(limited.login(player.name(),password),second);
        var probe=new MySqlCommitProbe(this::fixture,true,false);
        var service=new AccountService(probe,clock);
        var writer=service.games().writer(service.login(player.name(),password),first);
        probe.beforeCommit=()->assertEquals(1205,assertThrows(SQLException.class,
                ()->competing.save(second.archive())).getErrorCode());
        assertEquals(60,writer.save(first.archive()).xp());
        assertEquals(60,competing.save(second.archive()).xp());
        var after=accounts.profile(player.session());
        assertEquals(120,after.xp());
        assertEquals(120,after.gold());
        assertEquals(4,number("SELECT COUNT(*) FROM reward_claims WHERE user_id=?",player.id()));
        assertEquals(120,number("SELECT SUM(xp) FROM reward_claims WHERE user_id=?",player.id()));
        assertEquals(120,number("SELECT SUM(gold) FROM reward_claims WHERE user_id=?",player.id()));
    }

    @Test void conflictingItemCommitsOnlyOneOfTwoRequestedEffects() throws Exception {
        var left=injured();
        var right=injured();
        purchase("heal");
        var probe=new MySqlCommitProbe(this::fixture,true,false);
        var service=new AccountService(probe,clock);
        probe.armed=false;
        var first=service.games().loadAdventure(service.login(player.name(),password),left.writer().id());
        var limited=shortWait();
        var other=limited.games().loadAdventure(limited.login(player.name(),password),right.writer().id());
        var a=first.writer().itemRequest(AdventureEngine.Item.HEAL,UUID.randomUUID(),-1);
        var b=other.writer().itemRequest(AdventureEngine.Item.HEAL,UUID.randomUUID(),-1);
        var before=other.game().archive();
        probe.beforeCommit=()->assertEquals(1205,assertThrows(SQLException.class,
                ()->other.writer().useItem(b,before,100)).getErrorCode());
        probe.armed=true;
        assertEquals(3,first.writer().useItem(a,first.game().archive(),100).game().hp());
        assertEquals("adv.item.empty",assertThrows(AccountService.Rejected.class,()->other.writer().useItem(b,before,100)).getMessage());
        assertEquals(before,accounts.games().replayAdventure(player.session(),right.writer().id()));
        assertEquals(0,stock("heal"));
        assertEquals(1,number("SELECT COUNT(*) FROM item_usage_logs WHERE user_id=?",player.id()));
        assertEquals(1,number("SELECT COUNT(*) FROM transactions WHERE user_id=? AND item_code='heal'",player.id()));
    }

    private AccountService shortWait() {
        return new AccountService(()->{
            var c=fixture();
            try { GameDao.update(c,"SET SESSION innodb_lock_wait_timeout=1"); return c; }
            catch(SQLException failure) { c.close(); throw failure; }
        },clock);
    }

    private Player createPlayer() throws Exception {
        String name = "mf3b_" + UUID.randomUUID().toString().substring(0, 18);
        accounts.create(name, password, false);
        var session = accounts.login(name, password);
        var p = new Player(name, accounts.transaction(session, false, (c, owner) -> owner), session);
        players.add(p);
        return p;
    }

    private GameService.AdventureOpened start(int index) throws Exception {
        return accounts.games().startAdventure(player.session(), Campaign.route().get(index).level());
    }

    private GameService.AdventureOpened trial() throws Exception {
        var level = new AdventureLevel(1, "item-fixture", 1, 1, "Thử", "Fixture", 2, 3, List.of("S*X", "T.."),
                3, 1, 0, 60, 1, Map.of(AdventureLevel.Goal.EXIT, 1), Map.of(), Map.of(), 5, "fixture", "test");
        var run = new AdventureEngine(level);
        String id = UUID.randomUUID().toString();
        accounts.transaction(player.session(), true, (c, owner) -> {
            AdventureDao.write(c, owner, id, run.archive(), 0, 0);
            return null;
        });
        return accounts.games().loadAdventure(player.session(), id);
    }

    private GameService.AdventureOpened injured() throws Exception {
        var a = trial();
        assertTrue(a.game().act(MOVE, EAST, 5));
        assertEquals(2, a.game().hp());
        a.writer().save(a.game().archive());
        return a;
    }

    private static List<AdventureLevel.Direction> path(AdventureEngine game) {
        return LevelValidator.threeStars(game.level(), 100000, 3000, () -> false).path();
    }

    private static void walk(AdventureEngine run, List<AdventureLevel.Direction> directions, long pace) {
        for (var dir : directions) assertTrue(run.act(MOVE, dir, run.elapsed() + pace));
    }

    private GameRun board(GameMode mode) {
        return new GameRun(mode, "BEGINNER", new Board(new BoardConfig(9, 9, 10, seed++, true, false)), false, null,
                mode == GameMode.TIME_ATTACK ? 90_000 : 0);
    }

    private ProgressionService.Change victory(Player p, GameMode mode) throws SQLException {
        var run = board(mode);
        solve(run);
        assertEquals(Board.State.WON, run.board().state());
        return accounts.games().writer(p.session(), run).save(run.archive());
    }

    private static void solve(GameRun run) {
        if (run.board().state() == Board.State.READY) run.execute(GameRun.Command.OPEN, 4, 4);
        var cfg = run.board().config();
        BitSet mines = BitSet.valueOf(Base64.getDecoder().decode(run.archive().current().layout()));
        for (int i = 0; i < cfg.rows() * cfg.cols() && run.board().state() == Board.State.PLAYING; i++)
            if (!mines.get(i)) run.execute(GameRun.Command.OPEN, i / cfg.cols(), i % cfg.cols());
    }

    private void earn(Player p, long gold) throws SQLException {
        while (accounts.shop().balance(p.session()) < gold) assertEquals(60, victory(p, GameMode.CLASSIC).gold());
    }

    private void purchase(String code) throws SQLException {
        long price = accounts.shop().overview(player.session()).items().stream()
                .filter(i -> i.code().equals(code)).findFirst().orElseThrow().price();
        earn(player, price);
        accounts.shop().buy(player.session(), new Purchase(UUID.randomUUID(), code, 1, price));
    }

    private long stock(String item) throws SQLException {
        return number("SELECT COALESCE(MAX(quantity),0) FROM user_inventory WHERE user_id=? AND item_code=?", player.id(), item);
    }

    private void setXp(long xp) throws SQLException {
        try (var c = fixture()) {
            GameDao.update(c, "UPDATE user_profiles SET xp=? WHERE user_id=?", xp, player.id());
        }
    }

    private com.minefield.dao.ProgressionDao.Achievement achievement(String code) throws SQLException {
        return accounts.progression().overview(player.session()).achievements().stream()
                .filter(a -> a.code().equals(code)).findFirst().orElseThrow();
    }

    private Clock isolatedDaily() throws SQLException {
        try (var c = fixture()) {
            for (int i = 0; i < 20; i++) {
                LocalDate day = LocalDate.of(2120, 1, 1).plusDays(ThreadLocalRandom.current().nextInt(3000));
                if ("0".equals(scalar(c, "SELECT COUNT(*) FROM daily_challenges WHERE day=?", day))) {
                    testDays.add(day);
                    return Clock.fixed(day.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);
                }
            }
        }
        throw new SQLException("No available Daily test date");
    }

    private static String buy(AccountService service, AccountService.Session session, Purchase p) throws SQLException {
        try { service.shop().buy(session, p); return "OK"; }
        catch (AccountService.Rejected e) { return e.getMessage(); }
    }

    private static String use(GameService.AdventureOpened a, AdventureEngine.ItemRequest request) throws SQLException {
        try { a.writer().useItem(request, a.game().archive(), 100); return "OK"; }
        catch (AccountService.Rejected e) { return e.getMessage(); }
    }

    private static String claimAchievement(AccountService service, AccountService.Session session, String code) throws SQLException {
        try { service.progression().claimAchievement(session, code); return "OK"; }
        catch (AccountService.Rejected e) { return e.getMessage(); }
    }

    private static String claimMission(AccountService service, AccountService.Session session,
            com.minefield.dao.ProgressionDao.Mission mission) throws SQLException {
        try { service.progression().claimMission(session, mission.code(), mission.start()); return "OK"; }
        catch (AccountService.Rejected e) { return e.getMessage(); }
    }

    private static <T> List<T> race(Callable<T> first, Callable<T> second) throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var go = new CountDownLatch(1);
        try {
            var a = pool.submit(() -> { go.await(); return first.call(); });
            var b = pool.submit(() -> { go.await(); return second.call(); });
            go.countDown();
            return List.of(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
    }

    private long number(String sql, Object... args) throws SQLException {
        try (var c = fixture()) { return Long.parseLong(scalar(c, sql, args)); }
    }

    private static String scalar(Connection c, String sql, Object... args) throws SQLException {
        try (var q = GameDao.query(c, sql, args); var row = q.executeQuery()) {
            assertTrue(row.next());
            return row.getString(1);
        }
    }

    public static class Reopened {
        public static void main(String[] args) throws Exception {
            var factory = new MySqlConnectionFactory(MySqlConfig.load(), true);
            if (!"minefield_adventure_test".equals(factory.schema())) throw new IllegalStateException("Test schema required");
            var service = new AccountService(factory);
            var in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
            var p = service.login(args[0], in.readLine().toCharArray());
            var a = service.games().loadAdventure(p, args[1]);
            if (!a.writer().id().equals(args[1]) || a.game().state() != Board.State.PAUSED
                    || a.game().archive().turns().size() != 3)
                throw new IllegalStateException("Archive restart mismatch");
            System.out.println("MYSQL_ADVENTURE_REOPEN_OK");
        }
    }

    public static class Crash {
        public static void main(String[] args) throws Exception {
            var factory = new MySqlConnectionFactory(MySqlConfig.load(), true);
            if (!"minefield_adventure_test".equals(factory.schema())) throw new IllegalStateException("Test schema required");
            try (var c = factory.open()) {
                if (!"jdbc:mysql://127.0.0.1:3306/minefield_adventure_test".equals(c.getMetaData().getURL())
                        || !"minefield_dev@127.0.0.1".equals(scalar(c, "SELECT CURRENT_USER()")))
                    throw new IllegalStateException("Unexpected MySQL fixture");
            }
            var service = new AccountService(factory);
            var in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
            var session = service.login(args[0], in.readLine().toCharArray());
            String id = args[1];
            var a = service.games().loadAdventure(session, id);
            var request = a.writer().itemRequest(AdventureEngine.Item.HEAL, UUID.randomUUID(), -1);
            if ("after".equals(args[2])) {
                a.writer().useItem(request, a.game().archive(), 100);
                stop();
            } else {
                service.transaction(session, true, (c, owner) -> {
                    var saved = AdventureDao.read(c, owner, id, true);
                    var game = AdventureEngine.restore(saved.archive());
                    if (!game.useItem(new AdventureEngine.ItemUse(request.eventId(), request.item(), -1), 100)
                            || !EconomyDao.consumeOne(c, owner, "heal")
                            || !EconomyDao.recordUsage(c, owner, id, "heal",
                                    new EconomyDao.ItemUsage(request, game.lastTurn())))
                        throw new SQLException("Invalid crash fixture");
                    AdventureDao.write(c, owner, id, game.archive(), saved.revision(), saved.archive().turns().size());
                    stop();
                    return null;
                });
            }
        }

        private static void stop() {
            System.out.println("MYSQL_ADVENTURE_CRASH_READY");
            System.out.flush();
            Runtime.getRuntime().halt(0);
        }
    }

    private static final class TestClock extends Clock {
        private Instant now;
        TestClock(String value) { set(value); }
        void set(String value) { now = Instant.parse(value); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return Clock.fixed(now, zone); }
        @Override public Instant instant() { return now; }
    }
}
