package dao;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Properties;
import java.util.stream.Collectors;
import model.GameSettings;
import model.LeaderboardEntry;
import model.PlayerProgress;
import model.UserAccount;

public class HybridPersistenceRepository implements PersistenceRepository {
    private static final String DEFAULT_DATA_DIR = ".echoes-of-shattered-dimensions";

    private final Path dataDir;
    private final Path usersFile;
    private final Path sessionFile;
    private final Path leaderboardFile;

    public HybridPersistenceRepository() {
        String override = System.getProperty("echoes.data.dir");
        Path root = (override != null && !override.isBlank())
                ? Paths.get(override)
                : Paths.get(System.getProperty("user.home", "."), DEFAULT_DATA_DIR);
        this.dataDir = root;
        this.usersFile = root.resolve("users.properties");
        this.sessionFile = root.resolve("session.properties");
        this.leaderboardFile = root.resolve("leaderboard.properties");
    }

    @Override
    public synchronized Optional<UserAccount> findUserByUsername(String username) {
        if (username == null || username.isBlank()) return Optional.empty();
        Properties props = readProps(usersFile);
        String prefix = findUserPrefix(props, username);
        if (prefix == null) return Optional.empty();
        return Optional.of(readUser(props, prefix, username));
    }

    @Override
    public synchronized void saveUser(UserAccount user) {
        if (user == null) return;
        Properties props = readProps(usersFile);
        String prefix = findUserPrefix(props, user.getUsername());
        if (prefix == null) {
            prefix = "user." + user.getUsername() + ".";
        }
        removeKeysWithPrefix(props, prefix);
        props.setProperty(prefix + "id", nullSafe(user.getUserId()));
        props.setProperty(prefix + "username", nullSafe(user.getUsername()));
        props.setProperty(prefix + "passwordHash", nullSafe(user.getPasswordHash()));
        props.setProperty(prefix + "salt", nullSafe(user.getSalt()));
        props.setProperty(prefix + "securityQuestion", nullSafe(user.getSecurityQuestion()));
        props.setProperty(prefix + "securityAnswerHash", nullSafe(user.getSecurityAnswerHash()));
        props.setProperty(prefix + "rankTitle", nullSafe(user.getRankTitle()));
        props.setProperty(prefix + "createdAt", nullSafe(user.getCreatedAt()));
        props.setProperty(prefix + "failedLoginAttempts", Integer.toString(user.getFailedLoginAttempts()));
        props.setProperty(prefix + "lockedUntilEpochMs", Long.toString(user.getLockedUntilEpochMs()));
        writeProps(usersFile, props);
    }

    @Override
    public synchronized void deleteUser(String userId) {
        if (userId == null || userId.isBlank()) return;
        Properties props = readProps(usersFile);
        String username = null;
        String matchedPrefix = null;
        for (String key : props.stringPropertyNames()) {
            if (key.startsWith("user.") && key.endsWith(".id")
                    && userId.equals(props.getProperty(key))) {
                matchedPrefix = key.substring(0, key.length() - "id".length());
                username = matchedPrefix.substring("user.".length(), matchedPrefix.length() - 1);
                break;
            }
        }
        if (matchedPrefix != null) {
            removeKeysWithPrefix(props, matchedPrefix);
            writeProps(usersFile, props);
        }
        deleteProgress(userId);
        deleteSettings(userId);
        if (username != null) {
            removeLeaderboardEntriesFor(username);
        }
    }

    @Override
    public synchronized void setRememberedUsername(String username) {
        Properties props = new Properties();
        props.setProperty("rememberedUsername", nullSafe(username));
        writeProps(sessionFile, props);
    }

    @Override
    public synchronized String getRememberedUsername() {
        return readProps(sessionFile).getProperty("rememberedUsername", "");
    }

    @Override
    public synchronized PlayerProgress loadProgress(String userId) {
        PlayerProgress progress = new PlayerProgress(userId);
        if (userId == null || userId.isBlank()) return progress;
        Properties props = readProps(progressFile(userId));
        if (props.isEmpty()) return progress;

        progress.setUserId(props.getProperty("userId", userId));
        progress.setUnlockedLevels(splitList(props.getProperty("unlockedLevels", "LEVEL_1")));
        progress.setCompletedLevels(splitList(props.getProperty("completedLevels", "")));
        progress.setDefeatedBosses(splitList(props.getProperty("defeatedBosses", "")));
        progress.setEssences(parseInt(props.getProperty("essences"), 0));
        progress.setDeaths(parseInt(props.getProperty("deaths"), 0));
        progress.setTimePlayedSeconds(parseLong(props.getProperty("timePlayedSeconds"), 0L));
        progress.setLastPlayedLevelId(props.getProperty("lastPlayedLevelId", "LEVEL_1"));
        for (String key : props.stringPropertyNames()) {
            if (key.startsWith("score.")) {
                String levelId = key.substring("score.".length());
                progress.putBestScore(levelId, parseInt(props.getProperty(key), 0));
            } else if (key.startsWith("time.")) {
                String levelId = key.substring("time.".length());
                progress.putBestTime(levelId, parseDouble(props.getProperty(key), 0.0));
            }
        }
        progress.recalculateTotalScore();
        return progress;
    }

