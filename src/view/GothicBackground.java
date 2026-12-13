package view;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.Random;
import javax.imageio.ImageIO;
import javax.swing.JPanel;

/**
 * Backdrop: existing cathedral artwork plus code-drawn crimson grading, embers and vignette.
 */
final class GothicBackground extends JPanel {

    private static final String PHOTO = "/images/Gothic_cathedral_ruins_and_red_fec627ba_2K.jpg";
    private final BufferedImage photo;

    GothicBackground() {
        setOpaque(true);
        setBackground(Theme.VOID);
        BufferedImage img = null;
        try (InputStream in = getClass().getResourceAsStream(PHOTO)) {
            if (in != null) {
                img = ImageIO.read(in);
            }
        } catch (Exception ignored) {
            // gradient-only fallback
        }
        photo = img;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int w = getWidth();
        int h = getHeight();

        g2.setPaint(new GradientPaint(0, 0, new Color(9, 6, 7), 0, h, new Color(4, 3, 3)));
        g2.fillRect(0, 0, w, h);

        if (photo != null) {
            double scale = Math.max((double) w / photo.getWidth(), (double) h / photo.getHeight());
            int iw = (int) Math.ceil(photo.getWidth() * scale);
            int ih = (int) Math.ceil(photo.getHeight() * scale);
            g2.drawImage(photo, (w - iw) / 2, (h - ih) / 2, iw, ih, null);
        }

        g2.setPaint(new LinearGradientPaint(0f, 0f, 0f, h, new float[]{0f, 0.28f, 0.62f, 1f},
                new Color[]{
                    new Color(4, 3, 4, 190),
                    new Color(10, 6, 7, 70),
                    new Color(8, 5, 6, 80),
                    new Color(2, 2, 2, 215)
                }));
        g2.fillRect(0, 0, w, h);

        glow(g2, w * 0.87f, h * 0.16f, 430f, new Color(166, 34, 27, 70));
        glow(g2, w * 0.74f, h * 1.04f, 520f, new Color(126, 28, 12, 80));
        embers(g2, w, h);

        RadialGradientPaint vignette = new RadialGradientPaint(
                new Point2D.Float(w / 2f, h / 2f), Math.max(w, h) * 0.72f,
                new float[]{0.5f, 1f},
                new Color[]{new Color(0, 0, 0, 0), new Color(0, 0, 0, 175)});
        g2.setPaint(vignette);
        g2.fillRect(0, 0, w, h);
        g2.dispose();
    }

    private static void glow(Graphics2D g2, float cx, float cy, float r, Color color) {
        RadialGradientPaint p = new RadialGradientPaint(new Point2D.Float(cx, cy), r,
                new float[]{0f, 1f},
                new Color[]{color, new Color(color.getRed(), color.getGreen(), color.getBlue(), 0)});
        g2.setPaint(p);
        g2.fill(new Rectangle2D.Float(cx - r, cy - r, r * 2, r * 2));
    }

    private static void embers(Graphics2D g2, int w, int h) {
        Random rnd = new Random(2026);
        for (int i = 0; i < 120; i++) {
            float x = rnd.nextFloat() * w;
            float y = h * (0.5f + 0.5f * (float) Math.pow(rnd.nextFloat(), 1.5));
            float size = 0.8f + rnd.nextFloat() * 2.4f;
            int alpha = 25 + rnd.nextInt(120);
            g2.setColor(new Color(255, 96 + rnd.nextInt(60), 44, alpha));
            g2.fill(new Ellipse2D.Float(x, y, size, size));
            if (size > 2.6f) {
                g2.setColor(new Color(255, 120, 50, 26));
                g2.fill(new Ellipse2D.Float(x - 6, y - 6, 14, 14));
            }
        }
    }
}
