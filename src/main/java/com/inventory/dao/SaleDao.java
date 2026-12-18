package com.inventory.dao;

import com.inventory.config.ConnectionFactory;
import com.inventory.model.Sale;
import com.inventory.model.SaleItem;
import com.inventory.util.ValidationException;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data access object for sales, invoice line items, and transactional stock deduction.
 */
public class SaleDao extends BaseDao {

    public SaleDao(ConnectionFactory connectionFactory) {
        super(connectionFactory);
    }

    public Sale createSaleTransactional(Sale sale) {
        return inTransaction(conn -> {
            String lockSql = "SELECT name, sku, selling_price, quantity FROM products WHERE id = ? FOR UPDATE";
            BigDecimal computedTotal = BigDecimal.ZERO;

            for (SaleItem item : sale.getItems()) {
                try (PreparedStatement lockPs = conn.prepareStatement(lockSql)) {
                    lockPs.setInt(1, item.getProductId());
                    try (ResultSet rs = lockPs.executeQuery()) {
                        if (!rs.next()) {
                            throw new ValidationException("Product ID " + item.getProductId() + " was not found.");
                        }
                        String name = rs.getString("name");
                        String sku = rs.getString("sku");
                        BigDecimal unitPrice = rs.getBigDecimal("selling_price");
                        int available = rs.getInt("quantity");

                        if (available < item.getQuantity()) {
                            throw new ValidationException(String.format(
                                    "Insufficient stock for %s (%s). Available: %d, Requested: %d.",
                                    name, sku, available, item.getQuantity()));
                        }

                        item.setProductName(name);
                        item.setProductSku(sku);
                        item.setUnitPrice(unitPrice);
                        item.recalculateSubtotal();
                        computedTotal = computedTotal.add(item.getSubtotal());
                    }
                }
            }

            sale.setTotalAmount(computedTotal);

            String insertSaleSql = "INSERT INTO sales (invoice_number, customer_name, total_amount, sold_by) "
                    + "VALUES (?, ?, ?, ?)";
            try (PreparedStatement salePs = conn.prepareStatement(insertSaleSql, Statement.RETURN_GENERATED_KEYS)) {
                salePs.setString(1, sale.getInvoiceNumber());
                salePs.setString(2, sale.getCustomerName());
                salePs.setBigDecimal(3, sale.getTotalAmount());
                if (sale.getSoldBy() != null) {
                    salePs.setInt(4, sale.getSoldBy());
                } else {
                    salePs.setNull(4, Types.INTEGER);
                }
                salePs.executeUpdate();
                try (ResultSet keys = salePs.getGeneratedKeys()) {
                    if (keys.next()) {
                        sale.setId(keys.getInt(1));
                    }
                }
            }

            String insertItemSql = "INSERT INTO sale_items (sale_id, product_id, quantity, unit_price, subtotal) "
                    + "VALUES (?, ?, ?, ?, ?)";
            String deductStockSql = "UPDATE products SET quantity = quantity - ?, updated_at = CURRENT_TIMESTAMP "
                    + "WHERE id = ? AND quantity >= ?";
            String insertTxSql = "INSERT INTO stock_transactions "
                    + "(product_id, transaction_type, quantity, description, performed_by) "
                    + "VALUES (?, 'OUT', ?, ?, ?)";

            try (PreparedStatement itemPs = conn.prepareStatement(insertItemSql, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement stockPs = conn.prepareStatement(deductStockSql);
                 PreparedStatement txPs = conn.prepareStatement(insertTxSql)) {

                for (SaleItem item : sale.getItems()) {
                    item.setSaleId(sale.getId());
                    itemPs.setInt(1, sale.getId());
                    itemPs.setInt(2, item.getProductId());
                    itemPs.setInt(3, item.getQuantity());
                    itemPs.setBigDecimal(4, item.getUnitPrice());
                    itemPs.setBigDecimal(5, item.getSubtotal());
                    itemPs.executeUpdate();

                    stockPs.setInt(1, item.getQuantity());
                    stockPs.setInt(2, item.getProductId());
                    stockPs.setInt(3, item.getQuantity());
                    int updated = stockPs.executeUpdate();
                    if (updated != 1) {
                        throw new ValidationException("Failed to deduct stock for " + item.getProductName());
                    }

                    txPs.setInt(1, item.getProductId());
                    txPs.setInt(2, item.getQuantity());
                    txPs.setString(3, "Sale Invoice " + sale.getInvoiceNumber());
                    if (sale.getSoldBy() != null) {
                        txPs.setInt(4, sale.getSoldBy());
                    } else {
                        txPs.setNull(4, Types.INTEGER);
                    }
                    txPs.executeUpdate();
                }
            }

            return sale;
        });
    }

    public List<Sale> findAll(String invoiceSearch, Integer limit) {
        StringBuilder sql = new StringBuilder(
                "SELECT s.id, s.invoice_number, s.customer_name, s.total_amount, s.sold_by, "
                        + "COALESCE(u.username, 'System') AS sold_by_name, s.sale_date, s.created_at "
                        + "FROM sales s LEFT JOIN users u ON u.id = s.sold_by WHERE 1=1 ");
        boolean hasSearch = invoiceSearch != null && !invoiceSearch.isBlank();
        if (hasSearch) {
            sql.append("AND (LOWER(s.invoice_number) LIKE ? OR LOWER(s.customer_name) LIKE ?) ");
        }
        sql.append("ORDER BY s.sale_date DESC, s.id DESC ");
        if (limit != null && limit > 0) {
            sql.append("LIMIT ").append(limit);
        }

        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                if (hasSearch) {
                    String pattern = "%" + invoiceSearch.trim().toLowerCase() + "%";
                    ps.setString(1, pattern);
                    ps.setString(2, pattern);
                }
                List<Sale> list = new ArrayList<>();
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapSaleRow(rs));
                    }
                }
                return list;
            }
        });
    }

    public Optional<Sale> findByIdWithItems(int saleId) {
        String saleSql = "SELECT s.id, s.invoice_number, s.customer_name, s.total_amount, s.sold_by, "
                + "COALESCE(u.username, 'System') AS sold_by_name, s.sale_date, s.created_at "
                + "FROM sales s LEFT JOIN users u ON u.id = s.sold_by WHERE s.id = ?";
        String itemsSql = "SELECT si.id, si.sale_id, si.product_id, p.name AS product_name, p.sku AS product_sku, "
                + "si.quantity, si.unit_price, si.subtotal "
                + "FROM sale_items si JOIN products p ON p.id = si.product_id WHERE si.sale_id = ? ORDER BY si.id ASC";

        return withConnection(conn -> {
            Sale sale;
            try (PreparedStatement ps = conn.prepareStatement(saleSql)) {
                ps.setInt(1, saleId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    sale = mapSaleRow(rs);
                }
            }
            List<SaleItem> items = new ArrayList<>();
            try (PreparedStatement ips = conn.prepareStatement(itemsSql)) {
                ips.setInt(1, saleId);
                try (ResultSet rs = ips.executeQuery()) {
                    while (rs.next()) {
                        SaleItem item = new SaleItem();
                        item.setId(rs.getInt("id"));
                        item.setSaleId(rs.getInt("sale_id"));
                        item.setProductId(rs.getInt("product_id"));
                        item.setProductName(rs.getString("product_name"));
                        item.setProductSku(rs.getString("product_sku"));
                        item.setQuantity(rs.getInt("quantity"));
                        item.setUnitPrice(rs.getBigDecimal("unit_price"));
                        item.setSubtotal(rs.getBigDecimal("subtotal"));
                        items.add(item);
                    }
                }
            }
            sale.setItems(items);
            return Optional.of(sale);
        });
    }

    private Sale mapSaleRow(ResultSet rs) throws SQLException {
        Sale s = new Sale();
        s.setId(rs.getInt("id"));
        s.setInvoiceNumber(rs.getString("invoice_number"));
        s.setCustomerName(rs.getString("customer_name"));
        s.setTotalAmount(rs.getBigDecimal("total_amount"));
        int userId = rs.getInt("sold_by");
        s.setSoldBy(rs.wasNull() ? null : userId);
        s.setSoldByName(rs.getString("sold_by_name"));
        s.setSaleDate(toLocalDateTime(rs, "sale_date"));
        s.setCreatedAt(toLocalDateTime(rs, "created_at"));
        return s;
    }
}