    @Override
    public synchronized void saveProgress(PlayerProgress progress) {
        if (progress == null || progress.getUserId() == null || progress.getUserId().isBlank()) return;
        Properties props = new Properties();
        props.setProperty("userId", progress.getUserId());
        props.setProperty("unlockedLevels", String.join(",", progress.getUnlockedLevelsList()));
        props.setProperty("completedLevels", String.join(",", progress.getCompletedLevelsList()));
        props.setProperty("defeatedBosses", String.join(",", progress.getDefeatedBossesList()));
        props.setProperty("essences", Integer.toString(progress.getEssences()));
        props.setProperty("deaths", Integer.toString(progress.getDeaths()));
        props.setProperty("timePlayedSeconds", Long.toString(progress.getTimePlayedSeconds()));
        props.setProperty("lastPlayedLevelId", progress.getLastPlayedLevelId());
        progress.getBestScoresByLevel().forEach((levelId, score) ->
                props.setProperty("score." + levelId, Integer.toString(score)));
        progress.getBestTimesByLevel().forEach((levelId, time) ->
                props.setProperty("time." + levelId, Double.toString(time)));
        writeProps(progressFile(progress.getUserId()), props);
    }

    @Override
    public synchronized void deleteProgress(String userId) {
        if (userId == null || userId.isBlank()) return;
        deleteFile(progressFile(userId));
    }

    @Override
    public synchronized GameSettings loadSettings(String userId) {
        if (userId == null || userId.isBlank()) return new GameSettings();
        Properties props = readProps(settingsFile(userId));
        if (props.isEmpty()) return new GameSettings();
        GameSettings settings = new GameSettings();
        settings.setMuted(Boolean.parseBoolean(props.getProperty("muted", "false")));
        settings.setMasterVolume(parseInt(props.getProperty("masterVolume"), settings.getMasterVolume()));
        settings.setMusicVolume(parseInt(props.getProperty("musicVolume"), settings.getMusicVolume()));
        settings.setSfxVolume(parseInt(props.getProperty("sfxVolume"), settings.getSfxVolume()));
        return settings;
    }

    @Override
    public synchronized void saveSettings(String userId, GameSettings settings) {
        if (userId == null || userId.isBlank() || settings == null) return;
        Properties props = new Properties();
        props.setProperty("muted", Boolean.toString(settings.isMuted()));
        props.setProperty("masterVolume", Integer.toString(settings.getMasterVolume()));
        props.setProperty("musicVolume", Integer.toString(settings.getMusicVolume()));
        props.setProperty("sfxVolume", Integer.toString(settings.getSfxVolume()));
        writeProps(settingsFile(userId), props);
    }

    @Override
    public synchronized void deleteSettings(String userId) {
        if (userId == null || userId.isBlank()) return;
        deleteFile(settingsFile(userId));
    }

    @Override
    public synchronized List<LeaderboardEntry> loadLeaderboard() {
        Properties props = readProps(leaderboardFile);
        List<LeaderboardEntry> entries = new ArrayList<>();
        int count = parseInt(props.getProperty("count"), 0);
        for (int i = 0; i < count; i++) {
            String prefix = "entry." + i + ".";
            String username = props.getProperty(prefix + "username");
            if (username == null || username.isBlank()) continue;
            entries.add(new LeaderboardEntry(
                    username,
                    props.getProperty(prefix + "levelId", "LEVEL_1"),
                    props.getProperty(prefix + "levelName", ""),
                    parseInt(props.getProperty(prefix + "score"), 0),
                    parseDouble(props.getProperty(prefix + "elapsedSeconds"), 0.0),
                    parseLong(props.getProperty(prefix + "timestampMs"), 0L)));
        }
        return entries;
    }

    @Override
    public synchronized void addLeaderboardEntry(LeaderboardEntry entry) {
        if (entry == null || entry.getUsername() == null || entry.getUsername().isBlank()) return;
        Properties props = readProps(leaderboardFile);
        int count = parseInt(props.getProperty("count"), 0);
        String prefix = "entry." + count + ".";
        props.setProperty(prefix + "username", entry.getUsername());
        props.setProperty(prefix + "levelId", nullSafe(entry.getLevelId()));
        props.setProperty(prefix + "levelName", nullSafe(entry.getLevelName()));
        props.setProperty(prefix + "score", Integer.toString(entry.getScore()));
        props.setProperty(prefix + "elapsedSeconds", Double.toString(entry.getElapsedSeconds()));
        props.setProperty(prefix + "timestampMs", Long.toString(entry.getTimestampMs()));
        props.setProperty("count", Integer.toString(count + 1));
        writeProps(leaderboardFile, props);
    }

