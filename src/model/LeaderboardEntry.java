package model;

// Captures score and run details shown on the leaderboard.

import java.time.Instant;

public class LeaderboardEntry implements Comparable<LeaderboardEntry> {
    private String entryId;
    private String userId;
    private String username;
    private String levelId;
    private String levelName;
    private int score;
    private double completionTimeSeconds;
    private int deathsInRun;
    private int bossesDefeated;
    private String recordedAt;

    public LeaderboardEntry() {
        this.recordedAt = Instant.now().toString();
    }

    public LeaderboardEntry(
            String entryId,
            String userId,
            String username,
            String levelId,
            String levelName,
            int score,
            double completionTimeSeconds,
            int deathsInRun,
            int bossesDefeated) {
        this();
        this.entryId = entryId;
        this.userId = userId;
        this.username = username;
        this.levelId = levelId;
        this.levelName = levelName;
        this.score = Math.max(0, score);
        this.completionTimeSeconds = Math.max(0.0, completionTimeSeconds);
        this.deathsInRun = Math.max(0, deathsInRun);
        this.bossesDefeated = Math.max(0, bossesDefeated);
    }

    public String getEntryId() { return entryId; }
    public void setEntryId(String entryId) { this.entryId = entryId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getLevelId() { return levelId; }
    public void setLevelId(String levelId) { this.levelId = levelId; }

    public String getLevelName() { return levelName; }
    public void setLevelName(String levelName) { this.levelName = levelName; }

    public int getScore() { return score; }
    public void setScore(int score) { this.score = Math.max(0, score); }

    public double getCompletionTimeSeconds() { return completionTimeSeconds; }
    public void setCompletionTimeSeconds(double completionTimeSeconds) {
        this.completionTimeSeconds = Double.isFinite(completionTimeSeconds)
                ? Math.max(0.0, completionTimeSeconds) : 0.0;
    }

    public int getDeathsInRun() { return deathsInRun; }
    public void setDeathsInRun(int deathsInRun) { this.deathsInRun = Math.max(0, deathsInRun); }

    public int getBossesDefeated() { return bossesDefeated; }
    public void setBossesDefeated(int bossesDefeated) { this.bossesDefeated = Math.max(0, bossesDefeated); }

    public String getRecordedAt() { return recordedAt; }
    public void setRecordedAt(String recordedAt) { this.recordedAt = recordedAt; }

    public String getFormattedTime() {
        int totalSec = (int) Math.round(completionTimeSeconds);
        int mins = totalSec / 60;
        int secs = totalSec % 60;
        return String.format("%02d:%02d", mins, secs);
    }

    @Override
    public int compareTo(LeaderboardEntry other) {
        if (other == null) return -1;
        int scoreCmp = Integer.compare(other.score, this.score);
        if (scoreCmp != 0) return scoreCmp;
        int timeCmp = Double.compare(this.completionTimeSeconds, other.completionTimeSeconds);
        if (timeCmp != 0) return timeCmp;
        int nameCmp = String.valueOf(username).compareToIgnoreCase(String.valueOf(other.username));
        if (nameCmp != 0) return nameCmp;
        return String.valueOf(entryId).compareTo(String.valueOf(other.entryId));
    }
}
