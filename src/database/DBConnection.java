package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Single JDBC entry point for the whole application.
 * Replace YOUR_PASSWORD_HERE with the real MySQL password.
 */
public final class DBConnection {

    private static final String URL =
            "jdbc:mysql://localhost:3306/echoes_db?useSSL=false&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASSWORD = "Lamook321ok@";

    private DBConnection() {
    }

    /** Opens a new connection to the echoes_db database. */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
