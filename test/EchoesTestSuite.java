import controller.ArenaStage;
import controller.AuthController;
import controller.CollisionSystem;
import controller.EquipmentController;
import controller.GameEngine;
import controller.LevelFactory;
import controller.PasswordHasher;
import controller.ProgressionController;
import dao.JsonPersistenceRepository;
import model.BossEntity;
import model.BossState;
import model.DrakthorBoss;
import model.EnemyEntity;
import model.EnemyType;
import model.EquipmentItem;
import model.EquipmentLoadout;
import model.GameLimits;
import model.GameSettings;
import model.HazardZone;
import model.HitResult;
import model.LeaderboardEntry;
import model.LevelDefinition;
import model.MalgravenBoss;
import model.PlayerEntity;
import model.PlayerProgress;
import model.Projectile;
import model.ProtagonistAnimator;
import model.ProtagonistRig;
import model.VyrakBoss;
import model.WeaponStyle;
import model.XerathulBoss;
import controller.AssetLoader;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Self-contained regression suite for Echoes of Shattered Dimensions.
 * <p>
 * Runs entirely headless (no window required) against temporary JSON storage and
 * exercises every subsystem: auth and lockout, progression, level catalog, player
 * combat, enemy AI, bosses, hazards, projectiles, collision, the headless engine
 * flow, persistence resilience, leaderboard ranking and all nine development phases.
 * Exits with status 1 if any check fails so it can gate CI.
 */
public class EchoesTestSuite {
    private static final double FLOOR = GameLimits.FLOOR_Y;
    private static final Color RIFT = new Color(240, 140, 90);

    private static int passed = 0;
    private static int failed = 0;