    private synchronized void removeLeaderboardEntriesFor(String username) {
        Properties props = readProps(leaderboardFile);
        int count = parseInt(props.getProperty("count"), 0);
        if (count == 0) return;
        List<LeaderboardEntry> kept = new ArrayList<>();
        for (LeaderboardEntry entry : loadLeaderboard()) {
            if (!entry.getUsername().equalsIgnoreCase(username)) {
                kept.add(entry);
            }
        }
        Properties rebuilt = new Properties();
        rebuilt.setProperty("count", Integer.toString(kept.size()));
        for (int i = 0; i < kept.size(); i++) {
            LeaderboardEntry entry = kept.get(i);
            String prefix = "entry." + i + ".";
            rebuilt.setProperty(prefix + "username", entry.getUsername());
            rebuilt.setProperty(prefix + "levelId", nullSafe(entry.getLevelId()));
            rebuilt.setProperty(prefix + "levelName", nullSafe(entry.getLevelName()));
            rebuilt.setProperty(prefix + "score", Integer.toString(entry.getScore()));
            rebuilt.setProperty(prefix + "elapsedSeconds", Double.toString(entry.getElapsedSeconds()));
            rebuilt.setProperty(prefix + "timestampMs", Long.toString(entry.getTimestampMs()));
        }
        writeProps(leaderboardFile, rebuilt);
    }

    private UserAccount readUser(Properties props, String prefix, String fallbackUsername) {
        UserAccount user = new UserAccount();
        String id = props.getProperty(prefix + "id", "");
        if (!id.isBlank()) user.setUserId(id);
        String username = props.getProperty(prefix + "username", fallbackUsername);
        if (username != null && username.trim().length() >= 3) user.setUsername(username);
        String passwordHash = props.getProperty(prefix + "passwordHash", "");
        if (!passwordHash.isBlank()) user.setPasswordHash(passwordHash);
        String salt = props.getProperty(prefix + "salt", "");
        if (!salt.isBlank()) user.setSalt(salt);
        user.setSecurityQuestion(props.getProperty(prefix + "securityQuestion", ""));
        user.setSecurityAnswerHash(props.getProperty(prefix + "securityAnswerHash", ""));
        user.setRankTitle(props.getProperty(prefix + "rankTitle", ""));
        user.setCreatedAt(props.getProperty(prefix + "createdAt", ""));
        user.setFailedLoginAttempts(parseInt(props.getProperty(prefix + "failedLoginAttempts"), 0));
        user.setLockedUntilEpochMs(parseLong(props.getProperty(prefix + "lockedUntilEpochMs"), 0L));
        return user;
    }

    private String findUserPrefix(Properties props, String username) {
        if (username == null) return null;
        String wanted = username.trim().toLowerCase(Locale.ROOT);
        for (String key : props.stringPropertyNames()) {
            if (key.startsWith("user.") && key.endsWith(".username")) {
                String stored = props.getProperty(key, "").trim().toLowerCase(Locale.ROOT);
                if (stored.equals(wanted)) {
                    return key.substring(0, key.length() - "username".length());
                }
            }
        }
        return null;
    }

    private static void removeKeysWithPrefix(Properties props, String prefix) {
        List<String> toRemove = props.stringPropertyNames().stream()
                .filter(k -> k.startsWith(prefix))
                .collect(Collectors.toList());
        for (String k : toRemove) props.remove(k);
    }

    private Path progressFile(String userId) {
        return dataDir.resolve("progress_" + encodeId(userId) + ".properties");
    }

    private Path settingsFile(String userId) {
        return dataDir.resolve("settings_" + encodeId(userId) + ".properties");
    }

    private static String encodeId(String userId) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(userId.getBytes(StandardCharsets.UTF_8));
    }

    private Properties readProps(Path file) {
        Properties props = new Properties();
        if (!Files.exists(file)) return props;
        try (InputStream in = Files.newInputStream(file)) {
            props.load(in);
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to read data file " + file, ex);
        }
        return props;
    }

    private void writeProps(Path file, Properties props) {
        try {
            Files.createDirectories(dataDir);
            try (OutputStream out = Files.newOutputStream(file)) {
                props.store(out, "Echoes of Shattered Dimensions local data");
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to write data file " + file, ex);
        }
    }

    private static void deleteFile(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to delete data file " + file, ex);
        }
    }

    private static List<String> splitList(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    private static String nullSafe(String value) {
        return value == null ? "" : value;
    }

    private static int parseInt(String value, int fallback) {
        try {
            return value == null ? fallback : Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static long parseLong(String value, long fallback) {
        try {
            return value == null ? fallback : Long.parseLong(value.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static double parseDouble(String value, double fallback) {
        try {
            return value == null ? fallback : Double.parseDouble(value.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}
