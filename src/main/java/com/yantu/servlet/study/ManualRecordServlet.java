package com.yantu.servlet.study;

import com.yantu.dto.LoginUserDTO;
import com.yantu.exception.ValidationException;
import com.yantu.service.StudyRecordService;
import com.yantu.service.impl.CheckinServiceImpl;
import com.yantu.service.impl.StudyPlanServiceImpl;
import com.yantu.service.impl.StudyRecordServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;

@WebServlet(urlPatterns = {"/study-record/manual"})
public class ManualRecordServlet extends HttpServlet {
    private final StudyRecordService studyRecordService;
    private final CheckinPageServlet checkinPageServlet;

    public ManualRecordServlet() {
        this(new StudyRecordServiceImpl(),
                new CheckinPageServlet(new CheckinServiceImpl(), new StudyRecordServiceImpl(), new StudyPlanServiceImpl()));
    }

    ManualRecordServlet(StudyRecordService studyRecordService, CheckinPageServlet checkinPageServlet) {
        this.studyRecordService = studyRecordService;
        this.checkinPageServlet = checkinPageServlet;
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        try {
            Long planId = StudyRequestUtil.parseOptionalLong(request, "planId", "学习计划");
            LocalDate studyDate = StudyRequestUtil.parseRequiredDate(request, "studyDate", "学习日期");
            int durationMinutes = StudyRequestUtil.parseRequiredInt(request, "durationMinutes", "手工学习分钟");
            studyRecordService.createManualRecord(
                    loginUser.getId(),
                    planId,
                    request.getParameter("subject"),
                    studyDate,
                    durationMinutes,
                    request.getParameter("note"));
            response.sendRedirect(request.getContextPath() + "/checkin?success=record");
        } catch (ValidationException e) {
            request.setAttribute("error", e.getMessage());
            checkinPageServlet.preparePage(request);
            request.getRequestDispatcher("/WEB-INF/views/study/checkin.jsp").forward(request, response);
        }
    }
}
