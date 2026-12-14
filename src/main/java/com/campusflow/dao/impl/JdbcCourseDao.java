package com.campusflow.dao.impl;

import com.campusflow.dao.CourseDao;
import com.campusflow.exception.DatabaseException;
import com.campusflow.model.Course;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcCourseDao extends JdbcBaseDao implements CourseDao {

    private static final String BASE_SELECT =
            "SELECT c.course_id, c.course_code, c.course_name, c.department_id, d.department_code, d.department_name, " +
            "c.faculty_id, f.full_name AS faculty_name, c.semester, c.credits, c.max_marks, c.pass_marks, c.description, " +
            "c.created_at, c.updated_at " +
            "FROM courses c " +
            "JOIN departments d ON c.department_id = d.department_id " +
            "LEFT JOIN faculty f ON c.faculty_id = f.faculty_id";

    @Override
    public Course save(Course c) throws DatabaseException {
        String sql = "INSERT INTO courses (course_code, course_name, department_id, faculty_id, semester, credits, max_marks, pass_marks, description) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, c.getCourseCode());
            ps.setString(2, c.getCourseName());
            ps.setInt(3, c.getDepartmentId());
            setNullableInt(ps, 4, c.getFacultyId());
            ps.setInt(5, c.getSemester());
            ps.setInt(6, c.getCredits());
            ps.setInt(7, c.getMaxMarks());
            ps.setInt(8, c.getPassMarks());
            ps.setString(9, c.getDescription());
            ps.executeUpdate();
            c.setCourseId(extractGeneratedKey(ps));
            return c;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to save course: " + e.getMessage(), e);
        }
    }

    @Override
    public void update(Course c) throws DatabaseException {
        String sql = "UPDATE courses SET course_code = ?, course_name = ?, department_id = ?, faculty_id = ?, " +
                "semester = ?, credits = ?, max_marks = ?, pass_marks = ?, description = ? WHERE course_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, c.getCourseCode());
            ps.setString(2, c.getCourseName());
            ps.setInt(3, c.getDepartmentId());
            setNullableInt(ps, 4, c.getFacultyId());
            ps.setInt(5, c.getSemester());
            ps.setInt(6, c.getCredits());
            ps.setInt(7, c.getMaxMarks());
            ps.setInt(8, c.getPassMarks());
            ps.setString(9, c.getDescription());
            ps.setInt(10, c.getCourseId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update course: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteById(Integer id) throws DatabaseException {
        String sql = "DELETE FROM courses WHERE course_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete course: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Course> findById(Integer id) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE c.course_id = ?", ps -> ps.setInt(1, id));
    }

    @Override
    public Optional<Course> findByCourseCode(String courseCode) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE c.course_code = ?", ps -> ps.setString(1, courseCode));
    }

    @Override
    public List<Course> findByDepartment(int departmentId) throws DatabaseException {
        return findMany(BASE_SELECT + " WHERE c.department_id = ? ORDER BY c.semester ASC, c.course_code ASC",
                ps -> ps.setInt(1, departmentId));
    }

    @Override
    public List<Course> findByFaculty(int facultyId) throws DatabaseException {
        return findMany(BASE_SELECT + " WHERE c.faculty_id = ? ORDER BY c.semester ASC, c.course_code ASC",
                ps -> ps.setInt(1, facultyId));
    }

    @Override
    public List<Course> findAll() throws DatabaseException {
        return findMany(BASE_SELECT + " ORDER BY d.department_code ASC, c.semester ASC, c.course_code ASC", ps -> {});
    }

    @Override
    public List<Course> search(String keyword) throws DatabaseException {
        String pattern = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        return findMany(BASE_SELECT + " WHERE c.course_code LIKE ? OR c.course_name LIKE ? OR d.department_code LIKE ? ORDER BY c.course_code ASC",
                ps -> {
                    ps.setString(1, pattern);
                    ps.setString(2, pattern);
                    ps.setString(3, pattern);
                });
    }

    @Override
    public void assignFaculty(int courseId, Integer facultyId) throws DatabaseException {
        String sql = "UPDATE courses SET faculty_id = ? WHERE course_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            setNullableInt(ps, 1, facultyId);
            ps.setInt(2, courseId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to assign faculty to course: " + e.getMessage(), e);
        }
    }

    @FunctionalInterface
    private interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private Optional<Course> findOne(String sql, Binder binder) throws DatabaseException {
        List<Course> list = findMany(sql, binder);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    private List<Course> findMany(String sql, Binder binder) throws DatabaseException {
        List<Course> list = new ArrayList<>();
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query courses: " + e.getMessage(), e);
        }
    }

    private Course mapRow(ResultSet rs) throws SQLException {
        Course c = new Course();
        c.setCourseId(rs.getInt("course_id"));
        c.setCourseCode(rs.getString("course_code"));
        c.setCourseName(rs.getString("course_name"));
        c.setDepartmentId(rs.getInt("department_id"));
        c.setDepartmentCode(rs.getString("department_code"));
        c.setDepartmentName(rs.getString("department_name"));
        c.setFacultyId(getNullableInt(rs, "faculty_id"));
        c.setFacultyName(rs.getString("faculty_name"));
        c.setSemester(rs.getInt("semester"));
        c.setCredits(rs.getInt("credits"));
        c.setMaxMarks(rs.getInt("max_marks"));
        c.setPassMarks(rs.getInt("pass_marks"));
        c.setDescription(rs.getString("description"));
        mapTimestamps(rs, c);
        return c;
    }
}
