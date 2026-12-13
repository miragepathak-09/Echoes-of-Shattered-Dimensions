package model;

import view.AssetLoader;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Deque;

public class PlayerEntity extends Combatant {
    public enum AttackKind { LIGHT, HEAVY, AIR }
    public enum AttackPhase { NONE, WINDUP, ACTIVE, RECOVERY }
    public enum AnimationState {
        IDLE, RUN, JUMP, FALL, LAND, DASH, ATTACK_LIGHT, ATTACK_HEAVY, ATTACK_AIR, GUARD, PARRY, HURT, DEATH
    }

    public static final class Strike {
        public final AttackKind kind;
        public final int damage;
        public final int poiseDamage;
        public final double reach;
        public final double halfArcRad;
        public final double knockback;
        public final Projectile wave;

        Strike(AttackKind kind, int damage, int poiseDamage, double reach,
               double halfArcRad, double knockback, Projectile wave) {
            this.kind = kind;
            this.damage = damage;
            this.poiseDamage = poiseDamage;
            this.reach = reach;
            this.halfArcRad = halfArcRad;
            this.knockback = knockback;
            this.wave = wave;
        }
    }

    private static final double GRAVITY = 1480.0;
    private static final double JUMP_VELOCITY = -625.0;
    private static final double MAX_FALL_SPEED = 860.0;
    private static final double DASH_DURATION_SEC = 0.18;
    private static final double DASH_COOLDOWN_SEC = 1.15;
    private static final double DASH_SPEED_MULT = 3.15;
    private static final double RELIC_COOLDOWN_SEC = 5.5;

    private static final double LIGHT_WINDUP = 0.055;
    private static final double LIGHT_ACTIVE = 0.075;
    private static final double LIGHT_RECOVERY = 0.150;
    private static final double HEAVY_WINDUP = 0.220;
    private static final double HEAVY_ACTIVE = 0.090;
    private static final double HEAVY_RECOVERY = 0.320;
    private static final double AIR_WINDUP = 0.050;
    private static final double AIR_ACTIVE = 0.085;
    private static final double AIR_RECOVERY = 0.160;
    private static final double COMBO_WINDOW_SEC = 0.55;
    private static final double PARRY_WINDOW_SEC = 0.18;
    private static final double PARRY_COOLDOWN_SEC = 0.75;
    private static final double LAND_SQUASH_SEC = 0.16;
    private static final double DEATH_ANIM_SEC = 0.90;

    private String levelEvolutionId = "LEVEL_1";
    private boolean grounded = false;
    private int jumpsRemaining = 2;
    private double dropThroughTimer = 0.0;
    private boolean facingRight = true;

    private double dashTimer;
    private double dashCooldownTimer;
    private double dashDirX;
    private double dashDirY;
    private double relicCooldownTimer;
    private int score;
    private double echoCharge = 100.0;
    private double animPhase;
    private double landSquashTimer;
    private double deathTimer;
    private final Deque<double[]> afterimages = new ArrayDeque<>();

    private AttackPhase attackPhase = AttackPhase.NONE;
    private AttackKind attackKind = AttackKind.LIGHT;
    private double attackPhaseTimer;
    private boolean attackStrikeDelivered = true;
    private boolean attackQueued;
    private AttackKind queuedKind = AttackKind.LIGHT;
    private int comboStep;
    private double comboWindowTimer;
    private boolean airAttackUsed;
    private double slashAnimTimer;
    private boolean slashComboFlip;
    private BufferedImage flashCache;
    private BufferedImage flashSource;
    private BufferedImage ghostCache;
    private BufferedImage ghostSource;

    private boolean guardHeld;
    private double parryWindowTimer;
    private double parryCooldownTimer;
    private double parryFlashTimer;

    public PlayerEntity(double x, double y) {
        super(x, y, 22.0, 100, 275.0);
        setPoiseCapacity(40);
    }

    public void setLevelEvolutionId(String levelId) {
        this.levelEvolutionId = levelId != null ? levelId : "LEVEL_1";
    }

    public String getLevelEvolutionId() {
        return levelEvolutionId;
    }

    public boolean isGrounded() { return grounded; }

    public void setGrounded(boolean grounded) {
        if (grounded && !this.grounded && getVy() >= 0) {
            landSquashTimer = LAND_SQUASH_SEC;
        }
        this.grounded = grounded;
        if (grounded) {
            this.jumpsRemaining = 2;
            this.airAttackUsed = false;
        }
    }

