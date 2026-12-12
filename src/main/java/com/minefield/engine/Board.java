package com.minefield.engine;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Random;
import java.util.function.IntConsumer;
import java.util.function.LongSupplier;

/**
 * Máy trạng thái Classic/Custom. Mọi tọa độ đều là (hàng, cột) bắt đầu từ 0.
 */
public final class Board {
    public enum State {
        READY, GENERATING, PLAYING, PAUSED, WON, LOST, ABANDONED
    }
    public enum Face {
        HIDDEN, FLAG, QUESTION, OPEN, MINE, EXPLODED, WRONG_FLAG
    }

    private final BoardConfig config;
    private final LongSupplier nanoClock;
    private final boolean[] mines;
    private final byte[] clues;
    private final Face[] covers;
    private int first = -1;
    private int exploded = -1;
    private int opened;
    private int flags;
    private State state = State.READY;
    private long accumulated;
    private long began;

    public Board(BoardConfig config) {
        this(config, System::nanoTime);
    }

    Board(BoardConfig config, LongSupplier nanoClock) {
        this.config = config;
        this.nanoClock = nanoClock;
        int size = config.rows() * config.cols();
        mines = new boolean[size];
        clues = new byte[size];
        covers = new Face[size];
        Arrays.fill(covers, Face.HIDDEN);
    }

    public BoardConfig config() {
        return config;
    }
    public State state() {
        return state;
    }
    public int remainingMines() {
        return config.mines() - flags;
    }
    public int opened() {
        return opened;
    }
    public int progress() {
        return 100 * opened / (covers.length - config.mines());
    }
    public long elapsedMillis() {
        long active = state == State.PLAYING ? nanoClock.getAsLong() - began : 0;
        return (accumulated + active) / 1_000_000;
    }

    /** Ảnh trạng thái v1 dùng mã mặt ô ổn định qua các lần lưu. */
    public record Snapshot(int version, BoardConfig config, int first, int exploded, String layout, String covers,
            int flags, State state, long elapsedMs) {
        public Snapshot {
            if (version != 1 || config == null || state == null || covers == null || layout == null
                    || elapsedMs < 0 || elapsedMs > Long.MAX_VALUE / 1_000_000) {
                throw new IllegalArgumentException("Invalid snapshot header");
            }
        }
        public Snapshot at(long time) {
            return new Snapshot(version, config, first, exploded, layout, covers, flags, state, time);
        }
    }

    /**
     * Chỉ chuyển thông tin người chơi thấy được sang bộ giải; không truyền
     * config/seed/layout.
     */
    public com.minefield.engine.solver.Observation observe() {
        int[] visible = new int[covers.length];
        for (int i = 0; i < visible.length; i++)
            visible[i] = covers[i] == Face.OPEN ? clues[i] : covers[i] == Face.FLAG ? -2 : -1;
        return new com.minefield.engine.solver.Observation(config.rows(), config.cols(), config.mines(), visible);
    }

    public Snapshot snapshot() {
        StringBuilder faces = new StringBuilder(covers.length);
        java.util.BitSet bits = new java.util.BitSet(mines.length);
        for (int i = 0; i < covers.length; i++) {
            if (mines[i])
                bits.set(i);
            faces.append(switch (covers[i]) {
                case HIDDEN -> '.';
                case OPEN -> 'O';
                case FLAG -> 'F';
                case QUESTION -> '?';
                default -> throw new IllegalStateException("Unexpected cover");
            });
        }
        String layout = java.util.Base64.getEncoder().encodeToString(bits.toByteArray());
        return new Snapshot(1, config, first, exploded, layout, faces.toString(), flags, state, elapsedMillis());
    }

