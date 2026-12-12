package com.minefield.engine;

/** Cấu hình bàn hình chữ nhật; seed và tọa độ lượt đầu quyết định bố trí mìn phiên bản 1. */
public record BoardConfig(int rows, int cols, int mines, long seed, boolean safeArea, boolean questionMarks) {
    public BoardConfig {
        if (rows < 2 || cols < 2 || rows > 60 || cols > 60 || mines < 1 || mines >= rows * cols) {
            throw new IllegalArgumentException("Invalid board dimensions or mine count");
        }
    }

    /** @return cấu hình cùng luật và kích thước với seed mới. */
    public BoardConfig withSeed(long nextSeed) {
        return new BoardConfig(rows, cols, mines, nextSeed, safeArea, questionMarks);
    }
}