    public boolean isFacingRight() { return facingRight; }
    public boolean isDroppingThrough() { return dropThroughTimer > 0; }
    public boolean isSlashing() { return attackPhase != AttackPhase.NONE; }
    public boolean isDashing() { return dashTimer > 0; }
    public AttackPhase getAttackPhase() { return attackPhase; }
    public AttackKind getAttackKind() { return attackKind; }
    public int getComboStep() { return comboStep; }
    public double getComboWindowRatio() { return Math.max(0.0, comboWindowTimer / COMBO_WINDOW_SEC); }
    public boolean isGuarding() { return guardHeld && isAlive() && !isStaggered(); }
    public boolean isParryWindowOpen() { return parryWindowTimer > 0 && parryCooldownTimer <= 0; }
    public double getParryWindowRatio() { return Math.max(0.0, parryWindowTimer / PARRY_WINDOW_SEC); }
    public double getParryCooldownRatio() { return parryCooldownTimer <= 0 ? 1.0 : 1.0 - parryCooldownTimer / PARRY_COOLDOWN_SEC; }
    public double getParryFlashTimer() { return parryFlashTimer; }
    public boolean isDeadAnimating() { return !isAlive() && deathTimer < DEATH_ANIM_SEC; }
    public double getDeathProgress() { return Math.min(1.0, deathTimer / DEATH_ANIM_SEC); }

    public boolean triggerJump() {
        if (!isAlive() || jumpsRemaining <= 0 || isStaggered()) return false;
        setVy(JUMP_VELOCITY);
        grounded = false;
        jumpsRemaining--;
        guardHeld = false;
        parryWindowTimer = 0;
        return true;
    }

    public void triggerDropThrough() {
        if (!isAlive()) return;
        this.dropThroughTimer = 0.22;
        if (grounded) {
            setY(getY() + 4.0);
            grounded = false;
        } else {
            setVy(Math.max(getVy(), 420.0));
        }
    }

    public boolean canDash() {
        return isAlive() && dashTimer <= 0 && dashCooldownTimer <= 0 && !isStaggered();
    }

    public boolean triggerDash(double inputDirX, double inputDirY) {
        if (!canDash()) return false;
        double dx = Math.abs(inputDirX) > 0.05 ? Math.signum(inputDirX) : Math.cos(getAimAngle());
        double dy = Math.abs(inputDirY) > 0.05 ? inputDirY * 0.45 : 0.0;
        double len = Math.max(0.01, Math.hypot(dx, dy));
        this.dashDirX = dx / len;
        this.dashDirY = dy / len;
        this.dashTimer = DASH_DURATION_SEC;
        this.dashCooldownTimer = DASH_COOLDOWN_SEC;
        setInvulnerableTimer(DASH_DURATION_SEC + 0.10);
        cancelAttack();
        guardHeld = false;
        parryWindowTimer = 0;
        return true;
    }

    public boolean canAttack() {
        return isAlive() && attackPhase == AttackPhase.NONE && dashTimer <= 0 && !isStaggered();
    }

    public void requestLightAttack() {
        requestAttack(grounded || Math.abs(getVy()) < 40 ? AttackKind.LIGHT : AttackKind.AIR);
    }

    public void requestHeavyAttack() {
        requestAttack(grounded || Math.abs(getVy()) < 40 ? AttackKind.HEAVY : AttackKind.AIR);
    }

    private void requestAttack(AttackKind kind) {
        if (!isAlive() || isStaggered() || dashTimer > 0) return;
        if (kind == AttackKind.AIR) {
            if (airAttackUsed) return;
            airAttackUsed = true;
        }
        if (attackPhase != AttackPhase.NONE) {
            queuedKind = kind;
            attackQueued = true;
            return;
        }
        beginAttack(kind);
    }

    private void beginAttack(AttackKind kind) {
        this.attackKind = kind;
        this.attackPhase = AttackPhase.WINDUP;
        this.attackPhaseTimer = switch (kind) {
            case LIGHT -> LIGHT_WINDUP;
            case HEAVY -> HEAVY_WINDUP;
            case AIR -> AIR_WINDUP;
        };
        this.attackStrikeDelivered = true;
        this.guardHeld = false;
        this.parryWindowTimer = 0;
        ensureFacingTowardAim();
    }

