package com.minefield.engine.solver;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import java.util.concurrent.CancellationException;
import org.junit.jupiter.api.Test;

class SolverTest {
    static Solver.Result solve(Observation o) {
        return Solver.analyze(o, Solver.Limits.interactive(), true, () -> false);
    }
    @Test
    void basicDoesNotTrustFlags() {
        var o = new Observation(1, 4, 1, new int[]{0, -2, -1, 1});
        var r = solve(o);
        assertTrue(r.flagConflict());
        assertFalse(r.contradiction());
        assertEquals(0, r.cells().get(1).proof());
        assertEquals(1, r.cells().get(2).proof());
        assertEquals(Solver.Reason.BASIC, r.cells().get(1).reason());
    }
    @Test
    void subsetCanProveSafeBeforeSearch() {
        var o = new Observation(2, 3, 1, new int[]{1, 1, -1, -1, -1, -1});
        var r = solve(o);
        assertEquals(0, r.cells().get(2).proof());
        assertEquals(Solver.Reason.SUBSET, r.cells().get(5).reason());
    }
    @Test
    void independentFrontiersAndOutsideAreWeighted() {
        var r = solve(new Observation(1, 9, 3, new int[]{-1, 1, -1, -1, -1, -1, -1, 1, -1}));
        assertEquals(0.5, r.cells().get(0).probability());
        assertEquals(1 / 3.0, r.cells().get(4).probability(), 1e-12);
        assertEquals(Solver.Reason.CSP, r.cells().get(8).reason());
    }
    @Test
    void contradictionsLimitsCancellationAndObservationIsolation() {
        assertTrue(solve(new Observation(1, 3, 1, new int[]{0, -1, 1})).contradiction());
        var cells = new int[]{-1, 1, -1, -1, 1, -1};
        var obs = new Observation(2, 3, 1, cells);
        cells[0] = 8;
        var r = Solver.analyze(obs, new Solver.Limits(1, 1, 200), true, () -> false);
        assertTrue(r.limited());
        assertEquals(-1, r.cells().get(2).proof());
        assertEquals(Solver.Reason.ESTIMATE, r.cells().get(2).reason());
        assertThrows(CancellationException.class,
                () -> Solver.analyze(obs, Solver.Limits.interactive(), true, () -> true));
        assertEquals(-1, obs.cell(0));
        assertEquals(0.25, solve(obs).cells().get(0).probability());
    }
    @Test
    void probabilitiesAgreeWithIndependentEnumerationOnSmallBoards() {
        Random random = new Random(20261125);
        for (int sample = 0; sample < 90; sample++) {
            int rows = 2 + sample % 2, cols = 3 + sample % 2, n = rows * cols;
            int actual = 1 + random.nextInt((1 << n) - 2), mines = Integer.bitCount(actual);
            int[] visible = new int[n];
            Arrays.fill(visible, -1);
            for (int i = 0; i < n; i++)
                if ((actual & (1 << i)) == 0 && random.nextBoolean())
                    visible[i] = clue(actual, i, rows, cols);
            var result = solve(new Observation(rows, cols, mines, visible));
            assertFalse(result.contradiction());
            int total = 0;
            int[] m = new int[n];
            for (int layout = 0; layout < (1 << n); layout++) {
                if (Integer.bitCount(layout) != mines)
                    continue;
                boolean matches = true;
                for (int i = 0; i < n; i++)
                    if (visible[i] >= 0 && ((layout & (1 << i)) != 0 || clue(layout, i, rows, cols) != visible[i]))
                        matches = false;
                if (matches) {
                    total++;
                    for (int i = 0; i < n; i++)
                        if ((layout & (1 << i)) != 0)
                            m[i]++;
                }
            }
            for (int i = 0; i < n; i++)
                if (visible[i] < 0) {
                    var v = result.cells().get(i);
                    assertEquals((double) m[i] / total, v.probability(), 1e-10);
                    assertEquals(m[i] == 0 ? 0 : m[i] == total ? 1 : -1, v.proof());
                }
        }
    }
    @Test
    void cspFindsForcedCellsAndDetectsAnOddCycleWithNoModels() {
        var free = new BitSet();
        free.set(0, 4);
        var eq = new ArrayList<Solver.Eq>();
        eq.add(equation(1, 0, 1));
        eq.add(equation(1, 1, 2));
        eq.add(equation(1, 0, 2, 3));
        var weights = ModelCounter.count(free, 2, eq, new Solver.Budget(Solver.Limits.interactive(), () -> false));
        assertEquals(java.math.BigInteger.ZERO, weights.get(0)[0]);
        assertEquals(weights.get(3)[1], weights.get(3)[0]);
        eq.set(2, equation(1, 0, 2));
        assertThrows(Solver.Conflict.class, () -> ModelCounter.count(free, 2, eq,
                new Solver.Budget(Solver.Limits.interactive(), () -> false)));
    }
    @Test
    void estimatesReturnOnTimeBudgetAndFlagsNeverBecomeSolverInputsAsFacts() {
        int[] many = new int[3600];
        Arrays.fill(many, -1);
        for (int i = 0; i < many.length; i += 3)
            many[i] = 2;
        assertTimeoutPreemptively(java.time.Duration.ofSeconds(2),
                () -> Solver.analyze(new Observation(60, 60, 1000, many), new Solver.Limits(22, 100000, 1), true,
                        () -> false));
        var flagged = solve(new Observation(1, 5, 1, new int[]{-2, -2, -1, -1, -1}));
        assertTrue(flagged.flagConflict());
        assertEquals(0.2, flagged.cells().get(0).probability());
    }
    private static Solver.Eq equation(int n, int... vars) {
        BitSet cells = new BitSet();
        for (int v : vars)
            cells.set(v);
        return new Solver.Eq(cells, n, -1, -1, Solver.Reason.BASIC);
    }

    private static int clue(int layout, int i, int rows, int cols) {
        int n = 0;
        for (int j = 0; j < rows * cols; j++)
            if (i != j && Math.abs(i / cols - j / cols) <= 1 && Math.abs(i % cols - j % cols) <= 1
                    && (layout & (1 << j)) != 0)
                n++;
        return n;
    }
}
