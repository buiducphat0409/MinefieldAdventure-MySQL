package com.minefield.view;

import com.minefield.Main;
import com.minefield.adventure.AdventureEngine;
import com.minefield.adventure.AdventureLevel;
import com.minefield.adventure.AdventureLevel.Direction;
import com.minefield.engine.Board;
import com.minefield.engine.BoardConfig;
import com.minefield.engine.GameMode;
import com.minefield.engine.GameRun;
import com.minefield.service.AccountService.Motion;
import com.minefield.view.MotionEffects.Cue;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Base64;
import java.util.BitSet;
import java.util.EnumMap;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MotionEffectsTest {
    @Test
    void latestStepUsesAtlasFramesAndAnimationLeavesEngineArchiveAlone() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var time = new AtomicLong();
            var effects = new MotionEffects(shown(), time::get);
            var game = new AdventureEngine(AdventureLevel.catalog().get(0));
            int columns = game.level().cols();
            try {
                assertTrue(game.act(AdventureEngine.Action.MOVE, Direction.EAST, 100));
                effects.step(0, 1, columns);
                assertEquals(new MotionEffects.Pose(0, 0, 1), effects.pose(1, columns, time.get()));
                time.set(65_000_000);
                assertEquals(2, effects.pose(1, columns, time.get()).frame());
                assertTrue(game.act(AdventureEngine.Action.MOVE, Direction.EAST, 125));
                effects.step(1, 2, columns);
                assertEquals(new MotionEffects.Pose(1, 0, 1), effects.pose(2, columns, time.get()));
                var accepted = game.archive();
                time.set(300_000_000);
                effects.tick();
                assertEquals(new MotionEffects.Pose(2, 0, 0), effects.pose(2, columns, time.get()));
                assertFalse(effects.running());
                assertEquals(accepted, game.archive());
                assertEquals(2, game.moves());
                assertEquals(125, game.elapsed());
            } finally {
                effects.clear();
            }
        });
    }

    @Test
    void reducedUsesStaticOutlineAndOffClearsEveryFrame() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var time = new AtomicLong();
            var effects = new MotionEffects(shown(), time::get);
            var batch = new EnumMap<Cue, BitSet>(Cue.class);
            MotionEffects.add(batch, Cue.FLAG, 8);
            try {
                effects.mode(Motion.REDUCED);
                effects.step(7, 8, 8);
                assertEquals(new MotionEffects.Pose(0, 1, 0), effects.pose(8, 8, time.get()));
                effects.play(batch, null);
                int first = painted(effects, 8, time.get());
                assertNotEquals(painted(effects, 7, time.get()), first);
                time.set(120_000_000L);
                assertEquals(first, painted(effects, 8, time.get()));
                time.set(160_000_000L);
                effects.tick();
                assertFalse(effects.running());
                effects.play(batch, Cue.WIN);
                assertTrue(effects.running());
                effects.mode(Motion.OFF);
                effects.play(batch, Cue.WIN);
                effects.step(7, 8, 8);
                assertFalse(effects.running());
                assertEquals(painted(effects, 7, time.get()), painted(effects, 8, time.get()));
            } finally {
                effects.clear();
            }
        });
    }

    @Test
    void floodFillBatchExpiresAndOverwrittenCellDoesNotKeepOldCue() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var time = new AtomicLong();
            var effects = new MotionEffects(shown(), time::get);
            var flood = new BitSet();
            flood.set(0, 3600);
            try {
                effects.play(java.util.Map.of(Cue.OPEN, flood), null);
                assertTrue(effects.running());
                var flag = new BitSet();
                flag.set(3599);
                effects.play(java.util.Map.of(Cue.FLAG, flag), null);
                var onlyFlag = new MotionEffects(shown(), time::get);
                try {
                    onlyFlag.play(java.util.Map.of(Cue.FLAG, flag), null);
                    assertEquals(painted(onlyFlag, 3599, time.get()), painted(effects, 3599, time.get()));
                } finally {
                    onlyFlag.clear();
                }
                time.set(250_000_000L);
                effects.tick();
                assertFalse(effects.running());
            } finally {
                effects.clear();
            }
        });
    }

    @Test
    void hiddenMineAndHiddenSafeTileHaveIdenticalPixelsAfterOpening() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var run = new GameRun(GameMode.CLASSIC, null,
                    new Board(new BoardConfig(10, 10, 30, 19L, false, true)), false, null, 0);
            var canvas = new BoardCanvas(run::board, Main.messages(Locale.ENGLISH));
            assertTrue(run.execute(GameRun.Command.OPEN, 0, 0));
            canvas.syncEffects(true);
            var board = run.board();
            var layout = BitSet.valueOf(Base64.getDecoder().decode(board.snapshot().layout()));
            int mine = -1, safe = -1;
            for (int cell = 0; cell < 100; cell++) {
                if (board.face(cell / 10, cell % 10) != Board.Face.HIDDEN) continue;
                if (layout.get(cell)) mine = cell;
                else safe = cell;
            }
            assertTrue(mine >= 0 && safe >= 0);
            canvas.setSize(canvas.getPreferredSize());
            var image = new BufferedImage(canvas.getWidth(), canvas.getHeight(), BufferedImage.TYPE_INT_ARGB);
            var g = image.createGraphics();
            try {
                canvas.paint(g);
            } finally {
                g.dispose();
            }
            assertArrayEquals(image.getRGB(mine % 10 * 32, mine / 10 * 32, 32, 32, null, 0, 32),
                    image.getRGB(safe % 10 * 32, safe / 10 * 32, 32, 32, null, 0, 32));
        });
    }

    private static JPanel shown() {
        return new JPanel() {
            private static final long serialVersionUID = 1L;
            @Override public boolean isShowing() { return true; }
        };
    }

    private static int painted(MotionEffects effects, int cell, long now) {
        var image = new BufferedImage(24, 24, BufferedImage.TYPE_INT_ARGB);
        var g = image.createGraphics();
        try {
            effects.tile(g, cell, 0, 0, 24, now);
        } finally {
            g.dispose();
        }
        return Arrays.hashCode(image.getRGB(0, 0, 24, 24, null, 0, 24));
    }
}
