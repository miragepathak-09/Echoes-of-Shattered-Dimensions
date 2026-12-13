package model;

import java.awt.geom.Rectangle2D;

public abstract class GameEntity implements Renderable {
    private double x;
    private double y;
    private double vx;
    private double vy;
    private double radius;
    private boolean active = true;

    protected GameEntity(double x, double y, double radius) {
        this.x = x;
        this.y = y;
        this.radius = Math.max(4.0, radius);
    }

    public double getX() { return x; }
    public void setX(double x) { this.x = x; }

    public double getY() { return y; }
    public void setY(double y) { this.y = y; }

    public double getVx() { return vx; }
    public void setVx(double vx) { this.vx = vx; }

    public double getVy() { return vy; }
    public void setVy(double vy) { this.vy = vy; }

    public double getRadius() { return radius; }
    public void setRadius(double radius) { this.radius = Math.max(4.0, radius); }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public Rectangle2D.Double getBounds() {
        return new Rectangle2D.Double(x - radius, y - radius, radius * 2.0, radius * 2.0);
    }

    public boolean intersects(GameEntity other) {
        if (other == null || !active || !other.active) return false;
        double dx = this.x - other.x;
        double dy = this.y - other.y;
        double rSum = this.radius + other.radius;
        return (dx * dx + dy * dy) <= (rSum * rSum);
    }

    public abstract void update(double dt);
}
