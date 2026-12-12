package com.minefield.adventure;

import java.util.*;
import java.util.function.BooleanSupplier;
import com.minefield.adventure.AdventureLevel.Direction;
import com.minefield.adventure.AdventureLevel.Goal;
import com.minefield.engine.Board.State;

/**
 * Kiểm tra cấu trúc, đường đi vật lý, nhiệm vụ và chứng cứ quan sát trong ngân
 * sách hữu hạn.
 */
public final class LevelValidator {
    public enum Verdict {
        VALID, INVALID, INCONCLUSIVE
    }
    public record Report(Verdict verdict, int stage, String reason, List<String> warnings, int visited,
            long millis, List<Direction> path, Set<Goal> reachable, Set<Goal> optionalAtWin, boolean inferred) {
        public List<String> errors() {
            return verdict == Verdict.INVALID ? List.of(reason) : List.of();
        }
        public int solutionMoves() {
            return path.size();
        }
    }
    private record Node(AdventureMap.Mission mission, Node previous, Direction direction, int depth) {
    }
    private static final class Budget {
        final long start = System.nanoTime(), millis;
        final int limit;
        final BooleanSupplier cancel;
        int visited;
        Budget(int limit, long millis, BooleanSupplier cancel) {
            this.limit = Math.max(0, Math.min(150_000, limit));
            this.millis = millis;
            this.cancel = cancel;
        }
        String stop() {
            if (cancel.getAsBoolean() || Thread.currentThread().isInterrupted())
                return "cancelled";
            if (time() >= millis)
                return "time budget";
            return null;
        }
        boolean take() {
            if (visited >= limit)
                return false;
            visited++;
            return true;
        }
        long time() {
            return (System.nanoTime() - start) / 1_000_000;
        }
    }
    private LevelValidator() {
    }
    public static Report validate(AdventureLevel level, boolean inference, int states, long millis,
            BooleanSupplier cancel) {
        return validate(level, inference ? 4 : 3, states, millis, cancel);
    }

    /** Cấp 2 xét tiếp cận riêng từng mục tiêu vật lý, cấp 3 cần một chuỗi thắng chung trong giới hạn. */
    public static Report validate(AdventureLevel level, int stage, int states, long millis, BooleanSupplier cancel) {
        return search(level, stage, states, millis, cancel, false);
    }

    /** Tìm một chiến thắng đồng thời đạt cả hai nhóm tiêu chí sao trên cùng đường đi. */
    public static Report threeStars(AdventureLevel level, int states, long millis, BooleanSupplier cancel) {
        return search(level, 3, states, millis, cancel, true);
    }

    private static Report search(AdventureLevel level, int stage, int states, long millis,
            BooleanSupplier cancel, boolean threeStars) {
        if (stage < 1 || stage > 4) throw new IllegalArgumentException("Unknown validation stage");
        boolean physicalOnly = stage == 2;
        var b = new Budget(states, millis, cancel);
        var reachable = EnumSet.noneOf(Goal.class);
        var optional = EnumSet.noneOf(Goal.class);
        var warnings = new ArrayList<String>();
        try {
            Objects.requireNonNull(level, "missing level").check();
        } catch (RuntimeException ex) {
            return report(Verdict.INVALID, 1, ex.getMessage(), warnings, b, List.of(), reachable, optional, false);
        }
        if (b.stop() != null) return report(Verdict.INCONCLUSIVE,stage,b.stop(),warnings,b,List.of(),reachable,optional,false);
        if (stage == 1) return report(Verdict.VALID,1,"valid layout",warnings,b,List.of(),reachable,optional,false);
        var map = new AdventureMap(level);
        var queue = new ArrayDeque<Node>();
        var seen = new HashSet<AdventureMap.Mission>();
        var root = new Node(map.initial(), null, null, 0);
        queue.add(root);
        seen.add(root.mission);
        b.take();
        Node firstWin = null;
        var cells = new BitSet(level.size());
        String stop = b.limit == 0 ? "state budget" : b.stop();
        while (stop == null && !queue.isEmpty()) {
            Node n = queue.remove();
            cells.set(n.mission.cell());
            level.required().forEach((g, count) -> {
                if (map.meets(g, count, n.mission, level.hp(), n.depth, 0))
                    reachable.add(g);
            });
            if (physicalOnly && n.mission.cell() == map.exit() && firstWin == null) firstWin = n;
            if (!physicalOnly && map.complete(n.mission, level.hp(), n.depth, 0)) {
                boolean qualifies = !threeStars || java.util.stream.Stream.of(level.optional(), level.stars())
                        .flatMap(goals -> goals.entrySet().stream())
                        .allMatch(e -> map.meets(e.getKey(), e.getValue(), n.mission, level.hp(), n.depth, 0));
                if (firstWin == null && qualifies)
                    firstWin = n;
                level.optional().forEach((g, count) -> {
                    if (map.meets(g, count, n.mission, level.hp(), n.depth, 0))
                        optional.add(g);
                });
            } else if (physicalOnly || level.moves() == 0 || n.depth < level.moves()) {
                for (var d : Direction.values()) {
                    var next = map.enter(n.mission, d);
                    if (next == null || level.tile(next.cell()) == '*' || !seen.add(next))
                        continue;
                    if (!b.take()) {
                        stop = "state budget";
                        break;
                    }
                    queue.add(new Node(next, n, d, n.depth + 1));
                }
            }
            if (stop == null)
                stop = b.stop();
        }
        if (stop != null)
            return report(Verdict.INCONCLUSIVE, Math.min(stage,3), stop, warnings, b, path(firstWin), reachable, optional, false);
        if (physicalOnly) {
            boolean all = reachable.containsAll(level.required().keySet());
            return report(all ? Verdict.VALID : Verdict.INVALID,2,all ? "physical targets reachable" : "unreachable physical target",
                    warnings,b,path(firstWin),reachable,optional,false);
        }
        if (firstWin == null) {
            boolean exit = reachable.contains(Goal.EXIT);
            return report(Verdict.INVALID, 3,
                    exit ? "no joint objective solution" : "exit unreachable within rules", warnings, b, List.of(),
                    reachable, optional, false);
        }
        for (var goal : level.optional().keySet())
            if (!optional.contains(goal))
                warnings.add("optional unreachable at victory: " + goal);
        int unreached = level.size() - level.count('#') - level.count('*') - cells.cardinality();
        if (unreached > 0)
            warnings.add("safe cells outside playable paths: " + unreached);
        List<Direction> proof = path(firstWin);
        if (stage == 3)
            return report(Verdict.VALID, 3, "safe mission route", warnings, b, proof, reachable, optional, false);
        var game = new AdventureEngine(level);
        var walked = new BitSet(level.size());
        var route = new ArrayList<Direction>();
        while (game.state() == State.PLAYING && (stop = b.stop()) == null) {
            walked.set(game.mission().cell());
            var view = new AdventureEngine.Cell[level.size()];
            for (int i = 0; i < view.length; i++)
                view[i] = game.observe(i);
            var missing = EnumSet.copyOf(level.required().keySet());
            missing.removeAll(game.result().required());
            Direction next = observedStep(level.rows(), level.cols(), game.mission().cell(), game.mission().held(),
                    view, walked, missing, b);
            if (next == null)
                break;
            var old = game.mission();
            if (!game.act(AdventureEngine.Action.MOVE, next, 0) || game.hp() != level.hp())
                break;
            route.add(next);
            var now = game.mission();
            if (old.keys() != now.keys() || old.doors() != now.doors() || old.treasures() != now.treasures())
                walked.clear();
        }
        if (game.state() == State.WON && b.stop() == null)
            return report(Verdict.VALID, 4, "observable route", warnings, b, route, reachable, optional, true);
        return report(Verdict.INCONCLUSIVE, 4,
                b.stop() != null ? b.stop() : b.visited >= b.limit ? "state budget" : game.state() == State.LOST ? "observable walk exceeded move limit" : "no further certified move",
                warnings, b, proof, reachable, optional, false);
    }

