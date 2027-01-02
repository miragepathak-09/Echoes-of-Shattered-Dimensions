package dao;

import model.GameSettings;
import model.LeaderboardEntry;
import model.PlayerProgress;
import model.UserAccount;

import java.util.List;
import java.util.Optional;

public interface PersistenceRepository {
    Optional<UserAccount> findUserByUsername(String username);
    Optional<UserAccount> findUserByEmail(String email);
    List<UserAccount> findAllUsers();
    void saveUser(UserAccount user);
    void deleteUser(String userId);

    PlayerProgress loadProgress(String userId);
    void saveProgress(PlayerProgress progress);

    List<LeaderboardEntry> loadLeaderboard();
    void addLeaderboardEntry(LeaderboardEntry entry);

    GameSettings loadSettings(String userId);
    void saveSettings(String userId, GameSettings settings);

    String getRememberedUsername();
    void setRememberedUsername(String username);
}
