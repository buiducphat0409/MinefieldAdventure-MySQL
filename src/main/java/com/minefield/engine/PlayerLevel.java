package com.minefield.engine;

/** Cấp và tiến trình được dẫn xuất từ XP tích lũy, kể cả đối với hồ sơ cũ. */
public record PlayerLevel(long xp, int level, long earned, long required, int percent) {
    public static final int MAXIMUM = 50;

    public static long threshold(int level) {
        if (level < 1 || level > MAXIMUM) throw new IllegalArgumentException("Invalid level");
        return 50L * level * (level - 1);
    }

    public static PlayerLevel from(long xp) {
        if (xp < 0) throw new IllegalArgumentException("Negative XP");
        int level = 1;
        while (level < MAXIMUM && xp >= threshold(level + 1)) level++;
        if (level == MAXIMUM) return new PlayerLevel(xp, level, 0, 0, 100);
        long minimum = threshold(level);
        long earned = xp - minimum;
        long required = threshold(level + 1) - minimum;
        return new PlayerLevel(xp, level, earned, required, (int) (100 * earned / required));
    }

    /** Khóa danh hiệu trong ResourceBundle. */
    public String titleKey() {
        if (level == MAXIMUM) return "progress.title.master";
        if (level >= 35) return "progress.title.legend";
        if (level >= 20) return "progress.title.tactician";
        if (level >= 10) return "progress.title.specialist";
        if (level >= 5) return "progress.title.explorer";
        return "progress.title.rookie";
    }
}
