package model;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

/**
 * Player-controlled hero: movement, jump/dash/backstep, guard and parry, the
 * light/heavy/air attack state machine, relics and weapon/equipment bonuses.
 * <p>
 * The class extends {@link Combatant} for health/poise/knockback handling and
 * delegates visuals to {@link ProtagonistAnimator} so gameplay timings stay
 * independent from animation playback. Attacks follow a WINDUP -> ACTIVE ->
 * RECOVERY phase progression; a {@link Strike} is only handed to the engine
 * during the active window.
 */
public class PlayerEntity extends Combatant {
    /** The three attack flavours; each has its own timing table and damage values. */
    public enum AttackKind { LIGHT, HEAVY, AIR }

    /** Lifecycle of a single swing: idle, preparing, damaging, or cooling down. */
    public enum AttackPhase { NONE, WINDUP, ACTIVE, RECOVERY }
    public enum AnimationState { IDLE, RUN, JUMP, FALL, LAND, CROUCH, DASH, GUARD, ATTACK, HURT, KNOCKDOWN, GETUP, VICTORY, DEAD }
    public enum MoveVariant {
        COMBO_1, COMBO_2, COMBO_3,
        SPIN_KICK, FRONT_KICK, HIGH_KICK, LOW_SWEEP,
        LIGHT_PUNCH, HEAVY_PUNCH, UPPERCUT,
        HEAVY_CLEAVE, HEAVY_LOW, HEAVY_UP, AIR_DIVE, AIR_HEAVY
    }

    /**
     * Immutable snapshot of one active hit, produced once per swing and consumed
     * by the combat engine to resolve damage, poise damage, knockback and waves.
     */
    public static final class Strike {
        public final AttackKind kind;
        public final int damage;
        public final int poiseDamage;
        public final double reach;
        public final double halfArcRad;
        public final double knockback;
        public final double aimAngle;
        public final int step;
        public final Projectile wave;
        public final MoveVariant variant;
        public final boolean knockdown;
        public final double critChance;
        public final Rectangle2D.Double hitbox;

        public Strike(
                AttackKind kind,
                int damage,
                int poiseDamage,
                double reach,
                double halfArcRad,
                double knockback,
                double aimAngle,
                int step,
                Projectile wave) {
            this(kind, damage, poiseDamage, reach, halfArcRad, knockback, aimAngle, step, wave,
                    MoveVariant.COMBO_1, false, 0.14, null);
        }

        public Strike(
                AttackKind kind,
                int damage,
                int poiseDamage,
                double reach,
                double halfArcRad,
                double knockback,
                double aimAngle,
                int step,
                Projectile wave,
                MoveVariant variant,
                boolean knockdown,
                double critChance) {
            this(kind, damage, poiseDamage, reach, halfArcRad, knockback, aimAngle, step, wave,
                    variant, knockdown, critChance, null);
        }

        public Strike(
                AttackKind kind,
                int damage,
                int poiseDamage,
                double reach,
                double halfArcRad,
                double knockback,
                double aimAngle,
                int step,
                Projectile wave,
                MoveVariant variant,
                boolean knockdown,
                double critChance,
                Rectangle2D.Double hitbox) {
            this.kind = kind;
            this.damage = damage;
            this.poiseDamage = poiseDamage;
            this.reach = reach;
            this.halfArcRad = halfArcRad;
            this.knockback = knockback;
            this.aimAngle = aimAngle;
            this.step = step;
            this.wave = wave;
            this.variant = variant;
            this.knockdown = knockdown;
            this.critChance = critChance;
            this.hitbox = hitbox;
        }
    }

    // ---- Core tuning: movement, i-frames and ability cooldowns ------------
    private static final int BASE_MAX_HP = 120;
    private static final double BASE_SPEED = 650.0;
    private static final double JUMP_VELOCITY = -840.0;
    private static final double GRAVITY = 2500.0;
    private static final double DASH_SPEED = 1320.0;
    private static final double DASH_DURATION = 0.11;
    private static final double DASH_IFRAMES = 0.24;
    private static final double DASH_COOLDOWN = 0.34;
    private static final double BACKSTEP_SPEED = 900.0;
    private static final double BACKSTEP_DURATION = 0.11;
    private static final double BACKSTEP_COOLDOWN = 0.32;
    private static final double PARRY_WINDOW = 0.22;
    private static final double PARRY_COOLDOWN = 0.56;
    private static final double GUARD_DAMAGE_MULTIPLIER = 0.35;
    private static final double RELIC_COST = 50.0;
    private static final double RELIC_COOLDOWN = 3.2;
    private static final double COMBO_WINDOW = 0.72;
    private static final double SLASH_FADE = 0.13;
    private static final double DEATH_ANIM_SEC = 1.0;
    private static final int MAX_JUMPS = 2;
    private static final double RIG_SCALE = 1.14;

    // ---- Attack frame data: three-hit light combo, heavy and air dive -----
    private static final double[] LIGHT_WINDUP = {0.030, 0.028, 0.036};
    private static final double[] LIGHT_ACTIVE = {0.056, 0.056, 0.070};
    private static final double[] LIGHT_RECOVER = {0.138, 0.158, 0.165};
    private static final int[] LIGHT_DAMAGE = {16, 16, 27};
    private static final int[] LIGHT_POISE = {16, 18, 30};
    private static final double HEAVY_WINDUP = 0.130;
    private static final double HEAVY_ACTIVE = 0.075;
    private static final double HEAVY_RECOVER = 0.16;
    private static final double AIR_WINDUP = 0.030;
    private static final double AIR_ACTIVE = 0.085;
    private static final double AIR_RECOVER = 0.12;

    private final ProtagonistAnimator animator = new ProtagonistAnimator();

    private String levelEvolutionId = "LEVEL_1";
    private WeaponStyle weaponStyle = WeaponStyle.TWIN_CURVED;
    private EquipmentLoadout loadout = new EquipmentLoadout();
    private boolean customWeaponEquipped;
    private boolean grounded = true;
    private boolean facingRight = true;
    private int jumpsUsed;
    private boolean airAttackUsed;
    private double damageMultiplier = 1.0;
    private double defenseReduction = 0.0;
    private double echoGainMult = 1.0;
    private double gearCritBonus = 0.0;
    private double gearSpeedMult = 1.0;
    private double lastSpeedSettingMult = 1.0;
    private int skillHpBonus;
    private double skillDmgBonus;
    private double skillSpeedBonus;
    private double skillCritBonus;

    private AttackKind attackKind = AttackKind.LIGHT;
    private AttackPhase attackPhase = AttackPhase.NONE;
    private MoveVariant moveVariant = MoveVariant.COMBO_1;
    private int comboIndex;
    private int comboStep;
    private double attackTimer;
    private double attackPhaseDur = 1.0;
    private double activeDur = 0.1;
    private double recoverDur = 0.15;
    private double attackTotalDur = 0.30;
    private double attackElapsed;
    private Strike queuedStrike;
    private double comboWindowTimer;
    private double slashFxTimer;
    private double slashCenter;
    private double slashRadius = 96;
    private double slashSweep = 2.4;
    private double slashThickness = 20;

    private boolean guardHeld;
    private boolean crouchHeld;
    private boolean upHeld;
    private double lastMoveInputX;
    private double runHoldTime;
    private double landTimer;
    private double knockdownTimer;
    private double getupTimer;
    private boolean victoryPose;
    private double riposteTimer;

    private double parryWindowTimer;
    private double parryCooldownTimer;
    private double parryFlashTimer;
    private double guardFlashTimer;
    private double guardTime;

    private double dashTimer;
    private double dashCooldownTimer;
    private double dashDir = 1.0;
    private double teleportFlashTimer;
    private double backstepTimer;
    private double backstepCooldown;
    private double backstepVx;
    private double hurtTimer;
    private double hurtVx;

    private double energy = 50.0;
    private double relicCooldownTimer;
    private double relicFlashTimer;
    private double blinkCooldownTimer;
    private double kunaiCooldownTimer;
    private double rageCooldownTimer;
    private double rageTimer;
    private double deathTimer;
    private int score;
    private double aimAngle;

    private double animPhase;
    private double walkVx;
    private double slashClock;
    private boolean overrideClipActive;
    private ProtagonistAnimator.Clip overrideClip = ProtagonistAnimator.Clip.IDLE;
    private double overrideTime;
    private int overrideVariant;

    private final Deque<double[]> afterimages = new ArrayDeque<>();
    private double afterimageTimer;

    public PlayerEntity(double x, double y) {
        super(x, y, 26, BASE_MAX_HP, BASE_SPEED);
        setPoiseCapacity(30);
        setY(GameLimits.FLOOR_Y);
        setActive(true);
    }

