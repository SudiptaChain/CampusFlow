package com.campusflow.dao;

import com.campusflow.exception.DatabaseException;
import com.campusflow.model.FeePayment;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface FeePaymentDao extends CrudDao<FeePayment, Integer> {
    FeePayment save(Connection conn, FeePayment payment) throws DatabaseException;

    Optional<FeePayment> findByTransactionRef(String transactionRef) throws DatabaseException;

    Optional<FeePayment> findByReceiptNumber(String receiptNumber) throws DatabaseException;

    List<FeePayment> findByStudent(int studentId) throws DatabaseException;

    List<FeePayment> findByStudentAndStructure(int studentId, int feeStructureId) throws DatabaseException;
}
