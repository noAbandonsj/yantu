package com.yantu.service.impl;

import com.yantu.config.AppConfig;
import com.yantu.dao.WrongQuestionDao;
import com.yantu.dao.impl.WrongQuestionDaoImpl;
import com.yantu.dto.PageResult;
import com.yantu.dto.UploadedFile;
import com.yantu.entity.WrongQuestion;
import com.yantu.exception.NotFoundException;
import com.yantu.exception.ValidationException;
import com.yantu.service.WrongQuestionImageStorage;
import com.yantu.service.WrongQuestionService;
import com.yantu.util.FileUtil;
import com.yantu.util.ValidationUtil;
import java.util.Set;

public class WrongQuestionServiceImpl implements WrongQuestionService {
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> ALLOWED_DIFFICULTIES = Set.of("EASY", "MEDIUM", "HARD");
    private static final Set<String> ALLOWED_MASTERY_STATUSES = Set.of("UNREVIEWED", "REVIEWING", "MASTERED");

    private final WrongQuestionDao wrongQuestionDao;
    private final WrongQuestionImageStorage imageStorage;
    private final long maxImageBytes;

    public WrongQuestionServiceImpl() {
        this(AppConfig.load());
    }

    public WrongQuestionServiceImpl(AppConfig appConfig) {
        this(new WrongQuestionDaoImpl(),
                new LocalWrongQuestionImageStorage(appConfig),
                appConfig.getLong("upload.image.maxBytes", 5 * 1024 * 1024L));
    }

    public WrongQuestionServiceImpl(
            WrongQuestionDao wrongQuestionDao, WrongQuestionImageStorage imageStorage, long maxImageBytes) {
        this.wrongQuestionDao = wrongQuestionDao;
        this.imageStorage = imageStorage;
        this.maxImageBytes = maxImageBytes;
    }

    @Override
    public PageResult<WrongQuestion> listQuestions(
            Long userId, int page, int size, String subject, String masteryStatus, String keyword) {
        validateOptionalMasteryStatus(masteryStatus);
        return wrongQuestionDao.findPage(userId, page, size, subject, masteryStatus, keyword);
    }

    @Override
    public WrongQuestion getQuestion(Long userId, Long id) {
        WrongQuestion question = wrongQuestionDao.findByIdAndUserId(id, userId);
        if (question == null) {
            throw new NotFoundException("错题不存在");
        }
        return question;
    }

    @Override
    public long createQuestion(
            Long userId,
            String subject,
            String questionText,
            String answerText,
            String analysisText,
            String difficulty,
            UploadedFile image) {
        validateImage(image);
        validateQuestionBody(questionText, hasImage(image));
        String imagePath = null;
        try {
            if (hasImage(image)) {
                imagePath = imageStorage.save(image);
            }
            WrongQuestion question = buildQuestion(
                    userId, null, subject, questionText, answerText, analysisText, imagePath, difficulty, "UNREVIEWED");
            return wrongQuestionDao.insert(question);
        } catch (RuntimeException e) {
            imageStorage.delete(imagePath);
            throw e;
        }
    }

    @Override
    public void updateQuestion(
            Long userId,
            Long id,
            String subject,
            String questionText,
            String answerText,
            String analysisText,
            String difficulty,
            UploadedFile image,
            boolean removeImage) {
        WrongQuestion oldQuestion = getQuestion(userId, id);
        validateImage(image);
        String newImagePath = null;
        try {
            newImagePath = hasImage(image) ? imageStorage.save(image) : null;
            String finalImagePath = newImagePath != null ? newImagePath : (removeImage ? null : oldQuestion.getImagePath());
            validateQuestionBody(questionText, finalImagePath != null && !finalImagePath.isBlank());
            WrongQuestion question = buildQuestion(
                    userId,
                    id,
                    subject,
                    questionText,
                    answerText,
                    analysisText,
                    finalImagePath,
                    difficulty,
                    oldQuestion.getMasteryStatus());
            if (!wrongQuestionDao.update(question)) {
                throw new NotFoundException("错题不存在");
            }
            if ((newImagePath != null || removeImage) && oldQuestion.getImagePath() != null) {
                imageStorage.delete(oldQuestion.getImagePath());
            }
        } catch (RuntimeException e) {
            imageStorage.delete(newImagePath);
            throw e;
        }
    }

    @Override
    public void deleteQuestion(Long userId, Long id) {
        WrongQuestion oldQuestion = getQuestion(userId, id);
        if (!wrongQuestionDao.deleteByIdAndUserId(id, userId)) {
            throw new NotFoundException("错题不存在");
        }
        imageStorage.delete(oldQuestion.getImagePath());
    }

    @Override
    public void updateMasteryStatus(Long userId, Long id, String masteryStatus) {
        String normalized = normalizeMasteryStatus(masteryStatus);
        if (!wrongQuestionDao.updateMasteryStatus(id, userId, normalized)) {
            throw new NotFoundException("错题不存在");
        }
    }

    private WrongQuestion buildQuestion(
            Long userId,
            Long id,
            String subject,
            String questionText,
            String answerText,
            String analysisText,
            String imagePath,
            String difficulty,
            String masteryStatus) {
        ValidationUtil.validateRequiredLength(subject, "科目", 1, 30);
        WrongQuestion question = new WrongQuestion();
        question.setId(id);
        question.setUserId(userId);
        question.setSubject(subject.trim());
        question.setQuestionText(blankToNull(questionText));
        question.setAnswerText(blankToNull(answerText));
        question.setAnalysisText(blankToNull(analysisText));
        question.setImagePath(imagePath);
        question.setDifficulty(normalizeDifficulty(difficulty));
        question.setMasteryStatus(normalizeMasteryStatus(masteryStatus));
        return question;
    }

    private void validateQuestionBody(String questionText, boolean hasImage) {
        if ((questionText == null || questionText.isBlank()) && !hasImage) {
            throw new ValidationException("题干和图片不能同时为空");
        }
    }

    private void validateImage(UploadedFile image) {
        if (!hasImage(image)) {
            return;
        }
        if (!FileUtil.hasAllowedExtension(image.getOriginalName(), ALLOWED_EXTENSIONS)) {
            throw new ValidationException("图片格式只支持 jpg、jpeg、png、webp");
        }
        if (image.getSize() > maxImageBytes) {
            throw new ValidationException("图片大小超过限制");
        }
    }

    private boolean hasImage(UploadedFile image) {
        return image != null && !image.isEmpty();
    }

    private String normalizeDifficulty(String difficulty) {
        String normalized = difficulty == null || difficulty.isBlank() ? "MEDIUM" : difficulty.trim();
        if (!ALLOWED_DIFFICULTIES.contains(normalized)) {
            throw new ValidationException("难度不正确");
        }
        return normalized;
    }

    private String normalizeMasteryStatus(String masteryStatus) {
        String normalized = masteryStatus == null || masteryStatus.isBlank() ? "UNREVIEWED" : masteryStatus.trim();
        if (!ALLOWED_MASTERY_STATUSES.contains(normalized)) {
            throw new ValidationException("掌握状态不正确");
        }
        return normalized;
    }

    private void validateOptionalMasteryStatus(String masteryStatus) {
        if (masteryStatus != null && !masteryStatus.isBlank()) {
            normalizeMasteryStatus(masteryStatus);
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
