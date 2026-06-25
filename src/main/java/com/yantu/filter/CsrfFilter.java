package com.yantu.filter;

import com.yantu.exception.ForbiddenException;
import com.yantu.util.WebUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;

public class CsrfFilter implements Filter {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String CSRF_HEADER = "X-CSRF-Token";
    private static final String CSRF_PARAMETER = "_csrf";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;

        if (!isStateChangingMethod(httpRequest.getMethod())) {
            ensureToken(httpRequest);
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = httpRequest.getSession(false);
        String expected = session == null ? null : (String) session.getAttribute(WebUtil.CSRF_TOKEN);
        String formToken = httpRequest.getParameter(CSRF_PARAMETER);
        String headerToken = httpRequest.getHeader(CSRF_HEADER);
        if (!isTokenValid(expected, formToken, headerToken)) {
            throw new ForbiddenException("CSRF Token 无效");
        }
        chain.doFilter(request, response);
    }

    static boolean isStateChangingMethod(String method) {
        if (method == null) {
            return false;
        }
        String normalized = method.toUpperCase(Locale.ROOT);
        return normalized.equals("POST")
                || normalized.equals("PUT")
                || normalized.equals("PATCH")
                || normalized.equals("DELETE");
    }

    static boolean isTokenValid(String expected, String formToken, String headerToken) {
        if (expected == null || expected.isBlank()) {
            return false;
        }
        return expected.equals(formToken) || expected.equals(headerToken);
    }

    public static String ensureToken(HttpServletRequest request) {
        HttpSession session = request.getSession(true);
        Object existing = session.getAttribute(WebUtil.CSRF_TOKEN);
        if (existing instanceof String token && !token.isBlank()) {
            return token;
        }
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(WebUtil.CSRF_TOKEN, token);
        return token;
    }
}
