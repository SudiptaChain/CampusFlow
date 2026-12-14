package com.campusflow.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Defines department and semester-wise fee breakdown and due date.
 */
public class FeeStructure extends BaseEntity {
    private int feeStructureId;
    private int departmentId;
    private String departmentCode;
    private String departmentName;
    private int semester;
    private String academicYear;
    private BigDecimal tuitionFee = BigDecimal.ZERO;
    private BigDecimal labFee = BigDecimal.ZERO;
    private BigDecimal libraryFee = BigDecimal.ZERO;
    private BigDecimal examFee = BigDecimal.ZERO;
    private BigDecimal otherFee = BigDecimal.ZERO;
    private BigDecimal totalAmount = BigDecimal.ZERO;
    private LocalDate dueDate;

    public int getFeeStructureId() {
        return feeStructureId;
    }

    public void setFeeStructureId(int feeStructureId) {
        this.feeStructureId = feeStructureId;
    }

    public int getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(int departmentId) {
        this.departmentId = departmentId;
    }

    public String getDepartmentCode() {
        return departmentCode;
    }

    public void setDepartmentCode(String departmentCode) {
        this.departmentCode = departmentCode;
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

    public String getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(String academicYear) {
        this.academicYear = academicYear;
    }

    public BigDecimal getTuitionFee() {
        return tuitionFee;
    }

    public void setTuitionFee(BigDecimal tuitionFee) {
        this.tuitionFee = tuitionFee;
    }

    public BigDecimal getLabFee() {
        return labFee;
    }

    public void setLabFee(BigDecimal labFee) {
        this.labFee = labFee;
    }

    public BigDecimal getLibraryFee() {
        return libraryFee;
    }

    public void setLibraryFee(BigDecimal libraryFee) {
        this.libraryFee = libraryFee;
    }

    public BigDecimal getExamFee() {
        return examFee;
    }

    public void setExamFee(BigDecimal examFee) {
        this.examFee = examFee;
    }

    public BigDecimal getOtherFee() {
        return otherFee;
    }

    public void setOtherFee(BigDecimal otherFee) {
        this.otherFee = otherFee;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public BigDecimal computeTotal() {
        return safe(tuitionFee)
                .add(safe(labFee))
                .add(safe(libraryFee))
                .add(safe(examFee))
                .add(safe(otherFee));
    }

    private BigDecimal safe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    @Override
    public String getDisplayTitle() {
        return (departmentCode != null ? departmentCode : "Dept#" + departmentId)
                + " Sem " + semester + " (" + academicYear + ")";
    }

    @Override
    public String toString() {
        return getDisplayTitle() + " - " + totalAmount;
    }
}
