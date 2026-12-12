package com.minefield.view;

import com.minefield.adventure.AdventureLevel.Direction;
import com.minefield.engine.PlayerLevel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import javax.swing.Icon;

/** Classpath artwork shared by live views, recordings and desktop previews. */
final class GameArt {
    private static final Logger LOG = Logger.getLogger(GameArt.class.getName());
    private static final int CELL = 24;
    private static final List<String> WORLDS = List.of("forest", "mine", "desert", "ice", "lava");
    private static final List<String> SYMBOLS = List.of("shield", "heal", "radar", "lantern", "clock",
            "rewind", "ranger", "dusk", "flag", "mine", "key", "door", "open-door", "chest", "exit",
            "lock", "star", "logic", "coin", "calendar", "mission", "rank", "compass", "forest", "ice",
            "lava", "wrong");
    private static final Map<String, Optional<BufferedImage>> IMAGES = new ConcurrentHashMap<>();
    private static final Map<String, String> ITEMS = Map.of("shield", "shield", "heal", "heal",
            "detector", "radar", "lantern", "lantern", "extra-time", "clock", "undo", "rewind",
            "outfit-ranger", "ranger", "theme-dusk", "dusk");

    private GameArt() {}

    /** Nạp trước lúc dựng cửa sổ. Kết quả lỗi được cache để paint không lặp I/O. */
    static void preload() {
        image("branding/compass.png");
        image("branding/expedition.png");
        image("icons/symbols.png");
        image("sprites/explorer.png");
        image("sprites/ranger.png");
        for (String world : WORLDS) {
            image("tilesets/" + world + ".png");
            image("worlds/" + world + ".png");
        }
    }

    static Optional<BufferedImage> image(String path) {
        return IMAGES.computeIfAbsent(path, key -> {
            try (var stream = GameArt.class.getResourceAsStream("/assets/" + key)) {
                BufferedImage image = stream == null ? null : ImageIO.read(stream);
                if (image == null) LOG.log(Level.WARNING, "Missing or invalid game artwork: {0}", key);
                return Optional.ofNullable(image);
            } catch (IOException failure) {
                LOG.log(Level.WARNING, "Could not load game artwork " + key, failure);
                return Optional.empty();
            }
        });
    }

    static Icon logo(int size) {
        return new ArtIcon("branding/compass.png", 0, 0, CELL, CELL, size, size);
    }

    static Icon expedition() {
        return new ArtIcon("branding/expedition.png", 0, 0, 192, 56, 384, 112);
    }

    static Icon item(String code, int size) {
        return icon(ITEMS.getOrDefault(code, "chest"), size);
    }

    static Icon avatar(String code, int size) {
        return icon(List.of("forest", "ice", "lava").contains(code) ? code : "compass", size);
    }

    static Icon level(PlayerLevel level, int size) {
        String badge = switch (level.titleKey()) {
            case "progress.title.explorer" -> "compass";
            case "progress.title.specialist" -> "shield";
            case "progress.title.tactician" -> "logic";
            case "progress.title.legend" -> "star";
            case "progress.title.master" -> "rank";
            default -> "flag";
        };
        return icon(badge, size);
    }

    static Icon icon(String symbol, int size) {
        int index = Math.max(0, SYMBOLS.indexOf(symbol));
        return new ArtIcon("icons/symbols.png", index * CELL, 0, CELL, CELL, size, size);
    }

    static void symbol(Graphics2D g, String symbol, int x, int y, int size) {
        int index = Math.max(0, SYMBOLS.indexOf(symbol));
        if (!draw(g, image("icons/symbols.png").orElse(null), index * CELL, 0, CELL, CELL, x, y, size, size))
            fallback(g, x, y, size, size);
    }

    static void terrain(Graphics2D g, int world, int tile, int x, int y, int size, Color fallback) {
        var art = image("tilesets/" + worldName(world) + ".png").orElse(null);
        if (!draw(g, art, tile * CELL, 0, CELL, CELL, x, y, size, size)) {
            g.setColor(fallback);
            g.fillRect(x, y, size, size);
        }
    }

    static void landscape(Graphics2D g, int world, int x, int y, int width, int height) {
        draw(g, image("worlds/" + worldName(world) + ".png").orElse(null), 0, 0, 96, 48, x, y, width, height);
    }

    static void player(Graphics2D g, boolean ranger, Direction direction, int x, int y, int size) {
        player(g, ranger, direction, 0, x, y, size);
    }

    /** Hàng 0 là đứng, hàng 1 và 2 là hai bước trong atlas hiện có. */
    static void player(Graphics2D g, boolean ranger, Direction direction, int frame, int x, int y, int size) {
        int column = switch (direction) {
            case NORTH -> 0;
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
        };
        var art = image(ranger ? "sprites/ranger.png" : "sprites/explorer.png").orElse(null);
        if (!draw(g, art, column * CELL, frame * CELL, CELL, CELL, x, y, size, size)) {
            g.setColor(ranger ? Color.ORANGE : Color.CYAN);
            g.fillOval(x + size / 4, y + size / 6, size / 2, size * 2 / 3);
        }
    }

    private static String worldName(int world) {
        return WORLDS.get(Math.max(1, Math.min(WORLDS.size(), world)) - 1);
    }

    private static boolean draw(Graphics2D g, BufferedImage art, int sx, int sy, int sw, int sh,
            int x, int y, int width, int height) {
        if (art == null || art.getWidth() < sx + sw || art.getHeight() < sy + sh) return false;
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(art, x, y, x + width, y + height, sx, sy, sx + sw, sy + sh, null);
        return true;
    }

    private static void fallback(Graphics2D g, int x, int y, int width, int height) {
        g.setColor(new Color(0x76bad0));
        int inset = Math.max(2, width / 4);
        g.drawRect(x + inset, y + inset, width - 2 * inset, height - 2 * inset);
        g.drawLine(x + inset, y + inset, x + width - inset, y + height - inset);
    }

    private record ArtIcon(String path, int sx, int sy, int sw, int sh, int width, int height) implements Icon {
        @Override public int getIconWidth() { return width; }
        @Override public int getIconHeight() { return height; }

        @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
            var g = (Graphics2D) graphics.create();
            try {
                if (!draw(g, image(path).orElse(null), sx, sy, sw, sh, x, y, width, height)) {
                    fallback(g, x, y, width, height);
                }
            } finally {
                g.dispose();
            }
        }
    }
}
