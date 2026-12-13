package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Java2D versions of the reference-art ornaments (frames, compass, seal, flourishes).
 */
final class Ornaments {

    private Ornaments() {
    }

    static void diamond(Graphics2D g2, float cx, float cy, float r, Color fill, Color outline) {
        Path2D.Float p = new Path2D.Float();
        p.moveTo(cx, cy - r);
        p.lineTo(cx + r, cy);
        p.lineTo(cx, cy + r);
        p.lineTo(cx - r, cy);
        p.closePath();
        if (fill != null) {
            g2.setColor(fill);
            g2.fill(p);
        }
        if (outline != null) {
            g2.setColor(outline);
            g2.setStroke(new BasicStroke(0.9f));
            g2.draw(p);
        }
    }

    /** L-bracket with a diamond on the corner. sx/sy point towards the card interior. */
    static void corner(Graphics2D g2, float x, float y, float sx, float sy) {
        Graphics2D g = (Graphics2D) g2.create();
        g.setStroke(new BasicStroke(1.05f));
        g.setColor(new Color(176, 143, 86, 195));
        g.drawLine((int) (x + sx * 7), (int) y, (int) (x + sx * 28), (int) y);
        g.drawLine((int) x, (int) (y + sy * 7), (int) x, (int) (y + sy * 28));
        g.setColor(new Color(120, 95, 56, 150));
        g.drawLine((int) (x + sx * 9), (int) (y + sy * 2), (int) (x + sx * 24), (int) (y + sy * 2));
        g.drawLine((int) (x + sx * 2), (int) (y + sy * 9), (int) (x + sx * 2), (int) (y + sy * 24));
        diamond(g, x, y, 4.6f, new Color(202, 166, 98, 235), new Color(42, 33, 20, 210));
        diamond(g, x + sx * 20, y, 2.1f, new Color(190, 154, 90, 190), null);
        diamond(g, x, y + sy * 20, 2.1f, new Color(190, 154, 90, 190), null);
        g.dispose();
    }

