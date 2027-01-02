package model;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Random;

/**
 * Runtime enemy combatant driven by a small finite-state machine
 * ({@link State}): entering, approaching, winding up, striking, recovering,
 * blocking, hit-stun and death. Attack behaviour is shaped by the selected
 * {@link AIDifficulty} profile (block/combo/dodge chances, teleport rate and
 * speed/cooldown scaling) and by the visual palette pulled from its
 * {@link EnemyType}.
 */
public class EnemyEntity extends Combatant {
    public enum State { ENTER, APPROACH, WINDUP, STRIKE, RECOVER, BLOCK, HITSTUN, DEAD }
    public enum AIDifficulty {
        EASY(0.15, 0.10, 0.06, 0.02, 0.85, 1.45),
        NORMAL(0.32, 0.30, 0.14, 0.06, 1.00, 1.00),
        HARD(0.50, 0.55, 0.24, 0.11, 1.12, 0.72),
        EXPERT(0.70, 0.78, 0.34, 0.16, 1.24, 0.48);

        public final double blockReaction;
        public final double comboChance;
        public final double dodgeChance;
        public final double teleportRate;
        public final double speedScale;
        public final double cooldownScale;

        AIDifficulty(double blockReaction, double comboChance, double dodgeChance,
                     double teleportRate, double speedScale, double cooldownScale) {
            this.blockReaction = blockReaction;
            this.comboChance = comboChance;
            this.dodgeChance = dodgeChance;
            this.teleportRate = teleportRate;
            this.speedScale = speedScale;
            this.cooldownScale = cooldownScale;
        }
    }

    public enum AttackPattern { QUICK_SLASH, HEAVY_CLEAVE, LOW_SWEEP, BLINK_STRIKE }

    public static final class EnemyStrike {
        public final int damage;
        public final double reach;
        public final double halfArc;
        public final double aimAngle;
        public final double knockback;
        public final boolean heavy;
        public final boolean knockdown;

        public EnemyStrike(int damage, double reach, double halfArc, double aimAngle, double knockback, boolean heavy) {
            this(damage, reach, halfArc, aimAngle, knockback, heavy, false);
        }

        public EnemyStrike(int damage, double reach, double halfArc, double aimAngle, double knockback, boolean heavy, boolean knockdown) {
            this.damage = damage;
            this.reach = reach;
            this.halfArc = halfArc;
            this.aimAngle = aimAngle;
            this.knockback = knockback;
            this.heavy = heavy;
            this.knockdown = knockdown;
        }
    }

    private static final double DEATH_TIME = 0.78;
    private static final double ENTER_TIME = 0.38;
    private static final double BASE_RENDER_SCALE = 1.20;

    private static final class RigPalette {
        final Color armor;
        final Color armorLight;
        final Color armorDark;
        final Color cloth;
        final Color clothDark;
        final Color trim;
        final Color glow;
        final Color steel;
        final Color edge;
        final Color outline;

        RigPalette(EnemyType type) {
            armor = FighterArt.mix(type.getArmor(), new Color(16, 13, 20), 0.45);
            armorLight = FighterArt.mix(type.getArmor().brighter(), type.getTrim(), 0.25);
            armorDark = new Color(12, 10, 16);
            cloth = FighterArt.mix(type.getCloth(), new Color(14, 11, 18), 0.40);
            clothDark = new Color(10, 8, 14);
            trim = type.getTrim();
            glow = type.getGlow();
            steel = type.getSteel();
            edge = FighterArt.mix(glow, Color.WHITE, 0.55);
            outline = new Color(8, 6, 10, 230);
        }
    }

    private static final java.util.Map<EnemyType, RigPalette> RIG_PALETTES = new java.util.EnumMap<>(EnemyType.class);

    private static RigPalette paletteFor(EnemyType type) {
        RigPalette pal = RIG_PALETTES.get(type);
        if (pal == null) {
            pal = new RigPalette(type);
            RIG_PALETTES.put(type, pal);
        }
        return pal;
    }

    private static final double[] IDLE = {28, -92, 12, -94, -0.04, 1.0, 17, 0, -17, 0};
    private static final double[] BLOCK = {26, -100, 14, -98, 0.04, 1.0, 18, 0, -18, 0};
    private static final double[] HURT = {14, -108, 8, -90, -0.30, 1.0, 20, 0, -22, 0};
    private static final double[] KNOCKDOWN = {12, -46, -14, -44, -0.78, 40.0, 32, -4, 6, -2};
    private static final double[] DEAD = {12, -74, 4, -78, -0.12, 0.5, 20, 0, -20, 0};

    private final EnemyType type;
    private final Random aiRandom;
    private AIDifficulty difficulty;
    private AttackPattern currentPattern = AttackPattern.QUICK_SLASH;

    private State state = State.ENTER;
    private double stateTimer = ENTER_TIME;
    private double stateDur = ENTER_TIME;
    private boolean facingRight = false;
    private double attackCooldown = 0.55;
    private double blockCooldown;
    private boolean swingReacted;
    private boolean telegraphStartPending;
    private double telegraphGlow;
    private EnemyStrike queuedStrike;
    private double attackAim;
    private double kbVx;
    private double deathTimer;
    private double animPhase;
    private double slashFxTimer;
    private double strikeAim;
    private int attackDamage;
    private boolean heavyAttack;
    private boolean lowAttack;
    private double strafeTimer;
    private double strafeDir;
    private boolean moving;
    private boolean knockedDown;
    private double evadeCooldown = 0.8;
    private double teleportCooldown = 1.4;
    private double teleportFlashTimer;
    private int comboRemaining;
    private int attacksStarted;
    private int consecutiveHitsTaken;

    public EnemyEntity(EnemyType type, double x, double y) {
        super(x, GameLimits.FLOOR_Y, 26.0 * (type == null ? 1.0 : type.getScale()),
                type == null ? 60 : type.getMaxHp(),
                type == null ? 140.0 : type.getSpeed());
        this.type = type == null ? EnemyType.ASHEN_PENITENT : type;
        this.aiRandom = new Random((long) (x * 31.0) ^ 0x5EEDL ^ this.type.ordinal());
        this.difficulty = defaultDifficultyFor(this.type);
        setY(GameLimits.FLOOR_Y);
        setActive(true);
    }

