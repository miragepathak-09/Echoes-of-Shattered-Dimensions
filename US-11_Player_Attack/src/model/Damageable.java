package model;

public interface Damageable {
    void takeDamage(int amount);
    boolean isAlive();
    int getHp();
    int getMaxHp();
}
