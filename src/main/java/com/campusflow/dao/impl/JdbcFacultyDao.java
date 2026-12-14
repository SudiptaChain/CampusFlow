package com.campusflow.dao.impl;

import com.campusflow.dao.FacultyDao;
import com.campusflow.exception.DatabaseException;
import com.campusflow.model.Faculty;
import com.campusflow.model.enums.FacultyStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcFacultyDao extends JdbcBaseDao implements FacultyDao {

    private static final String BASE_SELECT =
            "SELECT f.faculty_id, f.faculty_code, f.user_id, u.username, f.department_id, " +
            "d.department_code, d.department_name, f.full_name, f.email, f.phone, " +
            "f.designation, f.qualification, f.specialization, f.joining_date, f.status, f.created_at, f.updated_at " +
            "FROM faculty f " +
            "JOIN departments d ON f.department_id = d.department_id " +
            "JOIN users u ON f.user_id = u.user_id";

    @Override
    public Faculty save(Faculty faculty) throws DatabaseException {
        try (Connection conn = getConnection()) {
            return save(conn, faculty);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to save faculty: " + e.getMessage(), e);
        }
    }

    @Override
    public Faculty save(Connection conn, Faculty f) throws DatabaseException {
        String sql = "INSERT INTO faculty (faculty_code, user_id, department_id, full_name, email, phone, " +
                "designation, qualification, specialization, joining_date, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, f.getFacultyCode());
            ps.setInt(2, f.getUserId());
            ps.setInt(3, f.getDepartmentId());
            ps.setString(4, f.getFullName());
            ps.setString(5, f.getEmail());
            ps.setString(6, f.getPhone());
            ps.setString(7, f.getDesignation());
            ps.setString(8, f.getQualification());
            ps.setString(9, f.getSpecialization());
            ps.setDate(10, toSqlDate(f.getJoiningDate()));
            ps.setString(11, f.getStatus().name());
            ps.executeUpdate();
            f.setFacultyId(extractGeneratedKey(ps));
            return f;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to save faculty: " + e.getMessage(), e);
        }
    }

    @Override
    public void update(Faculty faculty) throws DatabaseException {
        try (Connection conn = getConnection()) {
            update(conn, faculty);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update faculty: " + e.getMessage(), e);
        }
    }

    @Override
    public void update(Connection conn, Faculty f) throws DatabaseException {
        String sql = "UPDATE faculty SET department_id = ?, full_name = ?, email = ?, phone = ?, " +
                "designation = ?, qualification = ?, specialization = ?, joining_date = ?, status = ? WHERE faculty_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, f.getDepartmentId());
            ps.setString(2, f.getFullName());
            ps.setString(3, f.getEmail());
            ps.setString(4, f.getPhone());
            ps.setString(5, f.getDesignation());
            ps.setString(6, f.getQualification());
            ps.setString(7, f.getSpecialization());
            ps.setDate(8, toSqlDate(f.getJoiningDate()));
            ps.setString(9, f.getStatus().name());
            ps.setInt(10, f.getFacultyId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update faculty: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteById(Integer id) throws DatabaseException {
        String sql = "DELETE FROM faculty WHERE faculty_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete faculty: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Faculty> findById(Integer id) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE f.faculty_id = ?", ps -> ps.setInt(1, id));
    }

    @Override
    public Optional<Faculty> findByFacultyCode(String facultyCode) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE f.faculty_code = ?", ps -> ps.setString(1, facultyCode));
    }

    @Override
    public Optional<Faculty> findByUserId(int userId) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE f.user_id = ?", ps -> ps.setInt(1, userId));
    }

    @Override
    public Optional<Faculty> findByEmail(String email) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE f.email = ?", ps -> ps.setString(1, email));
    }

    @Override
    public List<Faculty> findAll() throws DatabaseException {
        return findMany(BASE_SELECT + " ORDER BY f.faculty_id DESC", ps -> {});
    }

    @Override
    public List<Faculty> search(String keyword) throws DatabaseException {
        String pattern = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        String sql = BASE_SELECT + " WHERE f.faculty_code LIKE ? OR f.full_name LIKE ? OR f.designation LIKE ? OR d.department_code LIKE ? ORDER BY f.full_name ASC";
        return findMany(sql, ps -> {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            ps.setString(4, pattern);
        });
    }

    @Override
    public int getNextSequenceForDepartmentYear(int departmentId, int joiningYear) throws DatabaseException {
        String sql = "SELECT COUNT(*) + 1 FROM faculty WHERE department_id = ? AND YEAR(joining_date) = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, departmentId);
            ps.setInt(2, joiningYear);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 1;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to calculate next faculty sequence: " + e.getMessage(), e);
        }
    }

    @Override
    public long countAll() throws DatabaseException {
        return executeCount("SELECT COUNT(*) FROM faculty");
    }

    @FunctionalInterface
    private interface StatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private Optional<Faculty> findOne(String sql, StatementBinder binder) throws DatabaseException {
        List<Faculty> list = findMany(sql, binder);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    private List<Faculty> findMany(String sql, StatementBinder binder) throws DatabaseException {
        List<Faculty> list = new ArrayList<>();
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query faculty: " + e.getMessage(), e);
        }
    }

    private Faculty mapRow(ResultSet rs) throws SQLException {
        Faculty f = new Faculty();
        f.setFacultyId(rs.getInt("faculty_id"));
        f.setFacultyCode(rs.getString("faculty_code"));
        f.setUserId(rs.getInt("user_id"));
        f.setUsername(rs.getString("username"));
        f.setDepartmentId(rs.getInt("department_id"));
        f.setDepartmentCode(rs.getString("department_code"));
        f.setDepartmentName(rs.getString("department_name"));
        f.setFullName(rs.getString("full_name"));
        f.setEmail(rs.getString("email"));
        f.setPhone(rs.getString("phone"));
        f.setDesignation(rs.getString("designation"));
        f.setQualification(rs.getString("qualification"));
        f.setSpecialization(rs.getString("specialization"));
        f.setJoiningDate(toLocalDate(rs.getDate("joining_date")));
        f.setStatus(FacultyStatus.valueOf(rs.getString("status")));
        mapTimestamps(rs, f);
        return f;
    }
}
