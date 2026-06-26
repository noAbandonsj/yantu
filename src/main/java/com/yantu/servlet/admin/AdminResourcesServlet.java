package com.yantu.servlet.admin;

import com.yantu.dto.LoginUserDTO;
import com.yantu.dto.PageResult;
import com.yantu.entity.ResourceFile;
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

@WebServlet(urlPatterns = {"/admin/resources"})
public class AdminResourcesServlet extends HttpServlet {
    private final AdminService adminService;

    public AdminResourcesServlet() {
        this(new AdminServiceImpl());
    }

    AdminResourcesServlet(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        int page = WebUtil.parsePage(request);
        int size = WebUtil.parseSize(request);
        String status = request.getParameter("status");
        PageResult<ResourceFile> pageResult = adminService.listResources(page, size, status);
        request.setAttribute("loginUser", loginUser);
        request.setAttribute("pageResult", pageResult);
        request.setAttribute("status", status);
        request.setAttribute("success", request.getParameter("success"));
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/admin/resources.jsp").forward(request, response);
    }
}
