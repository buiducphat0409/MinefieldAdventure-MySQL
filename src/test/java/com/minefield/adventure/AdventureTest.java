package com.minefield.adventure;

import com.google.gson.*;
import com.minefield.engine.Board.State;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static com.minefield.adventure.AdventureLevel.Direction.*;
import static com.minefield.adventure.AdventureEngine.Action.*;
import static com.minefield.adventure.AdventureLevel.Goal.*;
import static com.minefield.adventure.LevelValidator.Verdict.*;
import static org.junit.jupiter.api.Assertions.*;

class AdventureTest {
    static AdventureLevel level(String... grid) {
        return new AdventureLevel(1, "test", 1, 1, "Thử", "Test", grid.length, grid[0].length(), List.of(grid), 3,
                2, 0, 0, 0, Map.of(EXIT, 1), Map.of(), Map.of(), 5, "future", "test");
    }
    static AdventureLevel change(AdventureLevel l, String field, JsonElement value) {
        Gson gson = new Gson();
        var obj = gson.toJsonTree(l).getAsJsonObject();
        obj.add(field, value);
        return gson.fromJson(obj, AdventureLevel.class);
    }
    static LevelValidator.Report validate(AdventureLevel l, boolean infer) {
        return LevelValidator.validate(l, infer, 100000, 3000, () -> false);
    }
    static java.util.stream.IntStream stageIndices() { return java.util.stream.IntStream.range(0,30); }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.MethodSource("stageIndices")
    void chapterHasSafeWinningReplay(int index) {
        var catalog = AdventureLevel.catalog();
        assertEquals(30, catalog.size());
        var l = catalog.get(index);
        long started=System.nanoTime();
        var proof = validate(l, false);
        assertEquals(VALID, proof.verdict(), proof.toString());
        var run = new AdventureEngine(l);
        for (var d : proof.path())
            assertTrue(run.act(MOVE, d, run.elapsed() + 1));
        assertEquals(State.WON, run.state());
        assertEquals(l.hp(), run.hp());
        var archive = run.archive();
        var gson = new Gson();
        assertEquals(archive, AdventureEngine
                .restore(gson.fromJson(gson.toJson(archive), AdventureEngine.Archive.class)).archive());
        assertFalse(run.act(MOVE, WEST, run.elapsed()));
        assertEquals(VALID,LevelValidator.validate(l,1,100,3000,()->false).verdict());
        assertEquals(VALID,LevelValidator.validate(l,2,100000,3000,()->false).verdict());
        var infer = validate(l, true);
        if (index<=6 || index==18) assertTrue(infer.inferred());
        if (infer.inferred()) {
            assertTrue(infer.inferred());
            var certified=new AdventureEngine(l);
            for(var direction:infer.path()) assertTrue(certified.act(MOVE,direction,0));
            assertEquals(State.WON,certified.state());
            assertEquals(l.hp(),certified.hp());
        }
        var perfect = LevelValidator.threeStars(l,100000,3000,()->false);
        assertEquals(VALID, perfect.verdict(), l.id());
        var perfectRun = new AdventureEngine(l);
        for (var d : perfect.path()) assertTrue(perfectRun.act(MOVE,d,perfectRun.elapsed()+1000));
        assertEquals(3,Campaign.stars(l,perfectRun.result()), l.id());
        System.out.printf(Locale.ROOT, "AUDIT|%d|%s|%d|%d|%d|%d|%d|%s|%s|%d|%d%n",
                index+1,l.id(),proof.solutionMoves(),perfect.solutionMoves(),proof.visited(),infer.visited(),
                (System.nanoTime()-started)/1_000_000,infer.verdict(),infer.reason(),infer.solutionMoves(),perfect.visited());
        System.out.println(l.id() + " steps=" + proof.solutionMoves() + " states=" + proof.visited()
                + " inference=" + infer.verdict() + " reason=" + infer.reason() + " steps=" + infer.solutionMoves()
                + " warnings=" + proof.warnings());
    }
    @Test
    void healingIsAnUntimedMoveIndependentEffectAndReplaysWithItsUuid() {
        var game=new AdventureEngine(level("S*..X","....*"));
        var use=new AdventureEngine.ItemUse(UUID.randomUUID(),AdventureEngine.Item.HEAL,-1);
        assertFalse(game.useItem(use,12));
        assertEquals(0,game.elapsed());
        game.act(MOVE,EAST,20);
        assertEquals(1,game.hp());
        game.act(PAUSE,null,25);
        assertFalse(game.useItem(use,25));
        game.act(RESUME,null,25);
        assertTrue(game.useItem(use,30));
        assertEquals(2,game.hp());
        assertEquals(1,game.moves());
        assertFalse(game.useItem(use,35));
        assertEquals(30,game.elapsed());
        assertEquals(1,game.result().assists());
        assertEquals(2,game.archive().format());
        var json=new Gson();
        var roundTrip=json.fromJson(json.toJson(game.archive()),AdventureEngine.Archive.class);
        assertEquals(game.archive(),AdventureEngine.restore(roundTrip).archive());
        var duplicate=new ArrayList<>(roundTrip.turns());
        duplicate.add(roundTrip.turns().get(roundTrip.turns().size()-1));
        assertThrows(IllegalArgumentException.class,()->AdventureEngine.restore(
                new AdventureEngine.Archive(2,roundTrip.level(),duplicate,roundTrip.snapshot())));

        var atDeadline=new AdventureEngine(change(level("S*X"),"seconds",new JsonPrimitive(1)));
        atDeadline.act(MOVE,EAST,40);
        var before=atDeadline.archive();
        assertFalse(atDeadline.useItem(use,1000));
        assertEquals(before,atDeadline.archive());
        atDeadline.advance(1000);
        assertFalse(atDeadline.useItem(use,1000));
    }

