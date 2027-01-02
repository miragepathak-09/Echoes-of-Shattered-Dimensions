package model;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public abstract class BossEntity extends Combatant {
    public static final class BossStrike {
        public final int damage;
        public final double reach;
        public final double halfArc;
        public final double aimAngle;
        public final double knockback;
        public final boolean heavy;

        public BossStrike(int damage, double reach, double halfArc, double aimAngle, double knockback, boolean heavy) {
            this.damage = damage;
            this.reach = reach;
            this.halfArc = halfArc;
            this.aimAngle = aimAngle;
            this.knockback = knockback;
            this.heavy = heavy;
        }
    }

    public static final class SummonRequest {
        public final EnemyType type;
        public final double x;
        public final int maxHpOverride;

        public SummonRequest(EnemyType type, double x, int maxHpOverride) {
            this.type = type;
            this.x = x;
            this.maxHpOverride = maxHpOverride;
        }
    }

    protected static final class BossLook {
        Color armor;
        Color armorLight;
        Color armorDark;
        Color cloth;
        Color clothDark;
        Color trim;
        Color glow;
        Color aura;
        Color steel;
        Color edge;
        Color eye;

        static BossLook of(Color armor, Color cloth, Color trim, Color glow, Color steel, Color edge, Color eye) {
            BossLook l = new BossLook();
            l.armor = armor;
            l.armorLight = armor.brighter();
            l.armorDark = armor.darker().darker();
            l.cloth = cloth;
            l.clothDark = cloth.darker();
            l.trim = trim;
            l.glow = glow;
            l.aura = glow;
            l.steel = steel;
            l.edge = edge;
            l.eye = eye;
            return l;
        }
    }

    private static final double PHASE_2_RATIO = 0.66;
    private static final double PHASE_3_RATIO = 0.33;
    private static final double DEATH_TIME = 1.7;
    private static final double STRIKE_FX_TIME = 0.24;
    private static final Map<Integer, BufferedImage> AURA_CACHE = new HashMap<>();

    private final String bossName;
    private final String bossEpithet;
    private final int portraitIndex;
    protected final BossLook look;
    protected final double bodyScale;
    protected final double hover;
    protected final int baseMaxHp;

    protected BossState state = BossState.IDLE;
    protected int phase = 1;
    protected boolean facingRight = false;
    protected double animTime;
    protected String action = "choose";
    protected double actionTimer = 0.55;
    protected int patternCounter = 0;
    protected double telegraphTimer;
    protected double telegraphTotal;
    protected double previewReach;
    protected double previewHalfArc;
    protected double previewAim;
    protected BossStrike queuedStrike;
    protected double strikeFxTimer;
    protected double strikeAim;
    protected double strikeReach;
    protected double strikeHalfArc;
    protected double strikeThickness = 26;
    protected boolean phaseShiftNotified;
    protected double phaseShiftTimer;
    protected double deathTimer;
    protected double hitRecoil;
    protected boolean counterStanceActive;
    protected double teleportFlashTimer;
    protected final Random bossRng = new Random();
    protected final List<SummonRequest> pendingSummons = new ArrayList<>();

    protected BossEntity(
            String bossName,
            String bossEpithet,
            int portraitIndex,
            int maxHp,
            double bodyScale,
            double hover,
            BossLook look) {
        super(640, GameLimits.FLOOR_Y, 44.0 * bodyScale, maxHp, 80.0);
        this.bossName = bossName;
        this.bossEpithet = bossEpithet;
        this.portraitIndex = portraitIndex;
        this.bodyScale = bodyScale;
        this.hover = hover;
        this.look = look;
        this.baseMaxHp = maxHp;
        setPoiseCapacity(160);
        setY(GameLimits.FLOOR_Y);
        setActive(true);
    }

    public String getBossName() { return bossName; }
    public String getBossEpithet() { return bossEpithet; }
    public int getPortraitIndex() { return portraitIndex; }
    public BossState getState() { return state; }
    public int getPhase() { return phase; }
    public boolean isPhase2() { return phase >= 2; }
    public boolean isPhase3() { return phase >= 3; }
    public boolean isFacingRight() { return facingRight; }
    public double getBodyScale() { return bodyScale; }
    public double getHover() { return hover; }
    public double getBodyCenterY() { return getY() - (70.0 * bodyScale + hover); }
    public Rectangle2D.Double getHurtbox() {
        double hw = 42.0 * bodyScale;
        double h = 152.0 * bodyScale;
        return new Rectangle2D.Double(getX() - hw, getY() - hover - h, hw * 2.0, h);
    }
    public double getDeathProgress() { return Math.min(1.0, deathTimer / DEATH_TIME); }
    public boolean isDeathComplete() { return getHp() <= 0 && deathTimer >= DEATH_TIME; }
    public boolean isTelegraphing() { return telegraphTimer > 0; }
    public boolean isCounterStance() { return counterStanceActive; }
    public double getTelegraphRatio() {
        return telegraphTotal <= 0 ? 0.0 : 1.0 - Math.max(0.0, telegraphTimer) / telegraphTotal;
    }
    public boolean consumePhaseShiftNotification() {
        boolean v = phaseShiftNotified;
        phaseShiftNotified = false;
        return v;
    }

    public void freezeForFinisher(boolean faceRight) {
        if (state == BossState.DEFEATED) return;
        facingRight = faceRight;
        telegraphTimer = 0;
        telegraphTotal = 0;
        previewReach = 0;
        previewHalfArc = 0;
        previewAim = 0;
        queuedStrike = null;
        strikeFxTimer = 0;
        hitRecoil = 0;
        counterStanceActive = false;
        phaseShiftNotified = false;
        phaseShiftTimer = 0;
        teleportFlashTimer = 0;
        action = "recover";
        actionTimer = 0;
        pendingSummons.clear();
        clearStagger();
        if (state == BossState.IDLE || state == BossState.PHASE_2 || state == BossState.PHASE_3) {
            state = BossState.ATTACK;
        }
    }

    public List<SummonRequest> pollSummons() {
        if (pendingSummons.isEmpty()) return List.of();
        List<SummonRequest> out = new ArrayList<>(pendingSummons);
        pendingSummons.clear();
        return out;
    }

    public BossStrike pollStrike() {
        BossStrike s = queuedStrike;
        queuedStrike = null;
        return s;
    }

    public boolean strikeHits(BossStrike s, double targetX, double targetFeetY) {
        if (s == null) return false;
        double cx = getX();
        double cy = getBodyCenterY();
        double dx = targetX - cx;
        double dy = (targetFeetY - 50) - cy;
        double dist = Math.hypot(dx, dy);
        if (dist > s.reach + 44) return false;
        double ang = Math.atan2(dy, dx);
        double diff = Math.atan2(Math.sin(ang - s.aimAngle), Math.cos(ang - s.aimAngle));
        return Math.abs(diff) <= s.halfArc + 0.2;
    }

    public void beginCombat() {
        state = BossState.ATTACK;
        phase = 1;
        action = "choose";
        actionTimer = 0.55;
        patternCounter = 0;
        telegraphTimer = 0;
        telegraphTotal = 0;
        previewReach = 0;
        queuedStrike = null;
        strikeFxTimer = 0;
        deathTimer = 0;
        counterStanceActive = false;
        pendingSummons.clear();
        setPoiseCapacity(160);
    }

    protected double aimAt(PlayerEntity player) {
        return Math.atan2((player.getY() - 52) - getBodyCenterY(), player.getX() - getX());
    }

    protected void beginTelegraph(double seconds) {
        telegraphTotal = Math.max(0.05, seconds);
        telegraphTimer = telegraphTotal;
        previewReach = 0;
    }

    protected void beginMeleeTelegraph(PlayerEntity player, double seconds, double reach, double halfArc) {
        if (Math.abs(player.getX() - getX()) > 4) {
            facingRight = player.getX() >= getX();
        }
        previewAim = aimAt(player);
        previewReach = reach;
        previewHalfArc = halfArc;
        telegraphTotal = Math.max(0.05, seconds);
        telegraphTimer = telegraphTotal;
    }

    protected void queueStrike(int damage, double reach, double halfArc, double aim, double knockback, boolean heavy, double thickness) {
        queuedStrike = new BossStrike(scaleDamage(damage), reach, halfArc, aim, knockback, heavy);
        strikeAim = aim;
        strikeReach = reach;
        strikeHalfArc = halfArc;
        strikeThickness = thickness;
        strikeFxTimer = STRIKE_FX_TIME;
    }

    protected void teleportNear(PlayerEntity player, double offset) {
        double side = bossRng.nextBoolean() ? 1.0 : -1.0;
        double targetX = player.getX() + side * (offset + bossRng.nextDouble() * 48.0);
        if (Math.abs(targetX - getX()) < 90.0) {
            targetX = player.getX() - side * offset;
        }
        targetX = Math.max(GameLimits.MIN_X + 80, Math.min(GameLimits.MAX_X - 80, targetX));
        setX(targetX);
        facingRight = player.getX() >= getX();
        teleportFlashTimer = 0.28;
    }

    protected int scaleDamage(int base) {
        return phase >= 3 ? (int) Math.round(base * 1.18) : base;
    }

    protected double patternPause() {
        return phase == 1 ? 0.16 : (phase == 2 ? 0.11 : 0.07);
    }

    protected void nextPattern(int count) {
        patternCounter++;
        action = "pattern_" + (patternCounter % count);
        actionTimer = 0;
    }

    protected abstract void onTelegraphRelease(PlayerEntity player, List<Projectile> projectiles, List<HazardZone> hazards);

    protected abstract void updateAttack(PlayerEntity player, double dt, List<Projectile> projectiles, List<HazardZone> hazards);

    protected abstract void drawBody(Graphics2D g2, double t, double telegraphRatio);

    protected void drawBossExtras(Graphics2D g2, double t, double telegraphRatio, boolean dead) {
    }

    protected void moveToward(double targetX, double speed, double dt) {
        double dx = targetX - getX();
        if (Math.abs(dx) < 8) return;
        facingRight = dx >= 0;
        double nx = getX() + Math.signum(dx) * Math.min(Math.abs(dx), speed * 1.15 * dt);
        setX(Math.max(GameLimits.MIN_X + 50, Math.min(GameLimits.MAX_X - 50, nx)));
    }

    @Override
    public void takeDamage(int amount) {
        if (amount <= 0 || !isAlive() || isInvulnerable()) return;
        if (state == BossState.IDLE || state == BossState.DEFEATED) return;
        if (counterStanceActive) {
            super.takeDamage(Math.max(1, amount / 3));
            hitRecoil = 0.08;
            return;
        }
        super.takeDamage(amount);
        hitRecoil = 0.16;
        if (getHp() > 0) {
            applyPoiseDamage(Math.min(20, Math.max(6, amount / 4)));
        }
    }

    @Override
    protected void onDefeated() {
        state = BossState.DEFEATED;
        deathTimer = 0;
        queuedStrike = null;
        telegraphTimer = 0;
        previewReach = 0;
        strikeFxTimer = 0;
        counterStanceActive = false;
        action = "recover";
        actionTimer = 0;
        pendingSummons.clear();
    }

    public void updateBossAI(PlayerEntity player, double dt, List<Projectile> projectiles, List<HazardZone> hazards) {
        if (dt <= 0) return;
        dt = Math.min(dt, 0.05);
        tickTimers(dt);
        animTime += dt;
        if (strikeFxTimer > 0) strikeFxTimer = Math.max(0.0, strikeFxTimer - dt);
        if (hitRecoil > 0) hitRecoil = Math.max(0.0, hitRecoil - dt);
        if (teleportFlashTimer > 0) teleportFlashTimer = Math.max(0.0, teleportFlashTimer - dt);
        if (getHp() <= 0) {
            deathTimer += dt;
            return;
        }
        if (state == BossState.IDLE) return;

        if (phase == 1 && getHp() <= Math.round(baseMaxHp * PHASE_2_RATIO)) {
            enterPhase(2);
        } else if (phase == 2 && getHp() <= Math.round(baseMaxHp * PHASE_3_RATIO)) {
            enterPhase(3);
        }

        if (state == BossState.PHASE_2 || state == BossState.PHASE_3) {
            phaseShiftTimer -= dt;
            if (phaseShiftTimer <= 0) {
                state = BossState.ATTACK;
                action = "choose";
                actionTimer = 0.35;
                telegraphTimer = 0;
                previewReach = 0;
            }
            return;
        }
        if (state != BossState.ATTACK) return;

        if (!player.isAlive()) {
            telegraphTimer = 0;
            previewReach = 0;
            counterStanceActive = false;
            if (actionTimer > 0) actionTimer = Math.max(0.0, actionTimer - dt);
            return;
        }

        if (isStaggered()) {
            telegraphTimer = 0;
            telegraphTotal = 0;
            previewReach = 0;
            queuedStrike = null;
            counterStanceActive = false;
            action = "recover";
            actionTimer = 0.12;
            return;
        }

        if (Math.abs(player.getX() - getX()) > 10 && telegraphTimer <= 0 && "choose".equals(action)) {
            facingRight = player.getX() >= getX();
        }

        if (telegraphTimer > 0) {
            telegraphTimer = Math.max(0.0, telegraphTimer - dt);
            if (telegraphTimer <= 0) {
                onTelegraphRelease(player, projectiles, hazards);
            }
        }
        updateAttack(player, dt, projectiles, hazards);
    }

    private void enterPhase(int nextPhase) {
        phase = nextPhase;
        state = nextPhase == 2 ? BossState.PHASE_2 : BossState.PHASE_3;
        phaseShiftNotified = true;
        phaseShiftTimer = 1.15;
        telegraphTimer = 0;
        telegraphTotal = 0;
        previewReach = 0;
        queuedStrike = null;
        counterStanceActive = false;
        action = "choose";
        actionTimer = 0.4;
        setInvulnerableTimer(1.35);
        setPoiseCapacity(160);
        double pushDir = getX() >= 640 ? -1.0 : 1.0;
        setX(Math.max(GameLimits.MIN_X + 80, Math.min(GameLimits.MAX_X - 80, getX() + pushDir * 40)));
    }

    @Override
    public void update(double dt) {
    }

    @Override
    public void render(Graphics2D g2) {
        double x = getX();
        double feet = getY();
        boolean dead = getHp() <= 0;
        double dp = dead ? getDeathProgress() : 0;
        double hoverDrop = dead ? Math.pow(FighterArt.clamp01(dp / 0.24), 1.8) : 0.0;
        double hoverPx = dead ? hover * (1.0 - hoverDrop)
                : hover + Math.sin(animTime * 1.8) * (hover > 0 ? 5.0 : 0.0);
        double phaseBoost = phase - 1;

        double shW = 160 * bodyScale * (1.0 - Math.min(0.4, hover / 220.0));
        g2.setColor(new Color(0, 0, 0, dead ? (int) (140 + 30 * dp) : 140));
        g2.fill(new Ellipse2D.Double(x - shW * 0.5, GameLimits.FLOOR_Y - 12, shW, 24));

        if (!dead) {
            double cy = feet - (74 * bodyScale + hoverPx);
            double pulse = 0.65 + 0.35 * Math.sin(animTime * (2.2 + phaseBoost * 1.4));
            int glowR = (int) Math.round((118 + phaseBoost * 26) * bodyScale);
            BufferedImage auraImg = cachedAura(look.glow);
            Composite oldAuraComp = g2.getComposite();
            Object oldAuraInterp = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) Math.min(0.95, (0.36 + phaseBoost * 0.14) * pulse)));
            g2.drawImage(auraImg, (int) Math.round(x - glowR), (int) Math.round(cy - glowR),
                    glowR * 2, glowR * 2, null);
            g2.setComposite(oldAuraComp);
            if (oldAuraInterp != null) {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldAuraInterp);
            }

            if (hover <= 2.0) {
                Composite oldRef = g2.getComposite();
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.16f));
                g2.setColor(new Color(12, 10, 16));
                g2.fill(new Ellipse2D.Double(x - 36 * bodyScale, GameLimits.FLOOR_Y + 4, 72 * bodyScale, 46 * bodyScale));
                g2.setComposite(oldRef);
            }

            if (isInvulnerable() && state != BossState.DEFEATED) {
                double r = 78 * bodyScale + 18 * Math.sin(animTime * 10);
                g2.setColor(new Color(look.edge.getRed(), look.edge.getGreen(), look.edge.getBlue(), 140));
                g2.setStroke(new BasicStroke(2.6f));
                g2.draw(new Ellipse2D.Double(x - r, cy - r * 1.05, r * 2, r * 2.1));
            }
            if (counterStanceActive) {
                FighterArt.drawSlash(g2, x + (facingRight ? 18 : -18), cy - 10, 68 * bodyScale,
                        facingRight ? 0.0 : Math.PI, 1.8, 1.0, 0.78, look.edge, 11);
            }
            if (teleportFlashTimer > 0) {
                double k = teleportFlashTimer / 0.28;
                double r = 90 * bodyScale * (1.2 - k * 0.5);
                g2.setColor(FighterArt.alpha(look.glow, (int) (180 * k)));
                g2.setStroke(new BasicStroke(3.2f));
                g2.draw(new Ellipse2D.Double(x - r * 0.65, cy - r, r * 1.3, r * 2.0));
            }
        }

        AffineTransform old = g2.getTransform();
        g2.translate(x, feet - hoverPx);
        if (!facingRight) g2.scale(-1, 1);
        g2.scale(bodyScale, bodyScale);

        double telegraphRatio = getTelegraphRatio();
        if (dead) {
            double kneel = FighterArt.smooth(FighterArt.clamp01(dp / 0.34));
            double fall = FighterArt.smooth(FighterArt.clamp01((dp - 0.26) / 0.48));
            double settle = FighterArt.smooth(FighterArt.clamp01((dp - 0.70) / 0.18));
            g2.translate(-fall * 14.0, kneel * 26.0 + settle * 7.0);
            g2.rotate(-fall * 1.42);
            drawBody(g2, animTime, 0);
            drawBossExtras(g2, animTime, 0, true);
        } else {
            double recoil = hitRecoil > 0 ? Math.sin((hitRecoil / 0.16) * Math.PI) * 5.0 : 0.0;
            if (isStaggered()) {
                g2.translate(-recoil - 6, 6);
                g2.rotate(-0.09);
            } else {
                g2.translate(-recoil, 0);
            }
            drawBody(g2, animTime, telegraphRatio);
            drawBossExtras(g2, animTime, telegraphRatio, false);
        }
        g2.setTransform(old);

        if (dead) {
            double e = FighterArt.easeOut(dp);
            double rr = 60 + 260 * e;
            g2.setColor(new Color(look.glow.getRed(), look.glow.getGreen(), look.glow.getBlue(), (int) (200 * (1 - dp))));
            g2.setStroke(new BasicStroke(5f));
            g2.draw(new Ellipse2D.Double(x - rr, feet - 90 - rr * 0.62, rr * 2, rr * 1.24));
            if (dp < 0.82) {
                double gf = 1.0 - FighterArt.clamp01((dp - 0.45) / 0.37);
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3.0 + dp * 3.0;
                    double r2 = 50 + 190 * e;
                    double px = x + Math.cos(a) * r2;
                    double py = feet - 90 + Math.sin(a) * r2 * 0.62 - 30 * dp;
                    FighterArt.drawGlint(g2, px, py, 20 * gf, gf * 0.9, look.glow);
                }
            }
            return;
        }

        if (telegraphTimer > 0 && previewReach > 0) {
            double cy = feet - (70 * bodyScale + hoverPx);
            double k = getTelegraphRatio();
            FighterArt.drawSlash(g2, x, cy, previewReach * 0.80, previewAim, previewHalfArc * 2.2,
                    0.5 + 0.5 * k, 0.12 + 0.32 * k, look.glow, 12);
        }

        if (strikeFxTimer > 0) {
            double k = FighterArt.clamp01(strikeFxTimer / STRIKE_FX_TIME);
            double cy = feet - (70 * bodyScale + hoverPx);
            FighterArt.drawSlash(g2, x, cy, strikeReach * 0.84, strikeAim, strikeHalfArc * 2.3, 1.0,
                    0.9 * k, look.glow, strikeThickness);
            FighterArt.drawSlash(g2, x, cy, strikeReach * 0.76, strikeAim, strikeHalfArc * 2.0, 1.0,
                    0.75 * k, FighterArt.mix(look.glow, Color.WHITE, 0.6), strikeThickness * 0.5);
        }

        if (isTelegraphing()) {
            double r = 20 + 10 * Math.sin(animTime * 24);
            double tipX = x + (facingRight ? 1 : -1) * 62 * bodyScale;
            double tipY = feet - (118 * bodyScale + hoverPx);
            FighterArt.drawGlint(g2, tipX, tipY, r, 0.6 + 0.4 * getTelegraphRatio(), look.glow);
        }
    }

    protected void drawLimb(Graphics2D g2, double x1, double y1, double x2, double y2, double width, Color fill) {
        FighterArt.taperedSegment(g2, x1, y1, x2, y2, width * 0.56, width * 0.42, width * 0.12,
                fill.brighter(), fill.darker(), look.trim, new Color(8, 6, 10, 230));
    }

    private static BufferedImage cachedAura(Color glow) {
        return AURA_CACHE.computeIfAbsent(glow.getRGB(), rgb -> {
            int size = 256;
            int half = size / 2;
            BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            RadialGradientPaint p = new RadialGradientPaint(
                    new Point2D.Double(half, half),
                    half,
                    new float[]{0.0f, 0.52f, 1.0f},
                    new Color[]{
                            FighterArt.alpha(glow, 130),
                            FighterArt.alpha(glow, 48),
                            FighterArt.alpha(glow, 0)
                    });
            g.setPaint(p);
            g.fillOval(0, 0, size, size);
            g.dispose();
            return img;
        });
    }

    protected void glowCracks(Graphics2D g2, double ox, double oy, double[][] pts, int alpha, float width) {
        double[] xs = new double[pts.length];
        double[] ys = new double[pts.length];
        for (int i = 0; i < pts.length; i++) {
            xs[i] = ox + pts[i][0];
            ys[i] = oy + pts[i][1];
        }
        FighterArt.glowLine(g2, xs, ys, look.glow, alpha, width);
    }
}
