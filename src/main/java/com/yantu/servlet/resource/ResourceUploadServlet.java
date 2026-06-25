package com.yantu.servlet.resource;

import com.yantu.dto.LoginUserDTO;
import com.yantu.dto.UploadedFile;
import com.yantu.exception.ValidationException;
import com.yantu.filter.CsrfFilter;
import com.yantu.service.ResourceService;
import com.yantu.service.impl.ResourceServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@MultipartConfig(maxFileSize = 50 * 1024 * 1024, maxRequestSize = 55 * 1024 * 1024)
@WebServlet(urlPatterns = {"/resources/upload"})
public class ResourceUploadServlet extends HttpServlet {
    private final ResourceService resourceService;

    public ResourceUploadServlet() {
        this(new ResourceServiceImpl());
    }

    ResourceUploadServlet(ResourceService resourceService) {
        this.resourceService = resourceService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/resource/upload.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        try {
            UploadedFile file = ResourceRequestUtil.uploadedFile(request, "file");
            resourceService.uploadResource(
                    loginUser.getId(),
                    request.getParameter("title"),
                    request.getParameter("description"),
                    file);
            response.sendRedirect(request.getContextPath() + "/resources/mine?success=uploaded");
        } catch (ValidationException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("title", request.getParameter("title"));
            request.setAttribute("description", request.getParameter("description"));
            CsrfFilter.ensureToken(request);
            request.getRequestDispatcher("/WEB-INF/views/resource/upload.jsp").forward(request, response);
        }
    }
}
