package model;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * A timed, area-based combat hazard spawned by enemy attacks.
 * Every zone runs through two phases: a non-damaging telegraph window that
 * warns the player, followed by a short active window where the hit lands at
 * most once per zone. The {@link Kind} enum selects the visual/behavioural
 * variant and the static factory methods configure each variant's defaults.
 */
public class HazardZone extends GameEntity {
    public enum Kind { SHOCKWAVE, EXPLOSION, BEAM, SINGULARITY, CHAIN_BAND, METEOR, CUBE_FALL }

    private final Kind kind;
    private final int damage;
    private final double width;
    private final double height;
    private final double telegraphSeconds;
    private final double activeSeconds;
    private final Color color;
    private final double pullSpeed;
    private final double pullRadius;
    private final double impactLift;
    private double telegraphTimer;
    private double activeTimer;
    private boolean hitPlayer;
    private boolean finished;
    private double age;

    public HazardZone(
            Kind kind,
            double x,
            double y,
            int damage,
            double width,
            double height,
            double telegraphSeconds,
            double activeSeconds,
            Color color) {
        this(kind, x, y, 0.0, damage, width, height, telegraphSeconds, activeSeconds, color, 0.0, 0.0, 0.0);
    }

    public HazardZone(
            Kind kind,
            double x,
            double y,
            double vx,
            int damage,
            double width,
            double height,
            double telegraphSeconds,
            double activeSeconds,
            Color color) {
        this(kind, x, y, vx, damage, width, height, telegraphSeconds, activeSeconds, color, 0.0, 0.0, 0.0);
    }

    public HazardZone(
            Kind kind,
            double x,
            double y,
            double vx,
            int damage,
            double width,
            double height,
            double telegraphSeconds,
            double activeSeconds,
            Color color,
            double pullSpeed,
            double pullRadius,
            double impactLift) {
        super(x, y, Math.max(width, height) * 0.5);
        setVx(vx);
        this.kind = kind;
        this.damage = Math.max(1, damage);
        this.width = width;
        this.height = height;
        this.telegraphSeconds = Math.max(0.0, telegraphSeconds);
        this.activeSeconds = Math.max(0.05, activeSeconds);
        this.telegraphTimer = this.telegraphSeconds;
        this.activeTimer = this.telegraphSeconds <= 0 ? this.activeSeconds : 0.0;
        this.color = color != null ? color : new Color(255, 96, 80);
        this.pullSpeed = pullSpeed;
        this.pullRadius = pullRadius;
        this.impactLift = impactLift;
    }

    /** Creates a ground-travelling shockwave moving horizontally at the given speed. */
    public static HazardZone shockwave(double x, double floorY, double dirX, double speed, int damage, Color color) {
        return new HazardZone(Kind.SHOCKWAVE, x, floorY, dirX * speed, damage, 46, 58, 0.0, 2.4, color);
    }

    public static HazardZone explosion(double x, double floorY, double radius, int damage, double telegraph, Color color) {
        HazardZone zone = new HazardZone(Kind.EXPLOSION, x, floorY, 0, damage, radius * 2.0, 74, telegraph, 0.32, color);
        zone.setY(floorY);
        return zone;
    }

    public static HazardZone beam(double x, double floorY, double width, int damage, double telegraph, Color color) {
        HazardZone zone = new HazardZone(Kind.BEAM, x, floorY, 0, damage, width, 340, telegraph, 0.34, color);
        zone.setY(floorY);
        return zone;
    }

    public static HazardZone singularity(double x, double floorY, int damage, double telegraph, Color color) {
        return new HazardZone(Kind.SINGULARITY, x, floorY, 0.0, damage, 90, 40, telegraph, 0.3, color, 180.0, 250.0, 0.0);
    }

    public static HazardZone chainBand(double x, double floorY, double width, int damage, double telegraph, Color color) {
        HazardZone zone = new HazardZone(Kind.CHAIN_BAND, x, floorY - 26, 0, damage, Math.max(140, width), 46, telegraph, 0.28, color);
        zone.setY(floorY - 26);
        return zone;
    }

    public static HazardZone meteor(double x, double floorY, double radius, int damage, double telegraph, Color color) {
        return new HazardZone(Kind.METEOR, x, floorY, 0, damage, radius * 2.0, 78, telegraph, 0.3, color, 0.0, 0.0, 0.0);
    }

