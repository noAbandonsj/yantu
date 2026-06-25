package com.yantu.filter;

import com.yantu.dto.ApiResponse;
import com.yantu.util.WebUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public class AuthenticationFilter implements Filter {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        String path = WebUtil.getRequestPath(httpRequest);

        if (!isProtectedPath(path) || WebUtil.getLoginUser(httpRequest) != null) {
            chain.doFilter(request, response);
            return;
        }

        if (WebUtil.isApiRequest(httpRequest)) {
            WebUtil.writeJson(httpResponse, HttpServletResponse.SC_UNAUTHORIZED,
                    ApiResponse.fail("UNAUTHORIZED", "请先登录"));
            return;
        }
        httpResponse.sendRedirect(httpRequest.getContextPath() + "/auth/login");
    }

    private boolean isProtectedPath(String path) {
        return path.equals("/dashboard")
                || path.startsWith("/plans")
                || path.startsWith("/study")
                || path.startsWith("/checkin")
                || path.startsWith("/wrong-questions")
                || path.startsWith("/resources")
                || path.startsWith("/stats")
                || path.startsWith("/api/")
                || path.startsWith("/user");
    }
}