    /**
     * Picks the default weapon for the level's evolution theme unless the player
     * has explicitly equipped a custom weapon through the armory.
     */
    public void setLevelEvolutionId(String levelId) {
        if (levelId != null && !levelId.isBlank()) {
            this.levelEvolutionId = levelId;
            if (!customWeaponEquipped) {
                this.weaponStyle = WeaponStyle.forLevelId(levelId);
            }
        }
    }

    public String getLevelEvolutionId() { return levelEvolutionId; }
    public WeaponStyle getWeaponStyle() { return weaponStyle; }
    public EquipmentLoadout getEquipmentLoadout() { return loadout; }

    public void setWeaponStyle(WeaponStyle style) {
        if (style != null) {
            this.weaponStyle = style;
            this.customWeaponEquipped = true;
            this.loadout.setWeapon(style);
            this.animator.setWeaponFamily(style.getAnimFamily());
        }
    }

    public void setEquipmentLoadout(EquipmentLoadout next) {
        if (next == null) return;
        this.loadout = next;
        if (next.getWeapon() != null) {
            this.weaponStyle = next.getWeapon();
            this.customWeaponEquipped = true;
        }
        applyEquipmentStats();
    }

    public void equipGearItem(EquipmentItem item) {
        if (item == null) return;
        this.loadout.equipItem(item);
        applyEquipmentStats();
    }

    /**
     * Translates the four progression ranks (vitality, might, agility, mastery)
     * into flat stat bonuses, then recomputes derived equipment stats.
     */
    public void applyProgressionBonuses(PlayerProgress progress) {
        if (progress == null) return;
        this.skillHpBonus = progress.getVitalityRank() * 12;
        this.skillDmgBonus = progress.getMightRank() * 0.06;
        this.skillSpeedBonus = progress.getAgilityRank() * 0.05;
        this.skillCritBonus = progress.getMasteryRank() * 0.04;
        applyEquipmentStats();
    }

    /**
     * Recomputes max HP, damage/defense/speed/crit/echo multipliers and the
     * animator weapon family from the current loadout plus skill bonuses.
     * Raising max HP also heals the hero by the gained amount, and a hero who
     * was already full stays full.
     */
    public void applyEquipmentStats() {
        int targetMax = BASE_MAX_HP + loadout.totalHpBonus() + skillHpBonus;
        boolean wasFull = getHp() >= getMaxHp();
        int oldMax = getMaxHp();
        setMaxHp(targetMax);
        if (wasFull) {
            setHp(targetMax);
        } else if (targetMax > oldMax) {
            setHp(Math.min(targetMax, getHp() + (targetMax - oldMax)));
        }
        this.damageMultiplier = loadout.totalDamageMultiplier() + skillDmgBonus;
        this.defenseReduction = loadout.totalDefenseReduction();
        this.gearSpeedMult = loadout.totalSpeedMultiplier() + skillSpeedBonus;
        this.gearCritBonus = loadout.totalCritBonus() + skillCritBonus;
        this.echoGainMult = loadout.totalEchoBonus();
        setSpeed(BASE_SPEED * lastSpeedSettingMult * gearSpeedMult);
        if (weaponStyle != null) {
            this.animator.setWeaponFamily(weaponStyle.getAnimFamily());
        }
    }

    public ProtagonistAnimator.Clip getActiveClip() { return animator.getCurrentClip(); }

    public void setClipPreview(ProtagonistAnimator.Clip clip, double normalizedTime, int variant) {
        if (clip == null) {
            overrideClipActive = false;
            return;
        }
        overrideClipActive = true;
        overrideClip = clip;
        overrideTime = normalizedTime;
        overrideVariant = variant;
    }

    public void clearClipPreview() {
        overrideClipActive = false;
    }

    /**
     * Resets every transient combat timer and places the hero at a fixed spot,
     * used when a boss intro or finisher cinematic takes over control.
     */
    public void haltForCinematic(boolean faceRight, double x) {
        attackPhase = AttackPhase.NONE;
        attackTimer = 0;
        attackPhaseDur = 0.01;
        attackElapsed = 0;
        queuedStrike = null;
        dashTimer = 0;
        backstepTimer = 0;
        hurtTimer = 0;
        knockdownTimer = 0;
        getupTimer = 0;
        guardHeld = false;
        crouchHeld = false;
        victoryPose = false;
        landTimer = 0;
        slashFxTimer = 0;
        comboWindowTimer = 0;
        walkVx = 0;
        hurtVx = 0;
        backstepVx = 0;
        runHoldTime = 0;
        facingRight = faceRight;
        setX(x);
        grounded = true;
        setVy(0);
        setY(GameLimits.FLOOR_Y);
    }

    public void applySettings(GameSettings settings) {
        if (settings == null) return;
        this.lastSpeedSettingMult = settings.getSpeedMultiplier();
        setSpeed(BASE_SPEED * lastSpeedSettingMult * gearSpeedMult);
    }

    public boolean isGrounded() { return grounded; }
    public double getWalkVx() { return walkVx; }

    public void setGrounded(boolean grounded) {
        this.grounded = grounded;
        if (grounded) {
            setY(GameLimits.FLOOR_Y);
            setVy(0);
            jumpsUsed = 0;
            airAttackUsed = false;
        }
    }

    public boolean isFacingRight() { return facingRight; }
    public void setFacingRight(boolean right) {
        if (attackPhase == AttackPhase.NONE && dashTimer <= 0 && knockdownTimer <= 0) {
            this.facingRight = right;
        }
    }
    public void faceTargetX(double targetX) {
        if (attackPhase == AttackPhase.NONE && dashTimer <= 0 && knockdownTimer <= 0 && Math.abs(targetX - getX()) > 6.0) {
            facingRight = targetX >= getX();
        }
    }

    public boolean isCrouching() { return crouchHeld && grounded && attackPhase == AttackPhase.NONE && !guardHeld && dashTimer <= 0 && knockdownTimer <= 0; }
    public void setCrouching(boolean crouchHeld) { this.crouchHeld = crouchHeld; }
    public void setDirectionalContext(double moveX, boolean upHeld, boolean downHeld) {
        this.lastMoveInputX = moveX;
        this.upHeld = upHeld;
        this.crouchHeld = downHeld;
    }
    public double getHurtHeight() { return isCrouching() ? 66.0 : (knockdownTimer > 0 ? 44.0 : 124.0); }

    public Rectangle2D.Double getHurtbox() {
        double h = getHurtHeight();
        double hw = isCrouching() ? 24.0 : 22.0;
        return new Rectangle2D.Double(getX() - hw, getY() - h, hw * 2.0, h);
    }

    public Rectangle2D.Double getActiveHitbox() {
        if (attackPhase != AttackPhase.ACTIVE) return null;
        return buildHitboxFor(moveVariant, attackKind, aimAngle);
    }

    private Rectangle2D.Double buildHitboxFor(MoveVariant mv, AttackKind kind, double aim) {
        double dir = facingRight ? 1.0 : -1.0;
        if (Math.abs(Math.cos(aim)) > 0.25) {
            dir = Math.cos(aim) >= 0 ? 1.0 : -1.0;
        }
        double reachMult = weaponStyle != null ? weaponStyle.getReachMult() : 1.0;
        double w;
        double h;
        double topOffset;
        if (kind == AttackKind.AIR || mv == MoveVariant.AIR_DIVE || mv == MoveVariant.AIR_HEAVY) {
            w = 98 * reachMult;
            h = 84;
            topOffset = 88;
        } else if (mv == MoveVariant.LOW_SWEEP || mv == MoveVariant.HEAVY_LOW) {
            w = 104 * reachMult;
            h = 52;
            topOffset = 52;
        } else if (mv == MoveVariant.HIGH_KICK || mv == MoveVariant.UPPERCUT || mv == MoveVariant.HEAVY_UP) {
            w = 98 * reachMult;
            h = 108;
            topOffset = 148;
        } else if (kind == AttackKind.HEAVY) {
            w = 118 * reachMult;
            h = 104;
            topOffset = 132;
        } else {
            w = (94 + comboIndex * 8) * reachMult;
            h = 88;
            topOffset = 122;
        }
        double hx = dir >= 0 ? getX() + 6 : getX() - 6 - w;
        return new Rectangle2D.Double(hx, getY() - topOffset, w, h);
    }

    public void setVictoryPose(boolean victory) { this.victoryPose = victory; }
    public boolean isKnockedDown() { return knockdownTimer > 0 || getupTimer > 0; }
    public boolean hasRiposteReady() { return riposteTimer > 0; }
    public MoveVariant getMoveVariant() { return moveVariant; }

