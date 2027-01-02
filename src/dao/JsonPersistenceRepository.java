package dao;

import model.EquipmentItem;
import model.EquipmentLoadout;
import model.GameSettings;
import model.LeaderboardEntry;
import model.PlayerProgress;
import model.UserAccount;
import model.WeaponStyle;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * File-backed implementation of {@link PersistenceRepository}.
 * <p>
 * All state lives in five UTF-8 JSON documents inside the data directory
 * ({@code users.json}, {@code progress.json}, {@code scores.json},
 * {@code settings.json}, {@code session.json}). Methods are synchronized because
 * the game and UI can touch persistence from different threads.
 * <p>
 * Reads are defensive: missing files are treated as empty, and corrupt JSON is
 * logged and ignored rather than crashing the game.
 */
public class JsonPersistenceRepository implements PersistenceRepository {
    private final Path dataDir;
    private final Path usersFile;
    private final Path progressFile;
    private final Path scoresFile;
    private final Path settingsFile;
    private final Path sessionFile;

    public JsonPersistenceRepository() {
        this(Paths.get("data"));
    }

    public JsonPersistenceRepository(Path dataDir) {
        this.dataDir = dataDir;
        this.usersFile = dataDir.resolve("users.json");
        this.progressFile = dataDir.resolve("progress.json");
        this.scoresFile = dataDir.resolve("scores.json");
        this.settingsFile = dataDir.resolve("settings.json");
        this.sessionFile = dataDir.resolve("session.json");
        ensureDir();
    }

    private void ensureDir() {
        try {
            Files.createDirectories(dataDir);
        } catch (IOException ignored) { }
    }

