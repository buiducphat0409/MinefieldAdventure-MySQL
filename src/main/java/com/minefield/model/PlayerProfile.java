package com.minefield.model;

import com.minefield.engine.PlayerLevel;

/** Dữ liệu hồ sơ tài khoản có thể hiển thị, không chứa thông tin xác thực. */
public record PlayerProfile(String username, String displayName, String avatar, String role, long gold, long xp) {
    public int level() { return PlayerLevel.from(xp).level(); }
}
