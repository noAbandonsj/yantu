package com.yantu.servlet.admin;

import com.yantu.dto.LoginUserDTO;
import com.yantu.dto.PageResult;
import com.yantu.entity.User;
import com.yantu.filter.CsrfFilter;
import com.yantu.service.AdminService;
import com.yantu.service.impl.AdminServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(urlPatterns = {"/admin/users"})
public class AdminUsersServlet extends HttpServlet {
    private final AdminService adminService;

    public AdminUsersServlet() {
        this(new AdminServiceImpl());
    }

    AdminUsersServlet(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        int page = WebUtil.parsePage(request);
        int size = WebUtil.parseSize(request);
        String keyword = request.getParameter("keyword");
        String status = request.getParameter("status");
        PageResult<User> pageResult = adminService.listUsers(page, size, keyword, status);
        request.setAttribute("loginUser", loginUser);
        request.setAttribute("pageResult", pageResult);
        request.setAttribute("keyword", keyword);
        request.setAttribute("status", status);
        request.setAttribute("success", request.getParameter("success"));
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/admin/users.jsp").forward(request, response);
    }
}
