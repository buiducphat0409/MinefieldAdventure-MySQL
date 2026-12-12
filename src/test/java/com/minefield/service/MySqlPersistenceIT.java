package com.minefield.service;

import com.minefield.audio.AudioSettings;
import com.minefield.dao.DifficultyDao;
import com.minefield.dao.GameDao;
import com.minefield.database.MySqlConfig;
import com.minefield.database.MySqlConnectionFactory;
import com.minefield.engine.Board;
import com.minefield.engine.BoardConfig;
import com.minefield.engine.GameMode;
import com.minefield.engine.GameRun;
import com.minefield.engine.modes.Challenges;
import com.minefield.security.Passwords;
import org.junit.jupiter.api.*;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.*;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static com.minefield.engine.GameRun.Command.*;
import static org.junit.jupiter.api.Assertions.*;

class MySqlPersistenceIT {
    private final char[] password = UUID.randomUUID().toString().toCharArray();
    private final List<String> names = new ArrayList<>();
    private final List<LocalDate> dailyDates = new ArrayList<>();
    private MySqlConnectionFactory factory;
    private AccountService accounts;
    private GameService games;

    @BeforeEach
    void setup() throws Exception {
        factory = new MySqlConnectionFactory(MySqlConfig.load(), true);
        try (var c = fixture()) {
            assertEquals("8.0.46", scalar(c, "SELECT VERSION()"));
        }
        accounts = new AccountService(factory);
        games = accounts.games();
    }

    private Connection fixture() throws SQLException {
        assertEquals("minefield_adventure_test", factory.schema());
        var c = factory.open();
        try {
            assertEquals("jdbc:mysql://127.0.0.1:3306/minefield_adventure_test", c.getMetaData().getURL());
            assertEquals("minefield_adventure_test", c.getCatalog());
            assertEquals("minefield_dev@127.0.0.1", scalar(c, "SELECT CURRENT_USER()"));
            return c;
        } catch (SQLException | AssertionError error) {
            c.close();
            throw error;
        }
    }

    @Test
    void terminalPracticeKeepsReplayRevisionAndRewardsAcrossTwoWriters() throws Exception {
        String name = freshName();
        accounts.registerPlayer(name, password);
        var session = accounts.login(name, password);
        var reopened = new AccountService(factory);
        var second = reopened.login(name, password);
        for (var mode : List.of(GameMode.CUSTOM, GameMode.TRAINING)) {
            for (var result : List.of(Board.State.WON, Board.State.LOST)) {
                var config = new BoardConfig(2, 2, result == Board.State.WON ? 3 : 2, 41, true, false);
                var game = new GameRun(mode, null, new Board(config), false, null, 0);
                var writer = games.writer(session, game);
                assertTrue(game.execute(MARK, 1, 1));
                assertTrue(game.execute(UNDO, -1, -1));
                assertTrue(game.execute(REDO, -1, -1));
                writer.save(game.archive());
                String id = game.header().id();
                var stale = reopened.games().load(second, id);

                assertTrue(game.execute(OPEN, 0, 0));
                if (result == Board.State.LOST) {
                    var mines = BitSet.valueOf(java.util.Base64.getDecoder().decode(game.board().snapshot().layout()));
                    int unflaggedMine = mines.nextSetBit(0);
                    assertTrue(unflaggedMine >= 1 && unflaggedMine <= 2);
                    assertTrue(game.execute(OPEN, unflaggedMine / 2, unflaggedMine % 2));
                }
                assertEquals(result, game.board().state());
                var terminal = game.archive();
                writer.save(terminal);
                assertFalse(game.canUndo());
                assertFalse(game.canRedo());
                assertFalse(game.execute(UNDO, -1, -1));
                assertFalse(game.execute(REDO, -1, -1));
                assertEquals(terminal, game.archive());
                assertTrue(stale.game().execute(UNDO, -1, -1));
                assertEquals("40001", assertThrows(SQLException.class,
                        () -> stale.writer().save(stale.game().archive())).getSQLState());
                assertEquals(terminal, reopened.games().replay(second, id));
                assertEquals("PRACTICE", terminal.rankReason());
                var history = reopened.games().detail(second, id);
                assertEquals(result.name(), history.status());
                assertFalse(history.eligible());
                assertThrows(SQLException.class, () -> reopened.games().load(second, id));
                try (var c = fixture()) {
                    assertEquals("2", scalar(c, "SELECT JSON_EXTRACT(initial_json,'$.revision') FROM game_sessions WHERE id=?", id));
                    assertEquals("0", scalar(c, "SELECT COUNT(*) FROM saved_games WHERE session_id=?", id));
                }
            }
        }
        var profile = reopened.profile(second);
        assertEquals(0, profile.gold());
        assertEquals(0, profile.xp());
        assertTrue(reopened.progression().rewardHistory(second, 0).rows().isEmpty());
    }

