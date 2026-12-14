package com.campusflow.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Generates readable, unique business identifiers for students, faculty, receipts, and transactions.
 */
public final class IdGenerator {
    private static final DateTimeFormatter COMPACT_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private IdGenerator() {
    }

    public static String generateStudentCode(int admissionYear, String departmentCode, int sequenceNumber) {
        String dept = (departmentCode == null || departmentCode.isBlank()) ? "GEN" : departmentCode.trim().toUpperCase();
        return String.format("CF-%d-%s-%03d", admissionYear, dept, Math.max(1, sequenceNumber));
    }

    public static String generateFacultyCode(int joiningYear, String departmentCode, int sequenceNumber) {
        String dept = (departmentCode == null || departmentCode.isBlank()) ? "GEN" : departmentCode.trim().toUpperCase();
        return String.format("FAC-%d-%s-%03d", joiningYear, dept, Math.max(1, sequenceNumber));
    }

    public static String generateReceiptNumber() {
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "RCP-" + LocalDate.now().format(COMPACT_DATE) + "-" + suffix;
    }

    public static String generateTransactionRef() {
        String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return "TXN-" + LocalDate.now().format(COMPACT_DATE) + "-" + suffix;
    }
}
