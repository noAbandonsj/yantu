package com.yantu.servlet.study;

import com.yantu.dto.LoginUserDTO;
import com.yantu.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(urlPatterns = {"/dashboard"})
public class DashboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        request.setAttribute("loginUser", loginUser);
        request.getRequestDispatcher("/WEB-INF/views/study/dashboard.jsp").forward(request, response);
    }
}
