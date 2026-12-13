package model;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;

public class Projectile extends GameEntity {
    private final int damage;
    private final boolean fromPlayer;
    private final Color coreColor;
    private double lifeSeconds = 2.6;

    public Projectile(
            double x,
            double y,
            double vx,
            double vy,
            int damage,
            boolean fromPlayer,
            Color coreColor,
            double radius) {
        super(x, y, radius);
        setVx(vx);
        setVy(vy);
        this.damage = Math.max(1, damage);
        this.fromPlayer = fromPlayer;
        this.coreColor = coreColor != null ? coreColor : new Color(220, 80, 80);
    }

    public int getDamage() { return damage; }
    public boolean isFromPlayer() { return fromPlayer; }

    @Override
    public void update(double dt) {
        if (!isActive()) return;
        setX(getX() + getVx() * dt);
        setY(getY() + getVy() * dt);
        lifeSeconds -= dt;
        if (lifeSeconds <= 0) {
            setActive(false);
        }
    }

    @Override
    public void render(Graphics2D g2) {
        if (!isActive()) return;
        double r = getRadius();

        g2.setColor(new Color(coreColor.getRed(), coreColor.getGreen(), coreColor.getBlue(), 80));
        g2.fill(new Ellipse2D.Double(getX() - r * 1.9, getY() - r * 1.9, r * 3.8, r * 3.8));

        g2.setColor(coreColor);
        g2.fill(new Ellipse2D.Double(getX() - r, getY() - r, r * 2, r * 2));

        g2.setColor(new Color(255, 240, 230));
        g2.fill(new Ellipse2D.Double(getX() - r * 0.45, getY() - r * 0.45, r * 0.9, r * 0.9));
    }
}
