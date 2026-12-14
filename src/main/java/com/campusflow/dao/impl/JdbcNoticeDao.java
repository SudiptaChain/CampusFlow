package com.campusflow.dao.impl;

import com.campusflow.dao.NoticeDao;
import com.campusflow.exception.DatabaseException;
import com.campusflow.model.Notice;
import com.campusflow.model.enums.NoticeCategory;
import com.campusflow.model.enums.NoticeTargetRole;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcNoticeDao extends JdbcBaseDao implements NoticeDao {

    private static final String BASE_SELECT =
            "SELECT n.notice_id, n.title, n.content, n.category, n.target_role, n.publish_date, n.expiry_date, " +
            "n.is_important, n.published_by, u.full_name AS published_by_name, n.created_at, n.updated_at " +
            "FROM notices n " +
            "LEFT JOIN users u ON n.published_by = u.user_id";

    @Override
    public Notice save(Notice n) throws DatabaseException {
        String sql = "INSERT INTO notices (title, content, category, target_role, publish_date, expiry_date, is_important, published_by) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, n.getTitle());
            ps.setString(2, n.getContent());
            ps.setString(3, n.getCategory().name());
            ps.setString(4, n.getTargetRole().name());
            ps.setDate(5, toSqlDate(n.getPublishDate()));
            ps.setDate(6, toSqlDate(n.getExpiryDate()));
            ps.setBoolean(7, n.isImportant());
            setNullableInt(ps, 8, n.getPublishedByUserId());
            ps.executeUpdate();
            n.setNoticeId(extractGeneratedKey(ps));
            return n;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to publish notice: " + e.getMessage(), e);
        }
    }

    @Override
    public void update(Notice n) throws DatabaseException {
        String sql = "UPDATE notices SET title = ?, content = ?, category = ?, target_role = ?, " +
                "publish_date = ?, expiry_date = ?, is_important = ? WHERE notice_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, n.getTitle());
            ps.setString(2, n.getContent());
            ps.setString(3, n.getCategory().name());
            ps.setString(4, n.getTargetRole().name());
            ps.setDate(5, toSqlDate(n.getPublishDate()));
            ps.setDate(6, toSqlDate(n.getExpiryDate()));
            ps.setBoolean(7, n.isImportant());
            ps.setInt(8, n.getNoticeId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update notice: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteById(Integer id) throws DatabaseException {
        String sql = "DELETE FROM notices WHERE notice_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete notice: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Notice> findById(Integer id) throws DatabaseException {
        String sql = BASE_SELECT + " WHERE n.notice_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find notice: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Notice> findActiveForRole(NoticeTargetRole role, LocalDate onDate) throws DatabaseException {
        String sql = BASE_SELECT + " WHERE n.publish_date <= ? AND n.expiry_date >= ? " +
                "AND (n.target_role = 'ALL' OR n.target_role = ?) " +
                "ORDER BY n.is_important DESC, n.publish_date DESC, n.notice_id DESC";
        List<Notice> list = new ArrayList<>();
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, toSqlDate(onDate));
            ps.setDate(2, toSqlDate(onDate));
            ps.setString(3, role.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load active notices: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Notice> findAll() throws DatabaseException {
        String sql = BASE_SELECT + " ORDER BY n.is_important DESC, n.publish_date DESC, n.notice_id DESC";
        List<Notice> list = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to list notices: " + e.getMessage(), e);
        }
    }

    private Notice mapRow(ResultSet rs) throws SQLException {
        Notice n = new Notice();
        n.setNoticeId(rs.getInt("notice_id"));
        n.setTitle(rs.getString("title"));
        n.setContent(rs.getString("content"));
        n.setCategory(NoticeCategory.valueOf(rs.getString("category")));
        n.setTargetRole(NoticeTargetRole.valueOf(rs.getString("target_role")));
        n.setPublishDate(toLocalDate(rs.getDate("publish_date")));
        n.setExpiryDate(toLocalDate(rs.getDate("expiry_date")));
        n.setImportant(rs.getBoolean("is_important"));
        n.setPublishedByUserId(getNullableInt(rs, "published_by"));
        n.setPublishedByName(rs.getString("published_by_name"));
        mapTimestamps(rs, n);
        return n;
    }
}
