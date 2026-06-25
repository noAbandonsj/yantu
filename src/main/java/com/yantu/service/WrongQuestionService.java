package com.yantu.service;

import com.yantu.dto.PageResult;
import com.yantu.dto.UploadedFile;
import com.yantu.entity.WrongQuestion;

public interface WrongQuestionService {
    PageResult<WrongQuestion> listQuestions(
            Long userId, int page, int size, String subject, String masteryStatus, String keyword);

    WrongQuestion getQuestion(Long userId, Long id);

    long createQuestion(
            Long userId,
            String subject,
            String questionText,
            String answerText,
            String analysisText,
            String difficulty,
            UploadedFile image);

    void updateQuestion(
            Long userId,
            Long id,
            String subject,
            String questionText,
            String answerText,
            String analysisText,
            String difficulty,
            UploadedFile image,
            boolean removeImage);

    void deleteQuestion(Long userId, Long id);

    void updateMasteryStatus(Long userId, Long id, String masteryStatus);
}