    public boolean isSlashing() { return attackPhase != AttackPhase.NONE; }
    public boolean isAttackInProgress() { return attackPhase == AttackPhase.WINDUP || attackPhase == AttackPhase.ACTIVE; }
    public boolean isDashing() { return dashTimer > 0; }
    public AttackPhase getAttackPhase() { return attackPhase; }
    public AttackKind getAttackKind() { return attackKind; }
    public int getComboStep() { return comboStep; }
    public double getComboWindowRatio() { return Math.max(0.0, comboWindowTimer / COMBO_WINDOW); }
    public boolean isGuarding() { return guardHeld && isAlive() && !isStaggered() && knockdownTimer <= 0; }
    public boolean isParryWindowOpen() { return parryWindowTimer > 0 && parryCooldownTimer <= 0; }
    public double getParryWindowRatio() { return Math.max(0.0, parryWindowTimer / PARRY_WINDOW); }
    public double getParryCooldownRatio() { return parryCooldownTimer <= 0 ? 1.0 : 1.0 - parryCooldownTimer / PARRY_COOLDOWN; }
    public double getParryFlashTimer() { return parryFlashTimer; }
    public double getGuardFlashTimer() { return guardFlashTimer; }
    public double getGuardTime() { return guardTime; }
    public double getRelicFlashTimer() { return relicFlashTimer; }
    public boolean isDeadAnimating() { return getHp() <= 0 && deathTimer < DEATH_ANIM_SEC; }
    public double getDeathProgress() { return Math.min(1.0, deathTimer / DEATH_ANIM_SEC); }
    public boolean isHurt() { return hurtTimer > 0; }

    public boolean triggerJump() {
        if (!isAlive() || guardHeld || dashTimer > 0 || knockdownTimer > 0 || getupTimer > 0) return false;
        if (grounded) {
            grounded = false;
            crouchHeld = false;
            setVy(JUMP_VELOCITY);
            jumpsUsed = 1;
            airAttackUsed = false;
            if (attackPhase == AttackPhase.WINDUP) cancelAttack();
            return true;
        }
        if (jumpsUsed < MAX_JUMPS) {
            setVy(JUMP_VELOCITY * 0.94);
            jumpsUsed++;
            return true;
        }
        return false;
    }

    public boolean triggerBackstep() {
        if (!isAlive() || !grounded || guardHeld || dashTimer > 0 || backstepTimer > 0
                || backstepCooldown > 0 || attackPhase != AttackPhase.NONE || knockdownTimer > 0) {
            return false;
        }
        backstepTimer = BACKSTEP_DURATION;
        backstepCooldown = BACKSTEP_COOLDOWN;
        backstepVx = (facingRight ? -1.0 : 1.0) * BACKSTEP_SPEED;
        return true;
    }

    public boolean canDash() {
        return isAlive() && dashCooldownTimer <= 0 && dashTimer <= 0 && !guardHeld && knockdownTimer <= 0 && getupTimer <= 0;
    }

    public boolean triggerDash(double inputDirX, double inputDirY) {
        if (!canDash()) return false;
        double dir = Math.abs(inputDirX) > 0.1 ? Math.signum(inputDirX) : (facingRight ? 1.0 : -1.0);
        dashDir = dir;
        facingRight = dir > 0;
        dashTimer = DASH_DURATION;
        dashCooldownTimer = DASH_COOLDOWN;
        setInvulnerableTimer(DASH_IFRAMES);
        if (attackPhase != AttackPhase.NONE) cancelAttack();
        comboStep = 0;
        return true;
    }

    public boolean triggerShadowBlink(double targetX) {
        if (!isAlive() || dashCooldownTimer > 0 || knockdownTimer > 0) return false;
        double behindOffset = targetX >= getX() ? 92.0 : -92.0;
        double destX = Math.max(GameLimits.MIN_X + 24, Math.min(GameLimits.MAX_X - 24, targetX + behindOffset));
        for (int i = 0; i < 4; i++) {
            double ax = FighterArt.lerp(getX(), destX, i / 4.0);
            afterimages.addLast(new double[]{ax, getY(), 0.95 - i * 0.12, facingRight ? 1.0 : -1.0});
        }
        setX(destX);
        facingRight = targetX >= getX();
        dashCooldownTimer = DASH_COOLDOWN;
        teleportFlashTimer = 0.24;
        setInvulnerableTimer(DASH_IFRAMES);
        if (attackPhase != AttackPhase.NONE) cancelAttack();
        return true;
    }

    public boolean canAttack() {
        return isAlive() && !guardHeld && dashTimer <= 0 && hurtTimer <= 0 && knockdownTimer <= 0 && getupTimer <= 0;
    }

    public void requestLightAttack() {
        if (!canAttack()) return;
        if (attackPhase == AttackPhase.NONE) {
            if (!grounded) {
                if (airAttackUsed) return;
                aimFacing();
                moveVariant = MoveVariant.AIR_DIVE;
                startAttack(AttackKind.AIR, 0);
            } else {
                boolean backwardInput = Math.abs(lastMoveInputX) > 0.1
                        && ((lastMoveInputX < 0 && facingRight) || (lastMoveInputX > 0 && !facingRight));
                aimFacing();
                if (crouchHeld) {
                    moveVariant = MoveVariant.LOW_SWEEP;
                    startAttack(AttackKind.LIGHT, 0);
                } else if (backwardInput) {
                    moveVariant = MoveVariant.SPIN_KICK;
                    startAttack(AttackKind.LIGHT, 0);
                } else if (upHeld) {
                    moveVariant = MoveVariant.UPPERCUT;
                    startAttack(AttackKind.LIGHT, 0);
                } else {
                    moveVariant = comboStep == 1 ? MoveVariant.COMBO_2
                            : (comboStep == 2 ? MoveVariant.COMBO_3 : MoveVariant.COMBO_1);
                    startAttack(AttackKind.LIGHT, comboStep);
                }
            }
        } else if (attackPhase == AttackPhase.RECOVERY) {
            if (attackKind == AttackKind.LIGHT && grounded) {
                aimFacing();
                int next = (comboIndex + 1) % 3;
                moveVariant = next == 1 ? MoveVariant.COMBO_2
                        : (next == 2 ? MoveVariant.COMBO_3 : MoveVariant.COMBO_1);
                startAttack(AttackKind.LIGHT, next);
            } else if (attackKind == AttackKind.AIR && grounded && !airAttackUsed) {
                aimFacing();
                moveVariant = MoveVariant.COMBO_1;
                startAttack(AttackKind.LIGHT, comboStep);
            }
        }
    }

    public void requestHeavyAttack() {
        if (!canAttack() || !grounded) return;
        if (attackPhase == AttackPhase.NONE || attackPhase == AttackPhase.RECOVERY) {
            boolean backwardInput = Math.abs(lastMoveInputX) > 0.1
                    && ((lastMoveInputX < 0 && facingRight) || (lastMoveInputX > 0 && !facingRight));
            aimFacing();
            if (crouchHeld) {
                moveVariant = MoveVariant.HEAVY_LOW;
            } else if (upHeld) {
                moveVariant = MoveVariant.HEAVY_UP;
            } else if (backwardInput) {
                moveVariant = MoveVariant.HEAVY_PUNCH;
            } else {
                moveVariant = MoveVariant.HEAVY_CLEAVE;
            }
            startAttack(AttackKind.HEAVY, 0);
        }
    }

    public void triggerMartialMove(MoveVariant variant) {
        if (!canAttack()) return;
        if (variant == null) {
            requestLightAttack();
            return;
        }
        moveVariant = variant;
        if (variant == MoveVariant.AIR_DIVE || variant == MoveVariant.AIR_HEAVY) {
            if (grounded || airAttackUsed) return;
            startAttack(AttackKind.AIR, 0);
        } else if (variant == MoveVariant.HEAVY_CLEAVE || variant == MoveVariant.HEAVY_LOW || variant == MoveVariant.HEAVY_UP) {
            if (!grounded) return;
            startAttack(AttackKind.HEAVY, 0);
        } else {
            if (!grounded) return;
            int step = variant == MoveVariant.COMBO_2 ? 1 : (variant == MoveVariant.COMBO_3 ? 2 : 0);
            startAttack(AttackKind.LIGHT, step);
        }
    }

    private void aimFacing() {
        double a = aimAngle;
        if (Math.abs(Math.cos(a)) > 0.15) {
            facingRight = Math.cos(a) > 0;
        }
    }

