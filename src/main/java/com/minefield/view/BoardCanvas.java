package com.minefield.view;

import com.minefield.controller.GameController;
import com.minefield.controller.GameController.Action;
import com.minefield.engine.Board;
import com.minefield.service.AccountService.Motion;
import com.minefield.view.MotionEffects.Cue;
import java.awt.*;
import java.awt.event.*;
import java.util.BitSet;
import java.util.EnumMap;
import java.util.ResourceBundle;
import javax.swing.*;

/**
 * Mặt vẽ Java 2D dùng chung cho chuột và bàn phím, đặt trong JScrollPane khi
 * bàn lớn.
 */
public final class BoardCanvas extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final Color[][] INK = {
        {new Color(0x91d7ff), new Color(0xa2e8ab), new Color(0xffb4a5), new Color(0xd9b4ff),
                new Color(0xffca8a), new Color(0xa5efe1), Color.WHITE, new Color(0xc3cbd4)},
        {new Color(0x135787), new Color(0x206043), new Color(0x9a2a2f), new Color(0x65408d),
                new Color(0x754313), new Color(0x13605b), new Color(0x233243), new Color(0x465b70)}
    };
    private final java.util.function.Supplier<Board> source;
    private final ResourceBundle words;
    private final MotionEffects effects = new MotionEffects(this);
    private Board.Face[] faces;
    private Board.State observedState;
    private Motion motion = Motion.FULL;
    private com.minefield.engine.solver.Solver.Result analysis;
    private int highlight = -1;
    public void analysis(com.minefield.engine.solver.Solver.Result result, int cell) {
        analysis = result;
        highlight = cell;
        repaint();
    }

    private int cursorRow;
    private int cursorCol;
    private int size = 32;
    private int hoverRow = -1, hoverCol = -1;
    private final GameController controller;

    public BoardCanvas(GameController controller, ResourceBundle words) {
        this(controller::board, words, controller);
    }

    public BoardCanvas(java.util.function.Supplier<Board> source, ResourceBundle words) {
        this(source, words, null);
    }

    private BoardCanvas(java.util.function.Supplier<Board> source, ResourceBundle words,
            GameController controller) {
        this.source = source;
        this.words = words;
        this.controller=controller;
        syncEffects(false);
        setOpaque(true);
        setFocusable(true);
        getAccessibleContext().setAccessibleName(words.getString("board"));
        if (controller == null)
            return;
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent event) {
                hoverRow = -1;
                hoverCol = -1;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent event) {
                int row = event.getY() / size, col = event.getX() / size;
                if (row >= board().config().rows() || col >= board().config().cols())
                    return;
                requestFocusInWindow();
                cursorRow = row;
                cursorCol = col;
                if (SwingUtilities.isLeftMouseButton(event))
                    controller.act(Action.OPEN, cursorRow, cursorCol);
                if (SwingUtilities.isRightMouseButton(event))
                    controller.act(Action.MARK, cursorRow, cursorCol);
                if (SwingUtilities.isMiddleMouseButton(event))
                    controller.act(Action.CHORD, cursorRow, cursorCol);
            }
        });
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                int row = event.getY() / size, col = event.getX() / size;
                if (row != hoverRow || col != hoverCol) {
                    hoverRow = row;
                    hoverCol = col;
                    repaint();
                }
            }
        });
        controls(com.minefield.model.ControlSettings.DEFAULT);
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                repaint();
            }
            @Override
            public void focusLost(FocusEvent e) {
                repaint();
            }
        });
    }

    private Board board() {
        return source.get();
    }

    void motion(Motion value) {
        motion = value;
        effects.mode(value);
        syncEffects(false);
    }

    /** So sánh mặt ô công khai sau lệnh đã áp dụng. Load/seek tạo mốc tĩnh mới. */
    void syncEffects(boolean animate) {
        if (motion == Motion.OFF) return;
        var board = board();
        int rows = board.config().rows(), columns = board.config().cols();
        if (faces == null || faces.length != rows * columns) {
            faces = new Board.Face[rows * columns];
            animate = false;
        }
        var state = board.state();
        animate &= state != Board.State.PAUSED && state != Board.State.ABANDONED;
        var batch = new EnumMap<Cue, BitSet>(Cue.class);
        for (int cell = 0; cell < faces.length; cell++) {
            var face = board.face(cell / columns, cell % columns);
            if (animate && faces[cell] != face) {
                Cue cue = switch (face) {
                    case OPEN -> Cue.OPEN;
                    case FLAG -> Cue.FLAG;
                    case EXPLODED -> Cue.BLAST;
                    default -> faces[cell] == Board.Face.FLAG ? Cue.UNFLAG : null;
                };
                if (cue != null) MotionEffects.add(batch, cue, cell);
            }
            faces[cell] = face;
        }
        Cue outcome = state == observedState ? null : switch (state) {
            case WON -> Cue.WIN;
            case LOST -> Cue.LOSS;
            default -> null;
        };
        observedState = state;
        if (animate) effects.play(batch, outcome);
        else effects.clear();
    }

    void stopEffects() { effects.clear(); }

    boolean animating() { return effects.running(); }

    private void bind(String key, Runnable run) {
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, new AbstractAction() {
            private static final long serialVersionUID = 1L;
            @Override
            public void actionPerformed(ActionEvent event) {
                run.run();
            }
        });
    }

    void controls(com.minefield.model.ControlSettings settings) {
        getInputMap(WHEN_FOCUSED).clear();
        getActionMap().clear();
        var movement=settings.movement();
        if(movement!=com.minefield.model.ControlSettings.Movement.WASD) {
            bind("LEFT",()->moveCursor(0,-1)); bind("RIGHT",()->moveCursor(0,1));
            bind("UP",()->moveCursor(-1,0)); bind("DOWN",()->moveCursor(1,0));
        }
        if(movement!=com.minefield.model.ControlSettings.Movement.ARROWS) {
            bind("A",()->moveCursor(0,-1)); bind("D",()->moveCursor(0,1));
            bind("W",()->moveCursor(-1,0)); bind("S",()->moveCursor(1,0));
        }
        bind(settings.open(),()->controller.act(Action.OPEN,cursorRow,cursorCol));
        bind(settings.chord(),()->controller.act(Action.CHORD,cursorRow,cursorCol));
        bind(settings.flag(),()->controller.act(Action.MARK,cursorRow,cursorCol));
        bind(settings.pause(),controller::togglePause);
    }

    private void moveCursor(int dy, int dx) {
        cursorRow = Math.max(0, Math.min(board().config().rows() - 1, cursorRow + dy));
        cursorCol = Math.max(0, Math.min(board().config().cols() - 1, cursorCol + dx));
        scrollRectToVisible(new Rectangle(cursorCol * size, cursorRow * size, size, size));
        repaint();
    }

    public void zoom(int pixels) {
        size = pixels;
        revalidate();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(board().config().cols() * size, board().config().rows() * size);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setColor(GameStyle.color(0x101a28, 0xe1e9f1));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setFont(getFont().deriveFont(Font.BOLD, size * 0.55f));
            if (board().state() == Board.State.PAUSED) {
                Rectangle visible = getVisibleRect();
                g.setColor(GameStyle.accent(GameStyle.dusk()));
                g.drawString(words.getString("state.PAUSED"), visible.x + 10, visible.y + 30);
                return;
            }
            Rectangle clip = g.getClipBounds();
            long now = effects.now();
            for (int row = Math.max(0, clip.y / size); row < Math.min(board().config().rows(),
                    1 + (clip.y + clip.height) / size); row++) {
                for (int col = Math.max(0, clip.x / size); col < Math.min(board().config().cols(),
                        1 + (clip.x + clip.width) / size); col++) {
                    tile(g, row, col, now);
                }
            }
            effects.outcome(g, getVisibleRect(), now);
        } finally {
            g.dispose();
        }
    }

    private void tile(Graphics2D g, int row, int col, long now) {
        int x = col * size, y = row * size;
        Board.Face face = board().face(row, col);
        Color accent = GameStyle.accent(GameStyle.dusk());
        g.setColor(switch (face) {
            case OPEN, MINE -> GameStyle.color(0x24374b, 0xf7fafc);
            case EXPLODED, WRONG_FLAG -> GameStyle.color(0x824357, 0xf3bcc5);
            default -> GameStyle.color(0x34605f, 0xaacdc8);
        });
        g.fillRoundRect(x + 1, y + 1, size - 2, size - 2, 6, 6);
        int cell = row * board().config().cols() + col;
        effects.tile(g, cell, x, y, size, now);
        int clue = face == Board.Face.OPEN ? board().clue(row, col) : -1;
        String icon = switch (face) {
            case FLAG -> "flag";
            case WRONG_FLAG -> "wrong";
            case MINE, EXPLODED -> "mine";
            default -> null;
        };
        if (icon != null) {
            int pad = Math.max(2, size / 7);
            GameArt.symbol(g, icon, x + pad, y + pad, size - 2 * pad);
        } else if (face == Board.Face.QUESTION || clue > 0) {
            String symbol = clue > 0 ? Integer.toString(clue) : "?";
            g.setColor(clue > 0 ? INK[GameStyle.light() ? 1 : 0][clue - 1]
                    : GameStyle.color(0xffffff, 0x162a40));
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(symbol, x + (size - metrics.stringWidth(symbol)) / 2,
                    y + (size - metrics.getHeight()) / 2 + metrics.getAscent());
        }
        if (analysis != null && analysis.cells().containsKey(cell)) {
            var f = analysis.cells().get(cell);
            g.setColor(f.proof() == 0 ? accent : f.proof() == 1 ? GameStyle.danger()
                    : GameStyle.color(0xffffff, 0x162a40));
            Font previous = g.getFont();
            g.setFont(previous.deriveFont(Font.BOLD, Math.max(9, size * 0.27f)));
            String percent = (f.reason() == com.minefield.engine.solver.Solver.Reason.ESTIMATE ? "~" : "")
                    + com.minefield.engine.solver.Solver.percent(f) + "%";
            g.drawString(percent, x + 3, y + size - 4);
            g.setFont(previous);
        }
        if (cell == highlight) {
            g.setColor(GameStyle.gold());
            g.setStroke(new BasicStroke(3));
            g.drawRoundRect(x + 3, y + 3, size - 7, size - 7, 7, 7);
            g.setStroke(new BasicStroke(1));
        }
        if (hasFocus() && row == cursorRow && col == cursorCol || row == hoverRow && col == hoverCol) {
            g.setColor(accent);
            g.drawRoundRect(x + 2, y + 2, size - 5, size - 5, 5, 5);
        }
    }
}
