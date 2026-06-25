package com.yantu.servlet.study;

import com.yantu.dto.ApiResponse;
import com.yantu.dto.LoginUserDTO;
import com.yantu.entity.StudyRecord;
import com.yantu.service.StudyTimerService;
import com.yantu.service.impl.StudyTimerServiceImpl;
import com.yantu.util.DateTimeUtil;
import com.yantu.util.WebUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(urlPatterns = {"/api/study-record/start"})
public class TimerStartServlet extends HttpServlet {
    private final StudyTimerService studyTimerService;

    public TimerStartServlet() {
        this(new StudyTimerServiceImpl());
    }

    TimerStartServlet(StudyTimerService studyTimerService) {
        this.studyTimerService = studyTimerService;
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        Long planId = StudyRequestUtil.parseOptionalLong(request, "planId", "学习计划");
        int plannedMinutes = StudyRequestUtil.parseRequiredInt(request, "plannedMinutes", "番茄钟分钟");
        StudyRecord record = studyTimerService.startPomodoro(
                loginUser.getId(), planId, request.getParameter("subject"), plannedMinutes);
        WebUtil.writeJson(response, HttpServletResponse.SC_OK,
                ApiResponse.ok(StudyRecordResponseUtil.toTimerData(record, DateTimeUtil.now())));
    }
}
