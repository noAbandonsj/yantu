package com.yantu.servlet.study;

import com.yantu.exception.ValidationException;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

final class StudyRequestUtil {
    private StudyRequestUtil() {
    }

    static int parseRequiredInt(HttpServletRequest request, String name, String label) {
        String value = request.getParameter(name);
        if (value == null || value.isBlank()) {
            throw new ValidationException(label + "不能为空");
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException(label + "格式不正确");
        }
    }

    static Long parseOptionalLong(HttpServletRequest request, String name, String label) {
        String value = request.getParameter(name);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException(label + "格式不正确");
        }
    }

    static LocalDate parseRequiredDate(HttpServletRequest request, String name, String label) {
        String value = request.getParameter(name);
        if (value == null || value.isBlank()) {
            throw new ValidationException(label + "不能为空");
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new ValidationException(label + "格式不正确");
        }
    }
}
