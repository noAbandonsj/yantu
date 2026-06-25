package com.yantu.servlet.resource;

import com.yantu.dto.LoginUserDTO;
import com.yantu.service.ResourceDownload;
import com.yantu.service.ResourceService;
import com.yantu.service.impl.ResourceServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@WebServlet(urlPatterns = {"/resources/download"})
public class ResourceDownloadServlet extends HttpServlet {
    private final ResourceService resourceService = new ResourceServiceImpl();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        Long id = WebUtil.parseRequiredLong(request, "id");
        ResourceDownload download = resourceService.downloadResource(id, loginUser.getRole());
        String encodedName = URLEncoder.encode(download.getOriginalName(), StandardCharsets.UTF_8)
                .replace("+", "%20");
        byte[] content = download.getContent();
        response.setContentType(download.getContentType());
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encodedName);
        response.setContentLengthLong(content.length);
        response.getOutputStream().write(content);
    }
}