    private static boolean use(AdventureEngine engine,AdventureEngine.Item item,int target,long at) {
        return engine.useItem(new AdventureEngine.ItemUse(UUID.randomUUID(),item,target),at);
    }

    @Test void readsAndReplaysAllThreeLegacyArchiveFormats() {
        var stage = change(level("X...", "*S*T", "T..."), "seconds", new JsonPrimitive(10));
        var run = new AdventureEngine(stage);
        assertArchiveRoundTrip(run, 1);
        assertTrue(run.act(MOVE, EAST, 1));
        assertTrue(run.useItem(new AdventureEngine.ItemUse(UUID.randomUUID(), AdventureEngine.Item.HEAL, -1), 2));
        assertArchiveRoundTrip(run, 2);
        assertTrue(run.useItem(new AdventureEngine.ItemUse(UUID.randomUUID(), AdventureEngine.Item.EXTRA_TIME, -1), 3));
        assertArchiveRoundTrip(run, 3);
    }

    private static void assertArchiveRoundTrip(AdventureEngine run, int format) {
        var gson = new Gson();
        var archive = run.archive();
        assertEquals(format, archive.format());
        assertEquals(archive, AdventureEngine.restore(gson.fromJson(gson.toJson(archive),
                AdventureEngine.Archive.class)).archive());
    }

    @Test void versionedEffectsCombineWithoutRestoringShieldOrTimeOnUndo() {
        var level=change(level("X...","*S*T","T..."),"seconds",new JsonPrimitive(10));
        var game=new AdventureEngine(level);
        assertTrue(useVersion(game,AdventureEngine.Item.DETECTOR,2,1));
        assertTrue(game.observe(4).detected());
        assertTrue(game.observe(6).detected());
        assertTrue(useVersion(game,AdventureEngine.Item.LANTERN,2,2));
        assertTrue(game.observe(1).explored());
        assertTrue(game.observe(9).explored());
        assertTrue(useVersion(game,AdventureEngine.Item.EXTRA_TIME,45,3));
        assertTrue(useVersion(game,AdventureEngine.Item.SHIELD,2,4));
        assertTrue(game.act(MOVE,EAST,5));
        assertTrue(game.shieldActive());
        assertTrue(game.act(MOVE,WEST,6));
        assertTrue(game.act(MOVE,WEST,7));
        assertFalse(game.shieldActive());
        assertTrue(useVersion(game,AdventureEngine.Item.UNDO,2,8));
        assertEquals(1,game.moves());
        assertEquals(8,game.elapsed());
        assertEquals(55_000,game.timeLimitMillis());
        assertFalse(game.shieldActive());
        assertFalse(useVersion(game,AdventureEngine.Item.UNDO,2,9));
        assertTrue(game.act(MOVE,WEST,10));
        assertTrue(game.act(MOVE,WEST,11));
        assertTrue(game.hp()<level.hp());
        assertTrue(useVersion(game,AdventureEngine.Item.HEAL,10,12));
        assertEquals(level.hp(),game.hp());
        assertEquals(4,game.archive().format());
        var json=new Gson();
        assertEquals(game.archive(),AdventureEngine.restore(json.fromJson(json.toJson(game.archive()),
                AdventureEngine.Archive.class)).archive());
    }

