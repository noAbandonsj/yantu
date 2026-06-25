package com.yantu.servlet.plan;

import com.yantu.dto.LoginUserDTO;
import com.yantu.entity.StudyPlan;
import com.yantu.exception.ValidationException;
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
import java.time.LocalDate;

@WebServlet(urlPatterns = {"/plans/create"})
public class PlanCreateServlet extends HttpServlet {
    private final StudyPlanService studyPlanService;

    public PlanCreateServlet() {
        this(new StudyPlanServiceImpl());
    }

    PlanCreateServlet(StudyPlanService studyPlanService) {
        this.studyPlanService = studyPlanService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("mode", "create");
        request.setAttribute("plan", new StudyPlan());
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/plan/form.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        try {
            studyPlanService.createPlan(
                    loginUser.getId(),
                    request.getParameter("planName"),
                    request.getParameter("subject"),
                    PlanRequestUtil.parseRequiredInt(request, "targetMinutesPerDay", "每日目标分钟"),
                    PlanRequestUtil.parseRequiredDate(request, "startDate", "开始日期"),
                    PlanRequestUtil.parseRequiredDate(request, "targetDate", "目标日期"),
                    request.getParameter("remark"));
            response.sendRedirect(request.getContextPath() + "/plans?success=created");
        } catch (ValidationException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("mode", "create");
            request.setAttribute("plan", planFromRequest(request, null));
            CsrfFilter.ensureToken(request);
            request.getRequestDispatcher("/WEB-INF/views/plan/form.jsp").forward(request, response);
        }
    }

    private StudyPlan planFromRequest(HttpServletRequest request, Long id) {
        StudyPlan plan = new StudyPlan();
        plan.setId(id);
        plan.setPlanName(request.getParameter("planName"));
        plan.setSubject(request.getParameter("subject"));
        plan.setRemark(request.getParameter("remark"));
        return plan;
    }
}
