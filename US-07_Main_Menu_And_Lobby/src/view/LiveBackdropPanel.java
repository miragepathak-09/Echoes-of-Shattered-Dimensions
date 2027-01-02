package view;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * Animated backdrop panel used behind the lobby and menu screens.
 * Paints an optional parallax vista image, a darkening gradient overlay,
 * a slowly rotating tesseract outline and a field of drifting light particles
 * animated by a Swing timer.
 */
public class LiveBackdropPanel extends JPanel {
    private static final int PARTICLE_COUNT = 68;

    private final double[] px = new double[PARTICLE_COUNT];
    private final double[] py = new double[PARTICLE_COUNT];
    private final double[] pvx = new double[PARTICLE_COUNT];
    private final double[] pvy = new double[PARTICLE_COUNT];
    private final double[] psize = new double[PARTICLE_COUNT];
    private final double[] pphase = new double[PARTICLE_COUNT];

    private String vistaKey = "l1";
    private double timeSec = 0.0;
    private float overlayDarkness = 0.72f;
    private final Timer animTimer;

    public LiveBackdropPanel() {
        this("l1", 0.72f);
    }

    public LiveBackdropPanel(String vistaKey, float overlayDarkness) {
        this.vistaKey = vistaKey;
        this.overlayDarkness = overlayDarkness;
        setOpaque(true);
        setBackground(ThemePalette.BG_OBSIDIAN);

        Random rng = new Random(vistaKey.hashCode() + 99L);
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            px[i] = rng.nextDouble();
            py[i] = rng.nextDouble();
            pvx[i] = (rng.nextDouble() - 0.5) * 0.025;
            pvy[i] = -0.02 - rng.nextDouble() * 0.055;
            psize[i] = 1.8 + rng.nextDouble() * 3.8;
            pphase[i] = rng.nextDouble() * Math.PI * 2.0;
        }

        // Advance and repaint the particle field about 30 times per second,
        // skipping the work entirely while the panel is not on screen.
        this.animTimer = new Timer(33, e -> {
            if (!isShowing()) return;
            double dt = 0.033;
            timeSec += dt;
            for (int i = 0; i < PARTICLE_COUNT; i++) {
                px[i] += pvx[i] * dt + Math.sin(timeSec * 1.3 + pphase[i]) * 0.0004;
                py[i] += pvy[i] * dt;
                if (py[i] < -0.04) {
                    py[i] = 1.04;
                    px[i] = (px[i] + 0.37) % 1.0;
                }
                if (px[i] < -0.03) px[i] += 1.06;
                if (px[i] > 1.03) px[i] -= 1.06;
            }
            repaint();
        });
        this.animTimer.start();
    }

    public void setVistaKey(String vistaKey) {
        this.vistaKey = vistaKey;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int w = getWidth();
        int h = getHeight();

        BufferedImage bg = AssetLoader.get("bg_" + vistaKey + ".png");
        if (bg != null) {
            int pad = 28;
            double shiftX = Math.sin(timeSec * 0.25) * 14.0;
            double shiftY = Math.cos(timeSec * 0.18) * 6.0;
            g2.drawImage(bg, (int) (-pad + shiftX), (int) (-pad + shiftY), w + pad * 2, h + pad * 2, null);
        } else {
            g2.setPaint(new GradientPaint(0, 0, new Color(20, 14, 22), 0, h, ThemePalette.BG_OBSIDIAN));
            g2.fillRect(0, 0, w, h);
        }

        int alpha = Math.max(80, Math.min(240, (int) (overlayDarkness * 255)));
        g2.setPaint(new GradientPaint(0, 0, new Color(10, 8, 14, alpha),
                0, h, new Color(9, 8, 12, Math.min(245, alpha + 22))));
        g2.fillRect(0, 0, w, h);

        drawAmbientTesseract(g2, w / 2.0, h / 2.0, Math.min(w, h) * 0.26);

        Color particleBase = switch (vistaKey) {
            case "l2" -> new Color(165, 130, 255);
            case "l3" -> new Color(130, 200, 255);
            case "l4" -> new Color(235, 72, 72);
            default -> new Color(245, 145, 75);
        };
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            double x = px[i] * w;
            double y = py[i] * h;
            double pulse = 0.45 + 0.55 * (0.5 + 0.5 * Math.sin(timeSec * 3.0 + pphase[i]));
            int a = (int) (pulse * 185);
            g2.setColor(new Color(particleBase.getRed(), particleBase.getGreen(), particleBase.getBlue(), a));
            g2.fill(new Ellipse2D.Double(x - psize[i] / 2.0, y - psize[i] / 2.0, psize[i], psize[i]));
        }

        g2.dispose();
    }

    private void drawAmbientTesseract(Graphics2D g2, double cx, double cy, double size) {
        var old = g2.getTransform();
        g2.translate(cx, cy);
        Color ringColor = switch (vistaKey) {
            case "l2" -> new Color(150, 110, 255, 38);
            case "l3" -> new Color(120, 195, 255, 55);
            case "l4" -> new Color(220, 62, 68, 42);
            default -> new Color(210, 120, 68, 34);
        };
        g2.setColor(ringColor);
        g2.setStroke(new BasicStroke(1.3f));
        g2.drawOval((int) -size, (int) -size, (int) (size * 2), (int) (size * 2));
        g2.rotate(timeSec * 0.14);
        double sq = size * 0.68;
        g2.drawRect((int) -sq, (int) -sq, (int) (sq * 2), (int) (sq * 2));
        g2.rotate(-timeSec * 0.28);
        double inner = size * 0.46;
        g2.drawRect((int) -inner, (int) -inner, (int) (inner * 2), (int) (inner * 2));
        g2.setTransform(old);
    }
}
