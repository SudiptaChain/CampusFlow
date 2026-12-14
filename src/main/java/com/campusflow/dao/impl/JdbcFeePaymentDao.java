package com.campusflow.dao.impl;

import com.campusflow.dao.FeePaymentDao;
import com.campusflow.exception.DatabaseException;
import com.campusflow.model.FeePayment;
import com.campusflow.model.enums.PaymentMode;
import com.campusflow.model.enums.PaymentStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcFeePaymentDao extends JdbcBaseDao implements FeePaymentDao {

    private static final String BASE_SELECT =
            "SELECT fp.payment_id, fp.student_id, s.student_code, s.full_name AS student_name, " +
            "d.department_name, fs.semester, fp.fee_structure_id, fs.total_amount AS structure_total, " +
            "fp.amount_paid, fp.payment_date, fp.payment_mode, fp.transaction_ref, fp.receipt_number, " +
            "fp.status, fp.remarks, fp.recorded_by, u.full_name AS recorded_by_name, fp.created_at, fp.updated_at " +
            "FROM fee_payments fp " +
            "JOIN students s ON fp.student_id = s.student_id " +
            "JOIN fee_structures fs ON fp.fee_structure_id = fs.fee_structure_id " +
            "JOIN departments d ON fs.department_id = d.department_id " +
            "LEFT JOIN users u ON fp.recorded_by = u.user_id";

    @Override
    public FeePayment save(FeePayment payment) throws DatabaseException {
        try (Connection conn = getConnection()) {
            return save(conn, payment);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to save fee payment: " + e.getMessage(), e);
        }
    }

    @Override
    public FeePayment save(Connection conn, FeePayment fp) throws DatabaseException {
        String sql = "INSERT INTO fee_payments (student_id, fee_structure_id, amount_paid, payment_date, " +
                "payment_mode, transaction_ref, receipt_number, status, remarks, recorded_by) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, fp.getStudentId());
            ps.setInt(2, fp.getFeeStructureId());
            ps.setBigDecimal(3, fp.getAmountPaid());
            ps.setDate(4, toSqlDate(fp.getPaymentDate()));
            ps.setString(5, fp.getPaymentMode().name());
            ps.setString(6, fp.getTransactionRef());
            ps.setString(7, fp.getReceiptNumber());
            ps.setString(8, fp.getStatus().name());
            ps.setString(9, fp.getRemarks());
            setNullableInt(ps, 10, fp.getRecordedByUserId());
            ps.executeUpdate();
            fp.setPaymentId(extractGeneratedKey(ps));
            return fp;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to save fee payment: " + e.getMessage(), e);
        }
    }

    @Override
    public void update(FeePayment fp) throws DatabaseException {
        String sql = "UPDATE fee_payments SET status = ?, remarks = ? WHERE payment_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fp.getStatus().name());
            ps.setString(2, fp.getRemarks());
            ps.setInt(3, fp.getPaymentId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update fee payment: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteById(Integer id) throws DatabaseException {
        String sql = "DELETE FROM fee_payments WHERE payment_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete fee payment: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<FeePayment> findById(Integer id) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE fp.payment_id = ?", ps -> ps.setInt(1, id));
    }

    @Override
    public Optional<FeePayment> findByTransactionRef(String transactionRef) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE fp.transaction_ref = ?", ps -> ps.setString(1, transactionRef));
    }

    @Override
    public Optional<FeePayment> findByReceiptNumber(String receiptNumber) throws DatabaseException {
        return findOne(BASE_SELECT + " WHERE fp.receipt_number = ?", ps -> ps.setString(1, receiptNumber));
    }

    @Override
    public List<FeePayment> findByStudent(int studentId) throws DatabaseException {
        return findMany(BASE_SELECT + " WHERE fp.student_id = ? ORDER BY fp.payment_date DESC, fp.payment_id DESC",
                ps -> ps.setInt(1, studentId));
    }

    @Override
    public List<FeePayment> findByStudentAndStructure(int studentId, int feeStructureId) throws DatabaseException {
        return findMany(BASE_SELECT + " WHERE fp.student_id = ? AND fp.fee_structure_id = ? ORDER BY fp.payment_date ASC",
                ps -> {
                    ps.setInt(1, studentId);
                    ps.setInt(2, feeStructureId);
                });
    }

    @Override
    public List<FeePayment> findAll() throws DatabaseException {
        return findMany(BASE_SELECT + " ORDER BY fp.payment_date DESC, fp.payment_id DESC", ps -> {});
    }

    @FunctionalInterface
    private interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private Optional<FeePayment> findOne(String sql, Binder binder) throws DatabaseException {
        List<FeePayment> list = findMany(sql, binder);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    private List<FeePayment> findMany(String sql, Binder binder) throws DatabaseException {
        List<FeePayment> list = new ArrayList<>();
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query fee payments: " + e.getMessage(), e);
        }
    }

    private FeePayment mapRow(ResultSet rs) throws SQLException {
        FeePayment fp = new FeePayment();
        fp.setPaymentId(rs.getInt("payment_id"));
        fp.setStudentId(rs.getInt("student_id"));
        fp.setStudentCode(rs.getString("student_code"));
        fp.setStudentName(rs.getString("student_name"));
        fp.setDepartmentName(rs.getString("department_name"));
        fp.setSemester(rs.getInt("semester"));
        fp.setFeeStructureId(rs.getInt("fee_structure_id"));
        fp.setStructureTotal(rs.getBigDecimal("structure_total"));
        fp.setAmountPaid(rs.getBigDecimal("amount_paid"));
        fp.setPaymentDate(toLocalDate(rs.getDate("payment_date")));
        fp.setPaymentMode(PaymentMode.valueOf(rs.getString("payment_mode")));
        fp.setTransactionRef(rs.getString("transaction_ref"));
        fp.setReceiptNumber(rs.getString("receipt_number"));
        fp.setStatus(PaymentStatus.valueOf(rs.getString("status")));
        fp.setRemarks(rs.getString("remarks"));
        fp.setRecordedByUserId(getNullableInt(rs, "recorded_by"));
        fp.setRecordedByName(rs.getString("recorded_by_name"));
        mapTimestamps(rs, fp);
        return fp;
    }
}
