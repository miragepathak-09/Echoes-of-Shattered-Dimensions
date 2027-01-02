package controller;

// Builds the arena layout and wave spawn data for a selected level.

import model.BossEntity;
import model.DrakthorBoss;
import model.EnemyType;
import model.GameLimits;
import model.LevelDefinition;
import model.MalgravenBoss;
import model.VyrakBoss;
import model.XerathulBoss;

import java.util.ArrayList;
import java.util.List;

public final class LevelFactory {
    public static final int WAVE_COUNT = 2;
    private static final int FIRST_WAVE = 0;
    private static final int SECOND_WAVE = WAVE_COUNT - 1;

    public static final class Spawn {
        public final EnemyType type;
        public final double x;
        public final double delay;
        public final int wave;

        public Spawn(EnemyType type, double x, double delay, int wave) {
            this.type = type;
            this.x = x;
            this.delay = delay;
            this.wave = wave;
        }
    }

    public static final class LevelLayout {
        private final String levelId;
        private final double playerSpawnX;
        private final List<Spawn> vanguardSpawns;
        private final BossEntity boss;
        private final int arenaWidth;
        private final double floorY;

        LevelLayout(String levelId, double playerSpawnX, List<Spawn> vanguardSpawns, BossEntity boss,
                    int arenaWidth, double floorY) {
            this.levelId = levelId;
            this.playerSpawnX = playerSpawnX;
            this.vanguardSpawns = List.copyOf(vanguardSpawns);
            this.boss = boss;
            this.arenaWidth = arenaWidth;
            this.floorY = floorY;
        }

        public String getLevelId() { return levelId; }
        public double getPlayerSpawnX() { return playerSpawnX; }
        public List<Spawn> getVanguardSpawns() { return vanguardSpawns; }
        public BossEntity getBoss() { return boss; }
        public int getArenaWidth() { return arenaWidth; }
        public double getFloorY() { return floorY; }

        public List<Spawn> spawnsForWave(int wave) {
            List<Spawn> out = new ArrayList<>();
            for (Spawn s : vanguardSpawns) {
                if (s.wave == wave) out.add(s);
            }
            return out;
        }
    }

    private LevelFactory() {}

    public static LevelLayout build(LevelDefinition definition, int logicalWidth, double floorY) {
        String levelId = definition == null ? "LEVEL_1" : definition.getLevelId();
        return build(levelId, logicalWidth, floorY);
    }

    public static LevelLayout build(String levelId, int logicalWidth, double floorY) {
        String id = levelId == null || levelId.isBlank() ? "LEVEL_1" : levelId.trim();
        double spawnX = 300.0;
        double bossX = 1010.0;
        List<Spawn> spawns = new ArrayList<>();
        BossEntity boss;
        switch (id) {
            case "LEVEL_2" -> {
                spawns.add(new Spawn(EnemyType.VOID_ACOLYTE, 960, 0.0, FIRST_WAVE));
                spawns.add(new Spawn(EnemyType.STAR_REAVER, 1040, 0.0, SECOND_WAVE));
                boss = new VyrakBoss(bossX, floorY);
            }
            case "LEVEL_4" -> {
                spawns.add(new Spawn(EnemyType.CRIMSON_GUARD, 960, 0.0, FIRST_WAVE));
                spawns.add(new Spawn(EnemyType.CHAIN_EXECUTIONER, 1040, 0.0, SECOND_WAVE));
                boss = new MalgravenBoss(bossX, floorY);
            }
            case "LEVEL_3" -> {
                spawns.add(new Spawn(EnemyType.PRISM_BLADE, 960, 0.0, FIRST_WAVE));
                spawns.add(new Spawn(EnemyType.MIRROR_ECHO, 1040, 0.0, SECOND_WAVE));
                boss = new XerathulBoss(bossX, floorY);
            }
            default -> {
                spawns.add(new Spawn(EnemyType.ASHEN_PENITENT, 960, 0.0, FIRST_WAVE));
                spawns.add(new Spawn(EnemyType.CRYPT_SENTINEL, 1040, 0.0, SECOND_WAVE));
                boss = new DrakthorBoss(bossX, floorY);
            }
        }
        return new LevelLayout(id, spawnX, spawns, boss, GameLimits.ARENA_WIDTH, floorY);
    }
}
