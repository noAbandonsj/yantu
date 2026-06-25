package com.yantu.servlet.study;

import com.yantu.dto.ApiResponse;
import com.yantu.dto.LoginUserDTO;
import com.yantu.entity.Checkin;
import com.yantu.service.CheckinService;
import com.yantu.service.impl.CheckinServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet(urlPatterns = {"/api/checkin"})
public class CheckinApiServlet extends HttpServlet {
    private final CheckinService checkinService;

    public CheckinApiServlet() {
        this(new CheckinServiceImpl());
    }

    CheckinApiServlet(CheckinService checkinService) {
        this.checkinService = checkinService;
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        Checkin checkin = checkinService.checkin(loginUser.getId(), request.getParameter("note"));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", checkin.getId());
        data.put("checkinDate", checkin.getCheckinDate().toString());
        data.put("checkinTime", checkin.getCheckinTime().toString());
        WebUtil.writeJson(response, HttpServletResponse.SC_OK, ApiResponse.ok("打卡成功", data));
    }
}
