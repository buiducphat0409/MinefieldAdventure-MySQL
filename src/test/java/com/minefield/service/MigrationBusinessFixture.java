package com.minefield.service;

import static com.minefield.engine.GameRun.Command.ABANDON;
import static com.minefield.engine.GameRun.Command.OPEN;
import static org.junit.jupiter.api.Assertions.*;

import com.minefield.adventure.AdventureEngine;
import com.minefield.adventure.LevelValidator;
import com.minefield.audio.AudioSettings;
import com.minefield.dao.EconomyDao.Purchase;
import com.minefield.dao.GameDao;
import com.minefield.database.Database;
import com.minefield.database.DatabaseArchive;
import com.minefield.database.MySqlConnectionFactory;
import com.minefield.engine.Board;
import com.minefield.engine.BoardConfig;
import com.minefield.engine.GameMode;
import com.minefield.engine.GameRun;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.BitSet;
import java.util.UUID;

/** Dữ liệu kiểm thử đến từ Engine/Service. Không gán số dư hoặc tiến trình bằng SQL. */
public final class MigrationBusinessFixture {
    private static final String PLAYER = "migration-fixture-player";
    private static final String ADMIN = "migration-fixture-admin";
    private static final char[] PASSWORD = "only-for-migration-integration-fixture".toCharArray();
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-29T16:59:05.123456Z"), ZoneOffset.UTC);
    private static final AudioSettings AUDIO = new AudioSettings(true, false, 35, 45, 55);

    private MigrationBusinessFixture() {}

    public static Path snapshot(Path directory) throws Exception {
        Files.createDirectories(directory);
        try (var files = Files.list(directory)) {
            var existing = files.filter(p -> p.getFileName().toString().matches("minefield-.*\\.db")).toList();
            if (existing.size() == 1) return existing.get(0);
            if (!existing.isEmpty()) throw new IllegalStateException("Select a fixture directory with one snapshot");
        }
        Path active = Files.createTempDirectory(directory, "fixture-active-").resolve("source.db");
        var database = new Database(active);
        database.initialize();
        var accounts = new AccountService(database, CLOCK);
        AccountFixtures.admin(database, ADMIN, PASSWORD);
        accounts.create(PLAYER, PASSWORD, false);
        var admin = accounts.login(ADMIN, PASSWORD);
        var player = accounts.login(PLAYER, PASSWORD);
        accounts.update(player, "Đặng Ánh 🧭", "default");
        accounts.language(player, "en");
        accounts.lightMode(player, true);
        accounts.motion(player, AccountService.Motion.REDUCED);
        accounts.audio(player, AUDIO);
        var games = accounts.games();
        for (int i = 0; i < 3; i++) {
            var win = board(100L + i);
            solve(win);
            assertTrue(games.writer(player, win).save(win.archive()).gold() > 0);
            if (i == 0) accounts.admin().exclude(admin, win.header().id(), "Kiểm duyệt fixture");
        }
        var saved = board(104);
        saved.execute(OPEN, 0, 0);
        games.writer(player, saved).save(saved.archive());
        var lost = board(105);
        lost.execute(OPEN, 0, 0);
        int mine = mines(lost).nextSetBit(0);
        lost.execute(OPEN, mine / 9, mine % 9);
        assertEquals(Board.State.LOST, lost.board().state());
        games.writer(player, lost).save(lost.archive());
        var abandoned = board(106);
        abandoned.execute(ABANDON, -1, -1);
        games.writer(player, abandoned).save(abandoned.archive());

        var daily = games.daily(player, CLOCK, preset(0));
        solve(daily.game());
        daily.writer().save(daily.game().archive());
        var noGuess = new GameRun(GameMode.NO_GUESS, "BEGINNER", new Board(preset(107)), false, null, 0);
        solve(noGuess);
        games.writer(player, noGuess).save(noGuess.archive());
        var progress = accounts.progression();
        assertTrue(progress.claimAchievement(player, "classic-1").xp() > 0);
        var mission = progress.overview(player).missions().stream()
                .filter(m -> m.code().equals("day-logic") && m.state().equals("COMPLETE")).findFirst().orElseThrow();
        assertTrue(progress.claimMission(player, mission.code(), mission.start()).xp() > 0);
        var shop = accounts.shop();
        var shield = shop.overview(player).items().stream().filter(i -> i.code().equals("shield")).findFirst().orElseThrow();
        shop.buy(player, new Purchase(UUID.randomUUID(), shield.code(), 2, shield.price()));
        var source = games.campaign(player).get(0).stage().level();
        var finished = games.startAdventure(player, source);
        for (var step : LevelValidator.threeStars(source, 100_000, 3_000, () -> false).path())
            assertTrue(finished.game().act(AdventureEngine.Action.MOVE, step, finished.game().elapsed() + 50));
        assertTrue(finished.writer().save(finished.game().archive()).firstWin());
        var open = games.startAdventure(player, source);
        var token = open.writer().itemRequest(AdventureEngine.Item.SHIELD, UUID.randomUUID(), -1);
        assertEquals(1, open.writer().useItem(token, open.game().archive(), 20).owned());

        var editor = accounts.admin().adventure();
        var original = editor.catalog(admin).versions().stream().filter(v -> v.active() && v.slot() == 1)
                .findFirst().orElseThrow();
        var json = GameDao.JSON.toJsonTree(original.level()).getAsJsonObject();
        json.addProperty("nameEn", "Fixture version two");
        var draft = editor.save(admin, original, json.toString(), true, "Fixture layout revision");
        assertTrue(editor.validate(admin, draft, () -> false, phase -> {}).publishable());
        editor.publish(admin, editor.catalog(admin).versions().stream().filter(AdventureAdminService.Version::draft)
                .findFirst().orElseThrow(), "Fixture publication");
        var content = accounts.admin().content();
        var entry = content.shop(admin).stream().filter(i -> i.code().equals("shield")).findFirst().orElseThrow();
        var edit = entry.edit();
        content.editShop(admin, entry, new ContentAdminService.ShopEdit("Khiên kiểm thử", "Fixture shield",
                "Chặn một lần nổ mìn", "Blocks one mine hit", edit.price() + 1, edit.active()), "Fixture catalog edit");
        return new DatabaseArchive(database).backup(directory).path();
    }

