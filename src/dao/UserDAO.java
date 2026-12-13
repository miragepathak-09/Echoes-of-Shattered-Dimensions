package dao;

import database.DBConnection;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.HexFormat;

/**
 * All database work for player accounts: table creation, registration,
 * security-question lookup and password reset.
 */
public final class UserDAO {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static boolean tableReady;

    private UserDAO() {
    }

    /** Creates the users table automatically (once per application run). */
    public static synchronized void ensureTable() throws SQLException {
        if (tableReady) {
            return;
        }
        String sql = "CREATE TABLE IF NOT EXISTS users ("
                + "id INT AUTO_INCREMENT PRIMARY KEY,"
                + "username VARCHAR(50) NOT NULL UNIQUE,"
                + "password_hash CHAR(64) NOT NULL,"
                + "salt CHAR(32) NOT NULL,"
                + "security_question VARCHAR(255) NOT NULL,"
                + "security_answer_hash CHAR(64) NOT NULL,"
                + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP"
                + ") ENGINE=InnoDB";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.executeUpdate();
        }
        tableReady = true;
    }

    /**
     * Inserts a new account.
     *
     * @return false when the username already exists (case-insensitive).
     */
    public static boolean registerUser(String username, String password,
            String securityQuestion, String securityAnswer) throws SQLException {
        if (usernameExists(username)) {
            return false;
        }
        String salt = newSalt();
        String sql = "INSERT INTO users "
                + "(username, password_hash, salt, security_question, security_answer_hash) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, hash(salt + ":password:" + password));
            ps.setString(3, salt);
            ps.setString(4, securityQuestion);
            ps.setString(5, hash(salt + ":answer:" + securityAnswer));
            ps.executeUpdate();
            return true;
        } catch (SQLIntegrityConstraintViolationException ex) {
            return false; // UNIQUE constraint blocked a duplicate
        }
    }

    /** Returns the saved question, or null when the username does not exist. */
    public static String findSecurityQuestion(String username) throws SQLException {
        String sql = "SELECT security_question FROM users WHERE LOWER(username) = LOWER(?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("security_question") : null;
            }
        }
    }

    /**
     * Updates the password only when the username exists and the security
     * answer matches exactly (case-sensitive).
     *
     * @return true when the password was updated.
     */
    public static boolean resetPassword(String username, String securityAnswer,
            String newPassword) throws SQLException {
        String select = "SELECT id, salt, security_answer_hash FROM users "
                + "WHERE LOWER(username) = LOWER(?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(select)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return false;
                }
                int id = rs.getInt("id");
                String salt = rs.getString("salt");
                String savedAnswerHash = rs.getString("security_answer_hash");
                if (!hash(salt + ":answer:" + securityAnswer).equals(savedAnswerHash)) {
                    return false;
                }
                try (PreparedStatement update = con.prepareStatement(
                        "UPDATE users SET password_hash = ? WHERE id = ?")) {
                    update.setString(1, hash(salt + ":password:" + newPassword));
                    update.setInt(2, id);
                    return update.executeUpdate() == 1;
                }
            }
        }
    }

    private static boolean usernameExists(String username) throws SQLException {
        String sql = "SELECT id FROM users WHERE LOWER(username) = LOWER(?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static String newSalt() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private static String hash(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }
}
