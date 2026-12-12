package com.minefield.view;

import com.google.gson.GsonBuilder;
import com.minefield.adventure.AdventureLevel;
import com.minefield.adventure.AdventureLevel.Goal;
import com.minefield.service.AccountService;
import com.minefield.service.AdventureAdminService;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.MessageFormat;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import javax.swing.*;

/** Chỉnh Tile Map và tạo cấu hình Adventure dùng chung với bộ đọc của Service. */
final class AdventureLevelEditor extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int MAX_SIDE = 60;
    private static final String TILES = ".#*STKDX";
    private final ResourceBundle words;
    private final AdventureLevel original;
    private final boolean creating;
    private final JTabbedPane tabs = new JTabbedPane();
    private final JTextField id = new JTextField(20);
    private final JTextField vi = new JTextField(20);
    private final JTextField en = new JTextField(20);
    private final JTextField author = new JTextField(20);
    private final JTextField reward = new JTextField(20);
    private final JSpinner world = number(1, 1, 5);
    private final JSpinner rows = number(1, 1, MAX_SIDE);
    private final JSpinner cols = number(1, 1, MAX_SIDE);
    private final JSpinner hp = number(3, 1, 100);
    private final JSpinner damage = number(1, 1, 100);
    private final JSpinner moves = number(0, 0, Integer.MAX_VALUE);
    private final JSpinner seconds = number(0, 0, Integer.MAX_VALUE);
    private final JSpinner radius = number(0, 0, 120);
    private final JSpinner treasure = number(0, 0, Integer.MAX_VALUE);
    private final List<Map<Goal, JSpinner>> goals = List.of(new EnumMap<>(Goal.class),
            new EnumMap<>(Goal.class), new EnumMap<>(Goal.class));
    private final JCheckBox noGuess = new JCheckBox("No Guess");
    private final JLabel feedback = new JLabel(" ");
    private final TileMap map = new TileMap();
    private final JComboBox<String> brush = new JComboBox<>();

    AdventureLevelEditor(AdventureLevel level, boolean creating, boolean requireNoGuess, ResourceBundle words) {
        super(new BorderLayout(GameStyle.SMALL, GameStyle.SMALL));
        this.words = words;
        this.original = level;
        this.creating = creating;
        id.setToolTipText(t("admin.level.idFormat"));
        var names = new JPanel(new GridLayout(0, 4, GameStyle.SMALL, GameStyle.SMALL));
        field(names, "admin.nameVi", vi);
        field(names, "admin.nameEn", en);
        field(names, "admin.id", id);
        field(names, "admin.level.author", author);
        add(names, BorderLayout.NORTH);
        tabs.addTab(t("admin.level.map"), mapForm());
        tabs.addTab(t("admin.level.settings"), settingsForm());
        tabs.addTab(t("admin.level.goals"), goalsForm());
        add(tabs);
        add(feedback, BorderLayout.SOUTH);
        noGuess.setSelected(requireNoGuess);
        load(level);
        map.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event)
                        && map.paintTile(event.getY() / TileMap.TILE, event.getX() / TileMap.TILE,
                            TILES.charAt(brush.getSelectedIndex()))) {
                    message(" ");
                }
            }
        });
        rows.addChangeListener(e -> map.resizeMap(value(rows), value(cols), value(world)));
        cols.addChangeListener(e -> map.resizeMap(value(rows), value(cols), value(world)));
        world.addChangeListener(e -> map.resizeMap(value(rows), value(cols), value(world)));
    }

    private JPanel mapForm() {
        var panel = new JPanel(new BorderLayout(GameStyle.SMALL, GameStyle.SMALL));
        var tools = new JPanel(new FlowLayout(FlowLayout.LEADING));
        field(tools, "admin.level.rows", rows);
        field(tools, "admin.level.columns", cols);
        String[] keys = {"ground", "wall", "mine", "start", "treasure", "key", "door", "exit"};
        for (int i = 0; i < keys.length; i++) {
            brush.addItem(TILES.charAt(i) + " · " + t("admin.level.tile." + keys[i]));
        }
        field(tools, "admin.level.brush", brush);
        panel.add(tools, BorderLayout.NORTH);
        panel.add(GameStyle.pageScroll(map));
        panel.add(new JLabel(t("admin.level.paintHelp")), BorderLayout.SOUTH);
        map.getAccessibleContext().setAccessibleName(t("admin.level.map"));
        return panel;
    }

    private JScrollPane settingsForm() {
        var fields = new JPanel(new GridLayout(0, 4, GameStyle.SMALL, GameStyle.SMALL));
        field(fields, "admin.chapter", world);
        field(fields, "admin.level.version", new JLabel(Integer.toString(original.version())));
        field(fields, "admin.level.hp", hp); field(fields, "admin.level.damage", damage);
        field(fields, "admin.level.movesLimit", moves); field(fields, "admin.level.secondsLimit", seconds);
        field(fields, "admin.level.radius", radius); field(fields, "admin.level.treasureValue", treasure);
        field(fields, "progress.reward", reward);
        moves.setToolTipText(t("admin.level.noLimit"));
        seconds.setToolTipText(t("admin.level.noLimit"));
        id.setEditable(creating);
        world.setEnabled(creating);
        treasure.setEnabled(creating);
        reward.setEditable(creating);
        var panel = new JPanel(new BorderLayout(GameStyle.SMALL, GameStyle.SMALL));
        panel.add(fields, BorderLayout.NORTH);
        var options = new JPanel(new FlowLayout(FlowLayout.LEADING));
        options.add(noGuess);
        var json = new JButton(t("admin.level.advancedJson"));
        json.addActionListener(e -> editJson());
        options.add(json);
        if (!creating) options.add(new JLabel(t("admin.level.fixedFields")));
        panel.add(options, BorderLayout.CENTER);
        return GameStyle.pageScroll(panel);
    }

    private JPanel goalsForm() {
        var fields = new JPanel(new GridLayout(0, 4, GameStyle.SMALL, GameStyle.SMALL));
        for (String name : List.of("admin.level.goals", "admin.level.required", "admin.level.optional", "admin.level.stars")) {
            fields.add(new JLabel(t(name)));
        }
        for (Goal goal : Goal.values()) {
            String label = t("admin.level.goal." + goal.name());
            fields.add(new JLabel(label));
            for (var group : goals) {
                boolean exitRequired = group == goals.get(0) && goal == Goal.EXIT;
                var input = exitRequired ? number(1, 1, 1) : number(0, 0, Integer.MAX_VALUE);
                input.setEnabled(!exitRequired);
                input.getAccessibleContext().setAccessibleName(label);
                fields.add(input);
                group.put(goal, input);
            }
        }
        var panel = new JPanel(new BorderLayout(GameStyle.SMALL, GameStyle.SMALL));
        panel.add(GameStyle.pageScroll(fields));
        panel.add(new JLabel(t("admin.level.goalsHelp")), BorderLayout.SOUTH);
        return panel;
    }

    private void load(AdventureLevel level) {
        id.setText(level.id());
        vi.setText(level.nameVi());
        en.setText(level.nameEn());
        author.setText(level.author());
        reward.setText(level.reward());
        world.setValue(level.world());
        rows.setValue(level.rows());
        cols.setValue(level.cols());
        hp.setValue(level.hp());
        damage.setValue(level.damage());
        moves.setValue(level.moves());
        seconds.setValue(level.seconds());
        radius.setValue(level.radius());
        treasure.setValue(level.treasureValue());
        List<Map<Goal, Integer>> values = List.of(level.required(), level.optional(), level.stars());
        for (int i = 0; i < goals.size(); i++) {
            var targets = values.get(i);
            goals.get(i).forEach((goal, input) -> input.setValue(targets.getOrDefault(goal, 0)));
        }
        map.load(level);
    }

    boolean noGuess() { return noGuess.isSelected(); }

    void message(String text) { feedback.setText(text); }

    String payload() { return new GsonBuilder().setPrettyPrinting().create().toJson(level()); }

    private void editJson() {
        String current;
        try { current = payload(); }
        catch (IllegalArgumentException invalid) { message(invalid.getMessage()); return; }
        var json = new JTextArea(current, 18, 45);
        json.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        json.setCaretPosition(0);
        var error = new JLabel(" ");
        var panel = new JPanel(new BorderLayout(GameStyle.SMALL, GameStyle.SMALL));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(new JScrollPane(json));
        var buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING));
        var apply = new JButton(t("admin.level.applyJson"));
        var cancel = new JButton(t("admin.level.cancelEdit"));
        buttons.add(apply);
        buttons.add(cancel);
        var footer = new JPanel(new BorderLayout());
        footer.add(error);
        footer.add(buttons, BorderLayout.SOUTH);
        panel.add(footer, BorderLayout.SOUTH);
        var dialog = new JDialog(SwingUtilities.getWindowAncestor(this), t("admin.level.advancedJson"),
                Dialog.ModalityType.DOCUMENT_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        cancel.addActionListener(e -> dialog.dispose());
        apply.addActionListener(e -> {
            try {
                var level = AdventureAdminService.parse(json.getText());
                if (level.version() != original.version() || !creating && (level.world() != original.world()
                        || level.treasureValue() != original.treasureValue() || !level.reward().equals(original.reward())
                        || !level.id().equals(original.id()))) {
                    error.setText(t("admin.level.fixedFields"));
                } else {
                    load(level);
                    message(" ");
                    dialog.dispose();
                }
            } catch (AccountService.Rejected invalid) { error.setText(t(invalid.getMessage())); }
        });
        dialog.setContentPane(panel);
        dialog.getRootPane().setDefaultButton(apply);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private AdventureLevel level() {
        String key = id.getText().strip();
        if (!key.matches("[a-z0-9-]{1,64}")) throw invalid(1, "admin.level.idFormat");
        if (!validLabel(vi) || !validLabel(en) || !validLabel(author) || reward.getText().isBlank()) {
            throw invalid(1, "admin.level.namesRequired");
        }
        int width = read(cols, 0, "admin.level.columns");
        int height = read(rows, 0, "admin.level.rows");
        int chapter = read(world, 1, "admin.chapter");
        map.resizeMap(height, width, chapter);
        var level = new AdventureLevel(original.format(), key, chapter, original.version(), vi.getText().strip(),
                en.getText().strip(), height, width, map.lines(), read(hp, 1, "admin.level.hp"),
                read(damage, 1, "admin.level.damage"), read(moves, 1, "admin.level.movesLimit"),
                read(seconds, 1, "admin.level.secondsLimit"), read(radius, 1, "admin.level.radius"),
                readGoals(0), readGoals(1), readGoals(2), read(treasure, 1, "admin.level.treasureValue"),
                creating ? reward.getText().strip() : original.reward(), author.getText().strip());
        if (level.count('S') != 1 || level.count('X') != 1) throw invalid(0, "admin.level.markers");
        if (level.count('T') + level.count('K') + level.count('D') > 63) throw invalid(0, "admin.level.objects");
        for (var targets : List.of(level.required(), level.optional(), level.stars())) {
            for (var target : targets.entrySet()) {
                int max = level.goalLimit(target.getKey());
                if (target.getValue() > max) throw invalid(2, "admin.level.goalLimit",
                        t("admin.level.goal." + target.getKey().name()), max);
            }
        }
        level.check();
        return level;
    }

    private Map<Goal, Integer> readGoals(int group) {
        var values = new EnumMap<Goal, Integer>(Goal.class);
        goals.get(group).forEach((goal, input) -> {
            int target = read(input, 2, "admin.level.goal." + goal.name());
            if (target > 0) values.put(goal, target);
        });
        return values;
    }

    private int read(JSpinner input, int tab, String label) {
        try { input.commitEdit(); }
        catch (ParseException invalid) {
            var model = (SpinnerNumberModel) input.getModel();
            throw invalid(tab, "admin.level.number", t(label), model.getMinimum(), model.getMaximum());
        }
        return value(input);
    }

    private IllegalArgumentException invalid(int tab, String key, Object... args) {
        tabs.setSelectedIndex(tab);
        return new IllegalArgumentException(new MessageFormat(t(key), words.getLocale()).format(args));
    }

    private static boolean validLabel(JTextField field) {
        String value = field.getText().strip();
        return !value.isEmpty() && value.length() <= 120 && value.chars().noneMatch(Character::isISOControl);
    }

    private static int value(JSpinner field) { return (Integer) field.getValue(); }
    private static JSpinner number(int value, int min, int max) {
        return new JSpinner(new SpinnerNumberModel(value, min, max, 1));
    }
    private String t(String key) { return words.getString(key); }
    private void field(JPanel panel, String label, JComponent input) {
        var text = new JLabel(t(label));
        text.setLabelFor(input);
        panel.add(text);
        panel.add(input);
    }

    /** Lưới dùng chung khi xem trước và khi vẽ. Kích thước tối đa đã cố định trong cấu hình. */
    static final class TileMap extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final int TILE = 32;
        private final char[][] cells = new char[MAX_SIDE][MAX_SIDE];
        private int rows;
        private int cols;
        private int world;

        void load(AdventureLevel level) {
            for (char[] row : cells) Arrays.fill(row, '.');
            for (int i = 0; i < level.rows(); i++) level.tiles().get(i).getChars(0, level.cols(), cells[i], 0);
            resizeMap(level.rows(), level.cols(), level.world());
        }

        void resizeMap(int rows, int cols, int world) {
            this.rows = rows;
            this.cols = cols;
            this.world = world;
            setPreferredSize(new Dimension(cols * TILE, rows * TILE));
            revalidate();
            repaint();
        }

        boolean paintTile(int row, int col, char tile) {
            if (row < 0 || row >= rows || col < 0 || col >= cols) return false;
            if (tile == 'S' || tile == 'X') {
                for (char[] line : cells) {
                    for (int c = 0; c < line.length; c++) if (line[c] == tile) line[c] = '.';
                }
            }
            cells[row][col] = tile;
            repaint();
            return true;
        }

        List<String> lines() {
            var lines = new ArrayList<String>(rows);
            for (int r = 0; r < rows; r++) lines.add(new String(cells[r], 0, cols));
            return lines;
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            var g = (Graphics2D) graphics.create();
            try {
                for (int row = 0; row < rows; row++) {
                    for (int col = 0; col < cols; col++) {
                        int x = col * TILE, y = row * TILE;
                        if (!g.hitClip(x, y, TILE, TILE)) continue;
                        char tile = cells[row][col];
                        GameArt.terrain(g, world, tile == '#' ? 5 : (row + col) & 3, x, y, TILE - 1, Color.GRAY);
                        String icon = switch (tile) {
                            case '*' -> "mine";
                            case 'K' -> "key";
                            case 'D' -> "door";
                            case 'T' -> "chest";
                            case 'X' -> "exit";
                            default -> null;
                        };
                        if (tile == 'S') GameArt.player(g, false, AdventureLevel.Direction.SOUTH, x + 4, y + 4, 24);
                        if (icon != null) GameArt.symbol(g, icon, x + 4, y + 4, 24);
                    }
                }
            } finally { g.dispose(); }
        }
    }
}