    private void startAttack(AttackKind kind, int step) {
        attackKind = kind;
        attackPhase = AttackPhase.WINDUP;
        comboIndex = kind == AttackKind.LIGHT ? Math.max(0, Math.min(2, step)) : 0;
        if (kind == AttackKind.LIGHT && (moveVariant == MoveVariant.COMBO_1
                || moveVariant == MoveVariant.COMBO_2 || moveVariant == MoveVariant.COMBO_3)) {
            comboStep = comboIndex;
        }
        double sp = weaponStyle.getSpeedMult() * (rageTimer > 0 ? 1.30 : 1.0);
        switch (kind) {
            case LIGHT -> {
                if (moveVariant == MoveVariant.COMBO_1 || moveVariant == MoveVariant.COMBO_2 || moveVariant == MoveVariant.COMBO_3) {
                    if (weaponStyle == WeaponStyle.TWIN_CURVED) {
                        attackTimer = LIGHT_WINDUP[comboIndex];
                        activeDur = LIGHT_ACTIVE[comboIndex];
                        recoverDur = LIGHT_RECOVER[comboIndex];
                    } else {
                        double linkFactor = comboIndex == 2 ? 1.18 : 1.0;
                        attackTimer = weaponStyle.getLightWindup() * linkFactor;
                        activeDur = weaponStyle.getLightActive() * linkFactor;
                        recoverDur = weaponStyle.getLightRecover() * (comboIndex == 2 ? 1.12 : 1.0);
                    }
                } else {
                    attackTimer = Math.max(0.025, 0.042 / sp);
                    activeDur = Math.max(0.050, 0.070 / sp);
                    recoverDur = Math.max(0.095, 0.135 / sp);
                }
            }
            case HEAVY -> {
                if (weaponStyle == WeaponStyle.TWIN_CURVED) {
                    attackTimer = HEAVY_WINDUP;
                    activeDur = HEAVY_ACTIVE;
                    recoverDur = HEAVY_RECOVER;
                } else {
                    attackTimer = weaponStyle.getHeavyWindup();
                    activeDur = weaponStyle.getHeavyActive();
                    recoverDur = weaponStyle.getHeavyRecover();
                }
            }
            case AIR -> {
                attackTimer = AIR_WINDUP;
                activeDur = AIR_ACTIVE;
                recoverDur = AIR_RECOVER;
                airAttackUsed = true;
            }
        }
        attackPhaseDur = Math.max(0.01, attackTimer);
        attackTotalDur = Math.max(0.05, attackTimer + activeDur + recoverDur);
        attackElapsed = 0.0;
        queuedStrike = null;
        slashFxTimer = 0;
    }

    private void cancelAttack() {
        attackPhase = AttackPhase.NONE;
        attackTimer = 0;
        queuedStrike = null;
    }

    private void advanceAttackPhase() {
        switch (attackPhase) {
            case WINDUP -> {
                attackPhase = AttackPhase.ACTIVE;
                attackTimer = activeDur;
                attackPhaseDur = Math.max(0.01, activeDur);
                chargeStrike();
            }
            case ACTIVE -> {
                attackPhase = AttackPhase.RECOVERY;
                attackTimer = recoverDur;
                attackPhaseDur = Math.max(0.01, recoverDur);
                slashFxTimer = SLASH_FADE;
            }
            case RECOVERY -> {
                boolean wasComboLight = attackKind == AttackKind.LIGHT
                        && (moveVariant == MoveVariant.COMBO_1 || moveVariant == MoveVariant.COMBO_2 || moveVariant == MoveVariant.COMBO_3);
                attackPhase = AttackPhase.NONE;
                attackTimer = 0;
                if (wasComboLight) {
                    comboStep = (comboIndex + 1) % 3;
                    comboWindowTimer = COMBO_WINDOW;
                } else {
                    comboStep = 0;
                    comboWindowTimer = 0;
                }
            }
            default -> { }
        }
    }

    private void chargeStrike() {
        double aim = aimAngle;
        slashCenter = aim;
        double reachMult = weaponStyle.getReachMult();
        double dmgMult = weaponStyle.getDamageMult();
        double poiseMult = weaponStyle.getPoiseMult();
        double riposteBonus = riposteTimer > 0 ? 1.35 : 1.0;
        if (riposteTimer > 0) riposteTimer = 0;

        Rectangle2D.Double box = buildHitboxFor(moveVariant, attackKind, aim);

        switch (attackKind) {
            case LIGHT -> {
                if (moveVariant == MoveVariant.SPIN_KICK || moveVariant == MoveVariant.HIGH_KICK) {
                    int dmg = scaleDamage((int) Math.round(21 * dmgMult * riposteBonus));
                    int poise = (int) Math.round(28 * poiseMult);
                    queuedStrike = new Strike(AttackKind.LIGHT, dmg, poise, 112, 0.95, 410, aim, 0, null,
                            moveVariant, false, weaponStyle.getCritChance() + 0.08, box);
                    slashRadius = 96;
                    slashSweep = -2.1;
                    slashThickness = 18;
                } else if (moveVariant == MoveVariant.FRONT_KICK) {
                    int dmg = scaleDamage((int) Math.round(18 * dmgMult * riposteBonus));
                    int poise = (int) Math.round(24 * poiseMult);
                    queuedStrike = new Strike(AttackKind.LIGHT, dmg, poise, 108, 0.85, 340, aim, 0, null,
                            MoveVariant.FRONT_KICK, false, weaponStyle.getCritChance() + 0.05, box);
                    slashRadius = 88;
                    slashSweep = 1.4;
                    slashThickness = 14;
                } else if (moveVariant == MoveVariant.LOW_SWEEP) {
                    int dmg = scaleDamage((int) Math.round(19 * dmgMult * riposteBonus));
                    int poise = (int) Math.round(28 * poiseMult);
                    queuedStrike = new Strike(AttackKind.LIGHT, dmg, poise, 118 * reachMult, 0.95, 220, aim, 0, null,
                            MoveVariant.LOW_SWEEP, true, weaponStyle.getCritChance(), box);
                    slashRadius = 104;
                    slashSweep = 2.4;
                    slashThickness = 18;
                } else if (moveVariant == MoveVariant.UPPERCUT || moveVariant == MoveVariant.HEAVY_PUNCH) {
                    double upAim = Math.cos(aim) >= 0 ? -0.65 : -Math.PI + 0.65;
                    int dmg = scaleDamage((int) Math.round(23 * dmgMult * riposteBonus));
                    int poise = (int) Math.round(26 * poiseMult);
                    queuedStrike = new Strike(AttackKind.LIGHT, dmg, poise, 114 * reachMult, 1.05, 280, upAim, 0, null,
                            moveVariant, false, weaponStyle.getCritChance() + 0.10, box);
                    slashCenter = upAim;
                    slashRadius = 104;
                    slashSweep = -2.5;
                    slashThickness = 20;
                } else if (moveVariant == MoveVariant.LIGHT_PUNCH) {
                    int dmg = scaleDamage((int) Math.round(15 * dmgMult * riposteBonus));
                    int poise = (int) Math.round(16 * poiseMult);
                    queuedStrike = new Strike(AttackKind.LIGHT, dmg, poise, 96, 0.85, 160, aim, 0, null,
                            MoveVariant.LIGHT_PUNCH, false, weaponStyle.getCritChance() + 0.04, box);
                    slashRadius = 78;
                    slashSweep = 1.6;
                    slashThickness = 14;
                } else {
                    int dmg = scaleDamage((int) Math.round(LIGHT_DAMAGE[comboIndex] * dmgMult * riposteBonus));
                    int poise = (int) Math.round(LIGHT_POISE[comboIndex] * poiseMult);
                    double reach = (106 + comboIndex * 10) * reachMult;
                    double arc = 0.88 + comboIndex * 0.12;
                    double kb = comboIndex == 2 ? 420 : 170;
                    int waveDmg = comboIndex == 2 ? scaleDamage((int) Math.round(16 * dmgMult)) : scaleDamage(8);
                    double waveRadius = comboIndex == 2 ? 22 : 12;
                    double waveLife = comboIndex == 2 ? 0.56 : 0.22;
                    Projectile wave = createWave(aim, 620, waveDmg, waveRadius, waveLife);
                    queuedStrike = new Strike(AttackKind.LIGHT, dmg, poise, reach, arc, kb, aim, comboIndex, wave,
                            moveVariant, comboIndex == 2, weaponStyle.getCritChance() + gearCritBonus, box);
                    slashRadius = 98 + comboIndex * 8;
                    slashSweep = comboIndex == 1 ? -2.4 : 2.5;
                    slashThickness = comboIndex == 2 ? 26 : 20;
                }
            }
            case HEAVY -> {
                boolean low = moveVariant == MoveVariant.HEAVY_LOW;
                boolean up = moveVariant == MoveVariant.HEAVY_UP;
                boolean back = moveVariant == MoveVariant.HEAVY_PUNCH;
                double hAim = up ? (Math.cos(aim) >= 0 ? -0.58 : -Math.PI + 0.58) : aim;
                int dmg = scaleDamage((int) Math.round((back ? 42 : 46) * dmgMult * riposteBonus));
                Projectile wave = createWave(hAim, 650, scaleDamage(22), 25, 0.72);
                queuedStrike = new Strike(AttackKind.HEAVY, dmg, (int) Math.round(45 * poiseMult),
                        134 * reachMult, 1.08, low ? 340 : 520, hAim, 0, wave,
                        moveVariant, true, weaponStyle.getCritChance() + 0.12, box);
                slashCenter = hAim;
                slashRadius = 122;
                slashSweep = up ? -3.0 : 3.0;
                slashThickness = 30;
            }
            case AIR -> {
                double airAim = aim;
                if (Math.sin(airAim) < 0.3) {
                    airAim = Math.cos(airAim) >= 0 ? 0.85 : Math.PI - 0.85;
                }
                int base = moveVariant == MoveVariant.AIR_HEAVY ? 40 : 32;
                int dmg = scaleDamage((int) Math.round(base * dmgMult * riposteBonus));
                queuedStrike = new Strike(AttackKind.AIR, dmg, (int) Math.round(26 * poiseMult),
                        118 * reachMult, 0.95, 290, airAim, 0, null,
                        moveVariant, moveVariant == MoveVariant.AIR_HEAVY, weaponStyle.getCritChance() + 0.10, box);
                slashCenter = airAim;
                slashRadius = 104;
                slashSweep = 2.5;
                slashThickness = 24;
            }
        }
    }

