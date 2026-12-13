package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JComponent;

/**
 * Transparent overlay child that paints the card's frame, header rule and ornaments.
 * Added as child index 0 so it renders behind the card's labels and fields.
 */
final class OrnateCardOverlay extends JComponent {

    OrnateCardOverlay() {
        setOpaque(false);
        setFocusable(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();

        g2.setPaint(new GradientPaint(0, 0, new Color(13, 10, 9, 228), 0, h, new Color(6, 5, 4, 234)));
        g2.fillRect(0, 0, w, h);
        g2.setPaint(new GradientPaint(0, 0, new Color(44, 33, 22, 85), 0, 72, new Color(44, 33, 22, 0)));
        g2.fillRect(0, 0, w, 72);
        g2.setPaint(new GradientPaint(0, h - 90, new Color(0, 0, 0, 0), 0, h, new Color(58, 16, 12, 48)));
        g2.fillRect(0, h - 90, w, 90);

        g2.setStroke(new BasicStroke(1f));
        g2.setColor(new Color(92, 74, 46, 170));
        g2.drawRect(4, 4, w - 9, h - 9);
        g2.setColor(new Color(158, 127, 74, 205));
        g2.drawRect(9, 9, w - 19, h - 19);
        g2.setColor(new Color(120, 96, 58, 60));
        g2.drawRect(13, 13, w - 27, h - 27);

        Ornaments.corner(g2, 9, 9, 1, 1);
        Ornaments.corner(g2, w - 9, 9, -1, 1);
        Ornaments.corner(g2, 9, h - 9, 1, -1);
        Ornaments.corner(g2, w - 9, h - 9, -1, -1);

        g2.setColor(new Color(118, 94, 56, 200));
        g2.drawLine(30, 66, w - 30, 66);
        g2.setColor(new Color(40, 32, 22, 220));
        g2.drawLine(30, 67, w - 30, 67);

        Ornaments.compass(g2, 40, 34, 13);
        Ornaments.seal(g2, w - 40, 34, 10.5f);
        Ornaments.bottomFlourish(g2, w / 2f, h - 9);
        g2.dispose();
    }
}
