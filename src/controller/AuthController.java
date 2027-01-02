package controller;

import dao.PersistenceRepository;
import model.UserAccount;

import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Handles account registration, sign-in, password recovery and session state.
 * <p>
 * Security rules enforced here:
 * <ul>
 *   <li>Passwords and security answers are salted and hashed via {@link PasswordHasher}.</li>
 *   <li>Five consecutive wrong passwords temporarily lock the account for 30 seconds.</li>
 *   <li>Recovery requires the security answer; a successful reset re-salts the hashes.</li>
 * </ul>
 * Every operation returns an {@link AuthResult} with a user-facing message instead of
 * throwing, so the view layer can display feedback directly.
 */
public class AuthController {
    public static final int MAX_FAILED_ATTEMPTS = 5;
    private static final long LOCKOUT_DURATION_MS = 30_000L;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    public static final class AuthResult {
        private final boolean success;
        private final String message;
        private final UserAccount account;

        private AuthResult(boolean success, String message, UserAccount account) {
            this.success = success;
            this.message = message;
            this.account = account;
        }

        public static AuthResult ok(String message, UserAccount account) {
            return new AuthResult(true, message, account);
        }

        public static AuthResult fail(String message) {
            return new AuthResult(false, message, null);
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public UserAccount getAccount() { return account; }
    }

    private final PersistenceRepository repository;
    private UserAccount currentUser;

    public AuthController(PersistenceRepository repository) {
        this.repository = repository;
    }

    /**
     * Creates a new account after validating the email format, username length,
     * matching passwords and a non-empty security answer. Both email and username
     * must be unique (case-insensitive via the repository lookup).
     */
    public AuthResult register(
            String email,
            String username,
            String password,
            String confirmPassword,
            String securityQuestion,
            String securityAnswer) {
        String cleanEmail = email == null ? "" : email.trim().toLowerCase();
        if (cleanEmail.isEmpty() || !EMAIL_PATTERN.matcher(cleanEmail).matches()) {
            return AuthResult.fail("Enter a valid email address.");
        }
        String cleanUser = username == null ? "" : username.trim();
        if (cleanUser.length() < 3) {
            return AuthResult.fail("Username must be at least 3 characters.");
        }
        if (password == null || password.length() < 4) {
            return AuthResult.fail("Password must be at least 4 characters.");
        }
        if (!password.equals(confirmPassword)) {
            return AuthResult.fail("Passwords do not match.");
        }
        if (securityAnswer == null || securityAnswer.trim().isEmpty()) {
            return AuthResult.fail("Security answer is required for recovery.");
        }
        if (repository.findUserByEmail(cleanEmail).isPresent()) {
            return AuthResult.fail("Email '" + cleanEmail + "' is already registered.");
        }
        if (repository.findUserByUsername(cleanUser).isPresent()) {
            return AuthResult.fail("Username '" + cleanUser + "' is already registered.");
        }

        String salt = PasswordHasher.generateSalt();
        String pwHash = PasswordHasher.hash(password, salt);
        String ansHash = PasswordHasher.hash(securityAnswer.trim().toLowerCase(), salt);
        UserAccount account = new UserAccount(
                UUID.randomUUID().toString(),
                cleanUser,
                pwHash,
                salt,
                securityQuestion,
                ansHash
        );
        account.setEmail(cleanEmail);
        repository.saveUser(account);
        return AuthResult.ok("Account created for " + cleanUser + ". You may now sign in.", account);
    }

    /**
     * Resolves an account by username first, then by email when the identifier
     * looks like an address. Shared by login and password recovery.
     */
    private Optional<UserAccount> findByIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) return Optional.empty();
        String clean = identifier.trim();
        Optional<UserAccount> byName = repository.findUserByUsername(clean);
        if (byName.isPresent()) return byName;
        if (clean.contains("@")) return repository.findUserByEmail(clean);
        return Optional.empty();
    }

    /**
     * Authenticates a user by email or username.
     * <p>
     * Failure path: each wrong password increments the stored attempt counter and
     * reports how many tries remain. Reaching {@link #MAX_FAILED_ATTEMPTS} sets a
     * 30-second lockout timestamp and resets the counter. Success clears both fields,
     * records the "remember me" preference and stores the active session user.
     */
    public AuthResult login(String identifier, String password, boolean rememberMe) {
        String cleanId = identifier == null ? "" : identifier.trim();
        if (cleanId.isEmpty() || password == null || password.isEmpty()) {
            return AuthResult.fail("Please enter both email or username and password.");
        }

        Optional<UserAccount> opt = findByIdentifier(cleanId);
        if (opt.isEmpty()) {
            return AuthResult.fail("Invalid credentials — account not found.");
        }

        UserAccount account = opt.get();
        long now = System.currentTimeMillis();
        if (account.isLockedOut(now)) {
            long secLeft = Math.max(1L, (account.getLockedUntilEpochMs() - now) / 1000L);
            return AuthResult.fail("Account locked. Try again in " + secLeft + "s.");
        }

        if (!PasswordHasher.verify(password, account.getSalt(), account.getPasswordHash())) {
            int attempts = account.getFailedLoginAttempts() + 1;
            account.setFailedLoginAttempts(attempts);
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                account.setLockedUntilEpochMs(now + LOCKOUT_DURATION_MS);
                account.setFailedLoginAttempts(0);
                repository.saveUser(account);
                return AuthResult.fail("Too many failed attempts — locked for 30s.");
            }
            repository.saveUser(account);
            int remaining = MAX_FAILED_ATTEMPTS - attempts;
            return AuthResult.fail("Invalid credentials — " + remaining
                    + (remaining == 1 ? " attempt" : " attempts") + " remaining before lockout.");
        }

        account.setFailedLoginAttempts(0);
        account.setLockedUntilEpochMs(0L);
        repository.saveUser(account);
        repository.setRememberedUsername(rememberMe ? account.getUsername() : "");
        this.currentUser = account;
        return AuthResult.ok("Welcome back, " + account.getUsername() + ".", account);
    }

    public Optional<String> lookupSecurityQuestion(String identifier) {
        return findByIdentifier(identifier).map(UserAccount::getSecurityQuestion);
    }

    /**
     * Resets the password after verifying the security answer. A fresh salt is
     * generated and used to re-hash both the new password and the answer so old
     * hashes cannot be replayed. Any lockout state is cleared as well.
     */
    public AuthResult recoverPassword(String identifier, String securityAnswer, String newPassword) {
        String cleanId = identifier == null ? "" : identifier.trim();
        if (cleanId.isEmpty() || securityAnswer == null || securityAnswer.isBlank()) {
            return AuthResult.fail("Enter email or username and security answer.");
        }
        if (newPassword == null || newPassword.length() < 4) {
            return AuthResult.fail("New password must be at least 4 characters.");
        }
        Optional<UserAccount> opt = findByIdentifier(cleanId);
        if (opt.isEmpty()) {
            return AuthResult.fail("No account found for '" + cleanId + "'.");
        }
        UserAccount account = opt.get();
        String normalizedAnswer = securityAnswer.trim().toLowerCase();
        if (!PasswordHasher.verify(normalizedAnswer, account.getSalt(), account.getSecurityAnswerHash())) {
            return AuthResult.fail("Security answer does not match.");
        }

        String newSalt = PasswordHasher.generateSalt();
        account.setSalt(newSalt);
        account.setPasswordHash(PasswordHasher.hash(newPassword, newSalt));

        account.setSecurityAnswerHash(PasswordHasher.hash(normalizedAnswer, newSalt));
        account.setFailedLoginAttempts(0);
        account.setLockedUntilEpochMs(0L);
        repository.saveUser(account);
        return AuthResult.ok("Password reset complete. You can now sign in.", account);
    }

    /**
     * Changes the password of the signed-in user after re-checking the current one.
     */
    public AuthResult changePasswordForCurrentUser(String oldPassword, String newPassword) {
        if (currentUser == null) return AuthResult.fail("No active session.");
        if (!PasswordHasher.verify(oldPassword, currentUser.getSalt(), currentUser.getPasswordHash())) {
            return AuthResult.fail("Current password is incorrect.");
        }
        if (newPassword == null || newPassword.length() < 4) {
            return AuthResult.fail("New password must be at least 4 characters.");
        }
        currentUser.setPasswordHash(PasswordHasher.hash(newPassword, currentUser.getSalt()));
        repository.saveUser(currentUser);
        return AuthResult.ok("Password updated.", currentUser);
    }

    public void deleteCurrentUser() {
        if (currentUser != null) {
            repository.deleteUser(currentUser.getUserId());
            currentUser = null;
        }
    }

    public void logout() {
        this.currentUser = null;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public UserAccount getCurrentUser() {
        return currentUser;
    }

    public String getRememberedUsername() {
        return repository.getRememberedUsername();
    }
}
