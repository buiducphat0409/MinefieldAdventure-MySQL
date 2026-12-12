import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Tạo tài nguyên gốc với Java 17 từ thư mục gốc dự án. */
public class GeneratePixelArt {
    private static final int TILE = 24;
    private static final int INK = 0x142332;
    private static final int GOLD = 0xffce78;
    private static final int WHITE = 0xfff4db;
    private static final int AQUA = 0x77e3d3;
    private static final int RED = 0xf98284;
    private static final String[] WORLDS = {"forest", "mine", "desert", "ice", "lava"};
    private static final int[][] COLORS = {
        {0x386954, 0x234938, 0x5e9b63, 0x9c7152},
        {0x555e7a, 0x373c55, 0x8fb6c7, 0x64dfdf},
        {0xa26b49, 0x623e37, 0xe6b46c, 0xffda93},
        {0x507e9b, 0x344968, 0x99d3e6, 0xd3edf6},
        {0x684650, 0x392b40, 0xad5960, 0xfa8f58}
    };
    private static final Path ROOT = Path.of("src/main/resources/assets");

    public static void main(String[] args) throws IOException {
        BufferedImage logo = image(24, 24);
        var g = logo.createGraphics();
        rect(g, INK, 1, 1, 22, 22); rect(g, AQUA, 3, 3, 18, 18);
        rect(g, 0x28746e, 4, 4, 16, 16);
        rect(g, 0x41968a, 4, 4, 7, 7); rect(g, 0x41968a, 12, 12, 8, 8);
        rect(g, WHITE, 10, 7, 2, 11); rect(g, WHITE, 7, 17, 8, 2);
        polygon(g, GOLD, 12, 6, 18, 8, 18, 11, 12, 13);
        rect(g, AQUA, 5, 5, 2, 2); rect(g, AQUA, 17, 16, 2, 2);
        g.dispose();
        write("branding/compass.png", logo);
        ico(ROOT.resolve("branding/minefield.ico"), logo);
        write("branding/expedition.png", expedition(logo));
        for (int world = 0; world < WORLDS.length; world++) {
            write("tilesets/" + WORLDS[world] + ".png", tiles(world));
            write("worlds/" + WORLDS[world] + ".png", landscape(world));
        }
        for (int outfit = 0; outfit < 2; outfit++) {
            var atlas = image(4 * TILE, 3 * TILE);
            g = atlas.createGraphics();
            for (int direction = 0; direction < 4; direction++) {
                for (int frame = 0; frame < 3; frame++) {
                    avatar(g, direction * TILE, frame * TILE, direction, frame, outfit == 1);
                }
            }
            g.dispose();
            write("sprites/" + (outfit == 0 ? "explorer" : "ranger") + ".png", atlas);
        }
        String[] symbols = {"shield", "heal", "radar", "lantern", "clock", "rewind", "ranger", "dusk",
                "flag", "mine", "key", "door", "open-door", "chest", "exit", "lock", "star", "logic",
                "coin", "calendar", "mission", "rank", "compass", "forest", "ice", "lava", "wrong"};
        var atlas = image(symbols.length * TILE, TILE);
        g = atlas.createGraphics();
        for (int i = 0; i < symbols.length; i++) {
            g.translate(i * TILE, 0);
            symbol(g, symbols[i]);
            g.translate(-i * TILE, 0);
        }
        g.dispose();
        write("icons/symbols.png", atlas);
    }

    private static BufferedImage expedition(BufferedImage logo) {
        var band = image(192, 56);
        var g = band.createGraphics();
        rect(g, 0x162638, 0, 0, 192, 56);
        var hills = landscape(0);
        g.drawImage(hills, 80, 2, 192, 56, 0, 0, 96, 48, null);
        polygon(g, 0x23564f, 60, 56, 88, 32, 131, 27, 192, 37, 192, 56);
        polygon(g, 0x9c7152, 101, 56, 144, 35, 170, 34, 123, 56);
        for (int i = 0; i < 12; i++) {
            int x = 10 + i % 6 * 10, y = 17 + i / 6 * 10;
            rect(g, i == 8 ? 0x407e76 : 0x284354, x, y, 9, 9);
            if (i % 3 == 2) rect(g, AQUA, x + 3, y + 3, 2, 2);
        }
        g.drawImage(logo, 28, 10, 28, 28, null);
        avatar(g, 121, 25, 1, 0, false);
        g.translate(151, 27);
        symbol(g, "flag");
        g.translate(-151, -27);
        rect(g, AQUA, 0, 54, 192, 2);
        g.dispose();
        return band;
    }