    private void cancelAttack() {
        attackPhase = AttackPhase.NONE;
        attackPhaseTimer = 0;
        attackQueued = false;
        attackStrikeDelivered = true;
    }

    private void advanceAttackState(double dt) {
        if (attackPhase == AttackPhase.NONE) {
            if (attackQueued) {
                AttackKind next = queuedKind;
                attackQueued = false;
                beginAttack(next);
            }
            return;
        }
        attackPhaseTimer -= dt;
        if (attackPhaseTimer > 0) return;
        switch (attackPhase) {
            case WINDUP -> {
                attackPhase = AttackPhase.ACTIVE;
                attackPhaseTimer = switch (attackKind) {
                    case LIGHT -> LIGHT_ACTIVE;
                    case HEAVY -> HEAVY_ACTIVE;
                    case AIR -> AIR_ACTIVE;
                };
                attackStrikeDelivered = false;
                slashComboFlip = !slashComboFlip;
            }
            case ACTIVE -> {
                attackPhase = AttackPhase.RECOVERY;
                attackPhaseTimer = switch (attackKind) {
                    case LIGHT -> LIGHT_RECOVERY;
                    case HEAVY -> HEAVY_RECOVERY;
                    case AIR -> AIR_RECOVERY;
                };
                slashAnimTimer = 0.18;
                if (attackKind == AttackKind.LIGHT) {
                    comboWindowTimer = COMBO_WINDOW_SEC;
                } else {
                    comboStep = 0;
                }
            }
            case RECOVERY -> {
                attackPhase = AttackPhase.NONE;
                attackPhaseTimer = 0;
                if (attackQueued) {
                    AttackKind next = queuedKind;
                    attackQueued = false;
                    beginAttack(next);
                }
            }
            default -> { }
        }
    }

    public Strike pollStrike() {
        if (attackPhase != AttackPhase.ACTIVE || attackStrikeDelivered) return null;
        attackStrikeDelivered = true;
        return buildStrike();
    }

    private Strike buildStrike() {
        int damage;
        int poise;
        double reach;
        double halfArc;
        double knockback;

        switch (attackKind) {
            case HEAVY -> {
                damage = 62;
                poise = 34;
                reach = 108.0;
                halfArc = 0.95;
                knockback = 34.0;
            }
            case AIR -> {
                damage = 42;
                poise = 20;
                reach = 100.0;
                halfArc = 1.35;
                knockback = 26.0;
            }
            default -> {
                damage = switch (comboStep) { case 1 -> 24; case 2 -> 40; default -> 24; };
                poise = switch (comboStep) { case 1 -> 9; case 2 -> 18; default -> 9; };
                reach = comboStep == 2 ? 106.0 : 92.0;
                halfArc = 1.22;
                knockback = comboStep == 2 ? 24.0 : 14.0;
                comboStep = (comboStep + 1) % 3;
            }
        }

        ensureFacingTowardAim();
        double cos = Math.cos(getAimAngle());
        double sin = Math.sin(getAimAngle());
        double spawnX = getX() + cos * (getRadius() + 14.0);
        double spawnY = getY() - 8.0 + sin * (getRadius() + 14.0);

        double waveSpeed = attackKind == AttackKind.HEAVY ? 520.0 : attackKind == AttackKind.AIR ? 640.0 : 610.0;
        double waveRadius = attackKind == AttackKind.HEAVY ? 10.0 : 7.5;
        Projectile wave = new Projectile(
                spawnX, spawnY,
                cos * waveSpeed, sin * waveSpeed,
                attackKind == AttackKind.HEAVY ? 30 : 22,
                true, strikeColor(), waveRadius);

        return new Strike(attackKind, damage, poise, reach, halfArc, knockback, wave);
    }

    private Color strikeColor() {
        return switch (levelEvolutionId) {
            case "LEVEL_2" -> new Color(178, 122, 255);
            case "LEVEL_4" -> new Color(238, 74, 78);
            case "LEVEL_3" -> new Color(142, 212, 255);
            default -> new Color(235, 160, 102);
        };
    }

    private void ensureFacingTowardAim() {
        this.facingRight = Math.cos(getAimAngle()) >= 0;
    }

