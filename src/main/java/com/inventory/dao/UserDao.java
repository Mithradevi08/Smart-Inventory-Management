package com.inventory.dao;

import com.inventory.config.ConnectionFactory;
import com.inventory.model.User;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

/**
 * Data access object for user authentication and registration.
 */
public class UserDao extends BaseDao {

    public UserDao(ConnectionFactory connectionFactory) {
        super(connectionFactory);
    }

    public Optional<User> findByUsername(String username) {
        String sql = "SELECT id, username, full_name, email, password_hash, role, active, created_at, updated_at "
                + "FROM users WHERE LOWER(username) = LOWER(?)";
        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    public Optional<User> findByEmail(String email) {
        String sql = "SELECT id, username, full_name, email, password_hash, role, active, created_at, updated_at "
                + "FROM users WHERE LOWER(email) = LOWER(?)";
        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, email);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    public User create(User user) {
        String sql = "INSERT INTO users (username, full_name, email, password_hash, role, active) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, user.getUsername());
                ps.setString(2, user.getFullName());
                ps.setString(3, user.getEmail());
                ps.setString(4, user.getPasswordHash());
                ps.setString(5, user.getRole().name());
                ps.setBoolean(6, user.isActive());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        user.setId(keys.getInt(1));
                    }
                }
                return user;
            }
        });
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getInt("id"));
        user.setUsername(rs.getString("username"));
        user.setFullName(rs.getString("full_name"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setRole(User.Role.valueOf(rs.getString("role")));
        user.setActive(rs.getBoolean("active"));
        user.setCreatedAt(toLocalDateTime(rs, "created_at"));
        user.setUpdatedAt(toLocalDateTime(rs, "updated_at"));
        return user;
    }
}