    private static BufferedImage tiles(int world) {
        int[] c = COLORS[world];
        var atlas = image(TILE * 8, TILE);
        var g = atlas.createGraphics();
        for (int tile = 0; tile < 8; tile++) {
            g.translate(tile * TILE, 0);
            if (tile == 6 || tile == 7) {
                rect(g, tile == 6 ? 0x243042 : 0x171f2e, 0, 0, TILE, TILE);
                rect(g, 0x303b4e, 1, 1, 22, 1);
            } else {
                rect(g, tile == 4 ? c[1] : c[0], 0, 0, TILE, TILE);
                if (tile == 5) {
                    switch (world) {
                        case 0 -> {
                            rect(g, 0x563e38, 0, 0, 24, 24);
                            for (int y = 0; y < 24; y += 6) {
                                rect(g, c[3], 0, y, 24, 4);
                                rect(g, c[2], (y * 3) % 19, y + 1, 3, 1);
                            }
                        }
                        case 1 -> {
                            polygon(g, c[0], 0, 4, 9, 0, 19, 4, 24, 12, 17, 24, 2, 23);
                            polygon(g, c[3], 9, 4, 13, 7, 12, 16, 7, 19, 6, 10);
                            polygon(g, c[2], 17, 8, 22, 11, 18, 19, 14, 15);
                        }
                        case 2 -> {
                            rect(g, c[1], 0, 0, 24, 24);
                            for (int y = 0; y < 24; y += 8) {
                                rect(g, c[2], 0, y, 24, 6);
                                rect(g, c[1], y % 15 + 4, y, 2, 7);
                            }
                        }
                        case 3 -> {
                            polygon(g, c[2], 0, 4, 8, 1, 24, 6, 24, 20, 13, 24, 0, 20);
                            polygon(g, c[3], 2, 8, 11, 4, 15, 7, 6, 19, 2, 19);
                            polygon(g, c[0], 14, 12, 24, 8, 24, 21, 7, 24);
                        }
                        default -> {
                            rect(g, c[1], 0, 0, 24, 24);
                            polygon(g, c[0], 0, 2, 11, 1, 21, 8, 24, 22, 4, 24);
                            polygon(g, c[3], 9, 0, 12, 0, 14, 9, 21, 12, 24, 21, 22, 21, 18, 14, 11, 11);
                        }
                    }
                } else {
                    ground(g, world, tile);
                    rect(g, tile == 4 ? c[0] : c[1], 0, 23, 24, 1);
                }
            }
            g.translate(-tile * TILE, 0);
        }
        g.dispose();
        return atlas;
    }

    private static void ground(Graphics2D g, int world, int tile) {
        int[] c = COLORS[world];
        int accent = tile == 4 ? c[0] : c[2];
        int x = 3 + tile * 3;
        switch (world) {
            case 0 -> {
                rect(g, accent, x, 5, 2, 4); rect(g, accent, x + 3, 7, 2, 2);
                rect(g, c[3], 3, 16 + tile, 5, 2); rect(g, c[1], 15, 17, 3, 2);
            }
            case 1 -> {
                rect(g, c[1], 0, 8 + tile, 24, 1);
                rect(g, accent, 4, 5 + tile, 7, 1); rect(g, accent, 14, 17, 6, 2);
            }
            case 2 -> {
                rect(g, accent, 2 + tile, 7, 9, 1); rect(g, accent, 7 + tile, 6, 10, 1);
                rect(g, c[1], 6, 18, 3, 1); rect(g, accent, 16, 16, 6, 1);
            }
            case 3 -> {
                polygon(g, accent, x, 5, x + 5, 4, x + 2, 7, x - 2, 10);
                rect(g, accent, 4, 17 + tile, 7, 1); rect(g, c[1], 15, 13, 5, 1);
            }
            default -> {
                rect(g, c[1], x, 5, 4, 2); rect(g, c[1], x + 3, 7, 5, 1);
                rect(g, accent, 5, 15 + tile, 2, 1); rect(g, accent, 17, 9, 1, 1);
            }
        }
    }

