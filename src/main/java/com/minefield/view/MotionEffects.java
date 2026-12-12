package com.minefield.view;

import com.minefield.adventure.AdventureEngine.Event;
import com.minefield.service.AccountService.Motion;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.HierarchyEvent;
import java.util.BitSet;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.LongSupplier;
import javax.swing.JComponent;
import javax.swing.Timer;

/** Lịch hiển thị trên EDT. Một timer cho mỗi mặt chơi, chỉ chạy khi có hiệu ứng. */
final class MotionEffects {
    private static final int STEP_MS = 120;
    private static final int REDUCED_MS = 160;

    enum Cue {
        OPEN(0x83d8b6), FLAG(0xffcc75), UNFLAG(0xa8b7d1), BLAST(0xff7969),
        DAMAGE(0xff9aaf), SHIELD(0x79e2f3), HEAL(0x84eba3), TREASURE(0xffc85a), KEY(0xffed95),
        DOOR(0xf4ac83), RADAR(0xe2a5ff), LIGHT(0xffeda8), TIME(0xa0aaff), UNDO(0xc9bffa),
        WIN(0x78e5ad), LOSS(0xff8b87);

        final Color color;
        Cue(int rgb) { color = new Color(rgb); }

        /** Ánh xạ chỉ từ sự kiện công khai đã có trong lượt Adventure. */
        static Cue adventure(Event event) {
            return switch (event) {
                case DISCOVERED -> OPEN;
                case FLAGGED -> FLAG;
                case UNFLAGGED -> UNFLAG;
                case TRIGGERED -> BLAST;
                case DAMAGED -> DAMAGE;
                case SHIELD_SPENT, SHIELD_ACTIVATED -> SHIELD;
                case HEALED -> HEAL;
                case TREASURE -> TREASURE;
                case KEY -> KEY;
                case DOOR -> DOOR;
                case MINE_DETECTED -> RADAR;
                case LANTERN_LIT -> LIGHT;
                case TIME_EXTENDED -> TIME;
                case UNDONE -> UNDO;
                case WON -> WIN;
                case LOST_TIME, LOST_HP, LOST_MOVES -> LOSS;
                default -> null;
            };
        }

        int duration() { return this == WIN || this == LOSS ? 280 : this == BLAST ? 230 : 180; }
    }

    /** Tọa độ hiển thị theo đơn vị ô để zoom và resize dùng đúng cùng nội suy. */
    record Pose(double column, double row, int frame) {}
    private record Step(int from, int to, long began) {}
    private record Pulse(BitSet cells, Cue cue, long began) {}

    private final JComponent owner;
    private final LongSupplier clock;
    private final Timer timer;
    private final Map<Cue, Pulse> tiles = new EnumMap<>(Cue.class);
    private Motion mode = Motion.FULL;
    private Step step;
    private Pulse result;

    MotionEffects(JComponent owner) { this(owner, System::nanoTime); }

