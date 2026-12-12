package com.minefield.engine;

import com.minefield.engine.GameRun.Command;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GameRunTest {
    static GameRun game(GameMode mode) {
        return new GameRun(mode, null, new Board(new BoardConfig(9, 9, 10, 42, true, true)), false, null, 0);
    }
    @Test
    void realLayoutAndEveryPublicFaceRoundTrip() {
        var game = game(GameMode.CLASSIC);
        game.execute(Command.MARK, 8, 8);
        game.execute(Command.OPEN, 0, 0);
        game.execute(Command.PAUSE, -1, -1);
        var s = game.board().snapshot();
        assertFalse(s.layout().isEmpty());
        assertEquals(s, Board.restore(s, () -> 0).snapshot());
        assertEquals(s, GameRun.restore(game.archive()).board().snapshot());
        assertThrows(IllegalArgumentException.class,
                () -> Board.restore(
                        new Board.Snapshot(1, s.config(), s.first(), -1, "", s.covers(), 1, s.state(), 0),
                        () -> 0));
        assertThrows(IllegalArgumentException.class,
                () -> new Board.Snapshot(8, s.config(), -1, -1, "", "", 0, Board.State.READY, 0));
    }

    @Test
    void replayMatchesEveryStepAndUndoBranchesSurviveReload() {
        var run = game(GameMode.CUSTOM);
        var states = new java.util.ArrayList<Board.Snapshot>();
        states.add(run.board().snapshot());
        for (var cmd : new Command[]{Command.MARK, Command.OPEN, Command.UNDO, Command.REDO, Command.UNDO,
                Command.MARK}) {
            int row = cmd == Command.OPEN ? 0 : 8;
            assertTrue(run.execute(cmd, row, row));
            states.add(run.board().snapshot());
        }
        assertFalse(run.canRedo());
        var replay = new GameRun.Replay(run.archive());
        for (int i = states.size() - 1; i >= 0; i--)
            assertEquals(states.get(i), replay.seek(i).snapshot().at(states.get(i).elapsedMs()));
        var loaded = GameRun.restore(run.archive());
        assertTrue(loaded.canUndo());
        assertFalse(loaded.canRedo());
        assertFalse(game(GameMode.CLASSIC).execute(Command.UNDO, -1, -1));
    }

    @Test
    void undoIsBoundedAndRankingCannotRecoverThroughHistory() {
        var run = game(GameMode.TRAINING);
        for (int i = 0; i < 110; i++)
            run.execute(Command.MARK, 0, 0);
        int undo = 0;
        while (run.execute(Command.UNDO, -1, -1))
            undo++;
        assertEquals(80, undo);
        var classic = game(GameMode.CLASSIC);
        classic.execute(Command.OPEN, 4, 4);
        classic.execute(Command.HINT, -1, -1);
        assertEquals("HELP", GameRun.restore(classic.archive()).rankReason());
        var retry = new GameRun(GameMode.CLASSIC, "BEGINNER", classic.board().restartSame(), true, null, 0);
        assertEquals("KNOWN_BOARD", retry.rankReason());
    }

    @Test
    void readsLegacyTerminalUndoWithoutPermittingNewTerminalUndoForSavedGames() {
        var config = new BoardConfig(2, 2, 3, 41, true, false);
        for (var mode : new GameMode[]{GameMode.CUSTOM, GameMode.TRAINING}) {
            var guest = new GameRun(mode, null, new Board(config), false, null, 0, true);
            assertTrue(guest.execute(Command.OPEN, 0, 0));
            var terminal = guest.archive();
            var saved = GameRun.restore(terminal);
            assertFalse(saved.canUndo());
            assertFalse(saved.execute(Command.UNDO, -1, -1));
            assertEquals(terminal, saved.archive());
            assertTrue(guest.execute(Command.UNDO, -1, -1));

            var legacy = guest.archive();
            var replay = new GameRun.Replay(legacy);
            assertEquals(Board.State.WON, replay.seek(1).state());
            assertEquals(Board.State.READY, replay.seek(2).state());
            var continued = GameRun.restore(legacy);
            assertTrue(continued.canRedo());
            assertTrue(continued.execute(Command.REDO, -1, -1));
            assertEquals(Board.State.WON, continued.board().state());
            assertFalse(continued.canUndo());
        }
    }
}
