package com.minefield.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;

/** Tokens for application surfaces, controls, typography and game feedback. */
public final class GameStyle {
    static final int SMALL = 6, GAP = 12, INSET = 20;

    private GameStyle() {}

    /** Nạp tài nguyên trước EDT để các lần vẽ sau chỉ đọc cache. */
    public static void preload() {
        GameArt.preload();
    }

    /** Cài giao diện miễn phí khi mở desktop và giao diện đã chọn khi đổi cài đặt. */
    public static void install(boolean light, boolean dusk) {
        if (light) FlatLightLaf.setup();
        else FlatDarkLaf.setup();
        var defaults = UIManager.getLookAndFeelDefaults();
        Color background = dusk ? color(0x211b2c, 0xf9efec) : color(0x111b2b, 0xf0f4f8);
        Color surface = dusk ? color(0x30243c, 0xfff9f5) : color(0x1a293d, 0xffffff);
        Color text = dusk ? color(0xffece4, 0x412733) : color(0xecf3fa, 0x162a40);
        Color border = dusk ? color(0x65516d, 0xd7bdb9) : color(0x40546d, 0xb7c6d6);
        Color accent = dusk ? color(0xfcb586, 0x983d3b) : color(0x79e2c9, 0x14685f);
        for (String key : new String[]{"Panel.background", "OptionPane.background", "TabbedPane.background",
                "ScrollPane.background", "Viewport.background"}) defaults.put(key, new ColorUIResource(background));
        for (String key : new String[]{"TextField.background", "TextArea.background", "PasswordField.background",
                "ComboBox.background", "List.background", "Table.background", "TableHeader.background",
                "Button.background", "PopupMenu.background"}) defaults.put(key, new ColorUIResource(surface));
        for (String key : new String[]{"Label.foreground", "Button.foreground", "Table.foreground",
                "TableHeader.foreground", "List.foreground", "TextField.foreground", "TextArea.foreground",
                "PasswordField.foreground", "ComboBox.foreground", "TabbedPane.foreground"})
            defaults.put(key, new ColorUIResource(text));
        defaults.put("Component.borderColor", new ColorUIResource(border));
        defaults.put("Component.focusColor", new ColorUIResource(accent));
        defaults.put("TabbedPane.underlineColor", new ColorUIResource(accent));
        defaults.put("ProgressBar.foreground", new ColorUIResource(accent));
        defaults.put("Minefield.dusk", dusk);
        defaults.put("Component.arc", 10);
        defaults.put("Button.arc", 12);
        defaults.put("ProgressBar.arc", 12);
        defaults.put("Table.rowHeight", 30);
        defaults.put("Table.showHorizontalLines", true);
        defaults.put("Table.gridColor", new ColorUIResource(border));
        var font = defaults.getFont("defaultFont");
        if (font != null) defaults.put("defaultFont", new FontUIResource(font.deriveFont(14f)));
    }

    static boolean light() {
        return !FlatLaf.isLafDark();
    }

    static boolean installed() { return UIManager.getLookAndFeelDefaults().containsKey("Minefield.dusk"); }

    static Color color(int dark, int light) {
        return new Color(light() ? light : dark);
    }

    static Color accent(boolean dusk) {
        return dusk ? color(0xfcb586, 0x983d3b) : color(0x79e2c9, 0x14685f);
    }

    static boolean dusk() { return UIManager.getBoolean("Minefield.dusk"); }

    static Color gold() { return color(0xffd68c, 0x814b0b); }
    static Color danger() { return color(0xffa4ac, 0xa51d3e); }
    static Color muted() { return color(0xa9bacf, 0x4d6074); }

    static JLabel heading(JLabel label, float size) {
        label.setFont(label.getFont().deriveFont(Font.BOLD, size));
        return label;
    }

    static void card(JPanel panel) {
        panel.putClientProperty("FlatLaf.style", "background: $Table.background");
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(color(0x40546d, 0xb7c6d6)),
                BorderFactory.createEmptyBorder(GAP, INSET, GAP, INSET)));
    }

    static JScrollPane pageScroll(Component content) {
        var scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(INSET);
        scroll.getHorizontalScrollBar().setUnitIncrement(INSET);
        return scroll;
    }

    static void primary(JComponent button) {
        button.putClientProperty(FlatClientProperties.BUTTON_TYPE, "roundRect");
        button.putClientProperty(FlatClientProperties.MINIMUM_HEIGHT, 36);
    }
}
