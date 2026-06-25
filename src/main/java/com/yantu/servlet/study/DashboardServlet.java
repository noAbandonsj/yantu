package com.yantu.servlet.study;

import com.yantu.dto.LoginUserDTO;
import com.yantu.service.CheckinService;
import com.yantu.service.StudyRecordService;
import com.yantu.service.impl.CheckinServiceImpl;
import com.yantu.service.impl.StudyRecordServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(urlPatterns = {"/dashboard"})
public class DashboardServlet extends HttpServlet {
    private final StudyRecordService studyRecordService;
    private final CheckinService checkinService;

    public DashboardServlet() {
        this(new StudyRecordServiceImpl(), new CheckinServiceImpl());
    }

    DashboardServlet(StudyRecordService studyRecordService, CheckinService checkinService) {
        this.studyRecordService = studyRecordService;
        this.checkinService = checkinService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        request.setAttribute("loginUser", loginUser);
        request.setAttribute("todayMinutes", studyRecordService.getTodayMinutes(loginUser.getId()));
        request.setAttribute("weekMinutes", studyRecordService.getWeekMinutes(loginUser.getId()));
        request.setAttribute("checkinDays", checkinService.countConsecutiveDays(loginUser.getId()));
        request.getRequestDispatcher("/WEB-INF/views/study/dashboard.jsp").forward(request, response);
    }
}
