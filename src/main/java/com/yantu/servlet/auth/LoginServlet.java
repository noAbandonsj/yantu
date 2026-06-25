package com.yantu.servlet.auth;

import com.yantu.dto.LoginUserDTO;
import com.yantu.exception.BusinessException;
import com.yantu.filter.CsrfFilter;
import com.yantu.service.AuthService;
import com.yantu.service.impl.AuthServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet(urlPatterns = {"/auth/login"})
public class LoginServlet extends HttpServlet {

    private final AuthService authService;

    public LoginServlet() {
        this(new AuthServiceImpl());
    }

    LoginServlet(AuthService authService) {
        this.authService = authService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.getLoginUser(request);
        if (loginUser != null) {
            response.sendRedirect(request.getContextPath() + "/dashboard");
            return;
        }
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String username = request.getParameter("username");
        String password = request.getParameter("password");

        try {
            LoginUserDTO loginUser = authService.login(username, password);

            request.changeSessionId();
            HttpSession session = request.getSession(true);
            session.setAttribute(WebUtil.LOGIN_USER, loginUser);
            CsrfFilter.ensureToken(request);

            response.sendRedirect(request.getContextPath() + "/dashboard");
        } catch (BusinessException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("username", username);
            request.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(request, response);
        }
    }
}
