package model;

// Lists the weapon styles available to the player.

import java.awt.Color;

public enum WeaponStyle {
    TWIN_CURVED("Twin Shadow Scimitars", "Dual Swords", FighterArt.Weapon.DUAL, 0, true, true,
            1.00, 1.06, 1.00, 0.14, 1.00, 0.032, 0.058, 0.145, 0.130, 0.075, 0.16,
            SpecialKind.CRESCENT_TEMPEST, "Crescent Tempest", new Color(255, 168, 92)),
    KATANA("Ashen Katana", "Katana", FighterArt.Weapon.KATANA, 1, false, true,
            1.14, 1.18, 1.04, 0.22, 1.06, 0.024, 0.050, 0.105, 0.105, 0.068, 0.135,
            SpecialKind.IAI_FLASH_CUT, "Iai Shadow Cut", new Color(255, 134, 78)),
    LONG_SWORD("Obsidian Longsword", "Sword", FighterArt.Weapon.SWORD, 2, false, true,
            1.16, 1.02, 1.10, 0.16, 1.18, 0.034, 0.062, 0.135, 0.130, 0.078, 0.155,
            SpecialKind.SOVEREIGN_THRUST, "Sovereign Thrust", new Color(240, 178, 112)),
    SPEAR("Void Emperor Pike", "Spear", FighterArt.Weapon.SPEAR, 3, false, true,
            1.38, 1.08, 1.06, 0.18, 1.12, 0.028, 0.054, 0.125, 0.118, 0.072, 0.145,
            SpecialKind.ABYSSAL_IMPALE, "Abyssal Impale", new Color(186, 128, 255)),
    SCYTHE("Eclipse Scythe", "Scythe", FighterArt.Weapon.SCYTHE, 4, false, true,
            1.28, 0.94, 1.18, 0.21, 1.28, 0.042, 0.068, 0.165, 0.148, 0.088, 0.185,
            SpecialKind.SOUL_HARVEST, "Soul Harvest", new Color(210, 120, 255)),
    HEAVY_AXE("Executioner Cleaver", "Heavy Axe", FighterArt.Weapon.AXE, 5, false, true,
            1.20, 0.84, 1.32, 0.14, 1.60, 0.054, 0.078, 0.195, 0.175, 0.095, 0.220,
            SpecialKind.EARTHBREAKER_SLAM, "Earthbreaker Slam", new Color(255, 98, 72)),
    DAGGERS("Nightfang Daggers", "Daggers", FighterArt.Weapon.DAGGERS, 6, true, true,
            0.88, 1.28, 0.88, 0.32, 0.84, 0.020, 0.042, 0.085, 0.088, 0.058, 0.115,
            SpecialKind.PHANTOM_FLURRY, "Phantom Flurry", new Color(168, 232, 255)),
    VOID_GLAIVE("Tesseract Glaive", "Heavy Polearm", FighterArt.Weapon.GLAIVE, 7, false, true,
            1.30, 1.06, 1.15, 0.20, 1.24, 0.032, 0.060, 0.138, 0.132, 0.080, 0.165,
            SpecialKind.DIMENSIONAL_SEVER, "Dimensional Sever", new Color(142, 224, 255)),
    ASTRAL_GREATSWORD("Shattered Sovereign", "Legendary", FighterArt.Weapon.GREATSWORD, 8, false, false,
            1.36, 0.96, 1.36, 0.24, 1.55, 0.044, 0.072, 0.165, 0.160, 0.092, 0.195,
            SpecialKind.STARLIGHT_JUDGMENT, "Starlight Judgment", new Color(255, 224, 124));

    public enum SpecialKind {
        CRESCENT_TEMPEST,
        IAI_FLASH_CUT,
        SOVEREIGN_THRUST,
        ABYSSAL_IMPALE,
        SOUL_HARVEST,
        EARTHBREAKER_SLAM,
        PHANTOM_FLURRY,
        DIMENSIONAL_SEVER,
        STARLIGHT_JUDGMENT
    }

    private final String displayName;
    private final String category;
    private final FighterArt.Weapon weapon;
    private final int animFamily;
    private final boolean dualWield;
    private final boolean starter;
    private final double reachMult;
    private final double speedMult;
    private final double damageMult;
    private final double critChance;
    private final double poiseMult;
    private final double lightWindup;
    private final double lightActive;
    private final double lightRecover;
    private final double heavyWindup;
    private final double heavyActive;
    private final double heavyRecover;
    private final SpecialKind specialKind;
    private final String specialName;
    private final Color trailAccent;

    WeaponStyle(
            String displayName,
            String category,
            FighterArt.Weapon weapon,
            int animFamily,
            boolean dualWield,
            boolean starter,
            double reachMult,
            double speedMult,
            double damageMult,
            double critChance,
            double poiseMult,
            double lightWindup,
            double lightActive,
            double lightRecover,
            double heavyWindup,
            double heavyActive,
            double heavyRecover,
            SpecialKind specialKind,
            String specialName,
            Color trailAccent) {
        this.displayName = displayName;
        this.category = category;
        this.weapon = weapon;
        this.animFamily = animFamily;
        this.dualWield = dualWield;
        this.starter = starter;
        this.reachMult = reachMult;
        this.speedMult = speedMult;
        this.damageMult = damageMult;
        this.critChance = critChance;
        this.poiseMult = poiseMult;
        this.lightWindup = lightWindup;
        this.lightActive = lightActive;
        this.lightRecover = lightRecover;
        this.heavyWindup = heavyWindup;
        this.heavyActive = heavyActive;
        this.heavyRecover = heavyRecover;
        this.specialKind = specialKind;
        this.specialName = specialName;
        this.trailAccent = trailAccent;
    }

    public String getDisplayName() { return displayName; }
    public String getCategory() { return category; }
    public FighterArt.Weapon getWeapon() { return weapon; }
    public int getAnimFamily() { return animFamily; }
    public boolean isDualWield() { return dualWield; }
    public boolean isStarter() { return starter; }
    public boolean isLegendary() { return this == ASTRAL_GREATSWORD; }
    public double getReachMult() { return reachMult; }
    public double getSpeedMult() { return speedMult; }
    public double getDamageMult() { return damageMult; }
    public double getCritChance() { return critChance; }
    public double getPoiseMult() { return poiseMult; }
    public double getLightWindup() { return lightWindup; }
    public double getLightActive() { return lightActive; }
    public double getLightRecover() { return lightRecover; }
    public double getHeavyWindup() { return heavyWindup; }
    public double getHeavyActive() { return heavyActive; }
    public double getHeavyRecover() { return heavyRecover; }
    public SpecialKind getSpecialKind() { return specialKind; }
    public String getSpecialName() { return specialName; }
    public Color getTrailAccent() { return trailAccent; }

    public static WeaponStyle forLevelId(String levelId) {
        if (levelId == null || levelId.isBlank()) return TWIN_CURVED;
        return switch (levelId.trim()) {
            case "LEVEL_2" -> SPEAR;
            case "LEVEL_4" -> LONG_SWORD;
            case "LEVEL_3" -> VOID_GLAIVE;
            default -> TWIN_CURVED;
        };
    }

    public static WeaponStyle fromName(String raw) {
        if (raw != null && !raw.isBlank()) {
            try {
                return WeaponStyle.valueOf(raw.trim());
            } catch (IllegalArgumentException ignored) { }
        }
        return TWIN_CURVED;
    }
}
