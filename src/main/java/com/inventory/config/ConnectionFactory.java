package com.inventory.config;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Abstraction for obtaining JDBC connections across production MySQL and test databases.
 */
public interface ConnectionFactory {
    Connection getConnection() throws SQLException;
}
