package com.yantu.servlet.wrong;

import com.yantu.dto.LoginUserDTO;
import com.yantu.service.WrongQuestionService;
import com.yantu.service.impl.WrongQuestionServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(urlPatterns = {"/wrong-questions/mastery"})
public class WrongMasteryServlet extends HttpServlet {
    private final WrongQuestionService wrongQuestionService = new WrongQuestionServiceImpl();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        Long id = WebUtil.parseRequiredLong(request, "id");
        wrongQuestionService.updateMasteryStatus(loginUser.getId(), id, request.getParameter("masteryStatus"));
        response.sendRedirect(request.getContextPath() + "/wrong-questions?success=mastery");
    }
}
