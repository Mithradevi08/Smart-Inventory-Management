package com.inventory.dao;

import com.inventory.config.ConnectionFactory;
import com.inventory.model.Product;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data access object for inventory products, search/filtering, and low-stock queries.
 */
public class ProductDao extends BaseDao {

    private static final String BASE_SELECT =
            "SELECT p.id, p.name, p.sku, p.category_id, c.name AS category_name, "
                    + "p.supplier_id, s.name AS supplier_name, p.purchase_price, p.selling_price, "
                    + "p.quantity, p.min_stock_level, p.created_at, p.updated_at "
                    + "FROM products p "
                    + "JOIN categories c ON c.id = p.category_id "
                    + "JOIN suppliers s ON s.id = p.supplier_id ";

    public ProductDao(ConnectionFactory connectionFactory) {
        super(connectionFactory);
    }

    public List<Product> search(String keyword, Integer categoryId, Integer supplierId, boolean lowStockOnly) {
        StringBuilder sql = new StringBuilder(BASE_SELECT + "WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.isBlank()) {
            sql.append("AND (LOWER(p.name) LIKE ? OR LOWER(p.sku) LIKE ?) ");
            String pattern = "%" + keyword.trim().toLowerCase() + "%";
            params.add(pattern);
            params.add(pattern);
        }
        if (categoryId != null && categoryId > 0) {
            sql.append("AND p.category_id = ? ");
            params.add(categoryId);
        }
        if (supplierId != null && supplierId > 0) {
            sql.append("AND p.supplier_id = ? ");
            params.add(supplierId);
        }
        if (lowStockOnly) {
            sql.append("AND p.quantity <= p.min_stock_level ");
        }
        sql.append("ORDER BY p.name ASC");

        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    ps.setObject(i + 1, params.get(i));
                }
                List<Product> list = new ArrayList<>();
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
                return list;
            }
        });
    }

    public Optional<Product> findById(int id) {
        String sql = BASE_SELECT + "WHERE p.id = ?";
        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    public Optional<Product> findBySku(String sku) {
        String sql = BASE_SELECT + "WHERE LOWER(p.sku) = LOWER(?)";
        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, sku);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    public Product create(Product product) {
        String sql = "INSERT INTO products "
                + "(name, sku, category_id, supplier_id, purchase_price, selling_price, quantity, min_stock_level) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, product.getName());
                ps.setString(2, product.getSku());
                ps.setInt(3, product.getCategoryId());
                ps.setInt(4, product.getSupplierId());
                ps.setBigDecimal(5, product.getPurchasePrice());
                ps.setBigDecimal(6, product.getSellingPrice());
                ps.setInt(7, product.getQuantity());
                ps.setInt(8, product.getMinStockLevel());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        product.setId(keys.getInt(1));
                    }
                }
                return product;
            }
        });
    }

    public void update(Product product) {
        String sql = "UPDATE products SET name = ?, sku = ?, category_id = ?, supplier_id = ?, "
                + "purchase_price = ?, selling_price = ?, quantity = ?, min_stock_level = ?, "
                + "updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, product.getName());
                ps.setString(2, product.getSku());
                ps.setInt(3, product.getCategoryId());
                ps.setInt(4, product.getSupplierId());
                ps.setBigDecimal(5, product.getPurchasePrice());
                ps.setBigDecimal(6, product.getSellingPrice());
                ps.setInt(7, product.getQuantity());
                ps.setInt(8, product.getMinStockLevel());
                ps.setInt(9, product.getId());
                ps.executeUpdate();
                return null;
            }
        });
    }

    public boolean hasHistory(int productId) {
        String sql = "SELECT (SELECT COUNT(*) FROM stock_transactions WHERE product_id = ?) "
                + "+ (SELECT COUNT(*) FROM sale_items WHERE product_id = ?)";
        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, productId);
                ps.setInt(2, productId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() && rs.getInt(1) > 0;
                }
            }
        });
    }

    public void delete(int productId) {
        String sql = "DELETE FROM products WHERE id = ?";
        withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, productId);
                ps.executeUpdate();
                return null;
            }
        });
    }

    private Product mapRow(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setId(rs.getInt("id"));
        p.setName(rs.getString("name"));
        p.setSku(rs.getString("sku"));
        p.setCategoryId(rs.getInt("category_id"));
        p.setCategoryName(rs.getString("category_name"));
        p.setSupplierId(rs.getInt("supplier_id"));
        p.setSupplierName(rs.getString("supplier_name"));
        p.setPurchasePrice(rs.getBigDecimal("purchase_price"));
        p.setSellingPrice(rs.getBigDecimal("selling_price"));
        p.setQuantity(rs.getInt("quantity"));
        p.setMinStockLevel(rs.getInt("min_stock_level"));
        p.setCreatedAt(toLocalDateTime(rs, "created_at"));
        p.setUpdatedAt(toLocalDateTime(rs, "updated_at"));
        return p;
    }
}