    private static AIDifficulty defaultDifficultyFor(EnemyType t) {
        if (t.isElite()) return AIDifficulty.EXPERT;
        return switch (t) {
            case CRYPT_SENTINEL, STAR_REAVER, CRIMSON_GUARD, PRISM_BLADE -> AIDifficulty.HARD;
            default -> AIDifficulty.NORMAL;
        };
    }

    public EnemyType getType() { return type; }
    public AIDifficulty getDifficulty() { return difficulty; }
    public void setDifficulty(AIDifficulty difficulty) {
        if (difficulty != null) this.difficulty = difficulty;
    }
    public AttackPattern getLastAttackPattern() { return currentPattern; }
    public State getState() { return state; }
    public boolean isBlocking() { return state == State.BLOCK; }
    public boolean isTelegraphing() { return state == State.WINDUP; }
    public boolean isSlashing() { return state == State.STRIKE; }
    public boolean isStaggeredState() { return state == State.HITSTUN || isStaggered(); }
    public boolean isKnockedDown() { return knockedDown && state == State.HITSTUN; }
    public double getTelegraphRatio() {
        if (state != State.WINDUP) return 0.0;
        return 1.0 - Math.max(0.0, stateTimer) / Math.max(0.001, stateDur);
    }
    public boolean consumeTelegraphStart() {
        boolean was = telegraphStartPending;
        telegraphStartPending = false;
        return was;
    }
    public double getDeathProgress() { return Math.min(1.0, deathTimer / DEATH_TIME); }
    public boolean isDeathComplete() { return getHp() <= 0 && deathTimer >= DEATH_TIME; }
    public boolean isDeadAnimating() { return getHp() <= 0 && deathTimer < DEATH_TIME; }
    public boolean isFacingRight() { return facingRight; }
    public double getHitRadius() { return 26.0 * type.getScale(); }
    public Rectangle2D.Double getHurtbox() {
        double hw = 24.0 * type.getScale();
        double h = knockedDown ? 48.0 : 138.0 * type.getScale();
        return new Rectangle2D.Double(getX() - hw, getY() - h, hw * 2.0, h);
    }
    public void setGrounded(boolean grounded) { setY(GameLimits.FLOOR_Y); }
    public void setSummonedHp(int hp) {
        if (hp > 0) {
            setHp(hp);
        }
    }

    public EnemyStrike pollStrike() {
        EnemyStrike s = queuedStrike;
        queuedStrike = null;
        return s;
    }

    private void enterState(State next, double duration) {
        state = next;
        stateTimer = Math.max(0.0, duration);
        stateDur = Math.max(0.001, duration);
        if (next != State.HITSTUN) {
            knockedDown = false;
        }
    }