    private static BufferedImage landscape(int world) {
        int[] c = COLORS[world];
        var result = image(96, 48);
        var g = result.createGraphics();
        rect(g, c[1], 0, 0, 96, 48);
        rect(g, c[3], 67 - world * 6, 6, 10, 10);
        polygon(g, c[0], 0, 27, 12, 18, 21, 19, 33, 10, 53, 27, 73, 19, 87, 23, 96, 16, 96, 48, 0, 48);
        polygon(g, c[1], 0, 34, 17, 28, 34, 36, 55, 30, 74, 35, 96, 27, 96, 48, 0, 48);
        switch (world) {
            case 0 -> {
                for (int x : new int[]{10, 27, 66, 79}) {
                    rect(g, c[3], x + 5, 32, 3, 6);
                    polygon(g, c[2], x + 6, 14, x + 13, 33, x, 33);
                }
                polygon(g, c[3], 31, 48, 42, 48, 59, 33, 54, 33);
            }
            case 1 -> {
                polygon(g, c[3], 19, 34, 24, 18, 31, 23, 30, 36);
                polygon(g, c[2], 33, 37, 40, 23, 46, 27, 44, 38);
                rect(g, c[3], 65, 36, 22, 2); rect(g, c[2], 63, 40, 27, 2);
            }
            case 2 -> {
                rect(g, c[2], 38, 20, 28, 4); rect(g, c[2], 42, 24, 4, 12);
                rect(g, c[2], 58, 24, 4, 12); rect(g, c[3], 34, 36, 36, 3);
                polygon(g, c[2], 10, 38, 25, 23, 37, 38);
            }
            case 3 -> {
                polygon(g, c[3], 20, 27, 33, 10, 45, 21, 39, 22, 32, 18, 28, 24);
                polygon(g, c[2], 57, 40, 64, 21, 72, 31, 67, 40);
                polygon(g, c[3], 68, 41, 76, 28, 82, 34, 79, 42);
            }
            default -> {
                rect(g, c[2], 34, 17, 26, 19);
                for (int x = 34; x < 60; x += 8) rect(g, c[2], x, 13, 4, 4);
                rect(g, c[1], 44, 24, 7, 12);
                polygon(g, c[3], 0, 42, 23, 39, 35, 43, 58, 39, 74, 42, 96, 38, 96, 48, 0, 48);
            }
        }
        g.dispose();
        return result;
    }

    private static void avatar(Graphics2D g, int x, int y, int direction, int frame, boolean ranger) {
        g.translate(x, y);
        int coat = ranger ? 0x4d9657 : 0x378fa4;
        int trim = ranger ? 0xaad078 : 0x81dfeb;
        int leg = frame == 1 ? 2 : frame == 2 ? -2 : 0;
        rect(g, INK, 5, 20, 14, 2);
        rect(g, 0x273450, 7, 15, 4, 5 + leg); rect(g, 0x273450, 13, 15, 4, 5 - leg);
        rect(g, INK, 5, 9, 14, 9); rect(g, coat, 6, 10, 12, 7);
        rect(g, trim, 7, 11, 10, 2); rect(g, 0x4f3d40, 7, 15, 10, 2);
        rect(g, INK, 6, 3, 12, 8); rect(g, 0xeeb584, 7, 6, 10, 4);
        rect(g, ranger ? 0x4b593a : 0x398fa5, 7, 3, 10, 4);
        rect(g, ranger ? 0x8eaa5d : 0x8cdbdd, ranger ? 4 : 7, 6, ranger ? 16 : 10, 2);
        switch (direction) {
            case 0 -> {
                rect(g, coat, 7, 8, 10, 3); rect(g, GOLD, 9, 11, 6, 5);
            }
            case 1 -> rect(g, INK, 15, 8, 2, 2);
            case 2 -> {
                rect(g, INK, 8, 8, 2, 2); rect(g, INK, 14, 8, 2, 2);
            }
            case 3 -> rect(g, INK, 7, 8, 2, 2);
        }
        g.translate(-x, -y);
    }

