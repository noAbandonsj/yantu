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

@WebServlet(urlPatterns = {"/api/study-record/running"})
public class TimerRunningServlet extends HttpServlet {
    private final StudyTimerService studyTimerService;

    public TimerRunningServlet() {
        this(new StudyTimerServiceImpl());
    }

    TimerRunningServlet(StudyTimerService studyTimerService) {
        this.studyTimerService = studyTimerService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        StudyRecord record = studyTimerService.getRunningRecord(loginUser.getId());
        if (record == null) {
            WebUtil.writeJson(response, HttpServletResponse.SC_OK, ApiResponse.ok(null));
            return;
        }
        WebUtil.writeJson(response, HttpServletResponse.SC_OK,
                ApiResponse.ok(StudyRecordResponseUtil.toTimerData(record, DateTimeUtil.now())));
    }
}
