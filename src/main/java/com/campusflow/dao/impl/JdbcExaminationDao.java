package com.campusflow.dao.impl;

import com.campusflow.dao.ExaminationDao;
import com.campusflow.exception.DatabaseException;
import com.campusflow.model.Examination;
import com.campusflow.model.enums.ExamType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcExaminationDao extends JdbcBaseDao implements ExaminationDao {

    private static final String BASE_SELECT =
            "SELECT ex.exam_id, ex.exam_name, ex.exam_type, ex.course_id, c.course_code, c.course_name, " +
            "ex.semester, ex.academic_year, ex.exam_date, ex.max_marks, ex.pass_marks, ex.created_at, ex.updated_at " +
            "FROM examinations ex " +
            "JOIN courses c ON ex.course_id = c.course_id";

    @Override
    public Examination save(Examination ex) throws DatabaseException {
        String sql = "INSERT INTO examinations (exam_name, exam_type, course_id, semester, academic_year, exam_date, max_marks, pass_marks) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, ex.getExamName());
            ps.setString(2, ex.getExamType().name());
            ps.setInt(3, ex.getCourseId());
            ps.setInt(4, ex.getSemester());
            ps.setString(5, ex.getAcademicYear());
            ps.setDate(6, toSqlDate(ex.getExamDate()));
            ps.setDouble(7, ex.getMaxMarks());
            ps.setDouble(8, ex.getPassMarks());
            ps.executeUpdate();
            ex.setExamId(extractGeneratedKey(ps));
            return ex;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to save examination: " + e.getMessage(), e);
        }
    }

    @Override
    public void update(Examination ex) throws DatabaseException {
        String sql = "UPDATE examinations SET exam_name = ?, exam_type = ?, course_id = ?, semester = ?, " +
                "academic_year = ?, exam_date = ?, max_marks = ?, pass_marks = ? WHERE exam_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ex.getExamName());
            ps.setString(2, ex.getExamType().name());
            ps.setInt(3, ex.getCourseId());
            ps.setInt(4, ex.getSemester());
            ps.setString(5, ex.getAcademicYear());
            ps.setDate(6, toSqlDate(ex.getExamDate()));
            ps.setDouble(7, ex.getMaxMarks());
            ps.setDouble(8, ex.getPassMarks());
            ps.setInt(9, ex.getExamId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update examination: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteById(Integer id) throws DatabaseException {
        String sql = "DELETE FROM examinations WHERE exam_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete examination: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Examination> findById(Integer id) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE ex.exam_id = ?", ps -> ps.setInt(1, id));
    }

    @Override
    public Optional<Examination> findByNameCourseYear(String examName, int courseId, String academicYear) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE ex.exam_name = ? AND ex.course_id = ? AND ex.academic_year = ?", ps -> {
            ps.setString(1, examName);
            ps.setInt(2, courseId);
            ps.setString(3, academicYear);
        });
    }

    @Override
    public List<Examination> findByCourse(int courseId) throws DatabaseException {
        return findMany(BASE_SELECT + " WHERE ex.course_id = ? ORDER BY ex.exam_date DESC", ps -> ps.setInt(1, courseId));
    }

    @Override
    public List<Examination> findAll() throws DatabaseException {
        return findMany(BASE_SELECT + " ORDER BY ex.exam_date DESC, ex.exam_id DESC", ps -> {});
    }

    @FunctionalInterface
    private interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private Optional<Examination> findOne(String sql, Binder binder) throws DatabaseException {
        List<Examination> list = findMany(sql, binder);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    private List<Examination> findMany(String sql, Binder binder) throws DatabaseException {
        List<Examination> list = new ArrayList<>();
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query examinations: " + e.getMessage(), e);
        }
    }

    private Examination mapRow(ResultSet rs) throws SQLException {
        Examination ex = new Examination();
        ex.setExamId(rs.getInt("exam_id"));
        ex.setExamName(rs.getString("exam_name"));
        ex.setExamType(ExamType.valueOf(rs.getString("exam_type")));
        ex.setCourseId(rs.getInt("course_id"));
        ex.setCourseCode(rs.getString("course_code"));
        ex.setCourseName(rs.getString("course_name"));
        ex.setSemester(rs.getInt("semester"));
        ex.setAcademicYear(rs.getString("academic_year"));
        ex.setExamDate(toLocalDate(rs.getDate("exam_date")));
        ex.setMaxMarks(rs.getDouble("max_marks"));
        ex.setPassMarks(rs.getDouble("pass_marks"));
        mapTimestamps(rs, ex);
        return ex;
    }
}
