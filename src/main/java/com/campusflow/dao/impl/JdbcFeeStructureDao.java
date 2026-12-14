package com.campusflow.dao.impl;

import com.campusflow.dao.FeeStructureDao;
import com.campusflow.exception.DatabaseException;
import com.campusflow.model.FeeStructure;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcFeeStructureDao extends JdbcBaseDao implements FeeStructureDao {

    private static final String BASE_SELECT =
            "SELECT fs.fee_structure_id, fs.department_id, d.department_code, d.department_name, " +
            "fs.semester, fs.academic_year, fs.tuition_fee, fs.lab_fee, fs.library_fee, fs.exam_fee, " +
            "fs.other_fee, fs.total_amount, fs.due_date, fs.created_at, fs.updated_at " +
            "FROM fee_structures fs " +
            "JOIN departments d ON fs.department_id = d.department_id";

    @Override
    public FeeStructure save(FeeStructure fs) throws DatabaseException {
        String sql = "INSERT INTO fee_structures (department_id, semester, academic_year, tuition_fee, lab_fee, " +
                "library_fee, exam_fee, other_fee, total_amount, due_date) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, fs.getDepartmentId());
            ps.setInt(2, fs.getSemester());
            ps.setString(3, fs.getAcademicYear());
            ps.setBigDecimal(4, fs.getTuitionFee());
            ps.setBigDecimal(5, fs.getLabFee());
            ps.setBigDecimal(6, fs.getLibraryFee());
            ps.setBigDecimal(7, fs.getExamFee());
            ps.setBigDecimal(8, fs.getOtherFee());
            ps.setBigDecimal(9, fs.getTotalAmount());
            ps.setDate(10, toSqlDate(fs.getDueDate()));
            ps.executeUpdate();
            fs.setFeeStructureId(extractGeneratedKey(ps));
            return fs;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to save fee structure: " + e.getMessage(), e);
        }
    }

    @Override
    public void update(FeeStructure fs) throws DatabaseException {
        String sql = "UPDATE fee_structures SET department_id = ?, semester = ?, academic_year = ?, tuition_fee = ?, " +
                "lab_fee = ?, library_fee = ?, exam_fee = ?, other_fee = ?, total_amount = ?, due_date = ? " +
                "WHERE fee_structure_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, fs.getDepartmentId());
            ps.setInt(2, fs.getSemester());
            ps.setString(3, fs.getAcademicYear());
            ps.setBigDecimal(4, fs.getTuitionFee());
            ps.setBigDecimal(5, fs.getLabFee());
            ps.setBigDecimal(6, fs.getLibraryFee());
            ps.setBigDecimal(7, fs.getExamFee());
            ps.setBigDecimal(8, fs.getOtherFee());
            ps.setBigDecimal(9, fs.getTotalAmount());
            ps.setDate(10, toSqlDate(fs.getDueDate()));
            ps.setInt(11, fs.getFeeStructureId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update fee structure: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteById(Integer id) throws DatabaseException {
        String sql = "DELETE FROM fee_structures WHERE fee_structure_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Cannot delete fee structure (payments may exist): " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<FeeStructure> findById(Integer id) throws DatabaseException {
        String sql = BASE_SELECT + " WHERE fs.fee_structure_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find fee structure: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<FeeStructure> findByDeptSemesterYear(int departmentId, int semester, String academicYear) throws DatabaseException {
        String sql = BASE_SELECT + " WHERE fs.department_id = ? AND fs.semester = ? AND fs.academic_year = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, departmentId);
            ps.setInt(2, semester);
            ps.setString(3, academicYear);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find fee structure: " + e.getMessage(), e);
        }
    }

    @Override
    public List<FeeStructure> findAll() throws DatabaseException {
        String sql = BASE_SELECT + " ORDER BY fs.academic_year DESC, d.department_code ASC, fs.semester ASC";
        List<FeeStructure> list = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to list fee structures: " + e.getMessage(), e);
        }
    }

    private FeeStructure mapRow(ResultSet rs) throws SQLException {
        FeeStructure fs = new FeeStructure();
        fs.setFeeStructureId(rs.getInt("fee_structure_id"));
        fs.setDepartmentId(rs.getInt("department_id"));
        fs.setDepartmentCode(rs.getString("department_code"));
        fs.setDepartmentName(rs.getString("department_name"));
        fs.setSemester(rs.getInt("semester"));
        fs.setAcademicYear(rs.getString("academic_year"));
        fs.setTuitionFee(rs.getBigDecimal("tuition_fee"));
        fs.setLabFee(rs.getBigDecimal("lab_fee"));
        fs.setLibraryFee(rs.getBigDecimal("library_fee"));
        fs.setExamFee(rs.getBigDecimal("exam_fee"));
        fs.setOtherFee(rs.getBigDecimal("other_fee"));
        fs.setTotalAmount(rs.getBigDecimal("total_amount"));
        fs.setDueDate(toLocalDate(rs.getDate("due_date")));
        mapTimestamps(rs, fs);
        return fs;
    }
}
