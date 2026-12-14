package com.campusflow.dao.impl;

import com.campusflow.dao.StudentDao;
import com.campusflow.exception.DatabaseException;
import com.campusflow.model.Student;
import com.campusflow.model.enums.Gender;
import com.campusflow.model.enums.StudentStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcStudentDao extends JdbcBaseDao implements StudentDao {

    private static final String BASE_SELECT =
            "SELECT s.student_id, s.student_code, s.user_id, u.username, s.department_id, " +
            "d.department_code, d.department_name, s.full_name, s.email, s.phone, s.date_of_birth, " +
            "s.gender, s.address, s.current_semester, s.admission_year, s.status, s.created_at, s.updated_at " +
            "FROM students s " +
            "JOIN departments d ON s.department_id = d.department_id " +
            "JOIN users u ON s.user_id = u.user_id";

    @Override
    public Student save(Student student) throws DatabaseException {
        try (Connection conn = getConnection()) {
            return save(conn, student);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to save student: " + e.getMessage(), e);
        }
    }

    @Override
    public Student save(Connection conn, Student s) throws DatabaseException {
        String sql = "INSERT INTO students (student_code, user_id, department_id, full_name, email, phone, " +
                "date_of_birth, gender, address, current_semester, admission_year, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, s.getStudentCode());
            ps.setInt(2, s.getUserId());
            ps.setInt(3, s.getDepartmentId());
            ps.setString(4, s.getFullName());
            ps.setString(5, s.getEmail());
            ps.setString(6, s.getPhone());
            ps.setDate(7, toSqlDate(s.getDateOfBirth()));
            ps.setString(8, s.getGender().name());
            ps.setString(9, s.getAddress());
            ps.setInt(10, s.getCurrentSemester());
            ps.setInt(11, s.getAdmissionYear());
            ps.setString(12, s.getStatus().name());
            ps.executeUpdate();
            s.setStudentId(extractGeneratedKey(ps));
            return s;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to save student: " + e.getMessage(), e);
        }
    }

    @Override
    public void update(Student student) throws DatabaseException {
        try (Connection conn = getConnection()) {
            update(conn, student);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update student: " + e.getMessage(), e);
        }
    }

    @Override
    public void update(Connection conn, Student s) throws DatabaseException {
        String sql = "UPDATE students SET department_id = ?, full_name = ?, email = ?, phone = ?, " +
                "date_of_birth = ?, gender = ?, address = ?, current_semester = ?, admission_year = ?, status = ? " +
                "WHERE student_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, s.getDepartmentId());
            ps.setString(2, s.getFullName());
            ps.setString(3, s.getEmail());
            ps.setString(4, s.getPhone());
            ps.setDate(5, toSqlDate(s.getDateOfBirth()));
            ps.setString(6, s.getGender().name());
            ps.setString(7, s.getAddress());
            ps.setInt(8, s.getCurrentSemester());
            ps.setInt(9, s.getAdmissionYear());
            ps.setString(10, s.getStatus().name());
            ps.setInt(11, s.getStudentId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update student: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteById(Integer id) throws DatabaseException {
        String sql = "DELETE FROM students WHERE student_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete student: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Student> findById(Integer id) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE s.student_id = ?", ps -> ps.setInt(1, id));
    }

    @Override
    public Optional<Student> findByStudentCode(String studentCode) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE s.student_code = ?", ps -> ps.setString(1, studentCode));
    }

    @Override
    public Optional<Student> findByUserId(int userId) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE s.user_id = ?", ps -> ps.setInt(1, userId));
    }

    @Override
    public Optional<Student> findByEmail(String email) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE s.email = ?", ps -> ps.setString(1, email));
    }

    @Override
    public List<Student> findAll() throws DatabaseException {
        return findMany(BASE_SELECT + " ORDER BY s.student_id DESC", ps -> {});
    }

    @Override
    public List<Student> search(String keyword) throws DatabaseException {
        String pattern = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        String sql = BASE_SELECT + " WHERE s.student_code LIKE ? OR s.full_name LIKE ? OR s.email LIKE ? ORDER BY s.full_name ASC";
        return findMany(sql, ps -> {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
        });
    }

    @Override
    public List<Student> findByDepartmentAndSemester(Integer departmentId, Integer semester) throws DatabaseException {
        StringBuilder sql = new StringBuilder(BASE_SELECT + " WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (departmentId != null) {
            sql.append(" AND s.department_id = ?");
            params.add(departmentId);
        }
        if (semester != null) {
            sql.append(" AND s.current_semester = ?");
            params.add(semester);
        }
        sql.append(" ORDER BY s.student_code ASC");
        return findMany(sql.toString(), ps -> {
            for (int i = 0; i < params.size(); i++) {
                ps.setInt(i + 1, (Integer) params.get(i));
            }
        });
    }

    @Override
    public int getNextSequenceForDepartmentYear(int departmentId, int admissionYear) throws DatabaseException {
        String sql = "SELECT COUNT(*) + 1 FROM students WHERE department_id = ? AND admission_year = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, departmentId);
            ps.setInt(2, admissionYear);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 1;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to calculate next student sequence: " + e.getMessage(), e);
        }
    }

    @Override
    public long countAll() throws DatabaseException {
        return executeCount("SELECT COUNT(*) FROM students");
    }

    @FunctionalInterface
    private interface StatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private Optional<Student> findOne(String sql, StatementBinder binder) throws DatabaseException {
        List<Student> list = findMany(sql, binder);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    private List<Student> findMany(String sql, StatementBinder binder) throws DatabaseException {
        List<Student> list = new ArrayList<>();
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query students: " + e.getMessage(), e);
        }
    }

    private Student mapRow(ResultSet rs) throws SQLException {
        Student s = new Student();
        s.setStudentId(rs.getInt("student_id"));
        s.setStudentCode(rs.getString("student_code"));
        s.setUserId(rs.getInt("user_id"));
        s.setUsername(rs.getString("username"));
        s.setDepartmentId(rs.getInt("department_id"));
        s.setDepartmentCode(rs.getString("department_code"));
        s.setDepartmentName(rs.getString("department_name"));
        s.setFullName(rs.getString("full_name"));
        s.setEmail(rs.getString("email"));
        s.setPhone(rs.getString("phone"));
        s.setDateOfBirth(toLocalDate(rs.getDate("date_of_birth")));
        s.setGender(Gender.valueOf(rs.getString("gender")));
        s.setAddress(rs.getString("address"));
        s.setCurrentSemester(rs.getInt("current_semester"));
        s.setAdmissionYear(rs.getInt("admission_year"));
        s.setStatus(StudentStatus.valueOf(rs.getString("status")));
        mapTimestamps(rs, s);
        return s;
    }
}
