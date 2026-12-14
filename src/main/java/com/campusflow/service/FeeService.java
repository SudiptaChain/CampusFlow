package com.campusflow.service;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.FeePayment;
import com.campusflow.model.FeeStructure;
import com.campusflow.model.dto.FeeSummary;
import com.campusflow.model.dto.StudentFeeStatus;
import com.campusflow.model.enums.PaymentMode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface FeeService {
    FeeStructure saveFeeStructure(FeeStructure structure) throws CampusFlowException;

    FeeStructure updateFeeStructure(FeeStructure structure) throws CampusFlowException;

    void deleteFeeStructure(int feeStructureId) throws CampusFlowException;

    List<FeeStructure> getAllFeeStructures() throws CampusFlowException;

    FeePayment recordPayment(int studentId, int feeStructureId, BigDecimal amount, LocalDate paymentDate,
                             PaymentMode mode, String transactionRef, String remarks, Integer recordedByUserId)
            throws CampusFlowException;

    List<FeePayment> getPaymentsByStudent(int studentId) throws CampusFlowException;

    List<FeePayment> getAllPayments() throws CampusFlowException;

    List<StudentFeeStatus> getAllStudentFeeStatuses() throws CampusFlowException;

    List<StudentFeeStatus> getStudentFeeStatuses(int studentId) throws CampusFlowException;

    List<StudentFeeStatus> getPendingAndOverdueFeeStatuses() throws CampusFlowException;

    FeeSummary getOverallFeeSummary() throws CampusFlowException;

    String generateTextReceipt(FeePayment payment);
}