    /**
     * BFS đến ô an toàn chưa đi qua bằng đúng góc nhìn UI. Không truyền layout vào
     * bộ chọn bước.
     */
    private static Direction observedStep(int rows, int cols, int start, int held, AdventureEngine.Cell[] cells,
            BitSet walked, Set<Goal> missing, Budget b) {
        var safe = new BitSet(cells.length);
        for (int i = 0; i < cells.length; i++) {
            var c = cells[i];
            if (c.explored() || c.landmark() != '.')
                safe.set(i);
        }
        // Từ clue 0, cả tám láng giềng đều an toàn. Chỉ bước qua cạnh trực giao đã thấy.
        for (int i = 0; i < cells.length; i++)
            if (cells[i].clue() == 0) {
                int r = i / cols, c = i % cols;
                for (int y = Math.max(0, r - 1); y <= Math.min(rows - 1, r + 1); y++)
                    for (int x = Math.max(0, c - 1); x <= Math.min(cols - 1, c + 1); x++)
                        safe.set(y * cols + x);
            }
        var queue = new ArrayDeque<Integer>();
        var seen = new BitSet(cells.length);
        var first = new Direction[cells.length];
        queue.add(start);
        seen.set(start);
        Direction frontier = null;
        while (!queue.isEmpty()) {
            if (b.stop() != null || !b.take())
                return null;
            int at = queue.remove();
            // Ưu tiên đích nhiệm vụ đã nhìn thấy và có hành lang an toàn tới được.
            if (at != start) {
                char tile = cells[at].landmark();
                if (tile == 'K' && (missing.contains(Goal.KEY) || held == 0 && missing.contains(Goal.DOOR))
                        || tile == 'D' && missing.contains(Goal.DOOR)
                        || tile == 'T' && missing.contains(Goal.TREASURE)
                        || tile == 'X' && missing.equals(Set.of(Goal.EXIT))) return first[at];
                if (frontier == null && !walked.get(at)) frontier = first[at];
            }
            for (var d : Direction.values()) {
                int r = at / cols + d.dr, c = at % cols + d.dc;
                if (r < 0 || c < 0 || r >= rows || c >= cols)
                    continue;
                int to = r * cols + c;
                var v = cells[to];
                if (seen.get(to) || !safe.get(to) || !v.visible() && !v.explored() || v.landmark() == '#'
                        || v.landmark() == 'D' && held == 0)
                    continue;
                first[to] = at == start ? d : first[at];
                seen.set(to);
                queue.add(to);
            }
        }
        return frontier;
    }
    private static List<Direction> path(Node end) {
        var path = new ArrayDeque<Direction>();
        while (end != null && end.previous != null) {
            path.addFirst(end.direction);
            end = end.previous;
        }
        return List.copyOf(path);
    }
    private static Report report(Verdict v, int stage, String why, List<String> warnings, Budget b,
            List<Direction> path, Set<Goal> required, Set<Goal> optional, boolean proof) {
        return new Report(v, stage, why, List.copyOf(warnings), b.visited, b.time(), List.copyOf(path),
                Set.copyOf(required), Set.copyOf(optional), proof);
    }
}
