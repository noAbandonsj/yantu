package com.yantu.servlet.study;

import com.yantu.dto.ApiResponse;
import com.yantu.dto.LoginUserDTO;
import com.yantu.service.StudyTimerService;
import com.yantu.service.impl.StudyTimerServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(urlPatterns = {"/api/study-record/cancel"})
public class TimerCancelServlet extends HttpServlet {
    private final StudyTimerService studyTimerService;

    public TimerCancelServlet() {
        this(new StudyTimerServiceImpl());
    }

    TimerCancelServlet(StudyTimerService studyTimerService) {
        this.studyTimerService = studyTimerService;
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        studyTimerService.cancelPomodoro(loginUser.getId());
        WebUtil.writeJson(response, HttpServletResponse.SC_OK, ApiResponse.ok("番茄钟已取消", null));
    }
}
