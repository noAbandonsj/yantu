package com.yantu.servlet.wrong;

import com.yantu.dto.LoginUserDTO;
import com.yantu.dto.PageResult;
import com.yantu.entity.WrongQuestion;
import com.yantu.filter.CsrfFilter;
import com.yantu.service.WrongQuestionService;
import com.yantu.service.impl.WrongQuestionServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(urlPatterns = {"/wrong-questions"})
public class WrongListServlet extends HttpServlet {
    private final WrongQuestionService wrongQuestionService;

    public WrongListServlet() {
        this(new WrongQuestionServiceImpl());
    }

    WrongListServlet(WrongQuestionService wrongQuestionService) {
        this.wrongQuestionService = wrongQuestionService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        int page = WebUtil.parsePage(request);
        int size = WebUtil.parseSize(request);
        String subject = request.getParameter("subject");
        String masteryStatus = request.getParameter("masteryStatus");
        String keyword = request.getParameter("keyword");
        PageResult<WrongQuestion> pageResult =
                wrongQuestionService.listQuestions(loginUser.getId(), page, size, subject, masteryStatus, keyword);
        request.setAttribute("pageResult", pageResult);
        request.setAttribute("subject", subject);
        request.setAttribute("masteryStatus", masteryStatus);
        request.setAttribute("keyword", keyword);
        request.setAttribute("success", request.getParameter("success"));
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/wrong/list.jsp").forward(request, response);
    }
}
