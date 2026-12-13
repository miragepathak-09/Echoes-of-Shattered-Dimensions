package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Random;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.plaf.basic.BasicButtonUI;

/**
 * Double-framed button: crimson for the primary action, dark stone for secondary.
 */
final class GothicButtonUI extends BasicButtonUI {

    private final boolean crimson;

    GothicButtonUI(boolean crimson) {
        this.crimson = crimson;
    }

    @Override
    public void paint(Graphics g, JComponent c) {
        AbstractButton b = (AbstractButton) c;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = c.getWidth();
        int h = c.getHeight();

        boolean pressed = b.getModel().isPressed();
        boolean rollover = b.getModel().isRollover();

        Color top = crimson ? new Color(84, 20, 19) : new Color(34, 27, 19);
        Color bottom = crimson ? new Color(38, 8, 8) : new Color(13, 10, 8);
        if (pressed) {
            top = darken(top);
            bottom = darken(bottom);
        } else if (rollover) {
            top = lighten(top);
            bottom = lighten(bottom);
        }

        g2.setPaint(new GradientPaint(0, 2, top, 0, h - 2, bottom));
        g2.fillRect(2, 2, w - 4, h - 4);

        if (crimson) {
            Random rnd = new Random(17);
            g2.setStroke(new BasicStroke(0.8f));
            for (int i = 0; i < 26; i++) {
                int yy = 4 + rnd.nextInt(Math.max(1, h - 8));
                int x1 = 6 + rnd.nextInt(Math.max(1, w / 2));
                int x2 = Math.min(w - 6, x1 + 40 + rnd.nextInt(120));
                g2.setColor(new Color(150, 44, 34, 10 + rnd.nextInt(18)));
                g2.drawLine(x1, yy, x2, yy + rnd.nextInt(7) - 3);
            }
        } else {
            g2.setPaint(new GradientPaint(0, 0, new Color(255, 230, 190, 14), 0, h,
                    new Color(255, 230, 190, 0)));
            g2.fillRect(4, 4, w - 8, h / 2);
        }

        g2.setStroke(new BasicStroke(1f));
        g2.setColor(new Color(72, 56, 35, 220));
        g2.drawRect(1, 1, w - 3, h - 3);
        g2.setColor(new Color(166, 131, 77, 235));
        g2.drawRect(4, 4, w - 9, h - 9);
        g2.setColor(new Color(20, 15, 9, 190));
        g2.drawRect(5, 5, w - 11, h - 11);

        Ornaments.diamond(g2, 6, 6, 1.8f, new Color(196, 160, 96, 180), null);
        Ornaments.diamond(g2, w - 6, 6, 1.8f, new Color(196, 160, 96, 180), null);
        Ornaments.diamond(g2, 6, h - 6, 1.8f, new Color(196, 160, 96, 180), null);
        Ornaments.diamond(g2, w - 6, h - 6, 1.8f, new Color(196, 160, 96, 180), null);
        g2.dispose();

        super.paint(g, c);
    }

    private static Color lighten(Color c) {
        return new Color(Math.min(255, c.getRed() + 16),
                Math.min(255, c.getGreen() + 16),
                Math.min(255, c.getBlue() + 14), c.getAlpha());
    }

    private static Color darken(Color c) {
        return new Color(Math.max(0, c.getRed() - 12),
                Math.max(0, c.getGreen() - 9),
                Math.max(0, c.getBlue() - 7), c.getAlpha());
    }
}