    MotionEffects(JComponent owner, LongSupplier clock) {
        this.owner = owner;
        this.clock = clock;
        timer = new Timer(16, event -> tick());
        owner.addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !owner.isShowing())
                clear();
        });
    }

    void mode(Motion value) {
        if (mode == value) return;
        mode = value;
        clear();
        timer.setRepeats(value == Motion.FULL);
        timer.setInitialDelay(16);
    }

    long now() { return clock.getAsLong(); }

    /** Thay đoạn đang vẽ bằng lượt mới nhất. Lệnh game đã được áp dụng trước khi gọi. */
    void step(int from, int to, int columns) {
        if (mode != Motion.FULL || !owner.isShowing()) return;
        int distance = Math.abs(from % columns - to % columns) + Math.abs(from / columns - to / columns);
        step = distance == 1 ? new Step(from, to, now()) : null;
        wake();
    }

    Pose pose(int cell, int columns, long now) {
        int column = cell % columns, row = cell / columns;
        if (step == null || step.to() != cell) return new Pose(column, row, 0);
        double part = fraction(step.began(), STEP_MS, now);
        if (part >= 1) return new Pose(column, row, 0);
        int fromColumn = step.from() % columns, fromRow = step.from() / columns;
        return new Pose(fromColumn + (column - fromColumn) * part, fromRow + (row - fromRow) * part,
                part < .5 ? 1 : 2);
    }

    static void add(Map<Cue, BitSet> batch, Cue cue, int cell) {
        batch.computeIfAbsent(cue, key -> new BitSet()).set(cell);
    }

    /** Một lượt hoặc flood fill ghi tối đa một nhóm theo loại hiệu ứng. */
    void play(Map<Cue, BitSet> batch, Cue outcome) {
        if (mode == Motion.OFF || !owner.isShowing() || batch.isEmpty() && outcome == null) return;
        long now = now();
        var touched = new BitSet();
        batch.values().forEach(touched::or);
        tiles.values().removeIf(pulse -> {
            pulse.cells().andNot(touched);
            return pulse.cells().isEmpty();
        });
        batch.forEach((cue, cells) -> tiles.put(cue, new Pulse((BitSet) cells.clone(), cue, now)));
        if (outcome != null) result = new Pulse(null, outcome, now);
        wake();
    }

    void tile(Graphics2D g, int cell, int x, int y, int size, long now) {
        if (tiles.isEmpty()) return;
        for (var pulse : tiles.values()) {
            if (!pulse.cells().get(cell)) continue;
            double part = fraction(pulse.began(), duration(pulse), now);
            if (part >= 1) continue;
            int inset = switch (pulse.cue()) {
                case DAMAGE, SHIELD, HEAL, KEY, LIGHT -> 5;
                default -> 2;
            };
            draw(g, pulse.cue(), x, y, size, size, inset, part);
        }
    }

    void outcome(Graphics2D g, Rectangle bounds, long now) {
        if (result == null) return;
        double part = fraction(result.began(), duration(result), now);
        if (part < 1) draw(g, result.cue(), bounds.x, bounds.y, bounds.width, bounds.height, 1, part);
    }

    private void draw(Graphics2D g, Cue cue, int x, int y, int width, int height, int inset, double part) {
        if (mode == Motion.FULL && cue == Cue.BLAST) inset += (int) (6 * (1 - part));
        if (width <= 2 * inset || height <= 2 * inset) return;
        int alpha = mode == Motion.REDUCED ? 165 : (int) (220 * (1 - part));
        var color = cue.color;
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha));
        g.drawRoundRect(x + inset, y + inset, width - 2 * inset - 1, height - 2 * inset - 1, 6, 6);
        if (width > 2 * inset + 3 && height > 2 * inset + 3)
            g.drawRoundRect(x + inset + 1, y + inset + 1, width - 2 * inset - 3, height - 2 * inset - 3, 5, 5);
    }

    private int duration(Pulse pulse) {
        return mode == Motion.REDUCED ? REDUCED_MS : pulse.cue().duration();
    }

    private static double fraction(long start, int durationMs, long now) {
        return Math.max(0, (now - start) / (durationMs * 1_000_000.0));
    }

    private void wake() {
        schedule();
        owner.repaint();
    }

    private void schedule() {
        if (step == null && result == null && tiles.isEmpty()) {
            timer.stop();
        } else if (mode == Motion.REDUCED) {
            // Viền tĩnh chỉ cần repaint khi hết hạn hoặc khi nhận cue mới.
            long now = now();
            long remaining = result == null ? Long.MAX_VALUE : reducedRemaining(result, now);
            for (var pulse : tiles.values()) remaining = Math.min(remaining, reducedRemaining(pulse, now));
            timer.setInitialDelay((int) Math.max(1, (remaining + 999_999) / 1_000_000));
            timer.restart();
        } else if (!timer.isRunning()) {
            timer.start();
        }
    }

    private static long reducedRemaining(Pulse pulse, long now) {
        return REDUCED_MS * 1_000_000L - (now - pulse.began());
    }

    void tick() {
        if (!owner.isShowing()) { clear(); return; }
        long now = now();
        if (step != null && fraction(step.began(), STEP_MS, now) >= 1) step = null;
        if (result != null && fraction(result.began(), duration(result), now) >= 1) result = null;
        tiles.values().removeIf(pulse -> fraction(pulse.began(), duration(pulse), now) >= 1);
        schedule();
        owner.repaint();
    }

    void clear() {
        boolean running = timer.isRunning();
        timer.stop();
        step = null;
        result = null;
        tiles.clear();
        if (running) owner.repaint();
    }

    boolean running() { return timer.isRunning(); }
}