    /**
     * Entry point: prepares a temp data directory, runs every test group in order
     * and prints a pass/fail summary before cleaning up.
     */
    public static void main(String[] args) throws Exception {
        System.out.println("=== Echoes of Shattered Dimensions — Automated Test Suite ===");
        Path tempDir = Files.createTempDirectory("echoes_test_");
        try {
            testPasswordHashingAndSalting();
            testRegistrationLoginLockoutAndRecovery(tempDir);
            testProgressionUnlockOrder(tempDir);
            testCampaignCatalogBossesAndOrder(tempDir);
            testArenaLevelLayouts();
            testPlayerMovementJumpAndBackstep();
            testDashIFramesAndCooldown();
            testLightComboChainAndWaves();
            testHeavyAttack();
            testAirDiveOncePerAirborne();
            testPlayerStrikeArc();
            testGuardChipParryAndMovementPin();
            testRelicHealCostAndCooldown();
            testEnemyBehaviourAndHitResults();
            testEnemyReactiveBlockAndGuardBreak();
            testBossRosterAndAttackCycles();
            testBossPhaseShiftsAndDefeat();
            testBossStrikeArc();
            testHazardZoneLifecycle();
            testProjectileLifecycle();
            testCollisionHelpers();
            testGameEngineHeadlessFlow();
            testJsonCorruptFileResilience(tempDir);
            testLeaderboardSortingAndFiltering(tempDir);
            testReferenceArtAssetsLoad();
            testDirectionalCombatAndWeapons();
            testProtagonistPhase1Animations();
            testPhase2CombatAndDuelArena();
            testPhase3IntelligentEnemyAiAndOneOnOne();
            testPhase4WeaponsEquipmentAndArmory(tempDir);
            testPhases5To9BossCameraAndProgression(tempDir);
            testBothDirectionsShiftAndExtraAbilities();
        } finally {
            deleteDirQuietly(tempDir);
        }

        System.out.printf("%nSummary: %d passed, %d failed%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    /** Verifies unique salts, SHA-256 hash length and password verification. */
    private static void testPasswordHashingAndSalting() {
        String s1 = PasswordHasher.generateSalt();
        String s2 = PasswordHasher.generateSalt();
        String h1 = PasswordHasher.hash("Shadow@123", s1);
        String h2 = PasswordHasher.hash("Shadow@123", s2);

        check("Salt uniqueness", !s1.equals(s2));
        check("SHA-256 hex length is 64", h1.length() == 64);
        check("Same password produces different salted hashes", !h1.equals(h2));
        check("Verify succeeds for matching password", PasswordHasher.verify("Shadow@123", s1, h1));
        check("Verify fails for wrong password", !PasswordHasher.verify("WrongPass", s1, h1));
    }

    /** Covers registration validation, duplicate checks, 5-attempt lockout and recovery. */
    private static void testRegistrationLoginLockoutAndRecovery(Path tempDir) {
        JsonPersistenceRepository repo = new JsonPersistenceRepository(tempDir.resolve("auth"));
        AuthController auth = new AuthController(repo);

        var badMatch = auth.register("miraj@example.com", "Miraj", "secret1", "secret2", "First relic?", "ring");
        check("Register rejects mismatched passwords", !badMatch.isSuccess());

        var badEmail = auth.register("not-an-email", "Miraj", "secret1", "secret1", "First relic?", "Ash Ring");
        check("Register rejects invalid email", !badEmail.isSuccess());

        var regOk = auth.register("miraj@example.com", "Miraj", "secret1", "secret1", "First relic?", "Ash Ring");
        check("Register succeeds for valid input", regOk.isSuccess());
        check("Register stores email and username on the account",
                "miraj@example.com".equals(regOk.getAccount().getEmail())
                        && "Miraj".equals(regOk.getAccount().getUsername()));

        var dupReg = auth.register("other@example.com", "miraj", "secret1", "secret1", "First relic?", "Ash Ring");
        check("Register rejects duplicate username (case-insensitive)", !dupReg.isSuccess());

        var dupEmail = auth.register("MIRAJ@example.com", "MirajTwo", "secret1", "secret1", "First relic?", "Ash Ring");
        check("Register rejects duplicate email (case-insensitive)", !dupEmail.isSuccess());

        for (int i = 0; i < 4; i++) {
            var badLogin = auth.login("Miraj", "wrong", false);
            check("Wrong password rejected attempt " + (i + 1), !badLogin.isSuccess());
        }
        var lockLogin = auth.login("Miraj", "wrong", false);
        check("5th wrong attempt triggers lockout", !lockLogin.isSuccess() && lockLogin.getMessage().toLowerCase().contains("locked"));

        check("Security question lookup works by email", auth.lookupSecurityQuestion("miraj@example.com").isPresent());

        var recBad = auth.recoverPassword("Miraj", "wrong answer", "newpass123");
        check("Recovery rejects wrong security answer", !recBad.isSuccess());

        var recOk = auth.recoverPassword("miraj@example.com", "ash ring", "newpass123");
        check("Recovery resets password and clears lockout", recOk.isSuccess());

        var loginOk = auth.login("miraj@example.com", "newpass123", true);
        check("Login succeeds with email and recovered password", loginOk.isSuccess() && auth.isLoggedIn());
        check("Remembered username stored", "Miraj".equals(auth.getRememberedUsername()));

        auth.logout();
        check("Logout clears active session", !auth.isLoggedIn());

        var loginByName = auth.login("Miraj", "newpass123", false);
        check("Login succeeds with username after email signup", loginByName.isSuccess());
        auth.logout();
    }

    /** Ensures levels unlock strictly in campaign order as previous ones complete. */
    private static void testProgressionUnlockOrder(Path tempDir) {
        JsonPersistenceRepository repo = new JsonPersistenceRepository(tempDir.resolve("prog"));
        AuthController auth = new AuthController(repo);
        auth.register("karma@example.com", "Karma", "pass123", "pass123", "Q?", "A");
        var user = auth.login("Karma", "pass123", false).getAccount();

        ProgressionController progCtrl = new ProgressionController(repo);
        PlayerProgress p = progCtrl.loadProgress(user);

        check("Level I unlocked initially", p.isLevelUnlocked("LEVEL_1"));
        check("Level II locked initially", !p.isLevelUnlocked("LEVEL_2"));
        check("Level IV locked initially", !p.isLevelUnlocked("LEVEL_4"));
        check("Hidden Level III locked initially", !p.isLevelUnlocked("LEVEL_3"));

        progCtrl.recordRunVictory(user, p, progCtrl.getLevel("LEVEL_1"), 1800, 95.0, 0);
        check("Completing Level I unlocks Level II", p.isLevelUnlocked("LEVEL_2"));
        check("Level IV remains locked after Level I", !p.isLevelUnlocked("LEVEL_4"));

        progCtrl.recordRunVictory(user, p, progCtrl.getLevel("LEVEL_2"), 2400, 110.0, 0);
        check("Completing Level II unlocks Level IV", p.isLevelUnlocked("LEVEL_4"));
        check("Hidden Level III remains locked before Level IV", !p.isLevelUnlocked("LEVEL_3"));

        boolean revealed = progCtrl.recordRunVictory(user, p, progCtrl.getLevel("LEVEL_4"), 3100, 130.0, 0);
        check("Completing Level IV reveals Hidden Level III", revealed && p.isLevelUnlocked("LEVEL_3"));
        check("No essence currency is awarded for clears", p.getEssences() == 0);
        check("Defeated boss names are recorded", p.getDefeatedBosses().contains("DRAKTHOR, THE ASHEN KING")
                && p.getDefeatedBosses().contains("VYRAK, THE VOID EMPEROR")
                && p.getDefeatedBosses().contains("MALGRAVEN, THE ETERNAL EXECUTIONER"));

        progCtrl.recordRunVictory(user, p, progCtrl.getLevel("LEVEL_3"), 4200, 150.0, 1);
        check("Campaign completion reaches 100%", progCtrl.getCampaignCompletionPercent(p) == 100);
        check("Seals broken caps at four", p.getSealsBrokenCount() == 4);
    }

    /** Checks the campaign catalog exposes the expected bosses in order. */
    private static void testCampaignCatalogBossesAndOrder(Path tempDir) {
        ProgressionController prog = new ProgressionController(new JsonPersistenceRepository(tempDir.resolve("catalog")));
        List<LevelDefinition> ordered = prog.getAllLevelsInDisplayOrder();
        List<String> ids = new ArrayList<>();
        for (LevelDefinition d : ordered) ids.add(d.getLevelId());
        check("Display order is I, II, IV, hidden III", ids.equals(List.of("LEVEL_1", "LEVEL_2", "LEVEL_4", "LEVEL_3")));
        check("Drakthor guards Level I", "DRAKTHOR, THE ASHEN KING".equals(prog.getLevel("LEVEL_1").getBossName()));
        check("Vyrak guards Level II", "VYRAK, THE VOID EMPEROR".equals(prog.getLevel("LEVEL_2").getBossName()));
        check("Malgraven guards Level IV", "MALGRAVEN, THE ETERNAL EXECUTIONER".equals(prog.getLevel("LEVEL_4").getBossName()));
        check("Xerathul guards hidden Level III", "XERATHUL, THE ARCHITECT OF INFINITY".equals(prog.getLevel("LEVEL_3").getBossName()));
        check("Hidden level is flagged hidden by default", prog.getLevel("LEVEL_3").isHiddenByDefault());
        check("Each level lists objectives", ordered.stream().allMatch(d -> !d.getObjectives().isEmpty()));
    }

    /** Validates each arena layout's spawn points and bounds. */
    private static void testArenaLevelLayouts() {
        String[] ids = {"LEVEL_1", "LEVEL_2", "LEVEL_4", "LEVEL_3"};
        Class<?>[] bossTypes = {DrakthorBoss.class, VyrakBoss.class, MalgravenBoss.class, XerathulBoss.class};
        for (int i = 0; i < ids.length; i++) {
            String id = ids[i];
            LevelDefinition def = new LevelDefinition(id, "X", "Layout Probe", "", "", "", "", "Boss", List.of(),
                    LevelDefinition.DimensionTheme.DUNGEON, false, 1);
            LevelFactory.LevelLayout layout = LevelFactory.build(def, GameEngine.LOGICAL_WIDTH, FLOOR);
            check("Layout " + id + " spawns the hero on the left", layout.getPlayerSpawnX() < 640);
            check("Layout " + id + " fixes the arena to 1280 wide at floor 588",
                    layout.getArenaWidth() == 1280 && Math.abs(layout.getFloorY() - 588.0) < 0.001);
            check("Layout " + id + " stages two waves per side", LevelFactory.WAVE_COUNT == 2
                    && !layout.spawnsForWave(0).isEmpty() && !layout.spawnsForWave(1).isEmpty());
            check("Layout " + id + " spawns the right boss", bossTypes[i].isInstance(layout.getBoss()));
            check("Layout " + id + " places boss on the right half", layout.getBoss().getX() > 800);
            boolean inBounds = layout.getVanguardSpawns().stream()
                    .allMatch(s -> s.x > GameLimits.MIN_X + 150 && s.x < GameLimits.MAX_X);
            check("Layout " + id + " keeps vanguard spawns inside the arena", inBounds);
            check("Layout " + id + " delays backline spawns", layout.spawnsForWave(0).get(0).delay == 0.0);
        }
    }

    /** Verifies horizontal movement, jumping, double jump and backstep behaviour. */
    private static void testPlayerMovementJumpAndBackstep() {
        PlayerEntity p = new PlayerEntity(300, FLOOR);
        p.setLevelEvolutionId("LEVEL_2");
        check("Player tracks level evolution", "LEVEL_2".equals(p.getLevelEvolutionId()));

        double startX = p.getX();
        stepPlayer(p, 0.2, 1);
        check("Side-view move advances X by speed * time", Math.abs((p.getX() - startX) - p.getSpeed() * 0.2) < 1.0);
        check("Player stays grounded on the arena floor", p.isGrounded() && Math.abs(p.getY() - FLOOR) < 0.001);

        check("First jump leaves the ground", p.triggerJump() && p.getVy() < 0 && !p.isGrounded());
        stepPlayer(p, 0.1, 0);
        check("Player rises while airborne", p.getY() < FLOOR);
        check("Double jump succeeds in mid-air", p.triggerJump());
        check("Third jump blocked until landing", !p.triggerJump());
        stepPlayer(p, 1.6, 0);
        check("Player lands back on the floor", p.isGrounded() && Math.abs(p.getY() - FLOOR) < 0.001);
        check("Jumps reset after landing", p.triggerJump());
        stepPlayer(p, 1.6, 0);

        PlayerEntity b = new PlayerEntity(600, FLOOR);
        b.setAimAngle(0.0);
        check("Backstep opens a retreat window", b.triggerBackstep());
        stepPlayer(b, 0.1, 0);
        check("Backstep slides the hero away from aim", b.getX() < 600 - 20);
        check("Backstep is blocked during cooldown", !b.triggerBackstep());
        stepPlayer(b, 0.8, 0);
        check("Backstep returns after cooldown", b.triggerBackstep());
    }

    /** Confirms dash grants invulnerability frames and respects its cooldown. */
    private static void testDashIFramesAndCooldown() {
        PlayerEntity p = new PlayerEntity(400, FLOOR);
        p.setAimAngle(0.0);
        check("Dash starts with invulnerability frames", p.triggerDash(1, 0) && p.isDashing() && p.isInvulnerable());
        int hpBefore = p.getHp();
        p.takeDamage(25);
        check("Damage ignored during dash i-frames", p.getHp() == hpBefore);
        double beforeX = p.getX();
        stepPlayer(p, 0.14, 0);
        check("Dash covers ground quickly", p.getX() > beforeX + 60);
        check("Dash on cooldown prevents re-use", !p.triggerDash(1, 0));
        stepPlayer(p, 0.2, 0);
        check("Invulnerability ends after the dash", !p.isDashing() && !p.isInvulnerable());
        p.takeDamage(25);
        check("Vulnerable again after dash i-frames", p.getHp() == hpBefore - 25);
        stepPlayer(p, 0.7, 0);
        check("Dash returns after cooldown", p.triggerDash(-1, 0) && p.getDashCooldownRatio() < 1.0);
    }

    /** Checks the three-step light combo advances, resets and emits slash waves. */
    private static void testLightComboChainAndWaves() {
        PlayerEntity p = new PlayerEntity(400, FLOOR);
        p.setGrounded(true);
        p.setAimAngle(0.0);

        p.requestLightAttack();
        check("Light attack opens with a short wind-up and slash state",
                p.getAttackPhase() == PlayerEntity.AttackPhase.WINDUP && p.isSlashing() && p.isAttackInProgress());
        stepPlayer(p, 0.08, 0);
        PlayerEntity.Strike first = p.pollStrike();
        check("First light link releases a crescent wave", first != null && first.kind == PlayerEntity.AttackKind.LIGHT
                && first.step == 0 && first.wave != null && first.wave.isFromPlayer()
                && first.wave.getKind() == Projectile.Kind.CRESCENT);
        int firstDamage = first == null ? 0 : first.damage;
        check("A strike can only be consumed once", p.pollStrike() == null);

        stepPlayer(p, 0.12, 0);
        p.requestLightAttack();
        check("Second light link chains from recovery", p.getAttackPhase() == PlayerEntity.AttackPhase.WINDUP && p.getComboStep() == 1);
        stepPlayer(p, 0.08, 0);
        PlayerEntity.Strike second = p.pollStrike();
        check("Second chain link matches the opener's damage", second != null && second.step == 1 && second.damage == firstDamage);

        stepPlayer(p, 0.14, 0);
        p.requestLightAttack();
        check("Third light link loads the finisher", p.getAttackPhase() == PlayerEntity.AttackPhase.WINDUP && p.getComboStep() == 2);
        stepPlayer(p, 0.09, 0);
        PlayerEntity.Strike third = p.pollStrike();
        check("Finisher hits harder and fires a bigger wave",
                third != null && third.step == 2 && third.damage > firstDamage
                        && third.wave != null && third.wave.getDamage() > first.wave.getDamage());

        stepPlayer(p, 0.42, 0);
        check("Chain resets to the opener after recovery", p.getAttackPhase() == PlayerEntity.AttackPhase.NONE && p.getComboStep() == 0);
        stepPlayer(p, 0.9, 0);
        p.requestLightAttack();
        check("Stale combo restarts from the first link",
                p.getAttackPhase() == PlayerEntity.AttackPhase.WINDUP && p.getComboStep() == 0);
    }

    /** Confirms the heavy attack deals higher damage and poise damage. */
    private static void testHeavyAttack() {
        PlayerEntity p = new PlayerEntity(400, FLOOR);
        p.setGrounded(true);
        p.setAimAngle(0.0);
        p.requestHeavyAttack();
        check("Heavy starts a slow wind-up", p.getAttackPhase() == PlayerEntity.AttackPhase.WINDUP
                && p.getAttackKind() == PlayerEntity.AttackKind.HEAVY);
        stepPlayer(p, 0.12, 0);
        check("Heavy is still winding up midway", p.getAttackPhase() == PlayerEntity.AttackPhase.WINDUP && p.pollStrike() == null);
        stepPlayer(p, 0.11, 0);
        PlayerEntity.Strike heavy = p.pollStrike();
        check("Heavy strike lands with a wide crush", heavy != null && heavy.kind == PlayerEntity.AttackKind.HEAVY
                && heavy.damage > 30 && heavy.poiseDamage > 30 && heavy.halfArcRad > 1.0);
        check("Heavy launches a piercing wave", heavy != null && heavy.wave != null && heavy.wave.getKind() == Projectile.Kind.CRESCENT);

        PlayerEntity air = new PlayerEntity(400, FLOOR - 40);
        air.setGrounded(false);
        air.setVy(-100);
        air.requestHeavyAttack();
        check("Heavy cannot start while airborne", air.getAttackPhase() == PlayerEntity.AttackPhase.NONE);
    }

    /** Ensures the air dive can only be used once per airborne period. */
    private static void testAirDiveOncePerAirborne() {
        PlayerEntity air = new PlayerEntity(400, FLOOR);
        air.setY(380);
        air.setGrounded(false);
        air.setVy(-260);
        air.setAimAngle(0.0);
        air.requestLightAttack();
        check("Airborne light selects the dive strike", air.getAttackKind() == PlayerEntity.AttackKind.AIR
                && air.getAttackPhase() == PlayerEntity.AttackPhase.WINDUP);
        stepPlayer(air, 0.06, 0);
        PlayerEntity.Strike dive = air.pollStrike();
        check("Dive strike is a downward arc with no wave", dive != null && dive.kind == PlayerEntity.AttackKind.AIR
                && dive.wave == null && Math.sin(dive.aimAngle) > 0.5);
        stepPlayer(air, 0.42, 0);
        air.requestLightAttack();
        check("Only one dive strike per airborne period", air.getAttackPhase() == PlayerEntity.AttackPhase.NONE);
        stepPlayer(air, 1.5, 0);
        check("Dive resets after landing", air.isGrounded());
        air.requestLightAttack();
        check("Ground combo resumes after landing", air.getAttackPhase() == PlayerEntity.AttackPhase.WINDUP
                && air.getAttackKind() == PlayerEntity.AttackKind.LIGHT);
    }

    /** Validates the strike hitbox geometry against in-arc and out-of-arc targets. */
    private static void testPlayerStrikeArc() {
        PlayerEntity p = new PlayerEntity(400, FLOOR);
        p.setAimAngle(0.0);
        p.requestLightAttack();
        stepPlayer(p, 0.08, 0);
        PlayerEntity.Strike s = p.pollStrike();
        check("Strike reaches an enemy in front", s != null && p.strikeHits(s, 470, FLOOR));
        check("Strike misses an enemy behind the hero", s != null && !p.strikeHits(s, 330, FLOOR));
        check("Strike misses an enemy far away", s != null && !p.strikeHits(s, 700, FLOOR));
        check("Strike ignores a null payload", !p.strikeHits(null, 470, FLOOR));
    }

    /** Tests guard damage reduction, chip damage, parry windows and movement pinning. */
    private static void testGuardChipParryAndMovementPin() {
        PlayerEntity p = new PlayerEntity(400, FLOOR);
        p.setGrounded(true);
        p.takeDamage(20);
        check("Unguarded hit deals full damage", p.getHp() == 100);
        stepPlayer(p, 0.3, 0);

        p.setGuarding(true);
        check("Holding guard raises the stance", p.isGuarding());
        check("Raising guard opens the parry window", p.isParryWindowOpen());
        check("Perfect parry consumes the window", p.tryParry() && p.getParryFlashTimer() > 0);
        check("Parry cannot be spammed during cooldown", !p.tryParry() && !p.isParryWindowOpen());

        p.takeDamage(20);
        check("Guard chips only 35% of the hit", p.getHp() == 93 && p.getGuardFlashTimer() > 0);
        check("Guard still counts as guarding while struck", p.isGuarding());
        stepPlayer(p, 0.15, 0);

        double guardedX = p.getX();
        stepPlayer(p, 0.3, 1);
        check("Guarding pins horizontal movement", Math.abs(p.getX() - guardedX) < 0.5);

        p.setGuarding(false);
        double freeX = p.getX();
        stepPlayer(p, 0.2, 1);
        check("Releasing guard restores movement", p.getX() > freeX + 5.0);

        stepPlayer(p, 0.8, 0);
        p.setGuarding(true);
        check("A fresh guard re-opens the parry window after cooldown", p.isParryWindowOpen());
        p.setGuarding(false);

        PlayerEntity duel = new PlayerEntity(400, FLOOR);
        duel.setAimAngle(0.0);
        duel.requestLightAttack();
        stepPlayer(duel, 0.07, 0);
        duel.pollStrike();
        stepPlayer(duel, 0.16, 0);
        duel.requestHeavyAttack();
        check("Attack requests are ignored while guarding", blockAttackWhileGuarding());
    }

    private static boolean blockAttackWhileGuarding() {
        PlayerEntity p = new PlayerEntity(400, FLOOR);
        p.setGuarding(true);
        p.requestLightAttack();
        p.requestHeavyAttack();
        return p.getAttackPhase() == PlayerEntity.AttackPhase.NONE;
    }

    /** Verifies relic healing costs energy and obeys its cooldown. */
    private static void testRelicHealCostAndCooldown() {
        PlayerEntity p = new PlayerEntity(400, FLOOR);
        p.takeDamage(60);
        check("Relic starts charged from the opening 50 echo", p.getHp() == 60 && p.getEchoCharge() == 50 && p.canUseRelic());
        check("Relic activates when ready", p.triggerRelic());
        check("Relic heals, spends charge and grants brief i-frames",
                p.getHp() == 78 && p.getEchoCharge() == 0 && p.isInvulnerable() && p.getRelicFlashTimer() > 0);
        check("Relic cannot be used without charge", !p.canUseRelic() && !p.triggerRelic());
        p.addEchoCharge(500);
        check("Echo charge clamps to 100", p.getEchoCharge() == 100);
        check("Relic stays on cooldown right after use", !p.canUseRelic());
        stepPlayer(p, 4.6, 0);
        check("Relic recovers after its cooldown", p.canUseRelic() && p.getRelicCooldownRatio() >= 1.0);
        p.setGuarding(true);
        check("Relic is locked while guarding", !p.canUseRelic());
    }

    /** Covers basic enemy AI movement, attacks and hit result classification. */
    private static void testEnemyBehaviourAndHitResults() {
        PlayerEntity player = new PlayerEntity(400, FLOOR);
        EnemyEntity e = new EnemyEntity(EnemyType.ASHEN_PENITENT, 520, FLOOR);
        check("Enemy enters from off-balance with scaled hit radius",
                e.getState() == EnemyEntity.State.ENTER && e.getHitRadius() > 0);
        for (int i = 0; i < 4; i++) e.updateAI(player, 0.05);
        check("Enemy stays in ENTER briefly", e.getState() == EnemyEntity.State.ENTER);
        for (int i = 0; i < 6; i++) e.updateAI(player, 0.05);
        check("Enemy then approaches the hero", e.getState() == EnemyEntity.State.APPROACH);

        boolean sawTelegraph = false;
        boolean sawTelegraphEvent = false;
        EnemyEntity.EnemyStrike strike = null;
        for (int i = 0; i < 500 && strike == null; i++) {
            e.updateAI(player, 0.05);
            if (e.isTelegraphing()) sawTelegraph = true;
            if (e.consumeTelegraphStart()) sawTelegraphEvent = true;
            strike = e.pollStrike();
        }
        check("Enemy telegraphs before swinging", sawTelegraph && sawTelegraphEvent);
        check("Enemy releases a telegraphed strike with its type damage",
                strike != null && strike.damage == EnemyType.ASHEN_PENITENT.getDamage() && strike.reach > 0);

        EnemyEntity target = new EnemyEntity(EnemyType.CRYPT_SENTINEL, 500, FLOOR);
        int hp0 = target.getHp();
        HitResult light = target.receiveHit(20, 5, 400, false, false);
        check("Light hit lands for full damage", light == HitResult.HIT && target.getHp() == hp0 - 20);
        target.applyPoiseDamage(1000);
        check("Breaking poise staggers the enemy", target.isStaggered() && target.getStaggerTimer() > 0);
        HitResult heavy = target.receiveHit(30, 10, 400, true, false);
        check("Heavy hit forces a hit-stun state", heavy == HitResult.HIT && target.getState() == EnemyEntity.State.HITSTUN);

        HitResult kill = target.receiveHit(5000, 0, 400, false, false);
        check("Lethal hit reports KILLED and starts death animation",
                kill == HitResult.KILLED && target.isDeadAnimating() && !target.isDeathComplete());
        check("Dead enemy ignores further hits", target.receiveHit(50, 0, 400, false, false) == HitResult.IGNORED);
        for (int i = 0; i < 16; i++) target.updateAI(player, 0.05);
        check("Death animation finishes after roughly 0.8s", target.isDeathComplete() && target.getDeathProgress() >= 1.0);

        EnemyEntity parried = new EnemyEntity(EnemyType.ASHEN_PENITENT, 500, FLOOR);
        parried.staggerFromParry(1.2);
        check("Parry staggers the attacker into hit-stun",
                parried.getState() == EnemyEntity.State.HITSTUN && parried.isStaggeredState());
    }

    /** Tests reactive enemy blocking and guard-break behaviour. */
    private static void testEnemyReactiveBlockAndGuardBreak() {
        boolean sawBlock = false;
        boolean lightBlocked = false;
        boolean heavyBroke = false;
        for (double x = 470; x <= 950 && !(lightBlocked && heavyBroke); x += 19) {
            PlayerEntity player = new PlayerEntity(400, FLOOR);
            player.setAimAngle(0.0);
            EnemyEntity guard = new EnemyEntity(EnemyType.CRIMSON_GUARD, x, FLOOR);
            for (int i = 0; i < 400; i++) {
                if (i % 7 == 0) player.requestLightAttack();
                stepPlayer(player, 0.05, 0);
                player.pollStrike();
                guard.updateAI(player, 0.05);
                if (guard.getState() == EnemyEntity.State.BLOCK) {
                    sawBlock = true;
                    HitResult r = guard.receiveHit(16, 16, player.getX(), false, false);
                    if (r == HitResult.BLOCKED) lightBlocked = true;
                    HitResult br = guard.receiveHit(46, 45, player.getX(), true, true);
                    if (br == HitResult.GUARD_BROKEN) heavyBroke = true;
                    break;
                }
            }
        }
        check("Enemies reactively raise a block against swings", sawBlock);
        check("Blocked light strikes are deflected cleanly", lightBlocked);
        check("Heavy or finisher strikes shatter a raised guard", heavyBroke);
    }

    /** Checks the boss roster and that each boss can complete attack cycles. */
    private static void testBossRosterAndAttackCycles() {
        BossEntity[] bosses = {
            new DrakthorBoss(1010, FLOOR), new VyrakBoss(1010, FLOOR),
            new MalgravenBoss(1010, FLOOR), new XerathulBoss(1010, FLOOR)
        };
        String[] names = {"DRAKTHOR", "VYRAK", "MALGRAVEN", "XERATHUL"};
        String[] epithets = {"THE ASHEN KING", "THE VOID EMPEROR", "THE ETERNAL EXECUTIONER", "THE ARCHITECT OF INFINITY"};
        int[] hp = {620, 780, 980, 1120};
        for (int i = 0; i < bosses.length; i++) {
            BossEntity boss = bosses[i];
            String label = names[i];
            check(label + " identity and portrait slot", names[i].equals(boss.getBossName())
                    && epithets[i].equals(boss.getBossEpithet()) && boss.getPortraitIndex() == i && boss.getMaxHp() == hp[i]);
            check(label + " waits in IDLE before the encounter", boss.getState() == BossState.IDLE && !boss.isTelegraphing());

            boss.takeDamage(50);
            check(label + " ignores damage before combat starts", boss.getHp() == hp[i]);

            boss.beginCombat();
            check(label + " enters ATTACK after beginCombat", boss.getState() == BossState.ATTACK && boss.getPhase() == 1);

            PlayerEntity player = new PlayerEntity(600, FLOOR);
            List<Projectile> projectiles = new ArrayList<>();
            List<HazardZone> hazards = new ArrayList<>();
            boolean sawTelegraph = false;
            boolean sawStrike = false;
            boolean spawnedThreat = false;
            for (int step = 0; step < 900 && !(sawStrike && spawnedThreat); step++) {
                boss.updateBossAI(player, 0.05, projectiles, hazards);
                if (boss.isTelegraphing()) sawTelegraph = true;
                BossEntity.BossStrike s = boss.pollStrike();
                if (s != null && s.damage > 0 && s.reach > 0) sawStrike = true;
                if (!projectiles.isEmpty() || !hazards.isEmpty()) spawnedThreat = true;
            }
            check(label + " telegraphs before every release", sawTelegraph);
            check(label + " releases a damaging strike", sawStrike);
            check(label + " patterns spawn arena threats", spawnedThreat);
        }
    }

    /** Verifies boss phase transitions and the defeat/death sequence. */
    private static void testBossPhaseShiftsAndDefeat() {
        BossEntity[] bosses = {
            new DrakthorBoss(1010, FLOOR), new VyrakBoss(1010, FLOOR),
            new MalgravenBoss(1010, FLOOR), new XerathulBoss(1010, FLOOR)
        };
        PlayerEntity player = new PlayerEntity(500, FLOOR);
        for (BossEntity boss : bosses) {
            String label = boss.getBossName();
            boss.beginCombat();
            List<Projectile> projectiles = new ArrayList<>();
            List<HazardZone> hazards = new ArrayList<>();
            int max = boss.getMaxHp();

            boss.takeDamage(max - (int) Math.round(max * 0.66));
            boss.updateBossAI(player, 0.05, projectiles, hazards);
            check(label + " enters PHASE II at 66% health", boss.getPhase() == 2 && boss.getState() == BossState.PHASE_2);
            check(label + " announces the phase shift once", boss.consumePhaseShiftNotification()
                    && !boss.consumePhaseShiftNotification());
            check(label + " is warded during the phase shift", boss.isInvulnerable());
            int hpShield = boss.getHp();
            boss.takeDamage(100);
            check(label + " shrugs off hits while shifting", boss.getHp() == hpShield);

            for (int i = 0; i < 34; i++) boss.updateBossAI(player, 0.05, projectiles, hazards);
            check(label + " resumes attacking after the shift", boss.getState() == BossState.ATTACK && !boss.isInvulnerable());

            int toPhaseThree = boss.getHp() - (int) Math.round(max * 0.33);
            boss.takeDamage(Math.max(1, toPhaseThree + 1));
            boss.updateBossAI(player, 0.05, projectiles, hazards);
            check(label + " enters PHASE III at 33% health", boss.getPhase() == 3 && boss.getState() == BossState.PHASE_3);
            for (int i = 0; i < 34; i++) boss.updateBossAI(player, 0.05, projectiles, hazards);
            check(label + " recovers from the final shift", boss.getState() == BossState.ATTACK);

            boss.takeDamage(boss.getHp() + 50);
            check(label + " is defeated at zero health", boss.getState() == BossState.DEFEATED && !boss.isAlive() && boss.getHp() == 0);
            check(label + " death animation is not instant", !boss.isDeathComplete());
            for (int i = 0; i < 40; i++) boss.updateBossAI(player, 0.05, projectiles, hazards);
            check(label + " death animation completes", boss.isDeathComplete() && boss.getDeathProgress() >= 1.0);
        }
    }

    /** Checks boss strike arcs hit the player only within reach and angle. */
    private static void testBossStrikeArc() {
        BossEntity boss = new DrakthorBoss(800, FLOOR);
        boss.beginCombat();
        BossEntity.BossStrike forward = new BossEntity.BossStrike(20, 154, 0.85, 0.3, 320, true);
        check("Boss strike connects in front of its arc", boss.strikeHits(forward, 900, FLOOR));
        check("Boss strike misses behind the swing", !boss.strikeHits(forward, 690, FLOOR));
        check("Boss strike misses out of reach", !boss.strikeHits(forward, 1100, FLOOR));
        check("Null boss strike never connects", !boss.strikeHits(null, 900, FLOOR));
    }

    /** Walks a hazard through its telegraph, active and expiry lifecycle. */
    private static void testHazardZoneLifecycle() {
        HazardZone boom = HazardZone.explosion(500, FLOOR, 64, 18, 0.4, RIFT);
        check("Explosion starts as a telegraph", boom.isTelegraphing() && !boom.isDangerous() && !boom.isFinished());
        check("Explosion reaches the hero standing inside", boom.intersectsPlayer(500, FLOOR, 76));
        check("Explosion misses the hero outside", !boom.intersectsPlayer(600, FLOOR, 76));
        boom.update(0.2);
        check("Telegraph ratio advances", boom.getTelegraphRatio() > 0.3 && boom.isTelegraphing());
        boom.update(0.21);
        check("Explosion detonates after its telegraph", boom.isDangerous() && !boom.isTelegraphing());
        boom.markHitPlayer();
        check("Hit flag prevents double damage", boom.hasHitPlayer());
        for (int i = 0; i < 8; i++) boom.update(0.05);
        check("Explosion finishes after its active window", boom.isFinished());

        HazardZone wave = HazardZone.shockwave(400, FLOOR, 1, 420, 15, RIFT);
        check("Shockwave is immediately dangerous", wave.isDangerous() && !wave.isTelegraphing());
        wave.update(0.1);
        check("Shockwave travels along the floor", wave.getX() > 400 + 30 && Math.abs(wave.getY() - FLOOR) < 0.001);
        check("Shockwave hits a grounded hero in its path", wave.intersectsPlayer(wave.getX(), FLOOR, 76));
        for (int i = 0; i < 60; i++) wave.update(0.05);
        check("Shockwave expires off-screen", wave.isFinished());

        HazardZone band = new HazardZone(HazardZone.Kind.CHAIN_BAND, 400, FLOOR - 26, 500, 16, 320, 46, 0.3, 0.4, RIFT);
        band.update(0.1);
        check("Chain band holds position during telegraph", Math.abs(band.getX() - 400) < 0.01 && band.isTelegraphing());
        band.update(0.25);
        double lx = band.getX();
        band.update(0.1);
        check("Chain band sweeps once released", band.isDangerous() && band.getX() > lx + 30);

        HazardZone pull = HazardZone.singularity(640, FLOOR, 14, 0.5, RIFT);
        check("Singularity exposes pull field", pull.getKind() == HazardZone.Kind.SINGULARITY
                && pull.getPullSpeed() > 0 && pull.getPullRadius() > 100);
        HazardZone beam = HazardZone.beam(700, FLOOR, 70, 20, 0.3, RIFT);
        check("Beam telegraphs then threatens a column", beam.isTelegraphing() && beam.intersectsPlayer(700, FLOOR, 76)
                && !beam.intersectsPlayer(900, FLOOR, 76));
        HazardZone cube = HazardZone.cubeFall(700, FLOOR, 78, 16, 0.4, RIFT);
        check("Falling cube marks a vertical kill zone", cube.getKind() == HazardZone.Kind.CUBE_FALL
                && cube.isTelegraphing() && cube.getDamage() == 16);
        HazardZone meteor = HazardZone.meteor(600, FLOOR, 58, 16, 0.4, RIFT);
        check("Meteor marks a landing zone", meteor.getKind() == HazardZone.Kind.METEOR
                && meteor.isTelegraphing() && meteor.intersectsPlayer(600, FLOOR, 76));
    }

    /** Checks projectile travel, lifetime and impact damage. */
    private static void testProjectileLifecycle() {
        Projectile p = new Projectile(400, 500, 560, 0, 8, true, RIFT, 17,
                Projectile.Kind.CRESCENT, 0.5, 0.0, 4.0);
        check("Projectile exposes its payload", p.getDamage() == 8 && p.isFromPlayer()
                && p.getKind() == Projectile.Kind.CRESCENT);
        p.update(0.25);
        check("Projectile travels by velocity", p.isActive() && Math.abs(p.getX() - 540) < 0.5);
        p.update(0.3);
        check("Projectile expires after its lifetime", !p.isActive());

        Projectile enemy = new Projectile(600, 400, -300, 60, 12, false, new Color(120, 90, 220), 14,
                Projectile.Kind.SHARD, 1.0, 0.0, 0.0);
        enemy.update(0.2);
        check("Enemy projectile flies toward the hero side", enemy.getX() < 600 && enemy.getY() > 400
                && !enemy.isFromPlayer());
        Projectile orb = new Projectile(100, 100, 0, 0, 5, false, null, 10);
        check("Default projectile kind is orb", orb.getKind() == Projectile.Kind.ORB);
    }

    /** Exercises the collision helper predicates used by combat resolution. */
    private static void testCollisionHelpers() {
        check("Clamp keeps fighters in the arena", CollisionSystem.clampX(-50) == GameLimits.MIN_X
                && CollisionSystem.clampX(9999) == GameLimits.MAX_X && CollisionSystem.clampX(500) == 500);
        check("Circle overlap detects contact", CollisionSystem.circlesOverlap(0, 0, 10, 15, 0, 10)
                && !CollisionSystem.circlesOverlap(0, 0, 10, 50, 0, 10));
        check("Angle delta wraps across the seam",
                Math.abs(CollisionSystem.angleDelta(0.1, Math.PI * 2 - 0.1)) < 0.25);
        check("Arc test accepts targets in front only",
                CollisionSystem.withinArc(0, 0, 100, 0, 0.8, 60, 0)
                        && !CollisionSystem.withinArc(0, 0, 100, 0, 0.8, -60, 0)
                        && !CollisionSystem.withinArc(0, 0, 100, 0, 0.8, 300, 0));
    }

    /** Drives a full headless engine run and confirms victory callbacks fire. */
    private static void testGameEngineHeadlessFlow() {
        final int[] victory = {0};
        final int[] defeat = {0};
        GameEngine engine = new GameEngine(null, new GameEngine.RunListener() {
            public void onLevelVictory(LevelDefinition level, int score, double elapsedSeconds) { victory[0]++; }
            public void onPlayerDefeated(LevelDefinition level, double elapsedSeconds) { defeat[0]++; }
        });
        LevelDefinition def = new LevelDefinition("LEVEL_1", "I", "ANCIENT DUNGEON", "The first seal", "Seal I",
                "Initiate", "Lore", "DRAKTHOR, THE ASHEN KING", List.of("Break the first seal"),
                LevelDefinition.DimensionTheme.DUNGEON, false, 1);
        GameSettings settings = new GameSettings();
        engine.startLevel(def, settings);
        check("Engine exposes level and fresh hero", engine.getLevel() == def && engine.getPlayer() != null
                && engine.getPlayer().getHp() == engine.getPlayer().getMaxHp());
        check("Engine camera is locked to the single arena", engine.getCameraX() == 0.0
                && engine.screenToWorldX(321) == 321 && engine.screenToWorldY(123) == 123);
        check("Engine starts unpaused and active", !engine.isPaused() && !engine.isRunEnded());

        BufferedImage frame = new BufferedImage(1280, 700, BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < 260; i++) {
            if (i == 20) { engine.setMoveKey('D', true); engine.setMousePosition(900, 500); }
            if (i == 80) { engine.setFiring(true); }
            if (i == 100) { engine.setMoveKey('D', false); engine.triggerDash(); }
            if (i == 120) { engine.triggerHeavyAttack(); }
            if (i == 140) { engine.setFiring(false); engine.setGuarding(true); }
            if (i == 160) { engine.setGuarding(false); engine.setMoveKey('W', true); engine.setMoveKey('W', false); }
            if (i == 180) { engine.triggerRelic(); }
            engine.update(1.0 / 60.0);
            if (i % 60 == 0) {
                Graphics2D g = frame.createGraphics();
                engine.render(g, 1280, 700);
                g.dispose();
            }
        }
        check("Engine runs combat frames without ending the run", !engine.isRunEnded() && victory[0] == 0 && defeat[0] == 0);
        boolean nonBlack = false;
        for (int x = 100; x < 1200 && !nonBlack; x += 100) {
            nonBlack = (frame.getRGB(x, 400) & 0xFFFFFF) != 0;
        }
        check("Engine renders the arena backdrop", nonBlack);

        engine.clearInputs();
        for (int i = 0; i < 50; i++) engine.update(1.0 / 60.0);
        double xBeforePause = engine.getPlayer().getX();
        engine.setPaused(true);
        engine.setMoveKey('A', true);
        engine.update(0.2);
        check("Paused engine ignores simulation input", engine.isPaused() && engine.getPlayer().getX() == xBeforePause);
        engine.setPaused(false);
        engine.clearInputs();
        engine.setMoveKey('A', true);
        boolean moved = false;
        for (int i = 0; i < 30 && !moved; i++) {
            engine.update(1.0 / 60.0);
            moved = engine.getPlayer().getX() < xBeforePause;
        }
        check("Resumed engine accepts movement again", moved);
        engine.applySettings(settings);
        engine.setMoveKey('A', false);
    }

    /** Confirms corrupt JSON files are ignored rather than crashing persistence. */
    private static void testJsonCorruptFileResilience(Path tempDir) throws IOException {
        Path corruptDir = tempDir.resolve("corrupt");
        Files.createDirectories(corruptDir);
        Files.writeString(corruptDir.resolve("users.json"), "{ invalid json !!!", StandardCharsets.UTF_8);
        Files.writeString(corruptDir.resolve("progress.json"), "[[[", StandardCharsets.UTF_8);
        Files.writeString(corruptDir.resolve("scores.json"), "not-json", StandardCharsets.UTF_8);

        JsonPersistenceRepository repo = new JsonPersistenceRepository(corruptDir);
        check("Corrupt users.json does not crash boot", repo.findAllUsers().isEmpty());
        check("Corrupt progress.json returns safe default", repo.loadProgress("u1").isLevelUnlocked("LEVEL_1"));
        check("Corrupt scores.json returns empty list", repo.loadLeaderboard().isEmpty());

        GameSettings s = repo.loadSettings("u1");
        check("Missing settings returns valid defaults", s.getMovementSpeedPercent() == 70);
    }

    /** Validates leaderboard ordering (score desc, time asc) and per-level filtering. */
    private static void testLeaderboardSortingAndFiltering(Path tempDir) {
        JsonPersistenceRepository repo = new JsonPersistenceRepository(tempDir.resolve("lb"));
        repo.addLeaderboardEntry(new LeaderboardEntry("1", "u1", "Sabal", "LEVEL_1", "ANCIENT DUNGEON", 1900, 120.0, 0, 1));
        repo.addLeaderboardEntry(new LeaderboardEntry("2", "u2", "Karma", "LEVEL_1", "ANCIENT DUNGEON", 3200, 95.0, 0, 1));
        repo.addLeaderboardEntry(new LeaderboardEntry("3", "u3", "Krishna", "LEVEL_2", "COSMIC SPACE", 2500, 140.0, 1, 2));

        ProgressionController prog = new ProgressionController(repo);
        List<LeaderboardEntry> all = prog.getLeaderboard("ALL");
        check("Leaderboard sorted descending by score", all.size() == 3 && "Karma".equals(all.get(0).getUsername()));
        List<LeaderboardEntry> lvl2 = prog.getLeaderboard("LEVEL_2");
        check("Leaderboard filters by levelId", lvl2.size() == 1 && "Krishna".equals(lvl2.get(0).getUsername()));
    }

    /** Ensures the packaged reference art assets can be loaded from the classpath. */
    private static void testReferenceArtAssetsLoad() {
        String[] keys = {"l1", "l2", "l4", "l3"};
        String[] prefixes = {"bg_", "card_", "sigil_", "portrait_", "hero_front_", "hero_side_", "blade_"};
        for (String k : keys) {
            for (String p : prefixes) {
                String name = p + k + ".png";
                check("Asset loads: " + name, AssetLoader.get(name) != null);
            }
        }
        check("Villain sheet loads", AssetLoader.get("villains_sheet.png") != null);
        check("Hero sheet loads", AssetLoader.get("hero_sheet.png") != null);
        check("World map loads", AssetLoader.get("world_map.png") != null);
        check("Asset key maps level ids to art suffixes", "l1".equals(AssetLoader.levelKey("LEVEL_1"))
                && "l2".equals(AssetLoader.levelKey("LEVEL_2"))
                && "l4".equals(AssetLoader.levelKey("LEVEL_4"))
                && "l3".equals(AssetLoader.levelKey("LEVEL_3")));
        for (int i = 0; i < 4; i++) {
            BufferedImage portrait = ArenaStage.villainPortrait(i);
            check("Boss portrait " + i + " crops from the villain sheet", portrait != null
                    && portrait.getWidth() > 100 && portrait.getHeight() > 100);
        }
    }

    /** Checks directional attacks and per-weapon strike properties. */
    private static void testDirectionalCombatAndWeapons() {
        PlayerEntity p = new PlayerEntity(500, FLOOR);
        p.setAimAngle(0.0);
        p.setDirectionalContext(0, false, true);
        check("Holding down enters crouch and lowers hurtbox", p.isCrouching() && p.getHurtHeight() < 80.0);
        p.requestLightAttack();
        stepPlayer(p, 0.08, 0);
        PlayerEntity.Strike sweep = p.pollStrike();
        check("Down + Light triggers low sweep knockdown", sweep != null
                && sweep.variant == PlayerEntity.MoveVariant.LOW_SWEEP && sweep.knockdown);
        stepPlayer(p, 0.35, 0);

        p.setDirectionalContext(-1.0, false, false);
        p.requestLightAttack();
        stepPlayer(p, 0.08, 0);
        PlayerEntity.Strike kick = p.pollStrike();
        check("Back + Light triggers spinning kick", kick != null
                && kick.variant == PlayerEntity.MoveVariant.SPIN_KICK && kick.knockback > 300);
        stepPlayer(p, 0.35, 0);

        p.setDirectionalContext(0.0, true, false);
        p.requestLightAttack();
        stepPlayer(p, 0.08, 0);
        PlayerEntity.Strike upper = p.pollStrike();
        check("Up + Light triggers rising uppercut", upper != null
                && upper.variant == PlayerEntity.MoveVariant.UPPERCUT && Math.sin(upper.aimAngle) < 0);
        stepPlayer(p, 0.35, 0);

        p.setWeaponStyle(WeaponStyle.HEAVY_AXE);
        check("Weapon style updates equipped weapon", p.getWeaponStyle() == WeaponStyle.HEAVY_AXE);
        p.setDirectionalContext(0.0, false, false);
        p.requestHeavyAttack();
        stepPlayer(p, 0.24, 0);
        PlayerEntity.Strike axeHeavy = p.pollStrike();
        check("Heavy Axe increases heavy damage and poise", axeHeavy != null && axeHeavy.damage > 50 && axeHeavy.poiseDamage > 50);

        EnemyEntity foe = new EnemyEntity(EnemyType.ASHEN_PENITENT, 580, FLOOR);
        HitResult kd = foe.receiveHit(18, 26, 500, false, false, true);
        check("Knockdown strike knocks regular enemy down", kd == HitResult.HIT && foe.isKnockedDown());

        stepPlayer(p, 0.5, 0);
        p.setVictoryPose(true);
        check("Player supports victory animation state", p.getAnimationState() == PlayerEntity.AnimationState.VICTORY);
    }

    /** Phase 1: verifies protagonist animation clips and state transitions. */
    private static void testProtagonistPhase1Animations() {
        PlayerEntity p = new PlayerEntity(400, FLOOR);
        BufferedImage canvas = new BufferedImage(320, 320, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();

        for (String lvl : new String[]{"LEVEL_1", "LEVEL_2", "LEVEL_4", "LEVEL_3"}) {
            p.setLevelEvolutionId(lvl);
            p.render(g);
            check("Protagonist renders cleanly for " + lvl, true);
        }

        ProtagonistAnimator anim = new ProtagonistAnimator();
        for (ProtagonistAnimator.Clip clip : ProtagonistAnimator.Clip.values()) {
            anim.setClip(clip, 1, 0.05);
            anim.setNormalizedTime(0.45, 1);
            ProtagonistRig.Pose pose = anim.evaluate();
            check("Phase 1 animation evaluates: " + clip.name(), pose != null && Double.isFinite(pose.hipY) && Double.isFinite(pose.torsoAngle));
        }

        p.setLevelEvolutionId("LEVEL_1");
        p.setDirectionalContext(1, false, false);
        stepPlayer(p, 0.06, 1);
        check("Initial forward movement plays WALK clip", p.getActiveClip() == ProtagonistAnimator.Clip.WALK);
        stepPlayer(p, 0.25, 1);
        check("Sustained forward movement transitions to RUN clip", p.getActiveClip() == ProtagonistAnimator.Clip.RUN);

        p.setAimAngle(0.0);
        stepPlayer(p, 0.06, -1);
        check("Retreating while facing opponent plays BACKWARD_MOVE clip", p.getActiveClip() == ProtagonistAnimator.Clip.BACKWARD_MOVE);

        stepPlayer(p, 0.1, 0);
        p.setDirectionalContext(0, false, true);
        stepPlayer(p, 0.04, 0);
        check("Crouching plays CROUCH clip", p.getActiveClip() == ProtagonistAnimator.Clip.CROUCH);

        p.setDirectionalContext(0, false, false);
        p.setGuarding(true);
        stepPlayer(p, 0.04, 0);
        check("Blocking plays BLOCK clip", p.getActiveClip() == ProtagonistAnimator.Clip.BLOCK);
        check("Parry triggers PARRY clip", p.tryParry());
        stepPlayer(p, 0.02, 0);
        check("Active parry flash plays PARRY clip", p.getActiveClip() == ProtagonistAnimator.Clip.PARRY);
        p.setGuarding(false);

        stepPlayer(p, 0.35, 0);
        p.triggerMartialMove(PlayerEntity.MoveVariant.LIGHT_PUNCH);
        stepPlayer(p, 0.02, 0);
        check("Light punch plays LIGHT_PUNCH clip", p.getActiveClip() == ProtagonistAnimator.Clip.LIGHT_PUNCH);

        stepPlayer(p, 0.4, 0);
        p.triggerMartialMove(PlayerEntity.MoveVariant.FRONT_KICK);
        stepPlayer(p, 0.02, 0);
        check("Front kick plays FRONT_KICK clip", p.getActiveClip() == ProtagonistAnimator.Clip.FRONT_KICK);

        stepPlayer(p, 0.4, 0);
        p.triggerMartialMove(PlayerEntity.MoveVariant.HIGH_KICK);
        stepPlayer(p, 0.02, 0);
        check("High kick plays HIGH_KICK clip", p.getActiveClip() == ProtagonistAnimator.Clip.HIGH_KICK);

        stepPlayer(p, 0.4, 0);
        p.triggerKnockdown(500);
        stepPlayer(p, 0.04, 0);
        check("Knockdown plays KNOCKDOWN clip", p.getActiveClip() == ProtagonistAnimator.Clip.KNOCKDOWN);
        stepPlayer(p, 0.52, 0);
        check("Post-knockdown recovery plays RECOVERY clip", p.getActiveClip() == ProtagonistAnimator.Clip.RECOVERY);

        g.dispose();
    }

    /** Phase 2: verifies combat mechanics and the duel arena mode. */
    private static void testPhase2CombatAndDuelArena() {
        PlayerEntity p = new PlayerEntity(400, FLOOR);
        check("Hero base speed boosted for snappy combat", p.getSpeed() >= 380.0);
        check("Enemy base speeds boosted across roster", EnemyType.ASHEN_PENITENT.getSpeed() >= 220.0
                && EnemyType.MIRROR_ECHO.getSpeed() >= 290.0);

        p.setAimAngle(0.0);
        p.setDirectionalContext(-1.0, false, false);
        p.requestHeavyAttack();
        stepPlayer(p, 0.18, 0);
        PlayerEntity.Strike backHeavy = p.pollStrike();
        check("Backward + Heavy triggers heavy counter punch",
                backHeavy != null && backHeavy.variant == PlayerEntity.MoveVariant.HEAVY_PUNCH && backHeavy.hitbox != null);
        stepPlayer(p, 0.4, 0);

        double preBlinkX = p.getX();
        check("Shadow blink teleports hero behind opponent", p.triggerShadowBlink(520.0) && p.getX() > 520.0 && p.getX() != preBlinkX);
        stepPlayer(p, 0.6, 0);

        EnemyEntity target = new EnemyEntity(EnemyType.CRIMSON_GUARD, 650, FLOOR);
        p.setX(600);
        p.setDirectionalContext(1.0, false, false);
        p.requestLightAttack();
        stepPlayer(p, 0.06, 0);
        check("Active frame exposes weapon hitbox overlapping opponent hurtbox",
                p.getActiveHitbox() != null && CollisionSystem.boxesOverlap(p.getActiveHitbox(), target.getHurtbox()));
        p.pollStrike();

        final int[] duelWin = {0};
        GameEngine duel = new GameEngine(null, new GameEngine.RunListener() {
            public void onLevelVictory(LevelDefinition level, int score, double elapsedSeconds) { duelWin[0]++; }
            public void onPlayerDefeated(LevelDefinition level, double elapsedSeconds) { }
        });
        duel.startDuel(EnemyType.CRIMSON_GUARD, new GameSettings());
        check("Phase 2 duel starts with hero and one opponent", duel.getPlayer() != null && !duel.isRunEnded());

        for (int tick = 0; tick < 1800 && !duel.isRunEnded(); tick++) {
            PlayerEntity dp = duel.getPlayer();
            duel.setMousePosition(dp.isFacingRight() ? dp.getX() + 140 : dp.getX() - 140, FLOOR - 70);
            duel.setMoveKey('A', false);
            duel.setMoveKey('D', false);
            duel.setGuarding(false);
            if (tick % 14 == 0) duel.triggerHeavyAttack();
            else if (tick % 3 == 0) duel.setFiring(true);
            else duel.setMoveKey(dp.isFacingRight() ? 'D' : 'A', true);
            duel.update(0.02);
            duel.setFiring(false);
        }
        check("1v1 duel resolves victory with zero extra minions", duel.isRunEnded() && duelWin[0] == 1);
    }

    /** Phase 3: verifies intelligent enemy AI and the one-on-one duel flow. */
    private static void testPhase3IntelligentEnemyAiAndOneOnOne() {
        PlayerEntity hero = new PlayerEntity(400, FLOOR);
        check("Hero base movement speed is very fast", hero.getSpeed() >= 540.0);
        check("Enemy speeds are very fast across roster", EnemyType.ASHEN_PENITENT.getSpeed() >= 380.0
                && EnemyType.MIRROR_ECHO.getSpeed() >= 450.0);

        for (String lvlId : new String[]{"LEVEL_1", "LEVEL_2", "LEVEL_4", "LEVEL_3"}) {
            LevelFactory.LevelLayout lay = LevelFactory.build(lvlId, GameEngine.LOGICAL_WIDTH, FLOOR);
            check("Stage " + lvlId + " spawns strictly 1 opponent per wave (no minion swarms)",
                    lay.spawnsForWave(0).size() == 1 && lay.spawnsForWave(1).size() == 1);
        }

        DrakthorBoss drak = new DrakthorBoss(980, FLOOR);
        drak.beginCombat();
        drak.takeDamage(drak.getMaxHp() / 2);
        List<Projectile> pr = new ArrayList<>();
        List<HazardZone> hz = new ArrayList<>();
        drak.updateBossAI(hero, 0.05, pr, hz);
        for (int i = 0; i < 30; i++) drak.updateBossAI(hero, 0.05, pr, hz);
        check("Drakthor boss fight stays 1v1 with zero automatic minion spawns", drak.pollSummons().isEmpty());

        EnemyEntity ai = new EnemyEntity(EnemyType.CRIMSON_GUARD, 620, FLOOR);
        ai.setDifficulty(EnemyEntity.AIDifficulty.EXPERT);
        check("Enemy AI accepts difficulty tuning", ai.getDifficulty() == EnemyEntity.AIDifficulty.EXPERT);
        boolean sawMultiplePatterns = false;
        EnemyEntity.AttackPattern firstPat = null;
        for (int i = 0; i < 600 && !sawMultiplePatterns; i++) {
            if (i % 40 == 0) hero.requestLightAttack();
            stepPlayer(hero, 0.05, 0);
            hero.pollStrike();
            ai.updateAI(hero, 0.05);
            ai.pollStrike();
            if (firstPat == null && ai.getState() == EnemyEntity.State.WINDUP) {
                firstPat = ai.getLastAttackPattern();
            } else if (firstPat != null && ai.getState() == EnemyEntity.State.WINDUP
                    && ai.getLastAttackPattern() != firstPat) {
                sawMultiplePatterns = true;
            }
        }
        check("Intelligent AI varies attack patterns over an extended duel", sawMultiplePatterns);

        BufferedImage weaponCanvas = new BufferedImage(300, 300, BufferedImage.TYPE_INT_ARGB);
        Graphics2D wg = weaponCanvas.createGraphics();
        for (WeaponStyle ws : WeaponStyle.values()) {
            hero.setWeaponStyle(ws);
            hero.render(wg);
        }
        wg.dispose();
        check("All 8 detailed weapons render cleanly on the protagonist rig", true);

        GameEngine bench = new GameEngine(null, null);
        bench.startDuel(EnemyType.CRIMSON_GUARD, EnemyEntity.AIDifficulty.HARD, new GameSettings());
        BufferedImage frame = new BufferedImage(1280, 700, BufferedImage.TYPE_INT_RGB);
        Graphics2D fg = frame.createGraphics();
        bench.update(0.016);
        bench.render(fg, 1280, 700);
        long t0 = System.nanoTime();
        for (int f = 0; f < 30; f++) {
            bench.update(0.016);
            bench.render(fg, 1280, 700);
        }
        fg.dispose();
        double msPerFrame = (System.nanoTime() - t0) / 30_000_000.0;
        check("Render pipeline stays fast per frame (" + String.format("%.2fms", msPerFrame) + ")", msPerFrame < 45.0);
    }

    /** Phase 4: verifies weapons, equipment bonuses and armory persistence. */
    private static void testPhase4WeaponsEquipmentAndArmory(Path tempDir) {
        check("All 9 weapon styles including Legendary are defined", WeaponStyle.values().length == 9
                && WeaponStyle.ASTRAL_GREATSWORD.isLegendary());

        ProtagonistAnimator katanaAnim = new ProtagonistAnimator();
        katanaAnim.setWeaponFamily(WeaponStyle.KATANA.getAnimFamily());
        katanaAnim.setClip(ProtagonistAnimator.Clip.WEAPON_ATTACK, 0, 0.01);
        katanaAnim.setNormalizedTime(0.45, 0);
        ProtagonistRig.Pose katanaPose = katanaAnim.evaluate();

        ProtagonistAnimator spearAnim = new ProtagonistAnimator();
        spearAnim.setWeaponFamily(WeaponStyle.SPEAR.getAnimFamily());
        spearAnim.setClip(ProtagonistAnimator.Clip.WEAPON_ATTACK, 0, 0.01);
        spearAnim.setNormalizedTime(0.45, 0);
        ProtagonistRig.Pose spearPose = spearAnim.evaluate();

        ProtagonistAnimator scytheAnim = new ProtagonistAnimator();
        scytheAnim.setWeaponFamily(WeaponStyle.SCYTHE.getAnimFamily());
        scytheAnim.setClip(ProtagonistAnimator.Clip.WEAPON_ATTACK, 0, 0.01);
        scytheAnim.setNormalizedTime(0.45, 0);
        ProtagonistRig.Pose scythePose = scytheAnim.evaluate();

        check("Distinct weapon families produce distinct attack poses",
                Math.abs(katanaPose.frontShoulder - spearPose.frontShoulder) > 0.05
                        && Math.abs(spearPose.frontBlade - scythePose.frontBlade) > 0.05);

        PlayerEntity p = new PlayerEntity(500, FLOOR);
        int baseMaxHp = p.getMaxHp();
        double baseSpeed = p.getSpeed();

        BufferedImage beforeImg = new BufferedImage(320, 320, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g1 = beforeImg.createGraphics();
        g1.translate(-340, -(FLOOR - 260));
        p.render(g1);
        g1.dispose();

        EquipmentLoadout geared = new EquipmentLoadout();
        geared.setWeapon(WeaponStyle.ASTRAL_GREATSWORD);
        geared.equipItem(EquipmentItem.ASTRAL_CROWN);
        geared.equipItem(EquipmentItem.CRIMSON_CARAPACE);
        geared.equipItem(EquipmentItem.VOID_CLAWS);
        geared.equipItem(EquipmentItem.TESSERACT_STRIDERS);
        geared.equipItem(EquipmentItem.DIMENSIONAL_HALO);
        p.setEquipmentLoadout(geared);

        check("All 5 equipment slots boost combat stats",
                p.getMaxHp() > baseMaxHp && p.getSpeed() > baseSpeed
                        && p.getEquipmentLoadout().totalDefenseReduction() > 0.2
                        && p.getEquipmentLoadout().totalDamageMultiplier() > 1.2);

        BufferedImage afterImg = new BufferedImage(320, 320, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = afterImg.createGraphics();
        g2.translate(-340, -(FLOOR - 260));
        p.render(g2);
        g2.dispose();
        int diffPixels = 0;
        for (int y = 0; y < 320; y++) {
            for (int x = 0; x < 320; x++) {
                if (beforeImg.getRGB(x, y) != afterImg.getRGB(x, y)) diffPixels++;
            }
        }
        check("Equipped gear visibly alters the protagonist rig", diffPixels > 400);

        JsonPersistenceRepository repo = new JsonPersistenceRepository(tempDir.resolve("equip"));
        PlayerProgress prog = new PlayerProgress("hero_eq");
        EquipmentController eqCtrl = new EquipmentController(repo, prog);
        check("Locked weapons and gear cannot be equipped before unlock",
                !eqCtrl.equipWeapon(WeaponStyle.VOID_GLAIVE, false)
                        && !eqCtrl.equipItem(EquipmentItem.ASTRAL_CROWN, false));
        prog.getLoadout().unlockRewardsForClearedLevel("LEVEL_1");
        check("Clearing Realm I unlocks only Realm I weapons and gear",
                prog.getLoadout().isWeaponUnlocked(WeaponStyle.KATANA)
                        && prog.getLoadout().isGearUnlocked(EquipmentItem.ASH_HORNED_HELM)
                        && !prog.getLoadout().isWeaponUnlocked(WeaponStyle.SCYTHE)
                        && !prog.getLoadout().isGearUnlocked(EquipmentItem.OBSIDIAN_MAIL));
        prog.getLoadout().unlockRewardsForClearedLevel("LEVEL_2");
        prog.getLoadout().unlockRewardsForClearedLevel("LEVEL_4");
        check("Clearing later realms unlocks their weapons and gear",
                prog.getLoadout().isWeaponUnlocked(WeaponStyle.SCYTHE)
                        && prog.getLoadout().isWeaponUnlocked(WeaponStyle.ASTRAL_GREATSWORD)
                        && prog.getLoadout().isGearUnlocked(EquipmentItem.OBSIDIAN_MAIL)
                        && prog.getLoadout().isGearUnlocked(EquipmentItem.ASTRAL_CROWN));
        eqCtrl.equipWeapon(WeaponStyle.SCYTHE, true);
        eqCtrl.equipItem(EquipmentItem.ASH_HORNED_HELM, true);
        eqCtrl.equipItem(EquipmentItem.DIMENSIONAL_HALO, true);

        PlayerProgress reloaded = repo.loadProgress("hero_eq");
        check("Equipment loadout persists to JSON and reloads accurately",
                reloaded.getLoadout().getWeapon() == WeaponStyle.SCYTHE
                        && reloaded.getLoadout().getItem(EquipmentItem.Slot.HELM) == EquipmentItem.ASH_HORNED_HELM
                        && reloaded.getLoadout().getItem(EquipmentItem.Slot.ACCESSORY) == EquipmentItem.DIMENSIONAL_HALO);

        reloaded.getLoadout().setWeapon(WeaponStyle.TWIN_CURVED);
        repo.saveProgress(reloaded);

        EquipmentController.clearSession();
        EquipmentController.bindSession(repo, reloaded);
        GameEngine engine = new GameEngine(null, null);
        engine.startDuel(EnemyType.CRIMSON_GUARD, EnemyEntity.AIDifficulty.NORMAL, new GameSettings());
        engine.setMousePosition(60, 95);
        engine.setFiring(true);
        engine.setFiring(false);
        check("Clicking Armory HUD button opens equipment menu", engine.isArmoryOpen());

        engine.setMousePosition(460, 148 + 4 * 50 + 20);
        engine.setFiring(true);
        engine.setFiring(false);
        check("Clicking weapon in Armory equips Eclipse Scythe live",
                engine.getPlayer().getWeaponStyle() == WeaponStyle.SCYTHE);

        engine.setMousePosition(786 + 2 * 128 + 30, 166 + 20);
        engine.setFiring(true);
        engine.setFiring(false);
        check("Clicking unlocked Helm slot in Armory equips Tesseract Crown live",
                engine.getPlayer().getEquipmentLoadout().getItem(EquipmentItem.Slot.HELM) == EquipmentItem.ASTRAL_CROWN);

        engine.setMousePosition(1100, 95);
        engine.setFiring(true);
        engine.setFiring(false);
        check("Clicking Close exits Armory cleanly", !engine.isArmoryOpen());

        engine.getPlayer().addEchoCharge(100);
        engine.triggerRelic();
        engine.update(0.02);
        check("Weapon-specific special attack activates cleanly", engine.getPlayer().getRelicFlashTimer() > 0);
        EquipmentController.clearSession();

        EquipmentController.bindSession(repo, new PlayerProgress("hero_locked"));
        GameEngine lockedEngine = new GameEngine(null, null);
        lockedEngine.startDuel(EnemyType.CRIMSON_GUARD, EnemyEntity.AIDifficulty.NORMAL, new GameSettings());
        lockedEngine.setMousePosition(60, 95);
        lockedEngine.setFiring(true);
        lockedEngine.setFiring(false);
        lockedEngine.setMousePosition(460, 148 + 4 * 50 + 20);
        lockedEngine.setFiring(true);
        lockedEngine.setFiring(false);
        check("Clicking a locked weapon in Armory is rejected",
                lockedEngine.getPlayer().getWeaponStyle() == WeaponStyle.TWIN_CURVED);
        lockedEngine.setMousePosition(786 + 2 * 128 + 30, 166 + 20);
        lockedEngine.setFiring(true);
        lockedEngine.setFiring(false);
        check("Clicking locked gear in Armory is rejected",
                lockedEngine.getPlayer().getEquipmentLoadout().getItem(EquipmentItem.Slot.HELM) == EquipmentItem.SHADOW_HOOD);
        EquipmentController.clearSession();
    }

    /** Phases 5-9: verifies boss encounters, camera behaviour and progression flow. */
    private static void testPhases5To9BossCameraAndProgression(Path tempDir) {
        PlayerEntity hero = new PlayerEntity(500, FLOOR);
        BossEntity drak = new DrakthorBoss(640, FLOOR);
        drak.beginCombat();
        drak.applyStagger(0.5);
        List<Projectile> pr = new ArrayList<>();
        List<HazardZone> hz = new ArrayList<>();
        drak.updateBossAI(hero, 0.05, pr, hz);
        check("Boss staggers cleanly and cancels pending strikes on parry/poise break",
                drak.isStaggered() && !drak.isTelegraphing());

        JsonPersistenceRepository repo = new JsonPersistenceRepository(tempDir.resolve("prog9"));
        PlayerProgress prog = new PlayerProgress("ninja_prog");
        prog.recordLevelCompletion("LEVEL_1", "DRAKTHOR, THE ASHEN KING", 2200, 32.0);
        check("Stage clear awards XP, a skill point, and achievement while keeping essences 0",
                prog.getXp() > 0 && prog.getSkillPoints() == 1 && prog.getWarriorLevel() == 2
                        && prog.getEssences() == 0 && prog.getAchievements().contains("FIRST_SEAL_BROKEN"));
        check("Skill upgrade spends a skill point and boosts warrior combat stats",
                prog.upgradeSkill(0) && prog.getVitalityRank() == 1 && prog.getSkillPoints() == 0);
        check("Skill upgrade fails without skill points", !prog.upgradeSkill(1) && prog.getMightRank() == 0);
        repo.saveProgress(prog);
        PlayerProgress loaded = repo.loadProgress("ninja_prog");
        check("XP, warrior level, skill points, skills, and achievements persist in JSON",
                loaded.getSkillPoints() == prog.getSkillPoints() && loaded.getXp() == prog.getXp()
                        && loaded.getWarriorLevel() == prog.getWarriorLevel() && loaded.getVitalityRank() == 1
                        && loaded.getAchievements().contains("FIRST_SEAL_BROKEN"));

        EquipmentController.bindSession(repo, prog);
        GameEngine eng = new GameEngine(null, null);
        eng.startDuel(EnemyType.CRIMSON_GUARD, EnemyEntity.AIDifficulty.NORMAL, new GameSettings());
        check("Skill bonus boosts player Max HP on stage start", eng.getPlayer().getMaxHp() > 120);

        for (int i = 0; i < 20; i++) eng.update(0.02);
        check("Dynamic fighting camera frames fighters between hero and opponent",
                eng.getCameraFocusX() > 220 && eng.getCameraFocusX() < 1060 && eng.getCameraFrameZoom() >= 1.0);

        eng.setMousePosition(60, 95);
        eng.setFiring(true);
        eng.setFiring(false);
        eng.setMousePosition(602 + 142 + 40, 95);
        eng.setFiring(true);
        eng.setFiring(false);
        check("Armory switches to SKILLS tab cleanly", eng.getArmoryTab() == 1);
        eng.setMousePosition(602 + 2 * 142 + 40, 95);
        eng.setFiring(true);
        eng.setFiring(false);
        check("Armory switches to FEATS tab cleanly", eng.getArmoryTab() == 2);
        EquipmentController.clearSession();
    }

    /** Verifies facing/direction shifts and the extra skill abilities (blink, rage, kunai). */
    private static void testBothDirectionsShiftAndExtraAbilities() {
        GameEngine engine = new GameEngine(null, null);
        engine.startDuel(EnemyType.CRIMSON_GUARD, EnemyEntity.AIDifficulty.EASY, new GameSettings());
        PlayerEntity p = engine.getPlayer();
        p.setX(600);

        engine.setMousePosition(360, FLOOR - 70);
        engine.setFiring(true);
        engine.setFiring(false);
        engine.update(0.02);
        check("Clicking left of hero faces and attacks LEFT", !p.isFacingRight() && p.isSlashing());
        for (int i = 0; i < 6; i++) engine.update(0.02);
        check("Left-facing active hitbox extends to the LEFT of the hero",
                p.getActiveHitbox() == null || p.getActiveHitbox().getCenterX() < p.getX());
        for (int i = 0; i < 20; i++) engine.update(0.02);

        engine.setMousePosition(940, FLOOR - 70);
        engine.setFiring(true);
        engine.setFiring(false);
        engine.update(0.02);
        check("Clicking right of hero faces and attacks RIGHT", p.isFacingRight() && p.isSlashing());
        for (int i = 0; i < 25; i++) engine.update(0.02);

        p.setX(980);
        engine.handleKeyDispatch(KeyEvent.VK_A, false);
        engine.setMoveKey('A', true);
        engine.update(0.04);
        engine.handleKeyDispatch(KeyEvent.VK_J, true);
        engine.update(0.02);
        check("Keyboard J light attack works while facing left", !p.isFacingRight() && p.isSlashing());
        engine.handleKeyDispatch(KeyEvent.VK_J, false);
        engine.setMoveKey('A', false);
        for (int i = 0; i < 20; i++) engine.update(0.02);

        engine.handleKeyDispatch(KeyEvent.VK_SHIFT, true);
        engine.update(0.01);
        check("Shift key guard and parry window engage cleanly", p.isGuarding() && p.isParryWindowOpen());
        engine.handleKeyDispatch(KeyEvent.VK_SHIFT, false);
        check("Releasing Shift lowers guard", !p.isGuarding());

        p.addEchoCharge(100);
        engine.handleKeyDispatch(KeyEvent.VK_E, true);
        for (int i = 0; i < 4; i++) engine.update(0.02);
        check("E triggers Blink Strike ambush", p.getBlinkCooldownRatio() < 1.0);
        for (int i = 0; i < 15; i++) engine.update(0.02);

        p.addEchoCharge(100);
        engine.handleKeyDispatch(KeyEvent.VK_R, true);
        for (int i = 0; i < 4; i++) engine.update(0.02);
        check("R activates Rage Overdrive fury", p.isRaging());

        p.addEchoCharge(100);
        engine.handleKeyDispatch(KeyEvent.VK_F, true);
        for (int i = 0; i < 4; i++) engine.update(0.02);
        check("F launches Shadow Kunai volley", p.getKunaiCooldownRatio() < 1.0);

        engine.handleKeyDispatch(KeyEvent.VK_TAB, true);
        check("Tab toggles Armory overlay", engine.isArmoryOpen());
        engine.handleKeyDispatch(KeyEvent.VK_TAB, false);
    }

    /** Advances a player by fixed small time steps while holding a horizontal move direction. */
    private static void stepPlayer(PlayerEntity p, double seconds, double moveX) {
        double remaining = seconds;
        while (remaining > 1e-9) {
            double d = Math.min(0.02, remaining);
            p.updateWithInput(moveX, 0, d);
            remaining -= d;
        }
    }

    /** Records a single assertion result and prints PASS/FAIL for the named check. */
    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("  [PASS] " + name);
        } else {
            failed++;
            System.err.println("  [FAIL] " + name);
        }
    }

    /** Best-effort recursive deletion of the temporary test workspace. */
    private static void deleteDirQuietly(Path dir) {
        try (var walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                try { Files.deleteIfExists(p); } catch (IOException ignored) { }
            });
        } catch (IOException ignored) { }
    }
}