    private Projectile createWave(double aim, double speed, int damage, double radius, double life) {
        Color c = weaponStyle != null ? weaponStyle.getTrailAccent() : accentFor(levelEvolutionId);
        double ox = getX() + Math.cos(aim) * 34;
        double oy = getY() - 94 + Math.sin(aim) * 34;
        return new Projectile(ox, oy, Math.cos(aim) * speed, Math.sin(aim) * speed,
                damage, true, c, radius, Projectile.Kind.CRESCENT, life, 0.0, 0.0);
    }

    public Strike pollStrike() {
        Strike s = queuedStrike;
        queuedStrike = null;
        return s;
    }

    public boolean strikeHits(Strike s, double targetX, double targetFeetY) {
        if (s == null) return false;
        if (s.hitbox != null) {
            Rectangle2D.Double targetHurt = new Rectangle2D.Double(targetX - 24, targetFeetY - 122, 48, 122);
            if (s.hitbox.intersects(targetHurt)) {
                return true;
            }
        }
        double cx = getX();
        double cy = getY() - (s.kind == AttackKind.AIR ? 34 : 88);
        double tx = targetX;
        double ty = targetFeetY - 52;
        double dx = tx - cx;
        double dy = ty - cy;
        double dist = Math.hypot(dx, dy);
        double reach = s.reach + (s.kind == AttackKind.AIR ? 72 : 46);
        if (dist > reach) return false;
        double ang = Math.atan2(dy, dx);
        double diff = Math.atan2(Math.sin(ang - s.aimAngle), Math.cos(ang - s.aimAngle));
        double arc = s.halfArcRad + (s.kind == AttackKind.AIR ? 0.5 : 0.15);
        return Math.abs(diff) <= arc;
    }

    public void setGuarding(boolean held) {
        if (!isAlive()) {
            this.guardHeld = false;
            return;
        }
        if (held) {
            if (!guardHeld) {
                guardTime = 0;
                if (parryCooldownTimer <= 0) parryWindowTimer = PARRY_WINDOW;
                if (attackPhase == AttackPhase.WINDUP) cancelAttack();
                comboStep = 0;
            }
            guardHeld = true;
        } else {
            guardHeld = false;
            parryWindowTimer = 0;
            guardTime = 0;
        }
    }

    public boolean tryParry() {
        if (!isAlive() || !guardHeld || parryWindowTimer <= 0 || parryCooldownTimer > 0) return false;
        parryWindowTimer = 0;
        parryCooldownTimer = PARRY_COOLDOWN;
        parryFlashTimer = 0.30;
        riposteTimer = 1.6;
        return true;
    }

    public boolean canUseRelic() {
        return isAlive() && energy >= RELIC_COST && relicCooldownTimer <= 0 && !guardHeld && knockdownTimer <= 0;
    }

    public boolean triggerRelic() {
        if (!canUseRelic()) return false;
        energy -= RELIC_COST;
        relicCooldownTimer = RELIC_COOLDOWN;
        relicFlashTimer = 0.50;
        heal(18);
        setInvulnerableTimer(0.35);
        comboStep = 0;
        return true;
    }

    public boolean triggerBlinkSkill(double targetX) {
        if (!isAlive() || energy < 25.0 || blinkCooldownTimer > 0 || guardHeld || knockdownTimer > 0) return false;
        energy -= 25.0;
        blinkCooldownTimer = 2.6;
        dashCooldownTimer = 0.0;
        triggerShadowBlink(targetX);
        dashCooldownTimer = 0.20;
        return true;
    }

    public boolean triggerRageSkill() {
        if (!isAlive() || energy < 40.0 || rageCooldownTimer > 0 || guardHeld || knockdownTimer > 0) return false;
        energy -= 40.0;
        rageCooldownTimer = 9.0;
        rageTimer = 5.0;
        setInvulnerableTimer(0.30);
        return true;
    }

    public boolean triggerKunaiSkill() {
        if (!isAlive() || energy < 15.0 || kunaiCooldownTimer > 0 || guardHeld || knockdownTimer > 0) return false;
        energy -= 15.0;
        kunaiCooldownTimer = 1.6;
        return true;
    }

    public boolean isRaging() { return rageTimer > 0; }
    public double getBlinkCooldownRatio() {
        double cd = blinkCooldownTimer <= 0 ? 1.0 : 1.0 - blinkCooldownTimer / 2.6;
        return Math.min(cd, Math.min(1.0, energy / 25.0));
    }
    public double getRageCooldownRatio() {
        double cd = rageCooldownTimer <= 0 ? 1.0 : 1.0 - rageCooldownTimer / 9.0;
        return Math.min(cd, Math.min(1.0, energy / 40.0));
    }
    public double getKunaiCooldownRatio() {
        double cd = kunaiCooldownTimer <= 0 ? 1.0 : 1.0 - kunaiCooldownTimer / 1.6;
        return Math.min(cd, Math.min(1.0, energy / 15.0));
    }

    public void setAimAngle(double aimAngle) {
        if (Double.isFinite(aimAngle)) {
            this.aimAngle = aimAngle;
            super.setAimAngle(aimAngle);
        }
    }

    public void triggerKnockdown(double attackerX) {
        if (!isAlive() || isInvulnerable() || knockdownTimer > 0) return;
        cancelAttack();
        knockdownTimer = 0.45;
        getupTimer = 0.25;
        hurtVx = (getX() >= attackerX ? 1.0 : -1.0) * 320.0;
        setInvulnerableTimer(0.45);
    }

    @Override
    public void takeDamage(int amount) {
        if (amount <= 0 || !isAlive() || isInvulnerable()) return;
        int mitigated = Math.max(1, (int) Math.round(amount * (1.0 - defenseReduction)));
        if (guardHeld && attackPhase == AttackPhase.NONE && hurtTimer <= 0) {
            int reduced = (int) Math.max(1, Math.round(mitigated * GUARD_DAMAGE_MULTIPLIER));
            super.takeDamage(reduced);
            guardFlashTimer = 0.16;
            hurtVx = (facingRight ? -1.0 : 1.0) * 90;
            hurtTimer = Math.max(hurtTimer, 0.08);
            return;
        }
        super.takeDamage(mitigated);
        if (getHp() > 0) {
            hurtTimer = 0.16;
            hurtVx = (facingRight ? -1.0 : 1.0) * 210;
            setInvulnerableTimer(0.24);
            cancelAttack();
            comboStep = 0;
            comboIndex = 0;
            dashTimer = 0;
            backstepTimer = 0;
        }
    }

    @Override
    protected void onDefeated() {
        deathTimer = 0;
        cancelAttack();
        guardHeld = false;
        crouchHeld = false;
        parryWindowTimer = 0;
        hurtTimer = 0;
        knockdownTimer = 0;
        getupTimer = 0;
        dashTimer = 0;
        backstepTimer = 0;
        setVx(0);
        setVy(0);
    }

    public void heal(int amount) {
        if (getHp() > 0 && amount > 0) {
            setHp(getHp() + amount);
        }
    }

