package controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Stateless password hashing helper for the account system.
 * Passwords and security answers are never stored in plain text: they are
 * combined with a per-user random salt and digested with SHA-256.
 */
public final class PasswordHasher {
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {}

    /** Creates a fresh 16-byte salt, Base64-encoded for safe text storage. */
    public static String generateSalt() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    /**
     * Produces the hex-encoded SHA-256 digest of {@code rawValue} salted with
     * {@code salt}. The salt is folded into the digest input before the raw
     * value so identical passwords yield different hashes per account.
     */
    public static String hash(String rawValue, String salt) {
        if (rawValue == null || salt == null) {
            throw new IllegalArgumentException("Value and salt cannot be null.");
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt.getBytes(StandardCharsets.UTF_8));
            byte[] digest = md.digest(rawValue.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable.", ex);
        }
    }

    /**
     * Checks a candidate value against a stored hash. The digest comparison is
     * performed with {@link MessageDigest#isEqual} to stay constant-time.
     */
    public static boolean verify(String rawValue, String salt, String expectedHash) {
        if (rawValue == null || salt == null || expectedHash == null) return false;
        String computed = hash(rawValue, salt);
        return MessageDigest.isEqual(
                computed.getBytes(StandardCharsets.UTF_8),
                expectedHash.getBytes(StandardCharsets.UTF_8));
    }
}