    public void setGuarding(boolean held) {
        if (!held) {
            guardHeld = false;
            parryWindowTimer = 0;
            return;
        }
        if (guardHeld || !isAlive() || isStaggered() || dashTimer > 0) return;
        if (attackPhase != AttackPhase.NONE) return;
        guardHeld = true;
        if (parryCooldownTimer <= 0) parryWindowTimer = PARRY_WINDOW_SEC;
    }

    public boolean tryParry() {
        if (!isAlive() || !isParryWindowOpen()) return false;
        parryWindowTimer = 0;
        parryFlashTimer = 0.30;
        parryCooldownTimer = PARRY_COOLDOWN_SEC;
        dashCooldownTimer = 0;
        setInvulnerableTimer(0.15);
        addEchoCharge(12);
        return true;
    }

    public boolean canUseRelic() {
        return isAlive() && relicCooldownTimer <= 0 && echoCharge >= 50.0;
    }

    public boolean triggerRelic() {
        if (!canUseRelic()) return false;
        this.relicCooldownTimer = RELIC_COOLDOWN_SEC;
        this.echoCharge = Math.max(0.0, this.echoCharge - 50.0);
        setInvulnerableTimer(0.28);
        return true;
    }

    @Override
    public void setAimAngle(double aimAngle) {
        super.setAimAngle(aimAngle);
        ensureFacingTowardAim();
    }

    public void updateWithInput(double moveX, double moveY, double dt) {
        tickTimers(dt);
        if (parryCooldownTimer > 0) parryCooldownTimer = Math.max(0.0, parryCooldownTimer - dt);
        if (parryWindowTimer > 0) parryWindowTimer = Math.max(0.0, parryWindowTimer - dt);
        if (parryFlashTimer > 0) parryFlashTimer = Math.max(0.0, parryFlashTimer - dt);
        if (!isAlive() && deathTimer < DEATH_ANIM_SEC) deathTimer = Math.min(DEATH_ANIM_SEC, deathTimer + dt);

        boolean wasBusy = isSlashing();
        advanceAttackState(dt);
        if (slashAnimTimer > 0) slashAnimTimer = Math.max(0.0, slashAnimTimer - dt);
        if (attackPhase == AttackPhase.NONE && comboWindowTimer > 0) {
            comboWindowTimer = Math.max(0.0, comboWindowTimer - dt);
            if (comboWindowTimer == 0) comboStep = 0;
        }
        if (landSquashTimer > 0) landSquashTimer = Math.max(0.0, landSquashTimer - dt);
        if (dashCooldownTimer > 0) dashCooldownTimer = Math.max(0.0, dashCooldownTimer - dt);
        if (relicCooldownTimer > 0) relicCooldownTimer = Math.max(0.0, relicCooldownTimer - dt);
        if (dropThroughTimer > 0) dropThroughTimer = Math.max(0.0, dropThroughTimer - dt);
        echoCharge = Math.min(100.0, echoCharge + dt * 7.0);

        double activity = Math.abs(moveX) > 0.05 ? 11.5 : 3.2;
        if (isSlashing()) activity = 7.0;
        animPhase += dt * activity;

        if (!isAlive()) {
            setVx(0);
            return;
        }
        if (isStaggered()) return;

        if (dashTimer > 0) {
            dashTimer = Math.max(0.0, dashTimer - dt);
            setX(getX() + dashDirX * getSpeed() * DASH_SPEED_MULT * dt);
            setY(getY() + dashDirY * getSpeed() * DASH_SPEED_MULT * dt);
            setVy(0.0);
            afterimages.addFirst(new double[]{getX(), getY(), facingRight ? 1.0 : -1.0, 1.0});
            if (afterimages.size() > 6) afterimages.removeLast();
        } else {
            double speedFactor = 1.0;
            if (isSlashing()) speedFactor = attackKind == AttackKind.HEAVY ? 0.15 : 0.35;
            else if (isGuarding()) speedFactor = 0.0;

            double len = Math.hypot(moveX, moveY);
            if (Math.abs(moveX) > 0.01 && speedFactor > 0.01) {
                double nx = len > 1.0 ? (moveX / len) : moveX;
                setX(getX() + nx * getSpeed() * speedFactor * dt);
                setVx(nx * getSpeed());
            } else {
                setVx(0.0);
            }

            setVy(Math.min(MAX_FALL_SPEED, getVy() + GRAVITY * dt));
            setY(getY() + getVy() * dt);
        }

        var it = afterimages.iterator();
        while (it.hasNext()) {
            double[] img = it.next();
            img[3] -= dt * 5.0;
            if (img[3] <= 0) it.remove();
        }
        if (wasBusy != isSlashing()) slashComboFlip = !slashComboFlip;
    }

