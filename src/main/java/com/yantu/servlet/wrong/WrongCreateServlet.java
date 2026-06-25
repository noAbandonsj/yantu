package com.yantu.servlet.wrong;

import com.yantu.dto.LoginUserDTO;
import com.yantu.dto.UploadedFile;
import com.yantu.entity.WrongQuestion;
import com.yantu.exception.ValidationException;
import com.yantu.filter.CsrfFilter;
import com.yantu.service.WrongQuestionService;
import com.yantu.service.impl.WrongQuestionServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@MultipartConfig(maxFileSize = 10 * 1024 * 1024, maxRequestSize = 12 * 1024 * 1024)
@WebServlet(urlPatterns = {"/wrong-questions/create"})
public class WrongCreateServlet extends HttpServlet {
    private final WrongQuestionService wrongQuestionService;

    public WrongCreateServlet() {
        this(new WrongQuestionServiceImpl());
    }

    WrongCreateServlet(WrongQuestionService wrongQuestionService) {
        this.wrongQuestionService = wrongQuestionService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("mode", "create");
        request.setAttribute("question", new WrongQuestion());
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/wrong/form.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        try {
            UploadedFile image = WrongRequestUtil.uploadedFile(request, "image");
            wrongQuestionService.createQuestion(
                    loginUser.getId(),
                    request.getParameter("subject"),
                    request.getParameter("questionText"),
                    request.getParameter("answerText"),
                    request.getParameter("analysisText"),
                    request.getParameter("difficulty"),
                    image);
            response.sendRedirect(request.getContextPath() + "/wrong-questions?success=created");
        } catch (ValidationException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("mode", "create");
            request.setAttribute("question", questionFromRequest(request, null, null));
            CsrfFilter.ensureToken(request);
            request.getRequestDispatcher("/WEB-INF/views/wrong/form.jsp").forward(request, response);
        }
    }

    static WrongQuestion questionFromRequest(HttpServletRequest request, Long id, String imagePath) {
        WrongQuestion question = new WrongQuestion();
        question.setId(id);
        question.setSubject(request.getParameter("subject"));
        question.setQuestionText(request.getParameter("questionText"));
        question.setAnswerText(request.getParameter("answerText"));
        question.setAnalysisText(request.getParameter("analysisText"));
        question.setDifficulty(request.getParameter("difficulty"));
        question.setImagePath(imagePath);
        return question;
    }
}
