package com.minefield.engine;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * Phiên chơi, nhật ký lệnh bất biến và tối đa 80 memento cho mỗi nhánh
 * Undo/Redo.
 */
public final class GameRun {
    public enum Command {
        OPEN, MARK, CHORD, PAUSE, RESUME, UNDO, REDO, ABANDON, HINT, EXPIRE
    }
    public record Move(Command kind, int row, int col, long atMs, long beforeMs, long afterMs,
            Board.Snapshot opening) {
    }
    public record Header(int version, String id, GameMode mode, String difficulty, Board.Snapshot initial,
            String day, long limitMs) {
        public Header {
            if (version != 1 || id == null || mode == null || mode == GameMode.ADVENTURE || initial == null || limitMs < 0)
                throw new IllegalArgumentException("Invalid session format");
        }
    }
    public record Archive(Header header, List<Move> moves, Board.Snapshot current, String rankReason) {
        public Archive {
            moves = List.copyOf(moves);
        }
    }

    private final Header header;
    private final LongSupplier clock;
    private final boolean guestPractice;
    private final ArrayList<Move> log = new ArrayList<>();
    private final ArrayDeque<Board.Snapshot> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    private Board board;
    private String rankReason;
    private long baseline;
    private long offset;

    public GameRun(GameMode mode, String difficulty, Board board, boolean known, String day, long limitMs) {
        this(mode, difficulty, board, known, day, limitMs, false);
    }

    /** Ván khách chỉ ở RAM có thể hoàn tác kết quả để luyện tập. */
    public GameRun(GameMode mode, String difficulty, Board board, boolean known, String day, long limitMs,
            boolean guestPractice) {
        this(new Header(1, UUID.randomUUID().toString(), mode, difficulty, board.snapshot(), day, limitMs),
                System::nanoTime, known ? "KNOWN_BOARD" : mode.undoAllowed() ? "PRACTICE" : null,
                guestPractice && mode.undoAllowed());
    }

    private GameRun(Header header, LongSupplier clock, String reason) {
        this(header, clock, reason, false);
    }

    private GameRun(Header header, LongSupplier clock, String reason, boolean guestPractice) {
        this.header = header;
        this.clock = clock;
        this.guestPractice = guestPractice;
        board = Board.restore(header.initial(), clock);
        baseline = clock.getAsLong();
        rankReason = reason;
    }

    public Header header() {
        return header;
    }
    public Board board() {
        return board;
    }
    public boolean canUndo() {
        return canEditHistory() && !undo.isEmpty();
    }
    public boolean canRedo() {
        return canEditHistory() && !redo.isEmpty();
    }
    private boolean canEditHistory() {
        var state = board.state();
        return header.mode().undoAllowed() && state != Board.State.ABANDONED
                && (guestPractice || state != Board.State.WON && state != Board.State.LOST);
    }
    public String rankReason() {
        return rankReason;
    }
    public void disqualify(String reason) {
        if (rankReason == null)
            rankReason = java.util.Objects.requireNonNull(reason);
    }
    public int size() {
        return log.size();
    }

    /** Lệnh đã áp dụng gần nhất để View phản hồi, hoặc null khi nhật ký trống. */
    public Move lastMove() { return log.isEmpty() ? null : log.get(log.size() - 1); }
    public Archive archive() {
        return new Archive(header, log, board.snapshot(), rankReason);
    }
    public long remainingMs() {
        return Math.max(0, header.limitMs() - board.elapsedMillis());
    }

    /**
     * Trả true khi lệnh đã làm thay đổi trạng thái hoặc ghi nhận một lần dùng hỗ
     * trợ.
     */
    public boolean execute(Command kind, int row, int col) {
        if (kind == Command.UNDO && !canUndo() || kind == Command.REDO && !canRedo())
            return false;
        if (header.mode() == GameMode.TIME_ATTACK && board.state() == Board.State.PLAYING && remainingMs() == 0)
            kind = Command.EXPIRE;
        Board.Snapshot before = board.snapshot();
        if (!apply(kind, row, col, before, null))
            return false;
        Board.Snapshot after = board.snapshot();
        if (kind != Command.HINT && before.at(after.elapsedMs()).equals(after))
            return false;
        if (isBoardMove(kind) && header.mode().undoAllowed()) {
            push(undo, before);
            redo.clear();
        }
        long at = offset + (clock.getAsLong() - baseline) / 1_000_000;
        log.add(new Move(kind, row, col, at, before.elapsedMs(), after.elapsedMs(),
                before.first() < 0 && after.first() >= 0 && kind == Command.OPEN ? after : null));
        return true;
    }

