package com.yantu.servlet.resource;

import com.yantu.dto.LoginUserDTO;
import com.yantu.service.ResourceService;
import com.yantu.service.impl.ResourceServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(urlPatterns = {"/resources/delete"})
public class ResourceDeleteServlet extends HttpServlet {
    private final ResourceService resourceService = new ResourceServiceImpl();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        Long id = WebUtil.parseRequiredLong(request, "id");
        resourceService.deleteOwnResource(loginUser.getId(), id);
        response.sendRedirect(request.getContextPath() + "/resources/mine?success=deleted");
    }
}
