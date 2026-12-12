package com.minefield.adventure;

import java.util.*;
import com.minefield.engine.Board.State;
import com.minefield.adventure.AdventureLevel.Direction;
import com.minefield.adventure.AdventureLevel.Goal;

/** Engine tất định. Bên gọi cung cấp số mili giây chơi tích lũy. */
public final class AdventureEngine {
    /**
     * Hợp đồng đầu vào cho bộ tiêu hao ở giai đoạn 8. eventId là khóa duy nhất của
     * giao dịch.
     */
    public enum Item {
        SHIELD("shield", "hits", 1, 10), HEAL("heal", "hp", 1, 100),
        DETECTOR("detector", "mines", 1, 4), LANTERN("lantern", "safeCells", 1, 4),
        EXTRA_TIME("extra-time", "seconds", 30, 3600), UNDO("undo", "actions", 1, 10);

        private final String code, parameter;
        private final int initial, maximum;

        Item(String code, String parameter, int initial, int maximum) {
            this.code = code;
            this.parameter = parameter;
            this.initial = initial;
            this.maximum = maximum;
        }

        public String code() { return code; }
        public String parameter() { return parameter; }
        public int initial() { return initial; }
        public int maximum() { return maximum; }

        public static Optional<Item> byCode(String code) {
            return Arrays.stream(values()).filter(item -> item.code.equals(code)).findFirst();
        }
    }
    public record ItemRequest(UUID sessionId, UUID eventId, Item item, int cell, int expectedRevision) {
        public ItemRequest {
            Objects.requireNonNull(sessionId);
            Objects.requireNonNull(eventId);
            Objects.requireNonNull(item);
            if (expectedRevision < 1 || cell < -1)
                throw new IllegalArgumentException("Invalid item request");
        }
    }
    public enum Action {
        MOVE, FLAG, PAUSE, RESUME, EXPIRE, ABANDON, USE_ITEM
    }
    public enum Event {
        MOVED, DISCOVERED, FLAGGED, UNFLAGGED, TRIGGERED, DAMAGED, TREASURE, KEY, DOOR, OBJECTIVE, EXIT_PENDING, PAUSED, RESUMED, WON, LOST_HP, LOST_MOVES, LOST_TIME, ABANDONED, HEALED,
        SHIELD_ACTIVATED, SHIELD_SPENT, MINE_DETECTED, LANTERN_LIT, TIME_EXTENDED, UNDONE
    }
    public record Effect(Event event, int cell, int value) {
    }
    /** Payload của lệnh tiêu hao, chỉ chứa dữ liệu cần phát lại hiệu ứng. */
    public record ItemUse(UUID eventId, Item item, int cell, ItemEffect effect) {
        public ItemUse(UUID eventId, Item item, int cell) { this(eventId, item, cell, null); }

        public ItemUse {
            Objects.requireNonNull(eventId);
            Objects.requireNonNull(item);
            if (effect != null) effect.validate(item);
        }
    }
    /** Phiên bản 1 của catalog được mã hóa bằng null trong archive cũ. */
    public record ItemEffect(long revision, int amount) {
        public void validate(Item item) {
            if (revision < 1 || amount < 1 || amount > item.maximum() || revision == 1 && amount != item.initial())
                throw new IllegalArgumentException("Invalid Adventure item effect");
        }
    }
    public record Turn(Action action, Direction direction, long elapsed, List<Effect> effects, ItemUse itemUse) {
        public Turn(Action action, Direction direction, long elapsed, List<Effect> effects) {
            this(action, direction, elapsed, effects, null);
        }
        public Turn {
            effects = List.copyOf(effects);
        }
    }
    public record Snapshot(int format, AdventureMap.Mission mission, Direction facing, int hp, int moves,
            long elapsed, State state, Event reason, String revealed, String flags, String triggered, int assists,
            boolean shield, String detected, long extraMillis, Integer shieldHits) {
    }
    public record Archive(int format, AdventureLevel level, List<Turn> turns, Snapshot snapshot) {
        public Archive {
            turns = List.copyOf(turns);
        }
    }
    public record Cell(boolean visible, boolean explored, boolean flagged, boolean triggered, char landmark,
            int clue, boolean detected) {
    }
    public record Result(String levelId, int version, State state, Event reason, long elapsed, int moves, int hp,
            int treasures, Set<Goal> required, Set<Goal> optional, Set<Goal> starCriteria, int assists,
            String reward, Map<Item,Integer> itemsUsed) {
        public Result {
            itemsUsed = itemsUsed == null ? Map.of() : Map.copyOf(itemsUsed);
        }
        public Result(String levelId, int version, State state, Event reason, long elapsed, int moves, int hp,
                int treasures, Set<Goal> required, Set<Goal> optional, Set<Goal> starCriteria, int assists, String reward) {
            this(levelId, version, state, reason, elapsed, moves, hp, treasures, required, optional, starCriteria,
                    assists, reward, Map.of());
        }
    }

