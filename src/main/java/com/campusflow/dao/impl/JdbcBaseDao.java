package com.campusflow.dao.impl;

import com.campusflow.config.DatabaseConfig;
import com.campusflow.exception.DatabaseException;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Base JDBC repository providing connection access, parameter binding, and timestamp helpers.
 */
public abstract class JdbcBaseDao {

    protected Connection getConnection() throws DatabaseException {
        return DatabaseConfig.getConnection();
    }

    protected void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    protected Integer getNullableInt(ResultSet rs, String column) throws SQLException {
        int val = rs.getInt(column);
        return rs.wasNull() ? null : val;
    }

    protected Date toSqlDate(LocalDate date) {
        return date == null ? null : Date.valueOf(date);
    }

    protected LocalDate toLocalDate(Date date) {
        return date == null ? null : date.toLocalDate();
    }

    protected LocalDateTime toLocalDateTime(Timestamp ts) {
        return ts == null ? null : ts.toLocalDateTime();
    }

    protected void mapTimestamps(ResultSet rs, com.campusflow.model.BaseEntity entity) throws SQLException {
        entity.setCreatedAt(toLocalDateTime(rs.getTimestamp("created_at")));
        entity.setUpdatedAt(toLocalDateTime(rs.getTimestamp("updated_at")));
    }

    protected int extractGeneratedKey(PreparedStatement ps) throws SQLException, DatabaseException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (keys.next()) {
                return keys.getInt(1);
            }
            throw new DatabaseException("Database did not return a generated primary key.");
        }
    }

    protected long executeCount(String sql) throws DatabaseException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to execute count query: " + e.getMessage(), e);
        }
    }
}
