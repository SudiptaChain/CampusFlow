package com.campusflow.model.dto;

import java.math.BigDecimal;

/**
 * Institution-wide fee collection and pending fee summary.
 */
public class FeeSummary {
    private BigDecimal totalExpected = BigDecimal.ZERO;
    private BigDecimal totalCollected = BigDecimal.ZERO;
    private BigDecimal totalPending = BigDecimal.ZERO;
    private int paidStudentsCount;
    private int partialStudentsCount;
    private int pendingStudentsCount;
    private int overdueStudentsCount;

    public BigDecimal getTotalExpected() {
        return totalExpected;
    }

    public void setTotalExpected(BigDecimal totalExpected) {
        this.totalExpected = totalExpected;
    }

    public BigDecimal getTotalCollected() {
        return totalCollected;
    }

    public void setTotalCollected(BigDecimal totalCollected) {
        this.totalCollected = totalCollected;
    }

    public BigDecimal getTotalPending() {
        return totalPending;
    }

    public void setTotalPending(BigDecimal totalPending) {
        this.totalPending = totalPending;
    }

    public int getPaidStudentsCount() {
        return paidStudentsCount;
    }

    public void setPaidStudentsCount(int paidStudentsCount) {
        this.paidStudentsCount = paidStudentsCount;
    }

    public int getPartialStudentsCount() {
        return partialStudentsCount;
    }

    public void setPartialStudentsCount(int partialStudentsCount) {
        this.partialStudentsCount = partialStudentsCount;
    }

    public int getPendingStudentsCount() {
        return pendingStudentsCount;
    }

    public void setPendingStudentsCount(int pendingStudentsCount) {
        this.pendingStudentsCount = pendingStudentsCount;
    }

    public int getOverdueStudentsCount() {
        return overdueStudentsCount;
    }

    public void setOverdueStudentsCount(int overdueStudentsCount) {
        this.overdueStudentsCount = overdueStudentsCount;
    }
}
