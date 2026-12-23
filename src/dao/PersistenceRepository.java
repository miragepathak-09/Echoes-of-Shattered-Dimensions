package dao;

import java.util.List;
import java.util.Optional;
import model.GameSettings;
import model.LeaderboardEntry;
import model.PlayerProgress;
import model.UserAccount;

public interface PersistenceRepository {
    Optional<UserAccount> findUserByUsername(String username);
    void saveUser(UserAccount user);
    void deleteUser(String userId);

    void setRememberedUsername(String username);
    String getRememberedUsername();

    PlayerProgress loadProgress(String userId);
    void saveProgress(PlayerProgress progress);
    void deleteProgress(String userId);

    GameSettings loadSettings(String userId);
    void saveSettings(String userId, GameSettings settings);
    void deleteSettings(String userId);

    List<LeaderboardEntry> loadLeaderboard();
    void addLeaderboardEntry(LeaderboardEntry entry);
}