    public static HazardZone cubeFall(double x, double floorY, double size, int damage, double telegraph, Color color) {
        return new HazardZone(Kind.CUBE_FALL, x, floorY, 0, damage, size, 84, telegraph, 0.34, color, 0.0, 0.0, 0.0);
    }

    public Kind getKind() { return kind; }
    public int getDamage() { return damage; }
    public Color getColor() { return color; }
    public double getWidth() { return width; }
    public double getHeight() { return height; }
    public boolean isFinished() { return finished; }
    public boolean isTelegraphing() { return telegraphTimer > 0; }
    public boolean isDangerous() { return telegraphTimer <= 0 && activeTimer > 0; }
    public boolean hasHitPlayer() { return hitPlayer; }
    public void markHitPlayer() { hitPlayer = true; }
    public double getTelegraphRatio() { return telegraphSeconds <= 0 ? 1.0 : 1.0 - Math.max(0.0, telegraphTimer) / telegraphSeconds; }
    public double getActiveRatio() { return 1.0 - Math.max(0.0, activeTimer) / activeSeconds; }
    public double getPullSpeed() { return pullSpeed; }
    public double getPullRadius() { return pullRadius; }
    public double getImpactLift() { return impactLift; }

    public boolean intersectsPlayer(double px, double feetY, double hurtHeight) {
        return switch (kind) {
            case SHOCKWAVE, CHAIN_BAND -> Math.abs(px - getX()) <= width * 0.5 + 18
                    && feetY + 4 >= getY() - height * 0.62 && feetY - hurtHeight <= getY() + 12;
            case EXPLOSION, METEOR, CUBE_FALL, SINGULARITY -> {
                double rx = width * 0.5 * 0.72;
                yield Math.abs(px - getX()) <= rx && (feetY - hurtHeight) < getY() + 20 && feetY > getY() - height;
            }
            case BEAM -> Math.abs(px - getX()) <= width * 0.42 + 10;
        };
    }

    @Override
    public void update(double dt) {
        if (finished || dt <= 0) return;
        age += dt;
        double step = dt;
        if (telegraphTimer > 0) {
            double used = Math.min(telegraphTimer, step);
            telegraphTimer -= used;
            step -= used;
            if (telegraphTimer > 0) {
                if (kind == Kind.BEAM || kind == Kind.SINGULARITY) {
                    setVx(0);
                }
                return;
            }
            activeTimer = activeSeconds;
        }
        if (step <= 0) return;
        if (activeTimer <= 0) {
            activeTimer = activeSeconds;
        }
        activeTimer -= step;
        if (kind == Kind.SHOCKWAVE || kind == Kind.CHAIN_BAND) {
            setX(getX() + getVx() * step);
            if (getX() < 30 || getX() > GameLimits.ARENA_WIDTH - 30) {
                finished = true;
            }
        }
        if (activeTimer <= 0) {
            finished = true;
        }
    }

