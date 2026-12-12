package com.minefield.engine.modes;

import com.minefield.engine.*;
import com.minefield.engine.solver.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.Random;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

/**
 * Sinh thử thách offline và kiểm chứng bằng chính giao diện quan sát của người
 * chơi.
 */
public final class Challenges {
    private Challenges() {
    }
    public static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    public record Daily(String day, String difficulty, BoardConfig config, int start, int version) {
    }
    public static Daily daily(Clock clock, BoardConfig preset) {
        String day = LocalDate.now(clock.withZone(ZONE)).toString();
        String input = "minefield/daily/1/" + day + "/" + preset.rows() + "/" + preset.cols() + "/"
                + preset.mines() + "/center";
        try {
            long seed = ByteBuffer
                    .wrap(MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8)))
                    .getLong();
            var config = new BoardConfig(preset.rows(), preset.cols(), preset.mines(), seed, true, false);
            return new Daily(day, "INTERMEDIATE", config, (config.rows() / 2) * config.cols() + config.cols() / 2,
                    1);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
    /** Tình huống đã soạn cho bài số 1: suy ra mìn ở (1,1) rồi chord số sát nó. */
    public static Board lesson() {
        var config = new BoardConfig(3, 4, 2, 0, true, false);
        return Board.restore(
                new Board.Snapshot(1, config, 1, -1, "AQg=", ".O..OOO.....", 0, Board.State.PLAYING, 0),
                System::nanoTime);
    }

    public static long timeLimit(String difficulty) {
        return switch (difficulty) {
            case "BEGINNER" -> 90_000;
            case "INTERMEDIATE" -> 240_000;
            case "EXPERT" -> 420_000;
            case "MASTER" -> 600_000;
            default -> throw new IllegalArgumentException("Unknown difficulty");
        };
    }

    /**
     * Áp dụng kết luận quan sát được. Chỉ Training có tùy chọn chấp nhận rủi ro.
     */
    public static boolean perform(GameRun run, Solver.Finding f, boolean guess) {
        if (!f.certain() && (!guess || run.header().mode() != GameMode.TRAINING))
            return false;
        if (!run.header().mode().hintsAllowed())
            return false;
        int row = f.cell() / run.board().config().cols(), col = f.cell() % run.board().config().cols();
        var face = run.board().face(row, col);
        if (f.proof() == 1) {
            if (face == Board.Face.FLAG)
                return false;
            if (face == Board.Face.QUESTION)
                run.execute(GameRun.Command.MARK, row, col);
            return run.execute(GameRun.Command.MARK, row, col);
        }
        if (face == Board.Face.FLAG)
            run.execute(GameRun.Command.MARK, row, col);
        return run.execute(GameRun.Command.OPEN, row, col);
    }

    public enum Verdict { VERIFIED, REJECTED, INCONCLUSIVE }

    public static boolean verify(BoardConfig config, int start, long deadline, BooleanSupplier cancel) {
        return prove(config, start, deadline, cancel) == Verdict.VERIFIED;
    }

    /** Trả INCONCLUSIVE nếu quá giới hạn trước khi có thể xác nhận hoặc bác bỏ. */
    public static Verdict prove(BoardConfig config, int start, long deadline, BooleanSupplier cancel) {
        checkCancellation(cancel);
        if (start < 0 || start >= config.rows() * config.cols()) return Verdict.REJECTED;
        var board = new Board(config);
        board.reveal(start / config.cols(), start % config.cols());
        // Không dùng snapshot, layout hay seed để chọn ô. Chứng chỉ chỉ gồm các kết luận chắc chắn.
        while (board.state() == Board.State.PLAYING) {
            long left = (deadline - System.nanoTime()) / 1_000_000;
            if (left <= 0)
                return Verdict.INCONCLUSIVE;
            var obs = board.observe();
            var analysis = Solver.analyze(obs, new Solver.Limits(19, 100_000, Math.min(350, left)), false, cancel);
            if (analysis.contradiction())
                return Verdict.REJECTED;
            int opened = board.opened();
            int flags = board.remainingMines();
            for (var f : analysis.cells().values()) {
                int r = f.cell() / config.cols(), c = f.cell() % config.cols();
                if (f.proof() == 0)
                    board.reveal(r, c);
                if (f.proof() == 1 && board.face(r, c) == Board.Face.HIDDEN)
                    board.mark(r, c);
            }
            checkCancellation(cancel);
            if (System.nanoTime() > deadline) return Verdict.INCONCLUSIVE;
            if (board.opened() == opened && flags == board.remainingMines())
                return analysis.limited() ? Verdict.INCONCLUSIVE : Verdict.REJECTED;
        }
        checkCancellation(cancel);
        if (System.nanoTime() > deadline) return Verdict.INCONCLUSIVE;
        return board.state() == Board.State.WON ? Verdict.VERIFIED : Verdict.REJECTED;
    }

    private static void checkCancellation(BooleanSupplier cancel) {
        if (cancel.getAsBoolean() || Thread.currentThread().isInterrupted()) throw new CancellationException();
    }

    /** Chỉ trả về ứng viên đã giải đến WON. null biểu thị hết ngân sách. */
    public static BoardConfig generate(BoardConfig base, int start, int attempts, long millis,
            BooleanSupplier cancel, IntConsumer progress) {
        if (attempts < 1 || attempts > 1000 || millis < 1 || millis > 60_000)
            throw new IllegalArgumentException();
        long deadline = System.nanoTime() + millis * 1_000_000;
        var seeds = new Random(base.seed());
        for (int n = 1; n <= attempts && System.nanoTime() < deadline; n++) {
            if (cancel.getAsBoolean())
                throw new CancellationException();
            progress.accept(n);
            var candidate = n == 1 ? base : base.withSeed(seeds.nextLong());
            if (verify(candidate, start, deadline, cancel))
                return candidate;
        }
        return null;
    }
}
