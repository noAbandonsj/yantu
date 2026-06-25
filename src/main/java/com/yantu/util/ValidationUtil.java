package com.yantu.util;

import com.yantu.exception.ValidationException;
import java.util.regex.Pattern;

public final class ValidationUtil {
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9_]{4,30}$");
    private static final Pattern LETTER_PATTERN = Pattern.compile(".*[A-Za-z].*");
    private static final Pattern DIGIT_PATTERN = Pattern.compile(".*\\d.*");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$");

    private ValidationUtil() {
    }

    public static void validateUsername(String username) {
        if (username == null || !USERNAME_PATTERN.matcher(username).matches()) {
            throw new ValidationException("用户名必须为 4~30 位字母、数字或下划线");
        }
    }

    public static void validatePassword(String password) {
        if (password == null
                || password.length() < 8
                || password.length() > 30
                || !LETTER_PATTERN.matcher(password).matches()
                || !DIGIT_PATTERN.matcher(password).matches()) {
            throw new ValidationException("密码必须为 8~30 位且至少包含字母和数字");
        }
    }

    public static void validateOptionalEmail(String email) {
        if (email == null || email.isBlank()) {
            return;
        }
        if (email.length() > 100 || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new ValidationException("邮箱格式不正确");
        }
    }

    public static void validateRequiredLength(String value, String fieldName, int min, int max) {
        int length = value == null ? 0 : value.trim().length();
        if (length < min || length > max) {
            throw new ValidationException(fieldName + "长度必须在 " + min + "~" + max + " 位之间");
        }
    }

    public static void validateRange(int value, String fieldName, int min, int max) {
        if (value < min || value > max) {
            throw new ValidationException(fieldName + "必须在 " + min + "~" + max + " 之间");
        }
    }

    public static void validatePlanMinutes(int minutes) {
        validateRange(minutes, "每日目标分钟", 1, 1440);
    }

    public static void validateTimerMinutes(int minutes) {
        validateRange(minutes, "番茄钟分钟", 1, 180);
    }

    public static void validateManualRecordMinutes(int minutes) {
        validateRange(minutes, "手工学习分钟", 1, 720);
    }
}
