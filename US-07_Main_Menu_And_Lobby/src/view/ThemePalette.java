package view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSlider;
import javax.swing.JTextField;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Central dark-fantasy theme for the Swing UI: colour constants, fallback-aware
 * font families and shared component styling helpers used across every panel
 * so buttons, inputs, sliders and cards look consistent.
 */
public final class ThemePalette {
    public static final Color BG_OBSIDIAN = new Color(9, 8, 12);
    public static final Color PANEL_DARK = new Color(15, 13, 20);
    public static final Color CARD_DARK = new Color(20, 17, 26, 232);
    public static final Color CARD_SOLID = new Color(20, 17, 26);
    public static final Color INPUT_BG = new Color(12, 10, 16);
    public static final Color BORDER_SUBTLE = new Color(64, 46, 54);
    public static final Color BORDER_GOLD = new Color(168, 136, 86);
    public static final Color CRIMSON = new Color(122, 26, 38);
    public static final Color CRIMSON_HOVER = new Color(158, 38, 52);
    public static final Color CRIMSON_BRIGHT = new Color(222, 78, 88);
    public static final Color GOLD = new Color(218, 182, 118);
    public static final Color TESSERACT_BLUE = new Color(138, 186, 255);
    public static final Color TEXT_PRIMARY = new Color(242, 234, 224);
    public static final Color TEXT_MUTED = new Color(156, 146, 146);
    public static final Color SUCCESS_GREEN = new Color(104, 206, 132);
    public static final Color ERROR_RED = new Color(232, 94, 94);

    public static final String DISPLAY_FONT_FAMILY = pickFont("Palatino Linotype", "Garamond", "Book Antiqua", Font.SERIF);
    public static final String UI_FONT_FAMILY = pickFont("Bahnschrift", "Segoe UI", "Trebuchet MS", Font.SANS_SERIF);

    public static final Font TITLE_SERIF = new Font(DISPLAY_FONT_FAMILY, Font.BOLD, 34);
    public static final Font SUBTITLE_SERIF = new Font(DISPLAY_FONT_FAMILY, Font.BOLD, 20);
    public static final Font LABEL_BOLD = new Font(UI_FONT_FAMILY, Font.BOLD, 11);
    public static final Font BODY_FONT = new Font(UI_FONT_FAMILY, Font.PLAIN, 13);

    private ThemePalette() {}

    private static String pickFont(String... candidates) {
        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String c : candidates) {
            if (available.contains(c)) return c;
        }
        return candidates[candidates.length - 1];
    }

    public static Font displayFont(int style, int size) {
        return new Font(DISPLAY_FONT_FAMILY, style, size);
    }

    public static Font uiFont(int style, int size) {
        return new Font(UI_FONT_FAMILY, style, size);
    }

    public static void stylePrimaryButton(JButton btn) {
        styleButton(btn, CRIMSON, CRIMSON_HOVER, new Color(192, 76, 86), TEXT_PRIMARY);
    }

    public static void styleSecondaryButton(JButton btn) {
        styleButton(btn, new Color(24, 20, 30), new Color(38, 32, 46), BORDER_SUBTLE, TEXT_PRIMARY);
    }

    public static void styleDangerButton(JButton btn) {
        styleButton(btn, new Color(68, 18, 24), new Color(118, 28, 38), new Color(155, 52, 62), TEXT_PRIMARY);
    }

    private static void styleButton(JButton btn, Color base, Color hover, Color border, Color fg) {
        btn.setBackground(base);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setFont(uiFont(Font.BOLD, 12));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border, 1),
                BorderFactory.createEmptyBorder(9, 16, 9, 16)
        ));
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (btn.isEnabled()) btn.setBackground(hover);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (btn.isEnabled()) btn.setBackground(base);
            }
        });
    }

    public static void styleInput(JTextField field) {
        field.setBackground(INPUT_BG);
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(TEXT_PRIMARY);
        field.setFont(BODY_FONT);
        field.setBorder(createInputBorder());
    }

    public static void stylePassword(JPasswordField field) {
        field.setBackground(INPUT_BG);
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(TEXT_PRIMARY);
        field.setFont(BODY_FONT);
        field.setBorder(createInputBorder());
    }

    public static void styleCombo(JComboBox<?> combo) {
        combo.setBackground(INPUT_BG);
        combo.setForeground(TEXT_PRIMARY);
        combo.setFont(BODY_FONT);
    }

    public static void styleCheckBox(JCheckBox cb) {
        cb.setOpaque(false);
        cb.setForeground(TEXT_MUTED);
        cb.setFont(uiFont(Font.PLAIN, 12));
        cb.setFocusPainted(false);
    }

    public static void styleSlider(JSlider slider) {
        slider.setOpaque(false);
        slider.setForeground(CRIMSON_BRIGHT);
        slider.setBackground(CARD_SOLID);
    }

    public static void styleCard(JPanel panel) {
        panel.setBackground(CARD_SOLID);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(18, 22, 18, 22)
        ));
    }

    public static void styleSectionLabel(JLabel lbl) {
        lbl.setForeground(TEXT_MUTED);
        lbl.setFont(LABEL_BOLD);
    }

    public static Border createInputBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)
        );
    }
}
