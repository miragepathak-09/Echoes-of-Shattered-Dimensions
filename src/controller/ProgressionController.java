package controller;

// Keeps campaign progression and player records in sync with persisted data.

import dao.PersistenceRepository;
import model.GameSettings;
import model.LeaderboardEntry;
import model.LevelDefinition;
import model.LevelDefinition.DimensionTheme;
import model.PlayerProgress;
import model.UserAccount;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ProgressionController {
    private final PersistenceRepository repository;
    private final Map<String, LevelDefinition> catalog = new LinkedHashMap<>();

    public ProgressionController(PersistenceRepository repository) {
        this.repository = repository;
        initCatalog();
    }

    private void initCatalog() {
        catalog.put("LEVEL_1", new LevelDefinition(
                "LEVEL_1",
                "I",
                "ANCIENT DUNGEON",
                "Stone & Torchlight",
                "THE FIRST SEAL",
                "DIFFICULTY II",
                "Sunken cloisters where the first echo was buried. Torchlight, cold stone pillars, and an ashen king who guards the throne of cinders.",
                "DRAKTHOR, THE ASHEN KING",
                List.of(
                        "Cut through the cloister vanguard",
                        "Defeat Drakthor, the Ashen King",
                        "Break the First Seal"
                ),
                DimensionTheme.DUNGEON,
                false,
                1
        ));

        catalog.put("LEVEL_2", new LevelDefinition(
                "LEVEL_2",
                "II",
                "COSMIC SPACE",
                "Starfall Nave",
                "THE SECOND SEAL",
                "DIFFICULTY III",
                "Shattered stone islands adrift among dead stars and cosmic ruins. The Void Emperor rules the silence between worlds from a floating spear-throne.",
                "VYRAK, THE VOID EMPEROR",
                List.of(
                        "Cross the Starfall Nave",
                        "Defeat Vyrak, the Void Emperor",
                        "Break the Second Seal"
                ),
                DimensionTheme.COSMIC,
                false,
                2
        ));

        catalog.put("LEVEL_4", new LevelDefinition(
                "LEVEL_4",
                "IV",
                "FALSE FINALE",
                "Throne of Ash",
                "THE FOURTH SEAL",
                "DIFFICULTY IV",
                "A crimson throne room dressed as the final battle. The Eternal Executioner waits in chains, yet something behind the ashes refuses to end here.",
                "MALGRAVEN, THE ETERNAL EXECUTIONER",
                List.of(
                        "Breach the Throne of Ash",
                        "Defeat Malgraven, the Eternal Executioner",
                        "Uncover what lies behind the finale"
                ),
                DimensionTheme.ASH_THRONE,
                false,
                3
        ));

        catalog.put("LEVEL_3", new LevelDefinition(
                "LEVEL_3",
                "III",
                "SHATTERED TESSERACT",
                "Hidden Level · Beyond the Veil",
                "THE TRUE SEAL",
                "DIFFICULTY V",
                "Nested rooms inside rooms. Face echoes of your past and future, then stand before the Architect who measures infinity in falling cubes.",
                "XERATHUL, THE ARCHITECT OF INFINITY",
                List.of(
                        "Overcome your Mirror Echoes",
                        "Defeat Xerathul, the Architect of Infinity",
                        "Witness the true Epilogue"
                ),
                DimensionTheme.TESSERACT,
                true,
                4
        ));
    }

    public List<LevelDefinition> getAllLevelsInDisplayOrder() {
        return new ArrayList<>(catalog.values());
    }

    public LevelDefinition getLevel(String levelId) {
        String normalizedId = levelId == null ? "" : levelId.trim();
        return catalog.getOrDefault(normalizedId, catalog.get("LEVEL_1"));
    }

    public PlayerProgress loadProgress(UserAccount user) {
        if (user == null) return new PlayerProgress("guest");
        return repository.loadProgress(user.getUserId());
    }

    public void saveProgress(PlayerProgress progress) {
        repository.saveProgress(progress);
    }

    public GameSettings loadSettings(UserAccount user) {
        if (user == null) return new GameSettings();
        return repository.loadSettings(user.getUserId());
    }

    public void saveSettings(UserAccount user, GameSettings settings) {
        if (user != null && settings != null) {
            repository.saveSettings(user.getUserId(), settings);
        }
    }

    public boolean recordRunVictory(
            UserAccount user,
            PlayerProgress progress,
            LevelDefinition level,
            int score,
            double elapsedSeconds,
            int deathsInRun) {
        if (user == null || progress == null || level == null) return false;
        boolean newlyRevealedHidden = "LEVEL_4".equals(level.getLevelId())
                && !progress.isLevelUnlocked("LEVEL_3");

        progress.recordLevelCompletion(level.getLevelId(), level.getBossName(), score, elapsedSeconds);
        progress.addTimePlayedSeconds((long) Math.max(1, Math.round(elapsedSeconds)));
        progress.setLastPlayedLevelId(getRecommendedNextLevelId(progress));
        updateRankTitle(user, progress);

        repository.saveProgress(progress);
        repository.saveUser(user);

        LeaderboardEntry entry = new LeaderboardEntry(
                UUID.randomUUID().toString(),
                user.getUserId(),
                user.getUsername(),
                level.getLevelId(),
                level.getTitle(),
                score,
                elapsedSeconds,
                deathsInRun,
                progress.getDefeatedBosses().size()
        );
        repository.addLeaderboardEntry(entry);
        return newlyRevealedHidden;
    }

    public void recordRunFailure(
            UserAccount user,
            PlayerProgress progress,
            String levelId,
            double elapsedSeconds) {
        if (progress == null) return;
        progress.incrementDeaths();
        progress.addTimePlayedSeconds((long) Math.max(1, Math.round(elapsedSeconds)));
        progress.setLastPlayedLevelId(levelId);
        repository.saveProgress(progress);
    }

    public String getRecommendedNextLevelId(PlayerProgress progress) {
        if (progress == null) return "LEVEL_1";
        if (!progress.isLevelCompleted("LEVEL_1")) return "LEVEL_1";
        if (!progress.isLevelCompleted("LEVEL_2")) return "LEVEL_2";
        if (!progress.isLevelCompleted("LEVEL_4")) return "LEVEL_4";
        if (progress.isLevelUnlocked("LEVEL_3") && !progress.isLevelCompleted("LEVEL_3")) return "LEVEL_3";
        return "LEVEL_3";
    }

    public int getCampaignCompletionPercent(PlayerProgress progress) {
        if (progress == null) return 0;
        return Math.min(100, progress.getCompletedLevels().size() * 25);
    }

    public List<LeaderboardEntry> getLeaderboard(String filterLevelId) {
        List<LeaderboardEntry> all = new ArrayList<>(repository.loadLeaderboard());
        if (filterLevelId == null || filterLevelId.isBlank() || "ALL".equalsIgnoreCase(filterLevelId)) {
            all.sort(null);
            return all;
        }
        List<LeaderboardEntry> filtered = new ArrayList<>();
        String normalizedFilter = filterLevelId.trim();
        for (LeaderboardEntry e : all) {
            if (e.getLevelId() != null && normalizedFilter.equalsIgnoreCase(e.getLevelId().trim())) {
                filtered.add(e);
            }
        }
        filtered.sort(null);
        return filtered;
    }

    private void updateRankTitle(UserAccount user, PlayerProgress progress) {
        int seals = progress.getSealsBrokenCount();
        String rank = switch (seals) {
            case 0 -> "PENITENT · RANK I";
            case 1 -> "SEEKER · RANK II";
            case 2 -> "STARWALKER · RANK III";
            case 3 -> "USURPER · RANK IV";
            default -> "ECHO SOVEREIGN · RANK V";
        };
        user.setRankTitle(rank);
    }
}
