package com.travel.platform.util;

import com.travel.platform.config.AppConfig;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Database utility for JDBC connection management.
 * Uses DriverManager directly - no connection pool in MVP.
 * Connection pool can be added later with HikariCP or Druid.
 */
public final class DBUtil {

    private static final String DB_URL = AppConfig.getDbUrl();
    private static final String DB_USER = AppConfig.getDbUser();
    private static final String DB_PASSWORD = AppConfig.getDbPassword();

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            System.out.println("[DBUtil] MySQL JDBC Driver loaded successfully.");
        } catch (ClassNotFoundException e) {
            System.err.println("[DBUtil] ERROR: MySQL JDBC Driver not found. "
                    + "Please add mysql-connector-java to the classpath.");
            throw new RuntimeException("MySQL JDBC Driver not found", e);
        }
    }

    private DBUtil() {
    }

    /**
     * Get a new JDBC connection from DriverManager.
     * Callers are responsible for closing the connection.
     *
     * @return a new Connection
     * @throws SQLException if connection fails
     */
    public static Connection getConnection() throws SQLException {
        try {
            return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
        } catch (SQLException e) {
            System.err.println("[DBUtil] Failed to get database connection: " + e.getMessage());
            throw e;
        }
    }
}
