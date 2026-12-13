package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPasswordField;
import javax.swing.border.Border;
import javax.swing.text.JTextComponent;

/**
 * Squared gold field border with a left-hand glyph and placeholder text.
 */
final class FieldBorder implements Border {

    enum Glyph {
        USER, LOCK, QUESTION, SHIELD
    }

    private final Glyph glyph;
    private final String hint;

    FieldBorder(Glyph glyph, String hint) {
        this.glyph = glyph;
        this.hint = hint;
    }

    @Override
    public Insets getBorderInsets(Component c) {
        return new Insets(0, 48, 0, 14);
    }

    @Override
    public boolean isBorderOpaque() {
        return false;
    }

    @Override
    public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        boolean focus = c.hasFocus();
        g2.setColor(focus ? Theme.GOLD_BRIGHT : new Color(109, 88, 54));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRect(x, y, w - 1, h - 1);
        if (focus) {
            g2.setColor(new Color(201, 164, 92, 45));
            g2.drawRect(x + 1, y + 1, w - 3, h - 3);
        }

        float cx = x + 24;
        float cy = y + h / 2f;
        g2.setColor(new Color(179, 154, 106, 235));
        g2.setStroke(new BasicStroke(1.35f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        drawGlyph(g2, cx, cy);

        if (hint != null && isEmpty(c)) {
            g2.setFont(Theme.cormorant(19f));
            g2.setColor(Theme.PLACEHOLDER);
            FontMetrics fm = g2.getFontMetrics();
            int ty = (int) (y + (h + fm.getAscent() - fm.getDescent()) / 2f);
            g2.drawString(hint, x + 48, ty);
        }
        g2.dispose();
    }

    private void drawGlyph(Graphics2D g2, float cx, float cy) {
        switch (glyph) {
            case USER:
                g2.draw(new Ellipse2D.Float(cx - 4.2f, cy - 9f, 8.4f, 8.4f));
                g2.draw(new Arc2D.Float(cx - 9f, cy - 1f, 18f, 16f, 0, 180, Arc2D.OPEN));
                break;
            case LOCK:
                g2.draw(new RoundRectangle2D.Float(cx - 7f, cy - 1f, 14f, 11f, 2.5f, 2.5f));
                g2.draw(new Arc2D.Float(cx - 4f, cy - 9f, 8f, 10f, 0, 180, Arc2D.OPEN));
                g2.drawLine((int) (cx - 4), (int) (cy - 4), (int) (cx - 4), (int) (cy - 1));
                g2.drawLine((int) (cx + 4), (int) (cy - 4), (int) (cx + 4), (int) (cy - 1));
                g2.fill(new Ellipse2D.Float(cx - 1.2f, cy + 2f, 2.4f, 2.4f));
                g2.drawLine((int) cx, (int) (cy + 4), (int) cx, (int) (cy + 7));
                break;
            case QUESTION:
                g2.draw(new Ellipse2D.Float(cx - 9f, cy - 9f, 18f, 18f));
                Font qf = new Font("Georgia", Font.BOLD, 13);
                g2.setFont(qf);
                FontMetrics qfm = g2.getFontMetrics();
                g2.drawString("?", cx - qfm.stringWidth("?") / 2f,
                        cy + (qfm.getAscent() - qfm.getDescent()) / 2f);
                break;
            case SHIELD:
                Path2D.Float shield = new Path2D.Float();
                shield.moveTo(cx, cy - 9f);
                shield.lineTo(cx + 7.5f, cy - 6f);
                shield.lineTo(cx + 7.5f, cy + 1f);
                shield.quadTo(cx + 7.5f, cy + 7f, cx, cy + 10f);
                shield.quadTo(cx - 7.5f, cy + 7f, cx - 7.5f, cy + 1f);
                shield.lineTo(cx - 7.5f, cy - 6f);
                shield.closePath();
                g2.draw(shield);
                g2.drawLine((int) cx, (int) (cy - 4), (int) cx, (int) (cy + 3));
                g2.drawLine((int) (cx - 3.5f), (int) (cy - 0.5f), (int) (cx + 3.5f), (int) (cy - 0.5f));
                break;
            default:
                break;
        }
    }

    private static boolean isEmpty(Component c) {
        if (c instanceof JPasswordField) {
            return ((JPasswordField) c).getPassword().length == 0;
        }
        if (c instanceof JTextComponent) {
            return ((JTextComponent) c).getDocument().getLength() == 0;
        }
        return false;
    }
}
