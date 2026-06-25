package com.yantu.servlet.plan;

import com.yantu.dto.LoginUserDTO;
import com.yantu.dto.PageResult;
import com.yantu.entity.StudyPlan;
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

@WebServlet(urlPatterns = {"/plans"})
public class PlanListServlet extends HttpServlet {
    private final StudyPlanService studyPlanService;

    public PlanListServlet() {
        this(new StudyPlanServiceImpl());
    }

    PlanListServlet(StudyPlanService studyPlanService) {
        this.studyPlanService = studyPlanService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        int page = WebUtil.parsePage(request);
        int size = WebUtil.parseSize(request);
        String status = request.getParameter("status");
        String subject = request.getParameter("subject");

        PageResult<StudyPlan> pageResult =
                studyPlanService.listPlans(loginUser.getId(), page, size, status, subject);
        request.setAttribute("pageResult", pageResult);
        request.setAttribute("status", status);
        request.setAttribute("subject", subject);
        request.setAttribute("success", request.getParameter("success"));
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/plan/list.jsp").forward(request, response);
    }
}
