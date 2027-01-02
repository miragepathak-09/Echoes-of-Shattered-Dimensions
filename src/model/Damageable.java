package model;

// Defines the contract for game entities that can receive damage.

public interface Damageable {
    void takeDamage(int amount);
    boolean isAlive();
    int getHp();
    int getMaxHp();
}
