package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JComponent;

/**
 * Long thin arrow used next to "BACK TO LOGIN".
 */
final class ArrowGlyph extends JComponent {

    ArrowGlyph() {
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(185, 169, 135));
        g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int cy = getHeight() / 2;
        g2.drawLine(3, cy, 46, cy);
        g2.drawLine(3, cy, 13, cy - 6);
        g2.drawLine(3, cy, 13, cy + 6);
        g2.dispose();
    }
}
