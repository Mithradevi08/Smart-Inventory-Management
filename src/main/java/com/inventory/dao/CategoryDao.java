package com.inventory.dao;

import com.inventory.config.ConnectionFactory;
import com.inventory.model.Category;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data access object for product categories.
 */
public class CategoryDao extends BaseDao {

    public CategoryDao(ConnectionFactory connectionFactory) {
        super(connectionFactory);
    }

    public List<Category> findAll(String search) {
        StringBuilder sql = new StringBuilder(
                "SELECT c.id, c.name, c.description, c.created_at, c.updated_at, "
                        + "COUNT(p.id) AS product_count "
                        + "FROM categories c LEFT JOIN products p ON p.category_id = c.id ");
        boolean hasSearch = search != null && !search.isBlank();
        if (hasSearch) {
            sql.append("WHERE LOWER(c.name) LIKE ? OR LOWER(COALESCE(c.description, '')) LIKE ? ");
        }
        sql.append("GROUP BY c.id, c.name, c.description, c.created_at, c.updated_at ORDER BY c.name ASC");

        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                if (hasSearch) {
                    String pattern = "%" + search.trim().toLowerCase() + "%";
                    ps.setString(1, pattern);
                    ps.setString(2, pattern);
                }
                List<Category> list = new ArrayList<>();
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
                return list;
            }
        });
    }

    public Optional<Category> findByName(String name) {
        String sql = "SELECT c.id, c.name, c.description, c.created_at, c.updated_at, 0 AS product_count "
                + "FROM categories c WHERE LOWER(c.name) = LOWER(?)";
        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, name);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    public Category create(Category category) {
        String sql = "INSERT INTO categories (name, description) VALUES (?, ?)";
        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, category.getName());
                ps.setString(2, category.getDescription());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        category.setId(keys.getInt(1));
                    }
                }
                return category;
            }
        });
    }

    public void update(Category category) {
        String sql = "UPDATE categories SET name = ?, description = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, category.getName());
                ps.setString(2, category.getDescription());
                ps.setInt(3, category.getId());
                ps.executeUpdate();
                return null;
            }
        });
    }

    public int countProducts(int categoryId) {
        String sql = "SELECT COUNT(*) FROM products WHERE category_id = ?";
        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, categoryId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getInt(1) : 0;
                }
            }
        });
    }

    public void delete(int categoryId) {
        String sql = "DELETE FROM categories WHERE id = ?";
        withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, categoryId);
                ps.executeUpdate();
                return null;
            }
        });
    }

    private Category mapRow(ResultSet rs) throws SQLException {
        Category c = new Category();
        c.setId(rs.getInt("id"));
        c.setName(rs.getString("name"));
        c.setDescription(rs.getString("description"));
        c.setProductCount(rs.getInt("product_count"));
        c.setCreatedAt(toLocalDateTime(rs, "created_at"));
        c.setUpdatedAt(toLocalDateTime(rs, "updated_at"));
        return c;
    }
}
