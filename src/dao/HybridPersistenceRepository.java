package dao;

import database.DatabaseConfig;
import model.GameSettings;
import model.LeaderboardEntry;
import model.PlayerProgress;
import model.UserAccount;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Local-first repository that combines JSON files with MySQL.
 * <p>
 * Reads check the JSON cache first and only query MySQL when the cache misses,
 * copying any remote rows back into JSON so future reads stay fast and offline
 * play keeps working. Writes always hit JSON and, when MySQL is reachable, the
 * database as well so both stores stay in sync.
 */
public class HybridPersistenceRepository implements PersistenceRepository {
    private final JsonPersistenceRepository jsonRepo;
    private final MySqlPersistenceRepository mysqlRepo;
    private final DatabaseConfig dbConfig;

    public HybridPersistenceRepository() {
        this.dbConfig = new DatabaseConfig();
        this.jsonRepo = new JsonPersistenceRepository();
        this.mysqlRepo = new MySqlPersistenceRepository(dbConfig);
    }

    /**
     * Reports whether the MySQL side is currently reachable; useful for UI status hints.
     */
    public boolean isMysqlActive() {
        return dbConfig.isMysqlAvailable();
    }

    @Override
    public Optional<UserAccount> findUserByUsername(String username) {
        Optional<UserAccount> local = jsonRepo.findUserByUsername(username);
        if (local.isPresent()) return local;
        if (dbConfig.isMysqlAvailable()) {
            Optional<UserAccount> remote = mysqlRepo.findUserByUsername(username);
            remote.ifPresent(jsonRepo::saveUser);
            return remote;
        }
        return Optional.empty();
    }

    @Override
    public Optional<UserAccount> findUserByEmail(String email) {
        Optional<UserAccount> local = jsonRepo.findUserByEmail(email);
        if (local.isPresent()) return local;
        if (dbConfig.isMysqlAvailable()) {
            Optional<UserAccount> remote = mysqlRepo.findUserByEmail(email);
            remote.ifPresent(jsonRepo::saveUser);
            return remote;
        }
        return Optional.empty();
    }

    /**
     * Merges local and remote user lists, de-duplicating by user id and caching
     * any MySQL-only accounts locally.
     */
    @Override
    public List<UserAccount> findAllUsers() {
        List<UserAccount> out = new ArrayList<>(jsonRepo.findAllUsers());
        if (dbConfig.isMysqlAvailable()) {
            Set<String> seen = new HashSet<>();
            for (UserAccount u : out) {
                seen.add(u.getUserId());
            }
            for (UserAccount remote : mysqlRepo.findAllUsers()) {
                if (seen.add(remote.getUserId())) {
                    jsonRepo.saveUser(remote);
                    out.add(remote);
                }
            }
        }
        return out;
    }

    @Override
    public void saveUser(UserAccount user) {
        jsonRepo.saveUser(user);
        if (dbConfig.isMysqlAvailable()) {
            mysqlRepo.saveUser(user);
        }
    }

    @Override
    public void deleteUser(String userId) {
        jsonRepo.deleteUser(userId);
        if (dbConfig.isMysqlAvailable()) {
            mysqlRepo.deleteUser(userId);
        }
    }

    /**
     * Loads progress from the JSON cache when present, otherwise hydrates it from
     * MySQL and mirrors the result back to disk.
     */
    @Override
    public PlayerProgress loadProgress(String userId) {
        if (jsonRepo.hasProgress(userId)) {
            return jsonRepo.loadProgress(userId);
        }
        if (dbConfig.isMysqlAvailable()) {
            Optional<PlayerProgress> remote = mysqlRepo.fetchProgress(userId);
            if (remote.isPresent()) {
                jsonRepo.saveProgress(remote.get());
                return remote.get();
            }
        }
        return jsonRepo.loadProgress(userId);
    }

    @Override
    public void saveProgress(PlayerProgress progress) {
        jsonRepo.saveProgress(progress);
        if (dbConfig.isMysqlAvailable()) {
            mysqlRepo.saveProgress(progress);
        }
    }

    @Override
    public List<LeaderboardEntry> loadLeaderboard() {
        List<LeaderboardEntry> local = jsonRepo.loadLeaderboard();
        if (!local.isEmpty()) return local;
        if (dbConfig.isMysqlAvailable()) {
            return mysqlRepo.loadLeaderboard();
        }
        return local;
    }

    @Override
    public void addLeaderboardEntry(LeaderboardEntry entry) {
        jsonRepo.addLeaderboardEntry(entry);
        if (dbConfig.isMysqlAvailable()) {
            mysqlRepo.addLeaderboardEntry(entry);
        }
    }

    @Override
    public GameSettings loadSettings(String userId) {
        if (jsonRepo.hasSettings(userId)) {
            return jsonRepo.loadSettings(userId);
        }
        if (dbConfig.isMysqlAvailable()) {
            GameSettings remote = mysqlRepo.loadSettings(userId);
            jsonRepo.saveSettings(userId, remote);
            return remote;
        }
        return jsonRepo.loadSettings(userId);
    }

    @Override
    public void saveSettings(String userId, GameSettings settings) {
        jsonRepo.saveSettings(userId, settings);
        if (dbConfig.isMysqlAvailable()) {
            mysqlRepo.saveSettings(userId, settings);
        }
    }

    @Override
    public String getRememberedUsername() {
        return jsonRepo.getRememberedUsername();
    }

    @Override
    public void setRememberedUsername(String username) {
        jsonRepo.setRememberedUsername(username);
    }
}
