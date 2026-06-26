package com.yantu.wrong.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yantu.common.api.PageResponse;
import com.yantu.common.exception.BusinessException;
import com.yantu.wrong.dto.MasteryRequest;
import com.yantu.wrong.dto.WrongQuestionRequest;
import com.yantu.wrong.entity.WrongQuestion;
import com.yantu.wrong.mapper.WrongQuestionMapper;
import com.yantu.wrong.vo.WrongQuestionResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.Set;
import java.util.UUID;

@Service
public class WrongQuestionService {
    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");

    private final WrongQuestionMapper wrongQuestionMapper;
    private final Path uploadRoot;

    public WrongQuestionService(WrongQuestionMapper wrongQuestionMapper,
                                @Value("${yantu.upload.root}") String uploadRoot) {
        this.wrongQuestionMapper = wrongQuestionMapper;
        this.uploadRoot = Path.of(uploadRoot);
    }

    public PageResponse<WrongQuestionResponse> list(Long userId, int page, int size, String subject, String masteryStatus, String keyword) {
        LambdaQueryWrapper<WrongQuestion> wrapper = new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getUserId, userId)
                .eq(StringUtils.hasText(subject), WrongQuestion::getSubject, subject)
                .eq(StringUtils.hasText(masteryStatus), WrongQuestion::getMasteryStatus, masteryStatus)
                .and(StringUtils.hasText(keyword), w -> w.like(WrongQuestion::getTitle, keyword)
                        .or().like(WrongQuestion::getContent, keyword))
                .orderByDesc(WrongQuestion::getCreatedAt);
        Page<WrongQuestion> result = wrongQuestionMapper.selectPage(Page.of(page, size), wrapper);
        return new PageResponse<>(result.getRecords().stream().map(this::toResponse).toList(),
                result.getCurrent(), result.getSize(), result.getTotal());
    }

    @Transactional
    public WrongQuestionResponse create(Long userId, WrongQuestionRequest request, MultipartFile image) {
        validateContent(request, image);
        WrongQuestion question = new WrongQuestion();
        question.setUserId(userId);
        fill(question, request);
        question.setMasteryStatus("UNREVIEWED");
        question.setImageUrl(storeImage(image));
        wrongQuestionMapper.insert(question);
        return toResponse(question);
    }

    @Transactional
    public WrongQuestionResponse update(Long userId, Long id, WrongQuestionRequest request, MultipartFile image) {
        WrongQuestion question = requireOwned(userId, id);
        validateContent(request, image, question.getImageUrl());
        fill(question, request);
        String newImage = storeImage(image);
        if (newImage != null) {
            question.setImageUrl(newImage);
        }
        wrongQuestionMapper.updateById(question);
        return toResponse(question);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        WrongQuestion question = requireOwned(userId, id);
        wrongQuestionMapper.deleteById(question.getId());
    }

    @Transactional
    public WrongQuestionResponse updateMastery(Long userId, Long id, MasteryRequest request) {
        WrongQuestion question = requireOwned(userId, id);
        question.setMasteryStatus(request.masteryStatus());
        wrongQuestionMapper.updateById(question);
        return toResponse(question);
    }

    private void validateContent(WrongQuestionRequest request, MultipartFile image) {
        validateContent(request, image, null);
    }

    private void validateContent(WrongQuestionRequest request, MultipartFile image, String existingImage) {
        boolean noText = !StringUtils.hasText(request.content());
        boolean noNewImage = image == null || image.isEmpty();
        boolean noExistingImage = !StringUtils.hasText(existingImage);
        if (noText && noNewImage && noExistingImage) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "题目内容和图片不能同时为空");
        }
    }

    private WrongQuestion requireOwned(Long userId, Long id) {
        WrongQuestion question = wrongQuestionMapper.selectOne(new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getId, id)
                .eq(WrongQuestion::getUserId, userId));
        if (question == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "错题不存在");
        }
        return question;
    }

    private void fill(WrongQuestion question, WrongQuestionRequest request) {
        question.setSubject(request.subject());
        question.setTitle(request.title());
        question.setContent(request.content());
        question.setAnswer(request.answer());
        question.setAnalysis(request.analysis());
        question.setDifficulty(StringUtils.hasText(request.difficulty()) ? request.difficulty() : "MEDIUM");
    }

    private String storeImage(MultipartFile image) {
        if (image == null || image.isEmpty()) {
            return null;
        }
        String original = image.getOriginalFilename() == null ? "" : image.getOriginalFilename();
        String extension = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!IMAGE_EXTENSIONS.contains(extension)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "图片类型不支持");
        }
        String month = YearMonth.now().toString().replace("-", "/");
        Path dir = uploadRoot.resolve("wrong-images").resolve(month).normalize();
        Path target = dir.resolve(UUID.randomUUID() + "." + extension).normalize();
        if (!target.startsWith(uploadRoot.normalize())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "文件路径非法");
        }
        try {
            Files.createDirectories(dir);
            image.transferTo(target);
        } catch (IOException ex) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "图片保存失败");
        }
        return uploadRoot.normalize().relativize(target).toString().replace('\\', '/');
    }

    private WrongQuestionResponse toResponse(WrongQuestion question) {
        return new WrongQuestionResponse(question.getId(), question.getSubject(), question.getTitle(),
                question.getContent(), question.getAnswer(), question.getAnalysis(), question.getImageUrl(),
                question.getMasteryStatus(), question.getDifficulty());
    }
}
