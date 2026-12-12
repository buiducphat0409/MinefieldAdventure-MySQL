package com.minefield.view;

import com.minefield.Main;
import com.minefield.adventure.AdventureEngine;
import com.minefield.adventure.Campaign;
import com.minefield.audio.AudioManager.Effect;
import com.minefield.dao.ProgressionDao;
import com.minefield.engine.Board;
import com.minefield.engine.GameRun;
import com.minefield.engine.PlayerLevel;
import com.minefield.service.ProgressionService;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FeedbackTest {
    @Test void itemCodesSelectCatalogEntriesAndDistinctArtwork() throws Exception {
        String catalog;
        try (var stream=GameArt.class.getResourceAsStream("/database/mysql/V001__catalog.sql")) {
            assertNotNull(stream);
            catalog=new String(stream.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
        }
        var seen=new java.util.HashSet<String>();
        var fallback=pixels(GameArt.item("missing-item",20));
        assertTrue(GameArt.image("icons/symbols.png").isPresent());
        for (var item:AdventureEngine.Item.values()) {
            assertTrue(seen.add(item.code()));
            assertTrue(catalog.contains("('"+item.code()+"',"));
            assertSame(item,AdventureEngine.Item.byCode(item.code()).orElseThrow());
            assertFalse(java.util.Arrays.equals(fallback,pixels(GameArt.item(item.code(),20))));
        }
        assertEquals(6,seen.size());
    }

    private static int[] pixels(javax.swing.Icon icon) {
        var image=new java.awt.image.BufferedImage(20,20,java.awt.image.BufferedImage.TYPE_INT_ARGB);
        var graphics=image.createGraphics();
        try { icon.paintIcon(null,graphics,0,0); }
        finally { graphics.dispose(); }
        return image.getRGB(0,0,20,20,null,0,20);
    }

    @Test void cueMappingGroupsFloodFillAndUsesOnlyReportedAdventureEvents() {
        assertEquals(List.of(Effect.OPEN), GameplayAudio.board(GameRun.Command.CHORD,
                Board.State.PLAYING, Board.State.PLAYING, null));
        assertEquals(List.of(Effect.TIMEOUT), GameplayAudio.board(GameRun.Command.EXPIRE,
                Board.State.PLAYING, Board.State.LOST, null));
        assertEquals(List.of(Effect.UNFLAG), GameplayAudio.board(GameRun.Command.MARK,
                Board.State.READY, Board.State.READY, Board.Face.HIDDEN));
        var turn = new AdventureEngine.Turn(AdventureEngine.Action.USE_ITEM, null, 10, List.of(
                new AdventureEngine.Effect(AdventureEngine.Event.HEALED, 1, 1)), null);
        assertEquals(List.of(Effect.HEAL), GameplayAudio.adventure(turn));
        assertTrue(GameplayAudio.adventure(new AdventureEngine.Turn(AdventureEngine.Action.PAUSE, null, 10,
                List.of(new AdventureEngine.Effect(AdventureEngine.Event.PAUSED, 1, 0)))).isEmpty());
    }

    @Test void bannerUsesCommittedDeltaAndSuppressesUnchangedRecordsInBothLanguages() {
        var rule = new ProgressionDao.Rule(ProgressionDao.Metric.WINS, 1, "SKILL", "Win", "Thắng", "Win", 10, 5);
        var mission = new ProgressionDao.Mission("day.win", "Win", ProgressionDao.Period.DAY, rule,
                LocalDate.of(2026, 11, 26), 1, "COMPLETE");
        var unlock = new ProgressionDao.Achievement("win", "Win", "Win", "flag", rule, 1,
                "2026-11-26T00:00:00Z", false);
        var change = new ProgressionService.Change(10, 20, 1, PlayerLevel.from(300), List.of(unlock), List.of(mission));
        var best = new Campaign.Completion("episode", 30, null, 3, 1, false, true, true,
                1500L, 33, 1200, 30, null);
        var unchanged = new Campaign.Completion("episode", 30, null, 3, 0, false, false, false,
                1200L, 30, 1200, 30, null);

        for (var locale : List.of(Locale.ENGLISH, Locale.forLanguageTag("vi"))) {
            var words = Main.messages(locale);
            var message = RewardBanner.describe(words, change, List.of(), best, true);
            assertTrue(message.contains(words.getString("notice.record")));
            assertTrue(message.contains(words.getString("notice.claimed")));
            assertTrue(message.contains(words.getString("notice.chapter")));
            assertTrue(message.contains(words.getString("notice.campaign")));
            assertTrue(message.contains("+10 Gold"));
            assertTrue(message.contains("+20 XP"));
            assertTrue(RewardBanner.describe(words, null, List.of(), unchanged, false).isEmpty());
            assertTrue(RewardBanner.describe(words, null, List.of(), null, false).isEmpty());
        }
    }
}