    private record Gameplay(AdventureMap.Mission mission, Direction facing, int hp, int moves,
            BitSet revealed, BitSet flags, BitSet triggered) {}

    private final AdventureLevel level;
    private final AdventureMap map;
    private AdventureMap.Mission mission;
    private Direction facing = Direction.SOUTH;
    private final BitSet revealed = new BitSet(), flags = new BitSet(), triggered = new BitSet();
    private final List<Turn> turns = new ArrayList<>();
    private final Set<UUID> usedItems = new HashSet<>();
    private final Map<Item,Integer> itemCounts = new EnumMap<>(Item.class);
    private final BitSet detected = new BitSet();
    private int shieldHits;
    private boolean versionedEffects;
    private long extraMillis;
    private final Deque<Gameplay> undo = new ArrayDeque<>();
    private State state = State.PLAYING;
    private Event reason;
    private int hp, moves;
    private long elapsed;

    public AdventureEngine(AdventureLevel level) {
        this.level = level;
        map = new AdventureMap(level);
        mission = map.initial();
        hp = level.hp();
        discover(mission.cell(), new ArrayList<>());
    }
    public AdventureLevel level() {
        return level;
    }
    public AdventureMap.Mission mission() {
        return mission;
    }
    public State state() {
        return state;
    }
    public int hp() {
        return hp;
    }
    /** Hướng hiện tại của nhân vật, dùng chung cho hiển thị trực tiếp và Replay. */
    public Direction facing() {
        return facing;
    }
    public int moves() {
        return moves;
    }
    public long elapsed() {
        return elapsed;
    }
    public boolean shieldActive() { return shieldHits > 0; }
    public long timeLimitMillis() { return level.seconds()*1000L + extraMillis; }
    public boolean terminal() {
        return state != State.PLAYING && state != State.PAUSED;
    }
    public int turnCount() {
        return turns.size();
    }
    public Turn lastTurn() {
        return turns.get(turns.size() - 1);
    }
    private boolean visible(int cell) {
        return level.radius() == 0 || level.distance(mission.cell(), cell) <= level.radius();
    }

    /** Góc nhìn công khai. Đất ẩn và mìn ẩn trả cùng dữ liệu cho người chơi. */
    public Cell observe(int cell) {
        boolean seen = revealed.get(cell), light = visible(cell);
        char mark = light || seen ? level.tile(cell) : '.';
        if (mark == '*' || mark == 'S' || (mark == 'K' || mark == 'T') && map.used(mission, cell))
            mark = '.';
        if (mark == 'D' && map.used(mission, cell))
            mark = 'd';
        return new Cell(light, seen, flags.get(cell), triggered.get(cell), mark,
                seen && !triggered.get(cell) ? map.clue(cell) : -1, detected.get(cell));
    }
    private static String encode(BitSet bits) {
        return Base64.getEncoder().encodeToString(bits.toByteArray());
    }
    public Snapshot snapshot() {
        int format = versionedEffects ? 4 : usedItems.isEmpty() ? 1 : itemCounts.keySet().equals(Set.of(Item.HEAL)) ? 2 : 3;
        return new Snapshot(format, mission, facing, hp, moves, elapsed, state, reason,
                encode(revealed), encode(flags), encode(triggered), usedItems.size(), shieldActive(),
                format >= 3 ? encode(detected) : null, extraMillis, format == 4 ? shieldHits : null);
    }
    public Archive archive() {
        var image = snapshot();
        return new Archive(image.format(), level, turns, image);
    }

