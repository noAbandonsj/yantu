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

@WebServlet(urlPatterns = {"/auth/register"})
public class RegisterServlet extends HttpServlet {

    private final AuthService authService = new AuthServiceImpl();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/auth/register.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String username = request.getParameter("username");
        String password = request.getParameter("password");
        String confirmPassword = request.getParameter("confirmPassword");
        String nickname = request.getParameter("nickname");
        String email = request.getParameter("email");

        if (password == null || password.isBlank()) {
            request.setAttribute("error", "请输入密码");
            request.setAttribute("username", username);
            request.setAttribute("nickname", nickname);
            request.setAttribute("email", email);
            request.getRequestDispatcher("/WEB-INF/views/auth/register.jsp").forward(request, response);
            return;
        }

        if (!password.equals(confirmPassword)) {
            request.setAttribute("error", "两次输入的密码不一致");
            request.setAttribute("username", username);
            request.setAttribute("nickname", nickname);
            request.setAttribute("email", email);
            request.getRequestDispatcher("/WEB-INF/views/auth/register.jsp").forward(request, response);
            return;
        }

        try {
            LoginUserDTO loginUser = authService.register(username, password, nickname, email);

            request.changeSessionId();
            HttpSession session = request.getSession(true);
            session.setAttribute(WebUtil.LOGIN_USER, loginUser);
            CsrfFilter.ensureToken(request);

            response.sendRedirect(request.getContextPath() + "/dashboard");
        } catch (BusinessException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("username", username);
            request.setAttribute("nickname", nickname);
            request.setAttribute("email", email);
            request.getRequestDispatcher("/WEB-INF/views/auth/register.jsp").forward(request, response);
        }
    }
}
