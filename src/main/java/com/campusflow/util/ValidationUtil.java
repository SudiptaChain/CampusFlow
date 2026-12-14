package com.campusflow.util;

import com.campusflow.exception.ValidationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.regex.Pattern;

/**
 * Centralized input validation helpers used across services and UI controllers.
 */
public final class ValidationUtil {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^[+]?[0-9\\-\\s]{7,18}$");
    private static final Pattern CODE_PATTERN =
            Pattern.compile("^[A-Za-z0-9_-]{3,30}$");

    private ValidationUtil() {
    }

    public static String requireNonEmpty(String value, String fieldName) throws ValidationException {
        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException(fieldName + " is required.");
        }
        return value.trim();
    }

    public static String validateEmail(String email) throws ValidationException {
        String trimmed = requireNonEmpty(email, "Email");
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException("Invalid email format: " + trimmed);
        }
        return trimmed.toLowerCase();
    }

    public static String validatePhone(String phone) throws ValidationException {
        String trimmed = requireNonEmpty(phone, "Phone number");
        if (!PHONE_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException("Phone number must contain 7-18 digits (optionally starting with +).");
        }
        return trimmed;
    }

    public static String validateCode(String code, String fieldName) throws ValidationException {
        String trimmed = requireNonEmpty(code, fieldName);
        if (!CODE_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException(fieldName + " must be 3-30 alphanumeric characters, '-' or '_'.");
        }
        return trimmed.toUpperCase();
    }

    public static void validateSemester(int semester) throws ValidationException {
        if (semester < 1 || semester > 8) {
            throw new ValidationException("Semester must be between 1 and 8.");
        }
    }

    public static void validatePositiveAmount(BigDecimal amount, String fieldName) throws ValidationException {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException(fieldName + " must be greater than zero.");
        }
    }

    public static void validateNonNegativeAmount(BigDecimal amount, String fieldName) throws ValidationException {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException(fieldName + " cannot be negative.");
        }
    }

    public static void validateMarks(double marksObtained, double maxMarks) throws ValidationException {
        if (maxMarks <= 0) {
            throw new ValidationException("Maximum marks must be greater than zero.");
        }
        if (marksObtained < 0 || marksObtained > maxMarks) {
            throw new ValidationException(
                    String.format("Marks obtained (%.2f) must be between 0 and %.2f.", marksObtained, maxMarks));
        }
    }

    public static void validateDateRange(LocalDate startDate, LocalDate endDate, String label) throws ValidationException {
        if (startDate == null || endDate == null) {
            throw new ValidationException(label + " start and end dates are required.");
        }
        if (endDate.isBefore(startDate)) {
            throw new ValidationException(label + " end date cannot be before start date.");
        }
    }

    public static void validatePasswordStrength(String password) throws ValidationException {
        if (password == null || password.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters long.");
        }
    }
}
