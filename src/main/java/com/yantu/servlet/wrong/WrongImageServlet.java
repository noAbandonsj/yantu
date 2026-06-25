package com.yantu.servlet.wrong;

import com.yantu.config.AppConfig;
import com.yantu.dto.LoginUserDTO;
import com.yantu.entity.WrongQuestion;
import com.yantu.exception.NotFoundException;
import com.yantu.service.WrongQuestionImageStorage;
import com.yantu.service.WrongQuestionService;
import com.yantu.service.impl.LocalWrongQuestionImageStorage;
import com.yantu.service.impl.WrongQuestionServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(urlPatterns = {"/wrong-questions/image"})
public class WrongImageServlet extends HttpServlet {
    private final WrongQuestionService wrongQuestionService;
    private final WrongQuestionImageStorage imageStorage;

    public WrongImageServlet() {
        this(new WrongQuestionServiceImpl(), new LocalWrongQuestionImageStorage(AppConfig.load()));
    }

    WrongImageServlet(WrongQuestionService wrongQuestionService, WrongQuestionImageStorage imageStorage) {
        this.wrongQuestionService = wrongQuestionService;
        this.imageStorage = imageStorage;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        Long id = WebUtil.parseRequiredLong(request, "id");
        WrongQuestion question = wrongQuestionService.getQuestion(loginUser.getId(), id);
        if (question.getImagePath() == null || question.getImagePath().isBlank()) {
            throw new NotFoundException("错题图片不存在");
        }
        byte[] bytes = imageStorage.read(question.getImagePath());
        response.setContentType(imageStorage.contentType(question.getImagePath()));
        response.setContentLength(bytes.length);
        response.getOutputStream().write(bytes);
    }
}
