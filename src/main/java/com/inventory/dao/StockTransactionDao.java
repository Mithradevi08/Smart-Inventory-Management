package com.inventory.dao;

import com.inventory.config.ConnectionFactory;
import com.inventory.model.StockTransaction;
import com.inventory.util.ValidationException;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Data access object for transactional stock IN/OUT operations and history queries.
 */
public class StockTransactionDao extends BaseDao {

    public StockTransactionDao(ConnectionFactory connectionFactory) {
        super(connectionFactory);
    }

    public StockTransaction recordMovement(int productId,
                                           StockTransaction.TransactionType type,
                                           int quantity,
                                           String description,
                                           Integer performedBy) {
        return inTransaction(conn -> {
            String lockSql = "SELECT name, sku, quantity FROM products WHERE id = ? FOR UPDATE";
            String productName;
            String productSku;
            int currentQty;

            try (PreparedStatement lockPs = conn.prepareStatement(lockSql)) {
                lockPs.setInt(1, productId);
                try (ResultSet rs = lockPs.executeQuery()) {
                    if (!rs.next()) {
                        throw new ValidationException("Selected product no longer exists.");
                    }
                    productName = rs.getString("name");
                    productSku = rs.getString("sku");
                    currentQty = rs.getInt("quantity");
                }
            }

            int updatedQty = type == StockTransaction.TransactionType.IN
                    ? currentQty + quantity
                    : currentQty - quantity;

            if (updatedQty < 0) {
                throw new ValidationException(String.format(
                        "Insufficient stock for %s (%s). Available: %d, requested OUT: %d.",
                        productName, productSku, currentQty, quantity));
            }

            String updateProductSql = "UPDATE products SET quantity = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
            try (PreparedStatement updPs = conn.prepareStatement(updateProductSql)) {
                updPs.setInt(1, updatedQty);
                updPs.setInt(2, productId);
                updPs.executeUpdate();
            }

            String insertTxSql = "INSERT INTO stock_transactions "
                    + "(product_id, transaction_type, quantity, description, performed_by) "
                    + "VALUES (?, ?, ?, ?, ?)";
            StockTransaction tx = new StockTransaction();
            tx.setProductId(productId);
            tx.setProductName(productName);
            tx.setProductSku(productSku);
            tx.setTransactionType(type);
            tx.setQuantity(quantity);
            tx.setDescription(description);
            tx.setPerformedBy(performedBy);

            try (PreparedStatement txPs = conn.prepareStatement(insertTxSql, Statement.RETURN_GENERATED_KEYS)) {
                txPs.setInt(1, productId);
                txPs.setString(2, type.name());
                txPs.setInt(3, quantity);
                txPs.setString(4, description);
                if (performedBy != null) {
                    txPs.setInt(5, performedBy);
                } else {
                    txPs.setNull(5, Types.INTEGER);
                }
                txPs.executeUpdate();
                try (ResultSet keys = txPs.getGeneratedKeys()) {
                    if (keys.next()) {
                        tx.setId(keys.getInt(1));
                    }
                }
            }
            return tx;
        });
    }

    public List<StockTransaction> findAll(String search, StockTransaction.TransactionType typeFilter, Integer limit) {
        StringBuilder sql = new StringBuilder(
                "SELECT st.id, st.product_id, p.name AS product_name, p.sku AS product_sku, "
                        + "st.transaction_type, st.quantity, st.description, st.performed_by, "
                        + "COALESCE(u.username, 'System') AS performed_by_name, st.transaction_date, st.created_at "
                        + "FROM stock_transactions st "
                        + "JOIN products p ON p.id = st.product_id "
                        + "LEFT JOIN users u ON u.id = st.performed_by "
                        + "WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (search != null && !search.isBlank()) {
            sql.append("AND (LOWER(p.name) LIKE ? OR LOWER(p.sku) LIKE ? OR LOWER(COALESCE(st.description, '')) LIKE ?) ");
            String pattern = "%" + search.trim().toLowerCase() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (typeFilter != null) {
            sql.append("AND st.transaction_type = ? ");
            params.add(typeFilter.name());
        }
        sql.append("ORDER BY st.transaction_date DESC, st.id DESC ");
        if (limit != null && limit > 0) {
            sql.append("LIMIT ").append(limit);
        }

        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    ps.setObject(i + 1, params.get(i));
                }
                List<StockTransaction> list = new ArrayList<>();
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
                return list;
            }
        });
    }

    private StockTransaction mapRow(ResultSet rs) throws SQLException {
        StockTransaction st = new StockTransaction();
        st.setId(rs.getInt("id"));
        st.setProductId(rs.getInt("product_id"));
        st.setProductName(rs.getString("product_name"));
        st.setProductSku(rs.getString("product_sku"));
        st.setTransactionType(StockTransaction.TransactionType.valueOf(rs.getString("transaction_type")));
        st.setQuantity(rs.getInt("quantity"));
        st.setDescription(rs.getString("description"));
        int userId = rs.getInt("performed_by");
        st.setPerformedBy(rs.wasNull() ? null : userId);
        st.setPerformedByName(rs.getString("performed_by_name"));
        st.setTransactionDate(toLocalDateTime(rs, "transaction_date"));
        st.setCreatedAt(toLocalDateTime(rs, "created_at"));
        return st;
    }
}
