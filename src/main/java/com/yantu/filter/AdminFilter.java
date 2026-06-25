package com.yantu.filter;

import com.yantu.dto.LoginUserDTO;
import com.yantu.exception.ForbiddenException;
import com.yantu.util.WebUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;

public class AdminFilter implements Filter {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        String path = WebUtil.getRequestPath(httpRequest);
        if (!path.startsWith("/admin/") && !path.startsWith("/api/admin/")) {
            chain.doFilter(request, response);
            return;
        }

        LoginUserDTO loginUser = WebUtil.getLoginUser(httpRequest);
        if (loginUser == null || !"ADMIN".equals(loginUser.getRole())) {
            throw new ForbiddenException("无权限访问后台");
        }
        chain.doFilter(request, response);
    }
}