    private static boolean isBoardMove(Command c) {
        return c == Command.OPEN || c == Command.CHORD || c == Command.MARK;
    }
    private static void push(ArrayDeque<Board.Snapshot> stack, Board.Snapshot s) {
        if (stack.size() == 80)
            stack.removeLast();
        stack.addFirst(s);
    }

    private boolean apply(Command kind, int row, int col, Board.Snapshot before, Board.Snapshot opening) {
        switch (kind) {
            case OPEN -> {
                if (opening == null)
                    board.reveal(row, col);
                else {
                    if (!before.config().equals(opening.config()) || before.first() >= 0
                            || opening.first() != row * before.config().cols() + col)
                        throw invalid();
                    board = Board.restore(opening, clock);
                }
            }
            case CHORD -> board.chord(row, col);
            case MARK -> board.mark(row, col);
            case PAUSE -> {
                if (header.mode().timedCompetition())
                    return false;
                board.pause();
            }
            case RESUME -> {
                if (header.mode().timedCompetition())
                    return false;
                board.resume();
            }
            case UNDO -> {
                // Replay và Load vẫn đọc được journal v1 đã có Undo sau kết quả.
                if (!header.mode().undoAllowed() || undo.isEmpty())
                    return false;
                push(redo, before);
                board = Board.restore(undo.pop(), clock);
                disqualify("UNDO");
            }
            case REDO -> {
                if (!header.mode().undoAllowed() || redo.isEmpty())
                    return false;
                push(undo, before);
                board = Board.restore(redo.pop(), clock);
            }
            case ABANDON -> board.abandon();
            case HINT -> {
                if (!header.mode().hintsAllowed() || board.state() != Board.State.PLAYING)
                    return false;
                disqualify("HELP");
            }
            case EXPIRE -> {
                if (header.mode() != GameMode.TIME_ATTACK || remainingMs() > 0)
                    return false;
                board.expire();
                board.setElapsed(header.limitMs());
            }
        }
        return true;
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException("Invalid session journal");
    }

    private void playback(Move move) {
        if (move.kind() == null || move.beforeMs() < 0 || move.afterMs() < 0 || move.atMs() < offset)
            throw invalid();
        board.setElapsed(move.beforeMs());
        var before = board.snapshot();
        if (!apply(move.kind(), move.row(), move.col(), before, move.opening()))
            throw invalid();
        if (isBoardMove(move.kind()) && header.mode().undoAllowed()) {
            push(undo, before);
            redo.clear();
        }
        board.setElapsed(move.afterMs());
        offset = move.atMs();
    }

    /** Tái tạo hai ngăn xếp lịch sử rồi tiếp tục đồng hồ ở mốc đã lưu. */
    public static GameRun restore(Archive saved) {
        var run = new GameRun(saved.header(), () -> 0L, saved.rankReason());
        saved.moves().forEach(run::playback);
        if (!run.board.snapshot().at(saved.current().elapsedMs()).equals(saved.current()))
            throw invalid();
        var live = new GameRun(saved.header(), System::nanoTime, run.rankReason);
        live.board = Board.restore(saved.current(), live.clock);
        live.undo.addAll(run.undo);
        live.redo.addAll(run.redo);
        live.log.addAll(saved.moves());
        live.offset = run.offset;
        return live;
    }

    /**
     * Con trỏ chỉ đọc, chạy đồng hồ ảo. Không tham chiếu tới Service hoặc
     * Connection.
     */
    public static final class Replay {
        private final Archive archive;
        private GameRun simulation;
        private int cursor;
        public Replay(Archive archive) {
            this.archive = archive;
            seek(0);
        }
        public Board seek(int step) {
            if (step < 0 || step > archive.moves().size())
                throw invalid();
            if (simulation == null || step < cursor) {
                simulation = new GameRun(archive.header(), () -> 0L, archive.rankReason());
                cursor = 0;
            }
            while (cursor < step) {
                if (Thread.currentThread().isInterrupted())
                    throw new java.util.concurrent.CancellationException();
                simulation.playback(archive.moves().get(cursor++));
            }
            if (step == archive.moves().size())
                simulation.board.setElapsed(archive.current().elapsedMs());
            return simulation.board;
        }
        public int cursor() {
            return cursor;
        }
    }
}
