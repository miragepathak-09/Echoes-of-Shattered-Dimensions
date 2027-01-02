package dao;

import database.DatabaseConfig;
import model.EquipmentItem;
import model.EquipmentLoadout;
import model.GameSettings;
import model.LeaderboardEntry;
import model.PlayerProgress;
import model.UserAccount;
import model.WeaponStyle;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * JDBC-backed implementation of {@link PersistenceRepository}.
 * <p>
 * Every statement uses {@link PreparedStatement} parameters to avoid SQL injection,
 * and writes rely on MySQL's {@code ON DUPLICATE KEY UPDATE} for upserts. If any
 * query fails, {@link DatabaseConfig#markMysqlUnavailable()} flips the shared flag
 * so the rest of the session degrades gracefully to local JSON persistence.
 */
public class MySqlPersistenceRepository implements PersistenceRepository {
    private final DatabaseConfig dbConfig;

    public MySqlPersistenceRepository(DatabaseConfig dbConfig) {
        this.dbConfig = dbConfig;
    }

    @Override
    public Optional<UserAccount> findUserByUsername(String username) {
        if (!dbConfig.isMysqlAvailable() || username == null) return Optional.empty();
        String sql = "SELECT * FROM users WHERE LOWER(username) = LOWER(?) LIMIT 1";
        try (Connection c = dbConfig.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapUser(rs));
                }
            }
        } catch (SQLException ex) {
            dbConfig.markMysqlUnavailable();
        }
        return Optional.empty();
    }

    @Override
    public Optional<UserAccount> findUserByEmail(String email) {
        if (!dbConfig.isMysqlAvailable() || email == null || email.isBlank()) return Optional.empty();
        String sql = "SELECT * FROM users WHERE LOWER(email) = LOWER(?) AND email <> '' LIMIT 1";
        try (Connection c = dbConfig.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapUser(rs));
                }
            }
        } catch (SQLException ex) {
            dbConfig.markMysqlUnavailable();
        }
        return Optional.empty();
    }

    @Override
    public List<UserAccount> findAllUsers() {
        List<UserAccount> out = new ArrayList<>();
        if (!dbConfig.isMysqlAvailable()) return out;
        String sql = "SELECT * FROM users ORDER BY created_at ASC";
        try (Connection c = dbConfig.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(mapUser(rs));
            }
        } catch (SQLException ex) {
            dbConfig.markMysqlUnavailable();
        }
        return out;
    }

    @Override
    public void saveUser(UserAccount u) {
        if (!dbConfig.isMysqlAvailable() || u == null) return;
        String sql = """
            INSERT INTO users (user_id, username, email, password_hash, salt, security_question,
                               security_answer_hash, rank_title, created_at, failed_attempts, locked_until_ms)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                username = VALUES(username),
                email = VALUES(email),
                password_hash = VALUES(password_hash),
                salt = VALUES(salt),
                security_question = VALUES(security_question),
                security_answer_hash = VALUES(security_answer_hash),
                rank_title = VALUES(rank_title),
                failed_attempts = VALUES(failed_attempts),
                locked_until_ms = VALUES(locked_until_ms)
        """;
        try (Connection c = dbConfig.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, u.getUserId());
            ps.setString(2, u.getUsername());
            ps.setString(3, u.getEmail() == null ? "" : u.getEmail());
            ps.setString(4, u.getPasswordHash());
            ps.setString(5, u.getSalt());
            ps.setString(6, u.getSecurityQuestion());
            ps.setString(7, u.getSecurityAnswerHash());
            ps.setString(8, u.getRankTitle());
            ps.setString(9, u.getCreatedAt());
            ps.setInt(10, u.getFailedLoginAttempts());
            ps.setLong(11, u.getLockedUntilEpochMs());
            ps.executeUpdate();
        } catch (SQLException ex) {
            dbConfig.markMysqlUnavailable();
        }
    }

    @Override
    public void deleteUser(String userId) {
        if (!dbConfig.isMysqlAvailable() || userId == null) return;
        String sql = "DELETE FROM users WHERE user_id = ?";
        try (Connection c = dbConfig.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            dbConfig.markMysqlUnavailable();
        }
    }

    @Override
    public PlayerProgress loadProgress(String userId) {
        return fetchProgress(userId).orElseGet(() -> new PlayerProgress(userId));
    }

    /**
     * Fetches a progress row and maps it back into a {@link PlayerProgress}.
     * Returns an empty optional when MySQL is unavailable or the user has no row,
     * which lets the hybrid repository fall back to JSON data.
     */
    public Optional<PlayerProgress> fetchProgress(String userId) {
        if (!dbConfig.isMysqlAvailable() || userId == null) return Optional.empty();
        String sql = "SELECT * FROM player_progress WHERE user_id = ? LIMIT 1";
        try (Connection c = dbConfig.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    PlayerProgress prog = new PlayerProgress(userId);
                    prog.setUnlockedLevels(parseStringList(rs.getString("unlocked_levels")));
                    prog.setCompletedLevels(parseStringList(rs.getString("completed_levels")));
                    prog.setDefeatedBosses(parseStringList(rs.getString("defeated_bosses")));
                    Map<String, Object> scoresMap = parseMap(rs.getString("best_scores_json"));
                    for (Map.Entry<String, Object> e : scoresMap.entrySet()) {
                        prog.putBestScore(e.getKey(), numInt(e.getValue(), 0));
                    }
                    Map<String, Object> timesMap = parseMap(rs.getString("best_times_json"));
                    for (Map.Entry<String, Object> e : timesMap.entrySet()) {
                        prog.putBestTime(e.getKey(), numDouble(e.getValue(), 0.0));
                    }
                    prog.setTotalScore(rs.getInt("total_score"));
                    prog.setEssences(rs.getInt("essences"));
                    prog.setXp(rs.getInt("xp"));
                    prog.setWarriorLevel(rs.getInt("warrior_level"));
                    prog.setSkillPoints(rs.getInt("skill_points"));
                    prog.setVitalityRank(rs.getInt("vitality_rank"));
                    prog.setMightRank(rs.getInt("might_rank"));
                    prog.setAgilityRank(rs.getInt("agility_rank"));
                    prog.setMasteryRank(rs.getInt("mastery_rank"));
                    prog.setAchievements(parseStringList(rs.getString("achievements_json")));
                    Map<String, Object> lmap = parseMap(rs.getString("loadout_json"));
                    if (!lmap.isEmpty()) {
                        EquipmentLoadout lo = new EquipmentLoadout();
                        lo.setUnlockedWeapons(parseStringList(lmap.get("unlockedWeapons")));
                        lo.setUnlockedGear(parseStringList(lmap.get("unlockedGear")));
                        lo.setWeapon(WeaponStyle.fromName(str(lmap.get("weapon"), WeaponStyle.TWIN_CURVED.name())));
                        lo.equipItem(EquipmentItem.fromName(str(lmap.get("helm"), ""), EquipmentItem.Slot.HELM));
                        lo.equipItem(EquipmentItem.fromName(str(lmap.get("armor"), ""), EquipmentItem.Slot.ARMOR));
                        lo.equipItem(EquipmentItem.fromName(str(lmap.get("gloves"), ""), EquipmentItem.Slot.GLOVES));
                        lo.equipItem(EquipmentItem.fromName(str(lmap.get("boots"), ""), EquipmentItem.Slot.BOOTS));
                        lo.equipItem(EquipmentItem.fromName(str(lmap.get("accessory"), ""), EquipmentItem.Slot.ACCESSORY));
                        prog.setLoadout(lo);
                    }
                    prog.setDeaths(rs.getInt("deaths"));
                    prog.setTimePlayedSeconds(rs.getLong("time_played_seconds"));
                    prog.setLastPlayedLevelId(rs.getString("last_played_level_id"));
                    return Optional.of(prog);
                }
            }
        } catch (SQLException ex) {
            dbConfig.markMysqlUnavailable();
        }
        return Optional.empty();
    }

    @Override
    public void saveProgress(PlayerProgress p) {
        if (!dbConfig.isMysqlAvailable() || p == null) return;
        String sql = """
            INSERT INTO player_progress (user_id, unlocked_levels, completed_levels, defeated_bosses,
                                         best_scores_json, best_times_json, total_score, essences,
                                         xp, warrior_level, skill_points, vitality_rank, might_rank,
                                         agility_rank, mastery_rank, achievements_json, loadout_json,
                                         deaths, time_played_seconds, last_played_level_id)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                unlocked_levels = VALUES(unlocked_levels),
                completed_levels = VALUES(completed_levels),
                defeated_bosses = VALUES(defeated_bosses),
                best_scores_json = VALUES(best_scores_json),
                best_times_json = VALUES(best_times_json),
                total_score = VALUES(total_score),
                essences = VALUES(essences),
                xp = VALUES(xp),
                warrior_level = VALUES(warrior_level),
                skill_points = VALUES(skill_points),
                vitality_rank = VALUES(vitality_rank),
                might_rank = VALUES(might_rank),
                agility_rank = VALUES(agility_rank),
                mastery_rank = VALUES(mastery_rank),
                achievements_json = VALUES(achievements_json),
                loadout_json = VALUES(loadout_json),
                deaths = VALUES(deaths),
                time_played_seconds = VALUES(time_played_seconds),
                last_played_level_id = VALUES(last_played_level_id)
        """;
        EquipmentLoadout lo = p.getLoadout() != null ? p.getLoadout() : new EquipmentLoadout();
        Map<String, Object> lm = new LinkedHashMap<>();
        lm.put("weapon", lo.getWeapon().name());
        lm.put("helm", lo.getItem(EquipmentItem.Slot.HELM).name());
        lm.put("armor", lo.getItem(EquipmentItem.Slot.ARMOR).name());
        lm.put("gloves", lo.getItem(EquipmentItem.Slot.GLOVES).name());
        lm.put("boots", lo.getItem(EquipmentItem.Slot.BOOTS).name());
        lm.put("accessory", lo.getItem(EquipmentItem.Slot.ACCESSORY).name());
        lm.put("unlockedWeapons", new ArrayList<>(lo.getUnlockedWeapons()));
        lm.put("unlockedGear", new ArrayList<>(lo.getUnlockedGear()));
        try (Connection c = dbConfig.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.getUserId());
            ps.setString(2, JsonCodec.stringify(p.getUnlockedLevelsList()));
            ps.setString(3, JsonCodec.stringify(p.getCompletedLevelsList()));
            ps.setString(4, JsonCodec.stringify(p.getDefeatedBossesList()));
            ps.setString(5, JsonCodec.stringify(new LinkedHashMap<>(p.getBestScoresByLevel())));
            ps.setString(6, JsonCodec.stringify(new LinkedHashMap<>(p.getBestTimesByLevel())));
            ps.setInt(7, p.getTotalScore());
            ps.setInt(8, p.getEssences());
            ps.setInt(9, p.getXp());
            ps.setInt(10, p.getWarriorLevel());
            ps.setInt(11, p.getSkillPoints());
            ps.setInt(12, p.getVitalityRank());
            ps.setInt(13, p.getMightRank());
            ps.setInt(14, p.getAgilityRank());
            ps.setInt(15, p.getMasteryRank());
            ps.setString(16, JsonCodec.stringify(p.getAchievementsList()));
            ps.setString(17, JsonCodec.stringify(lm));
            ps.setInt(18, p.getDeaths());
            ps.setLong(19, p.getTimePlayedSeconds());
            ps.setString(20, p.getLastPlayedLevelId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            dbConfig.markMysqlUnavailable();
        }
    }

    @Override
    public List<LeaderboardEntry> loadLeaderboard() {
        List<LeaderboardEntry> out = new ArrayList<>();
        if (!dbConfig.isMysqlAvailable()) return out;
        String sql = "SELECT * FROM leaderboard_entries ORDER BY score DESC, completion_time_seconds ASC LIMIT 100";
        try (Connection c = dbConfig.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                LeaderboardEntry e = new LeaderboardEntry();
                e.setEntryId(rs.getString("entry_id"));
                e.setUserId(rs.getString("user_id"));
                e.setUsername(rs.getString("username"));
                e.setLevelId(rs.getString("level_id"));
                e.setLevelName(rs.getString("level_name"));
                e.setScore(rs.getInt("score"));
                e.setCompletionTimeSeconds(rs.getDouble("completion_time_seconds"));
                e.setDeathsInRun(rs.getInt("deaths_in_run"));
                e.setBossesDefeated(rs.getInt("bosses_defeated"));
                e.setRecordedAt(rs.getString("recorded_at"));
                out.add(e);
            }
        } catch (SQLException ex) {
            dbConfig.markMysqlUnavailable();
        }
        return out;
    }

    @Override
    public void addLeaderboardEntry(LeaderboardEntry e) {
        if (!dbConfig.isMysqlAvailable() || e == null) return;
        String sql = """
            INSERT INTO leaderboard_entries (entry_id, user_id, username, level_id, level_name,
                                             score, completion_time_seconds, deaths_in_run, bosses_defeated, recorded_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                username = VALUES(username),
                level_id = VALUES(level_id),
                level_name = VALUES(level_name),
                score = VALUES(score),
                completion_time_seconds = VALUES(completion_time_seconds),
                deaths_in_run = VALUES(deaths_in_run),
                bosses_defeated = VALUES(bosses_defeated),
                recorded_at = VALUES(recorded_at)
        """;
        try (Connection c = dbConfig.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, e.getEntryId());
            ps.setString(2, e.getUserId());
            ps.setString(3, e.getUsername());
            ps.setString(4, e.getLevelId());
            ps.setString(5, e.getLevelName());
            ps.setInt(6, e.getScore());
            ps.setDouble(7, e.getCompletionTimeSeconds());
            ps.setInt(8, e.getDeathsInRun());
            ps.setInt(9, e.getBossesDefeated());
            ps.setString(10, e.getRecordedAt());
            ps.executeUpdate();
        } catch (SQLException ex) {
            dbConfig.markMysqlUnavailable();
        }
    }

    @Override
    public GameSettings loadSettings(String userId) {
        GameSettings s = new GameSettings();
        if (!dbConfig.isMysqlAvailable() || userId == null) return s;
        String sql = "SELECT settings_json FROM user_settings WHERE user_id = ? LIMIT 1";
        try (Connection c = dbConfig.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Map<String, Object> m = parseMap(rs.getString("settings_json"));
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
                }
            }
        } catch (SQLException ex) {
            dbConfig.markMysqlUnavailable();
        }
        return s;
    }

    @Override
    public void saveSettings(String userId, GameSettings s) {
        if (!dbConfig.isMysqlAvailable() || userId == null || s == null) return;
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

        String sql = """
            INSERT INTO user_settings (user_id, settings_json)
            VALUES (?, ?)
            ON DUPLICATE KEY UPDATE settings_json = VALUES(settings_json)
        """;
        try (Connection c = dbConfig.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, userId);
            ps.setString(2, JsonCodec.stringify(m));
            ps.executeUpdate();
        } catch (SQLException ex) {
            dbConfig.markMysqlUnavailable();
        }
    }

    @Override
    public String getRememberedUsername() {
        return "";
    }

    @Override
    public void setRememberedUsername(String username) { }

    /**
     * Converts a JDBC {@link ResultSet} row into a {@link UserAccount} model.
     * Column names match the schema in {@code schema.sql} and {@link DatabaseConfig}.
     */
    private static UserAccount mapUser(ResultSet rs) throws SQLException {
        UserAccount u = new UserAccount();
        u.setUserId(rs.getString("user_id"));
        u.setUsername(rs.getString("username"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setSalt(rs.getString("salt"));
        u.setSecurityQuestion(rs.getString("security_question"));
        u.setSecurityAnswerHash(rs.getString("security_answer_hash"));
        u.setRankTitle(rs.getString("rank_title"));
        u.setCreatedAt(rs.getString("created_at"));
        u.setFailedLoginAttempts(rs.getInt("failed_attempts"));
        u.setLockedUntilEpochMs(rs.getLong("locked_until_ms"));
        return u;
    }

    private static String str(Object o, String fallback) {
        return o == null ? fallback : String.valueOf(o);
    }

    private static int numInt(Object o, int fallback) {
        return o instanceof Number n ? n.intValue() : fallback;
    }

    private static double numDouble(Object o, double fallback) {
        return o instanceof Number n ? n.doubleValue() : fallback;
    }

    private static boolean bool(Object o, boolean fallback) {
        return o instanceof Boolean b ? b : fallback;
    }

    private static Map<String, Object> parseMap(Object raw) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (raw == null) return out;
        try {
            Object parsed = raw instanceof String s ? JsonCodec.parse(s) : raw;
            if (parsed instanceof Map<?, ?> map) {
                for (Map.Entry<?, ?> e : map.entrySet()) {
                    out.put(String.valueOf(e.getKey()), e.getValue());
                }
            }
        } catch (RuntimeException ignored) { }
        return out;
    }

    /**
     * Parses a JSON array column into a list of strings, tolerating null or corrupt
     * content by returning an empty list instead of throwing.
     */
    private static List<String> parseStringList(Object raw) {
        List<String> out = new ArrayList<>();
        if (raw == null) return out;
        Object parsed = raw;
        if (raw instanceof String s) {
            if (s.isBlank()) return out;
            try {
                parsed = JsonCodec.parse(s);
            } catch (RuntimeException ex) {
                return out;
            }
        }
        if (parsed instanceof List<?> list) {
            for (Object item : list) {
                if (item != null) out.add(String.valueOf(item));
            }
        }
        return out;
    }
}
