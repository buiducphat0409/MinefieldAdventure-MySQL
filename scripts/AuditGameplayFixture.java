import com.minefield.adventure.AdventureEngine;
import com.minefield.adventure.AdventureLevel;
import com.minefield.adventure.Campaign;
import com.minefield.adventure.LevelValidator;
import com.minefield.dao.EconomyDao.Purchase;
import com.minefield.dao.GameDao;
import com.minefield.dao.DifficultyDao;
import com.minefield.Main;
import com.minefield.view.BoardCanvas;
import com.minefield.view.GameFrame;
import com.minefield.database.Database;
import com.minefield.database.MySqlConfig;
import com.minefield.database.MySqlConnectionFactory;
import com.minefield.engine.Board;
import com.minefield.engine.BoardConfig;
import com.minefield.engine.GameMode;
import com.minefield.engine.GameRun;
import com.minefield.engine.modes.Challenges;
import com.minefield.service.AccountService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Base64;
import java.util.BitSet;
import java.util.TreeSet;
import java.util.UUID;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.function.Predicate;
import javax.swing.*;

/** Independent observations against the packaged game. Run one named case per invocation. */
public class AuditGameplayFixture {
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Expected a named audit case");
        switch (args[0]) {
            case "terminal-undo" -> terminalUndo();
            case "achievements" -> achievements();
            case "ui-loss", "ui-library", "ui-adventure-resume" -> desktop(args[0]);
            case "proof-budget" -> proofBudget();
            default -> throw new IllegalArgumentException("Unknown case");
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    private static void proofBudget() {
        var preset = new BoardConfig(9, 9, 10, 176, true, false);
        var verified = Challenges.generate(preset, 0, 100, 3000, () -> false, attempt -> {});
        require(verified != null, "Expected a verified board");
        var board = new Board(verified);
        board.reveal(0, 0);
        require(board.state() == Board.State.PLAYING, "Opening must require another deduction");
        long deadline = System.nanoTime() + 3_000_000_000L;
        int[] polls = {0};
        boolean withDelay = Challenges.verify(verified, 0, deadline, () -> {
            // First poll is in verify; the second is inside the first Solver budget.
            if (++polls[0] == 2) {
                long until = System.nanoTime() + 450_000_000L;
                while (System.nanoTime() < until)
                    java.util.concurrent.locks.LockSupport.parkNanos(until - System.nanoTime());
            }
            return false;
        });
        long leftMs = (deadline - System.nanoTime()) / 1_000_000;
        boolean retry = Challenges.verify(verified, 0, System.nanoTime() + 3_000_000_000L, () -> false);
        System.out.printf("seed=%d start=0 normal=true delayed=%b remainingMs=%d retry=%b%n",
                verified.seed(), withDelay, leftMs, retry);
        require(!withDelay && leftMs > 1 && retry, "Budget-related false result not observed");
    }

    private static <T> T onEdt(Callable<T> work) throws Exception {
        var task = new FutureTask<>(work);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }

    private static <T extends Component> T find(Component node, Class<T> type, Predicate<T> match) {
        if (!node.isShowing()) return null;
        if (type.isInstance(node) && match.test(type.cast(node))) return type.cast(node);
        if (node instanceof Container container) {
            for (var child : container.getComponents()) {
                T found = find(child, type, match);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static <T extends Component> T await(GameFrame frame, Class<T> type, Predicate<T> match, String label)
            throws Exception {
        long end = System.nanoTime() + 15_000_000_000L;
        while (System.nanoTime() < end) {
            T component = onEdt(() -> find(frame, type, match));
            if (component != null) return component;
            Thread.sleep(40);
        }
        throw new IllegalStateException("Timed out on " + label);
    }

    private static void click(GameFrame frame, String label) throws Exception {
        var button = await(frame, JButton.class, b -> b.isEnabled() && label.equals(b.getText()), label);
        onEdt(() -> { button.doClick(); return null; });
    }

    private static void desktop(String caseName) throws Exception {
        boolean library = caseName.equals("ui-library");
        boolean adventureResume = caseName.equals("ui-adventure-resume");
        Path dir = Files.createTempDirectory(Files.createDirectories(Path.of(".cache")), "10b1c-ui-");
        System.out.println("fixture=" + dir);
        System.setProperty("org.sqlite.tmpdir", dir.toAbsolutePath().toString());
        var db = new Database(dir.resolve("ui.db"));
        db.initialize();
        var accounts = new AccountService(db);
        String username = "UiGameplay";
        char[] password = UUID.randomUUID().toString().toCharArray();
        accounts.registerPlayer(username, password);
        var player = accounts.login(username, password);
        var presets = new DifficultyDao(db).presets();
        if (library || adventureResume) {
            var level = Campaign.route().get(0).level();
            var opened = accounts.games().startAdventure(player, level);
            var step = LevelValidator.threeStars(level, 1000, 3000, () -> false).path().get(0);
            require(opened.game().act(AdventureEngine.Action.MOVE, step, 1000), "Adventure fixture turn failed");
            opened.writer().save(opened.game().archive());
        }
        var config = presets.get("BEGINNER").withSeed(42);
        var run = new GameRun(GameMode.CLASSIC, "BEGINNER", new Board(config), false, null, 0);
        if (!library && !adventureResume) {
            run.execute(GameRun.Command.OPEN, 0, 0);
            require(run.board().state() == Board.State.PLAYING, "Need a live slot");
            accounts.games().writer(player, run).save(run.archive());
        }
        var words = Main.messages(Locale.forLanguageTag("vi"));
        var frame = onEdt(() -> {
            var window = new GameFrame(presets, words, accounts);
            window.setSize(1100, 760);
            window.setVisible(true);
            return window;
        });
        try {
            onEdt(() -> {
                for (String key : new String[]{"username", "password"}) {
                    var label = find(frame, JLabel.class, l -> words.getString(key).equals(l.getText()));
                    ((JTextField) label.getLabelFor()).setText(key.equals("username") ? username : new String(password));
                }
                return null;
            });
            click(frame, words.getString("login"));
            click(frame, words.getString("play"));
            if (adventureResume) {
                var failure = new java.util.concurrent.CompletableFuture<Throwable>();
                var previousHandler = Thread.getDefaultUncaughtExceptionHandler();
                Thread.setDefaultUncaughtExceptionHandler((thread, problem) -> {
                    if (thread.getName().startsWith("AWT-EventQueue")) failure.complete(problem);
                    else if (previousHandler != null) previousHandler.uncaughtException(thread, problem);
                    else problem.printStackTrace();
                });
                try {
                    var resume = await(frame, JButton.class, b -> words.getString("home.resume").equals(b.getText())
                            && words.getString("mode.ADVENTURE").equals(b.getToolTipText()), "Adventure shortcut");
                    onEdt(() -> { resume.doClick(); return null; });
                    var problem = failure.get(15, java.util.concurrent.TimeUnit.SECONDS);
                    require(problem instanceof NullPointerException && Arrays.stream(problem.getStackTrace())
                            .anyMatch(element -> element.getClassName().equals(GameFrame.class.getName())
                                    && element.getMethodName().startsWith("lambda$openAdventure")),
                            "Unexpected UI callback failure");
                    require(onEdt(() -> resume.isShowing()), "Expected Home to remain visible");
                    System.out.println("D-03 reproduced: Adventure Home resume throws on EDT; Home remains visible");
                } finally {
                    Thread.setDefaultUncaughtExceptionHandler(previousHandler);
                }
                return;
            }
            if (library) {
                click(frame, words.getString("history"));
                var list = await(frame, JList.class, l -> l.getModel().getSize() == 1, "history row");
                onEdt(() -> {
                    var card = SwingUtilities.getAncestorOfClass(com.minefield.view.LibraryPanel.class, list);
                    var inputs = new java.util.ArrayList<String>();
                    collectControls(card, inputs);
                    System.out.println("visibleHistoryInputs=" + inputs);
                    require(java.util.Collections.frequency(inputs, "JTextField") == 1
                            && java.util.Collections.frequency(inputs, "JComboBox") == 2
                            && inputs.size() == 3, "Review history filter inventory");
                    list.setSelectedIndex(0);
                    return null;
                });
                click(frame, words.getString("replay"));
                await(frame, JButton.class, b -> words.getString("rewind").equals(b.getText()), "Adventure replay");
                click(frame, words.getString("next"));
                onEdt(() -> {
                    require(find(frame, JButton.class, b -> words.getString("prev").equals(b.getText())) == null
                            && find(frame, JSlider.class, s -> true) == null
                            && find(frame, JComboBox.class, b -> true) == null, "Review Adventure replay controls");
                    System.out.println("Adventure replay: next dispatched, rewind present, prev/slider/speed combo absent");
                    return null;
                });
                return;
            }
            click(frame, words.getString("home.resume"));
            int mine = BitSet.valueOf(Base64.getDecoder().decode(run.board().snapshot().layout())).nextSetBit(0);
            var canvas = await(frame, BoardCanvas.class, c -> c.getWidth() > 0, "board");
            onEdt(() -> {
                int cell = canvas.getPreferredSize().width / config.cols();
                canvas.dispatchEvent(new MouseEvent(canvas, MouseEvent.MOUSE_PRESSED, System.currentTimeMillis(), 0,
                        cell * (mine % config.cols()) + cell / 2, cell * (mine / config.cols()) + cell / 2,
                        1, false, MouseEvent.BUTTON1));
                return null;
            });
            var result = await(frame, JLabel.class, l -> l.getText() != null
                    && l.getText().contains(words.getString("state.LOST"))
                    && l.getText().contains(words.getString("result")), "confirmed loss");
            var detail = accounts.statistics().detail(player, run.header().id());
            String rendered = onEdt(result::getText);
            System.out.println("result=" + rendered + " historyReason=" + detail.reason());
            require(rendered.contains(words.getString("rankYes")) && "LOST".equals(detail.reason()),
                    "Ranking discrepancy not reproduced");
        } finally {
            Arrays.fill(password, '\0');
            onEdt(() -> { frame.dispose(); return null; });
        }
    }

    private static void collectControls(Component component, java.util.List<String> inputs) {
        if (!component.isShowing()) return;
        if (component instanceof JTextField || component instanceof JComboBox || component instanceof JSpinner) {
            inputs.add(component instanceof JTextField ? "JTextField"
                    : component instanceof JComboBox ? "JComboBox" : "JSpinner");
        } else if (component instanceof Container container) {
            for (var child : container.getComponents()) collectControls(child, inputs);
        }
    }

    private static void terminalUndo() throws Exception {
        String schema = MySqlConfig.DEPLOYMENT_INITIAL;
        var factory = MySqlConnectionFactory.recovery(MySqlConfig.loadRuntime(), schema);
        try (var c = factory.open(); var q = c.createStatement()) {
            try (var row = q.executeQuery("SELECT @@port, DATABASE(), CURRENT_USER()")) {
                require(row.next() && row.getInt(1) == 3306 && schema.equals(row.getString(2))
                        && "minefield_app@127.0.0.1".equals(row.getString(3)), "Unexpected fixture identity");
            }
            long owner;
            try (var row = q.executeQuery("SELECT MIN(id) FROM users")) {
                require(row.next(), "Missing fixture owner");
                owner = row.getLong(1);
                require(!row.wasNull(), "Fixture requires an existing owner");
            }
            c.setAutoCommit(false);
            for (var mode : new GameMode[]{GameMode.CUSTOM, GameMode.TRAINING}) {
                var run = new GameRun(mode, null, new Board(new BoardConfig(2, 2, 3, 41, true, false)),
                        false, null, 0);
                try {
                    int revision = GameDao.write(c, owner, run.archive(), 0, 0, true, false);
                    require(run.execute(GameRun.Command.OPEN, 0, 0) && run.board().state() == Board.State.WON,
                            "Opening should win dense board");
                    revision = GameDao.write(c, owner, run.archive(), revision, 0, true, false);
                    require(run.canUndo() && run.execute(GameRun.Command.UNDO, -1, -1)
                            && run.board().state() == Board.State.READY, "Terminal undo unavailable");
                    GameRun.restore(run.archive());
                    try {
                        GameDao.write(c, owner, run.archive(), revision, 1, true, false);
                        throw new IllegalStateException("Terminal undo now persists; review C-02");
                    } catch (SQLException outcome) {
                        require("40001".equals(outcome.getSQLState()), "Unexpected SQL outcome");
                    }
                    var stored = GameDao.read(c, owner, run.header().id(), false);
                    require(stored.archive().current().state() == Board.State.WON && stored.revision() == revision,
                            "Saved terminal result changed");
                    System.out.println(mode + " C-02 observed: RAM=READY database=WON rev=" + revision + " SQLSTATE=40001");
                } finally {
                    c.rollback();
                }
                try (var check = c.prepareStatement("SELECT COUNT(*) FROM game_sessions WHERE id=?")) {
                    check.setString(1, run.header().id());
                    try (var row = check.executeQuery()) { require(row.next() && row.getInt(1) == 0, "Rollback incomplete"); }
                }
            }
        }
    }

    private static void achievements() throws Exception {
        Path dir = Files.createTempDirectory(Files.createDirectories(Path.of(".cache")), "10b1c-progress-");
        System.out.println("fixture=" + dir);
        System.setProperty("org.sqlite.tmpdir", dir.toAbsolutePath().toString());
        var db = new Database(dir.resolve("gameplay.db"));
        db.initialize();
        var accounts = new AccountService(db);
        char[] password = UUID.randomUUID().toString().toCharArray();
        String username = "AuditGameplay";
        try {
            accounts.registerPlayer(username, password);
            var player = accounts.login(username, password);
            var games = accounts.games();
            for (int i = 0; i < 13; i++) {
                boolean expert = i == 12;
                var config = expert ? new BoardConfig(16, 30, 99, i, true, false)
                        : new BoardConfig(9, 9, 10, i, true, false);
                var run = new GameRun(GameMode.CLASSIC, expert ? "EXPERT" : "BEGINNER", new Board(config), false, null, 0);
                run.execute(GameRun.Command.OPEN, 0, 0);
                // Test driver selects legal inputs for scoring. This is not a No Guess certificate.
                var mines = BitSet.valueOf(Base64.getDecoder().decode(run.board().snapshot().layout()));
                for (int cell = 0; cell < config.rows() * config.cols(); cell++)
                    if (!mines.get(cell)) run.execute(GameRun.Command.OPEN, cell / config.cols(), cell % config.cols());
                require(run.board().state() == Board.State.WON, "Expected Classic win");
                games.writer(player, run).save(run.archive());
            }
            for (var stage : Campaign.route().subList(0, 18)) {
                AdventureLevel level = stage.level();
                var proof = LevelValidator.threeStars(level, 100_000, 3000, () -> false);
                require(proof.verdict() == LevelValidator.Verdict.VALID, "Missing stage proof");
                var open = games.startAdventure(player, level);
                for (var step : proof.path())
                    require(open.game().act(AdventureEngine.Action.MOVE, step, open.game().elapsed() + 1000), "Invalid move");
                require(open.writer().save(open.game().archive()).stars() == 3, "Expected three-star receipt");
            }
            var shop = accounts.shop();
            for (var item : shop.overview(player).items())
                shop.buy(player, new Purchase(UUID.randomUUID(), item.code(), 1, item.price()));
            shop.equip(player, "outfit-ranger", true);
            var replayStage = games.startAdventure(player, Campaign.route().get(0).level());
            var shield = replayStage.writer().itemRequest(AdventureEngine.Item.SHIELD, UUID.randomUUID(), -1);
            replayStage.writer().useItem(shield, replayStage.game().archive(), 0);
            accounts.logout(player);
            var reopened = new AccountService(db);
            var result = reopened.progression().overview(reopened.login(username, password));
            var unlocked = new TreeSet<String>();
            for (var entry : result.achievements())
                if (entry.unlockedAt() != null) {
                    require(entry.progress() == entry.rule().target(), "Unlocked below threshold");
                    unlocked.add(entry.code());
                }
            System.out.printf("Classic=13 campaign=%d stars=%d catalog=%d unlocked=%d%n",
                    result.stages(), result.stars(), result.achievements().size(), unlocked.size());
            System.out.println(String.join(", ", unlocked));
            require(result.stages() == 18 && result.stars() == 54 && result.achievements().size() == 55
                    && unlocked.size() >= 30, "Insufficient independent unlock evidence");
        } finally {
            Arrays.fill(password, '\0');
        }
    }
}
