package com.inventory.dao;

import com.inventory.config.ConnectionFactory;
import com.inventory.model.DashboardStats;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Data access object aggregating live dashboard KPIs from MySQL.
 */
public class DashboardDao extends BaseDao {

    private final ProductDao productDao;
    private final SaleDao saleDao;
    private final StockTransactionDao stockTransactionDao;

    public DashboardDao(ConnectionFactory connectionFactory,
                        ProductDao productDao,
                        SaleDao saleDao,
                        StockTransactionDao stockTransactionDao) {
        super(connectionFactory);
        this.productDao = productDao;
        this.saleDao = saleDao;
        this.stockTransactionDao = stockTransactionDao;
    }

    public DashboardStats loadStats() {
        DashboardStats stats = withConnection(conn -> {
            DashboardStats ds = new DashboardStats();
            ds.setTotalProducts(queryInt(conn, "SELECT COUNT(*) FROM products"));
            ds.setTotalCategories(queryInt(conn, "SELECT COUNT(*) FROM categories"));
            ds.setTotalSuppliers(queryInt(conn, "SELECT COUNT(*) FROM suppliers"));
            ds.setTotalStockQuantity(queryLong(conn, "SELECT COALESCE(SUM(quantity), 0) FROM products"));
            ds.setTotalSalesCount(queryInt(conn, "SELECT COUNT(*) FROM sales"));
            ds.setTotalSalesAmount(queryDecimal(conn, "SELECT COALESCE(SUM(total_amount), 0) FROM sales"));
            ds.setLowStockCount(queryInt(conn, "SELECT COUNT(*) FROM products WHERE quantity <= min_stock_level"));
            return ds;
        });

        stats.setLowStockProducts(productDao.search(null, null, null, true));
        stats.setRecentSales(saleDao.findAll(null, 8));
        stats.setRecentTransactions(stockTransactionDao.findAll(null, null, 8));
        return stats;
    }

    private int queryInt(java.sql.Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private long queryLong(java.sql.Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }

    private BigDecimal queryDecimal(java.sql.Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            BigDecimal value = rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            return value != null ? value : BigDecimal.ZERO;
        }
    }
}