    private static boolean useVersion(AdventureEngine game, AdventureEngine.Item item, int amount, long elapsed) {
        return game.useItem(new AdventureEngine.ItemUse(UUID.randomUUID(),item,-1,
                new AdventureEngine.ItemEffect(2,amount)),elapsed);
    }

    @Test
    void shieldBlocksOneMineAndUndoDoesNotReactivateIt() {
        var game=new AdventureEngine(level("S**X","...."));
        assertTrue(use(game,AdventureEngine.Item.SHIELD,-1,10));
        assertFalse(use(game,AdventureEngine.Item.SHIELD,-1,11));
        assertFalse(use(game,AdventureEngine.Item.UNDO,-1,11));
        game.act(MOVE,EAST,20);
        assertFalse(game.shieldActive());
        assertEquals(3,game.hp());
        assertTrue(game.lastTurn().effects().stream().anyMatch(e->e.event()==AdventureEngine.Event.SHIELD_SPENT));
        assertTrue(use(game,AdventureEngine.Item.UNDO,-1,30));
        assertEquals(0,game.moves());
        assertEquals(30,game.elapsed());
        assertFalse(game.shieldActive());
        assertFalse(use(game,AdventureEngine.Item.UNDO,-1,31));
        game.act(MOVE,EAST,35);
        assertEquals(1,game.hp());
        assertTrue(use(game,AdventureEngine.Item.HEAL,-1,40));
        assertFalse(use(game,AdventureEngine.Item.UNDO,-1,41));
        assertEquals(2,game.hp());
        assertEquals(Map.of(AdventureEngine.Item.SHIELD,1,AdventureEngine.Item.UNDO,1,AdventureEngine.Item.HEAL,1),
                game.result().itemsUsed());
        assertEquals(game.archive(),AdventureEngine.restore(game.archive()).archive());
    }

    @Test
    void detectorAndLanternRevealOneAdjacentTileWithoutCollectingIt() {
        var l=change(level("S*T#X","T.#..","....*"),"radius",new JsonPrimitive(1));
        var game=new AdventureEngine(l);
        assertFalse(use(game,AdventureEngine.Item.DETECTOR,14,1));
        assertTrue(use(game,AdventureEngine.Item.DETECTOR,-1,2));
        assertTrue(game.observe(1).detected());
        assertFalse(game.observe(14).detected());
        assertFalse(use(game,AdventureEngine.Item.DETECTOR,-1,3));
        assertFalse(use(game,AdventureEngine.Item.LANTERN,2,3));
        assertFalse(use(game,AdventureEngine.Item.LANTERN,1,3));
        assertTrue(use(game,AdventureEngine.Item.LANTERN,-1,4));
        assertTrue(game.observe(5).explored());
        assertEquals(0,game.result().treasures());
        assertFalse(use(game,AdventureEngine.Item.LANTERN,-1,5));
        game.act(MOVE,SOUTH,6);
        assertEquals(1,game.result().treasures());
        assertEquals(game.archive(),AdventureEngine.restore(game.archive()).archive());
    }

