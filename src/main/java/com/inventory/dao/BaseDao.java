package com.inventory.dao;

import com.inventory.config.ConnectionFactory;
import com.inventory.config.DatabaseInitializer;
import com.inventory.util.AppException;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

/**
 * Base DAO providing shared connection, transaction, and timestamp mapping helpers.
 */
public abstract class BaseDao {

    @FunctionalInterface
    protected interface SqlWork<T> {
        T apply(Connection conn) throws SQLException;
    }

    protected final ConnectionFactory connectionFactory;

    protected BaseDao(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    protected <T> T withConnection(SqlWork<T> work) {
        try (Connection conn = connectionFactory.getConnection()) {
            return work.apply(conn);
        } catch (SQLException e) {
            throw new AppException(DatabaseInitializer.buildFriendlyDbError(e), e);
        }
    }

    protected <T> T inTransaction(SqlWork<T> work) {
        try (Connection conn = connectionFactory.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = work.apply(conn);
                conn.commit();
                return result;
            } catch (SQLException | RuntimeException ex) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
                if (ex instanceof RuntimeException re) {
                    throw re;
                }
                throw new AppException(DatabaseInitializer.buildFriendlyDbError((SQLException) ex), ex);
            } finally {
                try {
                    conn.setAutoCommit(originalAutoCommit);
                } catch (SQLException ignored) {
                    // Connection is about to be closed.
                }
            }
        } catch (SQLException e) {
            throw new AppException(DatabaseInitializer.buildFriendlyDbError(e), e);
        }
    }

    protected static LocalDateTime toLocalDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp ts = rs.getTimestamp(column);
        return ts != null ? ts.toLocalDateTime() : null;
    }
}
