package com.campusflow.dao.impl;

import com.campusflow.dao.EnrollmentDao;
import com.campusflow.exception.DatabaseException;
import com.campusflow.model.Enrollment;
import com.campusflow.model.enums.EnrollmentStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcEnrollmentDao extends JdbcBaseDao implements EnrollmentDao {

    private static final String BASE_SELECT =
            "SELECT e.enrollment_id, e.student_id, s.student_code, s.full_name AS student_name, " +
            "e.course_id, c.course_code, c.course_name, e.semester, e.academic_year, " +
            "e.enrollment_date, e.status, e.created_at, e.updated_at " +
            "FROM enrollments e " +
            "JOIN students s ON e.student_id = s.student_id " +
            "JOIN courses c ON e.course_id = c.course_id";

    @Override
    public Enrollment save(Enrollment e) throws DatabaseException {
        String sql = "INSERT INTO enrollments (student_id, course_id, semester, academic_year, enrollment_date, status) " +
                "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, e.getStudentId());
            ps.setInt(2, e.getCourseId());
            ps.setInt(3, e.getSemester());
            ps.setString(4, e.getAcademicYear());
            ps.setDate(5, toSqlDate(e.getEnrollmentDate()));
            ps.setString(6, e.getStatus().name());
            ps.executeUpdate();
            e.setEnrollmentId(extractGeneratedKey(ps));
            return e;
        } catch (SQLException ex) {
            throw new DatabaseException("Failed to save enrollment: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void update(Enrollment e) throws DatabaseException {
        String sql = "UPDATE enrollments SET semester = ?, academic_year = ?, status = ? WHERE enrollment_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, e.getSemester());
            ps.setString(2, e.getAcademicYear());
            ps.setString(3, e.getStatus().name());
            ps.setInt(4, e.getEnrollmentId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DatabaseException("Failed to update enrollment: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void deleteById(Integer id) throws DatabaseException {
        String sql = "DELETE FROM enrollments WHERE enrollment_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DatabaseException("Failed to delete enrollment: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<Enrollment> findById(Integer id) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE e.enrollment_id = ?", ps -> ps.setInt(1, id));
    }

    @Override
    public Optional<Enrollment> findByStudentCourseYear(int studentId, int courseId, String academicYear) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE e.student_id = ? AND e.course_id = ? AND e.academic_year = ?", ps -> {
            ps.setInt(1, studentId);
            ps.setInt(2, courseId);
            ps.setString(3, academicYear);
        });
    }

    @Override
    public List<Enrollment> findByCourse(int courseId) throws DatabaseException {
        return findMany(BASE_SELECT + " WHERE e.course_id = ? ORDER BY s.student_code ASC", ps -> ps.setInt(1, courseId));
    }

    @Override
    public List<Enrollment> findByStudent(int studentId) throws DatabaseException {
        return findMany(BASE_SELECT + " WHERE e.student_id = ? ORDER BY e.semester ASC, c.course_code ASC",
                ps -> ps.setInt(1, studentId));
    }

    @Override
    public List<Enrollment> findAll() throws DatabaseException {
        return findMany(BASE_SELECT + " ORDER BY e.enrollment_id DESC", ps -> {});
    }

    @FunctionalInterface
    private interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private Optional<Enrollment> findOne(String sql, Binder binder) throws DatabaseException {
        List<Enrollment> list = findMany(sql, binder);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    private List<Enrollment> findMany(String sql, Binder binder) throws DatabaseException {
        List<Enrollment> list = new ArrayList<>();
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new DatabaseException("Failed to query enrollments: " + ex.getMessage(), ex);
        }
    }

    private Enrollment mapRow(ResultSet rs) throws SQLException {
        Enrollment e = new Enrollment();
        e.setEnrollmentId(rs.getInt("enrollment_id"));
        e.setStudentId(rs.getInt("student_id"));
        e.setStudentCode(rs.getString("student_code"));
        e.setStudentName(rs.getString("student_name"));
        e.setCourseId(rs.getInt("course_id"));
        e.setCourseCode(rs.getString("course_code"));
        e.setCourseName(rs.getString("course_name"));
        e.setSemester(rs.getInt("semester"));
        e.setAcademicYear(rs.getString("academic_year"));
        e.setEnrollmentDate(toLocalDate(rs.getDate("enrollment_date")));
        e.setStatus(EnrollmentStatus.valueOf(rs.getString("status")));
        mapTimestamps(rs, e);
        return e;
    }
}
