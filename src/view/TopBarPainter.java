package view;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JComponent;

/**
 * Gold rule with a central diamond flourish beneath the screen title.
 */
final class TopBarPainter extends JComponent {

    TopBarPainter() {
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int y = 68;
        g2.setColor(new Color(112, 89, 52, 210));
        g2.drawLine(64, y, 584, y);
        g2.drawLine(696, y, 1216, y);
        g2.setColor(new Color(201, 164, 92, 45));
        g2.drawLine(64, y + 1, 584, y + 1);
        g2.drawLine(696, y + 1, 1216, y + 1);
        Ornaments.topFlourish(g2, 640, y);
        Ornaments.diamond(g2, 64, y, 2.2f, new Color(190, 154, 90, 210), null);
        Ornaments.diamond(g2, 1216, y, 2.2f, new Color(190, 154, 90, 210), null);
        g2.dispose();
    }
}
