package com.minefield.view;

import com.minefield.audio.AudioManager;
import com.minefield.audio.AudioManager.Effect;
import com.minefield.audio.AudioManager.Scene;
import com.minefield.audio.AudioSettings;
import com.minefield.dao.ProgressionDao.Achievement;

import com.minefield.controller.GameController;
import com.minefield.adventure.*;
import com.minefield.dao.GameDao;
import com.minefield.engine.Board;
import com.minefield.engine.BoardConfig;
import com.minefield.engine.GameMode;
import com.minefield.engine.GameRun;
import com.minefield.engine.modes.Challenges;
import com.minefield.model.ControlSettings;
import java.time.Clock;
import java.time.LocalDate;
import com.minefield.service.GameService;
import com.minefield.service.ProgressionService;
import com.minefield.service.ShopService;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import com.minefield.service.AccountService;
import com.minefield.service.AccountService.Motion;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.event.HierarchyEvent;
import java.text.MessageFormat;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.concurrent.ThreadLocalRandom;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Cửa sổ duy nhất. Card thiết lập tạo bàn khách, card chơi giải phóng timer khi
 * rời ván.
 */
public final class GameFrame extends JFrame {
    private static final long serialVersionUID = 1L;
    private final Map<String, BoardConfig> presets;
    private ResourceBundle words;
    private JPanel homeCard;
    private ControlSettings controls=ControlSettings.DEFAULT;
    private ControlSettings persistedControls=ControlSettings.DEFAULT;

    ControlSettings controls() { return controls; }
    private final AccountPanel account;
    private final JLabel identity = new JLabel();
    private final AudioManager audio = new AudioManager();
    private final RewardBanner banner = new RewardBanner();
    private AudioSettings sound = AudioSettings.DEFAULT;
    private String visibleCard = "account";
    private long navigationRequest;
    private Board.State previousSoundState;
    private Runnable terminalFeedback;
    private boolean timeWarningPlayed;
    private final CardLayout layout = new CardLayout() {
        private static final long serialVersionUID = 1;
        @Override public void show(Container parent, String name) {
            super.show(parent, name);
            if (visibleCard.equals(name)) return;
            visibleCard = name;
            navigationRequest++;
            banner.clear();
            audio.scene(soundScene(name));
            if (name.equals("home") || name.equals("account") || name.equals("campaign")) audio.play(Effect.UI);
        }
    };
    private final JPanel cards = new JPanel(layout);
    private final JComboBox<String> mode;
    private final JComboBox<String> difficulty;
    private final JSpinner rows = new JSpinner(new SpinnerNumberModel(9, 2, 60, 1));
    private final JSpinner cols = new JSpinner(new SpinnerNumberModel(9, 2, 60, 1));
    private final JSpinner mines = new JSpinner(new SpinnerNumberModel(10, 1, 3599, 1));
    private final JTextField seed = new JTextField(15);
    private final JCheckBox safe;
    private final JCheckBox questions;
    private final CardLayout options = new CardLayout();
    private final JPanel setup = new JPanel(options) {
        private static final long serialVersionUID = 1L;
        @Override public Dimension getPreferredSize() {
            for (Component child : getComponents()) if (child.isVisible()) return child.getPreferredSize();
            return super.getPreferredSize();
        }
        @Override public Dimension getMinimumSize() { return getPreferredSize(); }
        @Override public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    };
    private final JLabel status = new JLabel();
    private final JButton pause = new JButton();
    private final Timer timer = new Timer(250, e -> refresh());
    private GameController controller;
    private BoardCanvas canvas;
    private JPanel game;
    private final GameService games;
    private final AccountService accounts;
    private AnalyticsPanel analytics;
    private AdminPanel adminPanel;
    private final JButton statisticsButton,leaderboardButton;
    private GameService.Writer writer;
    private LibraryPanel library;
    private AdventurePanel adventure;
    private SwingWorker<LevelValidator.Report,Void> validator;
    private final GameStorage storage = new GameStorage();
    private final JButton saves, history, storefront, inventory, homeResume;
    private GameDao.Entry lastSave;
    private final JLabel homeGold = new JLabel(" ");
    private final JLabel homeLevel = new JLabel(" "), homeSummary = new JLabel(" "), homeRecent = new JLabel(" ");
    private final JLabel homeMission = new JLabel(" ");
    private final JProgressBar homeXp = new JProgressBar(0, 100);
    private final JButton progressionButton;
    private final ProgressionService progression;
    private ProgressionPanel progressionPanel;
    private AccountService.Session homeOwner;
    private LocalDate homeDate;
    private final Timer homeWatch = new Timer(15_000, e -> {
        if (!LocalDate.now(Challenges.ZONE).equals(homeDate)) refreshHome(false);
    });
    private final ShopService shop;
    private ShopPanel shopCard;
    private boolean rangerOutfit, duskTheme;
    private Motion motion = Motion.FULL;
    private JButton undo, redo;
    private final JLabel notice = new JLabel(" ");
    private final JLabel resultLine = new JLabel();
    private final JProgressBar resultXp = new JProgressBar(0, 100);
    private final JTextArea resultNotice = progressionNotice();
    private boolean closing;
    private boolean leavingGame;
    private boolean closeAfterSave;
    private SolverPanel solver;
    private final JLabel lesson = new JLabel(" "), startInfo = new JLabel(" ");
    private final JSpinner startRow = new JSpinner(new SpinnerNumberModel(1, 1, 60, 1));
    private final JSpinner startCol = new JSpinner(new SpinnerNumberModel(1, 1, 60, 1));
    private JPanel opening;
    private final JComboBox<String> trainingType = new JComboBox<>();
    private JPanel trainingOptions;
    private JPanel generating;
    private SwingWorker<BoardConfig, Integer> generator;
    private final Clock dailyClock = Clock.system(Challenges.ZONE);

    <T> void task(Callable<T> operation, Consumer<T> done) {
        task(operation, done, this::storageFailure);
    }

    void storageFailure(Exception ex) {
        if (!gameInputAllowed()) return;
        setEnabled(true);
        JOptionPane.showMessageDialog(this,AccountService.CommitUnknown.message(ex,words,"gameError"),getTitle(),JOptionPane.ERROR_MESSAGE);
    }

    void exitSaveFailure(Exception ex) {
        closing=false;
        leavingGame=false;
        closeAfterSave=false;
        if (adventure != null) adventure.resumeClock();
        if (controller != null && game != null && game.isShowing()) refresh();
        storageFailure(ex);
    }

    <T> void task(Callable<T> operation, Consumer<T> done, Consumer<Exception> failed) {
        task(operation, done, failed, () -> true);
    }

    private <T> void task(Callable<T> operation, Consumer<T> done, Consumer<Exception> failed, BooleanSupplier current) {
        storage.submit(operation, storageCallback(done,failed,current));
    }

    private <T> BiConsumer<T,Exception> storageCallback(Consumer<T> done, Consumer<Exception> failed, BooleanSupplier current) {
        var requestedBy=account.session();
        return (result, ex) -> {
            if (ex != null && !(ex instanceof AccountService.Rejected))
                java.util.logging.Logger.getLogger(GameFrame.class.getName()).log(java.util.logging.Level.WARNING,
                        "Game storage", ex);
            if (!isDisplayable() || requestedBy!=account.session() || !current.getAsBoolean()) return;
            if (ex == null) done.accept(result);
            else if (requestedBy!=null && ex instanceof AccountService.Rejected denied
                    && denied.getMessage().equals("err.session")) expireAccount();
            else failed.accept(ex);
        };
    }

