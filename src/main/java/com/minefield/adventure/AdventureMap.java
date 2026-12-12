package com.minefield.adventure;

import static com.minefield.adventure.AdventureLevel.Goal;

/**
 * Layout tĩnh dùng chung giữa engine và validator. Bit của từng vật thể ổn định
 * theo thứ tự hàng.
 */
public final class AdventureMap {
    public record Mission(int cell, long keys, long doors, long treasures) {
        public int held() {
            return Long.bitCount(keys) - Long.bitCount(doors);
        }
    }
    private final AdventureLevel level;
    private final byte[] clues;
    private final long[] bits;
    private int spawn, exit;

    public AdventureMap(AdventureLevel level) {
        level.check();
        this.level = level;
        clues = new byte[level.size()];
        bits = new long[level.size()];
        int index = 0;
        for (int i = 0; i < level.size(); i++) {
            switch (level.tile(i)) {
                case 'S' -> spawn = i;
                case 'X' -> exit = i;
                case 'K', 'D', 'T' -> bits[i] = 1L << index++;
                case '*' -> {
                    int row = i / level.cols(), col = i % level.cols();
                    for (int r = Math.max(0, row - 1); r <= Math.min(level.rows() - 1, row + 1); r++)
                        for (int c = Math.max(0, col - 1); c <= Math.min(level.cols() - 1, col + 1); c++)
                            if (r != row || c != col)
                                clues[r * level.cols() + c]++;
                }
                default -> {
                }
            }
        }
    }
    public int clue(int cell) {
        return clues[cell];
    }
    public int exit() {
        return exit;
    }
    public Mission initial() {
        return new Mission(spawn, 0, 0, 0);
    }
    boolean used(Mission m, int cell) {
        return ((m.keys | m.treasures | m.doors) & bits[cell]) != 0;
    }

    /**
     * Mở cửa bằng một chìa bất kỳ ngay trong bước đi, không thu lại vật thể đã
     * dùng.
     */
    public Mission enter(Mission m, AdventureLevel.Direction direction) {
        int to = level.step(m.cell, direction);
        if (to < 0 || level.tile(to) == '#')
            return null;
        long keys = m.keys, doors = m.doors, treasures = m.treasures;
        switch (level.tile(to)) {
            case 'K' -> keys |= bits[to];
            case 'T' -> treasures |= bits[to];
            case 'D' -> {
                if (!used(m, to) && m.held() == 0)
                    return null;
                doors |= bits[to];
            }
            default -> {
            }
        }
        return new Mission(to, keys, doors, treasures);
    }
    public boolean meets(Goal goal, int n, Mission m, int hp, int turns, long ms) {
        return switch (goal) {
            case EXIT -> m.cell == exit;
            case KEY -> Long.bitCount(m.keys) >= n;
            case DOOR -> Long.bitCount(m.doors) >= n;
            case TREASURE -> Long.bitCount(m.treasures) >= n;
            case HP -> hp >= n;
            case MOVES -> turns <= n;
            case SECONDS -> ms <= n * 1000L;
        };
    }
    public boolean complete(Mission m, int hp, int turns, long ms) {
        return level.required().entrySet().stream()
                .allMatch(e -> meets(e.getKey(), e.getValue(), m, hp, turns, ms));
    }
}
