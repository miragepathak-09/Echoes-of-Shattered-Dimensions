package model;

import java.awt.Color;

/**
 * Stat table and visual palette for each enemy archetype in the game.
 * Each constant carries combat tuning values (health, speed, damage, reach,
 * windup/recover timings, block chance, elite flag), a weapon choice, and the
 * six colours the rendering rig uses to paint that enemy.
 */
public enum EnemyType {
    ASHEN_PENITENT("Ashen Penitent", 70, 390.0, 11, 114, 0.20, 0.17, 0.14, 0.92, false,
            FighterArt.Weapon.SWORD,
            new Color(96, 62, 44), new Color(78, 48, 36), new Color(184, 122, 72),
            new Color(238, 124, 58), new Color(104, 80, 62),
            new Color(58, 40, 32)),

    CRYPT_SENTINEL("Crypt Sentinel", 105, 360.0, 15, 124, 0.25, 0.21, 0.24, 1.02, false,
            FighterArt.Weapon.GREATSWORD,
            new Color(84, 68, 60), new Color(62, 40, 34), new Color(190, 140, 86),
            new Color(240, 146, 66), new Color(110, 92, 74),
            new Color(52, 38, 32)),

    VOID_ACOLYTE("Void Acolyte", 85, 425.0, 13, 126, 0.19, 0.16, 0.18, 0.95, false,
            FighterArt.Weapon.SPEAR,
            new Color(66, 48, 108), new Color(44, 30, 74), new Color(164, 132, 230),
            new Color(178, 108, 255), new Color(84, 66, 130),
            new Color(42, 34, 66)),

    STAR_REAVER("Star Reaver", 120, 410.0, 17, 132, 0.23, 0.19, 0.24, 1.06, false,
            FighterArt.Weapon.GLAIVE,
            new Color(60, 52, 122), new Color(38, 32, 86), new Color(132, 178, 246),
            new Color(132, 136, 255), new Color(96, 92, 156),
            new Color(38, 34, 62)),

    CRIMSON_GUARD("Crimson Guard", 100, 415.0, 15, 120, 0.21, 0.18, 0.34, 1.0, false,
            FighterArt.Weapon.SWORD,
            new Color(124, 34, 36), new Color(84, 22, 26), new Color(228, 178, 94),
            new Color(255, 96, 68), new Color(120, 92, 72),
            new Color(50, 28, 26)),

    CHAIN_EXECUTIONER("Chain Executioner", 140, 375.0, 19, 130, 0.27, 0.22, 0.22, 1.08, true,
            FighterArt.Weapon.AXE,
            new Color(70, 34, 36), new Color(50, 20, 24), new Color(208, 156, 88),
            new Color(255, 122, 66), new Color(96, 74, 66),
            new Color(44, 28, 26)),

    PRISM_BLADE("Prism Blade", 110, 450.0, 16, 120, 0.18, 0.15, 0.28, 0.98, false,
            FighterArt.Weapon.DUAL,
            new Color(140, 164, 194), new Color(96, 122, 156), new Color(214, 236, 255),
            new Color(146, 222, 255), new Color(176, 194, 214),
            new Color(60, 74, 96)),

    MIRROR_ECHO("Mirror Echo", 150, 470.0, 19, 126, 0.20, 0.17, 0.34, 1.04, true,
            FighterArt.Weapon.CLEAVER,
            new Color(120, 140, 168), new Color(72, 88, 114), new Color(198, 226, 252),
            new Color(190, 236, 255), new Color(152, 172, 194),
            new Color(54, 66, 86));

    private final String displayName;
    private final int maxHp;
    private final double speed;
    private final int damage;
    private final double reach;
    private final double windup;
    private final double recover;
    private final double blockChance;
    private final double scale;
    private final boolean elite;
    private final FighterArt.Weapon weapon;
    private final Color armor;
    private final Color cloth;
    private final Color trim;
    private final Color glow;
    private final Color steel;
    private final Color skin;

    EnemyType(
            String displayName,
            int maxHp,
            double speed,
            int damage,
            double reach,
            double windup,
            double recover,
            double blockChance,
            double scale,
            boolean elite,
            FighterArt.Weapon weapon,
            Color armor,
            Color cloth,
            Color trim,
            Color glow,
            Color steel,
            Color skin) {
        this.displayName = displayName;
        this.maxHp = maxHp;
        // Enemy speed is scaled up slightly at construction time so the raw
        // values above can stay readable while gameplay keeps enemies snappy.
        this.speed = speed * 1.12;
        this.damage = damage;
        this.reach = reach;
        this.windup = windup;
        this.recover = recover;
        this.blockChance = blockChance;
        this.scale = scale;
        this.elite = elite;
        this.weapon = weapon;
        this.armor = armor;
        this.cloth = cloth;
        this.trim = trim;
        this.glow = glow;
        this.steel = steel;
        this.skin = skin;
    }

    public String getDisplayName() { return displayName; }
    public int getMaxHp() { return maxHp; }
    public double getSpeed() { return speed; }
    public int getDamage() { return damage; }
    public double getReach() { return reach; }
    public double getWindup() { return windup; }
    public double getRecover() { return recover; }
    public double getBlockChance() { return blockChance; }
    public double getScale() { return scale; }
    public boolean isElite() { return elite; }
    public FighterArt.Weapon getWeapon() { return weapon; }
    public Color getArmor() { return armor; }
    public Color getCloth() { return cloth; }
    public Color getTrim() { return trim; }
    public Color getGlow() { return glow; }
    public Color getSteel() { return steel; }
    public Color getSkin() { return skin; }
    public double getHalfArc() { return weapon == FighterArt.Weapon.SPEAR ? 0.32 : 0.72; }
    public int getScoreValue() { return 100 + maxHp * 2 + (elite ? 80 : 0); }
    public boolean isRanged() { return false; }
    public int getArmorValue() { return elite ? 2 : 0; }

    /** True for archetypes whose rig is drawn with a cape-like cloak layer. */
    public boolean hasCloak() {
        return weapon == FighterArt.Weapon.SPEAR || weapon == FighterArt.Weapon.GLAIVE
                || this == CRIMSON_GUARD || this == MIRROR_ECHO || this == CHAIN_EXECUTIONER;
    }

    public boolean isTwoHanded() {
        return weapon == FighterArt.Weapon.GREATSWORD || weapon == FighterArt.Weapon.AXE
                || weapon == FighterArt.Weapon.SPEAR || weapon == FighterArt.Weapon.GLAIVE
                || weapon == FighterArt.Weapon.CLEAVER;
    }
}
