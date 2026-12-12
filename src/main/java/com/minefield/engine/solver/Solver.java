package com.minefield.engine.solver;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.*;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;

/**
 * Giải hệ phương trình tổng nhị phân trên ảnh công khai, không có tham chiếu
 * tới engine hoặc RNG.
 */
public final class Solver {
    /**
     * Chuỗi phần trăm tránh làm tròn một xác suất khác 0 thành lời khẳng định an
     * toàn.
     */
    public static String percent(Finding f) {
        if (f.certain())
            return f.proof() == 0 ? "0" : "100";
        if (f.probability() < 0.01)
            return "<1";
        if (f.probability() > 0.99)
            return ">99";
        return Long.toString(Math.round(100 * f.probability()));
    }

    public enum Reason {
        BASIC, SUBSET, GLOBAL, CSP, ESTIMATE
    }
    public record Finding(int cell, double probability, int proof, Reason reason, int witness, int other) {
        public boolean certain() {
            return proof >= 0;
        }
    }
    public record Result(Map<Integer, Finding> cells, boolean contradiction, boolean flagConflict,
            boolean limited) {
        public Result {
            cells = Collections.unmodifiableMap(new LinkedHashMap<>(cells));
        }
        /** Ưu tiên mở ô an toàn, tiếp đến đánh dấu mìn đã chứng minh. */
        public Optional<Finding> next(Observation board, boolean guess) {
            return cells.values().stream()
                    .filter(f -> f.proof() == 0 || f.proof() == 1 && board.cell(f.cell()) != -2
                            || guess && !f.certain() && board.cell(f.cell()) != -2)
                    .min(Comparator.comparingInt((Finding f) -> f.proof() == 0 ? 0 : f.proof() == 1 ? 1 : 2)
                            .thenComparingDouble(Finding::probability).thenComparingInt(Finding::cell));
        }
    }
    public record Limits(int componentSize, int nodes, long millis) {
        public Limits {
            if (componentSize < 1 || componentSize > 25 || nodes < 1 || millis < 1 || millis > 60_000)
                throw new IllegalArgumentException();
        }
        public static Limits interactive() {
            return new Limits(22, 350_000, 1200);
        }
    }
    record Eq(BitSet cells, int count, int witness, int other, Reason reason) {
    }
    static final class Limit extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
    static final class Conflict extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
    static final class Budget {
        final Limits limits;
        final BooleanSupplier cancel;
        final long deadline;
        int nodes;
        Budget(Limits limits, BooleanSupplier cancel) {
            this.limits = limits;
            this.cancel = cancel;
            deadline = System.nanoTime() + limits.millis() * 1_000_000;
        }
        void check() {
            if (cancel.getAsBoolean() || Thread.currentThread().isInterrupted())
                throw new CancellationException();
            if (System.nanoTime() >= deadline)
                throw new Limit();
        }
        void node() {
            if (++nodes > limits.nodes())
                throw new Limit();
            if ((nodes & 63) == 1)
                check();
        }
    }
    private final Observation board;
    private final Budget budget;
    private final List<Eq> original = new ArrayList<>();
    private final Map<Integer, Finding> facts = new TreeMap<>();
    private boolean flagConflict;

    private Solver(Observation board, Budget budget) {
        this.board = board;
        this.budget = budget;
    }

    /**
     * full yêu cầu xác suất toàn bàn, false cho phép trả ngay sau khi tìm được bước
     * chứng minh.
     */
    public static Result analyze(Observation board, Limits limits, boolean full, BooleanSupplier cancelled) {
        var solver = new Solver(board, new Budget(limits, cancelled));
        try {
            return solver.solve(full);
        } catch (Conflict conflict) {
            return new Result(Map.of(), true, solver.flagConflict, false);
        } catch (Limit limit) {
            return solver.result(true);
        }
    }

