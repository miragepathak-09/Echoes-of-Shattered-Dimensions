package model;

// Models a moving attack instance and its collision behavior.

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

public class Projectile extends GameEntity {
    public enum Kind { ORB, SHARD, CUBE, CRESCENT }

    private final int damage;
    private final boolean fromPlayer;
    private final Color coreColor;
    private final Kind kind;
    private double lifeSeconds;
    private double rotation;
    private final double spin;

    public Projectile(
            double x,
            double y,
            double vx,
            double vy,
            int damage,
            boolean fromPlayer,
            Color coreColor,
            double radius) {
        this(x, y, vx, vy, damage, fromPlayer, coreColor, radius, Kind.ORB, 2.6, 0.0, 0.0);
    }

    public Projectile(
            double x,
            double y,
            double vx,
            double vy,
            int damage,
            boolean fromPlayer,
            Color coreColor,
            double radius,
            Kind kind,
            double lifeSeconds,
            double rotation,
            double spin) {
        super(x, y, radius);
        setVx(vx);
        setVy(vy);
        this.damage = Math.max(1, damage);
        this.fromPlayer = fromPlayer;
        this.coreColor = coreColor != null ? coreColor : new Color(220, 80, 80);
        this.kind = kind != null ? kind : Kind.ORB;
        this.lifeSeconds = Double.isFinite(lifeSeconds) ? Math.max(0.15, lifeSeconds) : 2.6;
        this.rotation = rotation;
        this.spin = spin;
    }

    public int getDamage() { return damage; }
    public boolean isFromPlayer() { return fromPlayer; }
    public Kind getKind() { return kind; }
    public Color getCoreColor() { return coreColor; }

    @Override
    public void update(double dt) {
        if (!isActive() || !Double.isFinite(dt) || dt <= 0) return;
        setX(getX() + getVx() * dt);
        setY(getY() + getVy() * dt);
        rotation += spin * dt;
        lifeSeconds -= dt;
        if (lifeSeconds <= 0) {
            setActive(false);
        }
    }

    @Override
    public void render(Graphics2D g2) {
        if (!isActive()) return;
        double x = getX();
        double y = getY();
        double r = getRadius();
        Color c = coreColor;
        Color hot = new Color(255, 246, 240);

        switch (kind) {
            case SHARD -> {
                double ang = Math.atan2(getVy(), getVx());
                AffineTransform old = g2.getTransform();
                g2.translate(x, y);
                g2.rotate(ang);
                g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 60));
                g2.fill(new Ellipse2D.Double(-r * 2.2, -r * 1.5, r * 4.4, r * 3.0));
                Path2D shard = new Path2D.Double();
                shard.moveTo(r * 2.0, 0);
                shard.lineTo(-r * 0.6, -r * 0.82);
                shard.lineTo(-r * 1.5, 0);
                shard.lineTo(-r * 0.6, r * 0.82);
                shard.closePath();
                g2.setColor(c);
                g2.fill(shard);
                g2.setColor(hot);
                g2.setStroke(new BasicStroke(1.4f));
                g2.draw(shard);
                g2.setTransform(old);
            }
            case CUBE -> {
                AffineTransform old = g2.getTransform();
                g2.translate(x, y);
                g2.rotate(rotation);
                g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 55));
                g2.fill(new Ellipse2D.Double(-r * 2.0, -r * 2.0, r * 4.0, r * 4.0));
                g2.setColor(new Color(18, 24, 40, 235));
                g2.fillRect((int) -r, (int) -r, (int) (r * 2), (int) (r * 2));
                g2.setColor(c);
                g2.setStroke(new BasicStroke(2.0f));
                g2.drawRect((int) -r, (int) -r, (int) (r * 2), (int) (r * 2));
                g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 150));
                g2.drawRect((int) (-r * 0.55), (int) (-r * 0.55), (int) (r * 1.1), (int) (r * 1.1));
                g2.setColor(hot);
                g2.fillOval(-2, -2, 4, 4);
                g2.setTransform(old);
            }
            case CRESCENT -> {
                double ang = Math.atan2(getVy(), getVx());
                AffineTransform old = g2.getTransform();
                g2.translate(x, y);
                g2.rotate(ang);
                Path2D wave = new Path2D.Double();
                wave.moveTo(-r * 1.2, -r * 1.7);
                wave.quadTo(r * 1.6, 0, -r * 1.2, r * 1.7);
                wave.quadTo(r * 0.2, 0, -r * 1.2, -r * 1.7);
                wave.closePath();
                g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 95));
                g2.fill(new Ellipse2D.Double(-r * 2.3, -r * 1.7, r * 3.6, r * 3.4));
                g2.setColor(c);
                g2.fill(wave);
                g2.setColor(new Color(255, 250, 244, 230));
                g2.setStroke(new BasicStroke(1.6f));
                g2.draw(wave);
                g2.setTransform(old);
            }
            default -> {
                g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 70));
                g2.fill(new Ellipse2D.Double(x - r * 1.9, y - r * 1.9, r * 3.8, r * 3.8));
                g2.setColor(c);
                g2.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
                g2.setColor(hot);
                g2.fill(new Ellipse2D.Double(x - r * 0.45, y - r * 0.45, r * 0.9, r * 0.9));
            }
        }
    }
}