    /** Đến hạn trước khi xét lệnh. Đồng hồ dừng khi pause hoặc terminal. */
    public boolean advance(long at) {
        if (at < elapsed)
            throw new IllegalArgumentException("Time moved backwards");
        if (state != State.PLAYING)
            return false;
        if (level.seconds() > 0 && at >= timeLimitMillis()) {
            elapsed = timeLimitMillis();
            reason = Event.LOST_TIME;
            state = State.LOST;
            turns.add(new Turn(Action.EXPIRE, null, elapsed, List.of(new Effect(reason, mission.cell(), 0))));
            return true;
        }
        elapsed = at;
        return false;
    }
    public boolean act(Action action, Direction direction, long at) {
        Objects.requireNonNull(action);
        if ((action == Action.MOVE || action == Action.FLAG) != (direction != null))
            throw new IllegalArgumentException("Invalid direction");
        if (action == Action.USE_ITEM)
            throw new IllegalArgumentException("Item payload required");
        if (advance(at))
            return true;
        if (terminal() || action == Action.EXPIRE
                || state == State.PAUSED && action != Action.RESUME && action != Action.ABANDON)
            return false;
        var events = new ArrayList<Effect>();
        int pos = mission.cell();
        switch (action) {
            case MOVE -> {
                var next = map.enter(mission, direction);
                if (next == null || flags.get(next.cell()))
                    return false;
                rememberGameplay();
                move(next, direction, events);
            }
            case FLAG -> {
                int to = level.step(pos, direction);
                if (to < 0 || revealed.get(to) || observe(to).landmark() != '.')
                    return false;
                rememberGameplay();
                flags.flip(to);
                events.add(new Effect(flags.get(to) ? Event.FLAGGED : Event.UNFLAGGED, to, 0));
            }
            case PAUSE -> {
                state = State.PAUSED;
                events.add(new Effect(Event.PAUSED, pos, 0));
            }
            case RESUME -> {
                if (state != State.PAUSED)
                    return false;
                state = State.PLAYING;
                events.add(new Effect(Event.RESUMED, pos, 0));
            }
            case ABANDON -> {
                state = State.ABANDONED;
                reason = Event.ABANDONED;
                events.add(new Effect(reason, pos, 0));
            }
            default -> throw new IllegalStateException();
        }
        turns.add(new Turn(action, direction, elapsed, events));
        return true;
    }
    public boolean canHeal(long at) { return canRequest(Item.HEAL, at); }

    /** Điều kiện công khai để vẽ nút. Các đích dò/soi chỉ được xác minh khi dùng vật phẩm. */
    public boolean canRequest(Item item, long at) {
        if (state != State.PLAYING || at < elapsed || (level.seconds()>0 && at>=timeLimitMillis()))
            return false;
        return switch(item) {
            case HEAL -> hp<level.hp();
            case SHIELD -> !shieldActive();
            case EXTRA_TIME -> level.seconds()>0 && timeLimitMillis()<Long.MAX_VALUE;
            case UNDO -> !undo.isEmpty() && undoable(lastTurn().action());
            case DETECTOR, LANTERN -> true;
        };
    }

    private boolean validTarget(Item item,int cell) {
        if (cell<0 || cell>=level.size() || level.distance(mission.cell(),cell)!=1 || !visible(cell)) return false;
        char tile=level.tile(cell);
        return switch(item) {
            case DETECTOR -> tile=='*' && !detected.get(cell) && !triggered.get(cell);
            case LANTERN -> tile!='*' && tile!='#' && tile!='D' && !revealed.get(cell) && !flags.get(cell);
            default -> false;
        };
    }

    private List<Integer> targets(Item item, int first, int amount) {
        var cells = new ArrayList<Integer>(amount);
        if (first != -1) {
            if (!validTarget(item, first)) return List.of();
            cells.add(first);
        }
        for(var direction:Direction.values()){
            if (cells.size() == amount) break;
            int cell=level.step(mission.cell(),direction);
            if(cell != first && validTarget(item,cell)) cells.add(cell);
        }
        return cells;
    }