    static void compass(Graphics2D g2, float cx, float cy, float r) {
        Graphics2D g = (Graphics2D) g2.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(168, 143, 96, 235));
        g.setStroke(new BasicStroke(1.1f));
        g.draw(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
        g.setColor(new Color(140, 118, 78, 165));
        g.draw(new Ellipse2D.Float(cx - r + 4.5f, cy - r + 4.5f, r * 2 - 9, r * 2 - 9));
        g.setColor(new Color(190, 158, 100, 215));
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(i * 45);
            float len = (i % 2 == 0) ? r - 2.5f : r - 6.5f;
            g.drawLine((int) cx, (int) cy,
                    (int) (cx + Math.cos(a) * len), (int) (cy + Math.sin(a) * len));
        }
        g.setColor(new Color(214, 180, 118, 240));
        g.fill(new Ellipse2D.Float(cx - 2, cy - 2, 4, 4));
        g.dispose();
    }

    static void seal(Graphics2D g2, float cx, float cy, float r) {
        Graphics2D g = (Graphics2D) g2.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new RadialGradientPaint(cx, cy, r * 2.2f, new float[]{0f, 1f},
                new Color[]{new Color(150, 36, 34, 70), new Color(150, 36, 34, 0)}));
        g.fill(new Ellipse2D.Float(cx - r * 2.2f, cy - r * 2.2f, r * 4.4f, r * 4.4f));
        g.setColor(new Color(54, 10, 11, 235));
        g.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
        g.setColor(new Color(146, 48, 48, 230));
        g.setStroke(new BasicStroke(1.2f));
        g.draw(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
        g.setColor(new Color(113, 32, 33, 230));
        g.draw(new Ellipse2D.Float(cx - r + 3, cy - r + 3, r * 2 - 6, r * 2 - 6));

        g.setColor(new Color(186, 73, 70, 235));
        Path2D.Float star = new Path2D.Float();
        star.moveTo(cx, cy - r + 4);
        star.lineTo(cx + 2.2f, cy - 1.5f);
        star.lineTo(cx + r - 4, cy);
        star.lineTo(cx + 2.2f, cy + 1.5f);
        star.lineTo(cx, cy + r - 4);
        star.lineTo(cx - 2.2f, cy + 1.5f);
        star.lineTo(cx - r + 4, cy);
        star.lineTo(cx - 2.2f, cy - 1.5f);
        star.closePath();
        g.setStroke(new BasicStroke(1f));
        g.draw(star);
        g.setColor(new Color(198, 88, 82, 210));
        g.drawLine((int) (cx - 6), (int) (cy - 6), (int) (cx + 6), (int) (cy + 6));
        g.drawLine((int) (cx + 6), (int) (cy - 6), (int) (cx - 6), (int) (cy + 6));
        g.setColor(new Color(214, 120, 110, 220));
        g.fill(new Ellipse2D.Float(cx - 1.5f, cy - 1.5f, 3, 3));
        g.dispose();
    }

    static void topFlourish(Graphics2D g2, float cx, float cy) {
        Graphics2D g = (Graphics2D) g2.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setStroke(new BasicStroke(1.15f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(150, 120, 68, 225));
        for (int s = -1; s <= 1; s += 2) {
            Path2D.Float wing = new Path2D.Float();
            wing.moveTo(cx + s * 8, cy);
            wing.quadTo(cx + s * 24, cy - 10, cx + s * 44, cy - 4);
            wing.quadTo(cx + s * 30, cy + 5, cx + s * 8, cy + 2);
            g.draw(wing);
            g.drawLine((int) (cx + s * 8), (int) cy, (int) (cx + s * 44), (int) cy);
            diamond(g, cx + s * 44, cy, 2.4f, new Color(196, 160, 96, 230), null);
        }

        Path2D.Float core = new Path2D.Float();
        core.moveTo(cx, cy - 21);
        core.lineTo(cx + 6, cy - 5);
        core.lineTo(cx + 3, cy + 11);
        core.lineTo(cx, cy + 17);
        core.lineTo(cx - 3, cy + 11);
        core.lineTo(cx - 6, cy - 5);
        core.closePath();
        g.setColor(new Color(162, 130, 76, 240));
        g.draw(core);
        diamond(g, cx, cy, 9, null, new Color(176, 143, 86, 220));
        g.setColor(new Color(140, 112, 64, 200));
        g.drawLine((int) cx, (int) (cy - 21), (int) cx, (int) (cy - 30));
        g.drawLine((int) cx, (int) (cy + 17), (int) cx, (int) (cy + 26));
        diamond(g, cx, cy - 31, 2.2f, new Color(200, 164, 100, 220), null);
        diamond(g, cx, cy + 27, 2.2f, new Color(200, 164, 100, 220), null);
        diamond(g, cx, cy, 2.6f, new Color(214, 178, 112, 235), null);
        g.dispose();
    }

    static void bottomFlourish(Graphics2D g2, float cx, float cy) {
        Graphics2D g = (Graphics2D) g2.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setStroke(new BasicStroke(1f));
        g.setColor(new Color(140, 112, 64, 175));
        g.drawLine((int) (cx - 36), (int) cy, (int) (cx - 8), (int) cy);
        g.drawLine((int) (cx + 8), (int) cy, (int) (cx + 36), (int) cy);
        diamond(g, cx, cy, 4.4f, new Color(190, 154, 90, 225), new Color(60, 48, 28, 210));
        diamond(g, cx - 36, cy, 1.9f, new Color(180, 146, 86, 200), null);
        diamond(g, cx + 36, cy, 1.9f, new Color(180, 146, 86, 200), null);
        diamond(g, cx - 20, cy, 1.4f, new Color(160, 130, 76, 170), null);
        diamond(g, cx + 20, cy, 1.4f, new Color(160, 130, 76, 170), null);
        g.dispose();
    }
}
