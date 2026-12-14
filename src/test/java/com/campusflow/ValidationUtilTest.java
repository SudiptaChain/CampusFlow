package com.campusflow;

import com.campusflow.exception.ValidationException;
import com.campusflow.util.ValidationUtil;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ValidationUtilTest {

    @Test
    void shouldValidateEmailsPhonesAndCodes() throws ValidationException {
        assertEquals("student@campusflow.edu", ValidationUtil.validateEmail("  Student@CampusFlow.edu "));
        assertEquals("+91-9876543210", ValidationUtil.validatePhone("+91-9876543210"));
        assertEquals("CS301", ValidationUtil.validateCode("cs301", "Course code"));

        assertThrows(ValidationException.class, () -> ValidationUtil.validateEmail("invalid-email"));
        assertThrows(ValidationException.class, () -> ValidationUtil.validatePhone("123"));
        assertThrows(ValidationException.class, () -> ValidationUtil.validateCode("a", "Course code"));
    }

    @Test
    void shouldValidateSemesterAmountsMarksAndDateRanges() {
        assertThrows(ValidationException.class, () -> ValidationUtil.validateSemester(0));
        assertThrows(ValidationException.class, () -> ValidationUtil.validateSemester(9));
        assertThrows(ValidationException.class, () -> ValidationUtil.validatePositiveAmount(BigDecimal.ZERO, "Amount"));
        assertThrows(ValidationException.class, () -> ValidationUtil.validateMarks(-1, 100));
        assertThrows(ValidationException.class, () -> ValidationUtil.validateDateRange(
                LocalDate.of(2026, 5, 10), LocalDate.of(2026, 5, 1), "Notice"));
    }
}
