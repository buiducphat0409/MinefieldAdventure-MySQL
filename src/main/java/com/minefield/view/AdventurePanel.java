package com.minefield.view;

import com.minefield.audio.AudioManager.Effect;
import com.minefield.dao.ProgressionDao.Achievement;
import com.minefield.service.ProgressionService;

import com.minefield.adventure.*;
import com.minefield.adventure.AdventureEngine.Action;
import com.minefield.adventure.AdventureEngine.Archive;
import com.minefield.adventure.AdventureEngine.Item;
import com.minefield.service.AccountService;
import com.minefield.service.AccountService.Motion;
import com.minefield.view.MotionEffects.Cue;
import com.minefield.adventure.AdventureLevel.Direction;
import com.minefield.engine.Board.State;
import com.minefield.service.GameService;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import java.util.BitSet;
import java.util.EnumMap;
import java.util.Map;
import java.text.MessageFormat;
import java.util.ResourceBundle;
import java.util.UUID;
import javax.swing.*;
import javax.swing.Timer;

/**
 * Card Adventure. Đồng hồ sống và trình phát đều dùng một Timer, dừng khi tháo
 * card.
 */
final class AdventurePanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final GameFrame frame;
    private final ResourceBundle words;
    private final GameService.AdventureWriter writer;
    private final Archive replay;
    private AdventureEngine game;
    private final JLabel info = new JLabel(), goals = new JLabel(), feedback = new JLabel(" ");
    private final JLabel vitals = new JLabel(), objectives = new JLabel(), limits = new JLabel();
    private final JLabel optionalGoals = new JLabel(), starGoals = new JLabel();
    private final JProgressBar resultXp = new JProgressBar(0, 100);
    private final JTextArea resultNotice = GameFrame.progressionNotice();
    private final Surface surface;
    private final MotionEffects effects;
    private final Timer timer;
    private final JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
    private final JButton pause;
    private final Map<Item,JButton> itemButtons = new EnumMap<>(Item.class);
    private final Map<Item,JLabel> itemLabels = new EnumMap<>(Item.class);
    private final Map<Item,Long> stock = new EnumMap<>(Item.class);
    private boolean itemPending;
    private int pendingTerminalFrom=-1;
    private Runnable deferredSave;
    private final JButton next;
    private JButton advanceStage;
    private Campaign.Completion completion;
    private ProgressionService.Change shownProgression;
    private boolean completionAnnounced, conditionWarningPlayed;

    private long origin, base;
    private int cursor;
    private JSlider timeline;
    private SwingWorker<AdventureEngine,Void> replaySeek;
    private boolean updatingTimeline;
    private double replaySpeed=1;

    AdventurePanel(GameFrame frame, ResourceBundle words, GameService.AdventureOpened opened, Archive replay,
            Runnable home, Runnable restart, Runnable campaign, java.util.function.Consumer<String> startNext) {
        super(new BorderLayout(8, 8));
        this.frame = frame;
        surface = new Surface();
        effects = new MotionEffects(surface);
        effects.mode(frame.motion());
        this.words = words;
        this.replay = replay;
        game = opened == null ? new AdventureEngine(replay.level()) : opened.game();
        completionAnnounced = game.terminal();
        writer = opened == null ? null : opened.writer();
        base = game.elapsed();
        origin = System.nanoTime();
        timer = new Timer(150, e -> tick());
        setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        controls.add(button("home", home));
        if(replay==null) controls.add(button("campaign.map",campaign));
        if (replay == null) {
            pause = button("pause",
                    () -> action(game.state() == State.PAUSED ? Action.RESUME : Action.PAUSE, null));
            controls.add(pause);
            controls.add(button("saveGame", () -> save(() -> feedback.setText(t("gameSaved")))));
            if(writer.campaign()) {
                controls.add(button("campaign.retry", restart));
                advanceStage=button("campaign.next",()->startNext.accept(completion.nextKey()));
                advanceStage.setVisible(false); controls.add(advanceStage);
            }
            controls.add(button("adv.help", () -> JOptionPane.showMessageDialog(this, t("adv.controls"))));
            next = null;
            bind("UP", "W", Direction.NORTH);
            bind("RIGHT", "D", Direction.EAST);
            bind("DOWN", "S", Direction.SOUTH);
            bind("LEFT", "A", Direction.WEST);
            bindAction(frame.controls().flag(),()->action(Action.FLAG,game.facing()));
            bindAction(frame.controls().pause(),()->action(game.state()==State.PAUSED?Action.RESUME:Action.PAUSE,null));
            surface.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    surface.requestFocusInWindow();
                    if (!SwingUtilities.isRightMouseButton(e))
                        return;
                    int cell = surface.cellAt(e.getX(), e.getY());
                    if (cell < 0)
                        return;
                    for (var dir : Direction.values())
                        if (game.level().step(game.mission().cell(), dir) == cell)
                            action(Action.FLAG, dir);
                }
            });
            timer.start();
        } else {
            pause = button("playReplay", () -> {
                if (timer.isRunning())
                    pauseReplay();
                else if (replaySeek==null && cursor < replay.turns().size()) {
                    origin = System.nanoTime();
                    timer.start();
                }
                refresh();
            });
            controls.add(button("rewind", () -> seekReplay(0)));
            controls.add(button("prev", () -> seekReplay(Math.max(0,timeline.getValue()-1))));
            if (replay.turns().isEmpty())
                game.advance(replay.snapshot().elapsed());
            next = button("next", () -> {
                pauseReplay();
                if(replaySeek!=null) seekReplay(Math.min(timeline.getMaximum(),timeline.getValue()+1));
                else {stepReplay();base=game.elapsed();}
            });
            controls.add(next);
            controls.add(pause);
            var speed=new JComboBox<>(new String[]{"0.5×","1×","2×","4×"});
            speed.setSelectedIndex(1);
            speed.addActionListener(e->{
                if(timer.isRunning()) {
                    base=replayTime();
                    origin=System.nanoTime();
                }
                replaySpeed=new double[]{0.5,1,2,4}[speed.getSelectedIndex()];
            });
            controls.add(speed);
            timeline=new JSlider(0,replay.turns().size(),0);
            timeline.getAccessibleContext().setAccessibleName(t("replay"));
            timeline.addChangeListener(e->{
                if(!updatingTimeline) {
                    pauseReplay();
                    if(!timeline.getValueIsAdjusting()) seekReplay(timeline.getValue());
                    else if(replaySeek!=null) {replaySeek.cancel(true);replaySeek=null;}
                }
            });
            controls.add(timeline);
        }
        controls.add(frame.motionButton());
        controls.add(frame.audioButton());
        var header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(GameStyle.heading(new JLabel(t("adv.world." + game.level().world()) + "  ·  "
                + ("en".equals(words.getLocale().getLanguage()) ? game.level().nameEn() : game.level().nameVi())), 22f));
        var hud = new JPanel(new FlowLayout(FlowLayout.LEADING, GameStyle.GAP, GameStyle.SMALL));
        vitals.setIcon(GameArt.icon("heal", 20));
        objectives.setIcon(GameArt.icon("key", 20));
        limits.setIcon(GameArt.icon("clock", 20));
        hud.add(info);
        hud.add(vitals);
        hud.add(objectives);
        hud.add(limits);
        header.add(GameStyle.pageScroll(hud));
        var briefing = new JPanel(new GridLayout(0, 1, 2, 2));
        goals.setIcon(GameArt.icon("mission", 16));
        optionalGoals.setIcon(GameArt.icon("chest", 16));
        starGoals.setIcon(GameArt.icon("star", 16));
        briefing.add(goals);
        briefing.add(optionalGoals);
        briefing.add(starGoals);
        header.add(GameStyle.pageScroll(briefing));
        header.add(controls);
        for (Component row : header.getComponents()) ((JComponent) row).setAlignmentX(Component.LEFT_ALIGNMENT);
        add(new JScrollPane(surface));
        if (writer!=null) {
            var itemBar=new JPanel(new GridLayout(0,1,4,4));
            for(var item:Item.values()){
                var tile=new JPanel(new FlowLayout(FlowLayout.LEFT,4,1));
                var control=button(item==Item.HEAL?"adv.item.use":"adv.item."+item,()->useItem(item));
                control.setIcon(GameArt.item(item.code(), 20));
                var quantity=new JLabel();
                tile.add(control);
                tile.add(quantity);
                itemButtons.put(item,control);
                itemLabels.put(item,quantity);
                itemBar.add(tile);
            }
            var sidebar = new JPanel(new BorderLayout());
            sidebar.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, GameStyle.SMALL));
            sidebar.add(itemBar, BorderLayout.NORTH);
            add(sidebar, BorderLayout.WEST);
        }
        add(header, BorderLayout.NORTH);
        var footer = new JPanel();
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.add(feedback);
        resultXp.setVisible(false);
        resultXp.setAlignmentX(Component.LEFT_ALIGNMENT);
        resultNotice.setAlignmentX(Component.LEFT_ALIGNMENT);
        footer.add(resultXp);
        footer.add(resultNotice);
        footer.add(new JLabel(t(replay == null ? "adv.controls" : "adv.readonly")));
        add(footer, BorderLayout.SOUTH);
        refresh();
    }
    private String t(String k) {
        return words.getString(k);
    }
    private JButton button(String key, Runnable run) {
        var b = new JButton(t(key));
        b.addActionListener(e -> run.run());
        return b;
    }
    @Override
    public void addNotify() {
        super.addNotify();
        SwingUtilities.invokeLater(surface::requestFocusInWindow);
        if (writer!=null) {
            frame.task(writer::itemQuantities, quantities->{
                if (!isShowing()) return;
                stock.putAll(quantities);
                refreshItems();
            }, failure->{
                if (isShowing()) feedback.setText(itemError(failure));
            });
        }
    }
    private void bind(String arrow, String letter, Direction dir) {
        var movement=frame.controls().movement();
        var keys=new java.util.ArrayList<String>();
        if(movement!=com.minefield.model.ControlSettings.Movement.WASD) keys.addAll(List.of(arrow,"shift "+arrow));
        if(movement!=com.minefield.model.ControlSettings.Movement.ARROWS) keys.addAll(List.of(letter,"shift "+letter));
        for (String key : keys) {
            var act = key.startsWith("shift") ? Action.FLAG : Action.MOVE;
            bindAction(key,()->action(act,dir));
        }
    }

    private void bindAction(String key,Runnable command) {
            // Key Binding vẫn nhận phím sau khi người dùng bấm nút trên thanh điều khiển.
            surface.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
            surface.getActionMap().put(key, new AbstractAction() {
                private static final long serialVersionUID = 1L;
                @Override
                public void actionPerformed(ActionEvent e) {
                    command.run();
                }
            });
    }
    private long activeTime() {
        return game.state() == State.PLAYING ? base + (System.nanoTime() - origin) / 1_000_000 : game.elapsed();
    }
    private void action(Action act, Direction dir) {
        if (itemPending || !frame.gameInputAllowed()) return;
        int from = game.mission().cell();
        if (!game.act(act, dir, activeTime())) {
            if(act==Action.MOVE && game.state()==State.PLAYING && game.mission().held()==0){
                int to=game.level().step(game.mission().cell(),dir);
                if(to>=0 && game.observe(to).landmark()=='D') feedback.setText(t("campaign.door"));
            }
            return;
        }
        if (act == Action.RESUME) {
            base = game.elapsed();
            origin = System.nanoTime();
        }
        persistTurn(from);
    }

    private void persistTurn(int from) {
        if (game.terminal() && writer!=null) pendingTerminalFrom=from;
        else {
            animateTurn(from);
            feedback.setText(lastEvent());
        }
        refresh();
        if (writer != null)
            frame.autosave(writer, this::capture, this::appliedSave, this::isShowing);
    }
    private void pauseReplay() {
        if(timer.isRunning()) base=replayTime();
        timer.stop();
        effects.clear();
    }

    /** Đọc sự kiện từ Engine đã cập nhật hoặc từ ảnh Service trả về sau commit. */
    private void animateTurn(int from) {
        var turn = game.lastTurn();
        if (isShowing()) GameplayAudio.adventure(turn).forEach(frame::sound);
        if (frame.motion() == Motion.OFF) return;
        if (turn.action() == Action.PAUSE || turn.action() == Action.ABANDON) {
            effects.clear();
            return;
        }
        if (turn.action() == Action.MOVE)
            effects.step(from, game.mission().cell(), game.level().cols());
        if (turn.itemUse() != null && turn.itemUse().item() == Item.UNDO) effects.clear();
        var batch = new EnumMap<Cue, BitSet>(Cue.class);
        Cue outcome = null;
        for (var event : turn.effects()) {
            Cue cue = Cue.adventure(event.event());
            if (cue == Cue.WIN || cue == Cue.LOSS) outcome = cue;
            else if (cue != null && event.cell() >= 0) MotionEffects.add(batch, cue, event.cell());
        }
        effects.play(batch, outcome);
    }

    void motion(Motion value) { effects.mode(value); }

    boolean animating() { return effects.running(); }
    private String lastEvent() {
        if (game.turnCount() == 0)
            return " ";
        var events = new java.util.LinkedHashSet<String>();
        for (var effect : game.lastTurn().effects()) {
            String event=t("adv.event."+effect.event());
            if(effect.event()==AdventureEngine.Event.MINE_DETECTED || effect.event()==AdventureEngine.Event.LANTERN_LIT)
                event+=" "+new MessageFormat(t("adv.item.coordinate"),words.getLocale()).format(new Object[]{
                        effect.cell()/game.level().cols()+1,effect.cell()%game.level().cols()+1});
            String quantity = switch(effect.event()) {
                case HEALED -> "adv.effect.hp";
                case TIME_EXTENDED -> "adv.effect.seconds";
                case UNDONE -> "adv.effect.actions";
                case SHIELD_ACTIVATED -> "adv.effect.hits";
                default -> null;
            };
            if (quantity!=null) event+=" "+new MessageFormat(t(quantity),words.getLocale()).format(new Object[]{effect.value()});
            events.add(event);
        }
        return String.join(" · ", events);
    }
    private void tick() {
        if (itemPending || !frame.gameInputAllowed()) return;
        if (replay == null) {
            if (game.advance(activeTime())) {
                persistTurn(game.mission().cell());
            }
            refresh();
        } else {
            long now = replayTime();
            // Mỗi nhịp hiện một lệnh để người xem theo được các lệnh có cùng mốc giờ.
            for(int batch=0;batch<16 && cursor < replay.turns().size()
                    && replay.turns().get(cursor).elapsed() <= now;batch++)
                stepReplay();
        }
    }

    private long replayTime() { return base+(long)((System.nanoTime()-origin)*replaySpeed/1_000_000); }

    private void seekReplay(int index) {
        pauseReplay();
        if(replaySeek!=null) replaySeek.cancel(true);
        replaySeek=new SwingWorker<>() {
            @Override protected AdventureEngine doInBackground() {
                var restored=new AdventureEngine(replay.level());
                for(int i=0;i<index && !isCancelled();i++) restored.replay(replay.turns().get(i));
                if(index==replay.turns().size() && !isCancelled()) restored.advance(replay.snapshot().elapsed());
                return restored;
            }
            @Override protected void done() {
                if(this!=replaySeek || isCancelled())return;
                replaySeek=null;
                try {
                    game=get();
                    cursor=index;
                    base=game.elapsed();
                    feedback.setText(lastEvent());
                    refresh();
                } catch(InterruptedException interrupted) { Thread.currentThread().interrupt(); }
                  catch(java.util.concurrent.ExecutionException invalid) { feedback.setText(t("gameError")); }
            }
        };
        updatingTimeline=true;
        timeline.setValue(index);
        updatingTimeline=false;
        replaySeek.execute();
    }
    private void stepReplay() {
        if (cursor < replay.turns().size()) {
            int from = game.mission().cell();
            game.replay(replay.turns().get(cursor++));
            animateTurn(from);
            feedback.setText(lastEvent());
        }
        if (cursor == replay.turns().size()) {
            game.advance(replay.snapshot().elapsed());
            timer.stop();
        }
        refresh();
    }
    private void useItem(Item item) {
        long at=activeTime();
        if (itemPending || !frame.gameInputAllowed() || stock.getOrDefault(item,0L)<=0 || !game.canRequest(item,at)) return;
        itemPending=true;
        for (Component control:controls.getComponents()) control.setEnabled(false);
        refreshItems();
        feedback.setText(t("working"));
        var image=game.archive();
        boolean flushLatest=frame.supersedeAutosave(writer);
        var event=UUID.randomUUID();
        frame.task(()->{
            if (flushLatest) writer.save(image);
            return writer.useItem(writer.itemRequest(item,event,-1),image,at);
        }, saved->{
            int from = game.mission().cell();
            int turnCount = game.turnCount();
            game=saved.game();
            if (game.turnCount() > turnCount) animateTurn(from);
            stock.put(item,saved.owned());
            if (saved.completion()!=null) completion=saved.completion();
            showProgression(saved.unlocked());
            finishItem(lastEvent() + ProgressionPanel.achievementNotice(words,saved.unlocked()));
        }, failure->{
            if (failure instanceof AccountService.Rejected rejected && rejected.getMessage().equals("adv.item.empty"))
                stock.put(item,0L);
            String message=itemError(failure);
            if (failure instanceof AccountService.Rejected rejected && rejected.getMessage().equals("adv.item.invalid")
                    && (item==Item.DETECTOR || item==Item.LANTERN)) message=t("adv.item.noTarget");
            finishItem(message);
        });
    }

    private String itemError(Exception failure) {
        return AccountService.CommitUnknown.message(failure,words,failure instanceof AccountService.Rejected rejected ? rejected.getMessage() : "gameError");
    }

    private void finishItem(String message) {
        itemPending=false;
        for (Component control:controls.getComponents()) control.setEnabled(true);
        feedback.setText(message);
        refresh();
        if (deferredSave!=null) {
            var save=deferredSave;
            deferredSave=null;
            save.run();
        }
    }

    private void refreshItems() {
        for(var entry:itemButtons.entrySet()){
            var item=entry.getKey();
            var button=entry.getValue();
            long owned=stock.getOrDefault(item,-1L);
            var label=itemLabels.get(item);
            label.setText(t(item==Item.HEAL?"adv.item.stock":"adv.stock."+item)+" "+(owned<0?"…":owned));
            button.setEnabled(!itemPending && owned>0 && game.canRequest(item,activeTime()));
            String reason=owned==0?"adv.item.none":itemPending || owned<0?"working":
                    game.state()!=State.PLAYING?"adv.item.state":switch(item){
                        case HEAL -> "adv.item.full";
                        case SHIELD -> "adv.item.shieldOn";
                        case EXTRA_TIME -> "adv.item.noClock";
                        case UNDO -> "adv.item.undoRule";
                        default -> "adv.item.invalid";
                    };
            label.setToolTipText(button.isEnabled()?null:t(reason));
            button.setToolTipText(label.getToolTipText());
        }
    }

    void save(Runnable after) {
        if (itemPending) {
            // Đóng cửa sổ đợi COMMIT hoặc rollback rồi mới chụp ảnh lưu.
            deferredSave=()->save(after);
            return;
        }
        if (replay == null)
            game.advance(activeTime());
        if (writer == null) {
            after.run();
            return;
        }
        var operation=capture();
        frame.supersedeAutosave(writer);
        boolean exitSave = !frame.gameInputAllowed();
        frame.task(operation, saved -> {
            appliedSave(saved);
            after.run();
        }, exitSave ? frame::exitSaveFailure : frame::storageFailure);
    }

    private record SavedTurn(State state, Campaign.Completion receipt) {}

    private java.util.concurrent.Callable<SavedTurn> capture() {
        var image = game.archive();
        return () -> new SavedTurn(image.snapshot().state(),writer.save(image));
    }

    private void appliedSave(SavedTurn saved) {
        if (pendingTerminalFrom>=0 && saved.state()==game.state()) {
            int from=pendingTerminalFrom;
            pendingTerminalFrom=-1;
            if (isShowing()) animateTurn(from);
            refresh();
        }
        if(saved.receipt()!=null){completion=saved.receipt();refresh();}
        showProgression(List.of());
    }
    void abandon() {
        if (replay == null && !game.terminal())
            action(Action.ABANDON, null);
    }
    private void showProgression(List<Achievement> unlocked) {
        var change = writer.progression();
        var fresh = change != shownProgression ? change : null;
        var result = completionAnnounced ? null : completion;
        shownProgression = change;
        if (result != null) completionAnnounced = true;
        if (isShowing()) frame.announce(fresh, unlocked, result, false);
        if (change != null) {
            ProgressionPanel.fillXp(resultXp, change.level(), words);
            resultNotice.setText(ProgressionPanel.changeSummary(words, change));
            resultXp.setVisible(true);
            resultNotice.setVisible(true);
        }
    }
    void stop() {
        timer.stop();
        effects.clear();
        if(replaySeek!=null) { replaySeek.cancel(true); replaySeek=null; }
    }

    void pauseClock() { timer.stop(); }

    void resumeClock() {
        if (replay == null && !game.terminal()) timer.start();
    }

    void cancelAutosave() { frame.supersedeAutosave(writer); }
    private String objectives(java.util.Map<AdventureLevel.Goal, Integer> targets,
            java.util.Set<AdventureLevel.Goal> met) {
        var entries = new java.util.ArrayList<String>();
        for (var goal : AdventureLevel.Goal.values())
            if (targets.containsKey(goal))
                entries.add((met.contains(goal) ? "✓ " : "○ ") + t("adv.goal." + goal) + " " + targets.get(goal));
        return String.join(" · ", entries);
    }
    private void refresh() {
        var l = game.level();
        var result = game.result();
        String time = l.seconds() > 0 && !game.terminal()
                ? t("timeLeft") + " " + ((game.timeLimitMillis() - game.elapsed() + 999) / 1000) + " s"
                : (game.elapsed() / 1000) + " s";
        info.setText(pendingTerminalFrom>=0?t("working"):t("state." + game.state()));
        boolean lowHp = game.hp() <= 1;
        vitals.setForeground(lowHp ? GameStyle.danger() : UIManager.getColor("Label.foreground"));
        vitals.setText("HP " + game.hp() + "/" + l.hp() + (lowHp ? " ⚠ " + t("adv.lowHp") : "")
                + (game.shieldActive() ? " · " + t("adv.item.shieldOn") : ""));
        objectives.setText(t("adv.goal.KEY") + " " + game.mission().held() + " · "
                + t("adv.goal.TREASURE") + " " + result.treasures());
        boolean closeToLimit = game.state() == State.PLAYING && (l.moves() > 0 && l.moves()-game.moves() <= 5
                || l.seconds() > 0 && game.timeLimitMillis()-game.elapsed() <= 15000);
        if (replay == null && isShowing()) {
            if (closeToLimit && !conditionWarningPlayed) frame.sound(Effect.WARNING);
            conditionWarningPlayed = closeToLimit;
        }
        limits.setForeground(closeToLimit ? GameStyle.danger() : UIManager.getColor("Label.foreground"));
        limits.setText(time + " · " + t("adv.moves") + " " + game.moves()
                + (l.moves() > 0 ? "/" + l.moves() : "")
                + (l.radius() > 0 ? " · " + t("campaign.radius") + " " + l.radius() : "")
                + (closeToLimit ? " ⚠ " + t("campaign.warning") : ""));
        goals.setText("★ " + t("adv.required") + " · " + objectives(l.required(), result.required()));
        optionalGoals.setText("★★ " + t("adv.optional") + " · " + objectives(l.optional(), result.optional()));
        starGoals.setText("★★★ " + t("campaign.plus") + " · " + objectives(l.stars(), result.starCriteria()));
        if (replay == null) {
            pause.setText(t(game.state() == State.PAUSED ? "resume" : "pause"));
            pause.setEnabled(!game.terminal());
            if (game.terminal()) {
                timer.stop();
                if (pendingTerminalFrom>=0) { feedback.setText(t("working")); return; }
                feedback.setText(t("result") + " · " + t("adv.event." + result.reason())
                        + (game.state()==State.WON && writer.campaign() ? "   ★ "+Campaign.stars(l,result)+"/3" : ""));
                if(completion!=null){
                    String old=completion.previousMs()==null?"—":DisplayFormat.seconds(completion.previousMs())+" / "+completion.previousMoves();
                    feedback.setText(feedback.getText()+"    "+t("campaign.previous")+" "+old+"    "
                            +t("campaign.record")+" "+DisplayFormat.seconds(completion.bestMs())+" / "+completion.bestMoves()
                            +(completion.nextKey()==null?"    "+t("campaign.finale"):""));
                    advanceStage.setVisible(completion.nextKey()!=null);
                }
            }
        } else {
            pause.setText(t(timer.isRunning() ? "pause" : "playReplay"));
            if(replaySeek==null) {
                updatingTimeline=true;
                timeline.setValue(cursor);
                updatingTimeline=false;
            }
            next.setEnabled(cursor < replay.turns().size());
            pause.setEnabled(next.isEnabled());
            info.setText(t("replay") + " " + cursor + "/" + replay.turns().size() + "   " + info.getText());
        }
        refreshItems();
        surface.repaint();
    }

    private final class Surface extends JPanel {
        private static final long serialVersionUID = 1L;
        Surface() {
            setFocusable(true);
            setBackground(frame.duskTheme() ? new Color(38, 28, 40) : new Color(22, 32, 36));
        }
        private int unit() {
            if(frame.controls().tile()!=0) return frame.controls().tile();
            return Math.max(24,
                    Math.min(68, Math.min(getWidth() / game.level().cols(), getHeight() / game.level().rows())));
        }
        @Override
        public Dimension getPreferredSize() {
            int size=frame.controls().tile()==0?32:frame.controls().tile();
            return new Dimension(game.level().cols()*size,game.level().rows()*size);
        }
        private int left() {
            return Math.max(0, (getWidth() - unit() * game.level().cols()) / 2);
        }
        private int top() {
            return Math.max(0, (getHeight() - unit() * game.level().rows()) / 2);
        }
        int cellAt(int x, int y) {
            int dx = x - left(), dy = y - top(), u = unit();
            if (dx < 0 || dy < 0 || dx / u >= game.level().cols() || dy / u >= game.level().rows())
                return -1;
            return dy / u * game.level().cols() + dx / u;
        }
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            var g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                int u = unit(), left = left(), top = top();
                long now = effects.now();
                g.setFont(getFont().deriveFont(Font.BOLD, Math.max(12, u * 0.32f)));
                int columns = game.level().cols();
                Rectangle clip = g.getClipBounds();
                if (clip == null) clip = new Rectangle(0, 0, getWidth(), getHeight());
                int firstRow = Math.max(0, (clip.y - top) / u);
                int lastRow = Math.min(game.level().rows() - 1, (clip.y + clip.height - top) / u);
                int firstCol = Math.max(0, (clip.x - left) / u);
                int lastCol = Math.min(columns - 1, (clip.x + clip.width - left) / u);
                for (int row = firstRow; row <= lastRow; row++) {
                    for (int col = firstCol; col <= lastCol; col++) {
                        drawTile(g, row * columns + col, left + col * u, top + row * u, u, now);
                    }
                }
                var pose = effects.pose(game.mission().cell(), columns, now);
                GameArt.player(g, frame.rangerOutfit(), game.facing(), pose.frame(),
                        left + (int) Math.round(pose.column() * u) + u / 6,
                        top + (int) Math.round(pose.row() * u), u * 5 / 6);
                for (int row = firstRow; row <= lastRow; row++) {
                    for (int col = firstCol; col <= lastCol; col++) {
                        drawClue(g, game.observe(row * columns + col), left + col * u, top + row * u, u);
                    }
                }
                effects.outcome(g, getVisibleRect(), now);
            } finally {
                g.dispose();
            }
        }

        private void drawTile(Graphics2D g, int cell, int x, int y, int size, long now) {
            var observed = game.observe(cell);
            // Biến thể nền chỉ phụ thuộc tọa độ. Mìn ẩn và đất ẩn dùng chung dữ liệu quan sát.
            int terrain = !observed.visible() ? (observed.explored() ? 6 : 7)
                    : observed.landmark() == '#' ? 5 : observed.explored() ? (cell & 3) : 4;
            GameArt.terrain(g, game.level().world(), terrain, x, y, size - 1, new Color(0x36535c));
            if (frame.duskTheme() && observed.visible()) {
                g.setColor(new Color(177, 70, 114, 55));
                g.fillRect(x, y, size - 1, size - 1);
            }
            String symbol = observed.triggered() || observed.detected() ? "mine" : observed.flagged() ? "flag"
                    : switch (observed.landmark()) {
                        case 'K' -> "key";
                        case 'D' -> "door";
                        case 'd' -> "open-door";
                        case 'T' -> "chest";
                        case 'X' -> "exit";
                        default -> null;
                    };
            if (observed.triggered()) {
                g.setColor(new Color(0xa24b59));
                g.fillRect(x + 1, y + 1, size - 3, size - 3);
            }
            if (observed.visible() || observed.explored()) effects.tile(g, cell, x, y, size, now);
            int marker = size * 2 / 3;
            if (symbol != null) GameArt.symbol(g, symbol, x + size - marker - 1, y + 1, marker);
        }

        private void drawClue(Graphics2D g, AdventureEngine.Cell observed, int x, int y, int size) {
            if (observed.clue() >= 0) {
                // Vẽ clue sau sprite, trong ô nền riêng để giữ thứ tự đọc ở mọi kích thước.
                String number = Integer.toString(observed.clue());
                int width = g.getFontMetrics().stringWidth(number) + 4;
                int height = g.getFontMetrics().getAscent() + 2;
                g.setColor(new Color(0x17283b));
                g.fillRoundRect(x + 1, y + size - height - 2, width, height, 4, 4);
                g.setColor(observed.visible() ? Color.WHITE : new Color(0xb8c6d5));
                g.drawString(number, x + 3, y + size - 4);
            }
        }
    }
}
