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

@WebServlet(urlPatterns = {"/user/profile"})
public class ProfileServlet extends HttpServlet {

    private final UserService userService = new UserServiceImpl();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        User user = userService.getUserById(loginUser.getId());
        request.setAttribute("user", user);
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/user/profile.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        String nickname = request.getParameter("nickname");
        String email = request.getParameter("email");

        try {
            userService.updateProfile(loginUser.getId(), nickname, email);

            loginUser.setNickname(nickname.trim());
            request.getSession().setAttribute(WebUtil.LOGIN_USER, loginUser);

            request.setAttribute("success", "个人资料更新成功");
        } catch (BusinessException e) {
            request.setAttribute("error", e.getMessage());
        }

        User user = userService.getUserById(loginUser.getId());
        request.setAttribute("user", user);
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/user/profile.jsp").forward(request, response);
    }
}
