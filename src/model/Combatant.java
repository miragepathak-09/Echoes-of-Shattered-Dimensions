package model;

public abstract class Combatant extends GameEntity implements Damageable, Movable {
    private int hp;
    private int maxHp;
    private double speed;
    private double aimAngle;
    private double invulnerableTimer;
    private double hitFlashTimer;
    private int maxPoise = 24;
    private int poise = 24;
    private double staggerTimer;

    protected Combatant(double x, double y, double radius, int maxHp, double speed) {
        super(x, y, radius);
        this.maxHp = Math.max(1, maxHp);
        this.hp = this.maxHp;
        this.speed = Math.max(10.0, speed);
    }

    @Override
    public int getHp() {
        return hp;
    }

    protected void setHp(int hp) {
        this.hp = Math.max(0, Math.min(maxHp, hp));
        if (this.hp == 0) {
            onDefeated();
        }
    }

    @Override
    public int getMaxHp() {
        return maxHp;
    }

    protected void setMaxHp(int maxHp) {
        this.maxHp = Math.max(1, maxHp);
        if (this.hp > this.maxHp) {
            this.hp = this.maxHp;
        }
    }

    public double getSpeed() {
        return speed;
    }

    public void setSpeed(double speed) {
        this.speed = Math.max(10.0, speed);
    }

    public double getAimAngle() {
        return aimAngle;
    }

    public void setAimAngle(double aimAngle) {
        this.aimAngle = aimAngle;
    }

    public double getInvulnerableTimer() {
        return invulnerableTimer;
    }

    public void setInvulnerableTimer(double seconds) {
        this.invulnerableTimer = Math.max(this.invulnerableTimer, seconds);
    }

    public boolean isInvulnerable() {
        return invulnerableTimer > 0.0;
    }

    public double getHitFlashTimer() {
        return hitFlashTimer;
    }

    public int getPoise() { return poise; }

    public void setPoiseCapacity(int capacity) {
        this.maxPoise = Math.max(1, capacity);
        this.poise = this.maxPoise;
    }

    public void applyPoiseDamage(int amount) {
        if (!isAlive() || amount <= 0) return;
        poise = Math.max(0, poise - amount);
        if (poise == 0) {
            staggerTimer = Math.max(staggerTimer, 0.55);
            poise = maxPoise;
        }
    }

    public void applyStagger(double seconds) {
        if (!isAlive() || seconds <= 0) return;
        staggerTimer = Math.max(staggerTimer, seconds);
    }

    public boolean isStaggered() {
        return staggerTimer > 0;
    }

    public void clearStagger() {
        staggerTimer = 0;
    }

    public double getStaggerTimer() {
        return staggerTimer;
    }

    protected void tickTimers(double dt) {
        if (invulnerableTimer > 0) invulnerableTimer = Math.max(0.0, invulnerableTimer - dt);
        if (hitFlashTimer > 0) hitFlashTimer = Math.max(0.0, hitFlashTimer - dt);
        if (staggerTimer > 0) staggerTimer = Math.max(0.0, staggerTimer - dt);
    }

    @Override
    public void takeDamage(int amount) {
        if (!isAlive() || amount <= 0 || isInvulnerable()) {
            return;
        }
        this.hitFlashTimer = 0.14;
        setHp(this.hp - amount);
    }

    @Override
    public boolean isAlive() {
        return hp > 0 && isActive();
    }

    @Override
    public void move(double dirX, double dirY, double deltaSeconds) {
        if (!isAlive()) return;
        double len = Math.hypot(dirX, dirY);
        if (len > 0.0001) {
            double nx = dirX / len;
            double ny = dirY / len;
            setX(getX() + nx * speed * deltaSeconds);
            setY(getY() + ny * speed * deltaSeconds);
        }
    }

    protected void onDefeated() {
        setActive(false);
    }
}
