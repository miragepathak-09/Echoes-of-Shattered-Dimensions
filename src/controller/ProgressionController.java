package controller;

import dao.PersistenceRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.GameSettings;
import model.LeaderboardEntry;
import model.LevelDefinition;
import model.PlayerProgress;
import model.UserAccount;

public class ProgressionController {
    private static final List<String> DISPLAY_ORDER =
            List.of("LEVEL_1", "LEVEL_2", "LEVEL_4", "LEVEL_3");

    private final PersistenceRepository repository;
    private final Map<String, LevelDefinition> levels = new LinkedHashMap<>();

    public ProgressionController(PersistenceRepository repository) {
        this.repository = repository;
        registerLevels();
    }

    private void registerLevels() {
        levels.put("LEVEL_1", new LevelDefinition(
                "LEVEL_1", "I", "ANCIENT DUNGEON", "The First Seal",
                "THE FIRST SEAL", "DIFFICULTY I",
                "Cold stone corridors remember every soul that tried to climb back toward the light.",
                "The Dungeon Warden",
                List.of("Defeat the Dungeon Warden", "Survive the first trial", "Claim the first seal"),
                false, LevelDefinition.DimensionTheme.DUNGEON, 6));
        levels.put("LEVEL_2", new LevelDefinition(
                "LEVEL_2", "II", "COSMIC SPACE", "The Second Seal",
                "THE SECOND SEAL", "DIFFICULTY II",
                "Between broken stars, the echo of the first realm drifts like a wounded constellation.",
                "The Cosmic Devourer",
                List.of("Defeat the Cosmic Devourer", "Hold your footing in the void", "Claim the second seal"),
                false, LevelDefinition.DimensionTheme.COSMIC, 8));
        levels.put("LEVEL_4", new LevelDefinition(
                "LEVEL_4", "IV", "FALSE FINALE", "The Third Seal",
                "THE THIRD SEAL", "DIFFICULTY III",
                "A throne of ash and embers waits for a ruler who was never meant to be crowned.",
                "The Ashen Sovereign",
                List.of("Defeat the Ashen Sovereign", "Shatter the false crown", "Claim the third seal"),
                false, LevelDefinition.DimensionTheme.ASH_THRONE, 10));
        levels.put("LEVEL_3", new LevelDefinition(
                "LEVEL_3", "III", "SHATTERED TESSERACT", "The Hidden Echo",
                "THE HIDDEN SEAL", "DIFFICULTY IV",
                "Beyond the false finale lies a geometry that folds back on itself, guarding the final echo.",
                "The Tesseract Echo",
                List.of("Defeat the Tesseract Echo", "Close the final dimension", "End the descent"),
                true, LevelDefinition.DimensionTheme.TESSERACT, 12));
    }

    public List<LevelDefinition> getAllLevelsInDisplayOrder() {
        List<LevelDefinition> result = new ArrayList<>();
        for (String id : DISPLAY_ORDER) {
            LevelDefinition def = levels.get(id);
            if (def != null) result.add(def);
        }
        return result;
    }

    public LevelDefinition getLevel(String levelId) {
        return levels.get(levelId);
    }

    public String getRecommendedNextLevelId(PlayerProgress progress) {
        PlayerProgress safeProgress = progress != null ? progress : new PlayerProgress("guest");
        for (String id : DISPLAY_ORDER) {
            if (safeProgress.isLevelUnlocked(id) && !safeProgress.isLevelCompleted(id)) {
                return id;
            }
        }
        return DISPLAY_ORDER.get(DISPLAY_ORDER.size() - 1);
    }

    public int getCampaignCompletionPercent(PlayerProgress progress) {
        if (progress == null) return 0;
        int completed = 0;
        for (String id : DISPLAY_ORDER) {
            if (progress.isLevelCompleted(id)) completed++;
        }
        return Math.round(completed * 100f / DISPLAY_ORDER.size());
    }

    public PlayerProgress loadProgress(UserAccount user) {
        if (user == null) return new PlayerProgress("guest");
        PlayerProgress progress = repository.loadProgress(user.getUserId());
        progress.setUserId(user.getUserId());
        return progress;
    }

    public GameSettings loadSettings(UserAccount user) {
        if (user == null) return new GameSettings();
        return repository.loadSettings(user.getUserId());
    }

    public void saveSettings(UserAccount user, GameSettings settings) {
        if (user == null || settings == null) return;
        repository.saveSettings(user.getUserId(), settings);
    }

    public void recordRunVictory(
            UserAccount user,
            PlayerProgress progress,
            LevelDefinition level,
            int score,
            double elapsedSeconds,
            int deaths) {
        if (progress == null || level == null) return;
        progress.recordLevelCompletion(level.getLevelId(), level.getBossName(), score, elapsedSeconds);
        progress.addTimePlayedSeconds((long) Math.max(0, Math.round(elapsedSeconds)));
        progress.setLastPlayedLevelId(level.getLevelId());

        if (user != null) {
            updateRankTitle(user, progress.getCompletedLevels().size());
            repository.saveUser(user);
            repository.addLeaderboardEntry(new LeaderboardEntry(
                    user.getUsername(),
                    level.getLevelId(),
                    level.getTitle(),
                    score,
                    elapsedSeconds,
                    System.currentTimeMillis()));
            repository.saveProgress(progress);
        }
    }

    public void recordRunFailure(
            UserAccount user,
            PlayerProgress progress,
            String levelId,
            double elapsedSeconds) {
        if (progress == null) return;
        progress.incrementDeaths();
        progress.addTimePlayedSeconds((long) Math.max(0, Math.round(elapsedSeconds)));
        if (levelId != null && !levelId.isBlank()) {
            progress.setLastPlayedLevelId(levelId);
        }
        if (user != null) {
            repository.saveProgress(progress);
        }
    }

    public List<LeaderboardEntry> getLeaderboard(String filter) {
        List<LeaderboardEntry> entries = new ArrayList<>(repository.loadLeaderboard());
        if (filter != null && !filter.isBlank() && !"ALL".equalsIgnoreCase(filter)) {
            entries.removeIf(entry -> !filter.equalsIgnoreCase(entry.getLevelId()));
        }
        entries.sort(Comparator.comparingInt(LeaderboardEntry::getScore).reversed()
                .thenComparingDouble(LeaderboardEntry::getElapsedSeconds));
        return entries;
    }

    private void updateRankTitle(UserAccount user, int completedCount) {
        String rank = switch (completedCount) {
            case 0 -> "PENITENT · RANK I";
            case 1 -> "PENITENT · RANK II";
            case 2 -> "PENITENT · RANK III";
            case 3 -> "PENITENT · RANK IV";
            default -> "ASCENDANT · RANK V";
        };
        user.setRankTitle(rank);
    }
}
