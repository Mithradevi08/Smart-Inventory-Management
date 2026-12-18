package com.inventory.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Provides JDBC connections to the MySQL inventory_management database.
 */
public class DatabaseConfig implements ConnectionFactory {

    private final AppConfig appConfig;

    public DatabaseConfig() {
        this(new AppConfig());
    }

    public DatabaseConfig(AppConfig appConfig) {
        this.appConfig = appConfig;
    }

    @Override
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                appConfig.getDatabaseJdbcUrl(),
                appConfig.getUsername(),
                appConfig.getPassword()
        );
    }

    public Connection getServerConnection() throws SQLException {
        return DriverManager.getConnection(
                appConfig.getServerJdbcUrl(),
                appConfig.getUsername(),
                appConfig.getPassword()
        );
    }

    public AppConfig getAppConfig() {
        return appConfig;
    }

    public boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }
}