    /** Khôi phục layout thật và tính lại các bộ đếm để kiểm tra dữ liệu lưu. */
    public static Board restore(Snapshot s, LongSupplier clock) {
        Board b = new Board(s.config(), clock);
        int size = b.mines.length;
        var bits = java.util.BitSet.valueOf(java.util.Base64.getDecoder().decode(s.layout()));
        if (s.covers().length() != size || bits.length() > size || s.first() < -1 || s.first() >= size
                || s.exploded() < -1 || s.exploded() >= size || s.state() == State.GENERATING
                || bits.cardinality() != (s.first() < 0 ? 0 : s.config().mines()))
            throw corrupt();
        for (int i = 0; i < size; i++) {
            b.mines[i] = bits.get(i);
            if (b.mines[i])
                b.neighbors(i, j -> b.clues[j]++);
            b.covers[i] = switch (s.covers().charAt(i)) {
                case '.' -> Face.HIDDEN;
                case 'F' -> Face.FLAG;
                case '?' -> Face.QUESTION;
                case 'O' -> Face.OPEN;
                default -> throw corrupt();
            };
            if (b.covers[i] == Face.FLAG)
                b.flags++;
            if (b.covers[i] == Face.OPEN) {
                if (b.mines[i])
                    throw corrupt();
                b.opened++;
            }
        }
        if (s.flags() != b.flags
                || (s.first() < 0 && (b.opened != 0 || (s.state() != State.READY && s.state() != State.ABANDONED)))
                || (s.first() >= 0 && (b.covers[s.first()] != Face.OPEN || s.state() == State.READY))
                || (s.exploded() >= 0 && (!bits.get(s.exploded()) || s.state() != State.LOST))
                || ((s.state() == State.WON) != (b.opened == size - s.config().mines())))
            throw corrupt();
        b.first = s.first();
        b.exploded = s.exploded();
        b.state = s.state();
        b.setElapsed(s.elapsedMs());
        return b;
    }

    private static IllegalArgumentException corrupt() {
        return new IllegalArgumentException("Invalid board snapshot");
    }

    public void setElapsed(long millis) {
        if (millis < 0)
            throw corrupt();
        accumulated = Math.multiplyExact(millis, 1_000_000);
        began = nanoClock.getAsLong();
    }

    public void expire() {
        if (state == State.PLAYING)
            stop(State.LOST);
    }

    private int index(int row, int col) {
        if (row < 0 || row >= config.rows() || col < 0 || col >= config.cols()) {
            throw new IndexOutOfBoundsException("(" + row + "," + col + ")");
        }
        return row * config.cols() + col;
    }

    /** @return mặt công khai của ô; chỉ ván thua mới lật các mìn còn ẩn. */
    public Face face(int row, int col) {
        int i = index(row, col);
        if (state == State.LOST) {
            if (i == exploded)
                return Face.EXPLODED;
            if (mines[i] && covers[i] != Face.FLAG)
                return Face.MINE;
            if (!mines[i] && covers[i] == Face.FLAG)
                return Face.WRONG_FLAG;
        }
        return covers[i];
    }

    /** @return số gợi ý của ô đã mở hoặc -1 khi bị che. */
    public int clue(int row, int col) {
        int i = index(row, col);
        return covers[i] == Face.OPEN ? clues[i] : -1;
    }

    private void neighbors(int cell, IntConsumer visit) {
        int row = cell / config.cols();
        int col = cell % config.cols();
        for (int r = Math.max(0, row - 1); r <= Math.min(config.rows() - 1, row + 1); r++) {
            for (int c = Math.max(0, col - 1); c <= Math.min(config.cols() - 1, col + 1); c++) {
                int next = r * config.cols() + c;
                if (next != cell)
                    visit.accept(next);
            }
        }
    }

    private void generate(int start) {
        boolean[] reserved = new boolean[covers.length];
        reserved[start] = true;
        if (config.safeArea())
            neighbors(start, i -> reserved[i] = true);
        int[] pool = new int[covers.length];
        int count = 0;
        for (int i = 0; i < covers.length; i++) {
            if (!reserved[i])
                pool[count++] = i;
        }
        if (count < config.mines()) {
            count = 0;
            for (int i = 0; i < covers.length; i++) {
                if (i != start)
                    pool[count++] = i;
            }
        }
        // Fisher–Yates từng phần: rút ô từ phần chưa chọn, không thử ngẫu nhiên lại khi bàn dày.
        Random random = new Random(config.seed());
        for (int i = 0; i < config.mines(); i++) {
            int pick = random.nextInt(count);
            int mine = pool[pick];
            pool[pick] = pool[--count];
            mines[mine] = true;
            neighbors(mine, j -> clues[j]++);
        }
        first = start;
        began = nanoClock.getAsLong();
        state = State.PLAYING;
    }