    private static void symbol(Graphics2D g, String code) {
        switch (code) {
            case "shield" -> {
                polygon(g, INK, 3, 4, 12, 2, 21, 4, 20, 15, 12, 22, 4, 15);
                polygon(g, AQUA, 5, 6, 12, 4, 19, 6, 18, 14, 12, 19, 6, 14);
                rect(g, WHITE, 11, 7, 2, 9); rect(g, WHITE, 8, 10, 8, 2);
            }
            case "heal" -> {
                rect(g, INK, 5, 8, 14, 13); rect(g, 0x8d5546, 8, 3, 8, 4);
                rect(g, WHITE, 9, 7, 6, 2); rect(g, RED, 7, 10, 10, 9);
                rect(g, WHITE, 11, 11, 2, 7); rect(g, WHITE, 9, 13, 6, 2);
            }
            case "radar", "logic", "compass" -> {
                polygon(g, INK, 12, 1, 23, 12, 12, 23, 1, 12);
                polygon(g, AQUA, 12, 4, 20, 12, 12, 20, 4, 12);
                polygon(g, 0x23576a, 12, 6, 18, 12, 12, 18, 6, 12);
                polygon(g, code.equals("logic") ? WHITE : GOLD, 15, 7, 14, 14, 8, 17, 10, 10);
            }
            case "lantern" -> {
                rect(g, INK, 6, 7, 12, 14); rect(g, GOLD, 8, 9, 8, 9);
                rect(g, WHITE, 10, 11, 4, 5); rect(g, 0x8b6852, 10, 4, 4, 3);
            }
            case "clock", "coin" -> {
                rect(g, INK, 4, 4, 16, 16); rect(g, GOLD, 6, 6, 12, 12);
                rect(g, 0xa95d45, 11, 8, 2, 6);
                rect(g, 0xa95d45, code.equals("clock") ? 12 : 9, 13, 4, 2);
            }
            case "rewind" -> {
                rect(g, INK, 3, 3, 18, 18); rect(g, 0xa3a2f3, 5, 5, 14, 14);
                polygon(g, INK, 7, 11, 13, 7, 13, 9, 17, 9, 17, 16, 12, 16, 12, 14, 15, 14, 15, 12, 13, 12, 13, 15);
            }
            case "ranger" -> avatar(g, 0, 0, 2, 0, true);
            case "dusk" -> {
                rect(g, INK, 3, 4, 18, 16); rect(g, 0xac6894, 5, 6, 14, 12);
                rect(g, GOLD, 10, 8, 6, 5); polygon(g, 0x593b68, 5, 15, 10, 11, 15, 16, 19, 13, 19, 18, 5, 18);
            }
            case "flag" -> {
                rect(g, INK, 6, 3, 3, 18); rect(g, WHITE, 7, 4, 1, 15);
                polygon(g, RED, 9, 3, 20, 6, 20, 10, 9, 13);
                rect(g, INK, 4, 19, 12, 3); rect(g, WHITE, 6, 20, 8, 1);
            }
            case "mine", "wrong" -> {
                rect(g, INK, 10, 2, 4, 20); rect(g, INK, 2, 10, 20, 4);
                rect(g, INK, 5, 5, 14, 14); rect(g, RED, 7, 7, 10, 10);
                rect(g, WHITE, 8, 8, 3, 3);
                if (code.equals("wrong")) {
                    polygon(g, WHITE, 4, 3, 21, 19, 19, 21, 2, 5);
                    polygon(g, WHITE, 19, 3, 21, 5, 5, 21, 3, 19);
                }
            }
            case "key" -> {
                rect(g, INK, 2, 6, 10, 12); rect(g, GOLD, 4, 8, 6, 8);
                rect(g, INK, 6, 10, 2, 4); rect(g, GOLD, 9, 10, 12, 4);
                rect(g, GOLD, 16, 13, 2, 4); rect(g, GOLD, 19, 13, 2, 4);
            }
            case "door", "open-door", "lock", "exit" -> {
                if (code.equals("lock")) {
                    rect(g, INK, 6, 4, 12, 9); rect(g, WHITE, 8, 5, 8, 7);
                    rect(g, INK, 10, 7, 4, 5); rect(g, GOLD, 5, 11, 14, 9);
                    rect(g, INK, 11, 14, 2, 4);
                } else {
                    rect(g, INK, 4, 2, 16, 20); rect(g, 0xc68b67, 6, 4, 12, 17);
                    rect(g, code.equals("door") ? 0x76475a : 0x295d62, 8, 6, 8, 15);
                    if (code.equals("exit")) {
                        polygon(g, AQUA, 10, 9, 14, 9, 14, 7, 18, 12, 14, 17, 14, 14, 10, 14);
                    } else if (code.equals("door")) {
                        rect(g, GOLD, 11, 11, 3, 4);
                    }
                }
            }
            case "chest" -> {
                rect(g, INK, 3, 7, 18, 13); rect(g, 0x965344, 5, 9, 14, 9);
                rect(g, GOLD, 5, 11, 14, 2); rect(g, GOLD, 10, 12, 4, 4);
            }
            case "star", "rank" -> {
                polygon(g, INK, 12, 1, 16, 8, 23, 8, 18, 14, 20, 22, 12, 18, 4, 22, 6, 14, 1, 8, 8, 8);
                polygon(g, code.equals("star") ? GOLD : AQUA, 12, 4, 15, 10, 20, 10, 16, 14, 17, 18, 12, 16, 7, 18, 8, 14, 4, 10, 9, 10);
            }
            case "calendar", "mission" -> {
                rect(g, INK, 4, 4, 16, 17); rect(g, WHITE, 6, 6, 12, 13);
                rect(g, code.equals("mission") ? AQUA : RED, 6, 6, 12, 3);
                polygon(g, 0x327363, 8, 13, 10, 11, 12, 14, 16, 10, 17, 12, 12, 17);
            }
            case "forest" -> {
                rect(g, 0xb27758, 10, 15, 4, 6);
                polygon(g, 0x48ad79, 12, 3, 21, 17, 3, 17);
                polygon(g, AQUA, 12, 3, 17, 13, 7, 13);
            }
            case "ice" -> {
                polygon(g, 0x559dd1, 12, 2, 21, 10, 19, 19, 12, 22, 4, 16, 4, 9);
                polygon(g, WHITE, 12, 4, 16, 10, 11, 17, 7, 12);
            }
            case "lava" -> {
                polygon(g, RED, 3, 19, 9, 7, 13, 2, 20, 15, 19, 21);
                polygon(g, GOLD, 8, 19, 13, 10, 16, 19);
            }
            default -> throw new IllegalArgumentException(code);
        }
    }

