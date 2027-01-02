package dao;

import model.GameSettings;
import model.LeaderboardEntry;
import model.PlayerProgress;
import model.UserAccount;

import java.util.List;
import java.util.Optional;

/**
 * Storage abstraction used by the auth, progression, leaderboard and settings layers.
 * <p>
 * Concrete implementations back this contract with local JSON files, MySQL, or a
 * hybrid of both, so higher-level code never depends on where data actually lives.
 */
public interface PersistenceRepository {

    // ---- User accounts -------------------------------------------------

    Optional<UserAccount> findUserByUsername(String username);
    Optional<UserAccount> findUserByEmail(String email);
    List<UserAccount> findAllUsers();
    void saveUser(UserAccount user);
    void deleteUser(String userId);

    // ---- Per-user campaign progress ------------------------------------

    PlayerProgress loadProgress(String userId);
    void saveProgress(PlayerProgress progress);

    // ---- Global leaderboard --------------------------------------------

    List<LeaderboardEntry> loadLeaderboard();
    void addLeaderboardEntry(LeaderboardEntry entry);

    // ---- Per-user gameplay settings ------------------------------------

    GameSettings loadSettings(String userId);
    void saveSettings(String userId, GameSettings settings);

    // ---- "Remember me" session preference -------------------------------

    String getRememberedUsername();
    void setRememberedUsername(String username);
}
