package com.yantu.servlet.admin;

import com.yantu.dto.ApiResponse;
import com.yantu.dto.LoginUserDTO;
import com.yantu.service.AdminService;
import com.yantu.service.impl.AdminServiceImpl;
import com.yantu.util.JsonUtil;
import com.yantu.util.WebUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

@WebServlet(urlPatterns = {"/api/admin/resources/status"})
public class AdminResourceStatusServlet extends HttpServlet {
    private final AdminService adminService;

    public AdminResourceStatusServlet() {
        this(new AdminServiceImpl());
    }

    AdminResourceStatusServlet(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        Map<?, ?> body = JsonUtil.fromJson(request.getReader(), Map.class);
        if (body == null) {
            WebUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    ApiResponse.fail("VALIDATION_ERROR", "请求体不能为空"));
            return;
        }
        Long resourceId = parseLong(body.get("id"));
        String status = parseString(body.get("status"));
        String rejectReason = parseString(body.get("rejectReason"));
        if (resourceId == null || status == null) {
            WebUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    ApiResponse.fail("VALIDATION_ERROR", "id 和 status 不能为空"));
            return;
        }
        adminService.reviewResource(loginUser.getId(), resourceId, status, rejectReason);
        WebUtil.writeJson(response, HttpServletResponse.SC_OK, ApiResponse.ok("资料状态已更新", null));
    }

    private Long parseLong(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return Long.parseLong(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String parseString(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }
}
