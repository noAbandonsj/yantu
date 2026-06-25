package com.yantu.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.yantu.exception.ValidationException;
import org.junit.jupiter.api.Test;

class ValidationUtilTest {

    @Test
    void validatesUsername() {
        assertDoesNotThrow(() -> ValidationUtil.validateUsername("student_01"));
        assertThrows(ValidationException.class, () -> ValidationUtil.validateUsername("abc"));
        assertThrows(ValidationException.class, () -> ValidationUtil.validateUsername("bad-name"));
    }

    @Test
    void validatesPassword() {
        assertDoesNotThrow(() -> ValidationUtil.validatePassword("abc12345"));
        assertThrows(ValidationException.class, () -> ValidationUtil.validatePassword("abcdefgh"));
        assertThrows(ValidationException.class, () -> ValidationUtil.validatePassword("12345678"));
    }

    @Test
    void validatesOptionalEmail() {
        assertDoesNotThrow(() -> ValidationUtil.validateOptionalEmail(""));
        assertDoesNotThrow(() -> ValidationUtil.validateOptionalEmail("student@example.com"));
        assertThrows(ValidationException.class, () -> ValidationUtil.validateOptionalEmail("not-email"));
    }

    @Test
    void validatesMinuteRanges() {
        assertDoesNotThrow(() -> ValidationUtil.validatePlanMinutes(240));
        assertDoesNotThrow(() -> ValidationUtil.validateTimerMinutes(25));
        assertDoesNotThrow(() -> ValidationUtil.validateManualRecordMinutes(120));

        assertThrows(ValidationException.class, () -> ValidationUtil.validatePlanMinutes(0));
        assertThrows(ValidationException.class, () -> ValidationUtil.validatePlanMinutes(1441));
        assertThrows(ValidationException.class, () -> ValidationUtil.validateTimerMinutes(181));
        assertThrows(ValidationException.class, () -> ValidationUtil.validateManualRecordMinutes(721));
    }

    @Test
    void validatesRequiredLength() {
        assertDoesNotThrow(() -> ValidationUtil.validateRequiredLength("数学计划", "计划名称", 1, 100));
        assertThrows(ValidationException.class, () -> ValidationUtil.validateRequiredLength("", "计划名称", 1, 100));
        assertThrows(ValidationException.class, () -> ValidationUtil.validateRequiredLength("abcdef", "昵称", 1, 5));
    }
}
