package com.minefield.engine;

import static com.minefield.engine.Board.Face.*;
import static com.minefield.engine.Board.State.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class BoardTest {
    private static Board fresh(long seed) {
        return new Board(new BoardConfig(9, 9, 10, seed, true, true));
    }

    // Kiểm thử hộp đen: chỉ đọc các mìn mà người chơi thấy trong một ván thua cùng bố trí.
    private static Set<Integer> exposedMines(Board original) {
        int cols = original.config().cols();
        int cells = cols * original.config().rows();
        for (int i = 0; i < cells; i++) {
            if (original.face(i / cols, i % cols) != HIDDEN) continue;
            Board probe = original.restartSame();
            probe.reveal(i / cols, i % cols);
            if (probe.state() != LOST) continue;
            Set<Integer> result = new HashSet<>();
            for (int j = 0; j < cells; j++) {
                var face = probe.face(j / cols, j % cols);
                if (face == MINE || face == EXPLODED) result.add(j);
            }
            return result;
        }
        fail("Expected a playable fixture containing mines");
        return Set.of();
    }

    private static Set<Integer> around(int cell, int rows, int cols) {
        Set<Integer> adjacent = new HashSet<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (Math.max(Math.abs(r - cell / cols), Math.abs(c - cell % cols)) == 1) adjacent.add(r * cols + c);
            }
        }
        return adjacent;
    }

    @Test void countCluesAndFloodMatchIndependentOracleAcrossSeeds() {
        for (int seed = 0; seed < 36; seed++) {
            int first = new int[]{0, 4, 40, 80}[seed % 4];
            Board board = fresh(seed);
            board.reveal(first / 9, first % 9);
            Set<Integer> mines = exposedMines(board);
            assertEquals(10, mines.size());
            assertEquals(0, board.clue(first / 9, first % 9));
            Set<Integer> visited = new HashSet<>();
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            visited.add(first);
            queue.add(first);
            while (!queue.isEmpty()) {
                int cell = queue.remove();
                Set<Integer> adjacent = around(cell, 9, 9);
                long number = adjacent.stream().filter(mines::contains).count();
                assertEquals(number, board.clue(cell / 9, cell % 9));
                if (number == 0) for (int next : adjacent) if (visited.add(next)) queue.add(next);
            }
            assertEquals(visited.size(), board.opened());
            for (int i = 0; i < 81; i++) {
                if (!mines.contains(i)) board.reveal(i / 9, i % 9);
            }
            assertEquals(WON, board.state());
            assertEquals(100, board.progress());
            assertEquals(10, board.remainingMines());
        }
    }

    @Test void validateConfigAndPublicBounds() {
        assertThrows(IllegalArgumentException.class, () -> new BoardConfig(61, 2, 1, 0, true, true));
        assertThrows(IllegalArgumentException.class, () -> new BoardConfig(2, 1, 1, 0, true, true));
        assertThrows(IllegalArgumentException.class, () -> new BoardConfig(2, 2, 4, 0, true, true));
        assertThrows(IllegalArgumentException.class, () -> new BoardConfig(2, 2, 0, 0, true, true));
        Board board = fresh(1);
        assertThrows(IndexOutOfBoundsException.class, () -> board.reveal(-1, 2));
        assertThrows(IndexOutOfBoundsException.class, () -> board.chord(0, 9));
        assertThrows(IndexOutOfBoundsException.class, () -> board.mark(9, 0));
        assertEquals(READY, board.state());
    }

    @Test void denseAndSparseBoardsTerminateWithSafeStart() {
        for (int start = 0; start < 4; start++) {
            Board dense = new Board(new BoardConfig(2, 2, 3, 2, true, false));
            dense.reveal(start / 2, start % 2);
            assertEquals(WON, dense.state());
            assertEquals(3, dense.clue(start / 2, start % 2));
        }
        Board sparse = new Board(new BoardConfig(60, 60, 1, 4, true, false));
        sparse.reveal(30, 30);
        assertEquals(WON, sparse.state());
        assertEquals(3599, sparse.opened());
    }

    @Test void flagsProtectCellsIncludingDuringFirstFlood() {
        Board board = fresh(3);
        board.mark(4, 3);
        board.reveal(4, 3);
        assertEquals(READY, board.state());
        assertEquals(9, board.remainingMines());
        board.reveal(4, 4);
        assertEquals(FLAG, board.face(4, 3));
        assertEquals(-1, board.clue(4, 3));
        board.mark(4, 3);
        assertEquals(QUESTION, board.face(4, 3));
        board.reveal(4, 3);
        assertEquals(OPEN, board.face(4, 3));
        int count = board.opened();
        board.reveal(4, 3);
        assertEquals(count, board.opened());
        Board twoState = new Board(new BoardConfig(4, 4, 10, 1, false, false));
        twoState.mark(1, 1);
        twoState.mark(1, 1);
        assertEquals(HIDDEN, twoState.face(1, 1));
    }

    @Test void chordChecksCountAndIncorrectFlagsCanLose() {
        Board board = fresh(22);
        board.reveal(4, 4);
        Set<Integer> mines = exposedMines(board);
        for (int i = 0; i < 81; i++) {
            if (board.clue(i / 9, i % 9) != 1) continue;
            var hidden = around(i, 9, 9).stream().filter(j -> board.face(j / 9, j % 9) == HIDDEN).toList();
            if (hidden.size() < 2) continue;
            int mine = hidden.stream().filter(mines::contains).findFirst().orElseThrow();
            int safe = hidden.stream().filter(j -> !mines.contains(j)).findFirst().orElseThrow();
            int before = board.opened();
            board.chord(i / 9, i % 9);
            assertEquals(before, board.opened());
            Board wrong = board.restartSame();
            wrong.mark(safe / 9, safe % 9);
            wrong.chord(i / 9, i % 9);
            assertEquals(LOST, wrong.state());
            assertEquals(EXPLODED, wrong.face(mine / 9, mine % 9));
            assertEquals(WRONG_FLAG, wrong.face(safe / 9, safe % 9));
            board.mark(mine / 9, mine % 9);
            board.chord(i / 9, i % 9);
            assertTrue(board.opened() > before);
            assertNotEquals(LOST, board.state());
            return;
        }
        fail("Missing chord fixture");
    }

    @Test void sameSeedAndFirstCellRecreateEveryMine() {
        Board board = fresh(Long.MIN_VALUE);
        board.reveal(0, 4);
        Set<Integer> mines = exposedMines(board);
        Board separate = fresh(Long.MIN_VALUE);
        separate.reveal(0, 4);
        assertEquals(mines, exposedMines(separate));
        assertEquals(mines, exposedMines(board.restartSame()));
    }

    @Test void clockStopsWhilePausedAndAfterAbandon() {
        AtomicLong nanos = new AtomicLong(100);
        Board board = new Board(fresh(4).config(), nanos::get);
        board.reveal(4, 4);
        nanos.addAndGet(50_000_000);
        board.pause();
        int count = board.opened();
        nanos.addAndGet(500_000_000);
        board.reveal(0, 0);
        assertEquals(count, board.opened());
        assertEquals(50, board.elapsedMillis());
        board.resume();
        nanos.addAndGet(2_000_000);
        board.abandon();
        board.resume();
        assertEquals(ABANDONED, board.state());
        assertEquals(52, board.elapsedMillis());
    }
}
