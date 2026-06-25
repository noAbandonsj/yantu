package com.yantu.servlet.plan;

import com.yantu.dto.LoginUserDTO;
import com.yantu.service.StudyPlanService;
import com.yantu.service.impl.StudyPlanServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(urlPatterns = {"/plans/delete"})
public class PlanDeleteServlet extends HttpServlet {
    private final StudyPlanService studyPlanService = new StudyPlanServiceImpl();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        Long id = WebUtil.parseRequiredLong(request, "id");
        studyPlanService.deletePlan(loginUser.getId(), id);
        response.sendRedirect(request.getContextPath() + "/plans?success=deleted");
    }
}