    private void tickDeath(double dt) {
        deathTimer += dt;
        if (!grounded) {
            setVy(getVy() + GRAVITY * dt);
            double ny = getY() + getVy() * dt;
            if (ny >= GameLimits.FLOOR_Y) {
                ny = GameLimits.FLOOR_Y;
                setVy(0);
                grounded = true;
            }
            setY(ny);
        } else {
            setY(GameLimits.FLOOR_Y);
        }
        tickAfterimages(dt);
        syncAnimator(dt);
    }

    @Override
    public void update(double dt) {
        updateWithInput(0, 0, dt);
    }

    public void updateWithInput(double moveX, double moveY, double dt) {
        if (dt <= 0) return;
        dt = Math.min(dt, 0.05);
        tickTimers(dt);
        tickCooldowns(dt);
        tickAfterimages(dt);
        slashClock += dt;

        if (getHp() <= 0) {
            tickDeath(dt);
            return;
        }

        double moveDir = Math.abs(moveX) > 0.01 ? Math.signum(moveX) : 0.0;
        if (dashTimer > 0) dashTimer = Math.max(0.0, dashTimer - dt);
        if (backstepTimer > 0) backstepTimer = Math.max(0.0, backstepTimer - dt);
        if (hurtTimer > 0) hurtTimer = Math.max(0.0, hurtTimer - dt);
        if (landTimer > 0) landTimer = Math.max(0.0, landTimer - dt);
        if (riposteTimer > 0) riposteTimer = Math.max(0.0, riposteTimer - dt);
        if (teleportFlashTimer > 0) teleportFlashTimer = Math.max(0.0, teleportFlashTimer - dt);
        if (knockdownTimer > 0) {
            knockdownTimer = Math.max(0.0, knockdownTimer - dt);
            if (knockdownTimer <= 0 && getupTimer > 0) {
                setInvulnerableTimer(Math.max(0.32, getupTimer));
            }
        } else if (getupTimer > 0) {
            getupTimer = Math.max(0.0, getupTimer - dt);
        }

        double dx = 0.0;
        if (dashTimer > 0) {
            dx = dashDir * DASH_SPEED * dt;
            spawnAfterimage(0.018);
        } else if (backstepTimer > 0) {
            double k = backstepTimer / BACKSTEP_DURATION;
            dx = backstepVx * dt * (0.45 + 0.55 * k);
            spawnAfterimage(0.025);
        } else if (knockdownTimer > 0) {
            dx = hurtVx * dt * (knockdownTimer / 0.45) * 0.6;
        } else if (hurtTimer > 0) {
            dx = hurtVx * dt * (hurtTimer / 0.20);
        } else if (!victoryPose && getupTimer <= 0) {
            double target = 0.0;
            if (attackPhase == AttackPhase.ACTIVE) {
                double lunge = attackKind == AttackKind.AIR ? 150
                        : (moveVariant == MoveVariant.LOW_SWEEP ? 320
                        : (moveVariant == MoveVariant.SPIN_KICK || moveVariant == MoveVariant.HIGH_KICK ? 210
                        : (attackKind == AttackKind.HEAVY ? 310 : 255)));
                target = (facingRight ? 1.0 : -1.0) * lunge;
                spawnAfterimage(0.032);
            } else if (attackPhase == AttackPhase.NONE && !guardHeld && moveDir != 0) {
                boolean forward = (moveDir > 0 && facingRight) || (moveDir < 0 && !facingRight);
                double runBoost = (forward && runHoldTime > 0.22) ? 1.22 : 1.0;
                double mult = (isCrouching() ? 0.65 : (grounded ? runBoost : 0.94)) * (rageTimer > 0 ? 1.32 : 1.0);
                target = moveDir * getSpeed() * mult;
                if (grounded && Math.abs(aimAngle) < 0.001 && Math.abs(lastMoveInputX) < 0.01) {
                    facingRight = moveDir > 0;
                }
            }
            dx = target * dt;
        }
        walkVx = dx / dt;
        if (Math.abs(walkVx) > 20 && grounded && attackPhase == AttackPhase.NONE && !guardHeld && dashTimer <= 0 && backstepTimer <= 0) {
            runHoldTime += dt;
        } else {
            runHoldTime = 0.0;
        }

        setX(Math.max(GameLimits.MIN_X, Math.min(GameLimits.MAX_X, getX() + dx)));

        boolean wasAirborne = !grounded;
        if (!grounded) {
            setVy(getVy() + GRAVITY * dt);
            double ny = getY() + getVy() * dt;
            if (ny >= GameLimits.FLOOR_Y) {
                ny = GameLimits.FLOOR_Y;
                setVy(0);
                grounded = true;
                jumpsUsed = 0;
                airAttackUsed = false;
                if (wasAirborne) landTimer = 0.12;
            }
            setY(ny);
        } else {
            setVy(0);
            setY(GameLimits.FLOOR_Y);
        }

        if (attackPhase != AttackPhase.NONE) {
            attackElapsed += dt;
            attackTimer -= dt;
            int guard = 0;
            while (attackPhase != AttackPhase.NONE && attackTimer <= 0 && guard++ < 4) {
                double overflow = -attackTimer;
                advanceAttackPhase();
                attackTimer -= overflow;
            }
        }

        if (guardHeld) {
            guardTime += dt;
            animPhase += dt * 2.2;
        } else {
            double wspeed = Math.abs(walkVx);
            animPhase += dt * (wspeed > 20 ? 12.5 * Math.min(1.3, 0.8 + wspeed / 900.0) : 2.6);
        }

        syncAnimator(dt);
    }

    private void syncAnimator(double dt) {
        animator.setWeaponFamily(weaponStyle != null ? weaponStyle.getAnimFamily() : 0);
        animator.setMotionContext(grounded, getVy(), landTimer);
        animator.setStrideSpeed(0.82 + Math.abs(walkVx) / 1150.0);
        if (overrideClipActive) {
            animator.setClip(overrideClip, overrideVariant, 0.01);
            animator.setNormalizedTime(overrideTime, overrideVariant);
            return;
        }
        if (getHp() <= 0) {
            animator.setClip(ProtagonistAnimator.Clip.DEFEAT, 0, 0.05);
            animator.setNormalizedTime(deathTimer, 0);
            return;
        }
        if (knockdownTimer > 0) {
            animator.setClip(ProtagonistAnimator.Clip.KNOCKDOWN, 0, 0.05);
            animator.advance(dt);
            return;
        }
        if (getupTimer > 0) {
            animator.setClip(ProtagonistAnimator.Clip.RECOVERY, 0, 0.06);
            animator.advance(dt);
            return;
        }
        if (hurtTimer > 0) {
            animator.setClip(ProtagonistAnimator.Clip.HIT_REACTION, 0, 0.04);
            animator.advance(dt);
            return;
        }
        if (dashTimer > 0 || backstepTimer > 0) {
            int dir = dashTimer > 0 ? (dashDir * (facingRight ? 1 : -1) >= 0 ? 1 : -1) : -1;
            animator.setClip(ProtagonistAnimator.Clip.DODGE, dir, 0.04);
            animator.advance(dt);
            return;
        }
        if (parryFlashTimer > 0) {
            animator.setClip(ProtagonistAnimator.Clip.PARRY, 0, 0.03);
            double norm = 1.0 - FighterArt.clamp01(parryFlashTimer / 0.30);
            animator.setNormalizedTime(norm, 0);
            return;
        }
        if (attackPhase != AttackPhase.NONE) {
            ProtagonistAnimator.Clip clip = ProtagonistAnimator.Clip.WEAPON_ATTACK;
            int variant = comboIndex;
            if (attackKind == AttackKind.AIR || moveVariant == MoveVariant.AIR_DIVE || moveVariant == MoveVariant.AIR_HEAVY) {
                clip = ProtagonistAnimator.Clip.JUMP_ATTACK;
                variant = 0;
            } else if (attackKind == AttackKind.HEAVY) {
                clip = moveVariant == MoveVariant.HEAVY_PUNCH ? ProtagonistAnimator.Clip.HEAVY_PUNCH : ProtagonistAnimator.Clip.WEAPON_ATTACK;
                variant = moveVariant == MoveVariant.HEAVY_LOW ? 2 : 3;
            } else {
                switch (moveVariant) {
                    case LIGHT_PUNCH -> clip = ProtagonistAnimator.Clip.LIGHT_PUNCH;
                    case HEAVY_PUNCH, UPPERCUT -> clip = ProtagonistAnimator.Clip.HEAVY_PUNCH;
                    case FRONT_KICK -> clip = ProtagonistAnimator.Clip.FRONT_KICK;
                    case SPIN_KICK, HIGH_KICK -> clip = ProtagonistAnimator.Clip.HIGH_KICK;
                    case LOW_SWEEP -> clip = ProtagonistAnimator.Clip.LOW_KICK;
                    default -> {
                        clip = ProtagonistAnimator.Clip.WEAPON_ATTACK;
                        variant = comboIndex;
                    }
                }
            }
            animator.setClip(clip, variant, 0.035);
            double norm = FighterArt.clamp01(attackElapsed / Math.max(0.05, attackTotalDur));
            animator.setNormalizedTime(norm, variant);
            return;
        }
        if (guardHeld) {
            animator.setClip(ProtagonistAnimator.Clip.BLOCK, 0, 0.06);
            animator.advance(dt);
            return;
        }
        if (victoryPose) {
            animator.setClip(ProtagonistAnimator.Clip.VICTORY, 0, 0.10);
            animator.advance(dt);
            return;
        }
        if (!grounded || landTimer > 0) {
            animator.setClip(ProtagonistAnimator.Clip.JUMP, 0, 0.06);
            animator.advance(dt);
            return;
        }
        if (crouchHeld) {
            animator.setClip(ProtagonistAnimator.Clip.CROUCH, 0, 0.06);
            animator.advance(dt);
            return;
        }
        if (Math.abs(walkVx) > 20) {
            boolean movingBackward = (walkVx < 0 && facingRight) || (walkVx > 0 && !facingRight);
            if (movingBackward) {
                animator.setClip(ProtagonistAnimator.Clip.BACKWARD_MOVE, 0, 0.06);
            } else if (runHoldTime > 0.22) {
                animator.setClip(ProtagonistAnimator.Clip.RUN, 0, 0.07);
            } else {
                animator.setClip(ProtagonistAnimator.Clip.WALK, 0, 0.06);
            }
            animator.advance(dt);
            return;
        }
        animator.setClip(ProtagonistAnimator.Clip.IDLE, 0, 0.08);
        animator.advance(dt);
    }

