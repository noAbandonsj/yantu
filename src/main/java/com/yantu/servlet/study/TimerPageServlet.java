package com.yantu.servlet.study;

import com.yantu.dto.LoginUserDTO;
import com.yantu.filter.CsrfFilter;
import com.yantu.service.StudyPlanService;
import com.yantu.service.impl.StudyPlanServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(urlPatterns = {"/study/timer"})
public class TimerPageServlet extends HttpServlet {
    private final StudyPlanService studyPlanService;

    public TimerPageServlet() {
        this(new StudyPlanServiceImpl());
    }

    TimerPageServlet(StudyPlanService studyPlanService) {
        this.studyPlanService = studyPlanService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        request.setAttribute("activePlans", studyPlanService.listActivePlans(loginUser.getId()));
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/study/timer.jsp").forward(request, response);
    }
}
