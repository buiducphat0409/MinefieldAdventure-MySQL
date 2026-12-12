package com.minefield.view;

import com.minefield.dao.ProgressionDao.Achievement;
import com.minefield.dao.ProgressionDao.Mission;
import com.minefield.dao.ProgressionDao.Metric;
import com.minefield.dao.ProgressionDao.Period;
import com.minefield.engine.PlayerLevel;
import com.minefield.engine.modes.Challenges;
import com.minefield.service.AccountService;
import com.minefield.service.ProgressionService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Component;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;

/** Card song ngữ dùng ảnh đọc từ Service. Mọi thao tác SQLite đi qua hàng đợi của GameFrame. */
final class ProgressionPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String[] GROUPS = {"SKILL", "CHALLENGE", "CAMPAIGN", "EXPLORATION", "ECONOMY", "GROWTH"};
    private final GameFrame frame;
    private final ProgressionService service;
    private final AccountService.Session session;
    private final ResourceBundle words;
    private final JTextField search = new JTextField(16);
    private final JComboBox<String> group;
    private final JComboBox<String> filter;
    private final JLabel message = new JLabel(" ");
    private final JProgressBar xpBar = new JProgressBar(0, 100);
    private final JButton claim, older, newer;
    private final JTabbedPane tabs = new JTabbedPane();
    private final List<Entries> pages;
    private final Timer refreshTimer;
    private ProgressionService.Overview current;
    private int page;
    private boolean hasNext, busy, open;

    ProgressionPanel(GameFrame frame, ProgressionService service, AccountService.Session session,
            ResourceBundle words, Runnable back) {
        super(new BorderLayout(8, 8));
        this.frame = frame;
        this.service = service;
        this.session = session;
        this.words = words;
        setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        group = new JComboBox<>();
        group.addItem(t("progress.all"));
        for (var code : GROUPS) group.addItem(t("progress.group." + code));
        filter = new JComboBox<>(new String[]{t("progress.all"), t("progress.unlocked"), t("progress.locked")});
        var filters = new JPanel(new FlowLayout(FlowLayout.LEADING));
        filters.add(new JLabel(t("progress.search"))); filters.add(search);
        filters.add(new JLabel(t("progress.group"))); filters.add(group);
        filters.add(new JLabel(t("progress.state"))); filters.add(filter);

        var achievements = new Entries("progress.name", "progress.condition", "progress.measure", "progress.reward",
                "progress.unlockedAt", "progress.state");
        var day = new Entries("progress.name", "progress.condition", "progress.measure", "progress.reward",
                "progress.until", "progress.state");
        var week = new Entries(day.columns);
        var history = new Entries(day.columns);
        var rewards = new Entries("progress.source", "shop.gold", "progress.xp", "progress.receivedAt");
        pages = List.of(achievements, day, week, history, rewards);
        var achievementTab = new JPanel(new BorderLayout());
        achievementTab.add(filters, BorderLayout.NORTH);
        achievementTab.add(achievements.scroll);
        tabs.addTab(t("progress.achievements"), achievementTab);
        tabs.addTab(t("progress.daily"), day.scroll);
        tabs.addTab(t("progress.weekly"), week.scroll);
        tabs.addTab(t("progress.missionHistory"), history.scroll);
        tabs.addTab(t("progress.rewardHistory"), rewards.scroll);
        add(tabs);

        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { renderAchievements(); }
            @Override public void removeUpdate(DocumentEvent e) { renderAchievements(); }
            @Override public void changedUpdate(DocumentEvent e) { renderAchievements(); }
        });
        group.addActionListener(e -> renderAchievements());
        filter.addActionListener(e -> renderAchievements());

        var actions = new JPanel(new FlowLayout(FlowLayout.LEADING));
        var home = new JButton(t("home"));
        home.addActionListener(e -> { stop(); back.run(); });
        claim = new JButton(t("progress.claim"));
        claim.addActionListener(e -> claim());
        older = new JButton(t("next"));
        older.addActionListener(e -> { page++; loadHistory(); });
        newer = new JButton(t("back"));
        newer.addActionListener(e -> { page--; loadHistory(); });
        actions.add(home); actions.add(claim); actions.add(newer); actions.add(older);
        var footer = new JPanel(new BorderLayout());
        footer.add(actions, BorderLayout.NORTH);
        footer.add(message);
        add(footer, BorderLayout.SOUTH);
        add(xpBar, BorderLayout.NORTH);
        for (var entries : pages) entries.table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        tabs.addChangeListener(e -> { page = 0; loadHistory(); });
        refreshTimer = new Timer(15_000, e -> {
            if (!busy && current != null && !LocalDate.now(Challenges.ZONE).equals(current.today())) refresh();
        });
    }

    void start() {
        open = true;
        refresh();
        refreshTimer.start();
    }

    void stop() {
        open = false;
        refreshTimer.stop();
    }

    private void refresh() {
        request(() -> service.overview(session), overview -> {
            current = overview;
            fillXp(xpBar, overview.level(), words);
            renderAchievements();
            for (var period : Period.values()) pages.get(period.ordinal() + 1).fill(overview.missions().stream()
                    .filter(m -> m.period() == period).map(this::missionRow).toList());
            loadHistory();
        });
    }

    private void loadHistory() {
        if (busy) return;
        int tab = tabs.getSelectedIndex();
        int wantedPage = page;
        if (tab == 3) {
            request(() -> service.missionHistory(session, wantedPage), result -> {
                if (tabs.getSelectedIndex() != tab || page != wantedPage) { loadHistory(); return; }
                hasNext = result.next();
                pages.get(tab).fill(result.rows().stream().map(this::missionRow).toList());
            });
        } else if (tab == 4) {
            request(() -> service.rewardHistory(session, wantedPage), result -> {
                if (tabs.getSelectedIndex() != tab || page != wantedPage) { loadHistory(); return; }
                hasNext = result.next();
                pages.get(tab).fill(result.rows().stream().map(reward -> {
                    String event = reward.event();
                    int separator = event.indexOf(':');
                    String kind = separator < 0 ? event : event.substring(0, separator);
                    String key = "progress.source." + kind;
                    String source = words.containsKey(key) ? t(key) : kind;
                    if (kind.equals("achievement") && current != null) {
                        source = current.achievements().stream()
                                .filter(a -> event.equals("achievement:" + a.code()))
                                .map(a -> name(words, a)).findFirst().orElse(source);
                    } else if (kind.equals("mission")) {
                        source += " · " + event.substring(separator + 1).replace(":", " · ");
                    }
                    return new Row(new Object[]{source, reward.gold(), reward.xp(), DisplayFormat.timestamp(reward.timestamp())}, null);
                }).toList());
            });
        }
        updateButtons();
    }

    private Row missionRow(Mission mission) {
        var rule = mission.rule();
        LocalDate end = ProgressionService.periodEnd(mission.start(), mission.period());
        Callable<ProgressionService.Change> collect = mission.state().equals("COMPLETE")
                ? () -> service.claimMission(session, mission.code(), mission.start()) : null;
        var deadline = new Deadline(mission.start(), end);
        String goal=ProgressionService.DAILY_COMPLETION_MISSION.equals(mission.code()) && rule.metric()==Metric.DAILY
                ?t("daily.missionGoal"):isEnglish(words)?rule.descriptionEn():rule.description();
        return new Row(new Object[]{name(words, mission), goal,
                new Meter(mission.progress(), rule.target()), reward(rule.gold(), rule.xp()),
                deadline, t("progress.state." + mission.state())}, collect,
                mission.period() == Period.DAY ? "calendar" : "mission", t("progress." + (mission.period() == Period.DAY ? "daily" : "weekly")));
    }

    private void renderAchievements() {
        if (current == null) return;
        String term = search.getText().strip().toLowerCase(Locale.ROOT);
        int chosenGroup = group.getSelectedIndex(), state = filter.getSelectedIndex();
        pages.get(0).fill(current.achievements().stream()
                .filter(a -> chosenGroup == 0 || GROUPS[chosenGroup - 1].equals(a.rule().group()))
                .filter(a -> state == 0 || (state == 1) == (a.unlockedAt() != null))
                .filter(a -> (name(words, a) + " " + description(a)).toLowerCase(Locale.ROOT).contains(term))
                .map(a -> {
                    var rule = a.rule();
                    String status = a.claimed() ? "CLAIMED" : a.unlockedAt() == null ? "LOCKED" : "COMPLETE";
                    Callable<ProgressionService.Change> collect = status.equals("COMPLETE")
                            ? () -> service.claimAchievement(session, a.code()) : null;
                    return new Row(new Object[]{name(words, a), description(a),
                            new Meter(a.progress(), rule.target()), reward(rule.gold(), rule.xp()),
                            DisplayFormat.timestamp(a.unlockedAt()),
                            t("progress.state." + status)}, collect, badge(a), t("progress.group." + rule.group()));
                }).toList());
        updateButtons();
    }

    private String description(Achievement a) {
        return isEnglish(words) ? a.rule().descriptionEn() : a.description();
    }

    private static String badge(Achievement achievement) {
        return switch (achievement.rule().metric()) {
            case WINS, CLASSIC, EXPERT, STREAK -> "flag";
            case NO_GUESS -> "logic";
            case TIME_ATTACK, SPEED -> "clock";
            case DAILY, DAILY_STREAK -> "calendar";
            case ADVENTURE, CHAPTERS, STAGES -> "compass";
            case STARS, PERFECT -> "star";
            case TREASURES -> "chest";
            case ONE_HP, UNDAMAGED -> "shield";
            case PURCHASES, GOLD -> "coin";
            case OWNED, USES, EQUIPPED -> "ranger";
            case MISSIONS -> "mission";
            case LEVEL -> "rank";
        };
    }

    private String reward(long gold, long xp) {
        return MessageFormat.format(t("progress.amounts"), gold, xp);
    }

    private void claim() {
        var row = selected();
        if (row == null || row.claim() == null || busy) return;
        request(row.claim(), change -> {
            frame.announce(change, List.of(), null, true);
            message.setText(changeSummary(words, change));
            refresh();
        });
    }

    private Row selected() {
        if (tabs.getSelectedIndex() < 0) return null;
        return pages.get(tabs.getSelectedIndex()).selected();
    }

    private void updateButtons() {
        var row = selected();
        claim.setEnabled(!busy && row != null && row.claim() != null);
        boolean history = tabs.getSelectedIndex() >= 3;
        older.setVisible(history); newer.setVisible(history);
        older.setEnabled(!busy && hasNext); newer.setEnabled(!busy && page > 0);
    }

    private <T> void request(Callable<T> work, Consumer<T> done) {
        busy = true;
        updateButtons();
        frame.task(work, result -> {
            if (!open) return;
            busy = false;
            done.accept(result);
            updateButtons();
        }, error -> {
            if (!open) return;
            busy = false;
            message.setText(error instanceof AccountService.Rejected denied ? t(denied.getMessage()) : AccountService.CommitUnknown.message(error,words,"dbError"));
            updateButtons();
            if (error instanceof AccountService.Rejected denied && denied.getMessage().equals("progress.unavailable"))
                refresh();
        });
    }

    private String t(String code) { return words.getString(code); }

    static void fillXp(JProgressBar bar, PlayerLevel level, ResourceBundle words) {
        bar.setValue(level.percent());
        bar.setToolTipText(words.getString("progress.xp") + " " + level.xp());
        bar.setStringPainted(true);
        bar.setString(level.required() == 0
                ? MessageFormat.format(words.getString("progress.max"), level.xp())
                : MessageFormat.format(words.getString("progress.bar"), level.earned(), level.required(), level.percent()));
    }

    static String title(ResourceBundle words, PlayerLevel level) {
        return words.getString("level") + " " + level.level() + " · " + words.getString(level.titleKey());
    }

    static String overviewSummary(ResourceBundle words, ProgressionService.Overview data) {
        return MessageFormat.format(words.getString("progress.overview"), data.stages(), data.stars(),
                data.achievements().stream().filter(a -> a.unlockedAt() != null).count(), data.achievements().size(),
                data.missions().stream().filter(m -> !m.state().equals("OPEN")).count(), data.missions().size());
    }

    static String recent(ResourceBundle words, ProgressionService.Overview data) {
        return data.achievements().stream().filter(a -> a.unlockedAt() != null)
                .sorted(Comparator.comparing(Achievement::unlockedAt).reversed()).limit(3)
                .map(a -> name(words, a)).reduce((a, b) -> a + ", " + b).orElse("");
    }

    static String changeSummary(ResourceBundle words, ProgressionService.Change receipt) {
        String result = MessageFormat.format(words.getString("progress.amounts"), receipt.gold(), receipt.xp())
                + " · " + title(words, receipt.level());
        if (receipt.level().level() > receipt.previousLevel())
            result += " · " + words.getString("progress.levelUp");
        result += achievementNotice(words, receipt.unlocked());
        if (!receipt.advanced().isEmpty())
            result += " · " + words.getString("progress.advanced") + " "
                    + String.join(", ", receipt.advanced().stream()
                            .map(m -> name(words, m) + " " + m.progress() + "/" + m.rule().target()).toList());
        return result;
    }

    static String achievementNotice(ResourceBundle words, List<Achievement> unlocked) {
        if (unlocked.isEmpty()) return "";
        return " · " + words.getString("progress.unlocked") + " "
                + String.join(", ", unlocked.stream().map(a -> name(words, a)).toList());
    }

    static String name(ResourceBundle words, Mission m) { return isEnglish(words) ? m.rule().nameEn() : m.name(); }
    private static String name(ResourceBundle words, Achievement a) {
        return isEnglish(words) ? a.rule().nameEn() : a.name();
    }
    private static boolean isEnglish(ResourceBundle words) { return "en".equals(words.getLocale().getLanguage()); }

    private record Row(Object[] values, Callable<ProgressionService.Change> claim, String badge, String group) {
        Row(Object[] values, Callable<ProgressionService.Change> claim) { this(values, claim, null, null); }
    }
    private record Meter(long value, int target) {}
    private record Deadline(LocalDate start, LocalDate end) {
        @Override public String toString() { return DisplayFormat.date(end) + " 00:00:00"; }
        String range() { return DisplayFormat.date(start) + " 00:00:00 → " + this + " (UTC+7)"; }
    }

    private final class Entries {
        private final String[] columns;
        private final JTable table = new JTable() {
            private static final long serialVersionUID = 1L;
            @Override public String getToolTipText(java.awt.event.MouseEvent event) {
                int row = rowAtPoint(event.getPoint()), col = columnAtPoint(event.getPoint());
                if (row < 0 || col < 0) return null;
                Object value = getValueAt(row, col);
                if (col == 0 && rows.get(row).group() != null) return value + " · " + rows.get(row).group();
                if (value instanceof Deadline deadline) return deadline.range();
                return value instanceof Meter m ? m.value() + "/" + m.target() : String.valueOf(value);
            }
        };
        private final JScrollPane scroll = new JScrollPane(table);
        private List<Row> rows = List.of();

        Entries(String... columns) {
            this.columns = columns;
            table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            table.setRowHeight(32);
            fill(List.of());
        }
        void fill(List<Row> values) {
            table.clearSelection();
            rows = values;
            table.setModel(new DefaultTableModel(rows.stream().map(Row::values).toArray(Object[][]::new),
                    Arrays.stream(columns).map(ProgressionPanel.this::t).toArray(String[]::new)) {
                private static final long serialVersionUID = 1L;
                @Override public boolean isCellEditable(int row, int column) { return false; }
            });
            if (columns.length == 6) {
                table.getColumnModel().getColumn(0).setPreferredWidth(180);
                table.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
                    private static final long serialVersionUID = 1L;
                    @Override
                    public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                            boolean focused, int row, int column) {
                        super.getTableCellRendererComponent(table, value, selected, focused, row, column);
                        String badge = rows.get(row).badge();
                        setIcon(badge == null ? null : GameArt.icon(badge, 23));
                        setIconTextGap(GameStyle.SMALL);
                        return this;
                    }
                });
                table.getColumnModel().getColumn(1).setPreferredWidth(270);
                table.getColumnModel().getColumn(2).setCellRenderer(new ProgressRenderer());
                table.getColumnModel().getColumn(3).setPreferredWidth(100);
                table.getColumnModel().getColumn(4).setPreferredWidth(135);
                table.getColumnModel().getColumn(5).setPreferredWidth(140);
            }
        }
        Row selected() {
            int index = table.getSelectedRow();
            return index >= 0 && index < rows.size() ? rows.get(index) : null;
        }
    }

    private static final class ProgressRenderer extends JProgressBar implements TableCellRenderer {
        private static final long serialVersionUID = 1L;
        @Override public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            var meter = (Meter) value;
            setMaximum(meter.target());
            setValue((int) meter.value());
            setString(meter.value() + "/" + meter.target());
            setStringPainted(true);
            setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            return this;
        }
    }
}
