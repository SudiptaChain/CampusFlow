package com.campusflow.dao.impl;

import com.campusflow.dao.DepartmentDao;
import com.campusflow.exception.DatabaseException;
import com.campusflow.model.Department;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcDepartmentDao extends JdbcBaseDao implements DepartmentDao {

    private static final String BASE_SELECT =
            "SELECT department_id, department_code, department_name, head_of_department, description, created_at, updated_at FROM departments";

    @Override
    public Department save(Department department) throws DatabaseException {
        String sql = "INSERT INTO departments (department_code, department_name, head_of_department, description) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, department.getDepartmentCode());
            ps.setString(2, department.getDepartmentName());
            ps.setString(3, department.getHeadOfDepartment());
            ps.setString(4, department.getDescription());
            ps.executeUpdate();
            department.setDepartmentId(extractGeneratedKey(ps));
            return department;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to save department: " + e.getMessage(), e);
        }
    }

    @Override
    public void update(Department department) throws DatabaseException {
        String sql = "UPDATE departments SET department_code = ?, department_name = ?, head_of_department = ?, description = ? WHERE department_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, department.getDepartmentCode());
            ps.setString(2, department.getDepartmentName());
            ps.setString(3, department.getHeadOfDepartment());
            ps.setString(4, department.getDescription());
            ps.setInt(5, department.getDepartmentId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update department: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteById(Integer id) throws DatabaseException {
        String sql = "DELETE FROM departments WHERE department_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Cannot delete department (it may be referenced by students, faculty, or courses): " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Department> findById(Integer id) throws DatabaseException {
        String sql = BASE_SELECT + " WHERE department_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find department: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Department> findByCode(String departmentCode) throws DatabaseException {
        String sql = BASE_SELECT + " WHERE department_code = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, departmentCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find department by code: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Department> findByName(String departmentName) throws DatabaseException {
        String sql = BASE_SELECT + " WHERE department_name = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, departmentName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find department by name: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Department> findAll() throws DatabaseException {
        String sql = BASE_SELECT + " ORDER BY department_name ASC";
        List<Department> list = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to list departments: " + e.getMessage(), e);
        }
    }

    private Department mapRow(ResultSet rs) throws SQLException {
        Department d = new Department();
        d.setDepartmentId(rs.getInt("department_id"));
        d.setDepartmentCode(rs.getString("department_code"));
        d.setDepartmentName(rs.getString("department_name"));
        d.setHeadOfDepartment(rs.getString("head_of_department"));
        d.setDescription(rs.getString("description"));
        mapTimestamps(rs, d);
        return d;
    }
}