    private Result solve(boolean full) {
        budget.check();
        int flagTotal = 0;
        for (int i = 0; i < board.size(); i++)
            if (board.cell(i) == -2)
                flagTotal++;
        flagConflict = flagTotal > board.mines();
        for (int i = 0; i < board.size(); i++)
            if (board.cell(i) >= 0) {
                BitSet unknown = new BitSet();
                int flags = 0, r = i / board.cols(), c = i % board.cols();
                for (int y = Math.max(0, r - 1); y <= Math.min(board.rows() - 1, r + 1); y++)
                    for (int x = Math.max(0, c - 1); x <= Math.min(board.cols() - 1, c + 1); x++) {
                        int j = y * board.cols() + x;
                        if (board.cell(j) < 0)
                            unknown.set(j);
                        if (board.cell(j) == -2)
                            flags++;
                    }
                flagConflict |= flags > board.cell(i);
                original.add(new Eq(unknown, board.cell(i), i, -1, Reason.BASIC));
            }
        List<Eq> reduced;
        while (true) {
            budget.check();
            int before = facts.size();
            var unique = new LinkedHashMap<BitSet, Eq>();
            for (var eq : original) {
                BitSet cells = (BitSet) eq.cells().clone();
                int n = eq.count();
                for (int i = cells.nextSetBit(0); i >= 0; i = cells.nextSetBit(i + 1)) {
                    var known = facts.get(i);
                    if (known != null) {
                        n -= known.proof();
                        cells.clear(i);
                    }
                }
                add(unique, new Eq(cells, n, eq.witness(), eq.other(), eq.reason()));
            }
            BitSet free = unknown();
            int remaining = remaining();
            deduce(new Eq(free, remaining, -1, -1, Reason.GLOBAL));
            if (before != facts.size())
                continue;
            reduced = new ArrayList<>(unique.values());
            // Hiệu hai tập có quan hệ bao hàm cũng là một phương trình; có thể dùng tiếp ở cặp sau.
            int comparisons = 0;
            for (int a = 0; a < reduced.size(); a++)
                for (int b = 0; b < a; b++) {
                    if ((++comparisons & 511) == 0)
                        budget.check();
                    if (comparisons > 160_000 || reduced.size() > 1500)
                        break;
                    var x = reduced.get(a);
                    var y = reduced.get(b);
                    if (x.cells().cardinality() < y.cells().cardinality()) {
                        var tmp = x;
                        x = y;
                        y = tmp;
                    }
                    if (x.cells().cardinality() == y.cells().cardinality() || !x.cells().intersects(y.cells()))
                        continue;
                    BitSet diff = (BitSet) x.cells().clone();
                    diff.andNot(y.cells());
                    if (diff.cardinality() != x.cells().cardinality() - y.cells().cardinality())
                        continue;
                    var derived = new Eq(diff, x.count() - y.count(), x.witness(), y.witness(), Reason.SUBSET);
                    if (add(unique, derived))
                        reduced.add(derived);
                }
            if (before == facts.size())
                break;
        }
        if (!full && facts.values().stream().anyMatch(f -> f.proof() == 0 || board.cell(f.cell()) != -2))
            return result(false);
        var free = unknown();
        int remaining = remaining();
        var probabilities = ModelCounter.count(free, remaining, reduced, budget);
        for (var e : probabilities.entrySet()) {
            var n = e.getValue()[0];
            var total = e.getValue()[1];
            int proof = n.signum() == 0 ? 0 : n.equals(total) ? 1 : -1;
            double p = new BigDecimal(n).divide(new BigDecimal(total), MathContext.DECIMAL64).doubleValue();
            facts.put(e.getKey(), new Finding(e.getKey(), p, proof, Reason.CSP, -1, -1));
        }
        // Các cờ riêng lẻ có thể đều khả thi nhưng tổ hợp cờ lại không có nghiệm.
        BitSet assumed = new BitSet();
        for (int i = free.nextSetBit(0); i >= 0; i = free.nextSetBit(i + 1))
            if (board.cell(i) == -2 && facts.get(i).proof() != 1)
                assumed.set(i);
        if (!flagConflict && !assumed.isEmpty()) {
            free.andNot(assumed);
            var conditional = new ArrayList<Eq>();
            try {
                for (var eq : reduced) {
                    BitSet cells = (BitSet) eq.cells().clone();
                    cells.andNot(assumed);
                    int count = eq.count() - (eq.cells().cardinality() - cells.cardinality());
                    if (count < 0 || count > cells.cardinality())
                        throw new Conflict();
                    if (!cells.isEmpty())
                        conditional.add(new Eq(cells, count, eq.witness(), eq.other(), eq.reason()));
                }
                ModelCounter.count(free, remaining - assumed.cardinality(), conditional, budget);
            } catch (Conflict e) {
                flagConflict = true;
            } catch (Limit exhausted) {
                /* Giữ kết quả chính xác đã tính ở trên. */}
        }
        return result(false);
    }
    private boolean add(Map<BitSet, Eq> unique, Eq eq) {
        if (deduce(eq))
            return false;
        var prior = unique.putIfAbsent(eq.cells(), eq);
        if (prior != null && prior.count() != eq.count())
            throw new Conflict();
        return prior == null;
    }
    private boolean deduce(Eq eq) {
        int size = eq.cells().cardinality(), n = eq.count();
        if (n < 0 || n > size)
            throw new Conflict();
        if (n != 0 && n != size)
            return false;
        int value = n == 0 ? 0 : 1;
        for (int i = eq.cells().nextSetBit(0); i >= 0; i = eq.cells().nextSetBit(i + 1)) {
            var old = facts.putIfAbsent(i, new Finding(i, value, value, eq.reason(), eq.witness(), eq.other()));
            if (old != null && old.proof() != value)
                throw new Conflict();
        }
        return true;
    }
    private BitSet unknown() {
        BitSet cells = new BitSet();
        for (int i = 0; i < board.size(); i++)
            if (board.cell(i) < 0 && !facts.containsKey(i))
                cells.set(i);
        return cells;
    }
    private int remaining() {
        return board.mines() - (int) facts.values().stream().filter(f -> f.proof() == 1).count();
    }
    private Result result(boolean limited) {
        BitSet left = unknown();
        double estimate = left.isEmpty() ? 0 : Math.max(0, Math.min(1, remaining() / (double) left.cardinality()));
        Map<Integer, Finding> out = new TreeMap<>(facts);
        for (int i = left.nextSetBit(0); i >= 0; i = left.nextSetBit(i + 1))
            out.put(i, new Finding(i, estimate, -1, Reason.ESTIMATE, -1, -1));
        flagConflict |= facts.values().stream().anyMatch(f -> f.proof() == 0 && board.cell(f.cell()) == -2);
        return new Result(out, false, flagConflict, limited);
    }
}
