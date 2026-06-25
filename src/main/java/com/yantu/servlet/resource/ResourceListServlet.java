package com.yantu.servlet.resource;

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

@WebServlet(urlPatterns = {"/resources"})
public class ResourceListServlet extends HttpServlet {
    private final ResourceService resourceService;

    public ResourceListServlet() {
        this(new ResourceServiceImpl());
    }

    ResourceListServlet(ResourceService resourceService) {
        this.resourceService = resourceService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int page = WebUtil.parsePage(request);
        int size = WebUtil.parseSize(request);
        String keyword = request.getParameter("keyword");
        String fileType = request.getParameter("fileType");
        PageResult<ResourceFile> pageResult =
                resourceService.listApprovedResources(page, size, keyword, fileType);
        request.setAttribute("pageResult", pageResult);
        request.setAttribute("keyword", keyword);
        request.setAttribute("fileType", fileType);
        request.setAttribute("success", request.getParameter("success"));
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/resource/list.jsp").forward(request, response);
    }
}
