package model;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;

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
        g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha));
        g2.fill(new Ellipse2D.Double(x - size / 2.0, y - size / 2.0, size, size));
    }
}
