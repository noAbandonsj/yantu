package com.yantu.servlet.resource;

import com.yantu.dto.LoginUserDTO;
import com.yantu.dto.PageResult;
import com.yantu.entity.ResourceFile;
import com.yantu.filter.CsrfFilter;
import com.yantu.service.ResourceService;
import com.yantu.service.impl.ResourceServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(urlPatterns = {"/resources/mine"})
public class ResourceMineServlet extends HttpServlet {
    private final ResourceService resourceService;

    public ResourceMineServlet() {
        this(new ResourceServiceImpl());
    }

    ResourceMineServlet(ResourceService resourceService) {
        this.resourceService = resourceService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        int page = WebUtil.parsePage(request);
        int size = WebUtil.parseSize(request);
        String status = request.getParameter("status");
        PageResult<ResourceFile> pageResult =
                resourceService.listMyResources(loginUser.getId(), page, size, status);
        request.setAttribute("pageResult", pageResult);
        request.setAttribute("status", status);
        request.setAttribute("success", request.getParameter("success"));
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/resource/mine.jsp").forward(request, response);
    }
}