    private void tickCooldowns(double dt) {
        if (dashCooldownTimer > 0) dashCooldownTimer = Math.max(0.0, dashCooldownTimer - dt);
        if (backstepCooldown > 0) backstepCooldown = Math.max(0.0, backstepCooldown - dt);
        if (parryCooldownTimer > 0) parryCooldownTimer = Math.max(0.0, parryCooldownTimer - dt);
        if (parryWindowTimer > 0) parryWindowTimer = Math.max(0.0, parryWindowTimer - dt);
        if (relicCooldownTimer > 0) relicCooldownTimer = Math.max(0.0, relicCooldownTimer - dt);
        if (relicFlashTimer > 0) relicFlashTimer = Math.max(0.0, relicFlashTimer - dt);
        if (blinkCooldownTimer > 0) blinkCooldownTimer = Math.max(0.0, blinkCooldownTimer - dt);
        if (kunaiCooldownTimer > 0) kunaiCooldownTimer = Math.max(0.0, kunaiCooldownTimer - dt);
        if (rageCooldownTimer > 0) rageCooldownTimer = Math.max(0.0, rageCooldownTimer - dt);
        if (rageTimer > 0) rageTimer = Math.max(0.0, rageTimer - dt);
        if (parryFlashTimer > 0) parryFlashTimer = Math.max(0.0, parryFlashTimer - dt);
        if (guardFlashTimer > 0) guardFlashTimer = Math.max(0.0, guardFlashTimer - dt);
        if (slashFxTimer > 0) slashFxTimer = Math.max(0.0, slashFxTimer - dt);
        if (comboWindowTimer > 0) {
            comboWindowTimer = Math.max(0.0, comboWindowTimer - dt);
            if (comboWindowTimer <= 0 && attackPhase == AttackPhase.NONE && grounded) {
                comboStep = 0;
            }
        }
    }

    private void spawnAfterimage(double interval) {
        if (afterimageTimer > 0) return;
        afterimageTimer = interval;
        afterimages.addLast(new double[]{getX(), getY(), 1.0, facingRight ? 1.0 : -1.0});
        while (afterimages.size() > 4) {
            afterimages.removeFirst();
        }
    }

    private void tickAfterimages(double dt) {
        if (afterimageTimer > 0) afterimageTimer = Math.max(0.0, afterimageTimer - dt);
        Iterator<double[]> it = afterimages.iterator();
        while (it.hasNext()) {
            double[] g = it.next();
            g[2] -= dt * 5.2;
            if (g[2] <= 0) it.remove();
        }
    }

    public double getDashCooldownRatio() {
        return dashCooldownTimer <= 0 ? 1.0 : 1.0 - dashCooldownTimer / DASH_COOLDOWN;
    }

    public double getRelicCooldownRatio() {
        return relicCooldownTimer <= 0 ? 1.0 : 1.0 - relicCooldownTimer / RELIC_COOLDOWN;
    }

    public double getBackstepCooldownRatio() {
        return backstepCooldown <= 0 ? 1.0 : 1.0 - backstepCooldown / BACKSTEP_COOLDOWN;
    }

    public int getScore() { return score; }

    public void addScore(int delta) {
        if (delta > 0) this.score += delta;
    }

    public double getEchoCharge() { return energy; }

    public void addEchoCharge(double delta) {
        double gain = delta > 0 ? delta * echoGainMult : delta;
        this.energy = Math.max(0.0, Math.min(100.0, this.energy + gain));
    }

    public AnimationState getAnimationState() {
        if (getHp() <= 0) return AnimationState.DEAD;
        if (knockdownTimer > 0) return AnimationState.KNOCKDOWN;
        if (getupTimer > 0) return AnimationState.GETUP;
        if (hurtTimer > 0) return AnimationState.HURT;
        if (dashTimer > 0 || backstepTimer > 0) return AnimationState.DASH;
        if (attackPhase != AttackPhase.NONE) return AnimationState.ATTACK;
        if (guardHeld) return AnimationState.GUARD;
        if (!grounded) return getVy() < 0 ? AnimationState.JUMP : AnimationState.FALL;
        if (victoryPose) return AnimationState.VICTORY;
        if (landTimer > 0) return AnimationState.LAND;
        if (crouchHeld) return AnimationState.CROUCH;
        if (Math.abs(walkVx) > 20) return AnimationState.RUN;
        return AnimationState.IDLE;
    }

    private int scaleDamage(int base) {
        double mult = damageMultiplier * (rageTimer > 0 ? 1.35 : 1.0);
        return (int) Math.max(1, Math.round(base * mult));
    }

    private static Color accentFor(String levelId) {
        if (levelId == null) return new Color(255, 156, 84);
        return switch (levelId) {
            case "LEVEL_2" -> new Color(178, 112, 255);
            case "LEVEL_4" -> new Color(255, 132, 78);
            case "LEVEL_3" -> new Color(128, 216, 255);
            default -> new Color(255, 156, 84);
        };
    }

