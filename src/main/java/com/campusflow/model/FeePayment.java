package com.campusflow.model;

import com.campusflow.model.enums.PaymentMode;
import com.campusflow.model.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Represents a recorded fee payment transaction with receipt reference.
 */
public class FeePayment extends BaseEntity {
    private int paymentId;
    private int studentId;
    private String studentCode;
    private String studentName;
    private String departmentName;
    private int semester;
    private int feeStructureId;
    private BigDecimal structureTotal;
    private BigDecimal amountPaid;
    private LocalDate paymentDate;
    private PaymentMode paymentMode;
    private String transactionRef;
    private String receiptNumber;
    private PaymentStatus status;
    private String remarks;
    private Integer recordedByUserId;
    private String recordedByName;

    public int getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(int paymentId) {
        this.paymentId = paymentId;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public String getStudentCode() {
        return studentCode;
    }

    public void setStudentCode(String studentCode) {
        this.studentCode = studentCode;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
    }

    public int getSemester() {
        return semester;
    }

    public void setSemester(int semester) {
        this.semester = semester;
    }

    public int getFeeStructureId() {
        return feeStructureId;
    }

    public void setFeeStructureId(int feeStructureId) {
        this.feeStructureId = feeStructureId;
    }

    public BigDecimal getStructureTotal() {
        return structureTotal;
    }

    public void setStructureTotal(BigDecimal structureTotal) {
        this.structureTotal = structureTotal;
    }

    public BigDecimal getAmountPaid() {
        return amountPaid;
    }

    public void setAmountPaid(BigDecimal amountPaid) {
        this.amountPaid = amountPaid;
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(LocalDate paymentDate) {
        this.paymentDate = paymentDate;
    }

    public PaymentMode getPaymentMode() {
        return paymentMode;
    }

    public void setPaymentMode(PaymentMode paymentMode) {
        this.paymentMode = paymentMode;
    }

    public String getTransactionRef() {
        return transactionRef;
    }

    public void setTransactionRef(String transactionRef) {
        this.transactionRef = transactionRef;
    }

    public String getReceiptNumber() {
        return receiptNumber;
    }

    public void setReceiptNumber(String receiptNumber) {
        this.receiptNumber = receiptNumber;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public void setStatus(PaymentStatus status) {
        this.status = status;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public Integer getRecordedByUserId() {
        return recordedByUserId;
    }

    public void setRecordedByUserId(Integer recordedByUserId) {
        this.recordedByUserId = recordedByUserId;
    }

    public String getRecordedByName() {
        return recordedByName;
    }

    public void setRecordedByName(String recordedByName) {
        this.recordedByName = recordedByName;
    }

    @Override
    public String getDisplayTitle() {
        return receiptNumber + " - " + studentCode;
    }
}