    <T> void autosave(Object writer, Supplier<Callable<T>> capture, Consumer<T> done, BooleanSupplier current) {
        storage.autosave(writer, capture, storageCallback(done, ex -> {
            if (!closing && isEnabled()) storageFailure(ex);
        }, current));
    }

    boolean supersedeAutosave(Object writer) {
        return storage.supersede(writer);
    }

    int automaticStorageWork() {
        return storage.automaticWork();
    }

    public GameFrame(Map<String, BoardConfig> presets, ResourceBundle words, AccountService service) {
        super("Minefield Adventure");
        boolean installStyle = !GameStyle.installed();
        if (installStyle) GameStyle.install(GameStyle.light(), false);
        this.presets = presets;
        this.words = words;
        mode = new JComboBox<>();
        mode.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                for (GameMode gameMode : GameMode.values()) {
                    if (t("mode." + gameMode).equals(value)) {
                        setIcon(GameArt.icon(switch (gameMode) {
                            case CLASSIC -> "flag";
                            case CUSTOM -> "chest";
                            case NO_GUESS -> "logic";
                            case TIME_ATTACK -> "clock";
                            case DAILY -> "calendar";
                            case TRAINING -> "mission";
                            case ADVENTURE -> "compass";
                        }, 19));
                        setIconTextGap(GameStyle.SMALL);
                        break;
                    }
                }
                return this;
            }
        });
        difficulty = new JComboBox<>(
                presets.keySet().stream().map(k -> t("difficulty." + k)).toArray(String[]::new));
        safe = new JCheckBox(t("safe"), true);
        questions = new JCheckBox(t("questions"));
        accounts=service;
        account = new AccountPanel(service, words, this::chooseMode, this::openAnalytics,
                this::openAdmin, this::applyProfileAppearance, this::showMotionOptions, this::showAudioOptions);
        games = service.games();
        shop = service.shop();
        progression = service.progression();
        progressionButton = button("progress.center", this::openProgression);
        statisticsButton=button("analytics.statistics",()->openAnalytics(0));
        leaderboardButton=button("analytics.leaderboard",()->openAnalytics(2));
        storefront=button("shop.STORE",()->openShop(ShopPanel.Section.STORE));
        inventory=button("shop.INVENTORY",()->openShop(ShopPanel.Section.INVENTORY));
        saves = button("saves", () -> library(true));
        history = button("history", () -> library(false));
        homeResume = button("home.resume", this::resumeLastSave);
        homeResume.setVisible(false);
        cards.add(account, "account");
        homeCard=home();
        cards.add(homeCard, "home");
        mode.addActionListener(e -> modeChanged());
        trainingType.addActionListener(e -> modeChanged());
        account.onLocaleChanged(this::changeLocale);
        account.onControlsChanged(value->{ persistedControls=value;applyControls(value); });
        questions.addActionListener(e->saveControls(controls.withQuestions(questions.isSelected())));
        var content = new JPanel(new BorderLayout());
        content.add(banner, BorderLayout.NORTH);
        content.add(cards);
        setContentPane(content);
        GameArt.image("branding/compass.png").ifPresent(this::setIconImage);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(620, 450));
        setSize(960, 700);
        setLocationRelativeTo(null);
        if (installStyle) SwingUtilities.updateComponentTreeUI(this);
        addWindowListener(new WindowAdapter() {
            @Override public void windowOpened(WindowEvent event) { audio.scene(soundScene(visibleCard)); }

            @Override
            public void windowClosing(WindowEvent event) {
                closeWindow();
            }
            @Override
            public void windowClosed(WindowEvent event) {
                audio.close();
                banner.clear();
                timer.stop();
                homeWatch.stop();
                if (progressionPanel != null) progressionPanel.stop();
                if (analytics!=null) analytics.stop();
                if (adminPanel!=null) adminPanel.stop();
                if (adventure != null) adventure.stop();
                stopWorkers();
                if (library != null)
                    library.stop();
                var signed = account.session();
                account.cancelPending();
                storage.close(() -> service.logout(signed));
            }
        });
    }

    private void closeWindow() {
        if (closing) return;
        if (leavingGame) {
            closeAfterSave = true;
            return;
        }
        closing = true;
        freezeGameInput();
        if (adventure != null) adventure.save(this::dispose);
        else if (writer == null || controller == null) dispose();
        else {
            abandonTimedGame();
            persist(false, this::dispose);
        }
    }

    private void freezeGameInput() {
        setEnabled(false);
        timer.stop();
        if (solver != null) solver.stop();
        if (adventure != null) adventure.pauseClock();
    }

    boolean gameInputAllowed() { return !closing && !leavingGame; }

    private void abandonTimedGame() {
        if (controller.run().header().mode().timedCompetition())
            controller.command(GameRun.Command.ABANDON, -1, -1);
    }

    private void leaveAfterSaving(Consumer<Runnable> save, Runnable destination) {
        if (!gameInputAllowed()) return;
        leavingGame = true;
        freezeGameInput();
        save.accept(() -> {
            leavingGame = false;
            if (closeAfterSave) dispose();
            else {
                setEnabled(true);
                destination.run();
            }
        });
    }

    private String t(String key) {
        return words.getString(key);
    }

    /** Chờ hàng đợi lưu ván kết thúc từ luồng kiểm thử sau khi đóng cửa sổ. */
    boolean awaitStorageClosed() throws InterruptedException {
        return storage.awaitClosed();
    }

    private void chooseMode() {
        if (account.isAdministrator()) {
            account.refreshProfile();
            return;
        }
        identity.setText(account.identity());
        identity.setIcon(account.avatar(36));
        homeGold.setText(" ");
        Object old = mode.getSelectedItem();
        mode.removeAllItems();
        for (var m : GameMode.values())
            if (account.session() != null || m.guestAllowed())
                mode.addItem(t("mode." + m));
        if (old != null)
            mode.setSelectedItem(old);
        var signed = account.session();
        if (signed != homeOwner) {
            homeOwner = signed;
            lastSave = null;
            homeResume.setVisible(false);
            homeDate = null;
            homeLevel.setText(" ");
            homeSummary.setText(" ");
            homeMission.setText(" ");
            homeMission.setIcon(null);
            homeMission.setToolTipText(null);
            homeRecent.setText(" ");
            homeRecent.setIcon(null);
            homeRecent.setToolTipText(null);
            homeXp.setValue(0);
            homeXp.setStringPainted(false);
            homeXp.setToolTipText(null);
        }
        if (signed != null) {
            refreshHome(true);
        } else {
            rangerOutfit=false;
            applyTheme(GameStyle.light(), false);
        }
        storefront.setVisible(signed!=null);
        inventory.setVisible(signed!=null);
        homeGold.setVisible(signed!=null);
        homeLevel.setVisible(signed!=null);
        homeXp.setVisible(signed!=null);
        homeSummary.setVisible(signed!=null);
        homeRecent.setVisible(signed!=null);
        homeMission.setVisible(signed!=null);
        progressionButton.setVisible(signed!=null);
        statisticsButton.setVisible(signed!=null);
        leaderboardButton.setVisible(signed!=null);
        saves.setVisible(account.session() != null);
        history.setVisible(account.session() != null);
        layout.show(cards, "home");
        if (signed == null) homeWatch.stop();
        else homeWatch.start();
    }

    private void refreshHome(boolean recover) {
        var signed = account.session();
        if (signed == null) return;
        task(() -> {
            if (recover) games.recoverInterrupted(signed);
            return accounts.homeSnapshot(signed);
        }, data -> {
            if (signed != account.session()) return;
            lastSave = data.lastSave();
            homeResume.setVisible(lastSave != null);
            homeResume.setToolTipText(lastSave == null ? null : t("mode." + lastSave.mode()));
            applyAppearance(data.shop());
            var progress = data.progress();
            homeDate = progress.today();
            homeGold.setText(t("shop.gold") + " " + data.shop().gold());
            homeLevel.setText(ProgressionPanel.title(words, progress.level()));
            homeLevel.setIcon(GameArt.level(progress.level(), 20));
            ProgressionPanel.fillXp(homeXp, progress.level(), words);
            homeSummary.setText(ProgressionPanel.overviewSummary(words, progress));
            var active = progress.missions().stream().filter(m -> m.state().equals("OPEN"))
                    .map(m -> ProgressionPanel.name(words, m) + " " + m.progress() + "/" + m.rule().target()).toList();
            var dailyMission=progress.missions().stream()
                    .filter(m->ProgressionService.DAILY_COMPLETION_MISSION.equals(m.code())).findFirst();
            homeMission.setText(dailyMission.map(m->t("progress.state."+m.state())+" · "
                    +ProgressionPanel.name(words,m)+" "+m.progress()+"/"+m.rule().target())
                    .orElseGet(()->active.isEmpty()?" ":t("progress.state.OPEN")+" · "+active.get(0)));
            homeMission.setIcon(active.isEmpty() && dailyMission.isEmpty() ? null : GameArt.icon("mission", 18));
            homeMission.setToolTipText(active.isEmpty() ? null : String.join(" · ", active));
            String recent = ProgressionPanel.recent(words, progress);
            homeRecent.setText(recent.isEmpty() ? " " : t("progress.unlocked") + " " + recent);
            homeRecent.setIcon(recent.isEmpty() ? null : GameArt.icon("star", 18));
            homeRecent.setToolTipText(recent.isEmpty() ? null : recent);
        });
    }

    private void resumeLastSave() {
        var signed = account.session();
        var selected = lastSave;
        if (signed == null || selected == null) return;
        if (GameMode.ADVENTURE.name().equals(selected.mode())) {
            openAdventure(homeResume, selected.id(), false);
        } else {
            navigateFrom(homeResume, () -> games.load(signed, selected.id()), opened -> begin(opened.game(), opened.writer()));
        }
    }

    private void openProgression() {
        var signed = account.session();
        if (signed == null) return;
        progressionPanel = new ProgressionPanel(this, progression, signed, words, () -> {
            cards.remove(progressionPanel);
            progressionPanel = null;
            chooseMode();
        });
        cards.add(progressionPanel, "progression");
        layout.show(cards, "progression");
        progressionPanel.start();
    }

    private JPanel home() {
        JPanel page = page();
        JPanel fields = new JPanel();
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));
        JPanel briefing = new JPanel();
        briefing.setLayout(new BoxLayout(briefing, BoxLayout.Y_AXIS));
        JLabel title = GameStyle.heading(new JLabel("Minefield Adventure", GameArt.logo(48), SwingConstants.LEADING), 32f);
        title.setIconTextGap(GameStyle.GAP);
        briefing.add(title);
        briefing.add(Box.createVerticalStrut(GameStyle.GAP));
        briefing.add(new JLabel("", GameArt.expedition(), SwingConstants.LEADING));
        briefing.add(Box.createVerticalStrut(GameStyle.INSET));
        briefing.add(identity);
        briefing.add(Box.createVerticalStrut(GameStyle.SMALL));
        briefing.add(homeGold);
        briefing.add(homeLevel);
        briefing.add(homeXp);
        briefing.add(Box.createVerticalStrut(GameStyle.SMALL));
        briefing.add(homeSummary);
        briefing.add(homeMission);
        briefing.add(homeRecent);
        homeXp.setMinimumSize(new Dimension(120, 22));
        homeXp.setPreferredSize(new Dimension(384, 22));
        homeXp.setMaximumSize(new Dimension(384, 22));
        GameStyle.heading(identity, 20f);
        homeGold.setIcon(GameArt.icon("coin", 20));
        briefing.addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) == 0) return;
            if (briefing.isShowing() && account.session() != null) homeWatch.start();
            else homeWatch.stop();
        });
        var playHeading = GameStyle.heading(new JLabel(t("home.play")), 18f);
        fields.add(playHeading);
        fields.add(Box.createVerticalStrut(GameStyle.SMALL));
        fields.add(field(t("mode"), mode));
        JPanel classic = new JPanel(new GridLayout(1, 1));
        classic.setOpaque(false);
        classic.add(field(t("difficulty"), difficulty));
        JPanel custom = new JPanel(new GridLayout(0, 1, 0, 4));
        JPanel dimensions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        dimensions.add(field(t("rows"), rows));
        dimensions.add(field(t("cols"), cols));
        dimensions.add(field(t("mines"), mines));
        custom.add(dimensions);
        custom.add(field(t("seed"), seed));
        custom.add(safe);
        custom.add(questions);
        custom.setOpaque(false);
        setup.add(classic, "Classic");
        setup.add(custom, "Custom");
        setup.setOpaque(false);
        trainingType.addItem(t("guided"));
        trainingType.addItem(t("freeTraining"));
        trainingOptions = field(t("lessonType"), trainingType);
        fields.add(trainingOptions);
        fields.add(setup);
        opening = new JPanel(new FlowLayout(FlowLayout.LEFT));
        opening.add(field(t("firstRow"), startRow));
        opening.add(field(t("firstCol"), startCol));
        fields.add(opening);
        fields.add(startInfo);
        fields.add(Box.createVerticalStrut(GameStyle.SMALL));
        JButton start = button("start", () -> account.enterGame(this::start));
        GameStyle.primary(start);
        start.setIcon(GameArt.icon("compass", 20));
        fields.add(start);
        fields.add(homeResume);
        fields.add(Box.createVerticalStrut(GameStyle.INSET));
        var nav = new JPanel(new GridLayout(0, 2, GameStyle.SMALL, GameStyle.SMALL));
        nav.setOpaque(false);

        // Bốn nút luôn hiện, xếp thành hai hàng.
        nav.add(button("account", () -> {
            if (account.session() == null) {
                layout.show(cards, "account");
            } else {
                task(() -> true, ok -> account.refreshProfile());
            }
        }));
        nav.add(motionButton());
        nav.add(audioButton());
        nav.add(button("settings.controls", this::showControlSettings));

        // Các nút dành cho người đã đăng nhập.
        nav.add(saves);
        nav.add(history);
        nav.add(storefront);
        nav.add(inventory);
        nav.add(progressionButton);
        nav.add(statisticsButton);
        nav.add(leaderboardButton);

        fields.add(nav);
        for (var column : List.of(briefing, fields)) {
            for (Component child : column.getComponents())
                if (child instanceof JComponent component) component.setAlignmentX(Component.LEFT_ALIGNMENT);
            GameStyle.card(column);
        }
        JPanel center = new JPanel(new GridBagLayout());
        var position = new GridBagConstraints();
        position.anchor = GridBagConstraints.NORTHWEST;
        position.fill = GridBagConstraints.VERTICAL;
        position.insets = new Insets(GameStyle.SMALL, GameStyle.SMALL, GameStyle.SMALL, GameStyle.SMALL);
        position.gridx = 0;
        center.add(briefing, position);
        position.gridx = 1;
        center.add(fields, position);
        page.add(GameStyle.pageScroll(center));
        return page;
    }

    private void changeLocale(ResourceBundle selected) {
        if (words.getLocale().equals(selected.getLocale())) return;
        var currentMode=selectedMode();
        int tier=difficulty.getSelectedIndex(), training=trainingType.getSelectedIndex();
        words=selected;
        setup.removeAll();
        trainingType.removeAllItems();
        for(var entry:Map.of(safe,"safe",questions,"questions",saves,"saves",history,"history",
                storefront,"shop.STORE",inventory,"shop.INVENTORY",statisticsButton,"analytics.statistics",
                leaderboardButton,"analytics.leaderboard",progressionButton,"progress.center",homeResume,"home.resume").entrySet())
            entry.getKey().setText(t(entry.getValue()));
        homeResume.setToolTipText(lastSave==null?null:t("mode."+lastSave.mode()));
        difficulty.setModel(new DefaultComboBoxModel<>(presets.keySet().stream().map(k->t("difficulty."+k)).toArray(String[]::new)));
        if(tier>=0) difficulty.setSelectedIndex(tier);
        cards.remove(homeCard);
        homeCard=home();
        cards.add(homeCard,"home");
        if(training>=0) trainingType.setSelectedIndex(training);
        mode.removeAllItems();
        for(var value:GameMode.values()) if(account.session()!=null || value.guestAllowed()) mode.addItem(t("mode."+value));
        mode.setSelectedItem(t("mode."+currentMode));
        modeChanged();
        layout.show(cards,visibleCard);
        cards.revalidate();
    }

    private void applyControls(ControlSettings value) {
        controls=value;
        questions.setSelected(value.questions());
    }

    private void saveControls(ControlSettings value) {
        if(value.equals(controls))return;
        var signed=account.session();
        applyControls(value);
        if (signed!=null) task(()->{ accounts.controls(signed,value); return value; },saved->persistedControls=saved, failure->{
            if(controls==value) {
                applyControls(persistedControls);
                if(canvas!=null) canvas.zoom(preferredTile());
            }
            storageFailure(failure);
        });
    }

    private int preferredTile() {
        return controls.tile()!=0 ? controls.tile()
                : controller.board().config().rows()<=10 && controller.board().config().cols()<=12 ? 48 : 32;
    }

    private void showControlSettings() {
        var form=new JPanel(new GridLayout(0,2,8,6));
        var tiles=new JComboBox<>(new String[]{t("settings.tile.auto"),"22","28","32","40","48"});
        tiles.setSelectedItem(controls.tile()==0?t("settings.tile.auto"):Integer.toString(controls.tile()));
        var movements=ControlSettings.Movement.values();
        var direction=new JComboBox<>(java.util.Arrays.stream(movements).map(v->t("settings.movement."+v)).toArray(String[]::new));
        direction.setSelectedIndex(controls.movement().ordinal());
        var open=new JTextField(controls.open());
        var flag=new JTextField(controls.flag());
        var chord=new JTextField(controls.chord());
        var pauseKey=new JTextField(controls.pause());
        var marks=new JCheckBox(t("settings.practiceQuestions"),controls.questions());
        form.add(field(t("tile"),tiles));
        form.add(field(t("settings.movement"),direction));
        form.add(field(t("settings.key.open"),open));
        form.add(field(t("settings.key.flag"),flag));
        form.add(field(t("settings.key.chord"),chord));
        form.add(field(t("pause"),pauseKey));
        form.add(marks);
        form.add(new JLabel("A–Z, 0–9, SPACE, ENTER"));
        while(JOptionPane.showConfirmDialog(this,form,t("settings.controls"),JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION) {
            try {
                saveControls(new ControlSettings(tiles.getSelectedIndex()==0?0:Integer.parseInt((String)tiles.getSelectedItem()),
                        movements[direction.getSelectedIndex()],key(open),key(flag),key(chord),key(pauseKey),marks.isSelected()));
                return;
            } catch(IllegalArgumentException invalid) {
                JOptionPane.showMessageDialog(this,t("settings.key.conflict"));
            }
        }
    }

    private static String key(JTextField field) { return field.getText().strip().toUpperCase(java.util.Locale.ROOT); }

    private static JPanel page() {
        JPanel page = new JPanel(new BorderLayout(12, 12));
        page.setBorder(new EmptyBorder(16, 20, 16, 20));
        return page;
    }

    private static JPanel field(String name, JComponent input) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        row.setOpaque(false);
        JLabel label = new JLabel(name);
        label.setLabelFor(input);
        row.add(label);
        row.add(input);
        return row;
    }

    private JButton button(String key, Runnable task) {
        JButton button = new JButton(t(key));
        button.addActionListener(e -> task.run());
        return button;
    }

    private GameMode selectedMode() {
        for (var m : GameMode.values())
            if (t("mode." + m).equals(mode.getSelectedItem()))
                return m;
        return GameMode.CLASSIC;
    }
    private void modeChanged() {
        var m = selectedMode();
        boolean preset = m != GameMode.DAILY && (m != GameMode.TRAINING || trainingType.getSelectedIndex() == 1);
        trainingOptions.setVisible(m == GameMode.TRAINING);
        setup.setVisible(preset && m != GameMode.ADVENTURE);
        options.show(setup, m == GameMode.CUSTOM ? "Custom" : "Classic");
        opening.setVisible(m == GameMode.NO_GUESS);
        startInfo.setText(t("intro." + m));
    }

    private void start() {
        try {
            BoardConfig config;
            String code = null;
            var selected = selectedMode();
            if (account.session() == null && !selected.guestAllowed())
                return;
            if (selected == GameMode.ADVENTURE) {
                selectAdventure();
                return;
            }
            if (selected == GameMode.DAILY) {
                startDaily();
                return;
            }
            if (selected == GameMode.TRAINING && trainingType.getSelectedIndex() == 0) {
                begin(GameController.trainingLesson(account.session() == null), null);
                return;
            }
            if (selected != GameMode.CUSTOM) {
                code = presets.keySet().stream().skip(difficulty.getSelectedIndex()).findFirst().orElseThrow();
                config = presets.get(code).withSeed(ThreadLocalRandom.current().nextLong());
                if(selected==GameMode.TRAINING && controls.questions())
                    config=new BoardConfig(config.rows(),config.cols(),config.mines(),config.seed(),config.safeArea(),true);
            } else {
                rows.commitEdit();
                cols.commitEdit();
                mines.commitEdit();
                long value = seed.getText().isBlank()
                        ? ThreadLocalRandom.current().nextLong()
                        : Long.parseLong(seed.getText().strip());
                config = new BoardConfig((int) rows.getValue(), (int) cols.getValue(), (int) mines.getValue(),
                        value, safe.isSelected(), questions.isSelected());
            }
            if (selected == GameMode.NO_GUESS) {
                startRow.commitEdit();
                startCol.commitEdit();
                int row = (int) startRow.getValue() - 1, col = (int) startCol.getValue() - 1;
                if (row >= config.rows() || col >= config.cols())
                    throw new IllegalArgumentException();
                generate(config, code, row * config.cols() + col);
                return;
            }
            begin(GameController.start(selected, code, config, account.session() == null), null);
        } catch (IllegalArgumentException | java.text.ParseException invalid) {
            JOptionPane.showMessageDialog(this, t("invalid"), t("mode"), JOptionPane.WARNING_MESSAGE);
        }
    }

    void applyAppearance(ShopService.Overview overview) {
        rangerOutfit=overview.items().stream().anyMatch(item->item.equipped() && item.code().equals("outfit-ranger"));
        boolean dusk = overview.items().stream().anyMatch(item->item.equipped() && item.code().equals("theme-dusk"));
        applyTheme(GameStyle.light(), dusk);
    }

    private void applyProfileAppearance(boolean light, boolean dusk, boolean ranger, Motion preference,
            AudioSettings audioPreference) {
        rangerOutfit = ranger;
        applyTheme(light, dusk);
        applyMotion(preference);
        if (audioPreference == null) {
            banner.clear();
            audio.scene(Scene.SILENT);
        }
        applyAudio(audioPreference == null ? AudioSettings.DEFAULT : audioPreference);
        if (audioPreference == null) audio.scene(Scene.MENU);
    }

    private static Scene soundScene(String card) {
        return switch (card) {
            case "game" -> Scene.BOARD;
            case "adventure" -> Scene.ADVENTURE;
            default -> Scene.MENU;
        };
    }

    void sound(Effect effect) { audio.play(effect); }

    void replayAudio(boolean playing) { audio.scene(playing ? Scene.REPLAY : Scene.MENU); }

    JButton audioButton() { return button("settings.sound", this::showAudioOptions); }

    private void showAudioOptions() {
        var enabled = new JCheckBox(t("settings.sound.enabled"), sound.enabled());
        var music = new JCheckBox(t("settings.sound.music"), sound.music());
        var master = volume(sound.master());
        var effects = volume(sound.effects());
        var background = volume(sound.background());
        var options = new JPanel(new GridLayout(0, 2, 8, 8));
        options.add(enabled);
        options.add(music);
        volumeField(options, "settings.sound.master", master);
        volumeField(options, "settings.sound.effects", effects);
        volumeField(options, "settings.sound.background", background);
        if (JOptionPane.showConfirmDialog(this, options, t("settings.sound"), JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            master.commitEdit();
            effects.commitEdit();
            background.commitEdit();
        } catch (java.text.ParseException invalid) {
            JOptionPane.showMessageDialog(this, t("invalid"), t("settings.sound"), JOptionPane.WARNING_MESSAGE);
            return;
        }
        var value = new AudioSettings(enabled.isSelected(), music.isSelected(), (Integer) master.getValue(),
                (Integer) effects.getValue(), (Integer) background.getValue());
        var signed = account.session();
        if (signed == null) applyAudio(value);
        else task(() -> {
            accounts.audio(signed, value);
            return value;
        }, this::applyAudio);
    }

    private static JSpinner volume(int value) { return new JSpinner(new SpinnerNumberModel(value, 0, 100, 1)); }

    private void volumeField(JPanel options, String key, JSpinner spinner) {
        var label = new JLabel(t(key));
        label.setLabelFor(spinner);
        options.add(label);
        options.add(spinner);
    }

    AudioSettings audioSettings() { return sound; }

    private void applyAudio(AudioSettings value) {
        sound = value;
        audio.settings(value);
    }

    void announce(ProgressionService.Change change, List<Achievement> unlocked, Campaign.Completion completion,
            boolean claimed) {
        var text = RewardBanner.describe(words, change, unlocked, completion, claimed);
        if (!text.isEmpty()) {
            banner.showNotice(text);
            sound(Effect.REWARD);
        }
    }

    Motion motion() { return motion; }

    JButton motionButton() { return button("settings.motion", this::showMotionOptions); }

    private void showMotionOptions() {
        var values = Motion.values();
        var options = java.util.Arrays.stream(values).map(value -> t("settings.motion." + value.name())).toArray(String[]::new);
        int selected = JOptionPane.showOptionDialog(this, t("settings.motion.help"), t("settings.motion"),
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[motion.ordinal()]);
        if (selected < 0) return;
        var value = values[selected];
        var signed = account.session();
        if (signed == null) applyMotion(value);
        else task(() -> {
            accounts.motion(signed, value);
            return value;
        }, saved -> {
            if (signed == account.session()) applyMotion(saved);
        });
    }

    private void applyMotion(Motion preference) {
        if (motion == preference) return;
        motion = preference;
        banner.mode(preference);
        if (canvas != null) canvas.motion(preference);
        if (adventure != null) adventure.motion(preference);
        if (library != null) library.motion(preference);
    }

    private void applyTheme(boolean light, boolean dusk) {
        if (light != GameStyle.light() || dusk != GameStyle.dusk()) {
            GameStyle.install(light, dusk);
            SwingUtilities.updateComponentTreeUI(this);
        }
        duskTheme = dusk;
        homeGold.setForeground(GameStyle.gold());
    }

    boolean rangerOutfit() { return rangerOutfit; }
    boolean duskTheme() { return duskTheme; }

    private void openShop(ShopPanel.Section section) {
        var signed=account.session();
        if (signed==null) return;
        if (shopCard!=null) cards.remove(shopCard);
        shopCard=new ShopPanel(this,words,shop,signed,()->{
            cards.remove(shopCard);
            shopCard=null;
            chooseMode();
        });
        cards.add(shopCard,"shop");
        layout.show(cards,"shop");
        shopCard.open(section);
    }

    private void selectAdventure() {
        var session=account.session();
        setEnabled(false);
        task(()->games.campaign(session),levels->{
            setEnabled(true);
            if (closing || session!=account.session()) return;
            if(generating!=null) cards.remove(generating);
            generating=new CampaignPanel(levels,words,this::prepareAdventure,id->{
                setEnabled(false);
                task(()->games.loadAdventure(session,id),opened->{setEnabled(true);showAdventure(opened,null);});
            },this::selectIndependentAdventure,this::chooseMode);
            cards.add(generating,"generating"); layout.show(cards,"generating");
        });
    }

    private void prepareAdventure(AdventureLevel level) {
        prepareAdventure(level,true);
    }

    private void selectIndependentAdventure() {
        var session=account.session();
        var source=generating;
        navigateFrom(source,()->games.independentAdventure(session),levels->{
            if(levels.isEmpty()) {
                JOptionPane.showMessageDialog(this,t("adv.independentEmpty"));
                return;
            }
            var options=new JComboBox<>(levels.stream().map(level->(words.getLocale().getLanguage().equals("en")
                    ?level.nameEn():level.nameVi())+" · "+level.id()+" v"+level.version()).toArray(String[]::new));
            var form=new JPanel(new BorderLayout());
            form.add(new JLabel(t("adv.independentHelp")),BorderLayout.NORTH);
            form.add(options,BorderLayout.CENTER);
            if(JOptionPane.showConfirmDialog(this,form,t("adv.independent"),JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION
                    && session==account.session() && source.isShowing() && gameInputAllowed())
                prepareAdventure(levels.get(options.getSelectedIndex()),false);
        });
    }

    private void prepareAdventure(AdventureLevel level,boolean official) {
        stopWorkers();
        if(generating!=null) cards.remove(generating);
        generating=page();
        generating.add(new JLabel(t("adv.validating"),SwingConstants.CENTER));
        generating.add(button("back",()->{stopWorkers(); chooseMode();}),BorderLayout.SOUTH);
        cards.add(generating,"generating"); layout.show(cards,"generating");
        var session=account.session();
        validator=new SwingWorker<>() {
            @Override protected LevelValidator.Report doInBackground() {
                return LevelValidator.validate(level,false,100000,3000,this::isCancelled);
            }
            @Override protected void done() {
                if(validator!=this || isCancelled() || !isDisplayable() || closing) return;
                validator=null;
                try {
                    var report=get();
                    if(report.verdict()!=LevelValidator.Verdict.VALID) {
                        chooseMode(); startInfo.setText(t("adv.invalid")+" "+report.verdict()+" · "+report.reason()); return;
                    }
                    setEnabled(false);
                    task(()->official?games.startAdventure(session,level):games.startIndependentAdventure(session,level),opened->{
                        setEnabled(true);
                        if(!closing) showAdventure(opened,null);
                    },failure->{
                        if (failure instanceof AccountService.Rejected denied && "adv.independentUnavailable".equals(denied.getMessage())) {
                            setEnabled(true);
                            selectAdventure();
                            JOptionPane.showMessageDialog(GameFrame.this,t(denied.getMessage()));
                        } else storageFailure(failure);
                    });
                } catch(InterruptedException ex) { Thread.currentThread().interrupt(); chooseMode(); }
                catch(ExecutionException ex) {chooseMode(); startInfo.setText(t("adv.invalid"));}
            }
        };
        validator.execute();
    }

    void openAdventure(Component source, String id, boolean replay) {
        var session=account.session();
        if (session == null) return;
        if (replay) navigateFrom(source, () -> games.replayAdventure(session,id), archive -> showAdventure(null,archive));
        else navigateFrom(source, () -> games.loadAdventure(session,id), opened -> showAdventure(opened,null));
    }

    private <T> void navigateFrom(Component source, Callable<T> operation, Consumer<T> done) {
        if (closing || !source.isShowing()) return;
        long request = ++navigationRequest;
        task(operation, done, this::storageFailure,
                () -> !closing && request == navigationRequest && source.isShowing());
    }

    private void showAdventure(GameService.AdventureOpened opened,AdventureEngine.Archive replay) {
        showAdventure(opened,replay,this::chooseMode);
    }
    private void showAdventure(GameService.AdventureOpened opened,AdventureEngine.Archive replay,Runnable returnTo) {
        if(library!=null) library.stop();
        var level=opened==null ? replay.level() : opened.game().level();
        adventure=new AdventurePanel(this,words,opened,replay,()->{
            var old=adventure;
            leaveAfterSaving(old::save,()->{removeAdventure();returnTo.run();});
        },()->{
            if (!gameInputAllowed()) return;
            var old=adventure;
            old.abandon();
            leaveAfterSaving(old::save,()->{removeAdventure();prepareAdventure(level);});
        },()->{
            var old=adventure;
            leaveAfterSaving(old::save,()->{removeAdventure();selectAdventure();});
        },nextKey->{
            setEnabled(false);
            task(()->games.campaign(account.session()),route->{
                setEnabled(true);
                route.stream().filter(p->p.unlocked() && p.stage().level().id().equals(nextKey)).findFirst()
                        .ifPresent(p->{removeAdventure();prepareAdventure(p.stage().level());});
            });
        });
        cards.add(adventure,"adventure"); layout.show(cards,"adventure");
    }
    private void removeAdventure() {
        if(adventure==null) return;
        adventure.stop(); cards.remove(adventure); adventure=null;
    }

    private void startDaily() {
        var session = account.session();
        if (session == null)
            return;
        setEnabled(false);
        task(() -> games.daily(session, dailyClock, presets.get("INTERMEDIATE")), opened -> {
            setEnabled(true);
            begin(opened.game(), opened.writer());
            task(() -> games.streak(session, dailyClock), days -> {
                if (controller != null && controller.run() == opened.game())
                    notice.setText(t("analytics.challengeDay")+" "+DisplayFormat.storedDate(opened.game().header().day()) + " · "
                            + t(opened.game().rankReason() == null ? "official" : "daily.practiceReward") + " · " + t("streak")
                            + " " + days);
            });
        });
    }

    private void stopWorkers() {
        if(validator!=null) {validator.cancel(true); validator=null;}
        if (solver != null) {
            solver.stop();
            solver = null;
        }
        if (generator != null) {
            generator.cancel(true);
            generator = null;
        }
    }
    private void generate(BoardConfig config, String code, int first) {
        stopWorkers();
        if (generating != null)
            cards.remove(generating);
        generating = page();
        var progress = new JLabel(t("state.GENERATING"), SwingConstants.CENTER);
        generating.add(progress);
        generating.add(button("cancelSolver", () -> {
            stopWorkers();
            chooseMode();
        }), BorderLayout.SOUTH);
        cards.add(generating, "generating");
        layout.show(cards, "generating");
        generator = new SwingWorker<>() {
            @Override
            protected BoardConfig doInBackground() {
                return Challenges.generate(config, first, 100, 3000, this::isCancelled, n -> publish(n));
            }
            @Override
            protected void process(java.util.List<Integer> values) {
                if (generator == this)
                    progress.setText(t("state.GENERATING") + " · " + values.get(values.size() - 1) + " / 100");
            }
            @Override
            protected void done() {
                if (generator != this || isCancelled() || !isDisplayable())
                    return;
                generator = null;
                try {
                    var verified = get();
                    if (verified == null) {
                        chooseMode();
                        startInfo.setText(t("noCandidate"));
                        return;
                    }
                    begin(GameController.startVerified(verified, code, first), null);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    chooseMode();
                } catch (ExecutionException | CancellationException ex) {
                    chooseMode();
                    startInfo.setText(t("noCandidate"));
                }
            }
        };
        generator.execute();
    }

    private void begin(GameRun run, GameService.Writer existing) {
        stopWorkers();
        if (library != null)
            library.stop();
        controller = new GameController(run, this::changed);
        terminalFeedback = null;
        previousSoundState = run.board().state();
        timeWarningPlayed = false;
        writer = account.session() == null
                ? null
                : existing == null ? games.writer(account.session(), run) : existing;
        if (game != null)
            cards.remove(game);
        notice.setText(" ");
        showGame();
        if (writer != null) displayProgression(writer.progression());
        if (existing == null) autosaveBoard();
    }

    private record BoardSaved(Board.State state, GameMode mode, ProgressionService.Change reward) {}

    private Supplier<Callable<BoardSaved>> boardCapture(GameService.Writer target) {
        var run = controller.run();
        return () -> {
            var image = run.archive();
            return () -> new BoardSaved(image.current().state(), image.header().mode(), target.save(image));
        };
    }

    private void autosaveBoard() {
        if (writer == null) return;
        var target = writer;
        autosave(target, boardCapture(target), saved -> appliedBoardSave(target, saved), () -> writer == target);
    }

    private void payDailyAuto(Runnable start) {
        if (!gameInputAllowed() || writer==null || controller.board().state()!=Board.State.PLAYING) return;
        var target=writer;
        leavingGame=true;
        setEnabled(false);
        task(()->{target.enableDailyAutoSolve();return null;},unused->finishDailyAuto(()->{
                    notice.setText(t("analytics.challengeDay")+" "+DisplayFormat.storedDate(controller.run().header().day())
                            +" · "+t("daily.autoActive"));
                    start.run();
                }),
                error->finishDailyAuto(()->{
                    if(error instanceof AccountService.Rejected rejected)
                        JOptionPane.showMessageDialog(this,t(rejected.getMessage()),t("autoSolver"),JOptionPane.WARNING_MESSAGE);
                    else storageFailure(error);
                }),()->writer==target);
    }

    private void finishDailyAuto(Runnable next) {
        leavingGame=false;
        if(closeAfterSave){
            closeAfterSave=false;
            closeWindow();
            return;
        }
        setEnabled(true);
        next.run();
    }

    private void persist(boolean manual, Runnable after) {
        if (writer == null) {
            after.run();
            return;
        }
        var target = writer;
        var operation = boardCapture(target).get();
        supersedeAutosave(target);
        task(operation, saved -> {
            appliedBoardSave(target,saved);
            if (manual) notice.setText(t("gameSaved"));
            after.run();
        }, manual ? this::storageFailure : this::exitSaveFailure, () -> writer == target);
    }

    private void appliedBoardSave(GameService.Writer target, BoardSaved saved) {
        if (terminalFeedback!=null && saved.state()==controller.board().state() && GameDao.terminal(saved.state())) {
            var confirmed=terminalFeedback;
            terminalFeedback=null;
            confirmed.run();
            refresh();
        }
        displayProgression(saved.reward());
        if (saved.reward()!=null) announce(saved.reward(), List.of(), null, false);
        if (saved.mode()==GameMode.DAILY && saved.state()==Board.State.WON && !closing) {
            var user = account.session();
            task(() -> games.streak(user, dailyClock), days -> {
                if (writer == target) notice.setText(t("analytics.challengeDay")+" "
                        +DisplayFormat.storedDate(controller.run().header().day())+" · "+t("streak")+" "+days);
            });
        }
    }

    private void changed() {
        if (solver != null)
            solver.invalidateAnalysis();
        var move = controller.run().lastMove();
        var board = controller.board();
        if (move != null) {
            var face = move.kind() == GameRun.Command.MARK ? board.face(move.row(), move.col()) : null;
            var cues=GameplayAudio.board(move.kind(),previousSoundState,board.state(),face);
            Runnable feedback=()->{
                if (canvas!=null) canvas.syncEffects(true);
                cues.forEach(this::sound);
            };
            if (writer!=null && GameDao.terminal(board.state())) terminalFeedback=feedback;
            else { terminalFeedback=null; feedback.run(); }
        }
        previousSoundState = board.state();
        refresh();
        autosaveBoard();
    }

    static JTextArea progressionNotice() {
        var text = new JTextArea(2, 20);
        text.setEditable(false);
        text.setOpaque(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setVisible(false);
        text.setFocusable(false);
        return text;
    }

    private void displayProgression(ProgressionService.Change change) {
        if (change == null) return;
        var state = controller.board().state();
        if (state != Board.State.WON && state != Board.State.LOST) return;
        ProgressionPanel.fillXp(resultXp, change.level(), words);
        resultNotice.setText(ProgressionPanel.changeSummary(words, change));
        resultXp.setVisible(true);
        resultNotice.setVisible(true);
    }

    private void restart(boolean same) {
        if (!gameInputAllowed() || !isEnabled()) return;
        var previous = controller.run();
        leaveAfterSaving(done -> {
            controller.command(GameRun.Command.ABANDON, -1, -1);
            persist(false, done);
        }, () -> restartSaved(previous,same));
    }

    private void restartSaved(GameRun previous, boolean same) {
        var h = previous.header();
        if (h.mode() == GameMode.DAILY) {
            startDaily();
            return;
        }
        if (h.mode() == GameMode.NO_GUESS && !same) {
            timer.stop();
            controller = null;
            writer = null;
            generate(h.initial().config().withSeed(ThreadLocalRandom.current().nextLong()), h.difficulty(),
                    previous.board().snapshot().first());
            return;
        }
        begin(GameController.restartRun(previous, same, account.session() == null), null);
    }

    private void library(boolean slots) {
        if (account.session() == null)
            return;
        if (library != null) {
            library.stop();
            cards.remove(library);
        }
        library = new LibraryPanel(this, games, account.session(), words, slots, this::chooseMode,
                opened -> begin(opened.game(), opened.writer()), account.identity());
        cards.add(library, "library");
        layout.show(cards, "library");
        library.fetch();
    }

    private void openAnalytics(int tab) {
        var signed=account.session();
        if (signed==null || analytics!=null) return;
        boolean fromProfile=account.isShowing();
        task(()->true,ignored->{
            if (signed!=account.session() || analytics!=null) return;
            analytics=new AnalyticsPanel(accounts,signed,words,account.identity(),this::replayRecord,()->{
                analytics.stop();
                cards.remove(analytics);
                analytics=null;
                if (fromProfile) account.refreshProfile(); else chooseMode();
            });
            cards.add(analytics,"analytics");
            layout.show(cards,"analytics");
            analytics.start(tab);
        });
    }

    private void openAdmin() {
        var signed=account.session();
        if(signed==null || adminPanel!=null)return;
        task(()->accounts.admin().actor(signed),actor->{
            if(signed!=account.session() || adminPanel!=null || !account.isShowing())return;
            adminPanel=new AdminPanel(accounts.admin(),signed,actor,words,this::showAdminReplay,
                    ()->closeAdmin(false),()->closeAdmin(true),()->closeAdmin(false));
            cards.add(adminPanel,"admin");
            layout.show(cards,"admin");
            adminPanel.start();
        },error->{
            String key=error instanceof AccountService.Rejected denied?denied.getMessage():"dbError";
            JOptionPane.showMessageDialog(this,t(key));
            account.refreshProfile();
        });
    }

    private void removeAdmin() {
        if(adminPanel!=null) {
            adminPanel.stop();
            cards.remove(adminPanel);
            adminPanel=null;
        }
    }

    private void closeAdmin(boolean logout) {
        removeAdmin();
        if(logout) {
            account.logout();
            layout.show(cards,"account");
        } else account.refreshProfile();
    }

    private void showAdminReplay(com.minefield.service.Admin.Replay data) {
        var source=adminPanel;
        if(source==null || !source.isShowing())return;
        source.stop();
        Runnable goBack=()->{
            layout.show(cards,"admin");
            source.start();
        };
        if(data.board()!=null) showBoardReplay(account.session(),data.displayName(),data.board(),goBack);
        else showAdventure(null,data.adventure(),goBack);
    }

    private void expireAccount() {
        if(closing){dispose();return;}
        leavingGame=false;
        closeAfterSave=false;
        timer.stop();
        homeWatch.stop();
        stopWorkers();
        if (adventure != null) adventure.cancelAutosave();
        removeAdventure();
        if(library!=null){library.stop();cards.remove(library);library=null;}
        if(analytics!=null){analytics.stop();cards.remove(analytics);analytics=null;}
        if(progressionPanel!=null){progressionPanel.stop();cards.remove(progressionPanel);progressionPanel=null;}
        if(shopCard!=null){cards.remove(shopCard);shopCard=null;}
        supersedeAutosave(writer);
        writer=null;
        controller=null;
        if(game!=null){cards.remove(game);game=null;}
        removeAdmin();
        account.expired();
        layout.show(cards,"account");
        setEnabled(true);
    }

    private void replayRecord(GameMode mode,String id) {
        var signed=account.session();
        var source=analytics;
        if (signed==null || source==null) return;
        Runnable goBack=()->{
            layout.show(cards,"analytics");
            source.start(1);
        };
        if (mode==GameMode.ADVENTURE) {
            task(()->games.replayAdventure(signed,id),archive->{
                if (source!=analytics || !source.isShowing()) return;
                source.stop();
                showAdventure(null,archive,goBack);
            });
        } else {
            task(()->games.replay(signed,id),archive->{
                if (source!=analytics || !source.isShowing()) return;
                source.stop();
                showBoardReplay(signed,account.identity(),archive,goBack);
            });
        }
    }

    private void showBoardReplay(AccountService.Session signed,String player,GameRun.Archive archive,Runnable goBack) {
        if(library!=null){library.stop();cards.remove(library);}
        library=new LibraryPanel(this,games,signed,words,false,goBack,
                opened->begin(opened.game(),opened.writer()),player);
        cards.add(library,"library");
        layout.show(cards,"library");
        library.playback(archive,()->{
            cards.remove(library);
            library=null;
            goBack.run();
        });
    }

    private void showGame() {
        game = page();
        canvas = new BoardCanvas(controller, words);
        canvas.controls(controls);
        canvas.motion(motion);
        JPanel surface = new JPanel(new GridBagLayout());
        surface.setBackground(GameStyle.color(0x101a28, 0xe1e9f1));
        surface.add(canvas);
        JScrollPane scroll = new JScrollPane(surface);
        scroll.getViewport().setBackground(surface.getBackground());
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        tools.add(button("home", this::back));
        tools.add(button("new", () -> {
            restart(false);
            canvas.requestFocusInWindow();
        }));
        if (controller.run().header().mode() != GameMode.DAILY)
            tools.add(button("same", () -> {
                restart(true);
                canvas.requestFocusInWindow();
            }));
        for (var listener : pause.getActionListeners())
            pause.removeActionListener(listener);
        pause.setText(t("pause"));
        pause.addActionListener(e -> {
            controller.togglePause();
            canvas.requestFocusInWindow();
        });
        if (!controller.run().header().mode().timedCompetition())
            tools.add(pause);
        JComboBox<Integer> zoom = new JComboBox<>(new Integer[]{22, 28, 32, 40, 48});
        int initialSize = preferredTile();
        canvas.zoom(initialSize);
        zoom.setSelectedItem(initialSize);
        zoom.addActionListener(e -> {
            canvas.zoom((Integer) zoom.getSelectedItem());
            saveControls(controls.withTile((Integer)zoom.getSelectedItem()));
            canvas.requestFocusInWindow();
        });
        tools.add(field(t("tile"), zoom));
        JPanel header = new JPanel(new GridLayout(0, 1, 0, 6));
        header.add(tools);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        if (writer != null && !controller.run().header().mode().timedCompetition())
            actions.add(button("saveGame", () -> persist(true, () -> {
            })));
        undo = button("undo", () -> controller.command(GameRun.Command.UNDO, -1, -1));
        redo = button("redo", () -> controller.command(GameRun.Command.REDO, -1, -1));
        if (controller.run().header().mode().undoAllowed()) {
            actions.add(undo);
            actions.add(redo);
        }
        actions.add(button("abandon", () -> {
            controller.command(GameRun.Command.ABANDON, -1, -1);
            back();
        }));
        actions.add(notice);
        actions.add(motionButton());
        actions.add(audioButton());
        List<JButton> buttons = new java.util.ArrayList<>();
        for (JPanel row : List.of(tools, actions)) {
            for (Component child : row.getComponents()) {
                if (child instanceof JButton button) {
                    buttons.add(button);
                }
            }
        }

        int width = 0;
        int height = 0;
        for (JButton button : buttons) {
            Dimension size = button.getPreferredSize();
            width = Math.max(width, size.width);
            height = Math.max(height, size.height);
        }
        for (JButton button : buttons) {
            button.setPreferredSize(new Dimension(width, height));
        }
        header.add(actions);
        status.setIcon(GameArt.icon("mine", 20));
        header.add(GameStyle.heading(status, 16f));
        game.add(header, BorderLayout.NORTH);
        game.add(scroll);
        JPanel footer = new JPanel();
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        if (controller.run().header().mode().hintsAllowed()) {
            solver = new SolverPanel(controller, canvas, words, this::changed, this::payDailyAuto);
            if (controller.run().header().mode() == GameMode.TRAINING
                    && controller.run().header().difficulty() == null)
                footer.add(lesson);
            footer.add(solver);
        }
        footer.add(resultLine);
        resultXp.setVisible(false);
        resultNotice.setVisible(false);
        footer.add(resultXp);
        footer.add(resultNotice);
        footer.add(new JLabel(new MessageFormat(t("controls.custom"),words.getLocale()).format(new Object[]{
                controls.open(),controls.flag(),controls.chord(),t("settings.movement."+controls.movement())})));
        for (Component row : footer.getComponents()) {
            ((JComponent) row).setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        game.add(footer, BorderLayout.SOUTH);
        SwingUtilities.updateComponentTreeUI(game);
        cards.add(game, "game");
        layout.show(cards, "game");
        getRootPane().setDefaultButton(null);
        timer.start();
        refresh();
        SwingUtilities.invokeLater(canvas::requestFocusInWindow);
    }

    private void refresh() {
        if (controller == null)
            return;
        Board board = controller.board();
        status.setText(MessageFormat.format(t("status"), t("state." + board.state()), board.remainingMines(),
                board.elapsedMillis() / 1000, board.progress(), Long.toString(board.config().seed())));
        GameRun run = controller.run();
        if (run.header().mode() == GameMode.TIME_ATTACK) {
            long left = run.remainingMs();
            if (left > 0 && left <= 10_000 && board.state() == Board.State.PLAYING && !timeWarningPlayed) {
                timeWarningPlayed = true;
                sound(Effect.WARNING);
            }
            if (left == 0 && board.state() == Board.State.PLAYING) {
                controller.command(GameRun.Command.EXPIRE, -1, -1);
                return;
            }
            notice.setText(
                    (left <= 10_000 ? t("timeWarning") : t("timeLeft")) + " " + ((left + 999) / 1000) + " s");
        }
        if (run.header().mode() == GameMode.TRAINING && run.header().difficulty() == null) {
            String stage = board.state() == Board.State.WON
                    ? "lessonDone"
                    : board.face(0, 2) != Board.Face.OPEN
                            ? "lessonOpen"
                            : board.face(0, 0) != Board.Face.FLAG ? "lessonFlag" : "lessonChord";
            lesson.setText(t(stage));
        }
        boolean terminal = board.state() == Board.State.WON || board.state() == Board.State.LOST;
        var result = writer == null ? null : writer.result();
        if (terminalFeedback!=null) status.setText(t("working"));
        resultLine.setVisible(terminal && terminalFeedback==null && (writer == null || result != null));
        if (!terminal) {
            resultXp.setVisible(false);
            resultNotice.setVisible(false);
        }
        if (resultLine.isVisible()) {
            String rank = writer == null ? t("guestRank") : LibraryPanel.eligibility(words, result);
            resultLine.setText(t("result") + " · " + t("state." + board.state()) + " · "
                    + board.elapsedMillis() / 1000 + " s · " + rank);
        }
        undo.setEnabled(controller.run().canUndo());
        redo.setEnabled(controller.run().canRedo());
        pause.setText(t(board.state() == Board.State.PAUSED ? "resume" : "pause"));
        pause.setEnabled(board.state() == Board.State.PLAYING || board.state() == Board.State.PAUSED);
        if (board.state() == Board.State.WON || board.state() == Board.State.LOST)
            timer.stop();
        else if (gameInputAllowed() && !timer.isRunning())
            timer.start();
        canvas.repaint();
    }

    private void back() {
        if (!gameInputAllowed() || !isEnabled()) return;
        leaveAfterSaving(done -> {
            abandonTimedGame();
            persist(false, done);
        }, () -> {
            leaveGame();
            layout.show(cards, "home");
            refreshHome(false);
            if (game != null) cards.remove(game);
            game = null;
            mode.requestFocusInWindow();
        });
    }

    private void leaveGame() {
        timer.stop();
        stopWorkers();
        controller = null;
        writer = null;
        if (canvas != null) canvas.stopEffects();
        canvas = null;
    }
}
