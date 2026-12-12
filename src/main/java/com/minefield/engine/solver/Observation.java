package com.minefield.engine.solver;

/**
 * Ảnh công khai bất biến. -1 là ô ẩn, -2 là cờ do người chơi đặt, 0..8 là clue.
 */
public final class Observation {
    private final int rows, cols, mines;
    private final int[] cells;
    public Observation(int rows, int cols, int mines, int[] cells) {
        if (rows < 1 || cols < 1 || rows > 60 || cols > 60 || cells.length != rows * cols || mines < 0
                || mines > cells.length)
            throw new IllegalArgumentException("Invalid observations");
        this.rows = rows;
        this.cols = cols;
        this.mines = mines;
        this.cells = cells.clone();
        for (int clue : this.cells)
            if (clue < -2 || clue > 8)
                throw new IllegalArgumentException("Invalid clue");
    }
    public int rows() {
        return rows;
    }
    public int cols() {
        return cols;
    }
    public int mines() {
        return mines;
    }
    public int size() {
        return cells.length;
    }
    public int cell(int i) {
        return cells[i];
    }
}
