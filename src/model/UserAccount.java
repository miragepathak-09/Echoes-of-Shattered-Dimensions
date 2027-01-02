package model;

import java.time.Instant;
import java.util.Objects;

/**
 * Model representing a registered player account.
 * Holds credentials in hashed form only, along with recovery data and the
 * lockout counters used to throttle repeated failed login attempts.
 */
public class UserAccount {
    private String userId;
    private String username;
    private String email = "";
    private String passwordHash;
    private String salt;
    private String securityQuestion;
    private String securityAnswerHash;
    private String rankTitle;
    private String createdAt;
    private int failedLoginAttempts;
    private long lockedUntilEpochMs;

    public UserAccount() {
        this.rankTitle = "PENITENT · RANK I";
        this.createdAt = Instant.now().toString();
    }

    public UserAccount(
            String userId,
            String username,
            String passwordHash,
            String salt,
            String securityQuestion,
            String securityAnswerHash) {
        this();
        setUserId(userId);
        setUsername(username);
        setPasswordHash(passwordHash);
        setSalt(salt);
        setSecurityQuestion(securityQuestion);
        setSecurityAnswerHash(securityAnswerHash);
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("User ID cannot be empty.");
        }
        this.userId = userId.trim();
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        if (username == null || username.trim().length() < 3) {
            throw new IllegalArgumentException("Username must be at least 3 characters.");
        }
        this.username = username.trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email == null ? "" : email.trim();
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("Password hash cannot be empty.");
        }
        this.passwordHash = passwordHash;
    }

    public String getSalt() {
        return salt;
    }

    public void setSalt(String salt) {
        if (salt == null || salt.isBlank()) {
            throw new IllegalArgumentException("Salt cannot be empty.");
        }
        this.salt = salt;
    }

    public String getSecurityQuestion() {
        return securityQuestion;
    }

    public void setSecurityQuestion(String securityQuestion) {
        this.securityQuestion = (securityQuestion == null || securityQuestion.isBlank())
                ? "First relic you ever found?"
                : securityQuestion.trim();
    }

    public String getSecurityAnswerHash() {
        return securityAnswerHash;
    }

    public void setSecurityAnswerHash(String securityAnswerHash) {
        this.securityAnswerHash = securityAnswerHash == null ? "" : securityAnswerHash;
    }

    public String getRankTitle() {
        return rankTitle;
    }

    public void setRankTitle(String rankTitle) {
        this.rankTitle = (rankTitle == null || rankTitle.isBlank()) ? "PENITENT · RANK I" : rankTitle;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        if (createdAt != null && !createdAt.isBlank()) {
            this.createdAt = createdAt;
        }
    }

    public int getFailedLoginAttempts() {
        return failedLoginAttempts;
    }

    public void setFailedLoginAttempts(int failedLoginAttempts) {
        this.failedLoginAttempts = Math.max(0, failedLoginAttempts);
    }

    public long getLockedUntilEpochMs() {
        return lockedUntilEpochMs;
    }

    public void setLockedUntilEpochMs(long lockedUntilEpochMs) {
        this.lockedUntilEpochMs = Math.max(0L, lockedUntilEpochMs);
    }

    /** True while the account is still within its post-failure lockout window. */
    public boolean isLockedOut(long nowEpochMs) {
        return lockedUntilEpochMs > nowEpochMs;
    }

    /** Two accounts are considered equal when they share the same user id. */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof UserAccount other)) return false;
        return Objects.equals(userId, other.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId);
    }
}
