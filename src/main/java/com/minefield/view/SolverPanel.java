package com.minefield.view;

import com.minefield.controller.GameController;
import com.minefield.engine.*;
import com.minefield.engine.modes.Challenges;
import com.minefield.engine.solver.*;
import com.minefield.service.GameService;
import java.awt.*;
import java.text.MessageFormat;
import java.util.ResourceBundle;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import javax.swing.*;

/**
 * Gợi ý và Auto Solver. Worker chỉ nhận Observation; EDT kiểm lại revision
 * trước khi áp kết quả.
 */
public final class SolverPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final GameController controller;
    private final BoardCanvas canvas;
    private final ResourceBundle words;
    private final Runnable changed;
    private final JLabel explanation = new JLabel(" ");
    private final JCheckBox guesses;
    private final JComboBox<Integer> speed = new JComboBox<>(new Integer[]{200, 600, 1200, 2000});
    private SwingWorker<Solver.Result, Void> worker;
    private final Timer next;
    private boolean auto;
    private boolean autoUnlocked;

    public SolverPanel(GameController controller, BoardCanvas canvas, ResourceBundle words, Runnable changed,
            java.util.function.Consumer<Runnable> payDailyAuto) {
        super(new BorderLayout());
        this.controller = controller;
        this.canvas = canvas;
        this.words = words;
        this.changed = changed;
        guesses = new JCheckBox(t("allowGuess"));
        GameMode mode = controller.run().header().mode();
        int defaultDelay = mode == GameMode.DAILY ? 200 : 600;
        speed.setSelectedItem(defaultDelay);
        speed.setRenderer((list,value,index,selected,focus)->new DefaultListCellRenderer()
                .getListCellRendererComponent(list,value==null?"":DisplayFormat.seconds(value.longValue()),
                        index,selected,focus));
        next = new Timer(defaultDelay, e -> analyze(true));
        next.setRepeats(false);
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        JButton hint = button("hint", () -> {
            stop();
            analyze(false);
        });
        hint.setToolTipText(t("hintRank"));
        bar.add(hint);
        JPanel options = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        if (mode == GameMode.TRAINING || mode == GameMode.DAILY) {
            bar.add(button("stepSolver", () -> {
                stop();
                analyze(true);
            }));
            bar.add(button("autoSolver", () -> startAuto(mode,payDailyAuto)));
            bar.add(button("pauseSolver", this::stop));
            if (mode == GameMode.TRAINING) options.add(guesses);
            options.add(new JLabel(t("delay")));
            options.add(speed);
        }
        bar.add(button("cancelSolver", () -> {
            stop();
            canvas.analysis(null, -1);
            explanation.setText(t("cancelled"));
        }));
        JPanel controls = new JPanel(new BorderLayout(0, 2));
        controls.add(bar, BorderLayout.NORTH);
        if (options.getComponentCount() > 0) controls.add(options, BorderLayout.SOUTH);
        add(controls, BorderLayout.NORTH);
        add(explanation);
    }
    private String t(String k) {
        return words.getString(k);
    }

    private void startAuto(GameMode mode,java.util.function.Consumer<Runnable> payDailyAuto) {
        stop();
        if (controller.board().state()!=Board.State.PLAYING) {
            explanation.setText(t("needOpen"));
            return;
        }
        Runnable start=()->{
            autoUnlocked=true;
            auto=true;
            analyze(true);
        };
        if (mode!=GameMode.DAILY || autoUnlocked) {
            start.run();
            return;
        }
        String confirmation=MessageFormat.format(t("daily.autoConfirm"),GameService.Writer.dailyAutoCost());
        if(JOptionPane.showConfirmDialog(this,confirmation,t("autoSolver"),JOptionPane.OK_CANCEL_OPTION)
                ==JOptionPane.OK_OPTION) payDailyAuto.accept(start);
    }
    private JButton button(String key, Runnable run) {
        var b = new JButton(t(key));
        b.addActionListener(e -> run.run());
        return b;
    }

    public void stop() {
        auto = false;
        next.stop();
        if (worker != null) {
            worker.cancel(true);
            worker = null;
        }
    }
    public void invalidateAnalysis() {
        stop();
        canvas.analysis(null, -1);
        explanation.setText(" ");
    }

    private void analyze(boolean apply) {
        var run = controller.run();
        if (run.board().state() != Board.State.PLAYING) {
            stop();
            explanation.setText(t("needOpen"));
            return;
        }
        var obs = run.board().observe();
        boolean allow = run.header().mode() == GameMode.TRAINING && guesses.isSelected();
        boolean continuous = auto;
        if (!controller.command(GameRun.Command.HINT, -1, -1)) {
            stop();
            return;
        }
        auto = continuous;
        int revision = run.size();
        explanation.setText(t("analyzing"));
        worker = new SwingWorker<>() {
            @Override
            protected Solver.Result doInBackground() {
                return Solver.analyze(obs, Solver.Limits.interactive(), true, this::isCancelled);
            }
            @Override
            protected void done() {
                if (worker != this || isCancelled() || !isShowing() || run != controller.run()
                        || run.size() != revision)
                    return;
                worker = null;
                try {
                    var result = get();
                    if (result.contradiction()) {
                        stop();
                        explanation.setText(t("contradiction"));
                        return;
                    }
                    var choice = result.next(obs, allow || !apply);
                    int highlight = choice.map(Solver.Finding::cell).orElse(-1);
                    canvas.analysis(result, highlight);
                    if (choice.isEmpty()) {
                        stop();
                        explanation.setText(t(result.limited() ? "limited" : "stuck"));
                        return;
                    }
                    var finding = choice.get();
                    String kind = finding.proof() == 0
                            ? t("safeCell")
                            : finding.proof() == 1 ? t("mineCell") : t("riskCell");
                    String witness = finding.witness() < 0 ? "" : " " + coordinates(finding.witness(), obs.cols());
                    if (finding.other() >= 0)
                        witness += " / " + coordinates(finding.other(), obs.cols());
                    String reason = t("proof." + finding.reason()) + witness;
                    String msg = MessageFormat.format(t("deduction"), coordinates(finding.cell(), obs.cols()),
                            kind, Solver.percent(finding).replace("<", "&lt;"), reason);
                    if (result.flagConflict())
                        msg += " " + t("flagConflict");
                    if (apply && (finding.certain() || allow)) {
                        boolean keep = auto;
                        if (Challenges.perform(run, finding, allow)) {
                            changed.run();
                            auto = keep;
                        } else
                            stop();
                        canvas.analysis(null, highlight);
                    }
                    explanation.setText("<html>" + msg + "</html>");
                    if (auto && run.board().state() == Board.State.PLAYING) {
                        next.setInitialDelay((Integer) speed.getSelectedItem());
                        next.restart();
                    }
                } catch (CancellationException ignored) {
                    stop();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    stop();
                } catch (ExecutionException ex) {
                    stop();
                    explanation.setText(t("analysisError"));
                }
            }
        };
        worker.execute();
    }
    private static String coordinates(int i, int cols) {
        return "(" + (i / cols + 1) + ", " + (i % cols + 1) + ")";
    }
}