    @Override
    public void render(Graphics2D g2) {
        if (finished) return;
        Color c = color;
        double x = getX();
        double groundY = getY();
        boolean beating = isDangerous();

        switch (kind) {
            case SHOCKWAVE -> {
                double waveH = height * (0.42 + 0.2 * Math.abs(Math.sin(age * 26)));
                g2.setColor(alpha(c, 55));
                g2.fill(new Ellipse2D.Double(x - width * 0.9, groundY - waveH * 1.15, width * 1.8, waveH * 1.3));
                Path2D wave = new Path2D.Double();
                wave.moveTo(x - width * 0.55, groundY);
                wave.quadTo(x - width * 0.34, groundY - waveH * 1.25, x + 6, groundY - waveH);
                wave.quadTo(x + width * 0.42, groundY - waveH * 0.55, x + width * 0.62, groundY);
                wave.closePath();
                g2.setPaint(new GradientPaint((float) x, (float) (groundY - waveH), c.brighter(),
                        (float) x, (float) groundY, c.darker()));
                g2.fill(wave);
                g2.setColor(alpha(Color.WHITE, 175));
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new java.awt.geom.QuadCurve2D.Double(x - width * 0.36, groundY - 4,
                        x + 2, groundY - waveH * 0.92, x + width * 0.4, groundY - 2));
                g2.setColor(alpha(c, 150));
                g2.setStroke(new BasicStroke(1.4f));
                g2.draw(new Ellipse2D.Double(x - width * 0.6, groundY - 8, width * 1.2, 12));
            }
            case EXPLOSION -> {
                double halfW = width * 0.5;
                if (isTelegraphing()) {
                    double k = getTelegraphRatio();
                    g2.setColor(alpha(c, 36));
                    g2.fill(new Ellipse2D.Double(x - halfW, groundY - 15, width, 30));
                    g2.setColor(alpha(c, (int) (110 + 110 * k)));
                    g2.setStroke(new BasicStroke(2.0f));
                    g2.draw(new Ellipse2D.Double(x - halfW * (0.55 + 0.45 * k), groundY - 13 * (0.55 + 0.45 * k),
                            width * (0.55 + 0.45 * k), 26 * (0.55 + 0.45 * k)));
                    g2.setColor(alpha(c, 120));
                    g2.draw(new Ellipse2D.Double(x - halfW * 0.35, groundY - 7, width * 0.35, 14));
                    g2.drawLine((int) (x - halfW * 0.25), (int) groundY, (int) x, (int) (groundY - 42 * k));
                    g2.drawLine((int) (x + halfW * 0.25), (int) groundY, (int) x, (int) (groundY - 42 * k));
                } else {
                    double k = getActiveRatio();
                    double er = 44 + 78 * k;
                    g2.setColor(alpha(c, (int) (90 * (1 - k))));
                    g2.fill(new Ellipse2D.Double(x - er, groundY - er * 1.25, er * 2, er * 1.6));
                    double pr = width * 0.5 * (0.35 + 0.65 * k);
                    g2.setPaint(new GradientPaint((float) x, (float) (groundY - 150 * (1 - k * 0.4)), c.brighter(),
                            (float) x, (float) groundY, c.darker()));
                    Path2D pillar = new Path2D.Double();
                    pillar.moveTo(x - pr * 0.35, groundY);
                    pillar.quadTo(x - pr * 1.15, groundY - 120 * (1 - k * 0.35), x, groundY - 165 * (1 - k * 0.5));
                    pillar.quadTo(x + pr * 1.15, groundY - 120 * (1 - k * 0.35), x + pr * 0.35, groundY);
                    pillar.closePath();
                    g2.fill(pillar);
                    g2.setColor(alpha(Color.WHITE, (int) (220 * (1 - k))));
                    g2.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(new Ellipse2D.Double(x - pr, groundY - 14, pr * 2, 28));
                }
            }
            case BEAM -> {
                double halfW = width * 0.5;
                if (isTelegraphing()) {
                    double k = getTelegraphRatio();
                    g2.setColor(alpha(c, (int) (30 + 38 * k)));
                    g2.fill(new Rectangle2D.Double(x - halfW, groundY - 380, width, 380));
                    g2.setColor(alpha(c, (int) (100 + 120 * k)));
                    g2.setStroke(new BasicStroke(2.0f));
                    g2.draw(new Rectangle2D.Double(x - halfW * 0.85, groundY - 370, width * 0.85, 370));
                    g2.setColor(alpha(c, 150));
                    g2.fill(new Ellipse2D.Double(x - halfW * 0.9, groundY - 9, halfW * 1.8, 16));
                    g2.setColor(alpha(c, (int) (90 + 90 * k)));
                    g2.fill(new Rectangle2D.Double(x - 2, groundY - 360 * k, 4, 360 * k));
                } else {
                    double k = getActiveRatio();
                    double bw = width * (1.0 - 0.55 * k);
                    g2.setColor(alpha(c, (int) (90 * (1 - k * 0.6))));
                    g2.fill(new Rectangle2D.Double(x - bw, groundY - 400, bw * 2, 400));
                    g2.setPaint(new GradientPaint((float) (x - bw * 0.5), 0, c.brighter(), (float) (x + bw * 0.5), 0, c));
                    g2.fill(new Rectangle2D.Double(x - bw * 0.5, groundY - 400, bw, 400));
                    g2.setColor(alpha(Color.WHITE, (int) (235 * (1 - k * 0.5))));
                    g2.fill(new Rectangle2D.Double(x - bw * 0.18, groundY - 400, bw * 0.36, 400));
                    g2.setColor(alpha(c, 190));
                    g2.setStroke(new BasicStroke(2.4f));
                    g2.draw(new Ellipse2D.Double(x - bw * 1.1, groundY - 12, bw * 2.2, 24));
                }
            }
            case SINGULARITY -> {
                double cx = x;
                double cy = groundY - 92;
                if (isTelegraphing()) {
                    double k = getTelegraphRatio();
                    g2.setColor(alpha(c, (int) (24 + 30 * k)));
                    g2.fill(new Ellipse2D.Double(cx - pullRadius, cy - 60, pullRadius * 2, 120));
                    g2.setColor(alpha(c, 150));
                    g2.setStroke(new BasicStroke(1.8f));
                    g2.draw(new Ellipse2D.Double(cx - pullRadius, cy - 52, pullRadius * 2, 104));
                    for (int i = 0; i < 6; i++) {
                        double a = i * Math.PI / 3.0 + age * 1.4;
                        double rr = pullRadius * (0.55 + 0.4 * ((age * 0.9 + i * 0.17) % 1.0));
                        double rr2 = rr - 46;
                        g2.drawLine((int) (cx + Math.cos(a) * rr), (int) (cy + Math.sin(a) * rr * 0.32),
                                (int) (cx + Math.cos(a) * rr2), (int) (cy + Math.sin(a) * rr2 * 0.32));
                    }
                    double core = 12 + 22 * k;
                    g2.setColor(alpha(c, 70));
                    g2.fill(new Ellipse2D.Double(cx - core * 2.1, cy - core * 2.1, core * 4.2, core * 4.2));
                    g2.setColor(new Color(8, 4, 18, 235));
                    g2.fill(new Ellipse2D.Double(cx - core, cy - core, core * 2, core * 2));
                    g2.setColor(alpha(c, 210));
                    g2.setStroke(new BasicStroke(2.4f));
                    g2.draw(new Ellipse2D.Double(cx - core, cy - core, core * 2, core * 2));
                    g2.draw(new Ellipse2D.Double(cx - core * 1.55, cy - core * 0.42, core * 3.1, core * 0.84));
                } else {
                    double k = getActiveRatio();
                    double er = width * 0.5 * (0.4 + 0.85 * k);
                    g2.setColor(alpha(c, (int) (120 * (1 - k))));
                    g2.fill(new Ellipse2D.Double(cx - er * 1.4, cy - er * 1.4, er * 2.8, er * 2.8));
                    g2.setColor(alpha(c, (int) (230 * (1 - k))));
                    g2.setStroke(new BasicStroke(4.0f));
                    g2.draw(new Ellipse2D.Double(cx - er, cy - er * 0.8, er * 2, er * 1.6));
                    g2.setColor(alpha(Color.WHITE, (int) (220 * (1 - k))));
                    g2.setStroke(new BasicStroke(2.0f));
                    g2.draw(new Ellipse2D.Double(cx - er * 0.6, cy - er * 0.5, er * 1.2, er));
                }
            }
            case CHAIN_BAND -> {
                if (isTelegraphing()) {
                    double k = getTelegraphRatio();
                    double drawW = width * k;
                    double startX = getVx() >= 0 ? x - width * 0.5 : x + width * 0.5 - drawW;
                    g2.setColor(alpha(c, 36));
                    g2.fill(new Rectangle2D.Double(startX, groundY - 20, drawW, 40));
                    g2.setColor(alpha(c, 180));
                    g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(new Rectangle2D.Double(startX, groundY - 20, drawW, 40));
                } else {
                    double k = getActiveRatio();
                    FighterArt.drawChain(g2, x - width * 0.5, groundY - 6 + Math.sin(age * 30) * 3,
                            x + width * 0.5, groundY - 6 + Math.sin(age * 30 + 1.4) * 3,
                            16, Math.max(4, (int) (width / 26)), 15, new Color(86, 72, 78), c);
                    g2.setColor(alpha(c, (int) (120 * (1 - k))));
                    g2.fill(new Rectangle2D.Double(x - width * 0.5, groundY - 22, width, 36));
                }
            }
            case METEOR -> {
                double halfW = width * 0.5;
                if (isTelegraphing()) {
                    double k = getTelegraphRatio();
                    g2.setColor(alpha(c, 40));
                    g2.fill(new Ellipse2D.Double(x - halfW, groundY - 14, width, 28));
                    g2.setColor(alpha(c, (int) (120 + 110 * k)));
                    g2.setStroke(new BasicStroke(2.2f));
                    g2.draw(new Ellipse2D.Double(x - halfW * (1.0 - 0.45 * k), groundY - 12 * (1.0 - 0.3 * k),
                            width * (1.0 - 0.45 * k), 24 * (1.0 - 0.3 * k)));
                    double fallY = groundY - halfW - 420 * (1 - k);
                    g2.setColor(alpha(c, 55));
                    g2.fill(new Rectangle2D.Double(x - 4, Math.max(0, fallY - 220), 8, Math.min(220, groundY - fallY)));
                    g2.setColor(alpha(c, 220));
                    g2.fill(new Ellipse2D.Double(x - halfW * 0.42, fallY - halfW * 0.42, halfW * 0.84, halfW * 0.84));
                    g2.setColor(alpha(Color.WHITE, 190));
                    g2.fill(new Ellipse2D.Double(x - halfW * 0.2, fallY - halfW * 0.2, halfW * 0.4, halfW * 0.4));
                } else {
                    double k = getActiveRatio();
                    double pr = halfW * (0.5 + 0.9 * k);
                    g2.setColor(alpha(c, (int) (140 * (1 - k))));
                    g2.fill(new Ellipse2D.Double(x - pr, groundY - 90 * (1 - k * 0.4), pr * 2, 60));
                    g2.setColor(alpha(Color.WHITE, (int) (200 * (1 - k))));
                    g2.setStroke(new BasicStroke(3.0f));
                    g2.draw(new Ellipse2D.Double(x - pr * 0.8, groundY - 10, pr * 1.6, 22));
                    g2.setColor(alpha(c, (int) (190 * (1 - k))));
                    g2.fill(new Rectangle2D.Double(x - halfW * 0.2, groundY - 150 * (1 - k), halfW * 0.4, 150 * (1 - k)));
                }
            }
            case CUBE_FALL -> {
                double halfW = width * 0.5;
                if (isTelegraphing()) {
                    double k = getTelegraphRatio();
                    g2.setColor(alpha(c, 34));
                    g2.fill(new Rectangle2D.Double(x - halfW * 0.8, 0, width * 0.8, groundY));
                    g2.setColor(alpha(c, (int) (110 + 110 * k)));
                    g2.setStroke(new BasicStroke(2.0f));
                    double sz = width * (0.45 + 0.55 * k);
                    g2.draw(new Rectangle2D.Double(x - sz * 0.5, groundY - sz * 0.2, sz, sz * 0.2 + 10));
                    g2.draw(new Rectangle2D.Double(x - sz * 0.3, groundY - sz * 0.42, sz * 0.6, sz * 0.2));
                    double fallY = Math.max(30, groundY - halfW - 430 * (1 - k));
                    AffineTransform old = g2.getTransform();
                    g2.translate(x, fallY);
                    g2.rotate(age * 5.0);
                    double s = halfW * 0.5;
                    g2.setColor(alpha(c, 230));
                    g2.fill(new Rectangle2D.Double(-s, -s, s * 2, s * 2));
                    g2.setColor(new Color(16, 26, 44, 235));
                    g2.fill(new Rectangle2D.Double(-s * 0.72, -s * 0.72, s * 1.44, s * 1.44));
                    g2.setColor(alpha(Color.WHITE, 200));
                    g2.setStroke(new BasicStroke(1.8f));
                    g2.draw(new Rectangle2D.Double(-s, -s, s * 2, s * 2));
                    g2.setTransform(old);
                } else {
                    double k = getActiveRatio();
                    double er = halfW * (0.6 + 0.70 * k);
                    g2.setColor(alpha(c, (int) (150 * (1 - k))));
                    g2.fill(new Ellipse2D.Double(x - er, groundY - er * 0.55, er * 2, er * 0.85));
                    g2.setColor(alpha(c, (int) (220 * (1 - k))));
                    g2.setStroke(new BasicStroke(2.6f));
                    g2.draw(new Ellipse2D.Double(x - er, groundY - 16, er * 2, 28));
                    g2.setColor(alpha(Color.WHITE, (int) (210 * (1 - k))));
                    g2.setStroke(new BasicStroke(1.8f));
                    g2.draw(new Rectangle2D.Double(x - halfW * 0.5, groundY - 70 * (1 - k), halfW, 50 * (1 - k)));
                }
            }
        }
    }

    private static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a)));
    }
}
