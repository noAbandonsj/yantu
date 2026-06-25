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

@WebServlet(urlPatterns = {"/api/study-record/complete"})
public class TimerCompleteServlet extends HttpServlet {
    private final StudyTimerService studyTimerService;

    public TimerCompleteServlet() {
        this(new StudyTimerServiceImpl());
    }

    TimerCompleteServlet(StudyTimerService studyTimerService) {
        this.studyTimerService = studyTimerService;
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        StudyRecord record = studyTimerService.completePomodoro(loginUser.getId());
        WebUtil.writeJson(response, HttpServletResponse.SC_OK,
                ApiResponse.ok("番茄钟已完成", StudyRecordResponseUtil.toTimerData(record, DateTimeUtil.now())));
    }
}
