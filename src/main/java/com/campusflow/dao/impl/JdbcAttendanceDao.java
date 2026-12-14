package com.campusflow.dao.impl;

import com.campusflow.dao.AttendanceDao;
import com.campusflow.exception.DatabaseException;
import com.campusflow.model.Attendance;
import com.campusflow.model.enums.AttendanceStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcAttendanceDao extends JdbcBaseDao implements AttendanceDao {

    private static final String BASE_SELECT =
            "SELECT a.attendance_id, a.student_id, s.student_code, s.full_name AS student_name, " +
            "a.course_id, c.course_code, c.course_name, a.attendance_date, a.status, " +
            "a.marked_by, f.full_name AS marked_by_name, a.remarks, a.created_at, a.updated_at " +
            "FROM attendance a " +
            "JOIN students s ON a.student_id = s.student_id " +
            "JOIN courses c ON a.course_id = c.course_id " +
            "LEFT JOIN faculty f ON a.marked_by = f.faculty_id";

    @Override
    public Attendance save(Attendance a) throws DatabaseException {
        String sql = "INSERT INTO attendance (student_id, course_id, attendance_date, status, marked_by, remarks) " +
                "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, a.getStudentId());
            ps.setInt(2, a.getCourseId());
            ps.setDate(3, toSqlDate(a.getAttendanceDate()));
            ps.setString(4, a.getStatus().name());
            setNullableInt(ps, 5, a.getMarkedByFacultyId());
            ps.setString(6, a.getRemarks());
            ps.executeUpdate();
            a.setAttendanceId(extractGeneratedKey(ps));
            return a;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to save attendance: " + e.getMessage(), e);
        }
    }

    @Override
    public void update(Attendance a) throws DatabaseException {
        String sql = "UPDATE attendance SET status = ?, marked_by = ?, remarks = ? WHERE attendance_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.getStatus().name());
            setNullableInt(ps, 2, a.getMarkedByFacultyId());
            ps.setString(3, a.getRemarks());
            ps.setInt(4, a.getAttendanceId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update attendance: " + e.getMessage(), e);
        }
    }

    @Override
    public void upsertBatch(Connection conn, List<Attendance> records) throws DatabaseException {
        String sql = "INSERT INTO attendance (student_id, course_id, attendance_date, status, marked_by, remarks) " +
                "VALUES (?, ?, ?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE status = VALUES(status), marked_by = VALUES(marked_by), remarks = VALUES(remarks)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Attendance a : records) {
                ps.setInt(1, a.getStudentId());
                ps.setInt(2, a.getCourseId());
                ps.setDate(3, toSqlDate(a.getAttendanceDate()));
                ps.setString(4, a.getStatus().name());
                setNullableInt(ps, 5, a.getMarkedByFacultyId());
                ps.setString(6, a.getRemarks());
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to batch save attendance: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteById(Integer id) throws DatabaseException {
        String sql = "DELETE FROM attendance WHERE attendance_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete attendance record: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Attendance> findById(Integer id) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE a.attendance_id = ?", ps -> ps.setInt(1, id));
    }

    @Override
    public Optional<Attendance> findByStudentCourseDate(int studentId, int courseId, LocalDate date) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE a.student_id = ? AND a.course_id = ? AND a.attendance_date = ?", ps -> {
            ps.setInt(1, studentId);
            ps.setInt(2, courseId);
            ps.setDate(3, toSqlDate(date));
        });
    }

    @Override
    public List<Attendance> findByStudent(int studentId) throws DatabaseException {
        return findMany(BASE_SELECT + " WHERE a.student_id = ? ORDER BY a.attendance_date DESC, c.course_code ASC",
                ps -> ps.setInt(1, studentId));
    }

    @Override
    public List<Attendance> findByCourseAndDate(int courseId, LocalDate date) throws DatabaseException {
        return findMany(BASE_SELECT + " WHERE a.course_id = ? AND a.attendance_date = ? ORDER BY s.student_code ASC",
                ps -> {
                    ps.setInt(1, courseId);
                    ps.setDate(2, toSqlDate(date));
                });
    }

    @Override
    public List<Attendance> findByCourse(int courseId) throws DatabaseException {
        return findMany(BASE_SELECT + " WHERE a.course_id = ? ORDER BY a.attendance_date DESC, s.student_code ASC",
                ps -> ps.setInt(1, courseId));
    }

    @Override
    public List<Attendance> findAll() throws DatabaseException {
        return findMany(BASE_SELECT + " ORDER BY a.attendance_date DESC, a.attendance_id DESC", ps -> {});
    }

    @FunctionalInterface
    private interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private Optional<Attendance> findOne(String sql, Binder binder) throws DatabaseException {
        List<Attendance> list = findMany(sql, binder);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    private List<Attendance> findMany(String sql, Binder binder) throws DatabaseException {
        List<Attendance> list = new ArrayList<>();
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query attendance: " + e.getMessage(), e);
        }
    }

    private Attendance mapRow(ResultSet rs) throws SQLException {
        Attendance a = new Attendance();
        a.setAttendanceId(rs.getInt("attendance_id"));
        a.setStudentId(rs.getInt("student_id"));
        a.setStudentCode(rs.getString("student_code"));
        a.setStudentName(rs.getString("student_name"));
        a.setCourseId(rs.getInt("course_id"));
        a.setCourseCode(rs.getString("course_code"));
        a.setCourseName(rs.getString("course_name"));
        a.setAttendanceDate(toLocalDate(rs.getDate("attendance_date")));
        a.setStatus(AttendanceStatus.valueOf(rs.getString("status")));
        a.setMarkedByFacultyId(getNullableInt(rs, "marked_by"));
        a.setMarkedByName(rs.getString("marked_by_name"));
        a.setRemarks(rs.getString("remarks"));
        mapTimestamps(rs, a);
        return a;
    }
}
