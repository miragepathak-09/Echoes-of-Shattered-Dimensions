package view;

import java.awt.Color;
import java.awt.Font;
import java.awt.font.TextAttribute;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Colours and fonts shared by the custom-painted login/registration UI.
 */
final class Theme {

    static final Color VOID = new Color(5, 4, 4);
    static final Color GOLD = new Color(201, 164, 92);
    static final Color GOLD_BRIGHT = new Color(224, 191, 128);
    static final Color GOLD_DIM = new Color(94, 74, 42);
    static final Color LABEL = new Color(184, 165, 128);
    static final Color TEXT = new Color(216, 203, 176);
    static final Color PLACEHOLDER = new Color(124, 110, 87);
    static final Color FIELD_BG = new Color(11, 9, 8);

    private static final Font CINZEL = load("Cinzel-Regular.ttf", Font.SERIF);
    private static final Font CORMORANT = load("CormorantGaramond-Regular.ttf", Font.SERIF);

    private Theme() {
    }

    static Font cinzel(float size) {
        return cinzel(size, 0.18);
    }

    static Font cinzel(float size, double tracking) {
        return spaced(CINZEL, size, tracking);
    }

    static Font cormorant(float size) {
        return CORMORANT.deriveFont(size);
    }

    static Font spaced(Font base, float size, double tracking) {
        Map<TextAttribute, Object> attrs = new HashMap<>();
        attrs.put(TextAttribute.TRACKING, tracking);
        return base.deriveFont(size).deriveFont(attrs);
    }

    private static Font load(String fileName, String fallbackFamily) {
        try (InputStream in = Theme.class.getResourceAsStream("/images/" + fileName)) {
            if (in != null) {
                return Font.createFont(Font.TRUETYPE_FONT, in);
            }
        } catch (Exception ignored) {
            // fall through to the system font
        }
        return new Font(fallbackFamily, Font.PLAIN, 12);
    }
}