    @Override
    public void update(double dt) {
        updateWithInput(0, 0, dt);
    }

    public double getDashCooldownRatio() {
        return dashCooldownTimer <= 0 ? 1.0 : 1.0 - (dashCooldownTimer / DASH_COOLDOWN_SEC);
    }

    public double getRelicCooldownRatio() {
        if (relicCooldownTimer <= 0 && echoCharge >= 50.0) return 1.0;
        if (relicCooldownTimer > 0) return 1.0 - (relicCooldownTimer / RELIC_COOLDOWN_SEC);
        return echoCharge / 50.0;
    }

    public int getScore() { return score; }
    public void addScore(int delta) { if (delta > 0) this.score += delta; }

    public double getEchoCharge() { return echoCharge; }
    public void addEchoCharge(double delta) {
        this.echoCharge = Math.max(0.0, Math.min(100.0, this.echoCharge + delta));
    }

    public void heal(int amount) {
        if (amount > 0 && isAlive()) setHp(getHp() + amount);
    }

    public AnimationState getAnimationState() {
        if (!isAlive()) return AnimationState.DEATH;
        if (parryFlashTimer > 0) return AnimationState.PARRY;
        if (dashTimer > 0) return AnimationState.DASH;
        if (isSlashing()) {
            return switch (attackKind) {
                case HEAVY -> AnimationState.ATTACK_HEAVY;
                case AIR -> AnimationState.ATTACK_AIR;
                default -> AnimationState.ATTACK_LIGHT;
            };
        }
        if (isGuarding()) return AnimationState.GUARD;
        if (getHitFlashTimer() > 0) return AnimationState.HURT;
        if (!grounded) return getVy() < 0 ? AnimationState.JUMP : AnimationState.FALL;
        if (landSquashTimer > 0) return AnimationState.LAND;
        return Math.abs(getVx()) > 8 ? AnimationState.RUN : AnimationState.IDLE;
    }

