package com.campusflow.controller;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.FeePayment;
import com.campusflow.model.FeeStructure;
import com.campusflow.model.dto.FeeSummary;
import com.campusflow.model.dto.StudentFeeStatus;
import com.campusflow.model.enums.PaymentMode;
import com.campusflow.model.enums.UserRole;
import com.campusflow.service.FeeService;
import com.campusflow.util.SessionManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class FeeController {
    private final FeeService feeService;

    public FeeController(FeeService feeService) {
        this.feeService = feeService;
    }

    public FeeStructure saveFeeStructure(FeeStructure structure) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        return feeService.saveFeeStructure(structure);
    }

    public FeeStructure updateFeeStructure(FeeStructure structure) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        return feeService.updateFeeStructure(structure);
    }

    public void deleteFeeStructure(int feeStructureId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        feeService.deleteFeeStructure(feeStructureId);
    }

    public List<FeeStructure> getAllFeeStructures() throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.STUDENT);
        return feeService.getAllFeeStructures();
    }

    public FeePayment recordPayment(int studentId, int feeStructureId, BigDecimal amount, LocalDate paymentDate,
                                    PaymentMode mode, String transactionRef, String remarks) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        Integer recorderId = SessionManager.getCurrentUser() != null
                ? SessionManager.getCurrentUser().getUserId()
                : null;
        return feeService.recordPayment(studentId, feeStructureId, amount, paymentDate, mode, transactionRef, remarks, recorderId);
    }

    public List<FeePayment> getPaymentsByStudent(int studentId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.STUDENT);
        if (SessionManager.hasRole(UserRole.STUDENT) && SessionManager.getCurrentStudent() != null
                && SessionManager.getCurrentStudent().getStudentId() != studentId) {
            throw new CampusFlowException("Students can only view their own payments.");
        }
        return feeService.getPaymentsByStudent(studentId);
    }

    public List<FeePayment> getAllPayments() throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        return feeService.getAllPayments();
    }

    public List<StudentFeeStatus> getAllStudentFeeStatuses() throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        return feeService.getAllStudentFeeStatuses();
    }

    public List<StudentFeeStatus> getStudentFeeStatuses(int studentId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.STUDENT);
        if (SessionManager.hasRole(UserRole.STUDENT) && SessionManager.getCurrentStudent() != null
                && SessionManager.getCurrentStudent().getStudentId() != studentId) {
            throw new CampusFlowException("Students can only view their own fee status.");
        }
        return feeService.getStudentFeeStatuses(studentId);
    }

    public List<StudentFeeStatus> getPendingAndOverdueFeeStatuses() throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        return feeService.getPendingAndOverdueFeeStatuses();
    }

    public FeeSummary getOverallFeeSummary() throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        return feeService.getOverallFeeSummary();
    }

    public String generateReceiptText(FeePayment payment) {
        return feeService.generateTextReceipt(payment);
    }
}