    /** Mở ô chưa cắm cờ; lệnh lặp hoặc lệnh ở trạng thái khóa không đổi bàn. */
    public void reveal(int row, int col) {
        int i = index(row, col);
        if ((state != State.READY && state != State.PLAYING) || covers[i] == Face.FLAG || covers[i] == Face.OPEN)
            return;
        if (state == State.READY)
            generate(i);
        openArea(i);
        checkWin();
    }

    private void openArea(int cell) {
        if (state != State.PLAYING || covers[cell] == Face.FLAG || covers[cell] == Face.OPEN)
            return;
        if (mines[cell]) {
            exploded = cell;
            stop(State.LOST);
            return;
        }
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        uncover(cell, queue);
        while (!queue.isEmpty()) {
            neighbors(queue.removeFirst(), i -> {
                if (covers[i] != Face.FLAG && covers[i] != Face.OPEN)
                    uncover(i, queue);
            });
        }
    }

    private void uncover(int i, ArrayDeque<Integer> queue) {
        // Đánh dấu ngay lúc đưa vào hàng đợi để hai ô trống kề nhau không xếp trùng.
        covers[i] = Face.OPEN;
        opened++;
        if (clues[i] == 0)
            queue.addLast(i);
    }

    private void checkWin() {
        if (state == State.PLAYING && opened == covers.length - config.mines())
            stop(State.WON);
    }

    /** Luân phiên ẩn/cờ/nghi vấn theo tùy chọn, kể cả trước lượt đầu. */
    public void mark(int row, int col) {
        int i = index(row, col);
        if (state != State.READY && state != State.PLAYING)
            return;
        switch (covers[i]) {
            case HIDDEN -> {
                covers[i] = Face.FLAG;
                flags++;
            }
            case FLAG -> {
                covers[i] = config.questionMarks() ? Face.QUESTION : Face.HIDDEN;
                flags--;
            }
            case QUESTION -> covers[i] = Face.HIDDEN;
            default -> {
            }
        }
    }

    /** Mở hàng xóm khi số cờ bằng số gợi ý; cờ đặt sai có thể làm nổ mìn. */
    public void chord(int row, int col) {
        int i = index(row, col);
        if (state != State.PLAYING || covers[i] != Face.OPEN || clues[i] == 0)
            return;
        int[] adjacentFlags = {0};
        neighbors(i, n -> {
            if (covers[n] == Face.FLAG)
                adjacentFlags[0]++;
        });
        if (adjacentFlags[0] == clues[i]) {
            neighbors(i, this::openArea);
            checkWin();
        }
    }

    public void pause() {
        if (state == State.PLAYING)
            stop(State.PAUSED);
    }

    public void resume() {
        if (state == State.PAUSED) {
            began = nanoClock.getAsLong();
            state = State.PLAYING;
        }
    }

    public void abandon() {
        if (state == State.READY || state == State.PLAYING || state == State.PAUSED)
            stop(State.ABANDONED);
    }

    private void stop(State next) {
        if (state == State.PLAYING)
            accumulated += nanoClock.getAsLong() - began;
        state = next;
    }

    /**
     * Tái lập bố trí với đúng seed và lượt đầu; không chia sẻ mảng hay thời gian
     * ván cũ.
     */
    public Board restartSame() {
        Board replay = new Board(config, nanoClock);
        if (first >= 0) {
            System.arraycopy(mines, 0, replay.mines, 0, mines.length);
            System.arraycopy(clues, 0, replay.clues, 0, clues.length);
            replay.first = first;
            replay.state = State.PLAYING;
            replay.began = nanoClock.getAsLong();
            replay.openArea(first);
            replay.checkWin();
        }
        return replay;
    }
}