    private static BufferedImage image(int width, int height) {
        return new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    }

    private static void rect(Graphics2D g, int color, int x, int y, int w, int h) {
        g.setColor(new Color(color));
        g.fillRect(x, y, w, h);
    }

    private static void polygon(Graphics2D g, int color, int... points) {
        var shape = new Polygon();
        for (int i = 0; i < points.length; i += 2) shape.addPoint(points[i], points[i + 1]);
        g.setColor(new Color(color));
        g.fillPolygon(shape);
    }

    private static void write(String destination, BufferedImage image) throws IOException {
        Path file = ROOT.resolve(destination);
        Files.createDirectories(file.getParent());
        if (!ImageIO.write(image, "png", file.toFile())) throw new IOException("No PNG writer");
    }

    private static void ico(Path file, BufferedImage logo) throws IOException {
        int[] sizes = {16, 24, 32, 48, 256};
        var embedded = new byte[sizes.length][];
        for (int i = 0; i < sizes.length; i++) {
            var out = new ByteArrayOutputStream();
            var scaled = image(sizes[i], sizes[i]);
            var g = scaled.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(logo, 0, 0, sizes[i], sizes[i], null);
            g.dispose();
            ImageIO.write(scaled, "png", out);
            embedded[i] = out.toByteArray();
        }
        try (var out = new DataOutputStream(Files.newOutputStream(file))) {
            out.writeShort(0); out.writeShort(Short.reverseBytes((short) 1));
            out.writeShort(Short.reverseBytes((short) sizes.length));
            int offset = 6 + sizes.length * 16;
            for (int i = 0; i < sizes.length; i++) {
                out.writeByte(sizes[i]); out.writeByte(sizes[i]); out.writeShort(0);
                out.writeShort(Short.reverseBytes((short) 1)); out.writeShort(Short.reverseBytes((short) 32));
                out.writeInt(Integer.reverseBytes(embedded[i].length)); out.writeInt(Integer.reverseBytes(offset));
                offset += embedded[i].length;
            }
            for (var png : embedded) out.write(png);
        }
    }
}