    public static void verify(Path snapshot, MySqlConnectionFactory target) throws Exception {
        var sourceDb = new Database(snapshot);
        var original = new AccountService(sourceDb, CLOCK);
        var imported = new AccountService(target, CLOCK);
        var before = original.login(PLAYER, PASSWORD);
        var player = imported.login(PLAYER, PASSWORD);
        var admin = imported.login(ADMIN, PASSWORD);
        assertEquals("ADMIN", imported.profile(admin).role());
        assertEquals("PLAYER", imported.profile(player).role());
        var balance = imported.profile(player);
        assertEquals(original.profile(before), balance);
        assertEquals("Đặng Ánh 🧭", balance.displayName());
        assertTrue(balance.gold() > 0 && balance.xp() > 0);
        assertEquals("en", imported.language(player));
        assertTrue(imported.lightMode(player));
        assertEquals(AccountService.Motion.REDUCED, imported.motion(player));
        assertEquals(AUDIO, imported.audio(player));
        var games = imported.games();
        var ids = original.games().list(before, false, "", "", "", 0);
        assertEquals(10, ids.size());
        var targetSessions = games.list(player, false, "", "", "", 0).stream()
                .collect(java.util.stream.Collectors.toMap(GameDao.Entry::id, entry -> entry));
        assertEquals(ids.size(), targetSessions.size());
        for (var session : ids) {
            var migrated = targetSessions.get(session.id());
            assertNotNull(migrated);
            assertEquals(session.status(), migrated.status());
            assertEquals(session.reason(), migrated.reason());
            if (session.mode().equals("ADVENTURE")) {
                assertEquals(original.games().replayAdventure(before, session.id()), games.replayAdventure(player, session.id()));
                if (session.status().equals("PLAYING")) {
                    var loaded = games.loadAdventure(player, session.id());
                    assertEquals(1, loaded.game().level().version());
                    assertEquals(original.games().loadAdventure(before, session.id()).game().archive(), loaded.game().archive());
                }
            } else {
                assertEquals(original.games().replay(before, session.id()), games.replay(player, session.id()));
                if (session.status().equals("PLAYING") && session.mode().equals("CLASSIC")) {
                    assertEquals(session.id(), games.load(player, session.id()).game().header().id());
                }
            }
        }
        var campaign = games.campaign(player);
        assertEquals(30, campaign.size());
        assertEquals(5, campaign.stream().map(p -> p.chapter().id()).distinct().count());
        assertEquals(2, campaign.get(0).stage().level().version());
        assertEquals(3, campaign.get(0).stars());
        assertTrue(campaign.get(1).unlocked());
        assertEquals(1, imported.shop().overview(player).items().stream().filter(i -> i.code().equals("shield"))
                .findFirst().orElseThrow().owned());
        var summaries = imported.progression().missionHistory(player, 0).rows();
        var mission = summaries.stream().filter(m -> m.code().equals("day-logic")).findFirst().orElseThrow();
        assertEquals("CLAIMED", mission.state());
        assertThrows(AccountService.Rejected.class,
                () -> imported.progression().claimMission(player, mission.code(), mission.start()));
        assertThrows(AccountService.Rejected.class, () -> imported.progression().claimAchievement(player, "classic-1"));
        assertEquals(balance, imported.profile(player));
        try (var c = target.open(); var statement = c.createStatement();
             var official = statement.executeQuery("SELECT COUNT(*) FROM game_sessions WHERE official_day IS NOT NULL")) {
            assertTrue(official.next());
            assertEquals(1, official.getInt(1));
        }
        assertFalse(imported.statistics().records(player, GameMode.CLASSIC, 0).rows().isEmpty());
        assertFalse(imported.admin().logs(admin, new Admin.AuditFilter("", null, Admin.Action.LEVEL_PUBLISH,
                Admin.Range.all(), 0)).rows().isEmpty());
    }

    private static GameRun board(long seed) {
        return new GameRun(GameMode.CLASSIC, "BEGINNER", new Board(preset(seed)), false, null, 0);
    }

    private static BoardConfig preset(long seed) { return new BoardConfig(9, 9, 10, seed, true, false); }

    private static BitSet mines(GameRun game) {
        return BitSet.valueOf(Base64.getDecoder().decode(game.board().snapshot().layout()));
    }

    private static void solve(GameRun game) {
        if (game.board().state() == Board.State.READY) game.execute(OPEN, 0, 0);
        var mines = mines(game);
        var config = game.board().config();
        for (int cell = 0; cell < config.rows() * config.cols(); cell++) {
            if (!mines.get(cell)) game.execute(OPEN, cell / config.cols(), cell % config.cols());
        }
        assertEquals(Board.State.WON, game.board().state());
    }
}
