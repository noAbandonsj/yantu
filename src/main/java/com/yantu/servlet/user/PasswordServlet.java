package com.yantu.servlet.user;

import com.yantu.dto.LoginUserDTO;
import com.yantu.entity.User;
import com.yantu.exception.BusinessException;
import com.yantu.filter.CsrfFilter;
import com.yantu.service.UserService;
import com.yantu.service.impl.UserServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(urlPatterns = {"/user/password"})
public class PasswordServlet extends HttpServlet {

    private final UserService userService;

    public PasswordServlet() {
        this(new UserServiceImpl());
    }

    PasswordServlet(UserService userService) {
        this.userService = userService;
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        String oldPassword = request.getParameter("oldPassword");
        String newPassword = request.getParameter("newPassword");
        String confirmPassword = request.getParameter("confirmPassword");

        try {
            userService.updatePassword(loginUser.getId(), oldPassword, newPassword, confirmPassword);
            request.setAttribute("success", "密码修改成功");
        } catch (BusinessException e) {
            request.setAttribute("error", e.getMessage());
        }

        User user = userService.getUserById(loginUser.getId());
        request.setAttribute("user", user);
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/user/profile.jsp").forward(request, response);
    }
}
