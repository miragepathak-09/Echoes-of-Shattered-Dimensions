package model;

// Groups the equipment currently selected for a player.

import model.EquipmentItem.Slot;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Set;

public class EquipmentLoadout {
    private WeaponStyle weapon = WeaponStyle.TWIN_CURVED;
    private final EnumMap<Slot, EquipmentItem> equipped = new EnumMap<>(Slot.class);
    private final Set<String> unlockedWeapons = new LinkedHashSet<>();
    private final Set<String> unlockedGear = new LinkedHashSet<>();

    public EquipmentLoadout() {
        resetDefaults();
    }

    public void resetDefaults() {
        weapon = WeaponStyle.TWIN_CURVED;
        for (Slot s : Slot.values()) {
            equipped.put(s, EquipmentItem.defaultFor(s));
        }
        unlockedWeapons.clear();
        unlockedWeapons.add(WeaponStyle.TWIN_CURVED.name());
        unlockedGear.clear();
        for (EquipmentItem item : EquipmentItem.values()) {
            if (item.getTierVisual() == 0) {
                unlockedGear.add(item.name());
            }
        }
    }

    public EquipmentLoadout copy() {
        EquipmentLoadout c = new EquipmentLoadout();
        c.weapon = this.weapon;
        c.equipped.putAll(this.equipped);
        c.unlockedWeapons.clear();
        c.unlockedWeapons.addAll(this.unlockedWeapons);
        c.unlockedGear.clear();
        c.unlockedGear.addAll(this.unlockedGear);
        return c;
    }

    public WeaponStyle getWeapon() { return weapon; }

    public void setWeapon(WeaponStyle weapon) {
        if (weapon != null) {
            this.weapon = weapon;
            unlockedWeapons.add(weapon.name());
        }
    }

    public EquipmentItem getItem(Slot slot) {
        if (slot == null) return null;
        return equipped.getOrDefault(slot, EquipmentItem.defaultFor(slot));
    }

    public void equipItem(EquipmentItem item) {
        if (item != null) {
            equipped.put(item.getSlot(), item);
            unlockedGear.add(item.name());
        }
    }

    public void unlockWeapon(WeaponStyle ws) {
        if (ws != null) unlockedWeapons.add(ws.name());
    }

    public boolean isWeaponUnlocked(WeaponStyle ws) {
        return ws != null && unlockedWeapons.contains(ws.name());
    }

    public void unlockGear(EquipmentItem item) {
        if (item != null) unlockedGear.add(item.name());
    }

    public boolean isGearUnlocked(EquipmentItem item) {
        return item != null && unlockedGear.contains(item.name());
    }

    public void unlockAllForArsenalTest() {
        for (WeaponStyle ws : WeaponStyle.values()) {
            unlockedWeapons.add(ws.name());
        }
        for (EquipmentItem item : EquipmentItem.values()) {
            unlockedGear.add(item.name());
        }
    }

    public static String weaponUnlockStage(WeaponStyle ws) {
        if (ws == null) return "LEVEL_1";
        return switch (ws) {
            case TWIN_CURVED, KATANA, LONG_SWORD, SPEAR -> "LEVEL_1";
            case SCYTHE, DAGGERS, HEAVY_AXE -> "LEVEL_2";
            case VOID_GLAIVE, ASTRAL_GREATSWORD -> "LEVEL_4";
        };
    }

    public void unlockRewardsForClearedLevel(String levelId) {
        if (levelId == null || levelId.isBlank()) return;
        levelId = levelId.trim();
        if ("LEVEL_3".equals(levelId)) {
            unlockAllForArsenalTest();
            return;
        }
        for (WeaponStyle ws : WeaponStyle.values()) {
            if (ws != WeaponStyle.TWIN_CURVED && weaponUnlockStage(ws).equals(levelId)) {
                unlockWeapon(ws);
            }
        }
        for (EquipmentItem item : EquipmentItem.values()) {
            if (item.getTierVisual() > 0 && levelId.equals(item.getUnlockStage())) {
                unlockGear(item);
            }
        }
    }

    public int totalHpBonus() {
        int sum = 0;
        for (Slot s : Slot.values()) sum += getItem(s).getHpBonus();
        return sum;
    }

    public double totalDefenseReduction() {
        double sum = 0.0;
        for (Slot s : Slot.values()) sum += getItem(s).getDefenseReduction();
        return Math.min(0.45, sum);
    }

    public double totalDamageMultiplier() {
        double sum = 1.0;
        for (Slot s : Slot.values()) sum += getItem(s).getDamageBonus();
        return sum;
    }

    public double totalSpeedMultiplier() {
        double sum = 1.0;
        for (Slot s : Slot.values()) sum += getItem(s).getSpeedBonus();
        return sum;
    }

    public double totalCritBonus() {
        double sum = 0.0;
        for (Slot s : Slot.values()) sum += getItem(s).getCritBonus();
        return sum;
    }

    public double totalEchoBonus() {
        double sum = 1.0;
        for (Slot s : Slot.values()) sum += getItem(s).getEchoBonus();
        return sum;
    }

    public Set<String> getUnlockedWeapons() { return Collections.unmodifiableSet(unlockedWeapons); }
    public Set<String> getUnlockedGear() { return Collections.unmodifiableSet(unlockedGear); }

    public void setUnlockedWeapons(Iterable<String> names) {
        unlockedWeapons.clear();
        unlockedWeapons.add(WeaponStyle.TWIN_CURVED.name());
        if (names != null) {
            for (String s : names) {
                if (s != null && !s.isBlank()) {
                    try {
                        unlockedWeapons.add(WeaponStyle.valueOf(s.trim()).name());
                    } catch (IllegalArgumentException ignored) { }
                }
            }
        }
    }

    public void setUnlockedGear(Iterable<String> names) {
        unlockedGear.clear();
        for (EquipmentItem item : EquipmentItem.values()) {
            if (item.getTierVisual() == 0) unlockedGear.add(item.name());
        }
        if (names != null) {
            for (String s : names) {
                if (s != null && !s.isBlank()) {
                    try {
                        unlockedGear.add(EquipmentItem.valueOf(s.trim()).name());
                    } catch (IllegalArgumentException ignored) { }
                }
            }
        }
    }

    public String visualSignature() {
        return getItem(Slot.HELM).ordinal() + "_"
                + getItem(Slot.ARMOR).ordinal() + "_"
                + getItem(Slot.GLOVES).ordinal() + "_"
                + getItem(Slot.BOOTS).ordinal() + "_"
                + getItem(Slot.ACCESSORY).ordinal();
    }
}
