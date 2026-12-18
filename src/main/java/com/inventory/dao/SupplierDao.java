package com.inventory.dao;

import com.inventory.config.ConnectionFactory;
import com.inventory.model.Supplier;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data access object for suppliers.
 */
public class SupplierDao extends BaseDao {

    public SupplierDao(ConnectionFactory connectionFactory) {
        super(connectionFactory);
    }

    public List<Supplier> findAll(String search) {
        StringBuilder sql = new StringBuilder(
                "SELECT s.id, s.name, s.phone, s.email, s.address, s.created_at, s.updated_at, "
                        + "COUNT(p.id) AS product_count "
                        + "FROM suppliers s LEFT JOIN products p ON p.supplier_id = s.id ");
        boolean hasSearch = search != null && !search.isBlank();
        if (hasSearch) {
            sql.append("WHERE LOWER(s.name) LIKE ? OR LOWER(s.email) LIKE ? OR LOWER(s.phone) LIKE ? ");
        }
        sql.append("GROUP BY s.id, s.name, s.phone, s.email, s.address, s.created_at, s.updated_at ORDER BY s.name ASC");

        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                if (hasSearch) {
                    String pattern = "%" + search.trim().toLowerCase() + "%";
                    ps.setString(1, pattern);
                    ps.setString(2, pattern);
                    ps.setString(3, pattern);
                }
                List<Supplier> list = new ArrayList<>();
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
                return list;
            }
        });
    }

    public Optional<Supplier> findByEmail(String email) {
        String sql = "SELECT s.id, s.name, s.phone, s.email, s.address, s.created_at, s.updated_at, "
                + "0 AS product_count FROM suppliers s WHERE LOWER(s.email) = LOWER(?)";
        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, email);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    public Supplier create(Supplier supplier) {
        String sql = "INSERT INTO suppliers (name, phone, email, address) VALUES (?, ?, ?, ?)";
        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, supplier.getName());
                ps.setString(2, supplier.getPhone());
                ps.setString(3, supplier.getEmail());
                ps.setString(4, supplier.getAddress());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        supplier.setId(keys.getInt(1));
                    }
                }
                return supplier;
            }
        });
    }

    public void update(Supplier supplier) {
        String sql = "UPDATE suppliers SET name = ?, phone = ?, email = ?, address = ?, "
                + "updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, supplier.getName());
                ps.setString(2, supplier.getPhone());
                ps.setString(3, supplier.getEmail());
                ps.setString(4, supplier.getAddress());
                ps.setInt(5, supplier.getId());
                ps.executeUpdate();
                return null;
            }
        });
    }

    public int countProducts(int supplierId) {
        String sql = "SELECT COUNT(*) FROM products WHERE supplier_id = ?";
        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, supplierId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getInt(1) : 0;
                }
            }
        });
    }

    public void delete(int supplierId) {
        String sql = "DELETE FROM suppliers WHERE id = ?";
        withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, supplierId);
                ps.executeUpdate();
                return null;
            }
        });
    }

    private Supplier mapRow(ResultSet rs) throws SQLException {
        Supplier s = new Supplier();
        s.setId(rs.getInt("id"));
        s.setName(rs.getString("name"));
        s.setPhone(rs.getString("phone"));
        s.setEmail(rs.getString("email"));
        s.setAddress(rs.getString("address"));
        s.setProductCount(rs.getInt("product_count"));
        s.setCreatedAt(toLocalDateTime(rs, "created_at"));
        s.setUpdatedAt(toLocalDateTime(rs, "updated_at"));
        return s;
    }
}
