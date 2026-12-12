package com.minefield.view;

import com.minefield.adventure.Campaign.Completion;
import com.minefield.dao.ProgressionDao.Achievement;
import com.minefield.service.AccountService.Motion;
import com.minefield.service.ProgressionService.Change;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.Timer;

/** Dải thông báo riêng trên cửa sổ, nhận ảnh nghiệp vụ đã ghi. */
final class RewardBanner extends JLabel {
    private static final long serialVersionUID = 1;
    private final Timer expiry = new Timer(5_000, event -> clear());
    private final MotionEffects motion = new MotionEffects(this);

    RewardBanner() {
        super(" ");
        setBorder(BorderFactory.createEmptyBorder(1, 12, 1, 12));
        expiry.setRepeats(false);
    }

    void showNotice(String notice) {
        setText(notice);
        setToolTipText(notice);
        setIcon(GameArt.icon("star", 16));
        setForeground(GameStyle.gold());
        motion.play(java.util.Map.of(), MotionEffects.Cue.WIN);
        expiry.restart();
    }

    void mode(Motion value) { motion.mode(value); }

    void clear() {
        expiry.stop();
        motion.clear();
        setText(" ");
        setToolTipText(null);
        setIcon(null);
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        var copy = (Graphics2D) graphics.create();
        try {
            motion.outcome(copy, new Rectangle(0, 0, getWidth(), getHeight()), motion.now());
        } finally {
            copy.dispose();
        }
    }

    /** Chỉ định dạng delta đã trả về sau giao dịch. Một lần claim dùng cờ claimed. */
    static String describe(ResourceBundle words, Change change, List<Achievement> unlocked,
            Completion completion, boolean claimed) {
        var parts = new ArrayList<String>();
        int achievements = unlocked.size();
        if (change != null) {
            achievements += change.unlocked().size();
            if (change.level().level() > change.previousLevel())
                parts.add(text(words, "notice.level", change.level().level()));
            long missions = change.advanced().stream().filter(m -> m.state().equals("COMPLETE")).count();
            if (missions > 0) parts.add(text(words, "notice.mission", missions));
            if (claimed) parts.add(words.getString("notice.claimed"));
            if (change.gold() > 0) parts.add(text(words, "notice.gold", change.gold()));
            if (change.xp() > 0) parts.add(text(words, "notice.xp", change.xp()));
        }
        if (achievements > 0) parts.add(text(words, "notice.achievement", achievements));
        if (completion != null) {
            if (completion.chapterCompleted()) parts.add(words.getString("notice.chapter"));
            if (completion.campaignCompleted()) parts.add(words.getString("notice.campaign"));
            if (completion.previousMs() == null || completion.bestMs() < completion.previousMs()
                    || (completion.previousMoves() != null && completion.bestMoves() < completion.previousMoves()))
                parts.add(words.getString("notice.record"));
        }
        return String.join(" · ", parts);
    }

    private static String text(ResourceBundle words, String key, Number value) {
        return new MessageFormat(words.getString(key), words.getLocale()).format(new Object[]{value});
    }
}
