package com.yantu.util;

import com.yantu.dto.ApiResponse;
import com.yantu.dto.LoginUserDTO;
import com.yantu.exception.BusinessException;
import com.yantu.exception.ValidationException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class WebUtil {
    public static final String LOGIN_USER = "LOGIN_USER";
    public static final String CSRF_TOKEN = "CSRF_TOKEN";

    private WebUtil() {
    }

    public static String getRequestPath(HttpServletRequest request) {
        String contextPath = request.getContextPath();
        String uri = request.getRequestURI();
        if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
            return uri.substring(contextPath.length());
        }
        return uri;
    }

    public static boolean isApiRequest(HttpServletRequest request) {
        return getRequestPath(request).startsWith("/api/");
    }

    public static LoginUserDTO getLoginUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object value = session.getAttribute(LOGIN_USER);
        return value instanceof LoginUserDTO loginUser ? loginUser : null;
    }

    public static LoginUserDTO requireLoginUser(HttpServletRequest request) {
        LoginUserDTO loginUser = getLoginUser(request);
        if (loginUser == null) {
            throw new BusinessException("UNAUTHORIZED", "请先登录", 401);
        }
        return loginUser;
    }

    public static long parseRequiredLong(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        if (value == null || value.isBlank()) {
            throw new ValidationException(name + "不能为空");
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException(name + "格式不正确");
        }
    }

    public static int parsePage(HttpServletRequest request) {
        return parseIntWithDefault(request, "page", 1, 1, Integer.MAX_VALUE);
    }

    public static int parseSize(HttpServletRequest request) {
        return parseIntWithDefault(request, "size", 10, 1, 50);
    }

    public static int parseIntWithDefault(
            HttpServletRequest request, String name, int defaultValue, int min, int max) {
        String value = request.getParameter(name);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            ValidationUtil.validateRange(parsed, name, min, max);
            return parsed;
        } catch (NumberFormatException e) {
            throw new ValidationException(name + "格式不正确");
        }
    }

    public static void writeJson(HttpServletResponse response, int status, ApiResponse<?> body)
            throws IOException {
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.setStatus(status);
        response.getWriter().write(JsonUtil.toJson(body));
    }
}
