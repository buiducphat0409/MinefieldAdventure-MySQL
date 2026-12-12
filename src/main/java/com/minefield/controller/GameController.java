package com.minefield.controller;

import com.minefield.engine.*;
import com.minefield.engine.modes.Challenges;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Chuyển input thành lệnh của phiên chơi. Replay dùng riêng con trỏ đọc trong
 * GameRun.
 */
public final class GameController {
    public enum Action {
        OPEN, MARK, CHORD
    }
    private GameRun run;
    private final Runnable changed;

    public GameController(BoardConfig config, Runnable changed) {
        this(new GameRun(GameMode.CLASSIC, null, new Board(config), false, null, 0), changed);
    }
    public GameController(GameRun run, Runnable changed) {
        this.run = run;
        this.changed = changed;
    }
    public GameRun run() {
        return run;
    }
    public Board board() {
        return run.board();
    }

    /** Tạo bàn từ lựa chọn đã xác thực. Daily nhận lượt chính thức từ GameService. */
    public static GameRun start(GameMode mode, String difficulty, BoardConfig config, boolean guest) {
        long limit = mode == GameMode.TIME_ATTACK ? Challenges.timeLimit(difficulty) : 0;
        return withOpening(new GameRun(mode, difficulty, new Board(config), false, null, limit, guest));
    }

    public static GameRun trainingLesson(boolean guest) {
        return new GameRun(GameMode.TRAINING, null, Challenges.lesson(), false, null, 0, guest);
    }

    /** Config đã qua proof No Guess ở worker; bắt đầu đúng ô đã chứng minh. */
    public static GameRun startVerified(BoardConfig config, String difficulty, int first) {
        var game = new GameRun(GameMode.NO_GUESS, difficulty, new Board(config), false, null, 0);
        game.execute(GameRun.Command.OPEN, first / config.cols(), first % config.cols());
        return game;
    }

    public static GameRun restartRun(GameRun previous, boolean same, boolean guest) {
        var header = previous.header();
        var board = previous.board();
        var next = header.mode() == GameMode.TRAINING && header.difficulty() == null
                ? Challenges.lesson() : same ? board.restartSame()
                : new Board(board.config().withSeed(ThreadLocalRandom.current().nextLong()));
        return withOpening(new GameRun(header.mode(), header.difficulty(), next, same, header.day(), header.limitMs(), guest));
    }

    private static GameRun withOpening(GameRun game) {
        var board = game.board();
        if (game.header().mode() == GameMode.TIME_ATTACK && board.state() == Board.State.READY)
            game.execute(GameRun.Command.OPEN, board.config().rows() / 2, board.config().cols() / 2);
        return game;
    }
    public void act(Action action, int row, int col) {
        var kind = GameRun.Command.valueOf(action.name());
        if (action == Action.OPEN && board().face(row, col) == Board.Face.OPEN)
            kind = GameRun.Command.CHORD;
        command(kind, row, col);
    }
    public boolean command(GameRun.Command command, int row, int col) {
        boolean applied = run.execute(command, row, col);
        if (applied)
            changed.run();
        return applied;
    }
    public void togglePause() {
        command(board().state() == Board.State.PAUSED ? GameRun.Command.RESUME : GameRun.Command.PAUSE, -1, -1);
    }
    public void restart(boolean same) {
        var h = run.header();
        if (h.mode() != GameMode.CLASSIC && h.mode() != GameMode.CUSTOM)
            throw new IllegalStateException("Use the mode-specific factory");
        run = restartRun(run, same, false);
        changed.run();
    }
}