    @Override
    public void render(Graphics2D g2) {
        double x = getX();
        double feet = getY();
        Color glow = accentFor(levelEvolutionId);
        boolean dead = getHp() <= 0;
        double deathP = getDeathProgress();

        drawShadow(g2, x, feet, dead ? 1.0 - FighterArt.clamp01(deathP) * 0.6 : 1.0);
        if (!dead && grounded) {
            drawFloorReflection(g2, x, feet, glow);
        }
        drawAfterimages(g2, glow);

        if (!dead) {
            if (rageTimer > 0) {
                double pulse = 0.72 + 0.28 * Math.sin(slashClock * 12.0);
                g2.setColor(FighterArt.alpha(new Color(255, 118, 54), (int) (85 * pulse)));
                g2.setStroke(new BasicStroke(2.6f));
                g2.draw(new Ellipse2D.Double(x - 38, feet - 160, 76, 152));
            }
            if (teleportFlashTimer > 0) {
                double tk = teleportFlashTimer / 0.24;
                double tr = 62 * (1.2 - tk * 0.4);
                g2.setColor(FighterArt.alpha(glow, (int) (185 * tk)));
                g2.setStroke(new BasicStroke(2.8f));
                g2.draw(new Ellipse2D.Double(x - tr * 0.6, feet - 108 - tr, tr * 1.2, tr * 2.0));
            }
            if (relicFlashTimer > 0) drawRelicBurst(g2, x, feet, glow);
            drawGuardFx(g2, x, feet);
            drawSlashFx(g2, x, feet, glow);
        }

        AffineTransform old = g2.getTransform();
        g2.translate(x, feet);
        if (!facingRight) g2.scale(-1, 1);
        g2.scale(RIG_SCALE, RIG_SCALE);

        Composite oldComp = null;
        if (dead) {
            double fade = 1.0 - FighterArt.clamp01((deathP - 0.78) / 0.22);
            if (fade < 0.999) {
                oldComp = g2.getComposite();
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0.0, fade)));
            }
        }

        ProtagonistRig.Pose pose = animator.evaluate();
        boolean anchorFoot = grounded && getHp() > 0 && knockdownTimer <= 0
                && (!overrideClipActive || overrideClip == ProtagonistAnimator.Clip.WEAPON_ATTACK);
        ProtagonistRig.render(g2, levelEvolutionId, weaponStyle, loadout, pose, slashClock, walkVx, grounded, anchorFoot);

        if (oldComp != null) g2.setComposite(oldComp);
        g2.setTransform(old);

        if (!dead && parryFlashTimer > 0) {
            double k = 1.0 - parryFlashTimer / 0.30;
            double r = 34 + 64 * FighterArt.easeOut(k);
            g2.setColor(new Color(255, 246, 200, (int) (220 * (1 - k))));
            g2.setStroke(new BasicStroke(3.4f));
            g2.draw(new Ellipse2D.Double(x - r, feet - 108 - r * 0.7, r * 2, r * 1.4));
            FighterArt.drawGlint(g2, x + (facingRight ? 30 : -30), feet - 118, 28 * (1 - k * 0.4), 1 - k, new Color(255, 236, 168));
        }
    }

    private void drawFloorReflection(Graphics2D g2, double x, double feet, Color glow) {
        Composite old = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.16f));
        g2.setColor(new Color(12, 10, 16));
        g2.fill(new Ellipse2D.Double(x - 28, feet + 4, 56, 44));
        g2.setColor(FighterArt.alpha(glow, 75));
        g2.fill(new Ellipse2D.Double(x - 16, feet + 10, 32, 22));
        g2.setComposite(old);
    }

    private void drawShadow(Graphics2D g2, double x, double feet, double strength) {
        double lift = Math.max(0.0, GameLimits.FLOOR_Y - feet);
        double w = 96 * Math.max(0.45, 1.0 - lift / 420.0);
        g2.setColor(new Color(0, 0, 0, (int) (150 * strength * Math.max(0.35, 1.0 - lift / 500.0))));
        g2.fill(new Ellipse2D.Double(x - w * 0.5, GameLimits.FLOOR_Y - 10, w, 20));
    }

    private void drawAfterimages(Graphics2D g2, Color glow) {
        if (afterimages.isEmpty()) return;
        Color c = weaponStyle != null ? weaponStyle.getTrailAccent() : glow;
        double curX = getX();
        double curY = getY() - 96;
        for (double[] g : afterimages) {
            double k = Math.max(0.0, Math.min(1.0, g[2]));
            int a = (int) (135 * k);
            if (a <= 8) continue;
            double dir = g[3];
            double ax = g[0];
            double ay = g[1];
            g2.setColor(new Color(14, 12, 20, (int) (a * 0.65)));
            g2.fillOval((int) (ax - 14), (int) (ay - 152), 28, 32);
            g2.fillRoundRect((int) (ax - 18), (int) (ay - 122), 36, 70, 14, 14);
            g2.setColor(FighterArt.alpha(c, a));
            g2.setStroke(new BasicStroke((float) (2.0 + 2.2 * k), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine((int) ax, (int) (ay - 96), (int) curX, (int) curY);
            g2.drawLine((int) (ax - dir * 10), (int) (ay - 126), (int) (curX - dir * 10), (int) (curY - 24));
        }
    }

    private void drawRelicBurst(Graphics2D g2, double x, double feet, Color glow) {
        double k = 1.0 - relicFlashTimer / 0.50;
        double ek = FighterArt.easeOut(k);
        double cy = feet - 104;
        for (int i = 0; i < 2; i++) {
            double r = 48 + (240 - i * 62) * ek;
            g2.setColor(new Color(glow.getRed(), glow.getGreen(), glow.getBlue(), (int) (195 * (1 - k))));
            g2.setStroke(new BasicStroke(i == 0 ? 4.4f : 2.2f));
            g2.draw(new Ellipse2D.Double(x - r, cy - r * 0.72, r * 2, r * 1.44));
        }
        FighterArt.drawGlint(g2, x, cy, 38 * (1 - k * 0.3), 1 - k, Color.WHITE);
    }

    private void drawGuardFx(Graphics2D g2, double x, double feet) {
        if (isGuarding()) {
            double dir = facingRight ? 1.0 : -1.0;
            double ang = facingRight ? 0.0 : Math.PI;
            double pulse = 0.55 + 0.3 * Math.sin(slashClock * 9.0);
            boolean perfect = isParryWindowOpen();
            Color shield = perfect ? new Color(255, 238, 178) : new Color(168, 214, 255);
            double alphaFactor = perfect ? 0.95 : pulse;
            FighterArt.drawSlash(g2, x + dir * 20, feet - 118, 60, ang, 1.55, 1.0, alphaFactor, shield, 9);
            double tipX = x + dir * 44;
            double tipY = feet - 130;
            FighterArt.drawGlint(g2, tipX, tipY, perfect ? 18 : 10, perfect ? 0.9 + 0.1 * Math.sin(slashClock * 30) : 0.45,
                    perfect ? new Color(255, 240, 186) : shield);
        }
        if (guardFlashTimer > 0) {
            double k = guardFlashTimer / 0.16;
            double dir = facingRight ? 1.0 : -1.0;
            FighterArt.drawSlash(g2, x + dir * 16, feet - 118, 64, facingRight ? 0.0 : Math.PI, 1.8, 1.0, k, new Color(206, 230, 255), 12);
        }
    }

    private void drawSlashFx(Graphics2D g2, double x, double feet, Color glow) {
        boolean active = attackPhase == AttackPhase.ACTIVE;
        boolean fading = attackPhase == AttackPhase.RECOVERY && slashFxTimer > 0;
        if (!active && !fading) return;
        double yOff = (attackKind == AttackKind.AIR && !grounded) ? 76
                : (moveVariant == MoveVariant.LOW_SWEEP || moveVariant == MoveVariant.HEAVY_LOW ? 42 : 112);
        double cy = feet - yOff;
        double alphaFactor;
        double extent;
        if (active) {
            double prog = 1.0 - FighterArt.clamp01(attackTimer / Math.max(0.001, attackPhaseDur));
            alphaFactor = 0.40 + 0.60 * FighterArt.easeOut(prog);
            extent = Math.min(1.0, 0.52 + 0.55 * FighterArt.easeOut(prog));
        } else {
            double k = FighterArt.clamp01(slashFxTimer / SLASH_FADE);
            alphaFactor = 0.85 * k;
            extent = 1.0 + (1.0 - k) * 0.08;
        }
        Color col = weaponStyle != null ? weaponStyle.getTrailAccent() : glow;
        double r = slashRadius * 1.02;
        switch (attackKind) {
            case LIGHT -> {
                if (moveVariant == MoveVariant.SPIN_KICK || moveVariant == MoveVariant.HIGH_KICK || moveVariant == MoveVariant.FRONT_KICK) {
                    FighterArt.drawSlash(g2, x, cy + 10, r * 0.92, slashCenter, slashSweep, extent, alphaFactor, Color.WHITE, 12);
                    FighterArt.drawSlash(g2, x, cy + 10, r * 0.78, slashCenter, slashSweep, extent, alphaFactor * 0.7, col, 7);
                } else if (comboIndex == 1) {
                    FighterArt.drawSlash(g2, x, cy, r, slashCenter, slashSweep, extent, alphaFactor, col, slashThickness);
                } else if (comboIndex == 2 || moveVariant == MoveVariant.UPPERCUT) {
                    FighterArt.drawSlash(g2, x, cy, r + 6, slashCenter, slashSweep, extent, alphaFactor, col, slashThickness);
                    FighterArt.drawSlash(g2, x, cy, r - 16, slashCenter + 0.5, -2.3, extent * 0.92, alphaFactor * 0.85, Color.WHITE, slashThickness - 9);
                } else {
                    FighterArt.drawSlash(g2, x, cy, r, slashCenter, slashSweep, extent, alphaFactor, col, slashThickness);
                }
            }
            case HEAVY -> {
                FighterArt.drawSlash(g2, x, cy, r, slashCenter, slashSweep, extent, alphaFactor, col, slashThickness);
                FighterArt.drawSlash(g2, x, cy, r - 22, slashCenter - 0.15, slashSweep * 0.9, extent * 0.95, alphaFactor, Color.WHITE, slashThickness * 0.55);
            }
            case AIR -> {
                FighterArt.drawSlash(g2, x, cy + 10, r, slashCenter, slashSweep, extent, alphaFactor, col, slashThickness);
            }
        }
    }
}
