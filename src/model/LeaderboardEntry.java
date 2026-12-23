package model;

public class LeaderboardEntry {
    private final String username;
    private final String levelId;
    private final String levelName;
    private final int score;
    private final double elapsedSeconds;
    private final long timestampMs;

    public LeaderboardEntry(
            String username,
            String levelId,
            String levelName,
            int score,
            double elapsedSeconds,
            long timestampMs) {
        this.username = username;
        this.levelId = levelId;
        this.levelName = levelName;
        this.score = score;
        this.elapsedSeconds = elapsedSeconds;
        this.timestampMs = timestampMs;
    }

    public String getUsername() { return username; }
    public String getLevelId() { return levelId; }
    public String getLevelName() { return levelName; }
    public int getScore() { return score; }
    public double getElapsedSeconds() { return elapsedSeconds; }
    public long getTimestampMs() { return timestampMs; }

    public String getFormattedTime() {
        int total = (int) Math.round(elapsedSeconds);
        return String.format("%02d:%02d", total / 60, total % 60);
    }
}
