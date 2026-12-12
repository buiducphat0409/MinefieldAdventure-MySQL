package com.minefield.engine.solver;

import java.math.BigInteger;
import java.util.*;
import static java.math.BigInteger.ONE;
import static java.math.BigInteger.ZERO;

/**
 * Đếm nghiệm chính xác; mỗi nghiệm biên được cân theo số bố trí mìn ở phần còn
 * lại.
 */
final class ModelCounter {
    private ModelCounter() {
    }
    private record Group(int[] cells, long[] counts, long[][] withMine) {
    }

    static Map<Integer, BigInteger[]> count(BitSet unknown, int remaining, List<Solver.Eq> equations,
            Solver.Budget budget) {
        var groups = new ArrayList<Group>();
        BitSet outside = (BitSet) unknown.clone();
        var pending = new ArrayList<>(equations);
        while (!pending.isEmpty()) {
            budget.check();
            var constraints = new ArrayList<Solver.Eq>();
            var seed = pending.remove(pending.size() - 1);
            constraints.add(seed);
            BitSet component = (BitSet) seed.cells().clone();
            boolean grew;
            do {
                grew = false;
                for (var it = pending.iterator(); it.hasNext();) {
                    var e = it.next();
                    if (component.intersects(e.cells())) {
                        component.or(e.cells());
                        constraints.add(e);
                        it.remove();
                        grew = true;
                    }
                }
            } while (grew);
            if (component.cardinality() > budget.limits.componentSize())
                throw new Solver.Limit();
            outside.andNot(component);
            int[] vars = component.stream().toArray();
            int[][] linked = new int[vars.length][];
            for (int i = 0; i < vars.length; i++) {
                var ids = new ArrayList<Integer>();
                for (int j = 0; j < constraints.size(); j++)
                    if (constraints.get(j).cells().get(vars[i]))
                        ids.add(j);
                linked[i] = ids.stream().mapToInt(Integer::intValue).toArray();
            }
            var group = new Group(vars, new long[vars.length + 1], new long[vars.length][vars.length + 1]);
            int[] need = constraints.stream().mapToInt(Solver.Eq::count).toArray();
            int[] left = constraints.stream().mapToInt(e -> e.cells().cardinality()).toArray();
            dfs(group, linked, 0, 0, 0, need, left, budget);
            if (Arrays.stream(group.counts()).sum() == 0)
                throw new Solver.Conflict();
            groups.add(group);
        }
        int n = groups.size();
        var prefix = new BigInteger[n + 1][];
        var suffix = new BigInteger[n + 1][];
        prefix[0] = new BigInteger[]{ONE};
        suffix[n] = new BigInteger[]{ONE};
        for (int i = 0; i < n; i++)
            prefix[i + 1] = multiply(prefix[i], poly(groups.get(i).counts()), budget);
        for (int i = n - 1; i >= 0; i--)
            suffix[i] = multiply(suffix[i + 1], poly(groups.get(i).counts()), budget);
        int free = outside.cardinality();
        // Không vật chất hóa 2^free bố trí ngoài biên. Chỉ tính C(free,k) khi cần.
        var ways = new HashMap<Long, BigInteger>();
        BigInteger all = weighted(prefix[n], free, remaining, ways, budget);
        if (all.signum() == 0)
            throw new Solver.Conflict();
        var out = new TreeMap<Integer, BigInteger[]>();
        for (int i = 0; i < n; i++) {
            var g = groups.get(i);
            var rest = multiply(prefix[i], suffix[i + 1], budget);
            var weights = new BigInteger[g.counts().length];
            for (int k = 0; k < weights.length; k++)
                weights[k] = weighted(rest, free, remaining - k, ways, budget);
            for (int j = 0; j < g.cells().length; j++) {
                BigInteger mine = ZERO;
                for (int k = 0; k < weights.length; k++)
                    mine = mine.add(weights[k].multiply(BigInteger.valueOf(g.withMine()[j][k])));
                out.put(g.cells()[j], new BigInteger[]{mine, all});
            }
        }
        if (free > 0) {
            var mine = weighted(prefix[n], free - 1, remaining - 1, ways, budget);
            for (int i = outside.nextSetBit(0); i >= 0; i = outside.nextSetBit(i + 1))
                out.put(i, new BigInteger[]{mine, all});
        }
        return out;
    }
    private static void dfs(Group g, int[][] linked, int i, int total, int mask, int[] need, int[] left,
            Solver.Budget b) {
        b.node();
        if (i == linked.length) {
            g.counts()[total]++;
            for (int j = 0; j < i; j++)
                if ((mask & (1 << j)) != 0)
                    g.withMine()[j][total]++;
            return;
        }
        for (int value = 0; value <= 1; value++) {
            boolean valid = true;
            for (int eq : linked[i]) {
                left[eq]--;
                need[eq] -= value;
                valid &= need[eq] >= 0 && need[eq] <= left[eq];
            }
            if (valid)
                dfs(g, linked, i + 1, total + value, mask | (value << i), need, left, b);
            for (int eq : linked[i]) {
                left[eq]++;
                need[eq] += value;
            }
        }
    }
    private static BigInteger[] poly(long[] input) {
        return Arrays.stream(input).mapToObj(BigInteger::valueOf).toArray(BigInteger[]::new);
    }
    private static BigInteger[] multiply(BigInteger[] a, BigInteger[] b, Solver.Budget budget) {
        var r = new BigInteger[a.length + b.length - 1];
        Arrays.fill(r, ZERO);
        for (int i = 0; i < a.length; i++) {
            budget.check();
            if (a[i].signum() != 0)
                for (int j = 0; j < b.length; j++)
                    if (b[j].signum() != 0)
                        r[i + j] = r[i + j].add(a[i].multiply(b[j]));
        }
        return r;
    }
    private static BigInteger weighted(BigInteger[] p, int free, int count, Map<Long, BigInteger> cache,
            Solver.Budget budget) {
        budget.check();
        BigInteger sum = ZERO;
        for (int i = 0; i < p.length; i++) {
            int k = count - i;
            if (k < 0 || k > free || p[i].signum() == 0)
                continue;
            int small = Math.min(k, free - k);
            long key = ((long) free << 32) | small;
            var choices = cache.get(key);
            if (choices == null) {
                choices = ONE;
                for (int j = 1; j <= small; j++) {
                    if ((j & 63) == 0)
                        budget.check();
                    choices = choices.multiply(BigInteger.valueOf(free - j + 1)).divide(BigInteger.valueOf(j));
                }
                cache.put(key, choices);
            }
            sum = sum.add(p[i].multiply(choices));
        }
        return sum;
    }
}
