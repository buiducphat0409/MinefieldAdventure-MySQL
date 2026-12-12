package com.minefield.adventure;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Cấu hình màn bất biến. Tọa độ đánh số lần lượt theo hàng. */
public record AdventureLevel(int format, String id, int world, int version, String nameVi, String nameEn, int rows,
        int cols, List<String> tiles, int hp, int damage, int moves, int seconds, int radius,
        Map<Goal, Integer> required, Map<Goal, Integer> optional, Map<Goal, Integer> stars, int treasureValue,
        String reward, String author) {
    public enum Goal {
        TREASURE, KEY, DOOR, HP, MOVES, SECONDS, EXIT
    }
    public enum Direction {
        NORTH(-1, 0), EAST(0, 1), SOUTH(1, 0), WEST(0, -1);
        final int dr, dc;
        Direction(int dr, int dc) {
            this.dr = dr;
            this.dc = dc;
        }
    }
    public AdventureLevel {
        tiles = List.copyOf(tiles);
        required = Map.copyOf(required);
        optional = Map.copyOf(optional);
        stars = Map.copyOf(stars);
    }
    public int size() {
        return rows * cols;
    }
    public char tile(int cell) {
        return tiles.get(cell / cols).charAt(cell % cols);
    }
    public int step(int cell, Direction d) {
        int r = cell / cols + d.dr, c = cell % cols + d.dc;
        return r < 0 || c < 0 || r >= rows || c >= cols ? -1 : r * cols + c;
    }
    public int distance(int a, int b) {
        return Math.abs(a / cols - b / cols) + Math.abs(a % cols - b % cols);
    }
    public int count(char token) {
        return tiles.stream().mapToInt(line -> (int) line.chars().filter(c -> c == token).count()).sum();
    }

    /** Giới hạn cấu trúc của mục tiêu theo tài nguyên ban đầu trên bản đồ. */
    public int goalLimit(Goal goal) {
        return switch (goal) {
            case KEY -> count('K');
            case TREASURE -> count('T');
            case DOOR -> count('D');
            case HP -> hp;
            case EXIT -> 1;
            default -> Integer.MAX_VALUE;
        };
    }

    /**
     * Chỉ dùng JSON trên classpath để tạo ván mới. Kiểm kiểu trước khi đưa cấu hình
     * vào engine.
     */
    public static List<AdventureLevel> catalog() {
        try (var stream = AdventureLevel.class.getResourceAsStream("/adventure/levels.json")) {
            if (stream == null)
                throw new IOException("Missing adventure/levels.json");
            var json = new GsonBuilder().setStrictness(Strictness.STRICT).create();
            var array = json.fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8), JsonArray.class);
            var levels = new ArrayList<AdventureLevel>();
            var ids = new HashSet<String>();
            for (var element : array) {
                var level = decode(element, json);
                if (!ids.add(level.id()))
                    throw new IllegalArgumentException("Duplicate level " + level.id());
                levels.add(level);
            }
            if (levels.isEmpty()) throw new IllegalArgumentException("Empty level catalog");
            return List.copyOf(levels);
        } catch (IOException | RuntimeException ex) {
            throw new IllegalArgumentException("adventure/levels.json: " + ex.getMessage(), ex);
        }
    }
    public static AdventureLevel decode(JsonElement element, Gson json) {
        try {
            var object = element.getAsJsonObject().deepCopy();
            if (!object.has("hp"))
                object.addProperty("hp", 3);
            var level = json.fromJson(object, AdventureLevel.class);
            if (!object.equals(json.toJsonTree(level)))
                throw new IllegalArgumentException("Field missing or wrong type");
            level.check();
            return level;
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("Invalid level: " + ex.getMessage(), ex);
        }
    }

    /**
     * Kiểm tra cấu trúc trước khi cấp phát lưới hoặc tìm kiếm. Mỗi ký tự chỉ chiếm
     * một tọa độ.
     */
    public void check() {
        if (format != 1 || version < 1 || id == null || !id.matches("[a-z0-9-]{1,64}") || world < 1 || world > 5
                || nameVi == null || nameVi.isBlank() || nameEn == null || nameEn.isBlank() || author == null
                || author.isBlank() || reward == null || reward.isBlank())
            throw new IllegalArgumentException("Invalid level identity/version/metadata");
        if (rows < 1 || cols < 1 || rows > 60 || cols > 60 || tiles.size() != rows)
            throw new IllegalArgumentException(id + ": invalid dimensions");
        for (int r = 0; r < rows; r++)
            if (tiles.get(r).length() != cols || !tiles.get(r).matches("[.#*SKDTX]+"))
                throw new IllegalArgumentException(id + ": invalid tile/width at row " + r);
        if (count('S') != 1 || count('X') != 1 || count('T') + count('K') + count('D') > 63)
            throw new IllegalArgumentException(id + ": expected one safe spawn, one exit and at most 63 objects");
        if (hp < 1 || hp > 100 || damage < 1 || damage > 100 || moves < 0 || seconds < 0 || radius < 0
                || radius > 120 || treasureValue < 0 || !Integer.valueOf(1).equals(required.get(Goal.EXIT)))
            throw new IllegalArgumentException(id + ": invalid rules or missing exit objective");
        for (var goals : List.of(required, optional, stars))
            goals.forEach((g, n) -> {
                if (n < 1 || n > goalLimit(g))
                    throw new IllegalArgumentException(id + ": invalid " + g + " target " + n);
            });
    }
}
