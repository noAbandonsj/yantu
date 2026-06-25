package com.yantu.servlet.study;

import com.yantu.dto.LoginUserDTO;
import com.yantu.filter.CsrfFilter;
import com.yantu.service.CheckinService;
import com.yantu.service.StudyPlanService;
import com.yantu.service.StudyRecordService;
import com.yantu.service.impl.CheckinServiceImpl;
import com.yantu.service.impl.StudyPlanServiceImpl;
import com.yantu.service.impl.StudyRecordServiceImpl;
import com.yantu.util.DateTimeUtil;
import com.yantu.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(urlPatterns = {"/checkin"})
public class CheckinPageServlet extends HttpServlet {
    private final CheckinService checkinService;
    private final StudyRecordService studyRecordService;
    private final StudyPlanService studyPlanService;

    public CheckinPageServlet() {
        this(new CheckinServiceImpl(), new StudyRecordServiceImpl(), new StudyPlanServiceImpl());
    }

    CheckinPageServlet(
            CheckinService checkinService, StudyRecordService studyRecordService, StudyPlanService studyPlanService) {
        this.checkinService = checkinService;
        this.studyRecordService = studyRecordService;
        this.studyPlanService = studyPlanService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        preparePage(request);
        request.getRequestDispatcher("/WEB-INF/views/study/checkin.jsp").forward(request, response);
    }

    void preparePage(HttpServletRequest request) {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        request.setAttribute("today", DateTimeUtil.today());
        request.setAttribute("checkinDays", checkinService.countConsecutiveDays(loginUser.getId()));
        request.setAttribute("recentCheckinDates", checkinService.findRecentCheckinDates(loginUser.getId(), 14));
        request.setAttribute("recentRecords", studyRecordService.findRecentRecords(loginUser.getId(), 8));
        request.setAttribute("activePlans", studyPlanService.listActivePlans(loginUser.getId()));
        request.setAttribute("success", request.getParameter("success"));
        CsrfFilter.ensureToken(request);
    }
}
