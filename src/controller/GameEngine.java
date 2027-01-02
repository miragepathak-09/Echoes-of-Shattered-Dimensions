package controller;

import controller.AudioController.Sfx;
import model.BossEntity;
import model.Combatant;
import model.EnemyEntity;
import model.EnemyType;
import model.EquipmentItem;
import model.EquipmentLoadout;
import model.FighterArt;
import model.FloatingText;
import model.GameLimits;
import model.GameSettings;
import model.HazardZone;
import model.HitResult;
import model.LevelDefinition;
import model.Particle;
import model.PlayerEntity;
import model.PlayerProgress;
import model.Projectile;
import model.ProtagonistAnimator;
import model.ProtagonistRig;
import model.WeaponStyle;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Transparency;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Central gameplay orchestrator for a single level run.
 * <p>
 * Owns the player, enemies, boss, projectiles, hazards and particles, advances them
 * in {@link #update(double)} using a clamped delta time, and renders the whole scene
 * (world, HUD, cinematics and armory overlays) in {@link #render(Graphics2D, int, int)}.
 * A {@link Phase} state machine drives the flow intro -> enemy waves -> boss intro ->
 * boss fight -> finisher -> victory/defeat delay, while {@link RunListener} reports
 * final outcomes to the surrounding UI.
 */
public class GameEngine {
    /** Callback implemented by the UI to react when a run ends. */
    public interface RunListener {
        void onLevelVictory(LevelDefinition level, int score, double elapsedSeconds);
        void onPlayerDefeated(LevelDefinition level, double elapsedSeconds);
    }

    // High-level flow of a single run, from level intro through the end screens.
    private enum Phase { INTRO, VANGUARD, WAVE_CLEAR, BOSS_INTRO, BOSS, FINISHER, VICTORY_DELAY, DEFEAT_DELAY, ENDED }

    private static final class HitSpark {
        final double x;
        final double y;
        final double angle;
        final double size;
        final int kind;
        final Color color;
        double life;
        final double maxLife;

        HitSpark(double x, double y, double angle, double size, int kind, Color color, double life) {
            this.x = x;
            this.y = y;
            this.angle = angle;
            this.size = size;
            this.kind = kind;
            this.color = color;
            this.life = life;
            this.maxLife = Math.max(0.01, life);
        }
    }

    public static final int LOGICAL_WIDTH = GameLimits.ARENA_WIDTH;
    public static final int LOGICAL_HEIGHT = GameLimits.ARENA_HEIGHT;

    private static final double FLOOR_Y = GameLimits.FLOOR_Y;
    private static final double MAX_DT = 0.034;
    private static final int MAX_PARTICLES = 150;
    private static final double BOSS_INTRO_TIME = 2.7;
    private static final double FINISHER_TIME = 1.16;
    private static final double FINISHER_WINDUP = 0.26;
    private static final double FINISHER_DASH_END = 0.42;
    private static final double BOSS_DEATH_HOLD = 3.35;
    private static final double BOSS_IMPACT_TIME = 1.27;
    private static final double PHASE_FX_TIME = 1.25;
    private static final double DEFEAT_HOLD = 1.35;
    private static final double[][] FINISHER_CUTS = {
            {-16, -84, -0.62, 2.4, 102, 22, 0.00},
            {12, -72, 2.18, 2.2, 108, 20, 0.065},
            {-2, -62, -2.52, 2.5, 118, 26, 0.13}
    };

    private record Dialogue(String text, Sfx voice) { }

    private static final Dialogue[] BOSS_LAST_WORDS = {
        new Dialogue("No… this cannot be.", Sfx.BOSS_DYING_0),
        new Dialogue("The void… takes me.", Sfx.BOSS_DYING_1),
        new Dialogue("I… cannot… fall.", Sfx.BOSS_DYING_2),
        new Dialogue("Time… unmakes me.", Sfx.BOSS_DYING_3)
    };
    private static final Dialogue HERO_NEXT = new Dialogue("Next!", Sfx.HERO_NEXT);
    private static final Dialogue HERO_FIGHT = new Dialogue("Fight!", Sfx.HERO_FIGHT);
    private static final Dialogue HERO_SLOW = new Dialogue("Too slow.", Sfx.HERO_SLOW);
    private static final Dialogue HERO_AGAIN = new Dialogue("Again!", Sfx.HERO_AGAIN);
    private static final Dialogue HERO_NOT_YET = new Dialogue("Not yet.", Sfx.HERO_NOT_YET);
    private static final Dialogue HERO_KEEP_UP = new Dialogue("Keep up!", Sfx.HERO_KEEP_UP);
    private static final double HERO_LINE_TIME = 1.45;
    private static final Font FONT_FINISHER_HIT = new Font("Serif", Font.BOLD, 86);
    private static final Font FONT_TITLE = new Font("Serif", Font.BOLD, 46);
    private static final Font FONT_CINEMATIC = new Font("Serif", Font.BOLD, 38);
    private static final Font FONT_VERSUS_NAME = new Font("Serif", Font.BOLD, 56);
    private static final Font FONT_VERSUS_HERO = new Font("Serif", Font.BOLD, 44);
    private static final Font FONT_VERSUS_SUB = new Font("SansSerif", Font.BOLD, 15);
    private static final Font FONT_VERSUS_TAG = new Font("SansSerif", Font.BOLD, 12);
    private static final BasicStroke STROKE_THIN = new BasicStroke(1.4f);
    private static final BasicStroke STROKE_MED = new BasicStroke(2.4f);
    private static final Font FONT_BANNER_SUB = new Font("SansSerif", Font.PLAIN, 16);
    private static final Font FONT_HUD = new Font("SansSerif", Font.BOLD, 13);
    private static final Font FONT_HUD_SMALL = new Font("SansSerif", Font.PLAIN, 11);
    private static final Font FONT_BOSS = new Font("Serif", Font.BOLD, 18);
    private static final Font FONT_COMBO = new Font("Serif", Font.BOLD, 30);
    private static final Font FONT_ABILITY_KEY = new Font("SansSerif", Font.BOLD, 11);
    private static final Font FONT_ABILITY_LABEL = new Font("SansSerif", Font.PLAIN, 10);
    private static final Map<String, BufferedImage> INTRO_PANEL_CACHE = new HashMap<>();
    private static final Map<String, BufferedImage> HUD_PORTRAIT_CACHE = new HashMap<>();
    private static final Map<String, TextSprite> FINISHER_TEXT_CACHE = new HashMap<>();
    private static BufferedImage finisherBandTop;
    private static BufferedImage finisherBandBottom;

    private static final class TextSprite {
        final BufferedImage image;
        final int baseline;

        TextSprite(BufferedImage image, int baseline) {
            this.image = image;
            this.baseline = baseline;
        }
    }

    private final AudioController audio;
    private final RunListener listener;
    private final Random rng = new Random();

    private GameSettings settings = new GameSettings();
    private LevelDefinition level;
    private LevelFactory.LevelLayout layout;
    private ArenaStage stage;
    private PlayerEntity player;
    private BossEntity boss;

    private final List<EnemyEntity> enemies = new ArrayList<>();
    private final List<Projectile> projectiles = new ArrayList<>();
    private final List<HazardZone> hazards = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final List<FloatingText> floaters = new ArrayList<>();
    private final Set<HazardZone> impactPlayed = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Deque<LevelFactory.Spawn> pendingSpawns = new ArrayDeque<>();

    private Phase phase = Phase.ENDED;
    private double phaseTimer;
    private double waveClock;
    private int nextWave;
    private double elapsedSeconds;
    private double worldTime;
    private boolean paused;
    private boolean armoryOpen;
    private int armoryTab;
    private boolean runEnded;
    private boolean notified;
    private boolean duelMode;
    private boolean bossDeathCinematic;
    private double bossDeathClock;
    private boolean bossDeathImpactDone;
    private double finisherClock;
    private double finisherDir = 1.0;
    private double finisherStartX;
    private double finisherEndX;
    private double finisherBossX;
    private double finisherBossScale = 1.3;
    private int finisherCuts;
    private double phaseFxClock;
    private double phaseFxX;
    private double phaseFxY;
    private double comboPop;
    private int introCue;
    private final List<HitSpark> sparks = new ArrayList<>();
    private final ProtagonistAnimator introHeroAnim = new ProtagonistAnimator();
    private boolean bossTelegraphPrev;
    private double playerHpShown = 1.0;
    private double bossHpShown = 1.0;

    private boolean keyLeft;
    private boolean keyRight;
    private boolean keyJump;
    private boolean keyDown;
    private double lastDownTapTime = -10.0;
    private boolean jumpRequested;
    private boolean backstepRequested;
    private boolean dashRequested;
    private boolean relicRequested;
    private boolean lightRequested;
    private boolean heavyRequested;
    private boolean blinkSkillRequested;
    private boolean rageSkillRequested;
    private boolean kunaiSkillRequested;
    private boolean firingHeld;
    private boolean mouseAimActive;
    private double mouseX = 700;
    private double mouseY = 470;
    private boolean keyDispatcherInstalled;

    private double hitstopTimer;
    private double shake;
    private double combatZoom = 1.0;
    private double camFocusX = 640.0;
    private double camFrameZoom = 1.0;
    private double warnCooldown;
    private int comboHits;
    private double comboTimer;
    private boolean playerWasAirborne;
    private double footstepClock;

    private Dialogue heroLine;
    private double heroLineTimer;
    private double heroLineCooldown;
    private boolean lowHealthLineUsed;
    private String bannerTitle = "";
    private String bannerSub = "";
    private double bannerTimer;
    private double bannerTotal;
    private Color bannerColor = Color.WHITE;
    private BufferedImage frameBuffer;

    public GameEngine(AudioController audio, RunListener listener) {
        this.audio = audio;
        this.listener = listener;
        installKeyDispatcher();
    }

    /**
     * Global keyboard hook that forwards key presses to {@link #handleKeyDispatch}
     * while a level is active. A weak reference to the engine prevents the static
     * focus manager from keeping disposed engines alive.
     */
    private void installKeyDispatcher() {
        if (keyDispatcherInstalled || GraphicsEnvironment.isHeadless()) return;
        keyDispatcherInstalled = true;
        WeakReference<GameEngine> ref = new WeakReference<>(this);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(new KeyEventDispatcher() {
            @Override
            public boolean dispatchKeyEvent(KeyEvent e) {
                GameEngine eng = ref.get();
                if (eng == null) return false;
                if (eng.level == null || eng.runEnded || eng.paused) return false;
                int id = e.getID();
                if (id != KeyEvent.KEY_PRESSED && id != KeyEvent.KEY_RELEASED) return false;
                return eng.handleKeyDispatch(e.getKeyCode(), id == KeyEvent.KEY_PRESSED);
            }
        });
    }

    /**
     * Maps raw key codes to gameplay actions: shift guards, E/R/F fire the three
     * skills, J/K drive light and heavy attacks, and TAB/I toggles the armory.
     * Returns true only for keys the engine fully consumes (TAB/I).
     */
    public boolean handleKeyDispatch(int keyCode, boolean pressed) {
        if (level == null || runEnded || paused || isCinematicBusy()) return false;
        switch (keyCode) {
            case KeyEvent.VK_SHIFT -> {
                setGuarding(pressed);
                return false;
            }
            case KeyEvent.VK_E -> {
                if (pressed && !armoryOpen) triggerBlinkSkill();
                return false;
            }
            case KeyEvent.VK_R -> {
                if (pressed && !armoryOpen) triggerRageSkill();
                return false;
            }
            case KeyEvent.VK_F -> {
                if (pressed && !armoryOpen) triggerKunaiSkill();
                return false;
            }
            case KeyEvent.VK_J -> {
                if (!armoryOpen) setFiringFromKey(pressed);
                return false;
            }
            case KeyEvent.VK_K -> {
                if (pressed && !armoryOpen) triggerHeavyFromKey();
                return false;
            }
            case KeyEvent.VK_TAB, KeyEvent.VK_I -> {
                if (pressed) setArmoryOpen(!armoryOpen);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    public void applySettings(GameSettings newSettings) {
        this.settings = newSettings != null ? newSettings : new GameSettings();
        if (player != null) player.applySettings(this.settings);
        if (audio != null) audio.applySettings(this.settings);
    }

    /**
     * (Re)starts a run for the given level definition: builds the arena layout and
     * boss, spawns the player with the active loadout and progression bonuses,
     * clears every transient entity/input flag and resets the phase machine to INTRO.
     */
    public void startLevel(LevelDefinition levelDef, GameSettings userSettings) {
        this.level = levelDef;
        this.settings = userSettings != null ? userSettings : new GameSettings();
        this.layout = LevelFactory.build(levelDef, LOGICAL_WIDTH, FLOOR_Y);
        this.stage = new ArenaStage(layout.getLevelId(), levelDef == null ? null : levelDef.getTheme());
        this.player = new PlayerEntity(layout.getPlayerSpawnX(), FLOOR_Y);
        this.player.setLevelEvolutionId(layout.getLevelId());
        EquipmentLoadout activeGear = EquipmentController.getActiveLoadout();
        if (activeGear != null) {
            EquipmentLoadout runLoadout = activeGear.copy();
            if ("LEVEL_1".equals(layout.getLevelId()) || activeGear.getWeapon() != WeaponStyle.TWIN_CURVED) {
                this.player.setEquipmentLoadout(runLoadout);
            } else {
                for (EquipmentItem.Slot s : EquipmentItem.Slot.values()) {
                    this.player.equipGearItem(runLoadout.getItem(s));
                }
            }
        }
        this.player.applyProgressionBonuses(EquipmentController.getActiveProgress());
        this.player.applySettings(settings);
        this.boss = layout.getBoss();

        enemies.clear();
        projectiles.clear();
        hazards.clear();
        particles.clear();
        floaters.clear();
        pendingSpawns.clear();
        impactPlayed.clear();

        keyLeft = false;
        keyRight = false;
        keyJump = false;
        keyDown = false;
        lastDownTapTime = -10.0;
        jumpRequested = false;
        backstepRequested = false;
        dashRequested = false;
        relicRequested = false;
        lightRequested = false;
        heavyRequested = false;
        blinkSkillRequested = false;
        rageSkillRequested = false;
        kunaiSkillRequested = false;
        firingHeld = false;
        mouseAimActive = false;
        mouseAimActive = false;
        mouseX = layout.getPlayerSpawnX() + 230;
        mouseY = FLOOR_Y - 110;

        phase = Phase.INTRO;
        phaseTimer = 1.7;
        waveClock = 0;
        nextWave = 0;
        elapsedSeconds = 0;
        worldTime = 0;
        paused = false;
        armoryOpen = false;
        armoryTab = 0;
        runEnded = false;
        notified = false;
        duelMode = false;
        bossDeathCinematic = false;
        bossDeathClock = 0;
        bossDeathImpactDone = false;
        finisherClock = 0;
        finisherDir = 1.0;
        finisherCuts = 0;
        phaseFxClock = 0;
        comboPop = 0;
        introCue = 0;
        sparks.clear();
        bossTelegraphPrev = false;
        hitstopTimer = 0;
        shake = 0;
        combatZoom = 1.0;
        camFocusX = 640.0;
        camFrameZoom = 1.0;
        warnCooldown = 0;
        comboHits = 0;
        comboTimer = 0;
        playerWasAirborne = false;
        footstepClock = 0;
        playerHpShown = 1.0;
        bossHpShown = 1.0;
        heroLine = null;
        heroLineTimer = 0;
        heroLineCooldown = 0;
        lowHealthLineUsed = false;

        String roman = levelDef == null ? "" : levelDef.getRomanNumeral();
        String title = levelDef == null ? "" : levelDef.getTitle();
        String subtitle = levelDef == null ? "" : levelDef.getSubtitle();
        setBanner(("LEVEL " + roman).trim(), title + " — " + subtitle, 1.65, stage.getAccent().brighter());
        warmLevelAssets();
        if (audio != null && levelDef != null) {
            audio.applySettings(settings);
            audio.stopAmbient();
            audio.playWaveMusic(levelDef.getTheme());
        }
    }

    public void startDuel(EnemyType opponentType, GameSettings userSettings) {
        startDuel(opponentType, null, userSettings);
    }

    public void startDuel(EnemyType opponentType, EnemyEntity.AIDifficulty difficulty, GameSettings userSettings) {
        LevelDefinition arena = new LevelDefinition("LEVEL_1", "I", "DUEL ARENA", "1v1 Martial Trial",
                "PHASE III", "STANDARD", "One-on-one duel.", "OPPONENT", java.util.List.of("Defeat your opponent"),
                LevelDefinition.DimensionTheme.DUNGEON, false, 1);
        startLevel(arena, userSettings);
        this.duelMode = true;
        this.boss = null;
        this.enemies.clear();
        this.pendingSpawns.clear();
        this.nextWave = LevelFactory.WAVE_COUNT;
        this.phase = Phase.VANGUARD;
        this.phaseTimer = 0.0;
        EnemyEntity duelFoe = new EnemyEntity(opponentType != null ? opponentType : EnemyType.CRIMSON_GUARD, 840, FLOOR_Y);
        if (difficulty != null) {
            duelFoe.setDifficulty(difficulty);
        }
        this.enemies.add(duelFoe);
        setBanner("DUEL", duelFoe.getType().getDisplayName().toUpperCase(), 1.1, stage.getAccent().brighter());
    }

    public void clearInputs() {
        keyLeft = false;
        keyRight = false;
        keyJump = false;
        keyDown = false;
        jumpRequested = false;
        backstepRequested = false;
        dashRequested = false;
        relicRequested = false;
        lightRequested = false;
        heavyRequested = false;
        blinkSkillRequested = false;
        rageSkillRequested = false;
        kunaiSkillRequested = false;
        firingHeld = false;
        mouseAimActive = false;
        if (player != null) {
            player.setGuarding(false);
            player.setCrouching(false);
        }
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
        if (paused) clearInputs();
    }

    public int getArmoryTab() { return armoryTab; }
    public void setArmoryTab(int tab) { this.armoryTab = Math.max(0, Math.min(2, tab)); }
    public double getCameraFocusX() { return camFocusX; }
    public double getCameraFrameZoom() { return camFrameZoom; }

    public boolean isPaused() { return paused; }
    public boolean isArmoryOpen() { return armoryOpen; }
    public void setArmoryOpen(boolean open) {
        this.armoryOpen = open;
        if (open) clearInputs();
    }
    public boolean isRunEnded() { return runEnded; }
    public LevelDefinition getLevel() { return level; }
    public PlayerEntity getPlayer() { return player; }

    public void setMoveKey(char key, boolean pressed) {
        if (isCinematicBusy()) pressed = false;
        char k = Character.toUpperCase(key);
        switch (k) {
            case 'A' -> keyLeft = pressed;
            case 'D' -> keyRight = pressed;
            case 'W' -> {
                if (pressed && !keyJump) jumpRequested = true;
                keyJump = pressed;
            }
            case 'S' -> {
                if (pressed && !keyDown) {
                    if (worldTime - lastDownTapTime <= 0.28) {
                        backstepRequested = true;
                    }
                    lastDownTapTime = worldTime;
                }
                keyDown = pressed;
            }
            default -> { }
        }
    }

    public void setMousePosition(double x, double y) {
        if (Double.isFinite(x) && Double.isFinite(y)) {
            mouseX = x;
            mouseY = y;
        }
    }

    public double screenToWorldX(double screenX) { return screenX; }
    public double screenToWorldY(double screenY) { return screenY; }
    public double getCameraX() { return 0.0; }

    public void setFiring(boolean attackRequested) {
        if (isCinematicBusy()) {
            firingHeld = false;
            return;
        }
        if (attackRequested && !firingHeld && handleUiClick(mouseX, mouseY)) {
            firingHeld = false;
            return;
        }
        if (armoryOpen) {
            firingHeld = false;
            return;
        }
        if (attackRequested && !firingHeld) {
            lightRequested = true;
            mouseAimActive = true;
        }
        firingHeld = attackRequested;
    }

    private void setFiringFromKey(boolean pressed) {
        if (pressed && !firingHeld) {
            lightRequested = true;
            mouseAimActive = false;
        }
        firingHeld = pressed;
    }

    private void triggerHeavyFromKey() {
        if (armoryOpen || isCinematicBusy()) return;
        heavyRequested = true;
        mouseAimActive = false;
    }

    public boolean handleUiClick(double x, double y) {
        if (player == null || isCinematicBusy()) return false;
        if (!armoryOpen) {
            if ((x >= 24 && x <= 144 && y >= 82 && y <= 108) || (x >= 22 && x <= 88 && y >= 18 && y <= 82)) {
                setArmoryOpen(true);
                sfx(Sfx.UI_CLICK);
                return true;
            }
            return false;
        }
        if (x >= 1038 && x <= 1170 && y >= 78 && y <= 112) {
            setArmoryOpen(false);
            sfx(Sfx.UI_CLICK);
            return true;
        }
        for (int t = 0; t < 3; t++) {
            double tx = 602 + t * 142.0;
            if (x >= tx && x <= tx + 134 && y >= 78 && y <= 112) {
                armoryTab = t;
                sfx(Sfx.UI_CLICK);
                return true;
            }
        }
        if (armoryTab == 1) {
            for (int sk = 0; sk < 4; sk++) {
                double sx = 432;
                double sy = 198 + sk * 92.0;
                if (x >= sx && x <= sx + 716 && y >= sy && y <= sy + 76) {
                    if (EquipmentController.upgradeActiveSkill(sk)) {
                        player.applyProgressionBonuses(EquipmentController.getActiveProgress());
                        sfx(Sfx.RELIC);
                    } else {
                        sfx(Sfx.GUARD_HIT);
                    }
                    return true;
                }
            }
            return true;
        }
        if (armoryTab == 2) {
            return true;
        }
        WeaponStyle[] weapons = WeaponStyle.values();
        for (int i = 0; i < weapons.length; i++) {
            double bx = 432;
            double by = 148 + i * 50.0;
            if (x >= bx && x <= bx + 324 && y >= by && y <= by + 44) {
                WeaponStyle chosen = weapons[i];
                EquipmentLoadout active = EquipmentController.getActiveLoadout();
                if (!active.isWeaponUnlocked(chosen)) {
                    sfx(Sfx.GUARD_HIT);
                    return true;
                }
                player.setWeaponStyle(chosen);
                player.applyEquipmentStats();
                active.setWeapon(chosen);
                EquipmentController.saveActiveSession();
                sfx(Sfx.UI_CLICK);
                return true;
            }
        }
        EquipmentItem.Slot[] slots = EquipmentItem.Slot.values();
        for (int s = 0; s < slots.length; s++) {
            EquipmentItem.Slot slot = slots[s];
            int col = 0;
            for (EquipmentItem item : EquipmentItem.values()) {
                if (item.getSlot() != slot) continue;
                double gx = 786 + col * 128.0;
                double gy = 166 + s * 90.0;
                if (x >= gx && x <= gx + 120 && y >= gy && y <= gy + 54) {
                    EquipmentLoadout active = EquipmentController.getActiveLoadout();
                    if (!active.isGearUnlocked(item)) {
                        sfx(Sfx.GUARD_HIT);
                        return true;
                    }
                    player.equipGearItem(item);
                    active.equipItem(item);
                    EquipmentController.saveActiveSession();
                    sfx(Sfx.UI_CLICK);
                    return true;
                }
                col++;
            }
        }
        if (x < 90 || x > 1190 || y < 56 || y > 644) {
            setArmoryOpen(false);
            return true;
        }
        return true;
    }

    public void triggerHeavyAttack() {
        if (armoryOpen || isCinematicBusy()) return;
        heavyRequested = true;
        mouseAimActive = true;
    }

    public void setGuarding(boolean held) {
        if (player != null) player.setGuarding(armoryOpen || isCinematicBusy() ? false : held);
    }

    public void triggerDash() {
        if (armoryOpen || isCinematicBusy()) return;
        dashRequested = true;
    }

    public void triggerRelic() {
        if (armoryOpen || isCinematicBusy()) return;
        relicRequested = true;
    }

    public void triggerBlinkSkill() {
        if (armoryOpen || isCinematicBusy()) return;
        blinkSkillRequested = true;
    }

    public void triggerRageSkill() {
        if (armoryOpen || isCinematicBusy()) return;
        rageSkillRequested = true;
    }

    public void triggerKunaiSkill() {
        if (armoryOpen || isCinematicBusy()) return;
        kunaiSkillRequested = true;
    }

    private boolean isCinematicBusy() {
        if (boss == null) return false;
        if (phase == Phase.BOSS_INTRO || phase == Phase.FINISHER) return true;
        return bossDeathCinematic && phase == Phase.VICTORY_DELAY;
    }

    /**
     * Advances the simulation by one frame. Delta time is clamped to {@link #MAX_DT}
     * so a stalled frame cannot tunnel entities through hitboxes. Handles pause and
     * armory freeze, hitstop, camera focus/zoom smoothing, the finisher cinematic
     * fast-path, and finally updates every entity system and the phase flow.
     */
    public void update(double rawDt) {
        if (rawDt <= 0 || paused || runEnded || level == null || player == null) return;
        double dt = Math.min(rawDt, MAX_DT);

        if (armoryOpen) {
            worldTime += dt * 0.7;
            tickBanner(dt);
            return;
        }

        tickBanner(dt);
        heroLineTimer = Math.max(0, heroLineTimer - dt);
        heroLineCooldown = Math.max(0, heroLineCooldown - dt);
        if (shake > 0.05) shake = Math.max(0.0, shake - dt * 34.0); else shake = 0.0;
        if (combatZoom > 1.0005) combatZoom = 1.0 + (combatZoom - 1.0) * Math.max(0.0, 1.0 - dt * 9.0);
        else combatZoom = 1.0;
        Double foeX = findPrimaryTargetX();
        double targetFocus = foeX != null ? (player.getX() + foeX) * 0.5 : player.getX();
        targetFocus = Math.max(220.0, Math.min(LOGICAL_WIDTH - 220.0, targetFocus));
        camFocusX += (targetFocus - camFocusX) * Math.min(1.0, dt * 8.0);
        double fighterGap = foeX != null ? Math.abs(foeX - player.getX()) : 420.0;
        double desiredZoom = foeX != null ? Math.max(1.0, Math.min(1.10, 1.13 - fighterGap / 2600.0)) : 1.0;
        camFrameZoom += (desiredZoom - camFrameZoom) * Math.min(1.0, dt * 6.0);
        if (warnCooldown > 0) warnCooldown = Math.max(0.0, warnCooldown - dt);
        if (comboTimer > 0) {
            comboTimer -= dt;
            if (comboTimer <= 0) comboHits = 0;
        }
        smoothBars(dt);

        if (hitstopTimer > 0) {
            hitstopTimer = Math.max(0.0, hitstopTimer - dt);
            updateParticles(dt * 0.25);
            return;
        }

        if (comboPop > 0.0) comboPop = Math.max(0.0, comboPop - dt * 4.2);
        if (phaseFxClock > 0.0) phaseFxClock = Math.max(0.0, phaseFxClock - dt);
        if (phase == Phase.FINISHER) {
            elapsedSeconds += dt;
            worldTime += dt * 0.35;
            updateFinisher(dt);
            updateParticles(dt * 0.35);
            updateFloaters(dt * 0.55);
            updateSparks(dt * 0.45);
            return;
        }

        worldTime += dt;
        if (phase != Phase.INTRO && phase != Phase.ENDED) elapsedSeconds += dt;

        double slow = phase == Phase.VICTORY_DELAY ? 0.55 : 1.0;
        double wdt = dt * slow;

        updatePlayer(dt, wdt);
        updateBoss(phase == Phase.VICTORY_DELAY ? dt : wdt);
        updateEnemies(wdt);
        updateProjectiles(wdt);
        updateHazards(wdt);
        separateBodies();
        updateParticles(dt);
        updateFloaters(dt);
        updateSparks(dt);
        updatePhaseFlow(dt);
    }

    private void smoothBars(double dt) {
        if (player != null) {
            double r = player.getMaxHp() <= 0 ? 0.0 : player.getHp() / (double) player.getMaxHp();
            playerHpShown += (r - playerHpShown) * Math.min(1.0, dt * 9.0);
            if (playerHpShown < 0.0) playerHpShown = 0.0;
        }
        if (boss != null) {
            double r = boss.getMaxHp() <= 0 ? 0.0 : Math.max(0.0, boss.getHp()) / (double) boss.getMaxHp();
            bossHpShown += (r - bossHpShown) * Math.min(1.0, dt * 6.0);
            if (bossHpShown < 0.0) bossHpShown = 0.0;
        }
    }

    private void updatePlayer(double dt, double wdt) {
        if (phase == Phase.VICTORY_DELAY && bossDeathCinematic) {
            if (player.isAlive()) player.updateWithInput(0, 0, dt);
            return;
        }
        double moveX = (keyRight ? 1 : 0) - (keyLeft ? 1 : 0);
        boolean alive = player.isAlive();
        Double primaryTargetX = findPrimaryTargetX();
        if (alive) {
            double worldMouseX = camFocusX + (mouseX - camFocusX) / Math.max(1.0, camFrameZoom);
            if (moveX != 0 && (primaryTargetX == null || Math.abs(primaryTargetX - player.getX()) > 200.0)) {
                player.setFacingRight(moveX > 0);
            } else if (mouseAimActive && Math.abs(worldMouseX - player.getX()) > 18.0
                    && (primaryTargetX == null || Math.abs(primaryTargetX - player.getX()) > 180.0)) {
                player.setFacingRight(worldMouseX >= player.getX());
            } else if (primaryTargetX != null) {
                player.faceTargetX(primaryTargetX);
            }
            if ((lightRequested || heavyRequested) && mouseAimActive && Math.abs(worldMouseX - player.getX()) > 18.0) {
                player.setFacingRight(worldMouseX >= player.getX());
                mouseAimActive = false;
            }
            double aim = player.isFacingRight() ? 0.0 : Math.PI;
            player.setAimAngle(aim);
            player.setDirectionalContext(moveX, keyJump, keyDown);

            if (jumpRequested) {
                if (player.triggerJump()) spawnDust(player.getX(), 6);
                jumpRequested = false;
            }
            if (backstepRequested) {
                if (player.triggerBackstep()) {
                    spawnDust(player.getX(), 8);
                    sfx(Sfx.DASH);
                }
                backstepRequested = false;
            }
            if (dashRequested) {
                boolean blinked = false;
                if (primaryTargetX != null && moveX != 0
                        && Math.signum(moveX) == Math.signum(primaryTargetX - player.getX())
                        && Math.abs(primaryTargetX - player.getX()) <= 150.0) {
                    blinked = player.triggerShadowBlink(primaryTargetX);
                }
                if (blinked || player.triggerDash(moveX, 0)) {
                    sfx(Sfx.DASH);
                    spawnBurst(player.getX(), player.getY() - 54, stage.getAccent(), 10);
                    spawnDust(player.getX(), 8);
                }
                dashRequested = false;
            }
            if (relicRequested) {
                if (primaryTargetX != null && Math.abs(primaryTargetX - player.getX()) > 140.0
                        && Math.abs(primaryTargetX - player.getX()) <= 520.0 && player.canUseRelic()) {
                    player.triggerShadowBlink(primaryTargetX);
                }
                if (player.triggerRelic()) handleRelicBurst();
                relicRequested = false;
            }
            if (blinkSkillRequested) {
                double target = primaryTargetX != null ? primaryTargetX
                        : player.getX() + (player.isFacingRight() ? 220 : -220);
                if (player.triggerBlinkSkill(target)) handleBlinkStrikeSkill();
                blinkSkillRequested = false;
            }
            if (rageSkillRequested) {
                if (player.triggerRageSkill()) handleRageOverdriveSkill();
                rageSkillRequested = false;
            }
            if (kunaiSkillRequested) {
                if (player.triggerKunaiSkill()) handleKunaiVolleySkill();
                kunaiSkillRequested = false;
            }
            if (heavyRequested) {
                if (!tryCloseThrow(moveX)) {
                    player.requestHeavyAttack();
                }
                heavyRequested = false;
            }
            if (lightRequested || firingHeld) {
                player.requestLightAttack();
                lightRequested = false;
            }
        } else {
            jumpRequested = false;
            backstepRequested = false;
            dashRequested = false;
            relicRequested = false;
            blinkSkillRequested = false;
            rageSkillRequested = false;
            kunaiSkillRequested = false;
            heavyRequested = false;
            lightRequested = false;
        }

        player.updateWithInput(moveX, 0, wdt);

        if (player.isAlive()) {
            boolean air = !player.isGrounded();
            if (playerWasAirborne && !air && (phase == Phase.VANGUARD || phase == Phase.BOSS)) {
                spawnDust(player.getX(), 10);
                shake = Math.max(shake, 2.2);
            }
            playerWasAirborne = air;
            double speedAbs = Math.abs(player.getWalkVx());
            if (!air && speedAbs > 60 && phase != Phase.VICTORY_DELAY) {
                footstepClock += wdt * Math.min(1.5, speedAbs / 380.0);
                if (footstepClock >= 0.27) {
                    footstepClock -= 0.27;
                    double side = rng.nextBoolean() ? 1.0 : -1.0;
                    spawnDust(player.getX() - side * 14.0, 2);
                }
            } else {
                footstepClock = 0.12;
            }
        } else {
            playerWasAirborne = false;
            footstepClock = 0.0;
        }

        PlayerEntity.Strike strike = player.pollStrike();
        if (strike != null) {
            if (phase == Phase.VANGUARD || phase == Phase.BOSS) {
                resolvePlayerStrike(strike);
            } else if (audio != null) {
                sfx(strike.kind == PlayerEntity.AttackKind.HEAVY ? Sfx.HEAVY : Sfx.SHOOT);
                if (strike.wave != null) projectiles.add(strike.wave);
            }
        }
    }

    private Double findPrimaryTargetX() {
        double bestDist = Double.MAX_VALUE;
        Double bestX = null;
        for (EnemyEntity e : enemies) {
            if (!e.isAlive()) continue;
            double d = Math.abs(e.getX() - player.getX());
            if (d < bestDist) {
                bestDist = d;
                bestX = e.getX();
            }
        }
        if (bestX == null && boss != null && boss.isAlive() && (phase == Phase.BOSS || phase == Phase.BOSS_INTRO)) {
            bestX = boss.getX();
        }
        return bestX;
    }

    private boolean tryCloseThrow(double moveX) {
        if (!player.canAttack() || !player.isGrounded() || Math.abs(moveX) < 0.1) return false;
        EnemyEntity target = null;
        double bestDist = 72.0;
        for (EnemyEntity e : enemies) {
            if (!e.isAlive() || e.isKnockedDown()) continue;
            double d = Math.abs(e.getX() - player.getX());
            if (d <= bestDist) {
                bestDist = d;
                target = e;
            }
        }
        if (target == null) return false;
        double throwDir = player.isFacingRight() ? 1.0 : -1.0;
        double landX = CollisionSystem.clampX(player.getX() + throwDir * 135.0);
        target.setX(landX);
        int dmg = 34;
        HitResult r = target.receiveHit(dmg, 60, player.getX(), true, true, true);
        sfx(Sfx.HEAVY);
        hitstopTimer = Math.max(hitstopTimer, 0.065);
        shake = Math.max(shake, 8.5);
        combatZoom = Math.max(combatZoom, 1.03);
        spawnDust(landX, 12);
        spawnBurst(landX, FLOOR_Y - 40, stage.getAccent(), 14);
        addFloater(player.getX(), player.getY() - 134, "THROW!", new Color(255, 228, 152));
        handleEnemyHitResult(target, r, dmg, true, true, false);
        return true;
    }

    private void resolvePlayerStrike(PlayerEntity.Strike s) {
        sfx(s.kind == PlayerEntity.AttackKind.HEAVY ? Sfx.HEAVY : Sfx.SHOOT);
        if (s.wave != null) projectiles.add(s.wave);

        EnemyEntity bestEnemy = null;
        double bestDist = Double.MAX_VALUE;
        for (EnemyEntity e : enemies) {
            if (!e.isAlive()) continue;
            boolean boxHit = s.hitbox != null && CollisionSystem.boxesOverlap(s.hitbox, e.getHurtbox());
            if (!boxHit && !player.strikeHits(s, e.getX(), e.getY())) continue;
            double d = Math.abs(e.getX() - player.getX());
            if (d < bestDist) {
                bestDist = d;
                bestEnemy = e;
            }
        }
        boolean bossHit = phase == Phase.BOSS && strikeTouchesBoss(s);
        if (bestEnemy != null && (!bossHit || bestDist <= Math.abs(boss.getX() - player.getX()))) {
            boolean heavy = s.kind == PlayerEntity.AttackKind.HEAVY;
            boolean finisher = s.kind == PlayerEntity.AttackKind.LIGHT && s.step == 2;
            boolean crit = isCriticalStrike(s, bestEnemy.isTelegraphing() || bestEnemy.getState() == EnemyEntity.State.RECOVER,
                    bestEnemy.isFacingRight() == player.isFacingRight());
            int finalDmg = crit ? (int) Math.round(s.damage * 1.45) : s.damage;
            HitResult r = bestEnemy.receiveHit(finalDmg, s.poiseDamage, player.getX(), heavy, finisher || heavy, s.knockdown);
            handleEnemyHitResult(bestEnemy, r, finalDmg, heavy, finisher, crit);
        } else if (bossHit) {
            boolean heavy = s.kind == PlayerEntity.AttackKind.HEAVY;
            boolean finisher = s.kind == PlayerEntity.AttackKind.LIGHT && s.step == 2;
            boolean crit = isCriticalStrike(s, boss.isTelegraphing(), boss.isFacingRight() == player.isFacingRight());
            int finalDmg = crit ? (int) Math.round(s.damage * 1.35) : s.damage;
            applyPlayerHitToBoss(finalDmg, heavy, finisher, crit);
        }
    }

    private boolean isCriticalStrike(PlayerEntity.Strike s, boolean counterWindow, boolean backHit) {
        double chance = s.critChance + (counterWindow ? 0.25 : 0.0) + (backHit ? 0.22 : 0.0);
        return rng.nextDouble() < chance;
    }

    private boolean strikeTouchesBoss(PlayerEntity.Strike s) {
        if (boss == null || !boss.isAlive() || boss.getHp() <= 0) return false;
        if (s.hitbox != null && CollisionSystem.boxesOverlap(s.hitbox, boss.getHurtbox())) {
            return true;
        }
        double cx = player.getX();
        double cy = player.getY() - (s.kind == PlayerEntity.AttackKind.AIR ? 34 : 88);
        double dx = boss.getX() - cx;
        double dy = boss.getBodyCenterY() - cy;
        double dist = Math.hypot(dx, dy);
        double scale = boss.getBodyScale();
        if (dist > s.reach + 56 * scale) return false;
        double ang = Math.atan2(dy, dx);
        return Math.abs(CollisionSystem.angleDelta(ang, s.aimAngle)) <= s.halfArcRad + 0.45;
    }

    private void handleEnemyHitResult(EnemyEntity e, HitResult r, int dmg, boolean heavy, boolean finisher, boolean crit) {
        if (r == null || r == HitResult.IGNORED) return;
        double sc = e.getType().getScale();
        double hx = e.getX();
        double hy = GameLimits.FLOOR_Y - 76 * sc;
        switch (r) {
            case BLOCKED -> {
                sfx(Sfx.GUARD_HIT);
                hitstopTimer = Math.max(hitstopTimer, 0.024);
                shake = Math.max(shake, 2.6);
                spawnBurst(hx, hy, new Color(214, 228, 255), 6);
                addSpark(hx, hy, 0.0, 26, 1, new Color(214, 228, 255), 0.16);
                addFloater(hx, hy - 44, "BLOCKED", new Color(196, 214, 238));
                player.addEchoCharge(2);
            }
            case GUARD_BROKEN -> {
                sfx(Sfx.HIT);
                hitstopTimer = Math.max(hitstopTimer, 0.075);
                shake = Math.max(shake, 9);
                combatZoom = Math.max(combatZoom, 1.03);
                spawnBurst(hx, hy, Color.WHITE, 16);
                spawnBurst(hx, hy, new Color(255, 214, 130), 10);
                sparkAt(hx, hy, player.getX(), player.getY() - 88, 54, true, new Color(255, 214, 130));
                addFloater(hx, hy - 48, "GUARD BREAK", new Color(255, 214, 130));
                registerComboHit();
                player.addEchoCharge(8);
                player.addScore(Math.max(1, dmg / 2));
            }
            case KILLED -> {
                sfx(Sfx.HIT);
                hitstopTimer = Math.max(hitstopTimer, 0.065);
                shake = Math.max(shake, 8);
                combatZoom = Math.max(combatZoom, 1.025);
                spawnBurst(hx, hy, new Color(255, 232, 200), 22);
                sparkAt(hx, hy, player.getX(), player.getY() - 88, 60, heavy || crit, new Color(255, 232, 200));
                if (settings.isShowDamageNumbers()) {
                    addFloater(hx + (rng.nextDouble() * 16 - 8), hy - 48,
                            (crit ? "CRIT " : "") + dmg, crit ? new Color(255, 220, 108) : new Color(255, 240, 200));
                }
                registerComboHit();
                player.addEchoCharge(8);
                onEnemyKilled(e);
            }
            case HIT -> {
                sfx(Sfx.HIT);
                hitstopTimer = Math.max(hitstopTimer, heavy || crit ? 0.065 : (finisher ? 0.05 : 0.03));
                shake = Math.max(shake, heavy || crit ? 8.5 : (finisher ? 6 : 3.5));
                if (crit || heavy) combatZoom = Math.max(combatZoom, 1.025);
                Color hitCol = crit ? new Color(255, 224, 128) : new Color(255, 226, 190);
                spawnBurst(hx, hy, hitCol, heavy || crit ? 16 : 9);
                sparkAt(hx, hy, player.getX(), player.getY() - 88, heavy || crit ? 52 : 34, heavy || crit, hitCol);
                if (settings.isShowDamageNumbers()) {
                    addFloater(hx + (rng.nextDouble() * 18 - 9), hy - 44,
                            (crit ? "CRIT " : "") + dmg,
                            crit ? new Color(255, 220, 104) : (heavy ? new Color(255, 178, 118) : new Color(255, 242, 224)));
                }
                registerComboHit();
                player.addEchoCharge(heavy ? 9 : 6);
                player.addScore(dmg);
            }
            default -> { }
        }
    }

    private void onEnemyKilled(EnemyEntity e) {
        int bonus = e.getType().getScoreValue();
        player.addScore(bonus);
        EquipmentController.rewardActiveKill(35, "FIRST_BLOOD");
        addFloater(e.getX(), GameLimits.FLOOR_Y - 130, "+" + bonus, new Color(255, 224, 150));
        spawnBurst(e.getX(), GameLimits.FLOOR_Y - 70, e.getType().getGlow(), 18);
        spawnBurst(e.getX(), GameLimits.FLOOR_Y - 60, Color.WHITE, 8);
    }

    private void applyPlayerHitToBoss(int dmg, boolean heavy, boolean finisher, boolean crit) {
        if (boss == null || boss.getHp() <= 0 || phase != Phase.BOSS) return;
        double bx = boss.getX();
        double by = boss.getBodyCenterY();
        if (boss.isInvulnerable()) {
            sfx(Sfx.GUARD_HIT);
            shake = Math.max(shake, 2.0);
            spawnBurst(bx, by, new Color(200, 224, 255), 6);
            addFloater(bx, by - 66, "WARDED", new Color(200, 224, 255));
            return;
        }
        int hp = boss.getHp();
        if (boss.isCounterStance()) {
            int counterDmg = Math.max(1, dmg / 3);
            if (counterDmg >= hp) {
                startFinisher(dmg, heavy, finisher, crit);
                return;
            }
            boss.takeDamage(dmg);
            sfx(Sfx.GUARD_HIT);
            shake = Math.max(shake, 4.5);
            spawnBurst(bx, by, new Color(255, 212, 130), 10);
            addFloater(bx, by - 58, "COUNTER GUARD", new Color(255, 200, 120));
            return;
        }
        if (dmg >= hp) {
            if (hp > 1) boss.takeDamage(hp - 1);
            startFinisher(dmg, heavy, finisher, crit);
            return;
        }
        boss.takeDamage(dmg);
        sfx(Sfx.HIT);
        hitstopTimer = Math.max(hitstopTimer, heavy || crit ? 0.06 : (finisher ? 0.045 : 0.03));
        shake = Math.max(shake, heavy || crit ? 9 : 5);
        if (heavy || crit) combatZoom = Math.max(combatZoom, 1.022);
        Color hitCol = crit ? new Color(255, 224, 120) : new Color(255, 230, 200);
        spawnBurst(bx + (rng.nextDouble() * 44 - 22), by + (rng.nextDouble() * 40 - 20), hitCol, heavy || crit ? 16 : 10);
        sparkAt(bx + (rng.nextDouble() * 30 - 15), by + (rng.nextDouble() * 30 - 15),
                player.getX(), player.getY() - 88, heavy || crit ? 58 : 40, heavy || crit, hitCol);
        if (settings.isShowDamageNumbers()) {
            addFloater(bx + (rng.nextDouble() * 44 - 22), by - 34, (crit ? "CRIT " : "") + dmg,
                    crit ? new Color(255, 224, 110) : (heavy ? new Color(255, 178, 118) : new Color(255, 242, 224)));
        }
        registerComboHit();
        player.addEchoCharge(heavy ? 8 : 5);
        player.addScore(dmg);
    }

    private Color finisherColor() {
        if (player != null && player.getWeaponStyle() != null) return player.getWeaponStyle().getTrailAccent();
        return stage.getAccent();
    }

    private void startFinisher(int dmg, boolean heavy, boolean finisher, boolean crit) {
        if (boss == null || player == null || phase != Phase.BOSS) return;
        double bx = boss.getX();
        double bs = boss.getBodyScale();
        double dir = player.getX() <= bx ? 1.0 : -1.0;
        finisherDir = dir;
        finisherBossX = bx;
        finisherBossScale = bs;
        finisherClock = 0;
        finisherCuts = 0;
        finisherStartX = CollisionSystem.clampX(bx - dir * 96.0 * (bs / 1.3));
        finisherEndX = CollisionSystem.clampX(bx + dir * 168.0 * (bs / 1.3));
        if (Math.abs(finisherEndX - bx) < 34.0) {
            finisherEndX = CollisionSystem.clampX(bx + dir * 120.0);
        }
        boss.freezeForFinisher(dir < 0);
        player.haltForCinematic(dir > 0, finisherStartX);
        player.setClipPreview(ProtagonistAnimator.Clip.WEAPON_ATTACK, 0.10, 3);
        clearInputs();
        enemies.clear();
        hazards.clear();
        projectiles.removeIf(p -> !p.isFromPlayer());
        bossDeathCinematic = true;
        phase = Phase.FINISHER;
        if (audio != null) audio.stopMusic();
        sfx(Sfx.ANNOUNCE_AND);
        hitstopTimer = Math.max(hitstopTimer, 0.12);
        shake = Math.max(shake, 10);
        combatZoom = 1.0;
        camFrameZoom = 1.0;
        sfx(Sfx.HEAVY);
        Color col = finisherColor();
        addSpark(bx, FLOOR_Y - 88.0 * bs, dir > 0 ? -0.9 : Math.PI + 0.9, 76.0 * bs, 1, col.brighter(), 0.34);
        spawnBurst(bx, FLOOR_Y - 96.0 * bs, Color.WHITE, 10);
        addFloater(bx, FLOOR_Y - 150.0 * bs, "SHATTER", new Color(255, 240, 220));
        comboPop = 1.0;
    }

    private void updateFinisher(double dt) {
        if (boss == null || player == null) {
            if (phase == Phase.FINISHER) phase = Phase.BOSS;
            return;
        }
        finisherClock += dt;
        double t = finisherClock;
        double px;
        double poseT;
        if (t < FINISHER_WINDUP) {
            double k = FighterArt.easeOut(FighterArt.clamp01(t / FINISHER_WINDUP));
            px = finisherStartX - finisherDir * 12.0 * (1.0 - k);
            poseT = 0.10 + 0.22 * k;
        } else if (t < FINISHER_DASH_END) {
            double k = FighterArt.smooth(FighterArt.clamp01((t - FINISHER_WINDUP) / (FINISHER_DASH_END - FINISHER_WINDUP)));
            px = FighterArt.lerp(finisherStartX, finisherEndX, k);
            poseT = 0.32 + 0.30 * k;
        } else {
            double k = FighterArt.easeOut(FighterArt.clamp01((t - FINISHER_DASH_END) / 0.30));
            px = finisherEndX + finisherDir * 12.0 * k;
            poseT = 0.62 + 0.06 * k;
        }
        player.setClipPreview(ProtagonistAnimator.Clip.WEAPON_ATTACK, poseT, 3);
        player.updateWithInput(0, 0, dt * 0.45);
        player.setX(CollisionSystem.clampX(px));

        for (int i = 0; i < FINISHER_CUTS.length; i++) {
            if (finisherCuts <= i && t >= FINISHER_WINDUP + FINISHER_CUTS[i][6]) {
                finisherCuts = i + 1;
                triggerFinisherCut(i);
            }
        }
        if (t >= FINISHER_TIME) {
            releaseFinisher();
        }
    }

    private void triggerFinisherCut(int index) {
        double[] c = FINISHER_CUTS[index];
        double bs = finisherBossScale;
        double cx = finisherBossX + c[0] * bs;
        double cy = FLOOR_Y + c[1] * bs;
        Color col = FighterArt.mix(finisherColor(), Color.WHITE, index == FINISHER_CUTS.length - 1 ? 0.45 : 0.15);
        addSpark(cx, cy, c[2], c[4] * bs, 0, col, 0.42);
        addSpark(cx, cy, c[2], c[4] * bs * 0.9, 1, FighterArt.mix(col, Color.WHITE, 0.5), 0.28);
        spawnBurst(cx, cy, col, 14 + index * 4);
        spawnBurst(cx, cy, Color.WHITE, 6);
        shake = Math.max(shake, 5.5 + index * 2.2);
        hitstopTimer = Math.max(hitstopTimer, index == FINISHER_CUTS.length - 1 ? 0.05 : 0.022);
        if (index == FINISHER_CUTS.length - 1) {
            if (audio != null) audio.playBossSuspense();
            sfx(Sfx.ANNOUNCE_BAM);
            sfx(Sfx.HEAVY);
        } else {
            sfx(Sfx.SHOOT);
        }
    }

    private void releaseFinisher() {
        if (boss == null || phase != Phase.FINISHER) return;
        int remaining = Math.max(1, boss.getHp());
        boss.takeDamage(remaining);
        double cx = finisherBossX;
        double cy = FLOOR_Y - 88.0 * finisherBossScale;
        sfx(Sfx.PARRY);
        spawnBurst(cx, cy, Color.WHITE, 22);
        spawnBurst(cx, cy, finisherColor(), 16);
        addSpark(cx, cy, finisherDir > 0 ? -0.4 : Math.PI + 0.4, 128.0 * finisherBossScale, 1, Color.WHITE, 0.5);
        beginBossDeath();
    }

    private void handleRelicBurst() {
        double cx = player.getX();
        double cy = player.getY() - 84;
        WeaponStyle ws = player.getWeaponStyle() != null ? player.getWeaponStyle() : WeaponStyle.TWIN_CURVED;
        Color col = ws.getTrailAccent();
        sfx(Sfx.RELIC);
        spawnBurst(cx, cy, new Color(255, 236, 190), 28);
        spawnBurst(cx, cy, col, 16);
        addFloater(cx, player.getY() - 142, ws.getSpecialName().toUpperCase(), new Color(255, 238, 190));
        hitstopTimer = Math.max(hitstopTimer, 0.05);
        shake = Math.max(shake, 11);
        combatZoom = Math.max(combatZoom, 1.04);

        double radius = 225;
        int dmg = 42;
        int poiseDmg = 62;
        double dir = player.isFacingRight() ? 1.0 : -1.0;

        switch (ws.getSpecialKind()) {
            case CRESCENT_TEMPEST -> {
                projectiles.add(new Projectile(cx + 30, cy, 700, 0, 20, true, col, 24, Projectile.Kind.CRESCENT, 0.7, 0.0, 0.0));
                projectiles.add(new Projectile(cx - 30, cy, -700, 0, 20, true, col, 24, Projectile.Kind.CRESCENT, 0.7, Math.PI, 0.0));
            }
            case IAI_FLASH_CUT -> {
                dmg = 52;
                player.setX(CollisionSystem.clampX(cx + dir * 165));
                projectiles.add(new Projectile(player.getX(), cy, dir * 820, 0, 24, true, col, 26, Projectile.Kind.CRESCENT, 0.55, dir >= 0 ? 0.0 : Math.PI, 0.0));
            }
            case SOVEREIGN_THRUST -> {
                radius = 270;
                dmg = 48;
                projectiles.add(new Projectile(cx + dir * 32, cy - 12, dir * 760, -40, 22, true, col, 24, Projectile.Kind.CRESCENT, 0.75, dir >= 0 ? 0.0 : Math.PI, 0.0));
                projectiles.add(new Projectile(cx + dir * 32, cy + 12, dir * 760, 40, 22, true, col, 24, Projectile.Kind.CRESCENT, 0.75, dir >= 0 ? 0.0 : Math.PI, 0.0));
            }
            case ABYSSAL_IMPALE -> {
                radius = 320;
                dmg = 46;
                projectiles.add(new Projectile(cx + dir * 40, cy, dir * 880, 0, 28, true, col, 22, Projectile.Kind.SHARD, 0.85, dir >= 0 ? 0.0 : Math.PI, 0.0));
            }
            case SOUL_HARVEST -> {
                radius = 285;
                dmg = 44;
                player.heal(16);
                for (EnemyEntity e : enemies) {
                    if (e.isAlive() && Math.abs(e.getX() - cx) < 380) {
                        e.setX(CollisionSystem.clampX(cx + Math.signum(e.getX() - cx) * 90));
                    }
                }
            }
            case EARTHBREAKER_SLAM -> {
                dmg = 56;
                poiseDmg = 95;
                projectiles.add(new Projectile(cx + 28, FLOOR_Y - 22, 640, 0, 26, true, col, 24, Projectile.Kind.CRESCENT, 0.9, 0.0, 0.0));
                projectiles.add(new Projectile(cx - 28, FLOOR_Y - 22, -640, 0, 26, true, col, 24, Projectile.Kind.CRESCENT, 0.9, Math.PI, 0.0));
            }
            case PHANTOM_FLURRY -> {
                dmg = 38;
                Double targetX = findPrimaryTargetX();
                if (targetX != null) {
                    player.triggerShadowBlink(targetX);
                }
                for (int k = -1; k <= 1; k++) {
                    double a = (player.isFacingRight() ? 0.0 : Math.PI) + k * 0.16;
                    projectiles.add(new Projectile(player.getX(), cy, Math.cos(a) * 820, Math.sin(a) * 820, 15, true, col, 14, Projectile.Kind.SHARD, 0.65, a, 0.0));
                }
            }
            case DIMENSIONAL_SEVER -> {
                radius = 260;
                dmg = 46;
                for (int i = 0; i < 4; i++) {
                    double a = i * Math.PI * 0.5 + 0.35;
                    projectiles.add(new Projectile(cx, cy, Math.cos(a) * 520, Math.sin(a) * 520, 16, true, col, 16, Projectile.Kind.CUBE, 1.0, a, 3.0));
                }
            }
            case STARLIGHT_JUDGMENT -> {
                radius = 300;
                dmg = 62;
                poiseDmg = 88;
                projectiles.add(new Projectile(cx + dir * 34, cy, dir * 820, 0, 32, true, col, 32, Projectile.Kind.CRESCENT, 0.85, dir >= 0 ? 0.0 : Math.PI, 0.0));
            }
        }

        double hitX = player.getX();
        for (EnemyEntity e : enemies) {
            if (!e.isAlive()) continue;
            if (Math.abs(e.getX() - hitX) <= radius) {
                HitResult r = e.receiveHit(dmg, poiseDmg, hitX, true, true, true);
                handleEnemyHitResult(e, r, dmg, true, true, false);
            }
        }
        if (boss != null && boss.isAlive() && phase == Phase.BOSS && Math.abs(boss.getX() - hitX) <= radius + 35) {
            applyPlayerHitToBoss(dmg, true, true, false);
        }
    }

    private void handleBlinkStrikeSkill() {
        double cx = player.getX();
        double cy = player.getY() - 88;
        sfx(Sfx.DASH);
        sfx(Sfx.HEAVY);
        spawnBurst(cx, cy, stage.getAccent(), 22);
        addFloater(cx, player.getY() - 142, "SHADOW AMBUSH!", new Color(180, 232, 255));
        hitstopTimer = Math.max(hitstopTimer, 0.045);
        shake = Math.max(shake, 8.0);
        for (EnemyEntity e : enemies) {
            if (e.isAlive() && Math.abs(e.getX() - cx) <= 165) {
                HitResult r = e.receiveHit(32, 42, cx, true, false, false);
                handleEnemyHitResult(e, r, 32, true, false, true);
            }
        }
        if (boss != null && boss.isAlive() && phase == Phase.BOSS && Math.abs(boss.getX() - cx) <= 195) {
            applyPlayerHitToBoss(32, true, false, true);
        }
    }

    private void handleRageOverdriveSkill() {
        double cx = player.getX();
        double cy = player.getY() - 92;
        sfx(Sfx.BOSS_PHASE);
        spawnBurst(cx, cy, new Color(255, 132, 68), 26);
        addFloater(cx, player.getY() - 146, "SHADOW OVERDRIVE!", new Color(255, 180, 108));
        hitstopTimer = Math.max(hitstopTimer, 0.05);
        shake = Math.max(shake, 9.0);
    }

    private void handleKunaiVolleySkill() {
        double cx = player.getX();
        double cy = player.getY() - 92;
        double baseAng = player.isFacingRight() ? 0.0 : Math.PI;
        Color c = player.getWeaponStyle() != null ? player.getWeaponStyle().getTrailAccent() : stage.getAccent();
        sfx(Sfx.SHOOT);
        for (int k = -1; k <= 1; k++) {
            double a = baseAng + k * 0.09;
            projectiles.add(new Projectile(cx + Math.cos(a) * 28, cy + k * 8,
                    Math.cos(a) * 860, Math.sin(a) * 860,
                    14, true, c, 12, Projectile.Kind.SHARD, 0.9, a, 0.0));
        }
        addFloater(cx, player.getY() - 134, "KUNAI VOLLEY", c);
    }

    private void updateBoss(double wdt) {
        if (boss == null) return;
        if (phase == Phase.BOSS_INTRO) {
            boss.updateBossAI(player, wdt, projectiles, hazards);
            return;
        }
        if (phase != Phase.BOSS && phase != Phase.VICTORY_DELAY) return;
        boss.updateBossAI(player, wdt, projectiles, hazards);
        if (phase == Phase.BOSS) {
            if (boss.consumePhaseShiftNotification()) onBossPhaseShift();
            for (BossEntity.SummonRequest req : boss.pollSummons()) {
                EnemyEntity phantom = new EnemyEntity(req.type, req.x, FLOOR_Y);
                if (req.maxHpOverride > 0) {
                    phantom.setSummonedHp(req.maxHpOverride);
                }
                enemies.add(phantom);
                spawnBurst(req.x, FLOOR_Y - 76, stage.getAccent(), 18);
                addFloater(req.x, FLOOR_Y - 140, "ECHO SUMMONED", stage.getAccent().brighter());
            }
            boolean tele = boss.isTelegraphing();
            if (tele && !bossTelegraphPrev && warnCooldown <= 0) {
                warnCooldown = 0.3;
                sfx(Sfx.WARN);
                double bx = boss.getX() + (boss.isFacingRight() ? 1 : -1) * 70 * boss.getBodyScale();
                double by = boss.getY() - 130 * boss.getBodyScale();
                spawnBurst(bx, by, stage.getAccent(), 8);
            }
            bossTelegraphPrev = tele;
            BossEntity.BossStrike s = boss.pollStrike();
            if (s != null && player.isAlive() && boss.strikeHits(s, player.getX(), player.getY())) {
                damagePlayer(s.damage, boss.getX(), s.heavy, boss);
            }
        } else {
            boss.pollStrike();
        }
    }

    private void onBossPhaseShift() {
        sfx(Sfx.BOSS_PHASE);
        heroSay(boss.getPhase() >= 3 ? HERO_NOT_YET : HERO_AGAIN);
        shake = Math.max(shake, 16);
        hitstopTimer = Math.max(hitstopTimer, 0.09);
        combatZoom = Math.max(combatZoom, 1.045);
        int p = boss.getPhase();
        phaseFxClock = PHASE_FX_TIME;
        phaseFxX = boss.getX();
        phaseFxY = boss.getBodyCenterY();
        addSpark(boss.getX(), boss.getBodyCenterY(), 0.0, 92 * boss.getBodyScale(), 1, stage.getAccent().brighter(), 0.46);
        spawnBurst(boss.getX(), boss.getBodyCenterY(), stage.getAccent(), 34);
        spawnBurst(boss.getX(), boss.getBodyCenterY(), Color.WHITE, 14);
        setBanner(p >= 3 ? "PHASE III" : "PHASE II", boss.getBossName() + " · " + boss.getBossEpithet(),
                1.35, stage.getAccent().brighter());
    }

    private void updateEnemies(double wdt) {
        if (enemies.isEmpty()) return;
        for (EnemyEntity e : enemies) {
            e.updateAI(player, wdt);
            if (e.consumeTelegraphStart() && warnCooldown <= 0) {
                warnCooldown = 0.22;
                sfx(Sfx.WARN);
            }
            EnemyEntity.EnemyStrike s = e.pollStrike();
            if (s != null && player.isAlive() && (phase == Phase.VANGUARD || phase == Phase.BOSS)) {
                double ex = e.getX();
                double ey = FLOOR_Y - 58;
                double px = player.getX();
                double py = player.getY() - 56;
                double dist = Math.hypot(px - ex, py - ey);
                double ang = Math.atan2(py - ey, px - ex);
                if (dist <= s.reach + 34 && Math.abs(CollisionSystem.angleDelta(ang, s.aimAngle)) <= s.halfArc + 0.35) {
                    damagePlayer(s.damage, ex, s.heavy || s.knockdown, e);
                }
            }
        }
        if (phase == Phase.BOSS) {
            enemies.removeIf(EnemyEntity::isDeathComplete);
        }
    }

    private boolean damagePlayer(int dmg, double sourceX, boolean heavy, Combatant attacker) {
        if (player == null || !player.isAlive() || player.isInvulnerable()) return false;
        if (player.tryParry()) {
            if (attacker instanceof EnemyEntity e) {
                e.staggerFromParry(1.15);
            } else if (attacker != null) {
                attacker.applyStagger(0.9);
            }
            player.addEchoCharge(15);
            sfx(Sfx.PARRY);
            heroSay(HERO_SLOW);
            hitstopTimer = Math.max(hitstopTimer, 0.065);
            shake = Math.max(shake, 6.5);
            combatZoom = Math.max(combatZoom, 1.035);
            addFloater(player.getX(), player.getY() - 138, "PARRY!", new Color(255, 236, 170));
            spawnBurst(player.getX(), player.getY() - 95, new Color(255, 230, 160), 18);
            addSpark(player.getX(), player.getY() - 92, 0.0, 48, 1, new Color(255, 230, 160), 0.24);
            addSpark(player.getX(), player.getY() - 92, -0.6, 44, 0, Color.WHITE, 0.2);
            return true;
        }
        boolean guarding = player.isGuarding();
        int before = player.getHp();
        player.takeDamage(dmg);
        if (player.getHp() == before) return false;
        if (guarding && player.getGuardFlashTimer() > 0) {
            sfx(Sfx.GUARD_HIT);
            shake = Math.max(shake, 2.5);
            spawnBurst(player.getX(), player.getY() - 82, new Color(206, 224, 255), 7);
            addSpark(player.getX(), player.getY() - 82, 0.0, 26, 1, new Color(206, 224, 255), 0.15);
            addFloater(player.getX(), player.getY() - 130, "-" + (before - player.getHp()), new Color(190, 208, 232));
        } else {
            sfx(Sfx.HIT);
            hitstopTimer = Math.max(hitstopTimer, heavy ? 0.07 : 0.035);
            shake = Math.max(shake, heavy ? 12 : 6);
            if (heavy && dmg >= 20) {
                player.triggerKnockdown(sourceX);
            }
            spawnBurst(player.getX(), player.getY() - 72, new Color(255, 96, 76), 12);
            sparkAt(player.getX(), player.getY() - 78, sourceX, player.getY() - 88, heavy ? 46 : 32, heavy, new Color(255, 96, 76));
            addFloater(player.getX(), player.getY() - 130, "-" + (before - player.getHp()), new Color(255, 126, 104));
            comboHits = 0;
            comboTimer = 0;
        }
        if (player.getHp() <= 0) {
            startDefeat();
        } else if (!lowHealthLineUsed && heroLineCooldown <= 0 && player.getHp() <= player.getMaxHp() * 0.30) {
            lowHealthLineUsed = true;
            heroSay(HERO_NOT_YET);
        }
        return true;
    }

    private void updateProjectiles(double wdt) {
        if (projectiles.isEmpty()) return;
        for (int i = 0; i < projectiles.size(); ) {
            Projectile p = projectiles.get(i);
            p.update(wdt);
            if (!p.isActive()) {
                projectiles.remove(i);
                continue;
            }
            double px = p.getX();
            double py = p.getY();
            if (px < -40 || px > LOGICAL_WIDTH + 40 || py < -90 || py > LOGICAL_HEIGHT + 40) {
                projectiles.remove(i);
                continue;
            }
            if (p.isFromPlayer()) {
                boolean consumed = false;
                for (EnemyEntity e : enemies) {
                    if (!e.isAlive()) continue;
                    double ex = e.getX();
                    double ey = FLOOR_Y - 58 * e.getType().getScale();
                    if (CollisionSystem.circlesOverlap(px, py, p.getRadius(), ex, ey, e.getHitRadius() + 6)) {
                        double dir = Math.signum(p.getVx());
                        HitResult r = e.receiveHit(p.getDamage(), 12, px - dir * 24.0, false, false, false);
                        handleEnemyHitResult(e, r, p.getDamage(), false, false, false);
                        if (r != HitResult.IGNORED) consumed = true;
                        break;
                    }
                }
                if (!consumed && boss != null && boss.isAlive() && phase == Phase.BOSS) {
                    double br = 50 * boss.getBodyScale();
                    if (CollisionSystem.circlesOverlap(px, py, p.getRadius(), boss.getX(), boss.getBodyCenterY(), br)) {
                        applyPlayerHitToBoss(p.getDamage(), false, false, false);
                        consumed = true;
                    }
                }
                if (consumed) {
                    projectiles.remove(p);
                    if (phase == Phase.FINISHER) return;
                    continue;
                }
            } else if (player.isAlive()) {
                double hx = player.getX();
                double topY = player.getY() - player.getHurtHeight();
                if (py + p.getRadius() >= topY) {
                    double hy = player.getY() - player.getHurtHeight() * 0.5;
                    if (CollisionSystem.circlesOverlap(px, py, p.getRadius(), hx, hy, 26)) {
                        if (damagePlayer(p.getDamage(), px - Math.signum(p.getVx()) * 24.0, false, null)) {
                            projectiles.remove(p);
                            continue;
                        }
                    }
                }
            }
            i++;
        }
    }

    private void updateHazards(double wdt) {
        if (hazards.isEmpty()) return;
        Iterator<HazardZone> it = hazards.iterator();
        while (it.hasNext()) {
            HazardZone h = it.next();
            boolean wasTelegraph = h.isTelegraphing();
            h.update(wdt);
            if (wasTelegraph && h.isDangerous() && impactPlayed.add(h)) {
                switch (h.getKind()) {
                    case EXPLOSION, METEOR, CUBE_FALL -> {
                        spawnBurst(h.getX(), FLOOR_Y - 22, h.getColor(), 14);
                        spawnDust(h.getX(), 7);
                        shake = Math.max(shake, 4.5);
                        if (Math.abs(h.getX() - player.getX()) < 520) sfx(Sfx.HEAVY);
                    }
                    case BEAM -> shake = Math.max(shake, 5);
                    case SINGULARITY -> spawnBurst(h.getX(), FLOOR_Y - 92, h.getColor(), 12);
                    default -> { }
                }
            }
            if (h.getKind() == HazardZone.Kind.SINGULARITY && !h.isFinished() && player.isAlive()) {
                double dx = h.getX() - player.getX();
                double dist = Math.abs(dx);
                if (dist > 6 && dist <= h.getPullRadius()) {
                    double strength = h.isTelegraphing() ? 0.85 : 0.3;
                    double step = Math.min(dist - 4, h.getPullSpeed() * strength * wdt);
                    player.setX(CollisionSystem.clampX(player.getX() + Math.signum(dx) * step));
                }
            }
            if (h.isDangerous() && !h.hasHitPlayer() && player.isAlive()
                    && h.intersectsPlayer(player.getX(), player.getY(), player.getHurtHeight())) {
                if (damagePlayer(h.getDamage(), h.getX(), h.getKind() != HazardZone.Kind.CHAIN_BAND, null)) {
                    h.markHitPlayer();
                }
            }
            if (h.isFinished()) it.remove();
        }
    }

    private void separateBodies() {
        if (player == null || !player.isAlive() || player.isDashing()) return;
        for (EnemyEntity e : enemies) {
            if (!e.isAlive()) continue;
            double minDist = e.getHitRadius() + 16;
            double dx = player.getX() - e.getX();
            double dist = Math.abs(dx);
            if (dist < minDist) {
                double dir = dist < 0.001 ? (player.getX() < e.getX() ? -1.0 : 1.0) : Math.signum(dx);
                double push = (minDist - dist) * 0.55;
                player.setX(CollisionSystem.clampX(player.getX() + dir * push));
                e.setX(CollisionSystem.clampX(e.getX() - dir * push));
            }
        }
        if (boss != null && boss.isAlive() && (phase == Phase.BOSS || phase == Phase.BOSS_INTRO)) {
            double minDist = 44 * boss.getBodyScale() + 18;
            double dx = player.getX() - boss.getX();
            double dist = Math.abs(dx);
            if (dist < minDist) {
                double dir = dist < 0.001 ? (player.getX() < boss.getX() ? -1.0 : 1.0) : Math.signum(dx);
                player.setX(CollisionSystem.clampX(boss.getX() + dir * minDist));
            }
        }
        for (int i = 0; i < enemies.size(); i++) {
            EnemyEntity a = enemies.get(i);
            if (!a.isAlive()) continue;
            for (int j = i + 1; j < enemies.size(); j++) {
                EnemyEntity b = enemies.get(j);
                if (!b.isAlive()) continue;
                double min = (a.getHitRadius() + b.getHitRadius()) * 0.8;
                double dx = a.getX() - b.getX();
                double dist = Math.abs(dx);
                if (dist < min) {
                    double dir = dist < 0.001 ? 1.0 : Math.signum(dx);
                    double push = (min - dist) * 0.5;
                    a.setX(CollisionSystem.clampX(a.getX() + dir * push));
                    b.setX(CollisionSystem.clampX(b.getX() - dir * push));
                }
            }
        }
    }

    private void updatePhaseFlow(double dt) {
        switch (phase) {
            case INTRO -> {
                phaseTimer -= dt;
                if (phaseTimer <= 0) startWave(0);
            }
            case VANGUARD -> {
                while (!pendingSpawns.isEmpty() && waveClock >= pendingSpawns.peekFirst().delay) {
                    spawnEnemy(pendingSpawns.pollFirst());
                }
                waveClock += dt;
                if (pendingSpawns.isEmpty() && allEnemiesDefeated()) {
                    if (duelMode) {
                        phase = Phase.VICTORY_DELAY;
                        phaseTimer = 0.75;
                        player.setVictoryPose(true);
                        setBanner("VICTORY", "Duel won", 0.9, stage.getAccent().brighter());
                        break;
                    }
                    nextWave++;
                    if (nextWave < LevelFactory.WAVE_COUNT) {
                        phase = Phase.WAVE_CLEAR;
                        phaseTimer = 0.72;
                        heroSay(HERO_NEXT);
                        setBanner("CHALLENGER DEFEATED", "Prepare for the next duel", 0.72, stage.getAccent());
                    } else {
                        enemies.removeIf(e -> e.getHp() <= 0);
                        phase = Phase.BOSS_INTRO;
                        phaseTimer = BOSS_INTRO_TIME;
                        introCue = 0;
                        bossTelegraphPrev = false;
                        hitstopTimer = 0;
                        comboHits = 0;
                        comboTimer = 0;
                        comboPop = 0;
                        clearInputs();
                        if (boss != null) {
                            if (audio != null) audio.playBossIntroMusic(level.getTheme());
                            sfx(Sfx.BOSS_INTRO);
                            spawnBurst(boss.getX(), FLOOR_Y - 92, stage.getAccent(), 24);
                        }
                        if (player.isAlive()) {
                            player.addEchoCharge(20);
                        }
                    }
                }
            }
            case WAVE_CLEAR -> {
                phaseTimer -= dt;
                if (phaseTimer <= 0) startWave(nextWave);
            }
            case BOSS_INTRO -> {
                phaseTimer -= dt;
                if (phaseTimer <= 0 && boss != null) {
                    boss.beginCombat();
                    phase = Phase.BOSS;
                    waveClock = 0;
                    bossDeathCinematic = false;
                    if (audio != null) audio.playBossMusic(level.getTheme());
                    heroSay(HERO_FIGHT);
                    setBanner("FIGHT", boss.getBossName() + " · " + boss.getBossEpithet(), 0.9, new Color(255, 236, 210));
                } else if (boss != null) {
                    double introK = bossIntroProgress();
                    if (introCue == 0) {
                        introCue = 1;
                        sfx(Sfx.INTRO_WHOOSH);
                    }
                    if (introCue == 1 && introK >= 0.13) {
                        introCue = 2;
                        sfx(Sfx.INTRO_SLASH);
                    }
                    if (introCue == 2 && introK >= 0.25) {
                        introCue = 3;
                        sfx(Sfx.INTRO_SLAM);
                    }
                    if (introCue == 3 && introK >= 0.37) {
                        introCue = 4;
                        sfx(Sfx.VS_CLASH);
                    }
                }
            }
            case FINISHER -> { }
            case VICTORY_DELAY -> {
                if (bossDeathCinematic) {
                    bossDeathClock += dt;
                    if (!bossDeathImpactDone && bossDeathClock >= BOSS_IMPACT_TIME) {
                        bossDeathImpactDone = true;
                        triggerBossImpact();
                    }
                }
                phaseTimer -= dt;
                if (phaseTimer <= 0) endRun(true);
            }
            case DEFEAT_DELAY -> {
                phaseTimer -= dt;
                if (phaseTimer <= 0) endRun(false);
            }
            case BOSS, ENDED -> { }
        }
    }

    private void startWave(int wave) {
        enemies.removeIf(e -> e.getHp() <= 0);
        pendingSpawns.clear();
        waveClock = 0;
        for (LevelFactory.Spawn s : layout.spawnsForWave(wave)) {
            pendingSpawns.addLast(s);
        }
        phase = Phase.VANGUARD;
        setBanner("ROUND " + roman(wave + 1), "1v1 Shadow Duel", 0.90, stage.getAccent());
    }

    private void spawnEnemy(LevelFactory.Spawn s) {
        if (s == null) return;
        EnemyEntity e = new EnemyEntity(s.type, s.x, FLOOR_Y);
        enemies.add(e);
        spawnDust(s.x, 6);
    }

    private boolean allEnemiesDefeated() {
        for (EnemyEntity e : enemies) {
            if (!e.isActive()) continue;
            if (e.getHp() > 0) return false;
            if (!e.isDeathComplete()) return false;
        }
        return true;
    }

    private void beginBossDeath() {
        if (phase != Phase.BOSS && phase != Phase.FINISHER) return;
        phase = Phase.VICTORY_DELAY;
        phaseTimer = BOSS_DEATH_HOLD;
        bossDeathCinematic = true;
        bossDeathClock = 0;
        bossDeathImpactDone = false;
        hitstopTimer = Math.max(hitstopTimer, 0.16);
        shake = Math.max(shake, 11);
        combatZoom = 1.0;
        camFrameZoom = 1.0;
        if (audio != null) audio.playBossSuspense();
        sfx(bossLastWords().voice());
        enemies.clear();
        player.clearClipPreview();
        player.setVictoryPose(true);
        spawnBurst(boss.getX(), boss.getBodyCenterY(), stage.getAccent(), 36);
        spawnBurst(boss.getX(), boss.getBodyCenterY(), Color.WHITE, 18);
        hazards.clear();
        projectiles.removeIf(p -> !p.isFromPlayer());
        player.addScore(1500);
        comboTimer = 3.0;
        setBanner(boss.getBossName() + " FALLS", boss.getBossEpithet(), BOSS_DEATH_HOLD, stage.getAccent().brighter());
    }

    private void triggerBossImpact() {
        if (boss == null) return;
        double dirFall = boss.isFacingRight() ? -1.0 : 1.0;
        double fx = boss.getX() + dirFall * 86.0 * boss.getBodyScale();
        sfx(Sfx.BOSS_DEFEAT);
        shake = Math.max(shake, 13);
        spawnDust(boss.getX(), 22);
        spawnDust(CollisionSystem.clampX(fx), 16);
        spawnBurst(boss.getX() + dirFall * 30.0, FLOOR_Y - 22, stage.getAccent(), 20);
        spawnBurst(boss.getX() + dirFall * 40.0, FLOOR_Y - 14, new Color(214, 204, 192), 12);
    }

    private void startDefeat() {
        if (phase == Phase.DEFEAT_DELAY || phase == Phase.VICTORY_DELAY || phase == Phase.ENDED) return;
        phase = Phase.DEFEAT_DELAY;
        if (audio != null) audio.stopMusic();
        phaseTimer = DEFEAT_HOLD;
        shake = Math.max(shake, 10);
        comboHits = 0;
        comboTimer = 0;
        setBanner("YOU FELL", "The echo claims another soul", 1.4, new Color(255, 126, 112));
    }

    private void endRun(boolean victory) {
        if (notified) return;
        notified = true;
        runEnded = true;
        phase = Phase.ENDED;
        if (audio != null) audio.stopMusic();
        if (victory) {
            int timeBonus = (int) Math.max(0, 240 - elapsedSeconds) * 5;
            player.addScore(timeBonus);
            if (listener != null && level != null) {
                listener.onLevelVictory(level, player.getScore(), elapsedSeconds);
            }
        } else {
            if (listener != null && level != null) {
                listener.onPlayerDefeated(level, elapsedSeconds);
            }
        }
    }

    private void tickBanner(double dt) {
        if (bannerTimer > 0) bannerTimer = Math.max(0.0, bannerTimer - dt);
    }

    private void setBanner(String title, String sub, double seconds, Color color) {
        this.bannerTitle = title == null ? "" : title;
        this.bannerSub = sub == null ? "" : sub;
        this.bannerTotal = Math.max(0.1, seconds);
        this.bannerTimer = this.bannerTotal;
        this.bannerColor = color == null ? Color.WHITE : color;
    }

    private void registerComboHit() {
        comboHits++;
        comboTimer = 2.4;
        comboPop = 1.0;
        if (comboHits % 8 == 0) heroSay(comboHits % 16 == 0 ? HERO_AGAIN : HERO_KEEP_UP);
    }

    private void heroSay(Dialogue line) {
        if (heroLineCooldown > 0 || !player.isAlive()) return;
        heroLine = line;
        heroLineTimer = HERO_LINE_TIME;
        heroLineCooldown = 2.5;
        sfx(line.voice());
    }

    private Dialogue bossLastWords() {
        return BOSS_LAST_WORDS[boss.getPortraitIndex()];
    }

    private void addSpark(double x, double y, double angle, double size, int kind, Color color, double life) {
        if (sparks.size() >= 28) sparks.remove(0);
        sparks.add(new HitSpark(x, y, angle, size, kind, color, life));
    }

    private void sparkAt(double x, double y, double fromX, double fromY, double size, boolean heavy, Color color) {
        double ang = Math.atan2(y - fromY, x - fromX);
        addSpark(x, y, ang - 0.5, size, 0, color, heavy ? 0.24 : 0.17);
        addSpark(x, y, ang + 0.6, size * 0.8, 0, FighterArt.mix(color, Color.WHITE, 0.5), 0.15);
        if (heavy) addSpark(x, y, ang, size * 1.15, 1, FighterArt.mix(color, Color.WHITE, 0.35), 0.26);
    }

    private void updateSparks(double dt) {
        if (sparks.isEmpty()) return;
        Iterator<HitSpark> it = sparks.iterator();
        while (it.hasNext()) {
            HitSpark s = it.next();
            s.life -= dt;
            if (s.life <= 0) it.remove();
        }
    }

    private void sfx(Sfx s) {
        if (audio != null) audio.playSfx(s);
    }

    private void spawnBurst(double x, double y, Color color, int count) {
        int room = MAX_PARTICLES - particles.size();
        count = Math.min(count, Math.max(0, room));
        for (int i = 0; i < count; i++) {
            double a = rng.nextDouble() * Math.PI * 2.0;
            double sp = 70 + rng.nextDouble() * 310;
            double life = 0.22 + rng.nextDouble() * 0.3;
            particles.add(new Particle(x, y, Math.cos(a) * sp, Math.sin(a) * sp - 40,
                    life, 2.0 + rng.nextDouble() * 4.2, color));
        }
    }

    private void spawnDust(double x, int count) {
        int room = MAX_PARTICLES - particles.size();
        count = Math.min(count, Math.max(0, room));
        Color dust = new Color(210, 200, 190);
        for (int i = 0; i < count; i++) {
            double dir = rng.nextBoolean() ? 1.0 : -1.0;
            particles.add(new Particle(x + (rng.nextDouble() * 44 - 22), FLOOR_Y - 4 - rng.nextDouble() * 6,
                    dir * (30 + rng.nextDouble() * 90), -20 - rng.nextDouble() * 70,
                    0.25 + rng.nextDouble() * 0.25, 2.5 + rng.nextDouble() * 3.5, dust));
        }
    }

    private void addFloater(double x, double y, String text, Color color) {
        if (floaters.size() > 24) floaters.remove(0);
        floaters.add(new FloatingText(x, y, text, color));
    }

    private void updateParticles(double dt) {
        if (particles.isEmpty()) return;
        Iterator<Particle> it = particles.iterator();
        while (it.hasNext()) {
            if (!it.next().update(dt)) it.remove();
        }
    }

    private void updateFloaters(double dt) {
        if (floaters.isEmpty()) return;
        Iterator<FloatingText> it = floaters.iterator();
        while (it.hasNext()) {
            if (!it.next().update(dt)) it.remove();
        }
    }

    private static String roman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            default -> String.valueOf(n);
        };
    }

    /**
     * Draws the entire frame: world entities through the active camera, then HUD,
     * boss cinematics, finisher overlays and dialogue on top, before presenting the
     * off-screen buffer scaled to the target panel size.
     */
    public void render(Graphics2D g2, int panelW, int panelH) {
        if (g2 == null || panelW <= 0 || panelH <= 0) return;
        if (level == null || player == null || stage == null) {
            g2.setColor(new Color(9, 8, 12));
            g2.fillRect(0, 0, panelW, panelH);
            return;
        }
        BufferedImage buffer = frameBuffer();
        Graphics2D g = buffer.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
        g.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_SPEED);
        g.setRenderingHint(RenderingHints.KEY_COLOR_RENDERING, RenderingHints.VALUE_COLOR_RENDER_SPEED);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        g.setColor(new Color(6, 5, 8));
        g.fillRect(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);
        g.clipRect(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);

        if (phase == Phase.BOSS_INTRO && boss != null && !armoryOpen && introCoversScreen()) {
            g.setColor(new Color(6, 5, 8));
            g.fillRect(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);
            renderBossIntroOverlay(g);
            g.dispose();
            presentFrame(g2, buffer, panelW, panelH);
            return;
        }

        double shx = 0.0;
        double shy = 0.0;
        if (shake > 0.1 && settings.isScreenShake()) {
            shx = (rng.nextDouble() * 2.0 - 1.0) * shake;
            shy = (rng.nextDouble() * 2.0 - 1.0) * shake * 0.7;
        }
        double camShift = (camFocusX - LOGICAL_WIDTH * 0.5) * 0.12;
        double z = Math.max(1.0, combatZoom * camFrameZoom);
        double zx = camFocusX;
        double zy = FLOOR_Y - 96;
        boolean cinematic = isBossCinematic();
        if (cinematic) {
            double[] cam = cinematicCamera();
            z = cam[0];
            zx = cam[1];
            zy = cam[2];
            camShift = (zx - LOGICAL_WIDTH * 0.5) * 0.12;
        }

        g.translate(shx, shy);
        if (z > 1.001) {
            g.translate(zx, zy);
            g.scale(z, z);
            g.translate(-zx, -zy);
        }

        stage.renderBackdrop(g, camShift, worldTime);
        stage.renderMotes(g, worldTime);

        for (HazardZone h : hazards) {
            h.render(g);
        }

        if (boss != null && (phase == Phase.BOSS_INTRO || phase == Phase.BOSS || phase == Phase.FINISHER
                || phase == Phase.VICTORY_DELAY)) {
            boss.render(g);
        }
        for (EnemyEntity e : enemies) {
            e.render(g);
        }
        player.render(g);
        for (Projectile p : projectiles) {
            p.render(g);
        }
        for (Particle p : particles) {
            p.render(g);
        }
        for (FloatingText f : floaters) {
            f.render(g);
        }
        renderSparks(g);

        stage.renderForeground(g, camShift, worldTime);
        stage.applyVignette(buffer);
        if (!armoryOpen && (phase == Phase.VANGUARD || phase == Phase.WAVE_CLEAR || phase == Phase.BOSS)) {
            renderHeroDialogue(g);
        }

        if (phaseFxClock > 0.0) renderPhaseShiftFx(g);
        if (cinematic) renderFinisherMarks(g);

        if (z > 1.001) {
            g.translate(zx, zy);
            g.scale(1.0 / z, 1.0 / z);
            g.translate(-zx, -zy);
        }
        g.translate(-shx, -shy);

        if (cinematic && !armoryOpen) {
            if (phase == Phase.FINISHER) renderFinisherOverlay(g);
            else renderBossCinematicOverlay(g);
        } else if (phase == Phase.BOSS_INTRO && boss != null && !armoryOpen) {
            renderBossIntroOverlay(g);
        } else {
            renderHud(g);
            renderArmoryOverlay(g);
            renderBanner(g);
            renderScreenFx(g);
        }
        g.dispose();
        presentFrame(g2, buffer, panelW, panelH);
    }

    private BufferedImage frameBuffer() {
        if (frameBuffer == null) {
            frameBuffer = new BufferedImage(LOGICAL_WIDTH, LOGICAL_HEIGHT, BufferedImage.TYPE_INT_RGB);
        }
        return frameBuffer;
    }

    private void presentFrame(Graphics2D target, BufferedImage buffer, int panelW, int panelH) {
        double scale = Math.min(panelW / (double) LOGICAL_WIDTH, panelH / (double) LOGICAL_HEIGHT);
        int dw = (int) Math.round(LOGICAL_WIDTH * scale);
        int dh = (int) Math.round(LOGICAL_HEIGHT * scale);
        int dx = (panelW - dw) / 2;
        int dy = (panelH - dh) / 2;
        if (dx > 0 || dy > 0) {
            target.setColor(new Color(6, 5, 8));
            if (dy > 0) {
                target.fillRect(0, 0, panelW, dy);
                target.fillRect(0, dy + dh, panelW, panelH - dy - dh);
            }
            if (dx > 0) {
                target.fillRect(0, dy, dx, dh);
                target.fillRect(dx + dw, dy, panelW - dx - dw, dh);
            }
        }
        Object oldAA = target.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        Object oldInterp = target.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        target.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        target.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        target.drawImage(buffer, dx, dy, dw, dh, null);
        if (oldAA != null) target.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAA);
        if (oldInterp != null) target.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldInterp);
    }

    private void renderHeroDialogue(Graphics2D g) {
        if (heroLineTimer <= 0) return;
        double enter = FighterArt.easeOut(FighterArt.clamp01((HERO_LINE_TIME - heroLineTimer) / 0.12));
        double opacity = enter * FighterArt.clamp01(heroLineTimer / 0.25);
        double x = Math.max(130, Math.min(LOGICAL_WIDTH - 130, player.getX()));
        double y = Math.max(118, player.getY() - 209 + 10 * (1 - enter));
        g.setFont(FONT_VERSUS_SUB);
        drawDialogue(g, heroLine.text(), x, y, opacity, stage.getAccent());
    }

    private void drawDialogue(Graphics2D g, String text, double x, double y, double opacity, Color accent) {
        double width = g.getFontMetrics().stringWidth(text) + 42;
        RoundRectangle2D plaque = new RoundRectangle2D.Double(x - width * 0.5, y - 22, width, 42, 14, 14);
        g.setColor(new Color(8, 6, 13, (int) (223 * opacity)));
        g.fill(plaque);
        g.setStroke(STROKE_THIN);
        g.setColor(FighterArt.alpha(accent, (int) (218 * opacity)));
        g.draw(plaque);
        g.setColor(new Color(255, 248, 236, (int) (255 * opacity)));
        drawCentered(g, text, x, y + 5);
    }

    private boolean isBossCinematic() {
        return boss != null && bossDeathCinematic && (phase == Phase.FINISHER || phase == Phase.VICTORY_DELAY);
    }

    private double[] cinematicCamera() {
        if (phase == Phase.FINISHER) return finisherCamera();
        return deathCamera();
    }

    private double[] finisherCamera() {
        double t = finisherClock;
        double bs = boss.getBodyScale();
        double push = FighterArt.easeOut(FighterArt.clamp01(t / 0.22));
        double dash = FighterArt.smooth(FighterArt.clamp01((t - FINISHER_WINDUP) / 0.34));
        double zoom = 1.10 + 0.95 * push + 0.16 * FighterArt.smooth(FighterArt.clamp01((t - 0.24) / 0.60));
        zoom = Math.max(1.0, zoom);
        double halfW = LOGICAL_WIDTH * 0.5 / zoom;
        double fx = finisherBossX + finisherDir * (-34.0 + 78.0 * dash) * (bs / 1.3);
        fx = Math.max(halfW, Math.min(LOGICAL_WIDTH - halfW, fx));
        double halfH = LOGICAL_HEIGHT * 0.5 / zoom;
        double fy = FLOOR_Y - (150.0 - 26.0 * dash) * (bs / 1.3);
        fy = Math.max(halfH, Math.min(LOGICAL_HEIGHT - halfH, fy));
        return new double[]{zoom, fx, fy};
    }

    private double[] deathCamera() {
        double t = bossDeathClock;
        double bs = boss.getBodyScale();
        double fallDir = boss.isFacingRight() ? -1.0 : 1.0;
        double settle = FighterArt.smooth(FighterArt.clamp01((t - 0.30) / 1.00));
        double pushIn = FighterArt.smooth(FighterArt.clamp01(t / 0.30));
        double pullOutStart = BOSS_DEATH_HOLD - 0.85;
        double pullOut = FighterArt.smooth(FighterArt.clamp01((t - pullOutStart) / 0.80));
        double holdZoom = 1.90 + 0.40 * FighterArt.smooth(FighterArt.clamp01(t / 1.15))
                + 0.10 * FighterArt.clamp01((t - 1.30) / 1.25);
        double zoom = FighterArt.lerp(2.10, holdZoom, pushIn);
        zoom = FighterArt.lerp(zoom, 1.0, pullOut);
        zoom = Math.max(1.0, zoom);
        double halfW = LOGICAL_WIDTH * 0.5 / zoom;
        double fx = boss.getX() + fallDir * 82.0 * settle * (bs / 1.3);
        fx = Math.max(halfW, Math.min(LOGICAL_WIDTH - halfW, fx));
        double halfH = LOGICAL_HEIGHT * 0.5 / zoom;
        double fy = FLOOR_Y - (126.0 - 34.0 * settle) * (bs / 1.3);
        fy = Math.max(halfH, Math.min(LOGICAL_HEIGHT - halfH, fy));
        return new double[]{zoom, fx, fy};
    }

    private void drawCinematicBars(Graphics2D g, double barH) {
        if (barH <= 0.5) return;
        int h = (int) Math.ceil(barH);
        g.setColor(new Color(4, 3, 6, 248));
        g.fillRect(0, 0, LOGICAL_WIDTH, h);
        g.fillRect(0, LOGICAL_HEIGHT - h, LOGICAL_WIDTH, h);
        Color ac = stage.getAccent();
        g.setColor(new Color(ac.getRed(), ac.getGreen(), ac.getBlue(), 70));
        g.fillRect(0, h - 1, LOGICAL_WIDTH, 1);
        g.fillRect(0, LOGICAL_HEIGHT - h, LOGICAL_WIDTH, 1);
    }

    private void renderFinisherOverlay(Graphics2D g) {
        double t = finisherClock;
        drawCinematicBars(g, 60.0 * FighterArt.easeOut(FighterArt.clamp01(t / 0.10)));

        if (finisherBandTop == null) buildFinisherBands();
        g.drawImage(finisherBandTop, 0, 0, null);
        g.drawImage(finisherBandBottom, 0, LOGICAL_HEIGHT - 120, null);

        double dashEnv = FighterArt.clamp01((t - 0.18) / 0.08) * (1.0 - FighterArt.clamp01((t - 0.46) / 0.20));
        if (dashEnv > 0.01) {
            double cx = LOGICAL_WIDTH * 0.5;
            double cy = 350.0;
            for (int i = 0; i < 26; i++) {
                double a = rng.nextDouble() * Math.PI * 2.0;
                double r0 = 220 + rng.nextDouble() * 160;
                double r1 = r0 + 150 + rng.nextDouble() * 320;
                double off = (rng.nextDouble() - 0.5) * 60;
                int alpha = (int) (95 * dashEnv * (0.5 + rng.nextDouble() * 0.5));
                g.setColor(new Color(255, 250, 242, alpha));
                g.setStroke(new BasicStroke((float) (1.2 + rng.nextDouble() * 1.8), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                double ox = Math.cos(a + Math.PI * 0.5) * off;
                double oy = Math.sin(a + Math.PI * 0.5) * off;
                g.draw(new Line2D.Double(cx + Math.cos(a) * r0 + ox, cy + Math.sin(a) * r0 + oy,
                        cx + Math.cos(a) * r1 + ox, cy + Math.sin(a) * r1 + oy));
            }
        }

        for (int i = 0; i < FINISHER_CUTS.length; i++) {
            double tau = t - (FINISHER_WINDUP + FINISHER_CUTS[i][6]);
            if (tau >= 0 && tau < 0.18) {
                double f = 1.0 - tau / 0.18;
                g.setColor(new Color(255, 250, 240, (int) (80 * f * f)));
                g.fillRect(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);
                int streakA = (int) (175 * f * f);
                g.setColor(new Color(255, 255, 255, streakA));
                double lineY = 350 + (i - 1) * 26;
                g.fill(new Rectangle2D.Double(0, lineY - 1.0, LOGICAL_WIDTH, 2.0 + 2.0 * f));
                g.setColor(new Color(255, 255, 255, (int) (streakA * 0.6)));
                g.fill(new Rectangle2D.Double(0, lineY + 8, LOGICAL_WIDTH, 1.0));
            }
        }

        boolean finalCut = finisherCuts == FINISHER_CUTS.length;
        double cueAge = finalCut ? t - FINISHER_WINDUP - FINISHER_CUTS[FINISHER_CUTS.length - 1][6] : t;
        double pop = 1 - FighterArt.easeOut(FighterArt.clamp01(cueAge / 0.15));
        double opacity = finalCut ? 1 - FighterArt.clamp01((t - 0.87) / 0.18)
                : 0.55 + 0.45 * FighterArt.clamp01(t / 0.10);
        TextSprite shout = finisherShoutSprite(finalCut);
        Graphics2D lettering = (Graphics2D) g.create();
        lettering.translate(LOGICAL_WIDTH * 0.5, finalCut ? 222 : 193);
        double scale = finalCut ? 1 + 0.38 * pop : 1 - 0.12 * pop;
        lettering.scale(scale, scale);
        if (Math.abs(scale - 1.0) > 0.004) {
            lettering.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        }
        lettering.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                (float) Math.max(0.0, Math.min(1.0, opacity))));
        lettering.drawImage(shout.image, -shout.image.getWidth() / 2, -shout.baseline, null);
        lettering.dispose();

        double tagK = FighterArt.clamp01((t - 0.50) / 0.28);
        double ramp = FighterArt.clamp01((t - (FINISHER_TIME - 0.12)) / 0.12);
        if (tagK > 0.01 && ramp < 0.99) {
            double ta = tagK * (1.0 - ramp);
            g.setFont(FONT_VERSUS_TAG);
            g.setColor(new Color(255, 246, 236, (int) (235 * ta)));
            double tw = spacedWidth(g, "FINAL CUT", 6.0);
            drawSpaced(g, "FINAL CUT", (LOGICAL_WIDTH - tw) * 0.5, LOGICAL_HEIGHT - 23, 6.0);
        }
        if (ramp > 0.0) {
            g.setColor(new Color(255, 250, 242, (int) (225 * ramp * ramp)));
            g.fillRect(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);
        }
    }

    private void renderFinisherMarks(Graphics2D g) {
        if (boss == null || finisherBossScale <= 0) return;
        double bs = finisherBossScale;
        boolean death = phase != Phase.FINISHER;
        Color accent = finisherColor();
        for (int i = 0; i < FINISHER_CUTS.length; i++) {
            double[] c = FINISHER_CUTS[i];
            double start = FINISHER_WINDUP + c[6];
            double age;
            if (!death) {
                if (finisherCuts <= i || finisherClock < start) continue;
                age = finisherClock - start;
            } else {
                age = Math.max(0.0, FINISHER_TIME - start) + bossDeathClock;
            }
            double fade = 1.0 - FighterArt.clamp01((age - 0.45) / 0.85);
            double a = FighterArt.clamp01(age / 0.05) * fade;
            if (a <= 0.01) continue;
            double ext = FighterArt.easeOut(FighterArt.clamp01(age / 0.09));
            double cx = finisherBossX + c[0] * bs;
            double cy = FLOOR_Y + c[1] * bs;
            double radius = c[4] * bs * (0.94 + 0.06 * ext);
            double thick = c[5] * bs;
            Color col = i == 2 ? FighterArt.mix(Color.WHITE, accent, 0.35) : accent;
            FighterArt.drawSlash(g, cx, cy, radius, c[2], c[3], ext, a * 0.9, col, thick * 1.35);
            FighterArt.drawSlash(g, cx, cy, radius * 0.95, c[2], c[3], ext, a * 0.95, Color.WHITE, thick * 0.55);
        }
    }

    private void renderSparks(Graphics2D g) {
        for (int i = 0; i < sparks.size(); i++) {
            HitSpark s = sparks.get(i);
            double k = 1.0 - s.life / s.maxLife;
            if (s.kind == 0) {
                double grow = 0.55 + 0.55 * FighterArt.easeOut(k);
                double alpha = Math.min(1.0, 0.35 + k * 1.3) * (1.0 - k);
                FighterArt.drawSlash(g, s.x, s.y, s.size * grow, s.angle, 1.9,
                        0.4 + 0.6 * FighterArt.easeOut(k), alpha, s.color, 10.0 + s.size * 0.14);
            } else {
                double r = s.size * (0.35 + 0.9 * FighterArt.easeOut(k));
                int alpha = (int) (200 * (1.0 - k));
                if (alpha <= 3) continue;
                g.setColor(new Color(s.color.getRed(), s.color.getGreen(), s.color.getBlue(), alpha));
                g.setStroke(new BasicStroke((float) Math.max(1.0, 3.4 - k * 2.2)));
                g.draw(new Ellipse2D.Double(s.x - r, s.y - r * 0.72, r * 2.0, r * 1.44));
                g.setColor(new Color(255, 255, 255, Math.min(200, alpha)));
                g.setStroke(new BasicStroke((float) Math.max(0.8, 1.6 - k * 0.9)));
                double r2 = r * 0.72;
                g.draw(new Ellipse2D.Double(s.x - r2, s.y - r2 * 0.72, r2 * 2.0, r2 * 1.44));
            }
        }
    }

    private void renderPhaseShiftFx(Graphics2D g) {
        if (boss == null) return;
        double p = 1.0 - FighterArt.clamp01(phaseFxClock / PHASE_FX_TIME);
        double e = FighterArt.easeOut(p);
        double sc = boss.getBodyScale() / 1.3;
        Color ac = stage.getAccent();
        double x = phaseFxX;
        double y = phaseFxY;
        for (int i = 0; i < 3; i++) {
            double k = FighterArt.clamp01(p * 1.25 - i * 0.16);
            if (k <= 0.0) continue;
            double ek = FighterArt.easeOut(k);
            double rx = (46 + 330 * ek) * (1.0 - i * 0.16) * sc;
            double ry = rx * 1.18;
            g.setColor(FighterArt.alpha(ac, (int) (190 * (1.0 - k) * (1.0 - i * 0.2))));
            g.setStroke(new BasicStroke((float) (5.0 - i * 1.2)));
            g.draw(new Ellipse2D.Double(x - rx, y - ry, rx * 2.0, ry * 2.0));
        }
        double gk = FighterArt.easeOut(FighterArt.clamp01(p * 1.15));
        double grx = (70 + 460 * gk) * sc;
        g.setColor(FighterArt.alpha(ac, (int) (170 * (1.0 - p))));
        g.setStroke(new BasicStroke(3.2f));
        g.draw(new Ellipse2D.Double(x - grx, FLOOR_Y - 14 - grx * 0.10, grx * 2.0, grx * 0.20 + 8));
        g.setColor(new Color(255, 255, 255, (int) (120 * (1.0 - p))));
        g.setStroke(new BasicStroke(1.6f));
        g.draw(new Ellipse2D.Double(x - grx * 0.8, FLOOR_Y - 14 - grx * 0.08, grx * 1.6, grx * 0.16 + 6));
        if (p < 0.75) {
            double ra = 1.0 - p / 0.75;
            g.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4.0 + p * 0.8;
                double in = 30 + 110 * e;
                double out = 80 + 260 * e;
                g.setColor(new Color(255, 250, 240, (int) (170 * ra)));
                g.draw(new Line2D.Double(x + Math.cos(a) * in, y + Math.sin(a) * in * 1.1,
                        x + Math.cos(a) * out, y + Math.sin(a) * out * 1.1));
            }
        }
        FighterArt.drawGlint(g, x, y, 86 * (1.0 - p * 0.55), 1.0 - p * 0.9, ac.brighter());
    }

    private void renderBossCinematicOverlay(Graphics2D g) {
        double t = bossDeathClock;
        double barOut = FighterArt.smooth(FighterArt.clamp01((t - (BOSS_DEATH_HOLD - 0.72)) / 0.66));
        drawCinematicBars(g, 60.0 * (1.0 - barOut));

        double flash = Math.max(0.0, 1.0 - t / 0.22);
        if (flash > 0.01) {
            g.setColor(new Color(255, 246, 232, (int) (150 * flash * flash)));
            g.fillRect(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);
        }

        double quoteOpacity = FighterArt.clamp01(t / 0.14) * (1 - FighterArt.clamp01((t - 1.63) / 0.22));
        if (quoteOpacity > 0) {
            g.setFont(FONT_VERSUS_SUB);
            drawDialogue(g, bossLastWords().text(), LOGICAL_WIDTH * 0.5, 600, quoteOpacity, stage.getAccent());
        }

        double capIn = FighterArt.smooth(FighterArt.clamp01((t - 1.85) / 0.28));
        double capOut = 1.0 - FighterArt.smooth(FighterArt.clamp01((t - (BOSS_DEATH_HOLD - 0.80)) / 0.45));
        double cap = capIn * capOut;
        if (cap > 0.01) {
            Color ac = stage.getAccent().brighter();
            double slide = (1.0 - FighterArt.easeOut(capIn)) * 16.0;
            double cx = LOGICAL_WIDTH * 0.5;
            double cy = 596 + slide;
            String name = boss.getBossName();
            String sub = boss.getBossEpithet() + " FALLS";

            g.setFont(FONT_CINEMATIC);
            int tw = g.getFontMetrics().stringWidth(name);
            double lineW = Math.min(420, Math.max(200, tw + 120));
            g.setColor(new Color(5, 4, 8, (int) (150 * cap)));
            g.fill(new RoundRectangle2D.Double(cx - lineW * 0.5, cy - 40, lineW, 98, 12, 12));
            g.setColor(new Color(0, 0, 0, (int) (180 * cap)));
            drawCentered(g, name, cx + 2, cy + 2);
            g.setColor(new Color(255, 248, 238, (int) (250 * cap)));
            drawCentered(g, name, cx, cy);

            g.setColor(new Color(ac.getRed(), ac.getGreen(), ac.getBlue(), (int) (215 * cap)));
            g.fill(new RoundRectangle2D.Double(cx - lineW * 0.42, cy + 12, lineW * 0.84, 2, 1, 1));

            g.setFont(FONT_BANNER_SUB);
            g.setColor(new Color(ac.getRed(), ac.getGreen(), ac.getBlue(), (int) (245 * cap)));
            drawCentered(g, sub, cx, cy + 38);
        }
    }

    private double bossIntroProgress() {
        return FighterArt.clamp01(1.0 - Math.max(0.0, phaseTimer) / BOSS_INTRO_TIME);
    }

    private boolean introCoversScreen() {
        double k = bossIntroProgress();
        return k > 0.101 && k < 0.899;
    }

    private static BufferedImage createPanelImage(int w, int h) {
        if (!GraphicsEnvironment.isHeadless()) {
            try {
                GraphicsConfiguration gc = GraphicsEnvironment.getLocalGraphicsEnvironment()
                        .getDefaultScreenDevice().getDefaultConfiguration();
                return gc.createCompatibleImage(w, h, Transparency.OPAQUE);
            } catch (Exception ignored) { }
        }
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
    }

    private static BufferedImage buildVillainPanel(int portraitIndex, Color accent) {
        int w = LOGICAL_WIDTH;
        int h = LOGICAL_HEIGHT / 2;
        BufferedImage img = createPanelImage(w, h);
        Graphics2D pg = img.createGraphics();
        pg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        pg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        pg.setPaint(new GradientPaint(0, 0, new Color(28, 19, 25), w, h,
                FighterArt.mix(accent.darker().darker(), new Color(10, 8, 12), 0.42)));
        pg.fillRect(0, 0, w, h);
        pg.setColor(new Color(255, 255, 255, 7));
        pg.setStroke(new BasicStroke(2.0f));
        for (int i = -h; i < w; i += 56) {
            pg.drawLine(i, h, i + h, 0);
        }
        pg.setColor(FighterArt.alpha(accent, 52));
        pg.fill(new Ellipse2D.Double(700, 20, 520, 360));
        pg.setColor(FighterArt.alpha(accent, 40));
        pg.fill(new Ellipse2D.Double(800, 60, 320, 300));
        BufferedImage portrait = ArenaStage.villainPortrait(portraitIndex);
        if (portrait != null) {
            double cropH = portrait.getHeight() * 0.82;
            double ih = h - 8.0;
            double iw = ih * (portrait.getWidth() / cropH);
            double ix = 952.0 - iw * 0.5;
            double iy = 4.0;
            Shape frame = new RoundRectangle2D.Double(ix, iy, iw, ih, 22, 22);
            Shape prevClip = pg.getClip();
            pg.setClip(frame);
            pg.drawImage(portrait, (int) Math.round(ix), (int) Math.round(iy),
                    (int) Math.round(ix + iw), (int) Math.round(iy + ih),
                    0, 0, portrait.getWidth(), (int) Math.round(cropH), null);
            pg.setClip(prevClip);
            pg.setColor(FighterArt.alpha(accent, 150));
            pg.setStroke(new BasicStroke(2.2f));
            pg.draw(frame);
        }
        pg.setPaint(new GradientPaint(0, h - 110, new Color(6, 5, 9, 0), 0, h, new Color(6, 5, 9, 215)));
        pg.fillRect(0, h - 110, w, 110);
        pg.setPaint(new GradientPaint(0, 0, new Color(6, 5, 9, 252), 780, 0, new Color(6, 5, 9, 36)));
        pg.fillRect(0, 0, 780, h);
        pg.dispose();
        return img;
    }

    private void warmLevelAssets() {
        buildFinisherBands();
        Color accent = stage.getAccent();
        finisherShoutSprite(false);
        finisherShoutSprite(true);
        if (boss != null) {
            int pi = boss.getPortraitIndex();
            INTRO_PANEL_CACHE.computeIfAbsent("V|" + pi + "|" + accent.getRGB(), key -> buildVillainPanel(pi, accent));
            hudPortraitSprite("B|" + pi, ArenaStage.villainPortrait(pi), 58, 58);
        }
        if (layout != null) {
            INTRO_PANEL_CACHE.computeIfAbsent("H|" + layout.getLevelId() + "|" + accent.getRGB(), key -> buildHeroPanel(accent));
            String lk = AssetLoader.levelKey(layout.getLevelId());
            hudPortraitSprite("H|" + lk, AssetLoader.get("portrait_" + lk + ".png"), 58, 58);
        }
    }

    private static void buildFinisherBands() {
        if (finisherBandTop != null) return;
        finisherBandTop = new BufferedImage(LOGICAL_WIDTH, 120, BufferedImage.TYPE_INT_ARGB);
        Graphics2D tg = finisherBandTop.createGraphics();
        tg.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 120), 0, 120, new Color(0, 0, 0, 0)));
        tg.fillRect(0, 0, LOGICAL_WIDTH, 120);
        tg.dispose();
        finisherBandBottom = new BufferedImage(LOGICAL_WIDTH, 120, BufferedImage.TYPE_INT_ARGB);
        Graphics2D bg = finisherBandBottom.createGraphics();
        bg.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 0), 0, 120, new Color(0, 0, 0, 120)));
        bg.fillRect(0, 0, LOGICAL_WIDTH, 120);
        bg.dispose();
    }

    private TextSprite finisherShoutSprite(boolean finalCut) {
        return finisherShoutSprite(finalCut, finisherColor());
    }

    private static TextSprite finisherShoutSprite(boolean finalCut, Color accent) {
        String key = (finalCut ? "F|" : "A|") + accent.getRGB();
        TextSprite cached = FINISHER_TEXT_CACHE.get(key);
        if (cached != null) return cached;
        String text = finalCut ? "BAAMMMMM!" : "ANDDDDDDD…";
        Font font = finalCut ? FONT_FINISHER_HIT : FONT_VERSUS_NAME;
        BufferedImage probeImg = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D probe = probeImg.createGraphics();
        probe.setFont(font);
        FontMetrics fm = probe.getFontMetrics();
        int tw = fm.stringWidth(text);
        int padX = 48;
        int padTop = 24;
        int baseline = padTop + fm.getAscent();
        int w = tw + padX * 2;
        int h = baseline + fm.getDescent() + padTop + 8;
        probe.dispose();
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pg = img.createGraphics();
        pg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        pg.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        pg.setFont(font);
        float tx = w * 0.5f - tw * 0.5f;
        pg.setColor(new Color(8, 5, 12, 245));
        pg.drawString(text, tx, baseline + 6);
        pg.setColor(FighterArt.alpha(FighterArt.mix(Color.WHITE, accent, finalCut ? 0.22 : 0.08), 255));
        pg.drawString(text, tx, baseline);
        pg.dispose();
        TextSprite sprite = new TextSprite(img, baseline);
        FINISHER_TEXT_CACHE.put(key, sprite);
        return sprite;
    }

    private static BufferedImage hudPortraitSprite(String key, BufferedImage src, int w, int h) {
        if (src == null) return null;
        BufferedImage cached = HUD_PORTRAIT_CACHE.get(key);
        if (cached != null) return cached;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pg = img.createGraphics();
        pg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        pg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        pg.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        pg.setClip(new RoundRectangle2D.Double(0, 0, w, h, 8, 8));
        pg.drawImage(src, 0, 0, w, h, null);
        pg.dispose();
        HUD_PORTRAIT_CACHE.put(key, img);
        return img;
    }

    private static BufferedImage buildHeroPanel(Color accent) {
        int w = LOGICAL_WIDTH;
        int h = LOGICAL_HEIGHT / 2;
        BufferedImage img = createPanelImage(w, h);
        Graphics2D pg = img.createGraphics();
        pg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        pg.setPaint(new GradientPaint(0, 0, FighterArt.mix(accent.darker().darker(), new Color(10, 8, 12), 0.55),
                w, h, new Color(14, 12, 18)));
        pg.fillRect(0, 0, w, h);
        pg.setColor(new Color(255, 255, 255, 6));
        pg.setStroke(new BasicStroke(2.0f));
        for (int i = -h; i < w; i += 56) {
            pg.drawLine(i, 0, i + h, h);
        }
        pg.setColor(FighterArt.alpha(accent, 34));
        pg.fill(new Ellipse2D.Double(110, 14, 440, 360));
        pg.setColor(FighterArt.alpha(accent, 50));
        pg.fill(new Ellipse2D.Double(200, 64, 260, 300));
        pg.setPaint(new GradientPaint(0, 0, new Color(6, 5, 9, 0), 0, 62, new Color(6, 5, 9, 130)));
        pg.fillRect(0, 0, w, 62);
        pg.setPaint(new GradientPaint(720, 0, new Color(6, 5, 9, 0), w, 0, new Color(6, 5, 9, 238)));
        pg.fillRect(720, 0, w - 720, h);
        pg.dispose();
        return img;
    }

    private void renderBossIntroOverlay(Graphics2D g) {
        if (phase != Phase.BOSS_INTRO || boss == null || player == null) return;
        double k = bossIntroProgress();
        double inK = FighterArt.easeOut(FighterArt.clamp01(k / 0.10));
        double outK = FighterArt.smooth(FighterArt.clamp01((k - 0.90) / 0.10));
        float halfH = LOGICAL_HEIGHT * 0.5f;
        Color accent = stage.getAccent();

        if (inK < 1.0) {
            g.setColor(new Color(6, 5, 8, (int) (210 * (1.0 - inK))));
            g.fillRect(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);
        }
        if (inK <= 0.001) return;

        Shape oldClip = g.getClip();
        g.setClip(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);
        AffineTransform baseT = g.getTransform();

        double slide = 380.0;
        double topOff = -(1.0 - inK) * slide - outK * slide;
        double botOff = (1.0 - inK) * slide + outK * slide;

        BufferedImage villainPanel = INTRO_PANEL_CACHE.computeIfAbsent(
                "V|" + boss.getPortraitIndex() + "|" + accent.getRGB(), key -> buildVillainPanel(boss.getPortraitIndex(), accent));
        BufferedImage heroPanel = INTRO_PANEL_CACHE.computeIfAbsent(
                "H|" + layout.getLevelId() + "|" + accent.getRGB(), key -> buildHeroPanel(accent));

        g.translate(0, topOff);
        g.drawImage(villainPanel, 0, 0, null);

        double tagIn = FighterArt.clamp01((k - 0.02) / 0.12);
        if (tagIn > 0.01) {
            g.setFont(FONT_VERSUS_TAG);
            g.setColor(FighterArt.alpha(accent, (int) (255 * tagIn)));
            g.fillRect(66, 74, 26, 3);
            g.setColor(new Color(240, 232, 226, (int) (232 * tagIn)));
            drawSpaced(g, "SEAL GUARDIAN  ·  BOSS", 100, 80, 2.2);
        }

        String fullName = boss.getBossName() == null ? "" : boss.getBossName();
        int comma = fullName.indexOf(',');
        String primary = (comma > 0 ? fullName.substring(0, comma) : fullName).trim().toUpperCase(Locale.ROOT);
        String epithet = boss.getBossEpithet() == null ? "" : boss.getBossEpithet().toUpperCase(Locale.ROOT);

        double nameIn = FighterArt.clamp01((k - 0.04) / 0.15);
        if (nameIn > 0.001) {
            double ne = FighterArt.easeOut(nameIn);
            double scaleN = 1.42 - 0.42 * ne;
            AffineTransform sv = g.getTransform();
            g.translate(64, 200);
            g.scale(scaleN, scaleN);
            g.setFont(FONT_VERSUS_NAME);
            g.setColor(new Color(0, 0, 0, (int) (150 + 60 * ne)));
            g.drawString(primary, 3, 4);
            g.setColor(new Color(252, 245, 238, (int) (255 * Math.min(1.0, 0.25 + 0.75 * ne))));
            g.drawString(primary, 0, 0);
            g.setTransform(sv);
        }
        double ulK = FighterArt.easeOut(FighterArt.clamp01((k - 0.09) / 0.20));
        if (ulK > 0.01) {
            g.setColor(accent);
            g.fill(new RoundRectangle2D.Double(64, 218, 470 * ulK, 4, 2, 2));
            g.setColor(new Color(255, 255, 255, 150));
            g.fill(new RoundRectangle2D.Double(64, 218, 170 * ulK, 2, 1, 1));
        }
        double subIn = FighterArt.clamp01((k - 0.10) / 0.18);
        if (subIn > 0.01) {
            g.setFont(FONT_VERSUS_SUB);
            g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), (int) (248 * subIn)));
            drawSpaced(g, epithet, 66, 252, 3.5);
        }
        g.setTransform(baseT);

        g.translate(0, botOff + halfH);
        g.drawImage(heroPanel, 0, 0, null);

        double heroIn = FighterArt.easeOut(FighterArt.clamp01((k - 0.02) / 0.20));
        double heroX = 338.0 - 140.0 * (1.0 - heroIn);
        double heroFeet = halfH + 26.0;

        double swing = FighterArt.easeOut(FighterArt.clamp01((k - 0.12) / 0.32));
        double poseT = 0.10 + 0.56 * swing;
        introHeroAnim.setWeaponFamily(player.getWeaponStyle() != null ? player.getWeaponStyle().getAnimFamily() : 0);
        introHeroAnim.setClip(ProtagonistAnimator.Clip.WEAPON_ATTACK, 3, 0.01);
        introHeroAnim.setNormalizedTime(poseT, 3);
        ProtagonistRig.Pose pose = introHeroAnim.evaluate();
        AffineTransform sv = g.getTransform();
        g.translate(heroX, heroFeet);
        g.scale(1.72, 1.72);
        ProtagonistRig.render(g, player.getLevelEvolutionId(), player.getWeaponStyle(), player.getEquipmentLoadout(),
                pose, worldTime * 1.4 + k * 5.0, 0.0, true, true);
        g.setTransform(sv);
        double slashK = FighterArt.clamp01((k - 0.15) / 0.28);
        if (slashK > 0.01 && slashK < 0.999) {
            double ext = FighterArt.easeOut(slashK);
            double sa = 0.9 * (1.0 - slashK * 0.7);
            Color trail = player.getWeaponStyle() != null ? player.getWeaponStyle().getTrailAccent() : accent;
            double cy = heroFeet - 186.0;
            FighterArt.drawSlash(g, heroX + 44, cy, 150, -0.55, 2.3, ext, sa, trail, 18);
            FighterArt.drawSlash(g, heroX + 44, cy, 138, -0.55, 2.0, ext * 0.92, sa * 0.85, Color.WHITE, 8);
        }

        double textIn = FighterArt.clamp01((k - 0.09) / 0.18);
        if (textIn > 0.01) {
            String heroTitle = "SHADOW WARRIOR";
            double slideT = (1.0 - FighterArt.easeOut(textIn)) * 52.0;
            g.setFont(FONT_VERSUS_HERO);
            int hw = g.getFontMetrics().stringWidth(heroTitle);
            float hx = (float) (LOGICAL_WIDTH - 72 - hw + slideT);
            g.setColor(new Color(0, 0, 0, (int) (150 * textIn)));
            g.drawString(heroTitle, hx + 2, 176);
            g.setColor(new Color(250, 244, 238, (int) (252 * textIn)));
            g.drawString(heroTitle, hx, 174);
            double hul = FighterArt.easeOut(FighterArt.clamp01((k - 0.14) / 0.20));
            g.setColor(FighterArt.alpha(accent, (int) (232 * textIn)));
            g.fill(new RoundRectangle2D.Double(LOGICAL_WIDTH - 72 - 380 * hul, 190, 380 * hul, 3, 2, 2));
            g.setFont(FONT_VERSUS_SUB);
            g.setColor(new Color(232, 224, 218, (int) (240 * textIn)));
            String weaponName = player.getWeaponStyle() != null
                    ? player.getWeaponStyle().getDisplayName().toUpperCase(Locale.ROOT) : "SHADOW BLADES";
            String sub = "REALM " + level.getRomanNumeral() + "  ·  " + weaponName;
            double sw = spacedWidth(g, sub, 2.4);
            drawSpaced(g, sub, LOGICAL_WIDTH - 72 - sw + slideT, 218, 2.4);
        }
        g.setTransform(baseT);

        double divK = FighterArt.easeOut(FighterArt.clamp01((k - 0.06) / 0.14));
        if (divK > 0.01 && inK > 0.5) {
            double dw = LOGICAL_WIDTH * divK;
            g.setColor(FighterArt.alpha(accent, 38));
            g.fill(new Rectangle2D.Double(0, halfH - 16, LOGICAL_WIDTH, 32));
            g.setColor(accent);
            g.fill(new Rectangle2D.Double((LOGICAL_WIDTH - dw) * 0.5, halfH - 3, dw, 3));
            g.setColor(new Color(255, 255, 255, 190));
            g.fill(new Rectangle2D.Double(LOGICAL_WIDTH * 0.5 - 170 * divK, halfH - 1, 340 * divK, 2));
        }

        double vsK = FighterArt.clamp01((k - 0.22) / 0.14);
        if (vsK > 0.01) {
            double ve = FighterArt.easeOut(vsK);
            double s = 52.0 * ve;
            AffineTransform vt = g.getTransform();
            g.translate(LOGICAL_WIDTH * 0.5, halfH);
            g.setColor(new Color(8, 7, 11, 245));
            g.fill(new Ellipse2D.Double(-s * 0.78, -s * 0.78, s * 1.56, s * 1.56));
            g.rotate(Math.PI * 0.25);
            g.setColor(new Color(8, 7, 11, 250));
            g.fill(new RoundRectangle2D.Double(-s * 0.5, -s * 0.5, s, s, 10, 10));
            g.setColor(accent);
            g.setStroke(new BasicStroke(2.6f));
            g.draw(new RoundRectangle2D.Double(-s * 0.5, -s * 0.5, s, s, 10, 10));
            g.rotate(-Math.PI * 0.25);
            g.setFont(FONT_BOSS);
            g.setColor(new Color(255, 248, 240));
            drawCentered(g, "VS", 0, 7);
            g.setTransform(vt);
        }

        double pulse = 1.0 - Math.abs(k - 0.10) / 0.06;
        if (pulse > 0.0) {
            g.setColor(new Color(255, 246, 232, (int) (130 * pulse)));
            g.fillRect(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);
        }
        double rush = 1.0 - FighterArt.clamp01(k / 0.26);
        if (rush > 0.01) {
            for (int i = 0; i < 12; i++) {
                double ly = (i * 61 + 17) % LOGICAL_HEIGHT;
                double lw = 170 + ((i * 53) % 170);
                double lx = ((i * 197 + k * 3000.0) % (LOGICAL_WIDTH + lw)) - lw;
                g.setColor(new Color(255, 255, 255, (int) (60 * rush)));
                g.fill(new Rectangle2D.Double(lx, ly, lw, 2));
            }
        }
        g.setClip(oldClip);
    }

    private static double spacedWidth(Graphics2D g, String text, double spacing) {
        FontMetrics fm = g.getFontMetrics();
        double w = 0;
        for (int i = 0; i < text.length(); i++) {
            w += fm.charWidth(text.charAt(i)) + (i < text.length() - 1 ? spacing : 0);
        }
        return w;
    }

    private static void drawSpaced(Graphics2D g, String text, double x, double y, double spacing) {
        FontMetrics fm = g.getFontMetrics();
        double cx = x;
        for (int i = 0; i < text.length(); i++) {
            String ch = String.valueOf(text.charAt(i));
            g.drawString(ch, (float) cx, (float) y);
            cx += fm.stringWidth(ch) + spacing;
        }
    }

    private void renderHud(Graphics2D g) {
        double opacity = Math.max(0.3, Math.min(1.0, settings.getHudOpacityPercent() / 100.0));
        int panelA = (int) (205 * opacity);

        double px = 26;
        double py = 20;
        double pw = 58;
        double ph = 58;

        g.setColor(new Color(10, 8, 13, panelA));
        g.fill(new RoundRectangle2D.Double(px - 4, py - 4, pw + 8, ph + 8, 12, 12));
        String heroKey = AssetLoader.levelKey(layout.getLevelId());
        BufferedImage portrait = hudPortraitSprite("H|" + heroKey, AssetLoader.get("portrait_" + heroKey + ".png"), (int) pw, (int) ph);
        if (portrait != null) {
            g.drawImage(portrait, (int) px, (int) py, null);
        } else {
            g.setColor(new Color(stage.getAccent().getRed(), stage.getAccent().getGreen(), stage.getAccent().getBlue(), 120));
            g.fill(new RoundRectangle2D.Double(px, py, pw, ph, 8, 8));
        }
        g.setColor(new Color(stage.getAccent().getRed(), stage.getAccent().getGreen(), stage.getAccent().getBlue(), (int) (190 * opacity)));
        g.setStroke(new BasicStroke(1.8f));
        g.draw(new RoundRectangle2D.Double(px, py, pw, ph, 8, 8));

        double barX = px + pw + 14;
        double barY = py + 16;
        double barW = 290;
        double barH = 16;

        g.setFont(FONT_HUD_SMALL);
        g.setColor(new Color(248, 238, 226, (int) (235 * opacity)));
        String weaponName = player.getWeaponStyle() != null ? player.getWeaponStyle().getDisplayName().toUpperCase() : "SHADOW BLADES";
        g.drawString("SHADOW WARRIOR  ·  " + weaponName, (float) barX, (float) (py + 10));

        double hpRatio = Math.max(0.0, Math.min(1.0, player.getHp() / (double) player.getMaxHp()));
        g.setColor(new Color(8, 6, 10, (int) (220 * opacity)));
        g.fill(new RoundRectangle2D.Double(barX - 3, barY - 3, barW + 6, barH + 6, 8, 8));
        g.setColor(new Color(128, 34, 38, (int) (235 * opacity)));
        g.fill(new RoundRectangle2D.Double(barX, barY, barW, barH, 5, 5));
        g.setColor(new Color(255, 224, 210, (int) (150 * opacity)));
        g.fill(new RoundRectangle2D.Double(barX, barY, barW * Math.min(1.0, playerHpShown), barH, 5, 5));
        Color hpColor = hpRatio > 0.35 ? new Color(236, 74, 70) : new Color(255, 96, 66);
        g.setColor(new Color(hpColor.getRed(), hpColor.getGreen(), hpColor.getBlue(), (int) (250 * opacity)));
        g.fill(new RoundRectangle2D.Double(barX, barY, barW * hpRatio, barH, 5, 5));
        g.setColor(new Color(255, 255, 255, (int) (46 * opacity)));
        g.fill(new RoundRectangle2D.Double(barX + 2, barY + 2, Math.max(0, barW * hpRatio - 4), 4, 3, 3));
        g.setColor(new Color(255, 255, 255, (int) (80 * opacity)));
        g.setStroke(new BasicStroke(1.0f));
        g.draw(new RoundRectangle2D.Double(barX, barY, barW, barH, 5, 5));

        g.setFont(FONT_HUD_SMALL);
        g.setColor(new Color(255, 240, 230, (int) (235 * opacity)));
        FontMetrics fmS = g.getFontMetrics();
        String hpText = player.getHp() + " / " + player.getMaxHp();
        g.drawString(hpText, (float) (barX + barW - fmS.stringWidth(hpText) - 8), (float) (barY + 12));

        double enY = barY + barH + 8;
        double enW = barW - 86;
        double energy = player.getEchoCharge();
        g.setColor(new Color(8, 6, 10, (int) (210 * opacity)));
        g.fill(new RoundRectangle2D.Double(barX - 2, enY - 2, enW + 4, 12, 6, 6));
        g.setColor(new Color(40, 34, 46, (int) (230 * opacity)));
        g.fill(new RoundRectangle2D.Double(barX, enY, enW, 8, 4, 4));
        Color enColor = energy >= 50 ? new Color(255, 226, 150) : stage.getAccent();
        g.setColor(new Color(enColor.getRed(), enColor.getGreen(), enColor.getBlue(), (int) (245 * opacity)));
        g.fill(new RoundRectangle2D.Double(barX, enY, enW * (energy / 100.0), 8, 4, 4));
        g.setColor(new Color(255, 255, 255, (int) (140 * opacity)));
        g.fill(new RoundRectangle2D.Double(barX + Math.max(0, enW * 0.5 - 1), enY - 1, 2, 10, 1, 1));
        g.setFont(FONT_HUD_SMALL);
        g.setColor(new Color(enColor.getRed(), enColor.getGreen(), enColor.getBlue(), (int) (230 * opacity)));
        g.drawString(energy >= 50 ? "RELIC READY" : "ECHO " + (int) energy, (float) (barX + enW + 8), (float) (enY + 9));

        g.setColor(new Color(18, 15, 24, (int) (220 * opacity)));
        g.fill(new RoundRectangle2D.Double(26, 84, 114, 22, 8, 8));
        g.setColor(new Color(stage.getAccent().getRed(), stage.getAccent().getGreen(), stage.getAccent().getBlue(), (int) (210 * opacity)));
        g.setStroke(new BasicStroke(1.3f));
        g.draw(new RoundRectangle2D.Double(26, 84, 114, 22, 8, 8));
        g.setFont(FONT_ABILITY_KEY);
        g.drawString(armoryOpen ? "CLOSE ARMORY" : "ARMORY · GEAR", 35, 99);

        if (player.hasRiposteReady()) {
            g.setColor(new Color(255, 232, 150, (int) (230 * opacity)));
            g.drawString("RIPOSTE +35%", (float) (barX + 60), (float) (enY + 24));
        }

        g.setFont(FONT_HUD);
        g.setColor(new Color(255, 244, 232, (int) (225 * opacity)));
        String scoreText = String.format("SCORE %,d  ·  %s", player.getScore(), formatTime(elapsedSeconds));
        drawCentered(g, scoreText, LOGICAL_WIDTH * 0.5, 34);
        g.setFont(FONT_HUD_SMALL);
        g.setColor(new Color(stage.getAccent().getRed(), stage.getAccent().getGreen(), stage.getAccent().getBlue(), (int) (220 * opacity)));
        String levelText = (level.getRomanNumeral() + " · " + level.getTitle()).toUpperCase();
        drawCentered(g, levelText, LOGICAL_WIDTH * 0.5, 51);

        if (boss != null && (phase == Phase.BOSS_INTRO || phase == Phase.BOSS || phase == Phase.VICTORY_DELAY)) {
            renderTopRightBossHud(g, opacity);
        } else {
            renderTopRightVanguardHud(g, opacity);
        }

        if (comboHits >= 2) {
            AffineTransform comboOld = g.getTransform();
            double popScale = 1.0 + 0.42 * comboPop * comboPop;
            g.translate(28, 364);
            g.scale(popScale, popScale);
            g.translate(-28, -364);
            g.setFont(FONT_COMBO);
            String comboText = "x" + comboHits;
            g.setColor(new Color(0, 0, 0, (int) (160 * opacity)));
            g.drawString(comboText, 30, 366);
            g.setColor(new Color(stage.getAccent().getRed(), stage.getAccent().getGreen(), stage.getAccent().getBlue(), (int) (245 * opacity)));
            g.drawString(comboText, 28, 364);
            g.setFont(FONT_HUD_SMALL);
            g.setColor(new Color(255, 240, 226, (int) (220 * opacity)));
            g.drawString("COMBO", 30, 384);
            double ratio = Math.max(0.0, Math.min(1.0, comboTimer / 2.4));
            g.setColor(new Color(8, 6, 10, (int) (180 * opacity)));
            g.fill(new RoundRectangle2D.Double(28, 390, 86, 4, 2, 2));
            g.setColor(new Color(stage.getAccent().getRed(), stage.getAccent().getGreen(), stage.getAccent().getBlue(), (int) (220 * opacity)));
            g.fill(new RoundRectangle2D.Double(28, 390, 86 * ratio, 4, 2, 2));
            g.setTransform(comboOld);
        }

        double dashRatio = player.getDashCooldownRatio();
        double parryRatio = player.getParryCooldownRatio();
        double relicRatio = Math.min(player.getRelicCooldownRatio(), Math.min(1.0, player.getEchoCharge() / 50.0));
        drawAbility(g, 24, 646, "SPACE", "DASH", dashRatio, new Color(150, 210, 255), opacity);
        drawAbility(g, 134, 646, "Q", "RELIC", relicRatio, new Color(255, 222, 144), opacity);
        drawAbility(g, 244, 646, "E", "BLINK", player.getBlinkCooldownRatio(), new Color(162, 232, 255), opacity);
        drawAbility(g, 354, 646, "R", "RAGE", player.getRageCooldownRatio(), new Color(255, 132, 78), opacity);
        drawAbility(g, 464, 646, "F", "KUNAI", player.getKunaiCooldownRatio(), new Color(204, 152, 255), opacity);
        drawAbility(g, 574, 646, "SHIFT", "PARRY", parryRatio, new Color(186, 202, 238), opacity);

        g.setFont(FONT_HUD_SMALL);
        g.setColor(new Color(224, 216, 210, (int) (175 * opacity)));
        String hint = "A/D MOVE · J/LMB LIGHT · K/RMB HEAVY · TAB ARMORY";
        g.drawString(hint, (float) (LOGICAL_WIDTH - 24 - g.getFontMetrics().stringWidth(hint)), 669);
    }

    private void renderArmoryOverlay(Graphics2D g) {
        if (!armoryOpen || player == null) return;
        Color ac = stage.getAccent();
        g.setColor(new Color(6, 5, 10, 232));
        g.fillRect(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);

        g.setColor(new Color(14, 12, 20, 250));
        g.fill(new RoundRectangle2D.Double(90, 56, 1100, 588, 18, 18));
        g.setColor(FighterArt.alpha(ac, 180));
        g.setStroke(new BasicStroke(2.0f));
        g.draw(new RoundRectangle2D.Double(90, 56, 1100, 588, 18, 18));

        g.setFont(FONT_BOSS);
        g.setColor(new Color(255, 240, 224));
        g.drawString("SHADOW ARMORY & EQUIPMENT", 122, 96);
        g.setFont(FONT_HUD_SMALL);
        g.setColor(ac.brighter());
        g.drawString("Clear realms to unlock new weapons and armor — click an unlocked piece to equip", 122, 116);

        g.setColor(new Color(44, 20, 24, 235));
        g.fill(new RoundRectangle2D.Double(1038, 78, 132, 34, 8, 8));
        g.setColor(ac);
        g.setStroke(new BasicStroke(1.4f));
        g.draw(new RoundRectangle2D.Double(1038, 78, 132, 34, 8, 8));
        g.setFont(FONT_HUD);
        g.setColor(Color.WHITE);
        drawCentered(g, "CLOSE", 1104, 100);

        String[] tabs = {"ARSENAL", "SKILLS", "FEATS"};
        for (int t = 0; t < tabs.length; t++) {
            double tx = 602 + t * 142.0;
            boolean sel = armoryTab == t;
            g.setColor(sel ? new Color(44, 30, 48, 245) : new Color(20, 18, 28, 230));
            g.fill(new RoundRectangle2D.Double(tx, 78, 134, 34, 8, 8));
            g.setColor(sel ? ac : new Color(96, 88, 108, 140));
            g.setStroke(new BasicStroke(sel ? 1.8f : 1.0f));
            g.draw(new RoundRectangle2D.Double(tx, 78, 134, 34, 8, 8));
            g.setFont(FONT_HUD_SMALL);
            g.setColor(sel ? ac.brighter() : new Color(210, 204, 200));
            drawCentered(g, tabs[t], tx + 67, 100);
        }

        g.setColor(new Color(10, 9, 15, 245));
        g.fill(new RoundRectangle2D.Double(122, 146, 286, 468, 12, 12));
        g.setColor(FighterArt.alpha(ac, 110));
        g.draw(new RoundRectangle2D.Double(122, 146, 286, 468, 12, 12));

        java.awt.geom.AffineTransform old = g.getTransform();
        g.translate(242, 434);
        g.scale(1.38, 1.38);
        ProtagonistAnimator previewAnim = new ProtagonistAnimator();
        previewAnim.setNormalizedTime(worldTime, 0);
        ProtagonistRig.render(g, layout.getLevelId(), player.getWeaponStyle(), player.getEquipmentLoadout(),
                previewAnim.evaluate(), worldTime, 0, true, true);
        g.setTransform(old);

        EquipmentLoadout lo = EquipmentController.getActiveLoadout();
        WeaponStyle curW = player.getWeaponStyle();
        PlayerProgress prog = EquipmentController.getActiveProgress();
        g.setFont(FONT_HUD);
        g.setColor(curW.getTrailAccent());
        drawCentered(g, curW.getDisplayName().toUpperCase(), 265, 464);
        g.setFont(FONT_HUD_SMALL);
        g.setColor(new Color(230, 224, 218));
        drawCentered(g, curW.getCategory() + " · Special: " + curW.getSpecialName(), 265, 484);

        g.setColor(new Color(205, 198, 192));
        g.drawString(String.format("HP: %d   DEF: %.0f%%   DMG: x%.2f",
                player.getMaxHp(), lo.totalDefenseReduction() * 100.0,
                curW.getDamageMult() * lo.totalDamageMultiplier()), 146, 522);
        g.drawString(String.format("SPD: x%.2f   CRIT: %.0f%%   ECHO: +%.0f%%",
                curW.getSpeedMult() * lo.totalSpeedMultiplier(),
                (curW.getCritChance() + lo.totalCritBonus()) * 100.0,
                (lo.totalEchoBonus() - 1.0) * 100.0), 146, 544);
        if (prog != null) {
            g.setColor(new Color(255, 214, 128));
            g.drawString(String.format("LV %d · %d SKILL PTS · %d XP",
                    prog.getWarriorLevel(), prog.getSkillPoints(), prog.getXp()), 146, 566);
            g.setColor(new Color(205, 198, 192));
            g.drawString("Helm: " + lo.getItem(EquipmentItem.Slot.HELM).getDisplayName(), 146, 588);
        } else {
            g.drawString("Reach: " + (int) (curW.getReachMult() * 100) + "%   Armor: "
                    + lo.getItem(EquipmentItem.Slot.ARMOR).getDisplayName(), 146, 566);
            g.drawString("Helm: " + lo.getItem(EquipmentItem.Slot.HELM).getDisplayName(), 146, 588);
        }

        if (armoryTab == 1) {
            int skillPoints = prog != null ? prog.getSkillPoints() : 0;
            g.setFont(FONT_HUD);
            g.setColor(new Color(255, 224, 148));
            g.drawString("WARRIOR SKILLS  ·  SKILL POINTS: " + skillPoints, 432, 168);
            String[] skillTitles = {"VITALITY (+12 HP / rank)", "BRUTALITY (+6% DMG / rank)",
                    "SHADOW STEP (+5% SPD / rank)", "ECHO FOCUS (+4% CRIT / rank)"};
            int[] ranks = prog != null
                    ? new int[]{prog.getVitalityRank(), prog.getMightRank(), prog.getAgilityRank(), prog.getMasteryRank()}
                    : new int[]{0, 0, 0, 0};
            for (int sk = 0; sk < 4; sk++) {
                double sx = 432;
                double sy = 198 + sk * 92.0;
                boolean maxed = ranks[sk] >= 5;
                g.setColor(new Color(20, 18, 28, 240));
                g.fill(new RoundRectangle2D.Double(sx, sy, 716, 76, 10, 10));
                g.setColor(maxed ? ac : new Color(110, 98, 130, 170));
                g.draw(new RoundRectangle2D.Double(sx, sy, 716, 76, 10, 10));
                g.setFont(FONT_HUD);
                g.setColor(Color.WHITE);
                g.drawString(skillTitles[sk] + "  [" + ranks[sk] + "/5]", (float) (sx + 18), (float) (sy + 32));
                g.setFont(FONT_HUD_SMALL);
                g.setColor(maxed ? new Color(168, 240, 178) : new Color(255, 214, 128));
                g.drawString(maxed ? "MAXED OUT" : "CLICK TO UPGRADE · COST: 1 SKILL POINT",
                        (float) (sx + 18), (float) (sy + 54));
            }
            return;
        }

        if (armoryTab == 2) {
            g.setFont(FONT_HUD);
            g.setColor(new Color(255, 224, 148));
            g.drawString("ACHIEVEMENTS & SEALS", 432, 168);
            String[][] feats = {
                    {"FIRST_BLOOD", "First Blood — Defeat your first shadow challenger"},
                    {"FIRST_SEAL_BROKEN", "Seal Breaker — Clear a Realm Boss and break a Seal"},
                    {"SHADOWBOUND_MASTER", "Shadowbound — Clear all four realms including Hidden Level III"}
            };
            for (int f = 0; f < feats.length; f++) {
                boolean unlocked = prog != null && prog.getAchievements().contains(feats[f][0]);
                double fx = 432;
                double fy = 198 + f * 92.0;
                g.setColor(unlocked ? new Color(34, 28, 42, 245) : new Color(18, 16, 26, 220));
                g.fill(new RoundRectangle2D.Double(fx, fy, 716, 76, 10, 10));
                g.setColor(unlocked ? ac : new Color(80, 74, 92, 140));
                g.draw(new RoundRectangle2D.Double(fx, fy, 716, 76, 10, 10));
                g.setFont(FONT_HUD);
                g.setColor(unlocked ? ac.brighter() : new Color(156, 150, 160));
                g.drawString((unlocked ? "[UNLOCKED] " : "[LOCKED] ") + feats[f][1],
                        (float) (fx + 18), (float) (fy + 44));
            }
            return;
        }

        g.setFont(FONT_HUD);
        g.setColor(new Color(255, 240, 220));
        g.drawString("WEAPONS (9 CLASSES)", 432, 138);
        WeaponStyle[] weapons = WeaponStyle.values();
        for (int i = 0; i < weapons.length; i++) {
            WeaponStyle ws = weapons[i];
            boolean eq = ws == curW;
            boolean unlocked = lo.isWeaponUnlocked(ws);
            double bx = 432;
            double by = 148 + i * 50.0;
            g.setColor(eq ? new Color(36, 26, 40, 245)
                    : (unlocked ? new Color(18, 16, 26, 235) : new Color(12, 11, 16, 225)));
            g.fill(new RoundRectangle2D.Double(bx, by, 324, 44, 8, 8));
            g.setColor(eq ? ws.getTrailAccent()
                    : (unlocked ? new Color(90, 82, 100, 140) : new Color(64, 58, 66, 120)));
            g.setStroke(new BasicStroke(eq ? 1.8f : 1.0f));
            g.draw(new RoundRectangle2D.Double(bx, by, 324, 44, 8, 8));
            g.setFont(FONT_HUD_SMALL);
            g.setColor(eq ? ws.getTrailAccent() : (unlocked ? Color.WHITE : new Color(128, 122, 132)));
            g.drawString(ws.getDisplayName(), (float) (bx + 12), (float) (by + 18));
            g.setColor(unlocked ? new Color(186, 178, 174) : new Color(196, 120, 110));
            g.drawString(unlocked
                    ? String.format("%s · DMG %.0f%% · SPD %.0f%% · %s",
                            ws.getCategory(), ws.getDamageMult() * 100, ws.getSpeedMult() * 100, ws.getSpecialName())
                    : "LOCKED · CLEAR " + realmLabel(EquipmentLoadout.weaponUnlockStage(ws)),
                    (float) (bx + 12), (float) (by + 35));
        }

        g.setFont(FONT_HUD);
        g.setColor(new Color(255, 240, 220));
        g.drawString("ARMOR & GEAR SLOTS", 786, 138);
        EquipmentItem.Slot[] slots = EquipmentItem.Slot.values();
        for (int s = 0; s < slots.length; s++) {
            EquipmentItem.Slot slot = slots[s];
            g.setFont(FONT_HUD_SMALL);
            g.setColor(ac.brighter());
            g.drawString(slot.getLabel().toUpperCase(), 786, (float) (158 + s * 90.0));
            int col = 0;
            for (EquipmentItem item : EquipmentItem.values()) {
                if (item.getSlot() != slot) continue;
                boolean eq = lo.getItem(slot) == item;
                boolean unlocked = lo.isGearUnlocked(item);
                double gx = 786 + col * 128.0;
                double gy = 166 + s * 90.0;
                g.setColor(eq ? new Color(36, 28, 42, 245)
                        : (unlocked ? new Color(18, 16, 26, 235) : new Color(12, 11, 16, 225)));
                g.fill(new RoundRectangle2D.Double(gx, gy, 120, 54, 8, 8));
                g.setColor(eq ? item.getGlowColor()
                        : (unlocked ? new Color(86, 80, 96, 130) : new Color(64, 58, 66, 120)));
                g.setStroke(new BasicStroke(eq ? 1.8f : 1.0f));
                g.draw(new RoundRectangle2D.Double(gx, gy, 120, 54, 8, 8));
                g.setColor(eq ? Color.WHITE : (unlocked ? new Color(216, 210, 206) : new Color(128, 122, 132)));
                g.drawString(item.getDisplayName(), (float) (gx + 8), (float) (gy + 20));
                if (!unlocked) {
                    g.setColor(new Color(196, 120, 110));
                    g.drawString("LOCKED · " + realmLabel(item.getUnlockStage()),
                            (float) (gx + 8), (float) (gy + 40));
                } else {
                    g.setColor(item.getGlowColor());
                    String bonus = item.getHpBonus() > 0 ? "+" + item.getHpBonus() + " HP"
                            : (item.getDamageBonus() > 0 ? "+" + (int) (item.getDamageBonus() * 100) + "% DMG" : "Starter");
                    g.drawString(bonus, (float) (gx + 8), (float) (gy + 40));
                }
                col++;
            }
        }
    }

    private static String realmLabel(String levelId) {
        if (levelId == null) return "REALM I";
        return switch (levelId) {
            case "LEVEL_2" -> "REALM II";
            case "LEVEL_4" -> "REALM IV";
            case "LEVEL_3" -> "REALM III";
            default -> "REALM I";
        };
    }

    private void renderTopRightVanguardHud(Graphics2D g, double opacity) {
        EnemyEntity focus = null;
        for (EnemyEntity e : enemies) {
            if (e.isAlive()) {
                focus = e;
                break;
            }
        }
        double rightX = LOGICAL_WIDTH - 26;
        g.setFont(FONT_HUD_SMALL);
        if (focus != null) {
            String ename = focus.getType().getDisplayName().toUpperCase();
            g.setColor(new Color(248, 236, 226, (int) (230 * opacity)));
            g.drawString(ename, (float) (rightX - g.getFontMetrics().stringWidth(ename)), 30);
            double w = 230;
            double h = 14;
            double x = rightX - w;
            double y = 36;
            double r = Math.max(0.0, Math.min(1.0, focus.getHp() / (double) focus.getMaxHp()));
            g.setColor(new Color(8, 6, 10, (int) (220 * opacity)));
            g.fill(new RoundRectangle2D.Double(x - 2, y - 2, w + 4, h + 4, 7, 7));
            g.setColor(new Color(74, 26, 30, (int) (235 * opacity)));
            g.fill(new RoundRectangle2D.Double(x, y, w, h, 5, 5));
            g.setColor(new Color(focus.getType().getGlow().getRed(), focus.getType().getGlow().getGreen(),
                    focus.getType().getGlow().getBlue(), (int) (245 * opacity)));
            g.fill(new RoundRectangle2D.Double(x + w * (1.0 - r), y, w * r, h, 5, 5));
        } else {
            String waveText = "VANGUARD " + roman(Math.min(LevelFactory.WAVE_COUNT, nextWave + 1));
            g.setColor(new Color(214, 206, 220, (int) (220 * opacity)));
            g.drawString(waveText, (float) (rightX - g.getFontMetrics().stringWidth(waveText)), 34);
        }
    }

    private void renderTopRightBossHud(Graphics2D g, double opacity) {
        int panelA = (int) (205 * opacity);
        double pw = 58;
        double ph = 58;
        double px = LOGICAL_WIDTH - 26 - pw;
        double py = 20;

        g.setColor(new Color(10, 8, 13, panelA));
        g.fill(new RoundRectangle2D.Double(px - 4, py - 4, pw + 8, ph + 8, 12, 12));
        BufferedImage portrait = hudPortraitSprite("B|" + boss.getPortraitIndex(),
                ArenaStage.villainPortrait(boss.getPortraitIndex()), (int) pw, (int) ph);
        if (portrait != null) {
            g.drawImage(portrait, (int) px, (int) py, null);
        } else {
            g.setColor(new Color(stage.getAccent().getRed(), stage.getAccent().getGreen(), stage.getAccent().getBlue(), 120));
            g.fill(new RoundRectangle2D.Double(px, py, pw, ph, 8, 8));
        }
        g.setColor(new Color(stage.getAccent().getRed(), stage.getAccent().getGreen(), stage.getAccent().getBlue(), (int) (195 * opacity)));
        g.setStroke(new BasicStroke(1.8f));
        g.draw(new RoundRectangle2D.Double(px, py, pw, ph, 8, 8));

        double w = 310;
        double h = 16;
        double x = px - 14 - w;
        double y = py + 16;
        double ratio = Math.max(0.0, Math.min(1.0, Math.max(0, boss.getHp()) / (double) boss.getMaxHp()));

        g.setFont(FONT_HUD_SMALL);
        String title = boss.getBossName() + " · " + boss.getBossEpithet();
        g.setColor(new Color(255, 236, 220, (int) (245 * opacity)));
        g.drawString(title, (float) (x + w - g.getFontMetrics().stringWidth(title)), (float) (py + 10));

        g.setColor(new Color(8, 6, 10, (int) (225 * opacity)));
        g.fill(new RoundRectangle2D.Double(x - 3, y - 3, w + 6, h + 6, 8, 8));
        g.setColor(new Color(70, 26, 30, (int) (240 * opacity)));
        g.fill(new RoundRectangle2D.Double(x, y, w, h, 5, 5));
        g.setColor(new Color(255, 228, 214, (int) (150 * opacity)));
        g.fill(new RoundRectangle2D.Double(x + w * (1.0 - Math.min(1.0, bossHpShown)), y, w * Math.min(1.0, bossHpShown), h, 5, 5));
        Color fill = boss.getPhase() >= 3 ? new Color(255, 232, 200)
                : (boss.getPhase() == 2 ? new Color(255, 176, 118) : stage.getAccent());
        g.setColor(new Color(fill.getRed(), fill.getGreen(), fill.getBlue(), (int) (250 * opacity)));
        g.fill(new RoundRectangle2D.Double(x + w * (1.0 - ratio), y, w * ratio, h, 5, 5));
        g.setColor(new Color(6, 4, 8, (int) (220 * opacity)));
        for (double notch : new double[]{0.34, 0.67}) {
            double nx = x + w * notch;
            g.fill(new Rectangle2D.Double(nx - 1.5, y - 2, 3, h + 4));
        }
        g.setColor(new Color(255, 255, 255, (int) (90 * opacity)));
        g.setStroke(new BasicStroke(1.0f));
        g.draw(new RoundRectangle2D.Double(x, y, w, h, 5, 5));

        g.setFont(FONT_HUD_SMALL);
        g.setColor(new Color(255, 240, 228, (int) (225 * opacity)));
        String phaseText = boss.getPhase() >= 3 ? "PHASE III" : (boss.getPhase() == 2 ? "PHASE II" : "PHASE I");
        g.drawString(phaseText, (float) (x + w - g.getFontMetrics().stringWidth(phaseText)), (float) (y + h + 14));
    }

    private void drawAbility(Graphics2D g, double x, double y, String key, String label, double fill, Color color, double opacity) {
        double w = 102;
        double h = 36;
        boolean ready = fill >= 0.999;
        g.setColor(new Color(8, 6, 11, (int) (185 * opacity)));
        g.fill(new RoundRectangle2D.Double(x, y, w, h, 8, 8));
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), (int) ((ready ? 200 : 80) * opacity)));
        g.setStroke(new BasicStroke(ready ? 1.8f : 1.0f));
        g.draw(new RoundRectangle2D.Double(x, y, w, h, 8, 8));
        g.setFont(FONT_ABILITY_KEY);
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), (int) ((ready ? 255 : 150) * opacity)));
        g.drawString(key, (float) (x + 10), (float) (y + 15));
        g.setFont(FONT_ABILITY_LABEL);
        g.setColor(new Color(236, 228, 220, (int) ((ready ? 235 : 130) * opacity)));
        g.drawString(label, (float) (x + 10), (float) (y + 27));
        g.setColor(new Color(255, 255, 255, (int) (26 * opacity)));
        g.fill(new RoundRectangle2D.Double(x + 6, y + h - 7, w - 12, 3, 2, 2));
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), (int) ((ready ? 235 : 180) * opacity)));
        g.fill(new RoundRectangle2D.Double(x + 6, y + h - 7, (w - 12) * Math.max(0.0, Math.min(1.0, fill)), 3, 2, 2));
    }

    private void renderBanner(Graphics2D g) {
        if (armoryOpen || bannerTimer <= 0 || bannerTitle.isBlank()) return;
        double elapsed = bannerTotal - bannerTimer;
        double alpha = Math.min(1.0, elapsed / 0.16) * Math.min(1.0, bannerTimer / 0.34);
        if (alpha <= 0.01) return;
        alpha = Math.max(0.0, Math.min(1.0, alpha));

        AffineTransform bannerOld = g.getTransform();
        double bannerPop = 1.0 + 0.16 * (1.0 - FighterArt.easeOut(FighterArt.clamp01(elapsed / 0.16)));
        g.translate(LOGICAL_WIDTH * 0.5, 150);
        g.scale(bannerPop, bannerPop);
        g.translate(-LOGICAL_WIDTH * 0.5, -150);

        g.setFont(FONT_TITLE);
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(bannerTitle);
        double cy = 150;
        double bandW = Math.max(360, tw + 160);
        g.setColor(new Color(6, 5, 9, (int) (135 * alpha)));
        g.fill(new RoundRectangle2D.Double((LOGICAL_WIDTH - bandW) * 0.5, cy - 52, bandW, bannerSub.isBlank() ? 76 : 100, 14, 14));

        g.setColor(new Color(0, 0, 0, (int) (170 * alpha)));
        drawCentered(g, bannerTitle, LOGICAL_WIDTH * 0.5 + 2, cy + 2);
        g.setColor(new Color(bannerColor.getRed(), bannerColor.getGreen(), bannerColor.getBlue(), (int) (250 * alpha)));
        drawCentered(g, bannerTitle, LOGICAL_WIDTH * 0.5, cy);

        double lineW = Math.min(420, Math.max(180, tw + 40));
        g.setColor(new Color(bannerColor.getRed(), bannerColor.getGreen(), bannerColor.getBlue(), (int) (180 * alpha)));
        g.fill(new RoundRectangle2D.Double((LOGICAL_WIDTH - lineW) * 0.5, cy + 12, lineW, 2, 1, 1));

        if (!bannerSub.isBlank()) {
            g.setFont(FONT_BANNER_SUB);
            g.setColor(new Color(238, 230, 224, (int) (225 * alpha)));
            drawCentered(g, bannerSub, LOGICAL_WIDTH * 0.5, cy + 36);
        }
        g.setTransform(bannerOld);
    }

    private void renderScreenFx(Graphics2D g) {
        if (player == null) return;
        if (phaseFxClock > 0.0) {
            double k = FighterArt.clamp01(phaseFxClock / PHASE_FX_TIME);
            Color ac = stage.getAccent();
            g.setColor(new Color(ac.getRed(), ac.getGreen(), ac.getBlue(), (int) (110 * k * k)));
            g.fillRect(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);
        }
        if (player.getRelicFlashTimer() > 0) {
            double k = Math.min(1.0, player.getRelicFlashTimer() / 0.5);
            g.setColor(new Color(255, 240, 200, (int) (70 * k)));
            g.fillRect(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);
        }
        boolean hurt = player.isHurt();
        double low = 1.0 - player.getHp() / (double) player.getMaxHp();
        int va = 0;
        if (hurt) va = 120;
        if (low > 0.55 && player.getHp() > 0) {
            int pulse = (int) ((low - 0.55) / 0.45 * 115.0 * (0.62 + 0.38 * Math.sin(worldTime * 5.2)));
            va = Math.max(va, pulse);
        }
        if (va > 4) {
            g.setColor(new Color(180, 20, 16, Math.min(110, va)));
            int band = 26;
            g.fillRect(0, 0, band, LOGICAL_HEIGHT);
            g.fillRect(LOGICAL_WIDTH - band, 0, band, LOGICAL_HEIGHT);
            g.fillRect(band, 0, LOGICAL_WIDTH - band * 2, band);
            g.fillRect(band, LOGICAL_HEIGHT - band, LOGICAL_WIDTH - band * 2, band);
        }
        if (phase == Phase.DEFEAT_DELAY) {
            double k = 1.0 - Math.max(0.0, phaseTimer) / DEFEAT_HOLD;
            g.setColor(new Color(4, 3, 6, (int) (150 * Math.max(0.0, Math.min(1.0, k)))));
            g.fillRect(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);
        } else if (phase == Phase.VICTORY_DELAY) {
            double k = 1.0 - Math.max(0.0, phaseTimer) / BOSS_DEATH_HOLD;
            g.setColor(new Color(255, 246, 232, (int) (70 * Math.max(0.0, 1.0 - k * 2.4))));
            g.fillRect(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);
        }
    }

    private static void drawCentered(Graphics2D g, String text, double cx, double baselineY) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (float) (cx - fm.stringWidth(text) * 0.5), (float) baselineY);
    }

    private static String formatTime(double seconds) {
        int total = (int) Math.max(0, Math.round(seconds));
        return String.format("%02d:%02d", total / 60, total % 60);
    }
}
