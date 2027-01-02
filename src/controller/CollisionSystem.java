package controller;

import model.Combatant;
import model.GameLimits;

import java.awt.geom.Rectangle2D;

public final class CollisionSystem {
    private CollisionSystem() {}

    public static double clampX(double x) {
        return Math.max(GameLimits.MIN_X, Math.min(GameLimits.MAX_X, x));
    }

    public static boolean circlesOverlap(double ax, double ay, double ar, double bx, double by, double br) {
        double dx = ax - bx;
        double dy = ay - by;
        double rr = ar + br;
        return dx * dx + dy * dy <= rr * rr;
    }

    public static boolean boxesOverlap(Rectangle2D a, Rectangle2D b) {
        if (a == null || b == null) return false;
        return a.intersects(b);
    }

    public static Rectangle2D.Double fighterHurtbox(double x, double feetY, double halfWidth, double height) {
        return new Rectangle2D.Double(x - halfWidth, feetY - height, halfWidth * 2.0, height);
    }

    public static void separateHorizontally(Combatant mover, double otherX, double minDist, double moverWeight) {
        if (mover == null) return;
        double dx = mover.getX() - otherX;
        double dist = Math.abs(dx);
        if (dist >= minDist) return;
        double dir = dist < 0.001 ? (mover.getX() < 640 ? -1.0 : 1.0) : Math.signum(dx);
        double push = (minDist - dist) * Math.max(0.0, Math.min(1.0, moverWeight));
        mover.setX(clampX(mover.getX() + dir * push));
    }

    public static double angleDelta(double a, double b) {
        return Math.atan2(Math.sin(a - b), Math.cos(a - b));
    }

    public static boolean withinArc(double fromX, double fromY, double reach, double aimAngle, double halfArc,
                                    double targetX, double targetY) {
        double dx = targetX - fromX;
        double dy = targetY - fromY;
        double dist = Math.hypot(dx, dy);
        if (dist > reach) return false;
        double ang = Math.atan2(dy, dx);
        return Math.abs(angleDelta(ang, aimAngle)) <= halfArc;
    }
}