    @Test
    void homeKeepsGoldXpAndSlotFromOneSnapshotAcrossAnotherCommit() throws Exception {
        String name = freshName();
        accounts.registerPlayer(name, password);
        var writerSession = accounts.login(name, password);
        var game = new GameRun(GameMode.CUSTOM, null, new Board(new BoardConfig(4, 4, 3, 41, true, false)),
                false, null, 0);
        games.writer(writerSession, game).save(game.archive());

        // Đối chiếu cách Home cũ ghép hai lượt đọc độc lập quanh một commit.
        var oldShop = accounts.shop().overview(writerSession);
        updateWallet(name, 60, 120);
        assertEquals(0, oldShop.gold());
        assertEquals(120, accounts.progression().overview(writerSession).level().xp());
        updateWallet(name, 0, 0);

        var interleaved = new java.util.concurrent.atomic.AtomicBoolean();
        var reader = new AccountService(() -> {
            var connection = factory.open();
            return (Connection) java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                        if (method.getName().equals("prepareStatement")
                                && "SELECT xp FROM user_profiles WHERE user_id=?".equals(args[0])
                                && interleaved.compareAndSet(false, true))
                            updateWallet(name, 60, 120);
                        try { return method.invoke(connection, args); }
                        catch (java.lang.reflect.InvocationTargetException failure) { throw failure.getCause(); }
                    });
        }, Clock.systemUTC());
        var signed = reader.login(name, password);
        var snapshot = reader.homeSnapshot(signed);
        assertTrue(interleaved.get());
        assertEquals(0, snapshot.shop().gold());
        assertEquals(0, snapshot.progress().level().xp());
        assertEquals(game.header().id(), snapshot.lastSave().id());
        var next = reader.homeSnapshot(signed);
        assertEquals(60, next.shop().gold());
        assertEquals(120, next.progress().level().xp());
    }

    private void updateWallet(String name, long gold, long xp) throws SQLException {
        try (var writer = fixture()) {
            long owner = Long.parseLong(scalar(writer, "SELECT id FROM users WHERE username=?", name));
            assertEquals(1, GameDao.update(writer, "UPDATE user_profiles SET gold=?,xp=? WHERE user_id=?", gold, xp, owner));
        }
    }

    @AfterEach
    void cleanOnlyOwnedFixtures() throws Exception {
        if (names.isEmpty() && dailyDates.isEmpty()) return;
        try (var c = fixture()) {
            c.setAutoCommit(false);
            try {
                for (String name : names) {
                    for (String table : List.of("game_moves", "saved_games")) {
                        GameDao.update(c, "DELETE child FROM " + table + " child"
                                + " JOIN game_sessions g ON child.session_id=g.id"
                                + " JOIN users u ON g.user_id=u.id WHERE u.username=?", name);
                    }
                    for (String table : List.of("reward_claims", "user_achievements", "user_missions",
                            "game_sessions", "user_settings", "user_profiles")) {
                        GameDao.update(c, "DELETE child FROM " + table + " child"
                                + " JOIN users u ON child.user_id=u.id WHERE u.username=?", name);
                    }
                    GameDao.update(c, "DELETE FROM users WHERE username=?", name);
                }
                for (LocalDate day : dailyDates) {
                    GameDao.update(c, """
                            DELETE FROM daily_challenges WHERE day=? AND NOT EXISTS
                            (SELECT 1 FROM game_sessions WHERE daily_day=?)
                            """, day, day);
                }
                c.commit();
            } catch (SQLException error) {
                c.rollback();
                throw error;
            }
        }
    }

    @Test
    void registrationLoginUnicodeAndPasswordFormat() throws Exception {
        String name = freshName();
        accounts.create(" " + name + " ", password, false);
        var session = accounts.login(name.toUpperCase(Locale.ROOT), password);
        accounts.update(session, "Nhà thám hiểm Việt 🧭", "ice");
        assertEquals("Nhà thám hiểm Việt 🧭", accounts.profile(session).displayName());
        assertEquals("ice", accounts.profile(session).avatar());
        assertEquals("PLAYER", accounts.profile(session).role());
        assertEquals("err.duplicate", assertThrows(AccountService.Rejected.class,
                () -> accounts.create(name.toUpperCase(Locale.ROOT), password, false)).getMessage());
        assertEquals("err.login", assertThrows(AccountService.Rejected.class,
                () -> accounts.login(name, "incorrect_password".toCharArray())).getMessage());
        try (var c = fixture()) {
            String digest = scalar(c, "SELECT password_hash FROM users WHERE username=?", name);
            assertTrue(digest.startsWith("v1:600000:"));
            assertTrue(Passwords.matches(password, digest));
            assertEquals("{}", scalar(c, """
                    SELECT options_json FROM user_settings s JOIN users u ON u.id=s.user_id WHERE u.username=?
                    """, name));
        }
        char[] replacement = UUID.randomUUID().toString().toCharArray();
        accounts.changePassword(session, password, replacement);
        assertThrows(AccountService.Rejected.class, () -> accounts.login(name, password));
        assertEquals(name, accounts.profile(accounts.login(name, replacement)).username());
    }

    @Test
    @Timeout(35)
    void changePasswordRevokesSessionInAnotherJvmOnlyAfterSuccessfulChange() throws Exception {
        String name = freshName();
        accounts.registerPlayer(name, password);
        var session = accounts.login(name, password);
        var replacement = UUID.randomUUID().toString().toCharArray();
        var child = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Dminefield.mysql.config=" + System.getProperty("minefield.mysql.config", "config/migration.local.properties"),
                "-cp", System.getProperty("surefire.test.class.path", System.getProperty("java.class.path")),
                PasswordSessionWorker.class.getName(), name).redirectErrorStream(true).start();
        try (var input = new java.io.PrintWriter(child.getOutputStream(), true, StandardCharsets.UTF_8);
             var output = new BufferedReader(new InputStreamReader(child.getInputStream(), StandardCharsets.UTF_8))) {
            input.println(password);
            assertEquals("SESSION_READY", output.readLine());
            assertEquals("err.login", assertThrows(AccountService.Rejected.class,
                    () -> accounts.changePassword(session, "invalid-password".toCharArray(), replacement)).getMessage());
            input.println("CHECK");
            assertEquals("SESSION_ACTIVE", output.readLine());
            accounts.changePassword(session, password, replacement);
            input.println("CHECK");
            assertEquals("SESSION_REVOKED", output.readLine());
            assertTrue(child.waitFor(10, TimeUnit.SECONDS));
            assertEquals(0, child.exitValue());
            assertThrows(AccountService.Rejected.class, () -> accounts.profile(session));
            assertEquals(name, accounts.profile(accounts.login(name, replacement)).username());
        } finally {
            java.util.Arrays.fill(replacement, '\0');
            if (child.isAlive()) child.destroyForcibly();
        }
    }

    public static final class PasswordSessionWorker {
        public static void main(String[] args) throws Exception {
            var factory = new MySqlConnectionFactory(MySqlConfig.load(), true);
            if (!factory.schema().equals("minefield_adventure_test")) throw new IllegalStateException("Expected test schema");
            var accounts = new AccountService(factory);
            try (var input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
                char[] password = input.readLine().toCharArray();
                AccountService.Session session;
                try { session = accounts.login(args[0], password); }
                finally { java.util.Arrays.fill(password, '\0'); }
                System.out.println("SESSION_READY");
                if (!"CHECK".equals(input.readLine())) throw new IllegalStateException("Missing first check");
                accounts.profile(session);
                System.out.println("SESSION_ACTIVE");
                if (!"CHECK".equals(input.readLine())) throw new IllegalStateException("Missing second check");
                try {
                    accounts.language(session, "en");
                    throw new IllegalStateException("Old session was allowed");
                } catch (AccountService.Rejected revoked) {
                    if (!"err.session".equals(revoked.getMessage())) throw revoked;
                    System.out.println("SESSION_REVOKED");
                }
            }
        }
    }

    @Test
    void competingCaseVariantsCreateOnlyOneCompleteAccount() throws Exception {
        String name = freshName();
        var second = new AccountService(factory);
        var results = race(() -> create(accounts, name, false),
                () -> create(second, name.toUpperCase(Locale.ROOT), false));
        assertTrue(results.contains("created"));
        assertTrue(results.contains("err.duplicate"));
        try (var c = fixture()) {
            assertEquals("1", scalar(c, """
                    SELECT COUNT(*) FROM users u JOIN user_profiles p ON u.id=p.user_id
                    JOIN user_settings s ON u.id=s.user_id WHERE u.username=?
                    """, name));
        }
    }

    @Test
    void bootstrapsOnlyOneAdminAndEnforcesRoleAndSession() throws Exception {
        String first = freshName(), second = freshName();
        boolean freshSchema = accounts.needsAdmin();
        var results = race(() -> create(accounts, first, true),
                () -> create(new AccountService(factory), second, true));
        if (freshSchema) {
            assertTrue(results.contains("created"));
            assertTrue(results.contains("err.bootstrap"));
            String winner = results.get(0).equals("created") ? first : second;
            var admin = accounts.login(winner, password);
            assertEquals("ADMIN", accounts.profile(admin).role());
            long adminId = accounts.adminTransaction(admin, false, (c, owner) -> owner);
            assertTrue(adminId > 0);
        } else {
            assertEquals(List.of("err.bootstrap", "err.bootstrap"), results);
        }
        var player = player();
        assertEquals("admin.denied", assertThrows(AccountService.Rejected.class,
                () -> accounts.adminTransaction(player.session(), false, (c, owner) -> owner)).getMessage());
        var reopened = new AccountService(factory);
        assertThrows(AccountService.Rejected.class, () -> reopened.profile(player.session()));
        assertThrows(AccountService.Rejected.class, () -> accounts.profile(null));
        var game = run(GameMode.CLASSIC, 9);
        var writer = games.writer(player.session(), game);
        try (var c = fixture()) {
            GameDao.update(c, "UPDATE users SET locked=1 WHERE username=?", player.username());
        }
        assertThrows(AccountService.Rejected.class, () -> accounts.login(player.username(), password));
        assertThrows(AccountService.Rejected.class, () -> writer.save(game.archive()));
        accounts.logout(player.session());
        assertThrows(AccountService.Rejected.class, () -> accounts.profile(player.session()));
    }

    @Test
    void rollsBackAccountAndSettingsWhenTransactionFails() throws Exception {
        var player = player();
        String name = freshName();
        String digest = Passwords.encode(password);
        SQLException rejected = assertThrows(SQLException.class, () -> accounts.transaction(player.session(), true, (c, owner) -> {
            var dao = new com.minefield.dao.AccountDao(true);
            dao.create(c, name, digest, "PLAYER");
            dao.option(c, owner, "language", "en");
            GameDao.update(c, "UPDATE user_profiles SET gold=-1 WHERE user_id=?", owner);
            return null;
        }));
        assertEquals(3819, rejected.getErrorCode());
        assertEquals("CHECK violation", rejected.getMessage());
        assertEquals("vi", accounts.language(player.session()));
        try (var c = fixture()) {
            assertEquals("0", scalar(c, "SELECT count(*) FROM users WHERE username=?", name));
        }
    }

    @Test
    void persistsSettingsAcrossLoginAndPreservesOtherJsonKeys() throws Exception {
        var first = player();
        var other = player();
        assertFalse(accounts.lightMode(first.session()));
        assertEquals(AccountService.Motion.FULL, accounts.motion(first.session()));
        assertEquals(AudioSettings.DEFAULT, accounts.audio(first.session()));
        assertEquals("vi", accounts.language(first.session()));
        accounts.transaction(first.session(), true, (c, owner) -> {
            new com.minefield.dao.AccountDao(true).option(c, owner, "legacy", "keep me");
            return null;
        });
        var sound = new AudioSettings(false, true, 98, 24, 66);
        var second = new AccountService(factory);
        var signed = second.login(first.username(), password);
        race(() -> { accounts.motion(first.session(), AccountService.Motion.REDUCED); return true; },
                () -> { second.audio(signed, sound); return true; });
        accounts.motion(first.session(), AccountService.Motion.OFF);
        accounts.lightMode(first.session(), true);
        accounts.language(first.session(), "en");
        assertThrows(IllegalArgumentException.class, () -> accounts.language(first.session(), "xx"));
        accounts.logout(first.session());
        var restarted = new AccountService(factory);
        var session = restarted.login(first.username(), password);
        assertTrue(restarted.lightMode(session));
        assertEquals(AccountService.Motion.OFF, restarted.motion(session));
        assertEquals(sound, restarted.audio(session));
        assertEquals("en", restarted.language(session));
        assertEquals("keep me", restarted.transaction(session, false,
                (c, owner) -> new com.minefield.dao.AccountDao(true).option(c, owner, "legacy")));
        assertThrows(AccountService.Rejected.class, () -> accounts.audio(null, sound));
        assertFalse(accounts.lightMode(other.session()));
        assertEquals(AudioSettings.DEFAULT, accounts.audio(other.session()));
    }

    @Test
    void readsSevenModesAndFourOfficialPresets() throws Exception {
        var catalog = new DifficultyDao(factory);
        assertEquals(EnumSet.allOf(GameMode.class), EnumSet.copyOf(catalog.modes()));
        assertEquals(List.of("BEGINNER", "INTERMEDIATE", "EXPERT", "MASTER"), List.copyOf(catalog.presets().keySet()));
        assertEquals(new BoardConfig(24, 30, 180, 0, true, false), catalog.presets().get("MASTER"));
        assertTrue(GameMode.CUSTOM.undoAllowed());
        assertTrue(GameMode.TRAINING.undoAllowed());
        assertFalse(GameMode.NO_GUESS.undoAllowed());
    }

    @Test
    void savesLargeGameAndRestoresInAnotherJvmWithReadOnlyReplay() throws Exception {
        var p = player();
        var game = run(GameMode.CUSTOM, 60);
        var writer = games.writer(p.session(), game);
        assertTrue(game.execute(MARK, 0, 1));
        writer.save(game.archive());
        assertTrue(game.execute(OPEN, 30, 30));
        assertTrue(game.execute(MARK, 0, 0));
        assertTrue(game.execute(UNDO, -1, -1));
        assertTrue(game.execute(REDO, -1, -1));
        assertTrue(game.execute(PAUSE, -1, -1));
        writer.save(game.archive());
        String id = game.header().id();
        accounts.audio(p.session(), new AudioSettings(true, false, 45, 10, 67));
        var archive = games.load(p.session(), id).game().archive();
        assertEquals(game.archive(), archive);
        assertEquals(id, games.detail(p.session(), id).id());
        assertEquals(id, games.list(p.session(), true, id, "CUSTOM", "PAUSED", 0).get(0).id());
        assertEquals(archive.current(), new GameRun.Replay(games.replay(p.session(), id)).seek(archive.moves().size()).snapshot());
        var child = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Dminefield.mysql.config=" + System.getProperty("minefield.mysql.config", "config/migration.local.properties"),
                "-cp", System.getProperty("surefire.test.class.path", System.getProperty("java.class.path")),
                Reopened.class.getName(), p.username(), id).redirectErrorStream(true).start();
        try {
            try (var input = child.getOutputStream()) {
                input.write((new String(password) + "\n").getBytes(StandardCharsets.UTF_8));
            }
            assertTrue(child.waitFor(20, TimeUnit.SECONDS));
            String output = new String(child.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
            assertEquals(0, child.exitValue(), output);
            assertEquals("MYSQL_REOPEN_OK", output);
        } finally {
            if (child.isAlive()) child.destroyForcibly();
        }
        try (var c = fixture()) {
            assertEquals("2", scalar(c, "SELECT revision FROM saved_games WHERE session_id=?", id));
            assertEquals(Integer.toString(game.size()), scalar(c, "SELECT COUNT(*) FROM game_moves WHERE session_id=?", id));
            assertEquals("0", scalar(c, "SELECT COUNT(*) FROM reward_claims r JOIN users u ON u.id=r.user_id WHERE u.username=?", p.username()));
        }
    }

    @Test
    void preventsOtherUsersAndStaleWritersAndKeepsAbandonedHistory() throws Exception {
        var p = player();
        var other = player();
        var game = run(GameMode.CLASSIC, 9);
        var writer = games.writer(p.session(), game);
        writer.save(game.archive());
        String id = game.header().id();
        assertEquals("02000", assertThrows(SQLException.class, () -> games.load(other.session(), id)).getSQLState());
        assertThrows(SQLException.class, () -> games.replay(other.session(), id));
        assertThrows(SQLException.class, () -> games.discard(other.session(), id));
        assertThrows(AccountService.Rejected.class, () -> games.writer(null, game));
        var branch = games.load(p.session(), id);
        game.execute(OPEN, 4, 4);
        game.execute(HINT, -1, -1);
        writer.save(game.archive());
        assertEquals("40001", assertThrows(SQLException.class, () -> branch.writer().save(branch.game().archive())).getSQLState());
        assertEquals("HELP", games.replay(p.session(), id).rankReason());
        try (var c = fixture()) {
            assertEquals(1644, assertThrows(SQLException.class, () ->
                    GameDao.update(c, "UPDATE game_sessions SET rank_eligible=1 WHERE id=?", id)).getErrorCode());
        }
        games.discard(p.session(), id);
        assertThrows(SQLException.class, () -> games.load(p.session(), id));
        assertEquals("ABANDONED", games.detail(p.session(), id).status());
        assertThrows(SQLException.class, () -> writer.save(game.archive()));
    }

    @Test
    void journalSnapshotAndRevisionRollBackTogether() throws Exception {
        var p = player();
        var game = run(GameMode.CLASSIC, 9);
        var writer = games.writer(p.session(), game);
        writer.save(game.archive());
        String id = game.header().id();
        game.execute(MARK, 0, 0);
        assertThrows(SQLException.class, () -> accounts.transaction(p.session(), true, (c, owner) -> {
            assertEquals(2, GameDao.write(c, owner, game.archive(), 1, 0, true, false));
            // Vi phạm khóa thực sau khi game_sessions, game_moves và saved_games đã ghi.
            GameDao.update(c, "INSERT INTO game_moves SELECT * FROM game_moves WHERE session_id=?", id);
            return null;
        }));
        assertEquals(0, games.load(p.session(), id).game().size());
        writer.save(game.archive());
        assertEquals(1, games.load(p.session(), id).game().size());
    }

    @Test
    void onlyOneConcurrentWriterAdvancesTheSameRevision() throws Exception {
        var p = player();
        var game = run(GameMode.CLASSIC, 9);
        games.writer(p.session(), game).save(game.archive());
        String id = game.header().id();
        var second = new AccountService(factory);
        var a = games.load(p.session(), id);
        var b = second.games().load(second.login(p.username(), password), id);
        a.game().execute(MARK, 1, 1);
        b.game().execute(MARK, 2, 2);
        var results = race(() -> save(a), () -> save(b));
        assertTrue(results.contains("saved"));
        assertTrue(results.contains("40001"));
        assertEquals(1, games.replay(p.session(), id).moves().size());
    }

    @Test
    void writesWinAndLossInDaoFixtureAndCommitsBusinessCompletion() throws Exception {
        var p = player();
        var won = new GameRun(GameMode.CUSTOM, null,
                new Board(new BoardConfig(2, 2, 3, 407, true, false)), false, null, 0);
        won.execute(OPEN, 1, 1);
        assertEquals(Board.State.WON, won.board().state());
        var lost = run(GameMode.CLASSIC, 9);
        lost.execute(OPEN, 4, 4);
        var layout = java.util.BitSet.valueOf(java.util.Base64.getDecoder().decode(lost.archive().current().layout()));
        int mine = layout.nextSetBit(0);
        lost.execute(OPEN, mine / 9, mine % 9);
        assertEquals(Board.State.LOST, lost.board().state());
        // Ca DAO cô lập. Các kết quả được tạo và rollback trên cùng connection.
        try (var c = fixture()) {
            c.setAutoCommit(false);
            long owner = Long.parseLong(scalar(c, "SELECT id FROM users WHERE username=?", p.username()));
            for (var game : List.of(won, lost)) {
                assertEquals(1, GameDao.write(c, owner, game.archive(), 0, 0, true, false));
                assertEquals(game.archive().current().state().name(), scalar(c, "SELECT status FROM game_sessions WHERE id=?", game.header().id()));
                assertThrows(SQLException.class, () -> GameDao.write(c, owner, game.archive(), 1, game.size(), true, false));
                assertThrows(SQLException.class, () -> GameDao.write(c, owner, game.archive(), 0, 0, true, false));
                assertTrue(GameDao.read(c, owner, game.header().id(), false).archive().moves().size() > 0);
                assertThrows(SQLException.class, () -> GameDao.read(c, owner, game.header().id(), true));
            }
            c.rollback();
        }
        assertEquals("0", accounts.transaction(p.session(), false,
                (c, owner) -> scalar(c, "SELECT COUNT(*) FROM game_sessions WHERE user_id=?", owner)));

        var winning = games.writer(p.session(), won);
        assertEquals(0, winning.save(won.archive()).xp());
        assertEquals("WON", games.detail(p.session(), won.header().id()).status());
        assertNull(winning.save(won.archive()));
        assertEquals(0, games.writer(p.session(), lost).save(lost.archive()).gold());
        assertEquals("LOST", games.detail(p.session(), lost.header().id()).status());
        assertEquals(0, accounts.profile(p.session()).xp());
    }

    @Test
    void dailyClaimSurvivesRestartAndUsesVietnamMidnight() throws Exception {
        var p = player();
        var second = new AccountService(factory);
        var signed = second.login(p.username(), password);
        LocalDate day = unusedDay();
        Instant midnight = day.plusDays(1).atStartOfDay(Challenges.ZONE).toInstant();
        Clock before = Clock.fixed(midnight.minusSeconds(1), ZoneOffset.UTC);
        Clock after = Clock.fixed(midnight, ZoneOffset.ofHours(-8));
        BoardConfig preset = new DifficultyDao(factory).presets().get("INTERMEDIATE");
        var result = race(() -> games.daily(p.session(), before, preset),
                () -> second.games().daily(signed, before, preset));
        var official = result.stream().filter(x -> x.game().rankReason() == null).findFirst().orElseThrow().game();
        assertEquals(1, result.stream().filter(x -> "DAILY_PRACTICE".equals(x.game().rankReason())).count());
        for (var entry : result) {
            assertEquals(day.toString(), entry.game().header().day());
            assertEquals(official.archive().current().layout(), entry.game().archive().current().layout());
            assertThrows(SQLException.class, () -> games.load(p.session(), entry.game().header().id()));
        }
        assertEquals(Challenges.daily(before, preset).config().seed(), official.board().config().seed());
        assertEquals(day.plusDays(1).toString(), second.games().daily(signed, after, preset).game().header().day());
        var restarted = new AccountService(factory);
        var again = restarted.login(p.username(), password);
        assertEquals("DAILY_PRACTICE", restarted.games().daily(again, before, preset).game().rankReason());
        assertTrue(restarted.games().list(again, true, "", "DAILY", "", 0).isEmpty());
    }

    @Test
    void trainingRetainsUndoAndNoGuessKeepsAssistanceReason() throws Exception {
        var p = player();
        var training = new GameRun(GameMode.TRAINING, null, Challenges.lesson(), true, null, 0);
        assertTrue(training.execute(MARK, 0, 0));
        assertTrue(training.execute(UNDO, -1, -1));
        games.writer(p.session(), training).save(training.archive());
        var loaded = games.load(p.session(), training.header().id());
        assertTrue(loaded.game().canRedo());
        loaded.game().execute(REDO, -1, -1);
        loaded.writer().save(loaded.game().archive());
        assertEquals("KNOWN_BOARD", games.replay(p.session(), training.header().id()).rankReason());

        var noGuess = run(GameMode.NO_GUESS, 9);
        noGuess.execute(OPEN, 4, 4);
        noGuess.execute(HINT, -1, -1);
        games.writer(p.session(), noGuess).save(noGuess.archive());
        assertEquals("HELP", games.detail(p.session(), noGuess.header().id()).reason());
        assertFalse(games.load(p.session(), noGuess.header().id()).game().canUndo());
    }

    @Test
    void interruptedTimeAttackClosesAndCannotResume() throws Exception {
        var p = player();
        var game = run(GameMode.TIME_ATTACK, 9);
        game.execute(OPEN, 1, 1);
        games.writer(p.session(), game).save(game.archive());
        String id = game.header().id();
        assertEquals(0, games.recoverInterrupted(p.session()));
        try (var c = fixture()) {
            GameDao.update(c, "UPDATE game_sessions SET initial_json=JSON_SET(initial_json,'$.processId',0) WHERE id=?", id);
        }
        assertEquals(1, games.recoverInterrupted(p.session()));
        assertEquals(0, games.recoverInterrupted(p.session()));
        assertThrows(SQLException.class, () -> games.load(p.session(), id));
        assertEquals("ABANDONED", games.detail(p.session(), id).status());
    }

    public static class Reopened {
        public static void main(String[] args) throws Exception {
            var factory = new MySqlConnectionFactory(MySqlConfig.load(), true);
            if (!"minefield_adventure_test".equals(factory.schema())) throw new IllegalStateException();
            var accounts = new AccountService(factory);
            var in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
            var session = accounts.login(args[0], in.readLine().toCharArray());
            var archive = accounts.games().load(session, args[1]).game().archive();
            if (!archive.header().id().equals(args[1]) || archive.current().state() != Board.State.PAUSED
                    || archive.current().config().rows() != 60 || accounts.audio(session).music())
                throw new IllegalStateException("Loaded state mismatch");
            System.out.println("MYSQL_REOPEN_OK");
        }
    }

    private record Player(String username, AccountService.Session session) {}

    private Player player() throws Exception {
        String username = freshName();
        accounts.create(username, password, false);
        return new Player(username, accounts.login(username, password));
    }

    private String freshName() {
        String username = "mf3a_" + UUID.randomUUID().toString().substring(0, 16);
        names.add(username);
        return username;
    }

    private LocalDate unusedDay() throws Exception {
        try (var c = fixture()) {
            for (int i = 0; i < 20; i++) {
                LocalDate day = LocalDate.of(2111, 1, 1).plusDays(java.util.concurrent.ThreadLocalRandom.current().nextInt(10_000));
                if ("0".equals(scalar(c, "SELECT COUNT(*) FROM daily_challenges WHERE day IN (?,?)", day, day.plusDays(1)))) {
                    dailyDates.add(day);
                    dailyDates.add(day.plusDays(1));
                    return day;
                }
            }
        }
        throw new SQLException("No free date for Daily fixture");
    }

    private String create(AccountService service, String name, boolean bootstrap) throws Exception {
        try {
            if (bootstrap) AccountService.bootstrapFirstAdmin(factory, name, password);
            else service.registerPlayer(name, password);
            return "created";
        } catch (AccountService.Rejected rejection) {
            return rejection.getMessage();
        }
    }

    private static String save(GameService.Opened opened) throws Exception {
        try {
            opened.writer().save(opened.game().archive());
            return "saved";
        } catch (SQLException rejected) {
            return rejected.getSQLState();
        }
    }

    private static <T> List<T> race(Callable<T> first, Callable<T> second) throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var start = new CountDownLatch(1);
        try {
            var a = pool.submit(() -> { start.await(); return first.call(); });
            var b = pool.submit(() -> { start.await(); return second.call(); });
            start.countDown();
            return List.of(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
    }

    private static String scalar(Connection c, String sql, Object... params) throws SQLException {
        try (var q = GameDao.query(c, sql, params); var rows = q.executeQuery()) {
            assertTrue(rows.next());
            return rows.getString(1);
        }
    }

    private static GameRun run(GameMode mode, int size) {
        return new GameRun(mode, mode == GameMode.CUSTOM ? null : "BEGINNER",
                new Board(new BoardConfig(size, size, size == 60 ? 900 : 10, 42, true, false)), false, null,
                mode == GameMode.TIME_ATTACK ? 90_000 : 0);
    }
}
