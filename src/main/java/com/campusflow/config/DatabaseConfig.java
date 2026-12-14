package com.campusflow.config;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.exception.DatabaseException;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Manages MySQL JDBC connections, configuration properties, and transaction boundaries.
 */
public final class DatabaseConfig {

    @FunctionalInterface
    public interface TransactionCallback<T> {
        T execute(Connection connection) throws SQLException, CampusFlowException;
    }

    private static final String PROPERTIES_FILE = "/db.properties";
    private static String url;
    private static String username;
    private static String password;
    private static String driver;

    static {
        loadDefaults();
    }

    private DatabaseConfig() {
    }

    private static void loadDefaults() {
        Properties props = new Properties();
        try (InputStream is = DatabaseConfig.class.getResourceAsStream(PROPERTIES_FILE)) {
            if (is != null) {
                props.load(is);
            }
        } catch (IOException ignored) {
            // Fall back to standard defaults below.
        }

        url = firstNonBlank(System.getenv("CAMPUSFLOW_DB_URL"),
                props.getProperty("db.url", "jdbc:mysql://localhost:3306/campusflow_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"));
        username = firstNonBlank(System.getenv("CAMPUSFLOW_DB_USER"),
                props.getProperty("db.username", "root"));
        String envPass = System.getenv("CAMPUSFLOW_DB_PASS");
        password = envPass != null ? envPass : props.getProperty("db.password", "");
        driver = props.getProperty("db.driver", "com.mysql.cj.jdbc.Driver");
    }

    private static String firstNonBlank(String primary, String fallback) {
        return (primary != null && !primary.trim().isEmpty()) ? primary.trim() : fallback;
    }

    public static synchronized void configure(String newUrl, String newUsername, String newPassword) {
        url = newUrl;
        username = newUsername;
        password = newPassword == null ? "" : newPassword;
    }

    public static String getUrl() {
        return url;
    }

    public static String getUsername() {
        return username;
    }

    public static Connection getConnection() throws DatabaseException {
        try {
            Class.forName(driver);
            return DriverManager.getConnection(url, username, password);
        } catch (ClassNotFoundException e) {
            throw new DatabaseException("MySQL JDBC driver not found: " + driver, e);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to connect to MySQL database (" + url + "): " + e.getMessage(), e);
        }
    }

    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && conn.isValid(3);
        } catch (Exception e) {
            return false;
        }
    }

    public static String testConnectionMessage() {
        try (Connection conn = getConnection()) {
            if (conn != null && conn.isValid(3)) {
                return "Connected";
            }
            return "Connection invalid";
        } catch (Exception e) {
            return e.getMessage();
        }
    }

    /**
     * Executes multi-statement database work inside a single atomic JDBC transaction.
     */
    public static <T> T executeInTransaction(TransactionCallback<T> callback) throws CampusFlowException {
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            T result = callback.execute(connection);
            connection.commit();
            return result;
        } catch (CampusFlowException e) {
            rollbackQuietly(connection);
            throw e;
        } catch (SQLException e) {
            rollbackQuietly(connection);
            throw new DatabaseException("Database transaction failed: " + e.getMessage(), e);
        } finally {
            if (connection != null) {
                try {
                    connection.setAutoCommit(true);
                    connection.close();
                } catch (SQLException ignored) {
                    // Best effort cleanup
                }
            }
        }
    }

    private static void rollbackQuietly(Connection connection) {
        if (connection != null) {
            try {
                connection.rollback();
            } catch (SQLException ignored) {
                // Ignore secondary rollback failure
            }
        }
    }
}
