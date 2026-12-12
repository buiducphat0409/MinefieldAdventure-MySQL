package com.minefield.dao;

import com.minefield.database.Database;
import com.minefield.database.MySqlConnectionFactory;
import com.minefield.engine.GameMode;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import com.minefield.engine.BoardConfig;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Đọc cấu hình Classic trong migration cho màn hình chọn độ khó. */
public final class DifficultyDao {
    private final Database database;
    private final MySqlConnectionFactory mysql;

    public DifficultyDao(Database database) {
        this.database = database;
        this.mysql = null;
    }

    public DifficultyDao(MySqlConnectionFactory mysql) {
        this.database = null;
        this.mysql = java.util.Objects.requireNonNull(mysql);
    }

    private Connection open() throws SQLException { return mysql == null ? database.open() : mysql.open(); }

    /** Danh mục mode lấy trực tiếp từ seed của schema đã chọn. */
    public List<GameMode> modes() throws SQLException {
        var modes = new ArrayList<GameMode>();
        try (var c = open(); var q = c.prepareStatement("SELECT code FROM game_modes ORDER BY code");
             var rows = q.executeQuery()) {
            while (rows.next()) modes.add(GameMode.valueOf(rows.getString(1)));
        } catch (IllegalArgumentException invalid) {
            throw new SQLException("Unknown game mode in catalog", "22000");
        }
        return List.copyOf(modes);
    }

    /** @return preset theo số ô tăng dần; board được gán seed mới mỗi khi bắt đầu. */
    public Map<String, BoardConfig> presets() throws SQLException {
        Map<String, BoardConfig> result = new LinkedHashMap<>();
        try (var connection = open();
             var query = connection.prepareStatement("SELECT code,`rows`,cols,mines FROM difficulty_levels ORDER BY `rows`*cols,code");
             var rows = query.executeQuery()) {
            while (rows.next()) {
                result.put(rows.getString(1), new BoardConfig(rows.getInt(2), rows.getInt(3), rows.getInt(4), 0, true, false));
            }
        }
        if (result.isEmpty()) throw new SQLException("Empty Classic catalog");
        return result;
    }
}