    /**
     * Per-frame AI step: decays cooldown/effect timers, then drives state
     * transitions for reinforcement entry, approach, windup, strike, recovery
     * and blocking based on player distance and the active difficulty profile.
     * Hidden or dead enemies short-circuit early.
     */
    public void updateAI(PlayerEntity player, double dt) {
        if (dt <= 0 || !isActive()) return;
        dt = Math.min(dt, 0.05);
        if (getHp() <= 0) {
            tickDeath(dt);
            return;
        }
        tickTimers(dt);
        if (slashFxTimer > 0) slashFxTimer = Math.max(0.0, slashFxTimer - dt);
        if (attackCooldown > 0) attackCooldown = Math.max(0.0, attackCooldown - dt);
        if (blockCooldown > 0) blockCooldown = Math.max(0.0, blockCooldown - dt);
        if (evadeCooldown > 0) evadeCooldown = Math.max(0.0, evadeCooldown - dt);
        if (teleportCooldown > 0) teleportCooldown = Math.max(0.0, teleportCooldown - dt);
        if (teleportFlashTimer > 0) teleportFlashTimer = Math.max(0.0, teleportFlashTimer - dt);

        double dx = player.getX() - getX();
        double dist = Math.abs(dx);
        boolean playerAlive = player.isAlive();

        if (kbVx != 0) {
            setX(clampX(getX() + kbVx * dt));
            kbVx *= Math.max(0.0, 1.0 - 9.0 * dt);
            if (Math.abs(kbVx) < 12) kbVx = 0;
        }

        if (isStaggered() && state != State.HITSTUN && state != State.STRIKE) {
            enterState(State.HITSTUN, Math.max(0.1, getStaggerTimer()));
            queuedStrike = null;
        }

        if (state != State.WINDUP && state != State.STRIKE && state != State.BLOCK && state != State.HITSTUN && playerAlive) {
            facingRight = dx >= 0;
        }

        double movingSpeed = 0.0;
        double prevX = getX();

        switch (state) {
            case ENTER -> {
                stateTimer -= dt;
                double dir = facingRight ? 1.0 : -1.0;
                movingSpeed = getSpeed() * 1.45 * difficulty.speedScale;
                setX(clampX(getX() + dir * movingSpeed * dt));
                if (stateTimer <= 0) {
                    enterState(State.APPROACH, 0.0);
                }
            }
            case APPROACH -> {
                if (!playerAlive) {
                    enterState(State.HITSTUN, 0.4);
                    break;
                }
                double desired = type.getReach() * 0.78;
                if (strafeTimer > 0) strafeTimer -= dt;
                if (strafeTimer > 0 && strafeDir != 0) {
                    movingSpeed = getSpeed() * 0.72 * difficulty.speedScale;
                    setX(clampX(getX() + strafeDir * movingSpeed * dt));
                } else if (dist > desired) {
                    double dir = facingRight ? 1.0 : -1.0;
                    movingSpeed = getSpeed() * difficulty.speedScale;
                    setX(clampX(getX() + dir * movingSpeed * dt));
                } else if (dist < type.getReach() * 0.36) {
                    double dir = dx >= 0 ? -1.0 : 1.0;
                    movingSpeed = getSpeed() * 0.78 * difficulty.speedScale;
                    setX(clampX(getX() + dir * movingSpeed * dt));
                }

                double newDist = Math.abs(player.getX() - getX());
                if (teleportCooldown <= 0 && newDist > 165 && aiRandom.nextDouble() < difficulty.teleportRate) {
                    performShadowBlink(player);
                    break;
                }
                if (evadeCooldown <= 0 && player.isAttackInProgress() && newDist < 125
                        && aiRandom.nextDouble() < difficulty.dodgeChance) {
                    evadeCooldown = Math.max(0.7, 1.3 * difficulty.cooldownScale);
                    kbVx = (player.getX() >= getX() ? -1.0 : 1.0) * 620.0;
                    strafeTimer = 0.16;
                    strafeDir = player.getX() >= getX() ? -1.0 : 1.0;
                    break;
                }
                if (!swingReacted && player.isAttackInProgress() && newDist < type.getReach() + 78
                        && blockCooldown <= 0 && (type.getBlockChance() > 0 || difficulty != AIDifficulty.EASY)
                        && aiRandom.nextDouble() < Math.max(type.getBlockChance() + 0.25, difficulty.blockReaction)) {
                    swingReacted = true;
                    blockCooldown = Math.max(0.95, 1.85 * difficulty.cooldownScale);
                    enterState(State.BLOCK, 0.32);
                    break;
                }
                if (newDist > type.getReach() * 1.15) {
                    swingReacted = false;
                }

                boolean playerRecovering = player.getAttackPhase() == PlayerEntity.AttackPhase.RECOVERY;
                if (playerRecovering && newDist <= type.getReach() + 36 && attackCooldown <= 0.25
                        && (difficulty == AIDifficulty.HARD || difficulty == AIDifficulty.EXPERT)) {
                    beginSmartWindup(player, AttackPattern.QUICK_SLASH, true);
                    break;
                }

                if (newDist <= desired + 18 && attackCooldown <= 0) {
                    if (!type.isTwoHanded() && strafeTimer <= 0 && aiRandom.nextDouble() < 0.14 && newDist > type.getReach() * 0.72) {
                        strafeTimer = 0.24;
                        strafeDir = dx >= 0 ? -1.0 : 1.0;
                    } else {
                        AttackPattern pat = choosePattern(player, newDist);
                        beginSmartWindup(player, pat, false);
                    }
                }
            }
            case WINDUP -> {
                stateTimer -= dt;
                telegraphGlow = Math.min(1.0, telegraphGlow + dt * 5.2);
                if (stateTimer <= 0) {
                    enterState(State.STRIKE, 0.085);
                    strikeAim = attackAim;
                    queuedStrike = new EnemyStrike(attackDamage,
                            lowAttack ? type.getReach() * 1.06 : type.getReach(),
                            type.getHalfArc(), attackAim,
                            heavyAttack ? (type.isElite() ? 330 : 260) : 185,
                            heavyAttack, lowAttack);
                    slashFxTimer = 0.14;
                }
            }
            case STRIKE -> {
                stateTimer -= dt;
                double dir = facingRight ? 1.0 : -1.0;
                double lunge = currentPattern == AttackPattern.HEAVY_CLEAVE ? 340.0 : 285.0;
                setX(clampX(getX() + dir * lunge * difficulty.speedScale * dt));
                if (stateTimer <= 0) {
                    if (comboRemaining > 0 && playerAlive && dist <= type.getReach() + 48) {
                        comboRemaining--;
                        AttackPattern nextPat = currentPattern == AttackPattern.QUICK_SLASH
                                ? (aiRandom.nextBoolean() ? AttackPattern.LOW_SWEEP : AttackPattern.HEAVY_CLEAVE)
                                : AttackPattern.QUICK_SLASH;
                        beginSmartWindup(player, nextPat, true);
                    } else {
                        enterState(State.RECOVER, type.getRecover() * difficulty.cooldownScale);
                    }
                }
            }
            case RECOVER -> {
                stateTimer -= dt;
                telegraphGlow = Math.max(0.0, telegraphGlow - dt * 6.5);
                if (stateTimer <= 0) {
                    attackCooldown = (0.06 + aiRandom.nextDouble() * 0.16) * difficulty.cooldownScale;
                    telegraphGlow = 0;
                    consecutiveHitsTaken = 0;
                    enterState(State.APPROACH, 0.0);
                }
            }
            case BLOCK -> {
                stateTimer -= dt;
                if (stateTimer <= 0) {
                    boolean counter = playerAlive && dist <= type.getReach() + 38
                            && aiRandom.nextDouble() < (0.45 + difficulty.comboChance * 0.45);
                    if (counter) {
                        beginSmartWindup(player, AttackPattern.QUICK_SLASH, true);
                    } else {
                        enterState(State.APPROACH, 0.0);
                    }
                }
            }
            case HITSTUN -> {
                stateTimer -= dt;
                if (stateTimer <= 0) {
                    knockedDown = false;
                    consecutiveHitsTaken = 0;
                    enterState(State.RECOVER, 0.14 * difficulty.cooldownScale);
                }
            }
            case DEAD -> tickDeath(dt);
        }

        double delta = getX() - prevX;
        moving = Math.abs(delta) > 0.02;
        if (moving) {
            animPhase += dt * 15.5;
        } else {
            animPhase += dt * 4.2;
        }
    }

    private void performShadowBlink(PlayerEntity player) {
        teleportCooldown = Math.max(1.0, (1.55 + aiRandom.nextDouble() * 0.9) * difficulty.cooldownScale);
        double side = aiRandom.nextBoolean() ? 1.0 : -1.0;
        double dest = clampX(player.getX() + side * (72 + aiRandom.nextDouble() * 38));
        setX(dest);
        facingRight = player.getX() >= getX();
        teleportFlashTimer = 0.24;
        currentPattern = AttackPattern.BLINK_STRIKE;
        beginSmartWindup(player, AttackPattern.BLINK_STRIKE, true);
    }

    private AttackPattern choosePattern(PlayerEntity player, double dist) {
        if (attacksStarted == 0) {
            return AttackPattern.QUICK_SLASH;
        }
        if (player.isGuarding() && aiRandom.nextDouble() < 0.65) {
            return aiRandom.nextBoolean() ? AttackPattern.LOW_SWEEP : AttackPattern.HEAVY_CLEAVE;
        }
        double roll = aiRandom.nextDouble();
        if (roll < 0.42) return AttackPattern.QUICK_SLASH;
        if (roll < 0.72) return AttackPattern.HEAVY_CLEAVE;
        if (roll < 0.90 || dist <= type.getReach() * 0.85) return AttackPattern.LOW_SWEEP;
        return AttackPattern.BLINK_STRIKE;
    }