    /** Trả false và giữ nguyên Engine nếu hiệu ứng không áp dụng được. */
    public boolean useItem(ItemUse use, long at) {
        var item=use.item();
        if (!canRequest(item,at) || usedItems.contains(use.eventId())) return false;
        var rule=use.effect();
        int amount=rule == null ? item.initial() : rule.amount();
        int target=use.cell();
        List<Integer> cells=List.of();
        if(item==Item.DETECTOR || item==Item.LANTERN) {
            cells=targets(item,target,amount);
            if (cells.isEmpty()) return false;
            target=cells.get(0);
        } else if(target!=-1) return false;
        if (item==Item.EXTRA_TIME && timeLimitMillis()>Long.MAX_VALUE-amount*1000L) return false;
        var before=result();
        var effects=new ArrayList<Effect>();
        elapsed=at;
        switch(item) {
            case HEAL -> {
                int restored=Math.min(amount,level.hp()-hp);
                hp+=restored;
                effects.add(new Effect(Event.HEALED,mission.cell(),restored));
            }
            case SHIELD -> { shieldHits=amount; effects.add(new Effect(Event.SHIELD_ACTIVATED,mission.cell(),amount)); }
            case DETECTOR -> {
                for (int cell:cells) { detected.set(cell); effects.add(new Effect(Event.MINE_DETECTED,cell,1)); }
            }
            case LANTERN -> {
                for (int cell:cells) if (!revealed.get(cell)) { reveal(cell,effects); effects.add(new Effect(Event.LANTERN_LIT,cell,1)); }
            }
            case EXTRA_TIME -> { extraMillis+=amount*1000L; effects.add(new Effect(Event.TIME_EXTENDED,mission.cell(),amount)); }
            case UNDO -> {
                int count=Math.min(amount,undo.size());
                undoGameplay(count);
                effects.add(new Effect(Event.UNDONE,mission.cell(),count));
            }
        }
        versionedEffects |= rule != null;
        usedItems.add(use.eventId());
        itemCounts.merge(item,1,Integer::sum);
        var after=result();
        markObjectives(before.required(),after.required(),effects);
        markObjectives(before.optional(),after.optional(),effects);
        if (map.complete(mission,hp,moves,elapsed)) finish(State.WON,Event.WON,effects);
        turns.add(new Turn(Action.USE_ITEM,null,elapsed,effects,new ItemUse(use.eventId(),item,target,rule)));
        return true;
    }

    private void rememberGameplay(){
        if (turns.isEmpty() || !undoable(lastTurn().action())) undo.clear();
        undo.addFirst(new Gameplay(mission,facing,hp,moves,(BitSet)revealed.clone(),(BitSet)flags.clone(),
                (BitSet)triggered.clone()));
        if (undo.size()>Item.UNDO.maximum()) undo.removeLast();
    }

    private static boolean undoable(Action action) { return action==Action.MOVE || action==Action.FLAG; }

    /** Tách memento bàn khỏi đồng hồ và tài sản đã tiêu hao, gồm cả khiên đã mất. */
    private void undoGameplay(int count){
        for (int i=1;i<count;i++) undo.removeFirst();
        var previous=undo.removeFirst();
        mission=previous.mission();
        facing=previous.facing();
        hp=previous.hp();
        moves=previous.moves();
        revealed.clear(); revealed.or(previous.revealed());
        flags.clear(); flags.or(previous.flags());
        triggered.clear(); triggered.or(previous.triggered());
        undo.clear();
    }

