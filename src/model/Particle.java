package model;

// Represents a short-lived visual effect particle.

import java.awt.Color;
import java.awt.Graphics2D;

public class Particle {
    public double x;
    public double y;
    public double vx;
    public double vy;
    public double life;
    public double maxLife;
    public double size;
    public Color color;

    public Particle(double x, double y, double vx, double vy, double maxLife, double size, Color color) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.life = maxLife;
        this.maxLife = Math.max(0.05, maxLife);
        this.size = size;
        this.color = color;
    }

    public boolean update(double dt) {
        x += vx * dt;
        y += vy * dt;
        vx *= 0.94;
        vy *= 0.94;
        life -= dt;
        return life > 0;
    }

    public void render(Graphics2D g2) {
        int alpha = (int) Math.max(0, Math.min(255, (life / maxLife) * 230));
        if (alpha <= 2) return;
        g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha));
        int d = Math.max(1, (int) Math.round(size));
        g2.fillOval((int) Math.round(x - d * 0.5), (int) Math.round(y - d * 0.5), d, d);
    }
}
