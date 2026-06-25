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

@WebServlet(urlPatterns = {"/plans/edit"})
public class PlanEditServlet extends HttpServlet {
    private final StudyPlanService studyPlanService;

    public PlanEditServlet() {
        this(new StudyPlanServiceImpl());
    }

    PlanEditServlet(StudyPlanService studyPlanService) {
        this.studyPlanService = studyPlanService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        Long id = WebUtil.parseRequiredLong(request, "id");
        StudyPlan plan = studyPlanService.getPlan(loginUser.getId(), id);
        request.setAttribute("mode", "edit");
        request.setAttribute("plan", plan);
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/plan/form.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        Long id = WebUtil.parseRequiredLong(request, "id");
        try {
            studyPlanService.updatePlan(
                    loginUser.getId(),
                    id,
                    request.getParameter("planName"),
                    request.getParameter("subject"),
                    PlanRequestUtil.parseRequiredInt(request, "targetMinutesPerDay", "每日目标分钟"),
                    PlanRequestUtil.parseRequiredDate(request, "startDate", "开始日期"),
                    PlanRequestUtil.parseRequiredDate(request, "targetDate", "目标日期"),
                    request.getParameter("remark"));
            response.sendRedirect(request.getContextPath() + "/plans?success=updated");
        } catch (ValidationException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("mode", "edit");
            request.setAttribute("plan", studyPlanService.getPlan(loginUser.getId(), id));
            CsrfFilter.ensureToken(request);
            request.getRequestDispatcher("/WEB-INF/views/plan/form.jsp").forward(request, response);
        }
    }
}
