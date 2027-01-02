package model;

// Represents an equippable item and the stats it contributes.

import java.awt.Color;

public enum EquipmentItem {
    SHADOW_HOOD("Shadow Cowl", Slot.HELM, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0,
            new Color(52, 42, 44), new Color(160, 128, 100), new Color(255, 168, 96), "LEVEL_1"),
    ASH_HORNED_HELM("Ashen Warhelm", Slot.HELM, 1, 22, 0.08, 0.03, 0.0, 0.02, 0.05,
            new Color(62, 42, 36), new Color(214, 152, 92), new Color(255, 140, 62), "LEVEL_1"),
    ASTRAL_CROWN("Tesseract Crown", Slot.HELM, 2, 36, 0.12, 0.06, 0.04, 0.06, 0.12,
            new Color(48, 68, 102), new Color(190, 232, 255), new Color(142, 224, 255), "LEVEL_4"),

    RAIDER_WRAPS("Shadow Wraps", Slot.ARMOR, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0,
            new Color(38, 28, 28), new Color(156, 120, 94), new Color(230, 124, 64), "LEVEL_1"),
    OBSIDIAN_MAIL("Void Obsidian Plate", Slot.ARMOR, 1, 28, 0.10, 0.06, 0.02, 0.03, 0.06,
            new Color(36, 26, 62), new Color(172, 146, 224), new Color(176, 114, 255), "LEVEL_2"),
    CRIMSON_CARAPACE("Executioner Carapace", Slot.ARMOR, 2, 44, 0.16, 0.10, 0.0, 0.05, 0.10,
            new Color(64, 20, 24), new Color(214, 158, 92), new Color(255, 96, 68), "LEVEL_4"),

    WRAPPED_GRIPS("Cloth Handwraps", Slot.GLOVES, 0, 0, 0.0, 0.0, 0.0, 0.02, 0.0,
            new Color(64, 42, 32), new Color(156, 124, 96), new Color(230, 124, 64), "LEVEL_1"),
    SPIKED_GAUNTLETS("Iron Gauntlets", Slot.GLOVES, 1, 10, 0.04, 0.08, 0.03, 0.05, 0.04,
            new Color(74, 54, 48), new Color(204, 154, 96), new Color(255, 140, 62), "LEVEL_2"),
    VOID_CLAWS("Astral Claw Bracers", Slot.GLOVES, 2, 14, 0.05, 0.12, 0.08, 0.10, 0.08,
            new Color(44, 56, 86), new Color(188, 228, 255), new Color(142, 224, 255), "LEVEL_4"),

    SHINOBI_GREAVES("Shinobi Wraps", Slot.BOOTS, 0, 0, 0.0, 0.0, 0.04, 0.0, 0.0,
            new Color(42, 32, 30), new Color(146, 118, 94), new Color(230, 124, 64), "LEVEL_1"),
    IRON_SABATONS("Dread Sabatons", Slot.BOOTS, 1, 16, 0.06, 0.03, 0.08, 0.02, 0.05,
            new Color(52, 38, 36), new Color(196, 144, 88), new Color(255, 114, 70), "LEVEL_2"),
    TESSERACT_STRIDERS("Tesseract Striders", Slot.BOOTS, 2, 20, 0.08, 0.05, 0.14, 0.05, 0.10,
            new Color(46, 64, 94), new Color(194, 232, 255), new Color(142, 224, 255), "LEVEL_3"),

    TORN_SCARF("Tattered Blood Scarf", Slot.ACCESSORY, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0,
            new Color(124, 30, 28), new Color(184, 92, 74), new Color(255, 140, 72), "LEVEL_1"),
    EMBER_SIGIL("Ashen King Mantle", Slot.ACCESSORY, 1, 14, 0.04, 0.08, 0.04, 0.06, 0.18,
            new Color(146, 44, 28), new Color(240, 174, 96), new Color(255, 152, 64), "LEVEL_2"),
    DIMENSIONAL_HALO("Infinite Prism Halo", Slot.ACCESSORY, 2, 22, 0.06, 0.12, 0.08, 0.10, 0.28,
            new Color(86, 134, 196), new Color(214, 240, 255), new Color(142, 224, 255), "LEVEL_4");

    public enum Slot {
        HELM("Helm"),
        ARMOR("Armor"),
        GLOVES("Gloves"),
        BOOTS("Boots"),
        ACCESSORY("Accessory");

        private final String label;

        Slot(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private final String displayName;
    private final Slot slot;
    private final int tierVisual;
    private final int hpBonus;
    private final double defenseReduction;
    private final double damageBonus;
    private final double speedBonus;
    private final double critBonus;
    private final double echoBonus;
    private final Color primaryColor;
    private final Color trimColor;
    private final Color glowColor;
    private final String unlockStage;

    EquipmentItem(
            String displayName,
            Slot slot,
            int tierVisual,
            int hpBonus,
            double defenseReduction,
            double damageBonus,
            double speedBonus,
            double critBonus,
            double echoBonus,
            Color primaryColor,
            Color trimColor,
            Color glowColor,
            String unlockStage) {
        this.displayName = displayName;
        this.slot = slot;
        this.tierVisual = tierVisual;
        this.hpBonus = hpBonus;
        this.defenseReduction = defenseReduction;
        this.damageBonus = damageBonus;
        this.speedBonus = speedBonus;
        this.critBonus = critBonus;
        this.echoBonus = echoBonus;
        this.primaryColor = primaryColor;
        this.trimColor = trimColor;
        this.glowColor = glowColor;
        this.unlockStage = unlockStage;
    }

    public String getDisplayName() { return displayName; }
    public Slot getSlot() { return slot; }
    public int getTierVisual() { return tierVisual; }
    public int getHpBonus() { return hpBonus; }
    public double getDefenseReduction() { return defenseReduction; }
    public double getDamageBonus() { return damageBonus; }
    public double getSpeedBonus() { return speedBonus; }
    public double getCritBonus() { return critBonus; }
    public double getEchoBonus() { return echoBonus; }
    public Color getPrimaryColor() { return primaryColor; }
    public Color getTrimColor() { return trimColor; }
    public Color getGlowColor() { return glowColor; }
    public String getUnlockStage() { return unlockStage; }

    public static EquipmentItem defaultFor(Slot slot) {
        return switch (slot) {
            case HELM -> SHADOW_HOOD;
            case ARMOR -> RAIDER_WRAPS;
            case GLOVES -> WRAPPED_GRIPS;
            case BOOTS -> SHINOBI_GREAVES;
            case ACCESSORY -> TORN_SCARF;
        };
    }

    public static EquipmentItem fromName(String raw, Slot expectedSlot) {
        if (raw != null && !raw.isBlank()) {
            try {
                EquipmentItem parsed = EquipmentItem.valueOf(raw.trim());
                if (parsed.slot == expectedSlot) return parsed;
            } catch (IllegalArgumentException ignored) { }
        }
        return defaultFor(expectedSlot);
    }
}
