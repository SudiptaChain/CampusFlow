package com.campusflow.dao.impl;

import com.campusflow.dao.ResultDao;
import com.campusflow.exception.DatabaseException;
import com.campusflow.model.Result;
import com.campusflow.model.enums.ResultStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcResultDao extends JdbcBaseDao implements ResultDao {

    private static final String BASE_SELECT =
            "SELECT r.result_id, r.exam_id, ex.exam_name, ex.course_id, c.course_code, c.course_name, " +
            "ex.semester, ex.max_marks, ex.pass_marks, r.student_id, s.student_code, s.full_name AS student_name, " +
            "r.marks_obtained, r.percentage, r.grade, r.grade_points, r.result_status, r.remarks, r.entered_by, " +
            "r.created_at, r.updated_at " +
            "FROM results r " +
            "JOIN examinations ex ON r.exam_id = ex.exam_id " +
            "JOIN courses c ON ex.course_id = c.course_id " +
            "JOIN students s ON r.student_id = s.student_id";

    @Override
    public Result save(Result r) throws DatabaseException {
        String sql = "INSERT INTO results (exam_id, student_id, marks_obtained, percentage, grade, grade_points, result_status, remarks, entered_by) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getExamId());
            ps.setInt(2, r.getStudentId());
            ps.setDouble(3, r.getMarksObtained());
            ps.setDouble(4, r.getPercentage());
            ps.setString(5, r.getGrade());
            ps.setDouble(6, r.getGradePoints());
            ps.setString(7, r.getResultStatus().name());
            ps.setString(8, r.getRemarks());
            setNullableInt(ps, 9, r.getEnteredByFacultyId());
            ps.executeUpdate();
            r.setResultId(extractGeneratedKey(ps));
            return r;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to save result: " + e.getMessage(), e);
        }
    }

    @Override
    public void update(Result r) throws DatabaseException {
        String sql = "UPDATE results SET marks_obtained = ?, percentage = ?, grade = ?, grade_points = ?, " +
                "result_status = ?, remarks = ?, entered_by = ? WHERE result_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, r.getMarksObtained());
            ps.setDouble(2, r.getPercentage());
            ps.setString(3, r.getGrade());
            ps.setDouble(4, r.getGradePoints());
            ps.setString(5, r.getResultStatus().name());
            ps.setString(6, r.getRemarks());
            setNullableInt(ps, 7, r.getEnteredByFacultyId());
            ps.setInt(8, r.getResultId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update result: " + e.getMessage(), e);
        }
    }

    @Override
    public void upsertBatch(Connection conn, List<Result> results) throws DatabaseException {
        String sql = "INSERT INTO results (exam_id, student_id, marks_obtained, percentage, grade, grade_points, result_status, remarks, entered_by) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE marks_obtained = VALUES(marks_obtained), percentage = VALUES(percentage), " +
                "grade = VALUES(grade), grade_points = VALUES(grade_points), result_status = VALUES(result_status), " +
                "remarks = VALUES(remarks), entered_by = VALUES(entered_by)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Result r : results) {
                ps.setInt(1, r.getExamId());
                ps.setInt(2, r.getStudentId());
                ps.setDouble(3, r.getMarksObtained());
                ps.setDouble(4, r.getPercentage());
                ps.setString(5, r.getGrade());
                ps.setDouble(6, r.getGradePoints());
                ps.setString(7, r.getResultStatus().name());
                ps.setString(8, r.getRemarks());
                setNullableInt(ps, 9, r.getEnteredByFacultyId());
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to save examination results batch: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteById(Integer id) throws DatabaseException {
        String sql = "DELETE FROM results WHERE result_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete result: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Result> findById(Integer id) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE r.result_id = ?", ps -> ps.setInt(1, id));
    }

    @Override
    public Optional<Result> findByExamAndStudent(int examId, int studentId) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE r.exam_id = ? AND r.student_id = ?", ps -> {
            ps.setInt(1, examId);
            ps.setInt(2, studentId);
        });
    }

    @Override
    public List<Result> findByExam(int examId) throws DatabaseException {
        return findMany(BASE_SELECT + " WHERE r.exam_id = ? ORDER BY s.student_code ASC", ps -> ps.setInt(1, examId));
    }

    @Override
    public List<Result> findByStudent(int studentId) throws DatabaseException {
        return findMany(BASE_SELECT + " WHERE r.student_id = ? ORDER BY ex.semester ASC, c.course_code ASC",
                ps -> ps.setInt(1, studentId));
    }

    @Override
    public List<Result> findAll() throws DatabaseException {
        return findMany(BASE_SELECT + " ORDER BY r.result_id DESC", ps -> {});
    }

    @FunctionalInterface
    private interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private Optional<Result> findOne(String sql, Binder binder) throws DatabaseException {
        List<Result> list = findMany(sql, binder);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    private List<Result> findMany(String sql, Binder binder) throws DatabaseException {
        List<Result> list = new ArrayList<>();
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query results: " + e.getMessage(), e);
        }
    }

    private Result mapRow(ResultSet rs) throws SQLException {
        Result r = new Result();
        r.setResultId(rs.getInt("result_id"));
        r.setExamId(rs.getInt("exam_id"));
        r.setExamName(rs.getString("exam_name"));
        r.setCourseId(rs.getInt("course_id"));
        r.setCourseCode(rs.getString("course_code"));
        r.setCourseName(rs.getString("course_name"));
        r.setSemester(rs.getInt("semester"));
        r.setMaxMarks(rs.getDouble("max_marks"));
        r.setPassMarks(rs.getDouble("pass_marks"));
        r.setStudentId(rs.getInt("student_id"));
        r.setStudentCode(rs.getString("student_code"));
        r.setStudentName(rs.getString("student_name"));
        r.setMarksObtained(rs.getDouble("marks_obtained"));
        r.setPercentage(rs.getDouble("percentage"));
        r.setGrade(rs.getString("grade"));
        r.setGradePoints(rs.getDouble("grade_points"));
        r.setResultStatus(ResultStatus.valueOf(rs.getString("result_status")));
        r.setRemarks(rs.getString("remarks"));
        r.setEnteredByFacultyId(getNullableInt(rs, "entered_by"));
        mapTimestamps(rs, r);
        return r;
    }
}
