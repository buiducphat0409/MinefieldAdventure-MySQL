package com.minefield.view;

import com.minefield.dao.GameDao;
import com.minefield.engine.*;
import com.minefield.service.*;
import com.minefield.service.AccountService.Motion;
import java.awt.*;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import javax.swing.*;

/**
 * Danh sách có phân trang và trình phát dùng ảnh trạng thái tách rời khỏi ván
 * gốc.
 */
public final class LibraryPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final GameFrame frame;
    private final GameService service;
    private final AccountService.Session session;
    private final ResourceBundle words;
    private final boolean slots;
    private final Runnable back;
    private final Consumer<GameService.Opened> resume;
    private final String player;
    private final DefaultListModel<GameDao.Entry> rows = new DefaultListModel<>();
    private final JList<GameDao.Entry> list = new JList<>(rows);
    private final JTextField search = new JTextField(12);
    private final JComboBox<String> modes = new JComboBox<>(), states = new JComboBox<>();
    private final JComboBox<String> difficulty = new JComboBox<>(new String[]{"","BEGINNER","INTERMEDIATE","EXPERT","MASTER"});
    private final JTextField from = new JTextField(10), until = new JTextField(10);
    private final JLabel count = new JLabel();
    private int page, request;
    private Timer timer;
    private BoardCanvas replayCanvas;
    private SwingWorker<GameRun.Replay, Void> seekWorker;
    private JButton previous, next;

    public LibraryPanel(GameFrame frame, GameService service, AccountService.Session session, ResourceBundle words,
            boolean slots, Runnable back, Consumer<GameService.Opened> resume, String player) {
        super(new BorderLayout(8, 8));
        this.frame = frame;
        this.service = service;
        this.session = session;
        this.words = words;
        this.slots = slots;
        this.back = back;
        this.resume = resume;
        this.player = player;
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        modes.addItem("");
        for (var m : GameMode.values())
            modes.addItem(m.name());
        states.addItem("");
        for (var s : Board.State.values())
            if (s != Board.State.GENERATING)
                states.addItem(s.name());
        localize(modes, "mode.");
        localize(states, "state.");
        localize(difficulty, "difficulty.");
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer((view, entry, index, selected, focus) -> {
            JLabel label = new JLabel(summary(entry));
            label.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            label.setOpaque(true);
            label.setBackground(selected ? view.getSelectionBackground() : view.getBackground());
            label.setForeground(selected ? view.getSelectionForeground() : view.getForeground());
            return label;
        });
        listing();
    }
    private void localize(JComboBox<String> box, String prefix) {
        box.setRenderer((items, value, index, selected, focus) -> new DefaultListCellRenderer()
                .getListCellRendererComponent(items,
                        value == null || value.isEmpty() ? t("all") : t(prefix + value), index, selected, focus));
    }
    private String t(String k) {
        return words.getString(k);
    }
    private JButton button(String k, Runnable action) {
        var b = new JButton(t(k));
        b.addActionListener(e -> action.run());
        return b;
    }
    private String summary(GameDao.Entry e) {
        return summary(words,e);
    }
    private static String summary(ResourceBundle words,GameDao.Entry e) {
        return DisplayFormat.timestamp(e.started()) + "   ·   " + words.getString("mode." + e.mode()) + " "
                + (e.difficulty() == null ? "" : words.getString("difficulty." + e.difficulty()).split(" · ", 2)[0]) + "   ·   "
                + e.rows() + "×" + e.cols() + " / " + e.mines() + "   ·   " + words.getString("state." + e.status()) + "   ·   "
                + DisplayFormat.seconds(e.elapsed());
    }
    static String description(ResourceBundle words,String player,GameDao.Entry e) {
        return player+"\n"+e.id()+"\n"+summary(words,e)+"\n"+eligibility(words,e);
    }

    static String eligibility(ResourceBundle words, GameDao.Entry e) {
        String key="reason."+e.reason();
        return e.eligible()?words.getString("rankYes"):words.getString("rankNo")+" · "+
                (words.containsKey(key)?words.getString(key):e.reason());
    }
    private void listing() {
        removeAll();
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filters.add(button("back", () -> {
            stop();
            back.run();
        }));
        filters.add(new JLabel(t(slots ? "saves" : "history")));
        JLabel searchLabel = new JLabel(t("searchGame"));
        searchLabel.setLabelFor(search);
        filters.add(searchLabel);
        filters.add(search);
        filters.add(modes);
        filters.add(states);
        filters.add(button("filter", () -> {
            page = 0;
            fetch();
        }));
        if (slots) add(filters, BorderLayout.NORTH);
        else {
            var dates=new JPanel(new FlowLayout(FlowLayout.LEFT));
            field(dates,"difficulty",difficulty);
            field(dates,"analytics.start",from);
            field(dates,"analytics.end",until);
            dates.add(new JLabel(DisplayFormat.DATE_HINT+" · UTC+7"));
            var header=new JPanel(new GridLayout(0,1));
            header.add(filters);
            header.add(dates);
            add(header,BorderLayout.NORTH);
        }
        add(new JScrollPane(list));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        previous = button("prev", () -> {
            if (page > 0) {
                page--;
                fetch();
            }
        });
        next = button("next", () -> {
            page++;
            fetch();
        });
        buttons.add(previous);
        buttons.add(count);
        buttons.add(next);
        buttons.add(button("detail",()->selected(e->frame.task(()->service.detail(session,e.id()),entry->{
            if (isShowing()) JOptionPane.showMessageDialog(this,description(words,player,entry));
        }))));
        if (slots) {
            buttons.add(button("resume", () -> selected(e -> {
                if(e.mode().equals("ADVENTURE")) {frame.openAdventure(this,e.id(),false); return;}
                frame.task(() -> service.load(session, e.id()), v -> {
                if (isShowing())
                    resume.accept(v);
                });
            })));
            buttons.add(button("deleteSave", () -> selected(e -> {
                if (JOptionPane.showConfirmDialog(this, t("confirmDelete"), t("deleteSave"),
                        JOptionPane.OK_CANCEL_OPTION) == 0)
                    frame.task(() -> {
                        if(e.mode().equals("ADVENTURE")) service.discardAdventure(session,e.id());
                        else service.discard(session,e.id());
                        return true;
                    }, v -> fetch());
            })));
        }
        buttons.add(button("replay", () -> selected(e -> {
            if(e.mode().equals("ADVENTURE")) {frame.openAdventure(this,e.id(),true); return;}
            frame.task(() -> service.replay(session, e.id()), a -> {
            if (isShowing())
                playback(a);
            });
        })));
        add(buttons, BorderLayout.SOUTH);
        revalidate();
        repaint();
    }
    private void selected(Consumer<GameDao.Entry> action) {
        var value = list.getSelectedValue();
        if (value != null)
            action.accept(value);
    }
    public void fetch() {
        int token = ++request, current = page;
        String text = search.getText(), mode = (String) modes.getSelectedItem(),
                state = (String) states.getSelectedItem();
        GameDao.HistoryFilter filter;
        try {
            filter=new GameDao.HistoryFilter(text,mode,state,(String)difficulty.getSelectedItem(),date(from),date(until));
        } catch (java.time.DateTimeException | IllegalArgumentException invalid) {
            count.setText(t("invalid"));
            return;
        }
        frame.task(() -> service.history(session, slots, filter, current), result -> {
            if (token != request || !isShowing())
                return;
            var entries=result.rows();
            rows.clear();
            rows.addAll(entries);
            if (!rows.isEmpty())
                list.setSelectedIndex(0);
            count.setText(t("page") + " " + (page + 1) + " · " + entries.size());
            previous.setEnabled(page > 0);
            next.setEnabled(result.next());
        });
    }

    private void field(JPanel row,String key,JComponent input) {
        var label=new JLabel(t(key));
        label.setLabelFor(input);
        row.add(label);
        row.add(input);
    }

    private static java.time.LocalDate date(JTextField input) {
        return DisplayFormat.parseDate(input.getText());
    }
    private void playback(GameRun.Archive a) {
        playback(a,()->{listing();fetch();});
    }
    void playback(GameRun.Archive a,Runnable exit) {
        stop();
        removeAll();
        GameRun.Replay[] replay = {new GameRun.Replay(a)};
        Board[] board = {replay[0].seek(0)};
        var canvas = new BoardCanvas(() -> board[0], words);
        replayCanvas = canvas;
        frame.replayAudio(true);
        canvas.motion(frame.motion());
        var surface = new JPanel(new GridBagLayout());
        surface.setBackground(canvas.getBackground());
        surface.add(canvas);
        add(new JScrollPane(surface));
        JLabel title = new JLabel(player + "   ·   " + t("mode." + a.header().mode()) + "   ·   "
                + t("state." + a.current().state()) + "   ·   " + a.header().id());
        add(title, BorderLayout.NORTH);
        JSlider step = new JSlider(0, a.moves().size(), 0);
        JLabel position = new JLabel("0 / " + a.moves().size());
        JComboBox<Double> speed = new JComboBox<>(new Double[]{0.5, 1.0, 2.0, 4.0});
        speed.setSelectedItem(1.0);
        timer = new Timer(20, null);
        double[] virtualMs = {0};
        long[] lastTick = {0};
        boolean[] ticking = {false};
        step.addChangeListener(e -> {
            if (seekWorker != null) {
                seekWorker.cancel(true);
                seekWorker = null;
            }
            int index = step.getValue();
            if (!ticking[0]) {
                timer.stop();
                virtualMs[0] = index == 0 ? 0 : a.moves().get(index - 1).atMs();
            }
            Runnable render = () -> {
                boolean singleForward = index == replay[0].cursor() + 1;
                board[0] = replay[0].seek(index);
                canvas.syncEffects(singleForward);
                canvas.repaint();
                String move = index == 0 ? "" : t("cmd." + a.moves().get(index - 1).kind());
                position.setText(index + " / " + a.moves().size() + "   " + move + "   "
                        + board[0].elapsedMillis() / 1000 + " s");
            };
            int cost = index < replay[0].cursor() ? index : index - replay[0].cursor();
            if (cost <= 32) {
                render.run();
                return;
            }
            seekWorker = new SwingWorker<>() {
                @Override
                protected GameRun.Replay doInBackground() {
                    var r = new GameRun.Replay(a);
                    r.seek(index);
                    return r;
                }
                @Override
                protected void done() {
                    if (this != seekWorker || isCancelled())
                        return;
                    try {
                        replay[0] = get();
                        render.run();
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    } catch (java.util.concurrent.ExecutionException ex) {
                        position.setText(t("gameError"));
                    }
                }
            };
            seekWorker.execute();
        });
        timer.addActionListener(e -> {
            long now = System.nanoTime();
            virtualMs[0] += (now - lastTick[0]) / 1_000_000.0 * (Double) speed.getSelectedItem();
            lastTick[0] = now;
            int i = step.getValue();
            while (i < a.moves().size() && a.moves().get(i).atMs() <= virtualMs[0])
                i++;
            ticking[0] = true;
            try {
                step.setValue(i);
            } finally {
                ticking[0] = false;
            }
            if (i == a.moves().size())
                timer.stop();
        });
        Runnable schedule = () -> {
            if (step.getValue() < a.moves().size() && !timer.isRunning()) {
                lastTick[0] = System.nanoTime();
                timer.start();
            }
        };
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.add(button("back", () -> {
            stop();
            frame.replayAudio(false);
            exit.run();
        }));
        controls.add(button("rewind", () -> {
            timer.stop();
            step.setValue(0);
        }));
        controls.add(button("prev", () -> {
            timer.stop();
            step.setValue(step.getValue() - 1);
        }));
        controls.add(button("next", () -> {
            timer.stop();
            step.setValue(step.getValue() + 1);
        }));
        controls.add(button("playReplay", schedule));
        controls.add(button("pause", () -> { timer.stop(); canvas.stopEffects(); }));
        controls.add(frame.motionButton());
        controls.add(frame.audioButton());
        controls.add(speed);
        controls.add(position);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(step, BorderLayout.NORTH);
        bottom.add(controls);
        add(bottom, BorderLayout.SOUTH);
        revalidate();
        repaint();
    }
    public void stop() {
        request++;
        if (replayCanvas != null) {
            replayCanvas.stopEffects();
            replayCanvas = null;
        }
        if (seekWorker != null) {
            seekWorker.cancel(true);
            seekWorker = null;
        }
        if (timer != null) {
            timer.stop();
            timer = null;
        }
    }

    void motion(Motion value) {
        if (replayCanvas != null) replayCanvas.motion(value);
    }
}