    @Test
    void timeExtensionOnlyAppliesBeforeDeadlineAndUndoKeepsElapsedTime() {
        var game=new AdventureEngine(change(level("S...X"),"seconds",new JsonPrimitive(1)));
        assertFalse(use(game,AdventureEngine.Item.EXTRA_TIME,-1,1000));
        assertTrue(use(game,AdventureEngine.Item.EXTRA_TIME,-1,999));
        assertEquals(31_000,game.timeLimitMillis());
        game.act(MOVE,EAST,1100);
        assertTrue(use(game,AdventureEngine.Item.UNDO,-1,1200));
        assertEquals(1200,game.elapsed());
        assertEquals(31_000,game.timeLimitMillis());
        assertFalse(game.advance(30_999));
        assertTrue(game.advance(31_000));
        assertFalse(use(game,AdventureEngine.Item.EXTRA_TIME,-1,31_000));
        assertFalse(use(new AdventureEngine(level("SX")),AdventureEngine.Item.EXTRA_TIME,-1,0));
        assertEquals(game.archive(),AdventureEngine.restore(game.archive()).archive());
    }

    @Test
    void undoRestoresKeyDoorTreasureAndFlagsWithoutDuplicatingMissionProgress() {
        var game=new AdventureEngine(level("SKDT.X"));
        game.act(FLAG,EAST,1); // K là địa vật, thao tác cờ bị từ chối.
        game.act(MOVE,EAST,2);
        assertTrue(use(game,AdventureEngine.Item.UNDO,-1,3));
        assertEquals(0,game.mission().held());
        game.act(MOVE,EAST,4);
        game.act(MOVE,EAST,5);
        assertEquals(0,game.mission().held());
        assertTrue(use(game,AdventureEngine.Item.UNDO,-1,6));
        assertEquals('D',game.observe(2).landmark());
        assertEquals(1,game.mission().held());
        game.act(MOVE,EAST,7);game.act(MOVE,EAST,8);
        assertEquals(1,game.result().treasures());
        assertTrue(use(game,AdventureEngine.Item.UNDO,-1,9));
        assertEquals(0,game.result().treasures());
        game.act(MOVE,EAST,10);
        assertEquals(1,game.result().treasures());
        assertEquals(game.archive(),AdventureEngine.restore(game.archive()).archive());
        var flag=new AdventureEngine(level("S*X"));
        assertTrue(flag.act(FLAG,EAST,0));
        assertTrue(use(flag,AdventureEngine.Item.UNDO,-1,1));
        assertFalse(flag.observe(1).flagged());
    }