    private void move(AdventureMap.Mission next, Direction dir, List<Effect> effects) {
        var before = result();
        int to = next.cell();
        var previous = mission;
        moves++;
        mission = next;
        facing = dir;
        effects.add(new Effect(Event.MOVED, to, 0));
        if (next.keys() != previous.keys())
            effects.add(new Effect(Event.KEY, to, 1));
        if (next.treasures() != previous.treasures())
            effects.add(new Effect(Event.TREASURE, to, level.treasureValue()));
        if (next.doors() != previous.doors())
            effects.add(new Effect(Event.DOOR, to, 1));
        if (level.tile(to) == '*' && !triggered.get(to)) {
            triggered.set(to);
            int damage = Math.min(hp, level.damage());
            effects.add(new Effect(Event.TRIGGERED, to, 0));
            if (shieldActive()) {
                shieldHits--;
                effects.add(new Effect(Event.SHIELD_SPENT, to, 1));
            } else {
                hp -= damage;
                effects.add(new Effect(Event.DAMAGED, to, damage));
            }
        }
        discover(to, effects);
        var after = result();
        markObjectives(before.required(), after.required(), effects);
        markObjectives(before.optional(), after.optional(), effects);
        if (hp == 0)
            finish(State.LOST, Event.LOST_HP, effects);
        else if (map.complete(mission, hp, moves, elapsed))
            finish(State.WON, Event.WON, effects);
        else if (level.moves() > 0 && moves >= level.moves())
            finish(State.LOST, Event.LOST_MOVES, effects);
        else if (to == map.exit())
            effects.add(new Effect(Event.EXIT_PENDING, to, 0));
    }
    private void markObjectives(Set<Goal> before, Set<Goal> after, List<Effect> effects) {
        for (Goal goal : Goal.values())
            if (after.contains(goal) && !before.contains(goal))
                effects.add(new Effect(Event.OBJECTIVE, mission.cell(), goal.ordinal()));
    }
    private void finish(State end, Event cause, List<Effect> effects) {
        state = end;
        reason = cause;
        effects.add(new Effect(cause, mission.cell(), 0));
    }
    private void reveal(int cell, List<Effect> effects) {
        if (!revealed.get(cell)) {
            revealed.set(cell);
            effects.add(new Effect(Event.DISCOVERED, cell, 0));
        }
    }
    private void discover(int cell, List<Effect> effects) {
        reveal(cell, effects);
        // Số 0 chứng minh bốn bước sát người chơi an toàn. Không flood xuyên cửa hay sương.
        if (map.clue(cell) != 0 || triggered.get(cell))
            return;
        for (var d : Direction.values()) {
            int to = level.step(cell, d);
            if (to >= 0 && visible(to) && level.tile(to) != '#' && !flags.get(to))
                reveal(to, effects);
        }
    }
    private Set<Goal> achieved(Map<Goal, Integer> goals) {
        var result = EnumSet.noneOf(Goal.class);
        goals.forEach((g, n) -> {
            if (map.meets(g, n, mission, hp, moves, elapsed))
                result.add(g);
        });
        return Set.copyOf(result);
    }
    public Result result() {
        return new Result(level.id(), level.version(), state, reason, elapsed, moves, hp,
                Long.bitCount(mission.treasures()), achieved(level.required()), achieved(level.optional()),
                achieved(level.stars()), usedItems.size(), level.reward(), itemCounts);
    }
    /**
     * Phát một lệnh bằng luật thật, đối chiếu cả sự kiện dẫn xuất để phát hiện log
     * sai.
     */
    public void replay(Turn expected) {
        if (expected.elapsed() < elapsed || state == State.PAUSED && expected.elapsed() != elapsed
                || !replayAction(expected)
                || !lastTurn().equals(expected))
            throw new IllegalArgumentException("Invalid adventure turn " + turns.size());
    }
    private boolean replayAction(Turn expected) {
        if (expected.action() == Action.USE_ITEM)
            return expected.direction() == null && expected.itemUse() != null
                    && useItem(expected.itemUse(), expected.elapsed());
        return expected.itemUse() == null && act(expected.action(), expected.direction(), expected.elapsed());
    }

    public static AdventureEngine restore(Archive archive) {
        if ((archive.format() < 1 || archive.format() > 4) || archive.snapshot().format() != archive.format())
            throw new IllegalArgumentException("Unknown snapshot version");
        var game = new AdventureEngine(archive.level());
        archive.turns().forEach(game::replay);
        game.advance(archive.snapshot().elapsed());
        if (game.turnCount() != archive.turns().size() || !game.snapshot().equals(archive.snapshot()))
            throw new IllegalArgumentException("Adventure snapshot mismatch");
        return game;
    }
}