    private void beginSmartWindup(PlayerEntity player, AttackPattern pat, boolean punishOrChain) {
        attacksStarted++;
        currentPattern = pat;
        double myCenterY = getY() - 58;
        double targetY = player.getY() - (pat == AttackPattern.LOW_SWEEP ? 24 : 50);
        attackAim = Math.atan2(targetY - myCenterY, player.getX() - getX());
        facingRight = player.getX() >= getX();

        if (comboRemaining == 0 && !punishOrChain && aiRandom.nextDouble() < difficulty.comboChance) {
            comboRemaining = difficulty == AIDifficulty.EXPERT ? 2 : 1;
        }

        switch (pat) {
            case LOW_SWEEP -> {
                attackDamage = Math.max(8, (int) Math.round(type.getDamage() * 0.90));
                heavyAttack = false;
                lowAttack = true;
            }
            case HEAVY_CLEAVE -> {
                attackDamage = Math.max(type.getDamage() + 3, (int) Math.round(type.getDamage() * 1.25));
                heavyAttack = true;
                lowAttack = false;
            }
            case BLINK_STRIKE -> {
                attackDamage = (int) Math.round(type.getDamage() * 1.15);
                heavyAttack = true;
                lowAttack = false;
            }
            default -> {
                attackDamage = type.getDamage();
                heavyAttack = attacksStarted > 1 && type.isTwoHanded();
                lowAttack = false;
            }
        }

        telegraphGlow = 0.22;
        telegraphStartPending = true;
        swingReacted = true;
        double baseWindup = type.getWindup();
        if (pat == AttackPattern.HEAVY_CLEAVE) baseWindup *= 1.25;
        else if (pat == AttackPattern.BLINK_STRIKE) baseWindup *= 0.82;
        if (punishOrChain) baseWindup *= 0.78;
        enterState(State.WINDUP, Math.max(0.11, baseWindup));
    }

    public HitResult receiveHit(int damage, int poiseDamage, double attackerX, boolean heavy, boolean finisher) {
        return receiveHit(damage, poiseDamage, attackerX, heavy, finisher, false);
    }

    public HitResult receiveHit(int damage, int poiseDamage, double attackerX, boolean heavy, boolean finisher, boolean knockdown) {
        if (getHp() <= 0 || !isActive()) return HitResult.IGNORED;
        boolean facingAttacker = (attackerX >= getX()) == facingRight;
        if (state == State.BLOCK && facingAttacker) {
            if (heavy || finisher) {
                int chip = Math.max(1, (int) Math.round(damage * 0.55));
                super.takeDamage(chip);
                if (getHp() <= 0) {
                    startDeath(attackerX);
                    return HitResult.KILLED;
                }
                applyStagger(0.8);
                queuedStrike = null;
                kbVx = Math.signum(getX() - attackerX) * 300.0;
                enterState(State.HITSTUN, 0.8);
                return HitResult.GUARD_BROKEN;
            }
            kbVx = Math.signum(getX() - attackerX) * 70.0;
            return HitResult.BLOCKED;
        }

        super.takeDamage(damage);
        if (getHp() <= 0) {
            startDeath(attackerX);
            return HitResult.KILLED;
        }
        applyPoiseDamage(poiseDamage);
        consecutiveHitsTaken++;
        kbVx = Math.signum(getX() - attackerX) * (heavy ? 360.0 : (knockdown ? 290.0 : 190.0));
        if (knockdown && !type.isElite()) {
            queuedStrike = null;
            knockedDown = true;
            enterState(State.HITSTUN, 0.68);
        } else if (isStaggered() || heavy) {
            queuedStrike = null;
            knockedDown = knockdown;
            double stun = heavy ? Math.max(0.36, getStaggerTimer()) : getStaggerTimer();
            enterState(State.HITSTUN, stun);
        } else if (consecutiveHitsTaken >= 3 && (difficulty == AIDifficulty.HARD || difficulty == AIDifficulty.EXPERT)
                && evadeCooldown <= 0) {
            evadeCooldown = 1.4;
            consecutiveHitsTaken = 0;
            kbVx = Math.signum(getX() - attackerX) * 520.0;
            enterState(State.BLOCK, 0.24);
        } else if (state == State.WINDUP && (damage >= 20 || type.isElite())) {
            queuedStrike = null;
            enterState(State.HITSTUN, 0.26);
        } else if (state == State.STRIKE) {
            queuedStrike = null;
            enterState(State.HITSTUN, 0.20);
        }
        return HitResult.HIT;
    }

    private void startDeath(double attackerX) {
        deathTimer = 0;
        queuedStrike = null;
        knockedDown = false;
        state = State.DEAD;
        stateTimer = 0;
        kbVx = Math.signum(getX() - attackerX) * 250.0;
    }

    public void staggerFromParry(double seconds) {
        if (getHp() <= 0) return;
        queuedStrike = null;
        kbVx = (facingRight ? -1.0 : 1.0) * 200.0;
        enterState(State.HITSTUN, Math.max(0.8, seconds));
    }

    private void tickDeath(double dt) {
        deathTimer += dt;
        if (kbVx != 0) {
            setX(clampX(getX() + kbVx * dt));
            kbVx *= Math.max(0.0, 1.0 - 7.0 * dt);
            if (Math.abs(kbVx) < 8) kbVx = 0;
        }
    }

    @Override
    protected void onDefeated() {
        deathTimer = 0;
        state = State.DEAD;
        queuedStrike = null;
    }

    @Override
    public void update(double dt) {
        if (getHp() <= 0) tickDeath(dt);
    }

    private static double clampX(double x) {
        return Math.max(GameLimits.MIN_X, Math.min(GameLimits.MAX_X, x));
    }

