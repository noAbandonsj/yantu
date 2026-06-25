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
@WebServlet(urlPatterns = {"/wrong-questions/edit"})
public class WrongEditServlet extends HttpServlet {
    private final WrongQuestionService wrongQuestionService;

    public WrongEditServlet() {
        this(new WrongQuestionServiceImpl());
    }

    WrongEditServlet(WrongQuestionService wrongQuestionService) {
        this.wrongQuestionService = wrongQuestionService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        Long id = WebUtil.parseRequiredLong(request, "id");
        request.setAttribute("mode", "edit");
        request.setAttribute("question", wrongQuestionService.getQuestion(loginUser.getId(), id));
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/wrong/form.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        Long id = WebUtil.parseRequiredLong(request, "id");
        WrongQuestion oldQuestion = wrongQuestionService.getQuestion(loginUser.getId(), id);
        try {
            UploadedFile image = WrongRequestUtil.uploadedFile(request, "image");
            boolean removeImage = WrongRequestUtil.checkbox(request, "removeImage");
            wrongQuestionService.updateQuestion(
                    loginUser.getId(),
                    id,
                    request.getParameter("subject"),
                    request.getParameter("questionText"),
                    request.getParameter("answerText"),
                    request.getParameter("analysisText"),
                    request.getParameter("difficulty"),
                    image,
                    removeImage);
            response.sendRedirect(request.getContextPath() + "/wrong-questions?success=updated");
        } catch (ValidationException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("mode", "edit");
            request.setAttribute("question", WrongCreateServlet.questionFromRequest(request, id, oldQuestion.getImagePath()));
            CsrfFilter.ensureToken(request);
            request.getRequestDispatcher("/WEB-INF/views/wrong/form.jsp").forward(request, response);
        }
    }
}