    @Override
    public void render(Graphics2D g2) {
        boolean alive = isAlive();
        AnimationState state = getAnimationState();
        String key = AssetLoader.levelKey(levelEvolutionId);
        BufferedImage sprite = AssetLoader.get("hero_side_" + key + ".png");
        Color auraColor = auraColor();

        double x = getX();
        double y = getY();
        double footY = y + getRadius();
        double bob = grounded ? Math.sin(animPhase) * (Math.abs(getVx()) > 5 ? 3.0 : 1.2) : 0.0;
        double deathP = getDeathProgress();

        if (alive && sprite != null) {
            int ghostH = 102;
            int ghostW = (int) Math.round(ghostH * (sprite.getWidth() / (double) sprite.getHeight()));
            BufferedImage ghostSprite = getGhostSprite(sprite);
            java.awt.Composite oldComposite = g2.getComposite();
            for (double[] img : afterimages) {
                float ga = (float) Math.max(0.05, Math.min(0.42, img[3] * 0.42));
                g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, ga));
                AffineTransform ghost = g2.getTransform();
                g2.translate(img[0], img[1] + getRadius());
                if (img[2] < 0) g2.scale(-1.0, 1.0);
                g2.drawImage(ghostSprite, -ghostW / 2, -ghostH, ghostW, ghostH, null);
                g2.setTransform(ghost);
            }
            g2.setComposite(oldComposite);
        }

        g2.setColor(new Color(0, 0, 0, grounded && alive ? 150 : 70));
        g2.fill(new Ellipse2D.Double(x - 26, footY - 6, 52, 12));
        if (alive) {
            g2.setColor(new Color(auraColor.getRed(), auraColor.getGreen(), auraColor.getBlue(), 40));
            g2.fill(new Ellipse2D.Double(x - 34, footY - 9, 68, 18));
        }

        double squashX = 1.0;
        double squashY = 1.0;
        if (landSquashTimer > 0) {
            double k = landSquashTimer / LAND_SQUASH_SEC;
            squashX = 1.0 + 0.16 * k;
            squashY = 1.0 - 0.20 * k;
        } else if (state == AnimationState.JUMP) {
            squashX = 0.94;
            squashY = 1.06;
        }

        double lean = 0;
        switch (state) {
            case RUN -> lean = 0.10;
            case GUARD -> lean = -0.16;
            case ATTACK_HEAVY -> lean = attackPhase == AttackPhase.WINDUP ? -0.20 : 0.26;
            case ATTACK_LIGHT, ATTACK_AIR -> lean = attackPhase == AttackPhase.WINDUP ? -0.13 : 0.18;
            default -> lean = Math.abs(getVx()) > 10 ? 0.07 : 0.0;
        }
        if (state == AnimationState.RUN) {
            lean += Math.sin(animPhase * 2.0) * 0.035;
        }

        double lunge = 0.0;
        double attackPop = 1.0;
        if (alive) {
            double dir = facingRight ? 1.0 : -1.0;
            if (attackPhase == AttackPhase.WINDUP) {
                lunge = -6.0 * dir;
                attackPop = 0.97;
            } else if (attackPhase == AttackPhase.ACTIVE) {
                lunge = (attackKind == AttackKind.HEAVY ? 22.0 : 14.0) * dir;
                attackPop = 1.04;
            } else if (attackPhase == AttackPhase.RECOVERY) {
                lunge = 6.0 * dir;
            }
        }

        if (alive) {

            g2.setPaint(new java.awt.RadialGradientPaint(
                    new java.awt.geom.Point2D.Double(x, footY - 46), 62f,
                    new float[]{0f, 0.55f, 1f},
                    new Color[]{new Color(255, 178, 126, 72), new Color(176, 92, 74, 28), new Color(0, 0, 0, 0)}));
            g2.fill(new Ellipse2D.Double(x - 62, footY - 110, 124, 124));

            drawFlowingCloak(g2, x, footY, auraColor);

            if ("LEVEL_3".equals(levelEvolutionId)) {
                g2.setColor(new Color(145, 215, 255, 195));
                g2.setStroke(new BasicStroke(1.8f));
                g2.drawOval((int) (x - 20), (int) (footY - 98 + bob), 40, 11);
            }
        }

        AffineTransform old = g2.getTransform();
        g2.translate(x + lunge, footY + bob);
        if (!alive) {
            g2.rotate(Math.PI * 0.45 * deathP);
            g2.translate(0, 12 * deathP);
            g2.scale(squashX, 1.0 - 0.25 * deathP);
        } else {
            double breathe = state == AnimationState.IDLE ? 1.0 + 0.008 * Math.sin(animPhase * 1.4) : 1.0;
            g2.scale(squashX * attackPop, squashY * breathe * attackPop);
            g2.rotate(lean * (facingRight ? 1 : -1));
        }
        if (!facingRight) g2.scale(-1.0, 1.0);

        if (sprite != null) {
            int drawH = 102;
            int drawW = (int) Math.round(drawH * (sprite.getWidth() / (double) sprite.getHeight()));
            g2.drawImage(sprite, -drawW / 2, -drawH, drawW, drawH, null);
            if (getHitFlashTimer() > 0) {
                BufferedImage flash = getFlashSprite(sprite);
                if (flash != null) {
                    java.awt.Composite oc = g2.getComposite();
                    float a = (float) Math.min(0.85, getHitFlashTimer() * 4.0);
                    g2.setComposite(java.awt.AlphaComposite.getInstance(
                            java.awt.AlphaComposite.SRC_OVER, a));
                    g2.drawImage(flash, -drawW / 2, -drawH, drawW, drawH, null);
                    g2.setComposite(oc);
                }
            }
        } else {
            g2.setColor(new Color(18, 16, 22));
            g2.fillRect(-12, -64, 24, 64);
        }
        g2.setTransform(old);

        if (!alive) return;

        double gx = x + lunge;

        if (state == AnimationState.GUARD) {
            double dir = facingRight ? 1 : -1;
            g2.setColor(new Color(120, 205, 255, 45));
            g2.fill(new Ellipse2D.Double(gx + (facingRight ? -4 : -46), footY - 78, 50, 72));
            g2.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(210, 226, 240, 235));
            g2.drawLine((int) (gx + dir * 8), (int) (footY - 68), (int) (gx + dir * 40), (int) (footY - 22));
            g2.drawLine((int) (gx + dir * 8), (int) (footY - 22), (int) (gx + dir * 40), (int) (footY - 68));
            g2.setColor(new Color(150, 210, 255, 120));
            g2.setStroke(new BasicStroke(1.8f));
            g2.draw(new Arc2D.Double(gx + (facingRight ? -10 : -62), footY - 84, 72, 78, -70, 140, Arc2D.OPEN));
        }

        if (parryFlashTimer > 0) {
            double p = 1.0 - parryFlashTimer / 0.30;
            int a = (int) ((1.0 - p) * 240);
            g2.setColor(new Color(238, 246, 255, a));
            g2.setStroke(new BasicStroke(3.2f));
            double r = 28 + 52 * p;
            g2.draw(new Ellipse2D.Double(gx - r, footY - 46 - r * 0.8, r * 2, r * 1.6));
            g2.setColor(new Color(255, 214, 130, (int) (a * 0.9)));
            g2.setStroke(new BasicStroke(2.2f));
            g2.drawLine((int) (gx - r * 0.7), (int) (footY - 46), (int) (gx + r * 0.7), (int) (footY - 46));
            g2.drawLine((int) gx, (int) (footY - 46 - r * 0.7), (int) gx, (int) (footY - 46 + r * 0.7));
        }

        if (attackPhase == AttackPhase.ACTIVE || slashAnimTimer > 0) {
            double progress = attackPhase == AttackPhase.ACTIVE
                    ? 1.0 - Math.max(0, attackPhaseTimer) / (attackKind == AttackKind.HEAVY ? HEAVY_ACTIVE
                        : attackKind == AttackKind.AIR ? AIR_ACTIVE : LIGHT_ACTIVE)
                    : 1.0 - slashAnimTimer / 0.18;
            progress = Math.max(0.0, Math.min(1.0, progress));
            int alpha = (int) ((1.0 - progress) * 245);
            double aimDeg = -Math.toDegrees(getAimAngle());
            double span = slashComboFlip ? 140 : -140;
            double radius = attackKind == AttackKind.HEAVY ? 78 : 66;
            double centerY = footY - 40;
            double start = aimDeg - span * 0.5;

            g2.setStroke(new BasicStroke(attackKind == AttackKind.HEAVY ? 22.0f : 16.0f,
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(auraColor.getRed(), auraColor.getGreen(), auraColor.getBlue(),
                    (int) (alpha * 0.20)));
            g2.draw(new Arc2D.Double(gx - radius, centerY - radius, radius * 2, radius * 2,
                    start, span, Arc2D.OPEN));

            g2.setStroke(new BasicStroke(attackKind == AttackKind.HEAVY ? 7.5f : 5.0f,
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(auraColor.getRed(), auraColor.getGreen(), auraColor.getBlue(), alpha));
            g2.draw(new Arc2D.Double(gx - radius, centerY - radius, radius * 2, radius * 2,
                    start, span, Arc2D.OPEN));

            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(255, 248, 240, alpha));
            g2.draw(new Arc2D.Double(gx - radius * 0.92, centerY - radius * 0.92,
                    radius * 1.84, radius * 1.84, start + 4, span - 8, Arc2D.OPEN));

            double lead = Math.toRadians(-(aimDeg + span * 0.5));
            double tipX = gx + Math.cos(lead) * radius;
            double tipY = centerY + Math.sin(lead) * radius;
            for (int i = 0; i < 3; i++) {
                double jitter = (i - 1) * 0.18;
                g2.setStroke(new BasicStroke(1.6f));
                g2.setColor(new Color(255, 230, 190, (int) (alpha * 0.85)));
                g2.drawLine((int) tipX, (int) tipY,
                        (int) (tipX + Math.cos(lead + jitter) * 16),
                        (int) (tipY + Math.sin(lead + jitter) * 16));
            }
        }
    }

    private Color auraColor() {
        return switch (levelEvolutionId) {
            case "LEVEL_2" -> new Color(165, 110, 255);
            case "LEVEL_4" -> new Color(215, 55, 65);
            case "LEVEL_3" -> new Color(135, 205, 255);
            default -> new Color(205, 65, 65);
        };
    }

    private BufferedImage getFlashSprite(BufferedImage src) {
        if (flashSource == src && flashCache != null) return flashCache;
        BufferedImage img = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D gg = img.createGraphics();
        gg.drawImage(src, 0, 0, null);
        gg.setComposite(java.awt.AlphaComposite.SrcAtop);
        gg.setColor(new Color(255, 238, 226));
        gg.fillRect(0, 0, img.getWidth(), img.getHeight());
        gg.dispose();
        flashSource = src;
        flashCache = img;
        return img;
    }

    private BufferedImage getGhostSprite(BufferedImage src) {
        if (ghostSource == src && ghostCache != null) return ghostCache;
        BufferedImage img = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D gg = img.createGraphics();
        gg.drawImage(src, 0, 0, null);
        gg.setComposite(java.awt.AlphaComposite.SrcAtop);
        gg.setColor(new Color(148, 26, 34));
        gg.fillRect(0, 0, img.getWidth(), img.getHeight());
        gg.dispose();
        ghostSource = src;
        ghostCache = img;
        return img;
    }

    private void drawFlowingCloak(Graphics2D g2, double x, double footY, Color accent) {
        double dir = facingRight ? -1.0 : 1.0;
        double speed = Math.min(1.0, Math.abs(getVx()) / Math.max(1.0, getSpeed()));
        double wind = 6.0 + 12.0 * speed + (dashTimer > 0 ? 12.0 : 0.0) + Math.sin(animPhase * 1.6) * 2.0;
        double shoulderY = footY - 66.0;
        double length = 30.0 + 16.0 * speed + (dashTimer > 0 ? 12.0 : 0.0);

        Color cloth = switch (levelEvolutionId) {
            case "LEVEL_2" -> new Color(34, 20, 58, 210);
            case "LEVEL_4" -> new Color(82, 14, 22, 220);
            case "LEVEL_3" -> new Color(112, 138, 172, 190);
            default -> new Color(72, 16, 22, 215);
        };
        Color lining = new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 95);

        GeneralPath cloak = new GeneralPath();
        cloak.moveTo(x - dir * 1, shoulderY);
        cloak.curveTo(x + dir * (5 + wind * 0.4), shoulderY + 7,
                x + dir * (7 + wind), shoulderY + length * 0.65,
                x + dir * (4 + wind * 0.75), shoulderY + length);
        cloak.lineTo(x + dir * (1 + wind * 0.25), shoulderY + length - 9);
        cloak.lineTo(x, shoulderY + length * 0.55);
        cloak.closePath();
        g2.setPaint(new java.awt.GradientPaint((float) x, (float) shoulderY, cloth.brighter(),
                (float) (x + dir * wind), (float) (shoulderY + length), cloth.darker()));
        g2.fill(cloak);

        g2.setColor(new Color(0, 0, 0, 95));
        g2.setStroke(new BasicStroke(1.2f));
        for (int i = 0; i < 3; i++) {
            double f = 0.32 + i * 0.22;
            GeneralPath fold = new GeneralPath();
            fold.moveTo(x + dir * (1 + wind * f * 0.6), shoulderY + length * f * 0.5);
            fold.quadTo(x + dir * (3 + wind * f), shoulderY + length * f,
                    x + dir * (4 + wind * 0.72), shoulderY + length * f * 1.12);
            g2.draw(fold);
        }
        g2.setColor(lining);
        g2.setStroke(new BasicStroke(1.1f));
        g2.draw(cloak);

        for (int i = 0; i < 2; i++) {
            double sway = Math.sin(animPhase * 2.6 + i * 1.9) * 3.0 + wind * 0.25;
            GeneralPath ribbon = new GeneralPath();
            ribbon.moveTo(x - dir * 1, shoulderY + 8 + i * 5);
            ribbon.curveTo(x + dir * (5 + sway * 0.3), shoulderY + 14 + i * 4,
                    x + dir * (8 + sway), shoulderY + length * 0.7 + i * 5,
                    x + dir * (5 + sway * 0.6), shoulderY + length - 2 + i * 5);
            ribbon.lineTo(x + dir * (1 + sway * 0.3), shoulderY + length - 8 + i * 5);
            ribbon.closePath();
            g2.setColor(new Color(cloth.getRed(), cloth.getGreen(), cloth.getBlue(), 120 - i * 30));
            g2.fill(ribbon);
        }
    }
}
