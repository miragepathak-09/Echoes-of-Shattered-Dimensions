package model;

// Stores campaign completion and run statistics for a player.

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class PlayerProgress {
    private String userId;
    private final Set<String> unlockedLevels = new LinkedHashSet<>();
    private final Set<String> completedLevels = new LinkedHashSet<>();
    private final Set<String> defeatedBosses = new LinkedHashSet<>();
    private final Map<String, Integer> bestScoresByLevel = new LinkedHashMap<>();
    private final Map<String, Double> bestTimesByLevel = new LinkedHashMap<>();
    private int totalScore;
    private int essences;
    private int xp;
    private int warriorLevel = 1;
    private int skillPoints;
    private int vitalityRank;
    private int mightRank;
    private int agilityRank;
    private int masteryRank;
    private final Set<String> achievements = new LinkedHashSet<>();
    private int deaths;
    private long timePlayedSeconds;
    private String lastPlayedLevelId = "LEVEL_1";
    private EquipmentLoadout loadout = new EquipmentLoadout();

    public PlayerProgress() {
        this.unlockedLevels.add("LEVEL_1");
    }

    public PlayerProgress(String userId) {
        this();
        this.userId = userId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public Set<String> getUnlockedLevels() {
        return Collections.unmodifiableSet(unlockedLevels);
    }

    public void setUnlockedLevels(List<String> levels) {
        unlockedLevels.clear();
        unlockedLevels.add("LEVEL_1");
        if (levels != null) {
            for (String lvl : levels) {
                if (lvl != null && !lvl.isBlank()) {
                    unlockedLevels.add(lvl.trim());
                }
            }
        }
    }

    public void unlockLevel(String levelId) {
        if (levelId != null && !levelId.isBlank()) {
            unlockedLevels.add(levelId.trim());
        }
    }

    public boolean isLevelUnlocked(String levelId) {
        return unlockedLevels.contains(levelId);
    }

    public Set<String> getCompletedLevels() {
        return Collections.unmodifiableSet(completedLevels);
    }

    public void setCompletedLevels(List<String> levels) {
        completedLevels.clear();
        if (levels != null) {
            for (String lvl : levels) {
                if (lvl != null && !lvl.isBlank()) {
                    completedLevels.add(lvl.trim());
                }
            }
        }
    }

    public boolean isLevelCompleted(String levelId) {
        return completedLevels.contains(levelId);
    }

    public Set<String> getDefeatedBosses() {
        return Collections.unmodifiableSet(defeatedBosses);
    }

    public void setDefeatedBosses(List<String> bosses) {
        defeatedBosses.clear();
        if (bosses != null) {
            for (String b : bosses) {
                if (b != null && !b.isBlank()) {
                    defeatedBosses.add(b.trim());
                }
            }
        }
    }

    public void recordLevelCompletion(String levelId, String bossName, int runScore, double elapsedSeconds) {
        if (levelId == null || levelId.isBlank()) {
            return;
        }
        levelId = levelId.trim();
        completedLevels.add(levelId);
        if (bossName != null && !bossName.isBlank()) {
            defeatedBosses.add(bossName.trim());
        }
        int prevBest = bestScoresByLevel.getOrDefault(levelId, 0);
        if (runScore > prevBest) {
            bestScoresByLevel.put(levelId, runScore);
        }
        double prevTime = bestTimesByLevel.getOrDefault(levelId, Double.MAX_VALUE);
        if (elapsedSeconds > 0 && elapsedSeconds < prevTime) {
            bestTimesByLevel.put(levelId, elapsedSeconds);
        }
        recalculateTotalScore();

        switch (levelId) {
            case "LEVEL_1" -> unlockLevel("LEVEL_2");
            case "LEVEL_2" -> unlockLevel("LEVEL_4");
            case "LEVEL_4" -> unlockLevel("LEVEL_3");
            default -> { }
        }
        loadout.unlockRewardsForClearedLevel(levelId);
        addXp(140 + completedLevels.size() * 60);
        grantAchievement("FIRST_SEAL_BROKEN");
        if (completedLevels.size() >= 4) {
            grantAchievement("SHADOWBOUND_MASTER");
        }
    }

    public void recalculateTotalScore() {
        int sum = 0;
        for (int s : bestScoresByLevel.values()) {
            sum += s;
        }
        this.totalScore = sum;
    }

    public Map<String, Integer> getBestScoresByLevel() {
        return Collections.unmodifiableMap(bestScoresByLevel);
    }

    public void putBestScore(String levelId, int score) {
        if (levelId != null && score >= 0) {
            bestScoresByLevel.put(levelId, score);
            recalculateTotalScore();
        }
    }

    public Map<String, Double> getBestTimesByLevel() {
        return Collections.unmodifiableMap(bestTimesByLevel);
    }

    public void putBestTime(String levelId, double seconds) {
        if (levelId != null && seconds > 0) {
            bestTimesByLevel.put(levelId, seconds);
        }
    }

    public int getTotalScore() {
        return totalScore;
    }

    public void setTotalScore(int totalScore) {
        this.totalScore = Math.max(0, totalScore);
    }

    public int getEssences() {
        return essences;
    }

    public void setEssences(int essences) {
        this.essences = Math.max(0, essences);
    }

    public void addEssences(int amount) {
        if (amount > 0) {
            this.essences += amount;
        }
    }

    public int getDeaths() {
        return deaths;
    }

    public void setDeaths(int deaths) {
        this.deaths = Math.max(0, deaths);
    }

    public void incrementDeaths() {
        this.deaths++;
    }

    public long getTimePlayedSeconds() {
        return timePlayedSeconds;
    }

    public void setTimePlayedSeconds(long timePlayedSeconds) {
        this.timePlayedSeconds = Math.max(0L, timePlayedSeconds);
    }

    public void addTimePlayedSeconds(long deltaSeconds) {
        if (deltaSeconds > 0) {
            this.timePlayedSeconds += deltaSeconds;
        }
    }

    public String getLastPlayedLevelId() {
        return lastPlayedLevelId;
    }

    public void setLastPlayedLevelId(String lastPlayedLevelId) {
        if (lastPlayedLevelId != null && !lastPlayedLevelId.isBlank()) {
            this.lastPlayedLevelId = lastPlayedLevelId;
        }
    }

    public int getSealsBrokenCount() {
        return Math.min(4, completedLevels.size());
    }

    public boolean isHiddenLevelRevealed() {
        return unlockedLevels.contains("LEVEL_3") || completedLevels.contains("LEVEL_4");
    }

    public List<String> getUnlockedLevelsList() {
        return new ArrayList<>(unlockedLevels);
    }

    public List<String> getCompletedLevelsList() {
        return new ArrayList<>(completedLevels);
    }

    public List<String> getDefeatedBossesList() {
        return new ArrayList<>(defeatedBosses);
    }

    public EquipmentLoadout getLoadout() {
        return loadout;
    }

    public void setLoadout(EquipmentLoadout loadout) {
        this.loadout = loadout != null ? loadout : new EquipmentLoadout();
    }

    public int getXp() { return xp; }
    public void setXp(int xp) { this.xp = Math.max(0, xp); }
    public int getWarriorLevel() { return warriorLevel; }
    public void setWarriorLevel(int warriorLevel) { this.warriorLevel = Math.max(1, warriorLevel); }
    public int getXpToNextLevel() { return Math.max(0, warriorLevel * 100 - xp); }

    public int getSkillPoints() { return skillPoints; }
    public void setSkillPoints(int skillPoints) { this.skillPoints = Math.max(0, skillPoints); }
    public void addSkillPoints(int amount) { if (amount > 0) this.skillPoints += amount; }
    public boolean spendSkillPoints(int amount) {
        if (amount <= 0) return true;
        if (skillPoints < amount) return false;
        skillPoints -= amount;
        return true;
    }

    public void addXp(int amount) {
        if (amount <= 0) return;
        xp += amount;
        while (xp >= warriorLevel * 100) {
            xp -= warriorLevel * 100;
            warriorLevel++;
            skillPoints++;
        }
    }

    public int getVitalityRank() { return vitalityRank; }
    public void setVitalityRank(int r) { this.vitalityRank = Math.max(0, Math.min(5, r)); }
    public int getMightRank() { return mightRank; }
    public void setMightRank(int r) { this.mightRank = Math.max(0, Math.min(5, r)); }
    public int getAgilityRank() { return agilityRank; }
    public void setAgilityRank(int r) { this.agilityRank = Math.max(0, Math.min(5, r)); }
    public int getMasteryRank() { return masteryRank; }
    public void setMasteryRank(int r) { this.masteryRank = Math.max(0, Math.min(5, r)); }

    public boolean upgradeSkill(int skillIndex) {
        int cur = switch (skillIndex) {
            case 0 -> vitalityRank;
            case 1 -> mightRank;
            case 2 -> agilityRank;
            case 3 -> masteryRank;
            default -> 5;
        };
        if (cur >= 5 || !spendSkillPoints(1)) return false;
        switch (skillIndex) {
            case 0 -> vitalityRank++;
            case 1 -> mightRank++;
            case 2 -> agilityRank++;
            case 3 -> masteryRank++;
            default -> { }
        }
        return true;
    }

    public Set<String> getAchievements() { return Collections.unmodifiableSet(achievements); }
    public List<String> getAchievementsList() { return new ArrayList<>(achievements); }
    public void setAchievements(List<String> list) {
        achievements.clear();
        if (list != null) {
            for (String s : list) {
                if (s != null && !s.isBlank()) achievements.add(s.trim());
            }
        }
    }
    public boolean grantAchievement(String id) {
        return id != null && !id.isBlank() && achievements.add(id.trim());
    }
}