    @Override
    public void render(Graphics2D g2) {
        if (!isActive()) return;
        double x = getX();
        double feet = getY();
        double sc = type.getScale() * BASE_RENDER_SCALE;
        boolean dead = getHp() <= 0;
        double deathP = dead ? getDeathProgress() : 0;

        g2.setColor(new Color(0, 0, 0, dead ? (int) (130 * (1 - deathP * 0.6)) : 125));
        double sw = 68 * sc;
        g2.fill(new Ellipse2D.Double(x - sw * 0.5, GameLimits.FLOOR_Y - 9, sw, 18));

        if (!dead) {
            Composite oldRef = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.14f));
            g2.setColor(new Color(14, 12, 18));
            g2.fill(new Ellipse2D.Double(x - 22 * sc, feet + 4, 44 * sc, 36 * sc));
            g2.setComposite(oldRef);
        }

        AffineTransform old = g2.getTransform();
        g2.translate(x, feet);
        if (!facingRight) g2.scale(-1, 1);
        g2.scale(sc, sc);

        Composite oldComp = null;
        if (dead) {
            double fade = 1.0 - FighterArt.clamp01((deathP - 0.70) / 0.30);
            if (fade < 0.999) {
                oldComp = g2.getComposite();
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0.0, fade)));
            }
            double kneel = FighterArt.smooth(FighterArt.clamp01(deathP / 0.34));
            double fall = FighterArt.smooth(FighterArt.clamp01((deathP - 0.28) / 0.46));
            g2.translate(0, kneel * 20);
            g2.rotate(-fall * 1.36);
            double[] pose = FighterArt.blend(HURT, DEAD, kneel);
            drawRig(g2, pose, animPhase, 0);
        } else {
            double[] pose = currentPose();
            drawRig(g2, pose, animPhase, telegraphGlow);
            drawLocalFx(g2);
        }
        if (oldComp != null) g2.setComposite(oldComp);
        g2.setTransform(old);

        drawHealthBar(g2, x, feet - 168 * sc, sc, dead);
        if (state == State.WINDUP) {
            double tipX = x + (facingRight ? 1 : -1) * (24 + 26 * getTelegraphRatio());
            double tipY = feet - 120 * sc;
            FighterArt.drawGlint(g2, tipX, tipY, 13 + 7 * getTelegraphRatio(),
                    0.45 + 0.55 * getTelegraphRatio(), type.getGlow());
        }
        if (teleportFlashTimer > 0 && !dead) {
            double tk = teleportFlashTimer / 0.26;
            double tr = 58 * (1.2 - tk * 0.4);
            g2.setColor(FighterArt.alpha(type.getGlow(), (int) (180 * tk)));
            g2.setStroke(new BasicStroke(2.6f));
            g2.draw(new Ellipse2D.Double(x - tr * 0.6, feet - 96 - tr, tr * 1.2, tr * 2.0));
        }
    }

    private void drawHealthBar(Graphics2D g2, double cx, double y, double sc, boolean dead) {
        if (dead) return;
        if (getHp() >= getMaxHp() && state != State.WINDUP) return;
        double w = 54 * sc;
        double h = 5.0;
        double x = cx - w * 0.5;
        g2.setColor(new Color(8, 6, 10, 210));
        g2.fill(new RoundRectangle2D.Double(x - 1.5, y - 1.5, w + 3, h + 3, 4, 4));
        g2.setColor(new Color(120, 30, 34));
        g2.fill(new RoundRectangle2D.Double(x, y, w, h, 3, 3));
        double ratio = Math.max(0.0, Math.min(1.0, getHp() / (double) getMaxHp()));
        g2.setColor(type.getGlow());
        g2.fill(new RoundRectangle2D.Double(x, y, w * ratio, h, 3, 3));
        g2.setColor(new Color(255, 255, 255, 110));
        g2.setStroke(new BasicStroke(1.0f));
        g2.draw(new RoundRectangle2D.Double(x, y, w, h, 3, 3));
    }

    private double[] currentPose() {
        switch (state) {
            case ENTER, APPROACH -> {
                double[] p = IDLE.clone();
                double ph = animPhase;
                if (moving) {
                    p[6] = 5 + Math.sin(ph) * 24;
                    p[7] = -Math.max(0, Math.cos(ph)) * 12;
                    p[8] = -5 - Math.sin(ph) * 24;
                    p[9] = -Math.max(0, -Math.cos(ph)) * 12;
                    p[5] = 1.5 + Math.abs(Math.sin(ph)) * 2.0;
                    p[4] = 0.12;
                } else {
                    p[5] = 1.0 + Math.sin(ph * 0.8) * 1.2;
                }
                return p;
            }
            case WINDUP -> {
                double t = FighterArt.easeOut(1.0 - Math.max(0.0, stateTimer) / Math.max(0.001, stateDur));
                double[] p = FighterArt.blend(IDLE, windupPose(), t);
                p[5] = 1.0;
                return p;
            }
            case STRIKE -> {
                double t = FighterArt.easeOut(1.0 - Math.max(0.0, stateTimer) / Math.max(0.001, stateDur));
                double[] p = FighterArt.blend(windupPose(), strikePose(), t);
                p[5] = 1.0;
                return p;
            }
            case RECOVER -> {
                double t = FighterArt.smooth(1.0 - Math.max(0.0, stateTimer) / Math.max(0.001, stateDur));
                double[] p = FighterArt.blend(strikePose(), IDLE, t);
                p[5] = 1.0;
                return p;
            }
            case BLOCK -> {
                double[] p = BLOCK.clone();
                p[5] = 1.0 + Math.sin(animPhase * 1.2) * 0.8;
                return p;
            }
            case HITSTUN -> {
                if (knockedDown) {
                    double t = 1.0 - Math.max(0.0, stateTimer) / Math.max(0.001, stateDur);
                    if (t > 0.72) {
                        return FighterArt.blend(KNOCKDOWN, IDLE, (t - 0.72) / 0.28);
                    }
                    return KNOCKDOWN.clone();
                }
                double[] p = HURT.clone();
                p[5] = 1.0;
                return p;
            }
            default -> {
                return IDLE;
            }
        }
    }

    private double[] windupPose() {
        return switch (type.getWeapon()) {
            case SPEAR -> new double[]{2, -98, -8, -92, -0.12, 1.0, 16, 0, -20, 0};
            case GREATSWORD, CLEAVER, AXE -> new double[]{-2, -120, -10, -114, -0.22, 1.0, 18, 0, -22, 0};
            case GLAIVE -> new double[]{0, -108, -10, -104, -0.16, 1.0, 16, 0, -20, 0};
            default -> new double[]{4, -110, -8, -100, -0.16, 1.0, 17, 0, -19, 0};
        };
    }

    private double[] strikePose() {
        return switch (type.getWeapon()) {
            case SPEAR -> new double[]{66, -96, 28, -94, 0.28, 1.0, 26, 0, -22, 0};
            case GREATSWORD, CLEAVER, AXE -> new double[]{62, -88, 34, -84, 0.36, 1.0, 28, -4, -24, 0};
            case GLAIVE -> new double[]{64, -94, 30, -90, 0.32, 1.0, 26, 0, -22, 0};
            default -> new double[]{58, -94, 20, -92, 0.28, 1.0, 24, 0, -20, 0};
        };
    }

    private double weaponAngleFor(double phase) {
        return switch (state) {
            case WINDUP -> windupWeaponAngle();
            case STRIKE -> {
                double t = FighterArt.easeOut(1.0 - Math.max(0.0, stateTimer) / Math.max(0.001, stateDur));
                double a0 = windupWeaponAngle();
                double a1 = strikeWeaponAngle();
                double d = Math.atan2(Math.sin(a1 - a0), Math.cos(a1 - a0));
                yield a0 + d * t;
            }
            case RECOVER -> {
                double t = FighterArt.smooth(1.0 - Math.max(0.0, stateTimer) / Math.max(0.001, stateDur));
                double a0 = strikeWeaponAngle();
                double idle = idleWeaponAngle();
                double d = Math.atan2(Math.sin(idle - a0), Math.cos(idle - a0));
                yield a0 + d * t;
            }
            case BLOCK -> -1.5;
            case HITSTUN -> 0.8;
            default -> idleWeaponAngle() + Math.sin(phase * 0.9) * 0.05;
        };
    }

    private double idleWeaponAngle() {
        return switch (type.getWeapon()) {
            case SPEAR -> -0.06;
            case GREATSWORD, AXE, CLEAVER -> 1.05;
            case GLAIVE -> 0.6;
            case DUAL -> -0.35;
            default -> 0.45;
        };
    }

    private double windupWeaponAngle() {
        return switch (type.getWeapon()) {
            case SPEAR -> 0.05;
            case GREATSWORD, AXE -> -2.35;
            case CLEAVER -> -2.1;
            case GLAIVE -> -1.9;
            default -> -1.75;
        };
    }

    private double strikeWeaponAngle() {
        return switch (type.getWeapon()) {
            case SPEAR -> 0.02;
            case GREATSWORD, AXE -> 0.75;
            case CLEAVER -> 0.55;
            case GLAIVE -> 0.5;
            default -> 0.65;
        };
    }

    private void drawLocalFx(Graphics2D g2) {
        double localAim = facingRight ? attackAim : Math.PI - attackAim;
        double cy = -58;
        if (state == State.WINDUP) {
            double k = getTelegraphRatio();
            FighterArt.drawSlash(g2, 0, cy, type.getReach() * 0.66, localAim, 1.5,
                    0.55 + 0.45 * k, 0.12 + 0.32 * k, type.getGlow(), 8);
        } else if (state == State.STRIKE || (state == State.RECOVER && slashFxTimer > 0)) {
            double alphaFactor;
            double extent;
            if (state == State.STRIKE) {
                double t = 1.0 - Math.max(0.0, stateTimer) / Math.max(0.001, stateDur);
                alphaFactor = 0.5 + 0.5 * FighterArt.easeOut(t);
                extent = Math.min(1.0, 0.55 + 0.5 * FighterArt.easeOut(t));
            } else {
                double k = FighterArt.clamp01(slashFxTimer / 0.18);
                alphaFactor = 0.8 * k;
                extent = 1.0;
            }
            double sweep = type.getHalfArc() * 2.4;
            FighterArt.drawSlash(g2, 0, cy, type.getReach() * 0.70, localAim,
                    type.getWeapon() == FighterArt.Weapon.SPEAR ? 0.6 : sweep, extent, alphaFactor, type.getGlow(), 18);
            if (type.isElite()) {
                FighterArt.drawSlash(g2, 0, cy, type.getReach() * 0.62, localAim, sweep, extent, alphaFactor * 0.8,
                        paletteFor(type).edge, 9);
            }
        } else if (state == State.BLOCK) {
            double pulse = 0.55 + 0.3 * Math.sin(animPhase * 9.0);
            FighterArt.drawSlash(g2, 14, -96, 42, 0.0, 1.6, 1.0, pulse, type.getGlow(), 8);
        }
    }

    private void drawRig(Graphics2D g2, double[] p, double phase, double telegraph) {
        RigPalette pal = paletteFor(type);
        Color armor = pal.armor;
        Color armorLight = pal.armorLight;
        Color armorDark = pal.armorDark;
        Color cloth = pal.cloth;
        Color clothDark = pal.clothDark;
        Color trim = pal.trim;
        Color glow = pal.glow;
        Color steel = pal.steel;
        Color edge = pal.edge;
        Color outline = pal.outline;

        double bob = p[5];
        double lean = p[4];
        double hipX = 0;
        double hipY = -70 + bob;
        double axisX = Math.sin(lean);
        double axisY = -Math.cos(lean);
        double perpX = Math.cos(lean);
        double perpY = Math.sin(lean);
        double shX = hipX + axisX * 48;
        double shY = hipY + axisY * 48;
        double headX = shX + Math.sin(lean * 0.85 + 0.05) * 20;
        double headY = shY - Math.cos(lean * 0.85) * 20;

        if (type.hasCloak()) {
            double wind = 11 + Math.sin(phase * 4.2) * 5 + (state == State.STRIKE ? 16 : 0) + (state == State.ENTER ? 16 : 0);
            FighterArt.drawCape(g2, shX - perpX * 8 - axisX * 2, shY - perpY * 8 - axisY * 2 + 5, -1,
                    type.isElite() ? 78 : 64, wind, phase * 4.4, cloth, trim);
        }

        for (int i = 0; i < 2; i++) {
            boolean back = i == 0;
            double hipLX = back ? -3 : 3;
            double fx = back ? p[8] : p[6];
            double fy = back ? p[9] : p[7];
            double[] knee = FighterArt.joint(hipLX, hipY, fx, fy, 35, 35, -1);
            Color rim = back ? armorLight.darker() : trim;
            FighterArt.taperedSegment(g2, hipLX, hipY, knee[0], knee[1], 8.6, 6.0, 2.0,
                    back ? clothDark : cloth, armorDark, rim, outline);
            FighterArt.taperedSegment(g2, knee[0], knee[1], fx, fy - 4, 6.0, 4.2, 1.6,
                    back ? armorDark : armor, armorDark, rim, outline);
            FighterArt.drawArmoredBoot(g2, fx, fy - 2, 0.0, 0.96, back ? armorDark : armor,
                    back ? trim.darker() : trim, rim);
        }

        double weaponAngle = weaponAngleFor(phase);
        boolean twoHanded = type.isTwoHanded();
        double handFX = p[0];
        double handFY = p[1];
        double handBX = twoHanded ? FighterArt.lerp(shX, handFX, 0.55) + 2 : p[2];
        double handBY = twoHanded ? FighterArt.lerp(shY, handFY, 0.55) + 5 : p[3];

        double shBX = shX - perpX * 7 - axisX * 2;
        double shBY = shY - perpY * 7 - axisY * 2 + 2;
        double[] elbowB = FighterArt.joint(shBX, shBY, handBX, handBY, 24, 24, 1);
        FighterArt.taperedSegment(g2, shBX, shBY, elbowB[0], elbowB[1], 6.0, 4.5, 1.4, clothDark, armorDark, armor, outline);
        FighterArt.taperedSegment(g2, elbowB[0], elbowB[1], handBX, handBY, 4.8, 3.6, 1.1, armorDark, armorDark, armor, outline);
        if (type == EnemyType.PRISM_BLADE) {
            FighterArt.drawWeapon(g2, FighterArt.Weapon.DUAL, handBX, handBY, weaponAngle - 0.35, 0.96,
                    steel.darker(), edge.darker(), glow, 60);
        }
        FighterArt.drawGauntletHand(g2, handBX, handBY, weaponAngle, 0.9, armorDark, trim.darker(), armorLight);

        Path2D torso = new Path2D.Double();
        torso.moveTo(hipX - perpX * 9.5, hipY - perpY * 9.5);
        torso.quadTo(hipX - perpX * 11, (hipY + shY) * 0.5, shX - perpX * 16.5, shY - perpY * 16.5);
        torso.quadTo(shX, shY - 5, shX + perpX * 16.5, shY + perpY * 16.5);
        torso.quadTo(hipX + perpX * 11, (hipY + shY) * 0.5, hipX + perpX * 9.5, hipY + perpY * 9.5);
        torso.closePath();
        g2.setPaint(new GradientPaint((float) (shX + perpX * 10), (float) shY, armorLight,
                (float) hipX, (float) hipY, armorDark));
        g2.fill(torso);
        g2.setColor(FighterArt.alpha(trim, 145));
        g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Double(shX + perpX * 15, shY + perpY * 15, hipX + perpX * 9, hipY + perpY * 9));
        g2.setColor(outline);
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(torso);

        g2.setColor(armorDark);
        g2.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Double(hipX - perpX * 10, hipY - perpY * 10 - 2, hipX + perpX * 10, hipY + perpY * 10 - 2));
        g2.setColor(trim);
        g2.fill(new RoundRectangle2D.Double(hipX - 4, hipY - 6, 8, 7, 2, 2));

        if (type.hasCloak() || type.isElite()) {
            g2.setColor(cloth);
            Path2D tabard = new Path2D.Double();
            tabard.moveTo(hipX - perpX * 8, hipY - perpY * 8);
            tabard.lineTo(hipX + perpX * 8, hipY + perpY * 8);
            tabard.lineTo(hipX + 9 + Math.sin(phase * 5) * 2.5, hipY + 27);
            tabard.lineTo(hipX, hipY + 20);
            tabard.lineTo(hipX - 9, hipY + 27);
            tabard.closePath();
            g2.fill(tabard);
        }

        if (type == EnemyType.CHAIN_EXECUTIONER) {
            FighterArt.drawChain(g2, shX - perpX * 14, shY + 2, hipX + perpX * 10, hipY - 2, 6, 5, 6, steel, glow);
        }

        drawShoulderPauldrons(g2, shX, shY, perpX, perpY, axisX, axisY, armor, armorLight, trim, glow, outline);
        drawEnemyHead(g2, headX, headY, lean, armorDark, armorLight, cloth, trim, glow, outline);

        double shFX = shX + perpX * 6 + axisX;
        double shFY = shY + perpY * 6 + axisY;
        double[] elbowF = FighterArt.joint(shFX, shFY, handFX, handFY, 24, 24, 1);
        FighterArt.taperedSegment(g2, shFX, shFY, elbowF[0], elbowF[1], 6.4, 4.8, 1.5, cloth, armorDark, trim, outline);
        FighterArt.taperedSegment(g2, elbowF[0], elbowF[1], handFX, handFY, 5.2, 3.8, 1.2, armor, armorDark, trim, outline);

        int glowAlpha = (int) (75 + 55 * telegraph + 20 * Math.sin(phase * 2.6));
        FighterArt.drawWeapon(g2, type.getWeapon(), handFX, handFY, weaponAngle, 1.0,
                steel, edge, glow, glowAlpha);
        FighterArt.drawGauntletHand(g2, handFX, handFY, weaponAngle, 0.95, armor, trim, armorLight);

        if (state == State.STRIKE || state == State.WINDUP) {
            g2.setColor(new Color(glow.getRed(), glow.getGreen(), glow.getBlue(), (int) (150 * telegraph)));
            g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            double c = Math.cos(weaponAngle);
            double s = Math.sin(weaponAngle);
            double bx = handFX + c * 24;
            double by = handFY + s * 24;
            g2.draw(new Line2D.Double(bx, by, bx + c * 14 - s * 3, by + s * 14 + c * 3));
        }
    }

    private void drawShoulderPauldrons(
            Graphics2D g2, double shX, double shY, double px, double py, double ax, double ay,
            Color armor, Color armorLight, Color trim, Color glow, Color outline) {
        Path2D pL = new Path2D.Double();
        pL.moveTo(shX - px * 20, shY - py * 20 + 4);
        pL.quadTo(shX - px * 16, shY - py * 16 - 10, shX - px * 6, shY - py * 6);
        pL.lineTo(shX - px * 12, shY - py * 12 + 7);
        pL.closePath();
        g2.setColor(armorLight);
        g2.fill(pL);
        g2.setColor(outline);
        g2.draw(pL);

        Path2D pR = new Path2D.Double();
        pR.moveTo(shX + px * 20, shY + py * 20 + 4);
        pR.quadTo(shX + px * 16, shY + py * 16 - 10, shX + px * 6, shY + py * 6);
        pR.lineTo(shX + px * 12, shY + py * 12 + 7);
        pR.closePath();
        g2.setColor(armorLight);
        g2.fill(pR);
        g2.setColor(outline);
        g2.draw(pR);

        if (type.isElite() || type == EnemyType.CRYPT_SENTINEL || type == EnemyType.STAR_REAVER) {
            g2.setColor(trim);
            Path2D spike = new Path2D.Double();
            spike.moveTo(shX - px * 15, shY - py * 15 - 2);
            spike.lineTo(shX - px * 25 - ax * 13, shY - py * 25 - ay * 13);
            spike.lineTo(shX - px * 9, shY - py * 9);
            spike.closePath();
            g2.fill(spike);
            Path2D spike2 = new Path2D.Double();
            spike2.moveTo(shX + px * 15, shY + py * 15 - 2);
            spike2.lineTo(shX + px * 25 - ax * 11, shY + py * 25 - ay * 11);
            spike2.lineTo(shX + px * 9, shY + py * 9);
            spike2.closePath();
            g2.fill(spike2);
        }
    }

    private void drawEnemyHead(
            Graphics2D g2, double hx, double hy, double lean,
            Color armorDark, Color armorLight, Color cloth, Color trim, Color glow, Color outline) {
        g2.setStroke(new BasicStroke(7.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(armorDark);
        g2.draw(new Line2D.Double(hx - Math.sin(lean) * 12, hy + 13, hx, hy + 5));

        Path2D helm = new Path2D.Double();
        helm.moveTo(hx - 9, hy + 8);
        helm.lineTo(hx - 10, hy - 6);
        helm.quadTo(hx - 4, hy - 14, hx + 6, hy - 11);
        helm.lineTo(hx + 11, hy - 2);
        helm.lineTo(hx + 8, hy + 7);
        helm.lineTo(hx + 1, hy + 10);
        helm.closePath();
        g2.setPaint(new GradientPaint((float) hx, (float) (hy - 12), armorLight, (float) hx, (float) (hy + 10), armorDark));
        g2.fill(helm);
        g2.setColor(outline);
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(helm);

        switch (type) {
            case ASHEN_PENITENT -> {
                Path2D hood = new Path2D.Double();
                hood.moveTo(hx - 12, hy + 9);
                hood.quadTo(hx - 16, hy - 14, hx, hy - 15);
                hood.lineTo(hx + 9, hy - 10);
                hood.lineTo(hx - 2, hy - 6);
                hood.lineTo(hx - 7, hy + 8);
                hood.closePath();
                g2.setColor(cloth);
                g2.fill(hood);
                g2.setColor(outline);
                g2.draw(hood);
            }
            case CRYPT_SENTINEL, CHAIN_EXECUTIONER -> {
                g2.setColor(trim);
                Path2D horn = new Path2D.Double();
                horn.moveTo(hx - 4, hy - 11);
                horn.lineTo(hx - 11, hy - 23);
                horn.lineTo(hx + 1, hy - 11);
                horn.closePath();
                g2.fill(horn);
                Path2D horn2 = new Path2D.Double();
                horn2.moveTo(hx + 3, hy - 10);
                horn2.lineTo(hx + 9, hy - 21);
                horn2.lineTo(hx + 7, hy - 9);
                horn2.closePath();
                g2.fill(horn2);
            }
            case VOID_ACOLYTE, STAR_REAVER -> {
                g2.setColor(trim);
                Path2D crest = new Path2D.Double();
                crest.moveTo(hx - 8, hy - 10);
                crest.lineTo(hx + 2, hy - 22);
                crest.lineTo(hx + 8, hy - 9);
                crest.closePath();
                g2.fill(crest);
            }
            case CRIMSON_GUARD -> {
                g2.setColor(new Color(170, 26, 30));
                Path2D plume = new Path2D.Double();
                plume.moveTo(hx - 4, hy - 11);
                plume.quadTo(hx - 16, hy - 22, hx - 22, hy - 8);
                plume.quadTo(hx - 12, hy - 9, hx - 4, hy - 8);
                plume.closePath();
                g2.fill(plume);
            }
            case PRISM_BLADE -> {
                g2.setColor(trim);
                g2.draw(new Line2D.Double(hx - 5, hy - 11, hx - 9, hy - 19));
                g2.draw(new Line2D.Double(hx + 3, hy - 10, hx + 7, hy - 18));
            }
            case MIRROR_ECHO -> {
                g2.setColor(FighterArt.alpha(glow, 180));
                g2.draw(new Ellipse2D.Double(hx - 14, hy - 20, 28, 8));
            }
        }

        g2.setColor(new Color(glow.getRed(), glow.getGreen(), glow.getBlue(), 240));
        g2.fill(new RoundRectangle2D.Double(hx + 2, hy - 3.5, 6.5, 2.6, 1.5, 1.5));
        if (type.hasCloak()) {
            g2.setColor(cloth.darker());
            Path2D collar = new Path2D.Double();
            collar.moveTo(hx - 10, hy + 6);
            collar.quadTo(hx, hy + 14, hx + 9, hy + 5);
            collar.lineTo(hx + 8, hy + 13);
            collar.quadTo(hx, hy + 19, hx - 9, hy + 13);
            collar.closePath();
            g2.fill(collar);
        }
    }
}
