package com.minefield.engine;

import com.minefield.engine.modes.Challenges;
import com.minefield.engine.solver.Solver;
import java.time.*;
import java.util.concurrent.CancellationException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChallengesTest {
    @Test
    void noGuessBoardsCompleteUsingOnlyCertainPublicMoves() {
        for (int seed = 1; seed <= 8; seed++) {
            var base = new BoardConfig(9, 9, 10, seed, true, false);
            int start = seed % 2 == 0 ? 40 : 0;
            var config = Challenges.generate(base, start, 75, 2500, () -> false, n -> {
            });
            assertNotNull(config);
            var run = new GameRun(GameMode.NO_GUESS, "BEGINNER", new Board(config), false, null, 0);
            run.execute(GameRun.Command.OPEN, start / 9, start % 9);
            while (run.board().state() == Board.State.PLAYING) {
                var obs = run.board().observe();
                var analysis = Solver.analyze(obs, Solver.Limits.interactive(), true, () -> false);
                var next = analysis.next(obs, false).orElseThrow();
                assertTrue(next.certain());
                assertTrue(Challenges.perform(run, next, false));
            }
            assertEquals(Board.State.WON, run.board().state());
        }
    }
    @Test
    void ambiguousBoardIsRejectedAndGenerationCancels() {
        var config = new BoardConfig(2, 2, 1, 0, false, false);
        long deadline = System.nanoTime() + 1_000_000_000L;
        assertEquals(Challenges.Verdict.REJECTED, Challenges.prove(config, 0, deadline, () -> false));
        assertEquals(Challenges.Verdict.REJECTED, Challenges.prove(config, -1, deadline, () -> false));
        assertEquals(Challenges.Verdict.INCONCLUSIVE, Challenges.prove(config, 0, System.nanoTime(), () -> false));
        assertThrows(CancellationException.class, () -> Challenges.prove(config, 0, deadline, () -> true));
        assertNull(Challenges.generate(config, 0, 5, 100, () -> false, i -> {
        }));
        assertThrows(CancellationException.class, () -> Challenges.generate(config, 0, 5, 500, () -> true, i -> {
        }));
    }
    @Test
    void deadlinePrecedesLastClickAndTimersCannotBeExtended() {
        var config = new BoardConfig(9, 9, 10, 42, true, false);
        var game = new GameRun(GameMode.TIME_ATTACK, "BEGINNER", new Board(config), false, null, 90_000);
        game.execute(GameRun.Command.OPEN, 4, 4);
        for (var forbidden : new GameRun.Command[]{GameRun.Command.PAUSE, GameRun.Command.UNDO,
                GameRun.Command.REDO, GameRun.Command.HINT})
            assertFalse(game.execute(forbidden, 0, 0));
        game.board().setElapsed(90_001);
        game.execute(GameRun.Command.OPEN, 0, 0);
        assertEquals(Board.State.LOST, game.board().state());
        assertEquals(90_000, game.board().elapsedMillis());
        assertEquals(Board.State.LOST, new GameRun.Replay(game.archive()).seek(game.size()).state());
        var shortGame = new GameRun(GameMode.TIME_ATTACK, "BEGINNER",
                new Board(new BoardConfig(2, 2, 3, 1, true, false)), false, null, 1000);
        shortGame.execute(GameRun.Command.OPEN, 0, 0);
        assertEquals(Board.State.WON, shortGame.board().state());
    }
    @Test
    void vietnamDateAndTrainingInteraction() {
        var preset = new BoardConfig(16, 16, 40, 123, true, false);
        var clock = Clock.fixed(Instant.parse("2026-11-24T17:00:00Z"), ZoneOffset.UTC);
        var day = Challenges.daily(clock, preset);
        assertEquals("2026-11-25", day.day());
        assertEquals(day, Challenges.daily(clock, preset.withSeed(-1)));
        assertNotEquals(day.config().seed(),
                Challenges.daily(Clock.offset(clock, Duration.ofDays(1)), preset).config().seed());
        var assisted = new GameRun(GameMode.DAILY, "INTERMEDIATE", Challenges.lesson(), false, day.day(), 0);
        assertTrue(assisted.execute(GameRun.Command.HINT, -1, -1));
        var observation = assisted.board().observe();
        var analysis = Solver.analyze(observation, Solver.Limits.interactive(), true, () -> false);
        var certain = analysis.next(observation, false).orElseThrow();
        assertTrue(certain.certain());
        assertTrue(Challenges.perform(assisted, certain, false));
        assertEquals("HELP", GameRun.restore(assisted.archive()).rankReason());
        var game = new GameRun(GameMode.TRAINING, null, Challenges.lesson(), false, null, 0, true);
        game.execute(GameRun.Command.OPEN, 0, 2);
        game.execute(GameRun.Command.MARK, 0, 0);
        game.execute(GameRun.Command.CHORD, 1, 0);
        assertEquals(Board.Face.OPEN, game.board().face(2, 0));
        assertTrue(game.execute(GameRun.Command.UNDO, 0, 0));
        assertEquals("PRACTICE", game.rankReason());
    }
}