    private String readTextSafe(Path path) {
        if (!Files.exists(path)) return null;
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            return null;
        }
    }

    private void writeTextSafe(Path path, String content) {
        ensureDir();
        try {
            Files.writeString(path, content, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            System.err.println("[JsonPersistence] Failed to write " + path + ": " + ex.getMessage());
        }
    }

    /**
     * Reads a JSON list of objects, silently skipping malformed entries.
     * Returns an empty list when the file does not exist or cannot be parsed.
     */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> readListSafe(Path path) {
        String raw = readTextSafe(path);
        if (raw == null || raw.isBlank()) return new ArrayList<>();
        try {
            Object parsed = JsonCodec.parse(raw);
            if (parsed instanceof List<?> list) {
                List<Map<String, Object>> out = new ArrayList<>();
                for (Object item : list) {
                    if (item instanceof Map<?, ?> m) {
                        out.add((Map<String, Object>) m);
                    }
                }
                return out;
            }
        } catch (RuntimeException ex) {
            System.err.println("[JsonPersistence] Corrupt JSON ignored in " + path + ": " + ex.getMessage());
        }
        return new ArrayList<>();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> readMapSafe(Path path) {
        String raw = readTextSafe(path);
        if (raw == null || raw.isBlank()) return new LinkedHashMap<>();
        try {
            Object parsed = JsonCodec.parse(raw);
            if (parsed instanceof Map<?, ?> map) {
                return (Map<String, Object>) map;
            }
        } catch (RuntimeException ex) {
            System.err.println("[JsonPersistence] Corrupt JSON ignored in " + path + ": " + ex.getMessage());
        }
        return new LinkedHashMap<>();
    }

    @Override
    public synchronized Optional<UserAccount> findUserByUsername(String username) {
        if (username == null) return Optional.empty();
        String target = username.trim().toLowerCase();
        for (UserAccount u : findAllUsers()) {
            if (u.getUsername().toLowerCase().equals(target)) {
                return Optional.of(u);
            }
        }
        return Optional.empty();
    }

    @Override
    public synchronized Optional<UserAccount> findUserByEmail(String email) {
        if (email == null) return Optional.empty();
        String target = email.trim().toLowerCase();
        if (target.isEmpty()) return Optional.empty();
        for (UserAccount u : findAllUsers()) {
            if (u.getEmail() != null && u.getEmail().trim().toLowerCase().equals(target)) {
                return Optional.of(u);
            }
        }
        return Optional.empty();
    }

    @Override
    public synchronized List<UserAccount> findAllUsers() {
        List<UserAccount> users = new ArrayList<>();
        for (Map<String, Object> m : readListSafe(usersFile)) {
            try {
                UserAccount u = new UserAccount();
                u.setUserId(str(m.get("userId"), ""));
                u.setUsername(str(m.get("username"), ""));
                u.setEmail(str(m.get("email"), ""));
                u.setPasswordHash(str(m.get("passwordHash"), ""));
                u.setSalt(str(m.get("salt"), ""));
                u.setSecurityQuestion(str(m.get("securityQuestion"), "First relic you ever found?"));
                u.setSecurityAnswerHash(str(m.get("securityAnswerHash"), ""));
                u.setRankTitle(str(m.get("rankTitle"), "PENITENT · RANK I"));
                u.setCreatedAt(str(m.get("createdAt"), ""));
                u.setFailedLoginAttempts(numInt(m.get("failedLoginAttempts"), 0));
                u.setLockedUntilEpochMs(numLong(m.get("lockedUntilEpochMs"), 0L));
                users.add(u);
            } catch (IllegalArgumentException ignored) { }
        }
        return users;
    }

    @Override
    public synchronized void saveUser(UserAccount user) {
        List<UserAccount> users = findAllUsers();
        boolean replaced = false;
        for (int i = 0; i < users.size(); i++) {
            if (users.get(i).getUserId().equals(user.getUserId())) {
                users.set(i, user);
                replaced = true;
                break;
            }
        }
        if (!replaced) users.add(user);

        List<Map<String, Object>> serialized = new ArrayList<>();
        for (UserAccount u : users) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("userId", u.getUserId());
            m.put("username", u.getUsername());
            m.put("email", u.getEmail());
            m.put("passwordHash", u.getPasswordHash());
            m.put("salt", u.getSalt());
            m.put("securityQuestion", u.getSecurityQuestion());
            m.put("securityAnswerHash", u.getSecurityAnswerHash());
            m.put("rankTitle", u.getRankTitle());
            m.put("createdAt", u.getCreatedAt());
            m.put("failedLoginAttempts", u.getFailedLoginAttempts());
            m.put("lockedUntilEpochMs", u.getLockedUntilEpochMs());
            serialized.add(m);
        }
        writeTextSafe(usersFile, JsonCodec.stringify(serialized));
    }

    /**
     * Removes a user and all of their associated progress and settings so deleted
     * accounts do not leave orphaned data behind.
     */
    @Override
    public synchronized void deleteUser(String userId) {
        if (userId == null) return;
        List<UserAccount> users = findAllUsers();
        users.removeIf(u -> userId.equals(u.getUserId()));
        List<Map<String, Object>> serialized = new ArrayList<>();
        for (UserAccount u : users) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("userId", u.getUserId());
            m.put("username", u.getUsername());
            m.put("email", u.getEmail());
            m.put("passwordHash", u.getPasswordHash());
            m.put("salt", u.getSalt());
            m.put("securityQuestion", u.getSecurityQuestion());
            m.put("securityAnswerHash", u.getSecurityAnswerHash());
            m.put("rankTitle", u.getRankTitle());
            m.put("createdAt", u.getCreatedAt());
            m.put("failedLoginAttempts", u.getFailedLoginAttempts());
            m.put("lockedUntilEpochMs", u.getLockedUntilEpochMs());
            serialized.add(m);
        }
        writeTextSafe(usersFile, JsonCodec.stringify(serialized));

        Map<String, Object> allProg = readMapSafe(progressFile);
        allProg.remove(userId);
        writeTextSafe(progressFile, JsonCodec.stringify(allProg));

        Map<String, Object> allSettings = readMapSafe(settingsFile);
        allSettings.remove(userId);
        writeTextSafe(settingsFile, JsonCodec.stringify(allSettings));
    }

    @SuppressWarnings("unchecked")
    @Override
    public synchronized PlayerProgress loadProgress(String userId) {
        PlayerProgress prog = new PlayerProgress(userId);
        if (userId == null) return prog;
        Map<String, Object> allProg = readMapSafe(progressFile);
        Object raw = allProg.get(userId);
        if (!(raw instanceof Map<?, ?> m)) return prog;

        prog.setUnlockedLevels(strList(m.get("unlockedLevels")));
        prog.setCompletedLevels(strList(m.get("completedLevels")));
        prog.setDefeatedBosses(strList(m.get("defeatedBosses")));
        if (m.get("bestScoresByLevel") instanceof Map<?, ?> scoresMap) {
            for (Map.Entry<?, ?> e : scoresMap.entrySet()) {
                prog.putBestScore(String.valueOf(e.getKey()), numInt(e.getValue(), 0));
            }
        }
        if (m.get("bestTimesByLevel") instanceof Map<?, ?> timesMap) {
            for (Map.Entry<?, ?> e : timesMap.entrySet()) {
                prog.putBestTime(String.valueOf(e.getKey()), numDouble(e.getValue(), 0.0));
            }
        }
        prog.setTotalScore(numInt(m.get("totalScore"), prog.getTotalScore()));
        prog.setEssences(numInt(m.get("essences"), 0));
        prog.setXp(numInt(m.get("xp"), 0));
        prog.setWarriorLevel(numInt(m.get("warriorLevel"), 1));
        prog.setSkillPoints(numInt(m.get("skillPoints"), 0));
        prog.setVitalityRank(numInt(m.get("vitalityRank"), 0));
        prog.setMightRank(numInt(m.get("mightRank"), 0));
        prog.setAgilityRank(numInt(m.get("agilityRank"), 0));
        prog.setMasteryRank(numInt(m.get("masteryRank"), 0));
        prog.setAchievements(strList(m.get("achievements")));
        prog.setDeaths(numInt(m.get("deaths"), 0));
        prog.setTimePlayedSeconds(numLong(m.get("timePlayedSeconds"), 0L));
        prog.setLastPlayedLevelId(str(m.get("lastPlayedLevelId"), "LEVEL_1"));
        if (m.get("loadout") instanceof Map<?, ?> lmap) {
            EquipmentLoadout lo = new EquipmentLoadout();
            lo.setUnlockedWeapons(strList(lmap.get("unlockedWeapons")));
            lo.setUnlockedGear(strList(lmap.get("unlockedGear")));
            lo.setWeapon(WeaponStyle.fromName(str(lmap.get("weapon"), WeaponStyle.TWIN_CURVED.name())));
            lo.equipItem(EquipmentItem.fromName(str(lmap.get("helm"), ""), EquipmentItem.Slot.HELM));
            lo.equipItem(EquipmentItem.fromName(str(lmap.get("armor"), ""), EquipmentItem.Slot.ARMOR));
            lo.equipItem(EquipmentItem.fromName(str(lmap.get("gloves"), ""), EquipmentItem.Slot.GLOVES));
            lo.equipItem(EquipmentItem.fromName(str(lmap.get("boots"), ""), EquipmentItem.Slot.BOOTS));
            lo.equipItem(EquipmentItem.fromName(str(lmap.get("accessory"), ""), EquipmentItem.Slot.ACCESSORY));
            prog.setLoadout(lo);
        }
        return prog;
    }

    @Override
    public synchronized void saveProgress(PlayerProgress progress) {
        if (progress == null || progress.getUserId() == null) return;
        Map<String, Object> allProg = readMapSafe(progressFile);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("unlockedLevels", progress.getUnlockedLevelsList());
        m.put("completedLevels", progress.getCompletedLevelsList());
        m.put("defeatedBosses", progress.getDefeatedBossesList());
        m.put("bestScoresByLevel", new LinkedHashMap<>(progress.getBestScoresByLevel()));
        m.put("bestTimesByLevel", new LinkedHashMap<>(progress.getBestTimesByLevel()));
        m.put("totalScore", progress.getTotalScore());
        m.put("essences", progress.getEssences());
        m.put("xp", progress.getXp());
        m.put("warriorLevel", progress.getWarriorLevel());
        m.put("skillPoints", progress.getSkillPoints());
        m.put("vitalityRank", progress.getVitalityRank());
        m.put("mightRank", progress.getMightRank());
        m.put("agilityRank", progress.getAgilityRank());
        m.put("masteryRank", progress.getMasteryRank());
        m.put("achievements", progress.getAchievementsList());
        m.put("deaths", progress.getDeaths());
        m.put("timePlayedSeconds", progress.getTimePlayedSeconds());
        m.put("lastPlayedLevelId", progress.getLastPlayedLevelId());
        EquipmentLoadout lo = progress.getLoadout();
        if (lo != null) {
            Map<String, Object> lm = new LinkedHashMap<>();
            lm.put("weapon", lo.getWeapon().name());
            lm.put("helm", lo.getItem(EquipmentItem.Slot.HELM).name());
            lm.put("armor", lo.getItem(EquipmentItem.Slot.ARMOR).name());
            lm.put("gloves", lo.getItem(EquipmentItem.Slot.GLOVES).name());
            lm.put("boots", lo.getItem(EquipmentItem.Slot.BOOTS).name());
            lm.put("accessory", lo.getItem(EquipmentItem.Slot.ACCESSORY).name());
            lm.put("unlockedWeapons", new ArrayList<>(lo.getUnlockedWeapons()));
            lm.put("unlockedGear", new ArrayList<>(lo.getUnlockedGear()));
            m.put("loadout", lm);
        }
        allProg.put(progress.getUserId(), m);
        writeTextSafe(progressFile, JsonCodec.stringify(allProg));
    }

    public synchronized boolean hasProgress(String userId) {
        if (userId == null) return false;
        Map<String, Object> allProg = readMapSafe(progressFile);
        return allProg.get(userId) instanceof Map<?, ?>;
    }

    @Override
    public synchronized List<LeaderboardEntry> loadLeaderboard() {
        List<LeaderboardEntry> entries = new ArrayList<>();
        for (Map<String, Object> m : readListSafe(scoresFile)) {
            LeaderboardEntry e = new LeaderboardEntry();
            e.setEntryId(str(m.get("entryId"), ""));
            e.setUserId(str(m.get("userId"), ""));
            e.setUsername(str(m.get("username"), "Unknown"));
            e.setLevelId(str(m.get("levelId"), "LEVEL_1"));
            e.setLevelName(str(m.get("levelName"), "Ancient Dungeon"));
            e.setScore(numInt(m.get("score"), 0));
            e.setCompletionTimeSeconds(numDouble(m.get("completionTimeSeconds"), 0.0));
            e.setDeathsInRun(numInt(m.get("deathsInRun"), 0));
            e.setBossesDefeated(numInt(m.get("bossesDefeated"), 0));
            e.setRecordedAt(str(m.get("recordedAt"), ""));
            entries.add(e);
        }
        Collections.sort(entries);
        return entries;
    }

    /**
     * Keeps only the top 100 leaderboard entries after sorting, preventing the
     * scores file from growing without bound as runs accumulate.
     */
    @Override
    public synchronized void addLeaderboardEntry(LeaderboardEntry entry) {
        if (entry == null) return;
        List<LeaderboardEntry> all = loadLeaderboard();
        all.add(entry);
        Collections.sort(all);
        if (all.size() > 100) {
            all = new ArrayList<>(all.subList(0, 100));
        }
        List<Map<String, Object>> serialized = new ArrayList<>();
        for (LeaderboardEntry e : all) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("entryId", e.getEntryId());
            m.put("userId", e.getUserId());
            m.put("username", e.getUsername());
            m.put("levelId", e.getLevelId());
            m.put("levelName", e.getLevelName());
            m.put("score", e.getScore());
            m.put("completionTimeSeconds", e.getCompletionTimeSeconds());
            m.put("deathsInRun", e.getDeathsInRun());
            m.put("bossesDefeated", e.getBossesDefeated());
            m.put("recordedAt", e.getRecordedAt());
            serialized.add(m);
        }
        writeTextSafe(scoresFile, JsonCodec.stringify(serialized));
    }

    @Override
    public synchronized GameSettings loadSettings(String userId) {
        GameSettings s = new GameSettings();
        if (userId == null) return s;
        Map<String, Object> all = readMapSafe(settingsFile);
        Object raw = all.get(userId);
        if (!(raw instanceof Map<?, ?> m)) return s;

        s.setMovementSpeedPercent(numInt(m.get("movementSpeedPercent"), 70));
        s.setMouseSensitivityPercent(numInt(m.get("mouseSensitivityPercent"), 50));
        s.setCameraLookAheadPercent(numInt(m.get("cameraLookAheadPercent"), 60));
        s.setMasterVolumePercent(numInt(m.get("masterVolumePercent"), 80));
        s.setMusicVolumePercent(numInt(m.get("musicVolumePercent"), 55));
        s.setSfxVolumePercent(numInt(m.get("sfxVolumePercent"), 70));
        s.setHudOpacityPercent(numInt(m.get("hudOpacityPercent"), 85));
        s.setShowDamageNumbers(bool(m.get("showDamageNumbers"), true));
        s.setScreenShake(bool(m.get("screenShake"), true));
        s.setMuted(bool(m.get("muted"), false));
        return s;
    }

    @Override
    public synchronized void saveSettings(String userId, GameSettings s) {
        if (userId == null || s == null) return;
        Map<String, Object> all = readMapSafe(settingsFile);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("movementSpeedPercent", s.getMovementSpeedPercent());
        m.put("mouseSensitivityPercent", s.getMouseSensitivityPercent());
        m.put("cameraLookAheadPercent", s.getCameraLookAheadPercent());
        m.put("masterVolumePercent", s.getMasterVolumePercent());
        m.put("musicVolumePercent", s.getMusicVolumePercent());
        m.put("sfxVolumePercent", s.getSfxVolumePercent());
        m.put("hudOpacityPercent", s.getHudOpacityPercent());
        m.put("showDamageNumbers", s.isShowDamageNumbers());
        m.put("screenShake", s.isScreenShake());
        m.put("muted", s.isMuted());
        all.put(userId, m);
        writeTextSafe(settingsFile, JsonCodec.stringify(all));
    }

    public synchronized boolean hasSettings(String userId) {
        if (userId == null) return false;
        Map<String, Object> all = readMapSafe(settingsFile);
        return all.get(userId) instanceof Map<?, ?>;
    }

    @Override
    public synchronized String getRememberedUsername() {
        Map<String, Object> m = readMapSafe(sessionFile);
        return str(m.get("rememberedUsername"), "");
    }

    @Override
    public synchronized void setRememberedUsername(String username) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("rememberedUsername", username == null ? "" : username.trim());
        writeTextSafe(sessionFile, JsonCodec.stringify(m));
    }

    private static String str(Object o, String fallback) {
        return o == null ? fallback : String.valueOf(o);
    }

    private static int numInt(Object o, int fallback) {
        return o instanceof Number n ? n.intValue() : fallback;
    }

    private static long numLong(Object o, long fallback) {
        return o instanceof Number n ? n.longValue() : fallback;
    }

    private static double numDouble(Object o, double fallback) {
        return o instanceof Number n ? n.doubleValue() : fallback;
    }

    private static boolean bool(Object o, boolean fallback) {
        return o instanceof Boolean b ? b : fallback;
    }

    private static List<String> strList(Object o) {
        List<String> out = new ArrayList<>();
        if (o instanceof List<?> list) {
            for (Object item : list) {
                if (item != null) out.add(String.valueOf(item));
            }
        }
        return out;
    }
}
