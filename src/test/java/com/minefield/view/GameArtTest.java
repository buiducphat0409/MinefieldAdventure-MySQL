package com.minefield.view;

import com.minefield.adventure.AdventureLevel.Direction;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameArtTest {
    @Test
    void classpathContainsAllSheetsWithExpectedSizesAndCacheIdentity() {
        GameArt.preload();
        asset("branding/compass.png", 24, 24);
        asset("branding/expedition.png", 192, 56);
        asset("icons/symbols.png", 648, 24);
        asset("sprites/explorer.png", 96, 72);
        asset("sprites/ranger.png", 96, 72);
        for (String world : List.of("forest", "mine", "desert", "ice", "lava")) {
            asset("tilesets/" + world + ".png", 192, 24);
            asset("worlds/" + world + ".png", 96, 48);
        }
        assertNotNull(GameArt.class.getResource("/assets/branding/minefield.ico"));
    }

    @Test
    void allEightItemsHaveSeparateVisualsAndOutfitsHaveFourFacings() {
        var hashes = new HashSet<Integer>();
        for (String code : List.of("shield", "heal", "detector", "lantern", "extra-time", "undo",
                "outfit-ranger", "theme-dusk")) {
            var image = canvas();
            var g = image.createGraphics();
            GameArt.item(code, 24).paintIcon(null, g, 0, 0);
            g.dispose();
            assertTrue(hashes.add(hash(image)), code);
        }
        hashes.clear();
        for (boolean ranger : new boolean[]{false, true}) {
            for (Direction direction : Direction.values()) {
                var image = canvas();
                var g = image.createGraphics();
                GameArt.player(g, ranger, direction, 0, 0, 24);
                g.dispose();
                assertTrue(hashes.add(hash(image)), direction + " ranger=" + ranger);
            }
        }
    }

    @Test
    void missingResourceUsesFallbackWithoutRepeatedDecode() {
        var missing = GameArt.image("tilesets/missing.png");
        assertTrue(missing.isEmpty());
        assertSame(missing, GameArt.image("tilesets/missing.png"));
        var image = canvas();
        var g = image.createGraphics();
        GameArt.terrain(g, 1, 999, 0, 0, 24, Color.ORANGE);
        g.dispose();
        assertEquals(Color.ORANGE.getRGB(), image.getRGB(12, 12));
    }

    @Test
    void rendersAllWalkingFramesForBothOutfits() {
        var hashes = new HashSet<Integer>();
        for (boolean ranger : new boolean[]{false, true}) {
            for (Direction direction : Direction.values()) {
                for (int frame = 0; frame < 3; frame++) {
                    var image = canvas();
                    var g = image.createGraphics();
                    GameArt.player(g, ranger, direction, frame, 0, 0, 24);
                    g.dispose();
                    assertTrue(hashes.add(hash(image)), direction + " frame=" + frame + " ranger=" + ranger);
                }
            }
        }
    }

    private static void asset(String path, int width, int height) {
        var image = GameArt.image(path).orElseThrow(() -> new AssertionError(path));
        assertEquals(width, image.getWidth(), path);
        assertEquals(height, image.getHeight(), path);
        assertSame(image, GameArt.image(path).orElseThrow(), path);
    }

    private static BufferedImage canvas() {
        return new BufferedImage(24, 24, BufferedImage.TYPE_INT_ARGB);
    }

    private static int hash(BufferedImage image) {
        return Arrays.hashCode(image.getRGB(0, 0, 24, 24, null, 0, 24));
    }
}
