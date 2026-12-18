package com.inventory.config;

import com.inventory.util.AppException;
import com.inventory.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Safely initializes the MySQL database, required tables, and default admin account
 * without deleting or overwriting any existing records.
 */
public class DatabaseInitializer {

    public static final String DEFAULT_ADMIN_USERNAME = "admin";
    public static final String DEFAULT_ADMIN_PASSWORD = "Admin@123";

    private final DatabaseConfig databaseConfig;

    public DatabaseInitializer(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    public void initialize() {
        createDatabaseIfNotExists();
        try (Connection conn = databaseConfig.getConnection()) {
            initializeSchema(conn);
            ensureDefaultAdmin(conn);
        } catch (SQLException e) {
            throw new AppException(buildFriendlyDbError(e), e);
        }
    }

    /**
     * Initializes tables on an already-open JDBC connection (also used by automated tests).
     */
    public static void initializeSchema(Connection conn) throws SQLException {
        String[] ddlStatements = {
                """
                CREATE TABLE IF NOT EXISTS users (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    username VARCHAR(50) NOT NULL UNIQUE,
                    full_name VARCHAR(100) NOT NULL,
                    email VARCHAR(120) NOT NULL UNIQUE,
                    password_hash VARCHAR(255) NOT NULL,
                    role VARCHAR(20) NOT NULL DEFAULT 'STAFF',
                    active BOOLEAN NOT NULL DEFAULT TRUE,
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS categories (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    name VARCHAR(100) NOT NULL UNIQUE,
                    description VARCHAR(255),
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS suppliers (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    name VARCHAR(150) NOT NULL,
                    phone VARCHAR(25) NOT NULL,
                    email VARCHAR(120) NOT NULL UNIQUE,
                    address VARCHAR(255) NOT NULL,
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS products (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    name VARCHAR(150) NOT NULL,
                    sku VARCHAR(60) NOT NULL UNIQUE,
                    category_id INT NOT NULL,
                    supplier_id INT NOT NULL,
                    purchase_price DECIMAL(12, 2) NOT NULL,
                    selling_price DECIMAL(12, 2) NOT NULL,
                    quantity INT NOT NULL DEFAULT 0,
                    min_stock_level INT NOT NULL DEFAULT 5,
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories(id)
                        ON DELETE RESTRICT ON UPDATE CASCADE,
                    CONSTRAINT fk_products_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(id)
                        ON DELETE RESTRICT ON UPDATE CASCADE
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS stock_transactions (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    product_id INT NOT NULL,
                    transaction_type VARCHAR(10) NOT NULL,
                    quantity INT NOT NULL,
                    description VARCHAR(255),
                    performed_by INT NULL,
                    transaction_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    CONSTRAINT fk_stock_product FOREIGN KEY (product_id) REFERENCES products(id)
                        ON DELETE RESTRICT ON UPDATE CASCADE,
                    CONSTRAINT fk_stock_user FOREIGN KEY (performed_by) REFERENCES users(id)
                        ON DELETE SET NULL ON UPDATE CASCADE
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS sales (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    invoice_number VARCHAR(40) NOT NULL UNIQUE,
                    customer_name VARCHAR(120) NOT NULL DEFAULT 'Walk-in Customer',
                    total_amount DECIMAL(12, 2) NOT NULL,
                    sold_by INT NULL,
                    sale_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    CONSTRAINT fk_sales_user FOREIGN KEY (sold_by) REFERENCES users(id)
                        ON DELETE SET NULL ON UPDATE CASCADE
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS sale_items (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    sale_id INT NOT NULL,
                    product_id INT NOT NULL,
                    quantity INT NOT NULL,
                    unit_price DECIMAL(12, 2) NOT NULL,
                    subtotal DECIMAL(12, 2) NOT NULL,
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    CONSTRAINT fk_sale_items_sale FOREIGN KEY (sale_id) REFERENCES sales(id)
                        ON DELETE CASCADE ON UPDATE CASCADE,
                    CONSTRAINT fk_sale_items_product FOREIGN KEY (product_id) REFERENCES products(id)
                        ON DELETE RESTRICT ON UPDATE CASCADE
                )
                """
        };

        try (Statement stmt = conn.createStatement()) {
            for (String ddl : ddlStatements) {
                stmt.execute(ddl);
            }
        }
    }

    public static void ensureDefaultAdmin(Connection conn) throws SQLException {
        String checkSql = "SELECT COUNT(*) FROM users WHERE username = ?";
        try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
            checkStmt.setString(1, DEFAULT_ADMIN_USERNAME);
            try (ResultSet rs = checkStmt.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return;
                }
            }
        }

        String insertSql = "INSERT INTO users (username, full_name, email, password_hash, role, active) "
                + "VALUES (?, ?, ?, ?, 'ADMIN', TRUE)";
        try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
            insertStmt.setString(1, DEFAULT_ADMIN_USERNAME);
            insertStmt.setString(2, "System Administrator");
            insertStmt.setString(3, "admin@smartinventory.local");
            insertStmt.setString(4, PasswordUtil.hashPassword(DEFAULT_ADMIN_PASSWORD));
            insertStmt.executeUpdate();
        }
    }

    private void createDatabaseIfNotExists() {
        String dbName = databaseConfig.getAppConfig().getDatabaseName().replaceAll("[^A-Za-z0-9_]", "");
        try (Connection conn = databaseConfig.getServerConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE DATABASE IF NOT EXISTS `" + dbName
                    + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        } catch (SQLException e) {
            throw new AppException(buildFriendlyDbError(e), e);
        }
    }

    public static String buildFriendlyDbError(SQLException e) {
        String msg = e.getMessage() != null ? e.getMessage() : "Unknown database error";
        if (msg.contains("Access denied")) {
            return "MySQL authentication failed. Verify DB_USER and DB_PASSWORD in .env or config.properties.";
        }
        if (msg.contains("Communications link failure") || msg.contains("Connection refused")) {
            return "Unable to connect to MySQL server on configured host/port. Ensure MySQL 8.0 is running.";
        }
        return "Database error: " + msg;
    }
}