    @Test
    void damageCluesFlagsMovementPauseAndTerminal() {
        var g = new AdventureEngine(level("S*.", "...", "*.X"));
        assertEquals(1, g.observe(0).clue());
        assertEquals(g.observe(1), g.observe(3));
        assertFalse(g.act(MOVE, WEST, 0));
        assertTrue(g.act(FLAG, EAST, 1));
        assertFalse(g.act(MOVE, EAST, 1));
        assertTrue(g.act(FLAG, EAST, 2));
        assertTrue(g.act(MOVE, EAST, 3));
        assertEquals(1, g.hp());
        assertTrue(g.observe(1).triggered());
        assertTrue(g.act(MOVE, WEST, 4));
        assertEquals(1, g.observe(0).clue());
        assertTrue(g.act(MOVE, EAST, 5));
        assertEquals(1, g.hp());
        g.act(PAUSE, null, 6);
        assertFalse(g.act(MOVE, SOUTH, 1000));
        assertEquals(6, g.elapsed());
        g.act(RESUME, null, 1000);
        for (var d : List.of(SOUTH, WEST, SOUTH))
            g.act(MOVE, d, g.elapsed() + 1);
        assertEquals(0, g.hp());
        assertEquals(State.LOST, g.state());
        assertEquals(6, g.moves());
        assertFalse(g.act(FLAG, NORTH, 100));
    }
    @Test
    void objectsOncePendingExitDoorAndLastTurn() {
        var l = change(level("SXTKD", "#...."), "required",
                JsonParser.parseString("{\"EXIT\":1,\"TREASURE\":1,\"DOOR\":1}"));
        l = change(l, "moves", new JsonPrimitive(7));
        var g = new AdventureEngine(l);
        assertFalse(g.act(MOVE, SOUTH, 0));
        for (var d : List.of(EAST, EAST, EAST, EAST, WEST, WEST, WEST))
            assertTrue(g.act(MOVE, d, 0));
        assertEquals(0, g.mission().held());
        assertEquals(1, g.result().treasures());
        assertEquals(State.WON, g.state());
        assertTrue(g.archive().turns().get(0).effects().stream()
                .anyMatch(e -> e.event() == AdventureEngine.Event.EXIT_PENDING));
    }
    @Test
    void limitsFogAndSnapshotCorruption() {
        var l = change(level("S...X"), "radius", new JsonPrimitive(1));
        l = change(l, "seconds", new JsonPrimitive(2));
        var g = new AdventureEngine(l);
        assertFalse(g.observe(4).visible());
        for (var d : List.of(EAST, EAST))
            g.act(MOVE, d, 300);
        assertTrue(g.observe(0).explored());
        assertFalse(g.observe(0).visible());
        var restored = AdventureEngine.restore(g.archive());
        for (int i = 0; i < 5; i++)
            assertEquals(g.observe(i), restored.observe(i));
        assertTrue(restored.act(MOVE, EAST, 2000));
        assertEquals(State.LOST, restored.state());
        assertEquals(2, restored.moves());
        var broken = new AdventureEngine.Archive(1, l, List.of(), g.snapshot());
        assertThrows(IllegalArgumentException.class, () -> AdventureEngine.restore(broken));
        g = new AdventureEngine(change(l, "moves", new JsonPrimitive(1)));
        g.act(MOVE, EAST, 0);
        assertEquals(AdventureEngine.Event.LOST_MOVES, g.result().reason());
    }
    @ParameterizedTest
    @ValueSource(strings = {"SD KX", "SD.KX", "SKDDX", "S#X", "S*X", "***X", "SSX", "S..", "S?X"})
    void invalidMaps(String row) {
        assertEquals(INVALID, validate(level(row), false).verdict());
    }
    @Test
    void unreachableObjectiveAndOptionalAndLimits() {
        var l = level("SX#T");
        assertEquals(INVALID,
                validate(change(l, "required", JsonParser.parseString("{\"EXIT\":1,\"TREASURE\":1}")), false)
                        .verdict());
        assertEquals(INVALID,
                validate(change(l, "required", JsonParser.parseString("{\"EXIT\":1,\"KEY\":1}")), false)
                        .verdict());
        var r = validate(change(l, "optional", JsonParser.parseString("{\"TREASURE\":1}")), false);
        assertEquals(VALID, r.verdict());
        assertFalse(r.warnings().isEmpty());
        assertEquals(INVALID, validate(change(level("S..X"), "moves", new JsonPrimitive(2)), false).verdict());
        assertEquals(INCONCLUSIVE, LevelValidator.validate(l, false, 1, 1000, () -> false).verdict());
        assertEquals(INCONCLUSIVE, LevelValidator.validate(l, false, 100, 1000, () -> true).verdict());
        assertEquals(INCONCLUSIVE, LevelValidator.validate(l, false, 100, 0, () -> false).verdict());
    }
    @Test
    void observableCertificateAndAmbiguousChoice() {
        var shortLimit=change(level("S..X"),"moves",new JsonPrimitive(2));
        assertEquals(VALID,LevelValidator.validate(shortLimit,2,100,1000,()->false).verdict());
        assertEquals(INVALID,validate(shortLimit,false).verdict());
        var proved = validate(level("S..X"), true);
        assertEquals(VALID, proved.verdict());
        assertTrue(proved.inferred());
        var ambiguous = level("S.X", "*##");
        assertEquals(VALID, validate(ambiguous, false).verdict());
        assertEquals(INCONCLUSIVE, validate(ambiguous, true).verdict());
    }
    @Test
    void rejectsMissingCoordinatesWrongTypesAndUnknownSchema() {
        Gson gson = new Gson();
        var obj = gson.toJsonTree(level("SX")).getAsJsonObject();
        obj.remove("tiles");
        assertThrows(IllegalArgumentException.class, () -> AdventureLevel.decode(obj, gson));
        for (var field : List.of("cols", "format", "rows")) {
            var bad = gson.toJsonTree(level("SX")).getAsJsonObject();
            bad.addProperty(field, "1");
            assertThrows(IllegalArgumentException.class, () -> AdventureLevel.decode(bad, gson));
        }
    }
}
