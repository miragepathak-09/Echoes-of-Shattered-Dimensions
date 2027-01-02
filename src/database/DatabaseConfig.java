package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Central MySQL connection configuration and one-time schema bootstrap.
 * <p>
 * Connection details default to a local {@code echoes_db} database and can be
 * overridden with JVM system properties ({@code echoes.db.host}, {@code echoes.db.port},
 * {@code echoes.db.name}, {@code echoes.db.user}, {@code echoes.db.pass}).
 * <p>
 * The JDBC URL uses very short connect/socket timeouts so an unavailable MySQL
 * server does not stall startup; the first failed connection marks MySQL
 * unavailable and the app continues with JSON persistence.
 */
public class DatabaseConfig {
    private static final String DEFAULT_HOST = "localhost";
    private static final String DEFAULT_PORT = "3306";
    private static final String DEFAULT_DB = "echoes_db";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASS = "";

    private final String host;
    private final String port;
    private final String dbName;
    private final String username;
    private final String password;
    private volatile boolean schemaInitialized = false;
    private volatile boolean mysqlReachable = true;

    public DatabaseConfig() {
        this.host = System.getProperty("echoes.db.host", DEFAULT_HOST);
        this.port = System.getProperty("echoes.db.port", DEFAULT_PORT);
        this.dbName = System.getProperty("echoes.db.name", DEFAULT_DB);
        this.username = System.getProperty("echoes.db.user", DEFAULT_USER);
        this.password = System.getProperty("echoes.db.pass", DEFAULT_PASS);
    }

    public String getJdbcUrl(boolean includeDatabase) {
        String base = "jdbc:mysql://" + host + ":" + port + (includeDatabase ? "/" + dbName : "");
        return base + "?useSSL=false&allowPublicKeyRetrieval=true&connectTimeout=600&socketTimeout=1500&serverTimezone=UTC";
    }

    public boolean isMysqlAvailable() {
        return mysqlReachable;
    }

    public void markMysqlUnavailable() {
        this.mysqlReachable = false;
    }

    public Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException ex) {
            mysqlReachable = false;
            throw new SQLException("MySQL Driver not found on classpath.", ex);
        }

        if (!schemaInitialized) {
            ensureSchema();
        }
        return DriverManager.getConnection(getJdbcUrl(true), username, password);
    }

    /**
     * Lazily creates the database and all tables on first use, then applies
     * additive column migrations. Synchronized so concurrent first connections
     * do not race each other.
     */
    private synchronized void ensureSchema() throws SQLException {
        if (schemaInitialized) return;
        try (Connection rootConn = DriverManager.getConnection(getJdbcUrl(false), username, password);
             Statement st = rootConn.createStatement()) {
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS " + dbName
                    + " CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            st.executeUpdate("USE " + dbName);
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS users (
                    user_id VARCHAR(64) PRIMARY KEY,
                    username VARCHAR(64) NOT NULL UNIQUE,
                    email VARCHAR(160) NOT NULL DEFAULT '',
                    password_hash VARCHAR(128) NOT NULL,
                    salt VARCHAR(64) NOT NULL,
                    security_question VARCHAR(255) NOT NULL,
                    security_answer_hash VARCHAR(128) NOT NULL,
                    rank_title VARCHAR(64) NOT NULL DEFAULT 'PENITENT · RANK I',
                    created_at VARCHAR(64) NOT NULL,
                    failed_attempts INT NOT NULL DEFAULT 0,
                    locked_until_ms BIGINT NOT NULL DEFAULT 0
                )
            """);
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS player_progress (
                    user_id VARCHAR(64) PRIMARY KEY,
                    unlocked_levels TEXT NOT NULL,
                    completed_levels TEXT NOT NULL,
                    defeated_bosses TEXT NOT NULL,
                    best_scores_json TEXT NOT NULL,
                    best_times_json TEXT NOT NULL,
                    total_score INT NOT NULL DEFAULT 0,
                    essences INT NOT NULL DEFAULT 0,
                    xp INT NOT NULL DEFAULT 0,
                    warrior_level INT NOT NULL DEFAULT 1,
                    skill_points INT NOT NULL DEFAULT 0,
                    vitality_rank INT NOT NULL DEFAULT 0,
                    might_rank INT NOT NULL DEFAULT 0,
                    agility_rank INT NOT NULL DEFAULT 0,
                    mastery_rank INT NOT NULL DEFAULT 0,
                    achievements_json TEXT NULL,
                    loadout_json TEXT NULL,
                    deaths INT NOT NULL DEFAULT 0,
                    time_played_seconds BIGINT NOT NULL DEFAULT 0,
                    last_played_level_id VARCHAR(32) NOT NULL DEFAULT 'LEVEL_1',
                    CONSTRAINT fk_progress_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
                )
            """);
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS leaderboard_entries (
                    entry_id VARCHAR(64) PRIMARY KEY,
                    user_id VARCHAR(64) NOT NULL,
                    username VARCHAR(64) NOT NULL,
                    level_id VARCHAR(32) NOT NULL,
                    level_name VARCHAR(96) NOT NULL,
                    score INT NOT NULL,
                    completion_time_seconds DOUBLE NOT NULL,
                    deaths_in_run INT NOT NULL DEFAULT 0,
                    bosses_defeated INT NOT NULL DEFAULT 0,
                    recorded_at VARCHAR(64) NOT NULL,
                    CONSTRAINT fk_lb_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
                )
            """);
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS user_settings (
                    user_id VARCHAR(64) PRIMARY KEY,
                    settings_json TEXT NOT NULL,
                    CONSTRAINT fk_settings_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
                )
            """);
            migrateSchema(st);
            schemaInitialized = true;
            mysqlReachable = true;
        }
    }

    /**
     * Forward-compatible migrations for databases created by older builds: each
     * column is only added when {@code information_schema} reports it missing.
     */
    private static void migrateSchema(Statement st) {
        addColumnIfMissing(st, "users", "email", "VARCHAR(160) NOT NULL DEFAULT ''");
        addColumnIfMissing(st, "player_progress", "xp", "INT NOT NULL DEFAULT 0");
        addColumnIfMissing(st, "player_progress", "warrior_level", "INT NOT NULL DEFAULT 1");
        addColumnIfMissing(st, "player_progress", "skill_points", "INT NOT NULL DEFAULT 0");
        addColumnIfMissing(st, "player_progress", "vitality_rank", "INT NOT NULL DEFAULT 0");
        addColumnIfMissing(st, "player_progress", "might_rank", "INT NOT NULL DEFAULT 0");
        addColumnIfMissing(st, "player_progress", "agility_rank", "INT NOT NULL DEFAULT 0");
        addColumnIfMissing(st, "player_progress", "mastery_rank", "INT NOT NULL DEFAULT 0");
        addColumnIfMissing(st, "player_progress", "achievements_json", "TEXT NULL");
        addColumnIfMissing(st, "player_progress", "loadout_json", "TEXT NULL");
    }

    /**
     * Adds a column if it does not already exist; failures are swallowed because
     * a partially migrated schema should not prevent the game from starting.
     */
    private static void addColumnIfMissing(Statement st, String table, String column, String definition) {
        try (ResultSet rs = st.executeQuery(
                "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE()"
                        + " AND TABLE_NAME = '" + table + "' AND COLUMN_NAME = '" + column + "'")) {
            if (rs.next() && rs.getInt(1) > 0) return;
        } catch (SQLException ex) {
            return;
        }
        try {
            st.executeUpdate("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
        } catch (SQLException ignored) { }
    }
}
