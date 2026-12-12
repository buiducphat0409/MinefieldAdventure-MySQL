package com.minefield.engine;

/** Quyền thao tác được kiểm tra ở cả engine phiên chơi và service lưu trữ. */
public enum GameMode {
    CLASSIC, CUSTOM, TRAINING, NO_GUESS, TIME_ATTACK, DAILY, ADVENTURE;

    public boolean undoAllowed() {
        return this == CUSTOM || this == TRAINING;
    }
    public boolean timedCompetition() {
        return this == TIME_ATTACK || this == DAILY;
    }
    public boolean hintsAllowed() {
        return this != TIME_ATTACK && this != ADVENTURE;
    }
    public boolean guestAllowed() {
        return this == CLASSIC || this == CUSTOM || this == TRAINING;
    }
}
