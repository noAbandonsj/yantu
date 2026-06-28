package com.yantu.wrong.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yantu.common.api.PageResponse;
import com.yantu.common.exception.BusinessException;
import com.yantu.wrong.dto.MasteryRequest;
import com.yantu.wrong.dto.WrongQuestionRequest;
import com.yantu.wrong.entity.WrongQuestion;
import com.yantu.wrong.mapper.WrongQuestionMapper;
import com.yantu.wrong.vo.WrongQuestionImage;
import com.yantu.wrong.vo.WrongQuestionResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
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
        LocalDateTime now = LocalDateTime.now();
        question.setCreatedAt(now);
        question.setUpdatedAt(now);
        wrongQuestionMapper.insert(question);
        return toResponse(question);
    }

    @Transactional
    public WrongQuestionResponse createFromAi(Long userId, WrongQuestionRequest request, String existingImageUrl) {
        validateContent(request, null, existingImageUrl);
        WrongQuestion question = new WrongQuestion();
        question.setUserId(userId);
        fill(question, request);
        question.setMasteryStatus("UNREVIEWED");
        question.setImageUrl(existingImageUrl);
        LocalDateTime now = LocalDateTime.now();
        question.setCreatedAt(now);
        question.setUpdatedAt(now);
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
        question.setUpdatedAt(LocalDateTime.now());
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
        question.setUpdatedAt(LocalDateTime.now());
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
                question.getMasteryStatus(), question.getDifficulty(), question.getCreatedAt());
    }

    /**
     * Resolves the stored image of a wrong question into an absolute file path plus
     * its content type, validating ownership and guarding against path traversal.
     */
    public WrongQuestionImage resolveImage(Long userId, Long id) {
        WrongQuestion question = requireOwned(userId, id);
        String imageUrl = question.getImageUrl();
        if (!StringUtils.hasText(imageUrl)) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "该错题没有图片");
        }
        Path target = uploadRoot.resolve(imageUrl).normalize();
        if (!target.startsWith(uploadRoot.normalize())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "文件路径非法");
        }
        if (!Files.exists(target)) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "图片文件不存在");
        }
        return new WrongQuestionImage(target, imageContentType(imageUrl));
    }

    /**
     * Builds a self-contained HTML document of the user's wrong questions for
     * offline export. All user-supplied text is HTML-escaped; images are inlined
     * as base64 data URIs so the file is fully portable.
     */
    public byte[] exportHtml(Long userId, String subject, String masteryStatus) {
        LambdaQueryWrapper<WrongQuestion> wrapper = new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getUserId, userId)
                .eq(StringUtils.hasText(subject), WrongQuestion::getSubject, subject)
                .eq(StringUtils.hasText(masteryStatus), WrongQuestion::getMasteryStatus, masteryStatus)
                .orderByDesc(WrongQuestion::getCreatedAt);
        List<WrongQuestion> questions = wrongQuestionMapper.selectList(wrapper);

        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html lang=\"zh-CN\"><head><meta charset=\"utf-8\">");
        html.append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">");
        html.append("<title>我的错题本</title><style>");
        html.append("body{font-family:-apple-system,'Segoe UI','PingFang SC','Microsoft YaHei',sans-serif;");
        html.append("max-width:880px;margin:32px auto;padding:0 20px;color:#222;line-height:1.7;}");
        html.append("h1{font-size:24px;border-bottom:2px solid #c0392b;padding-bottom:10px;}");
        html.append(".meta{color:#888;font-size:13px;margin-bottom:24px;}");
        html.append(".empty{color:#999;padding:40px 0;text-align:center;}");
        html.append(".card{border:1px solid #eee;border-radius:10px;padding:18px 20px;margin-bottom:18px;");
        html.append("box-shadow:0 1px 3px rgba(0,0,0,.04);page-break-inside:avoid;}");
        html.append(".card h2{margin:0 0 8px;font-size:18px;}");
        html.append(".tags{margin-bottom:10px;}.tags span{display:inline-block;font-size:12px;");
        html.append("background:#f4f4f5;color:#666;border-radius:10px;padding:2px 10px;margin-right:6px;}");
        html.append(".tag-hard{background:#fdecea;color:#c0392b;}");
        html.append(".tag-medium{background:#fff7e6;color:#b8860b;}");
        html.append(".tag-easy{background:#eefcf3;color:#2e7d32;}");
        html.append(".section-label{font-weight:600;color:#555;margin-top:10px;}");
        html.append(".section-body{white-space:pre-wrap;word-break:break-word;}");
        html.append("img{max-width:100%;border-radius:6px;margin-top:8px;border:1px solid #eee;}");
        html.append("@media print{.card{break-inside:avoid;}}");
        html.append("</style></head><body>");
        html.append("<h1>我的错题本</h1>");
        html.append("<div class=\"meta\">共 ").append(questions.size()).append(" 道错题 · 生成于 ")
                .append(escape(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))).append("</div>");

        if (questions.isEmpty()) {
            html.append("<div class=\"empty\">暂无错题</div>");
        } else {
            for (WrongQuestion q : questions) {
                html.append("<div class=\"card\">");
                html.append("<h2>").append(escape(safe(q.getTitle()))).append("</h2>");
                html.append("<div class=\"tags\">");
                html.append(tag("科目·" + safe(q.getSubject()), ""));
                html.append(tag(difficultyText(q.getDifficulty()), "tag-" + q.getDifficulty().toLowerCase()));
                html.append(tag(masteryText(q.getMasteryStatus()), ""));
                html.append("</div>");
                if (StringUtils.hasText(q.getContent())) {
                    html.append("<div class=\"section-label\">题目</div>");
                    html.append("<div class=\"section-body\">").append(escape(q.getContent())).append("</div>");
                }
                String img = inlineImage(q.getImageUrl());
                if (img != null) {
                    html.append(img);
                }
                if (StringUtils.hasText(q.getAnswer())) {
                    html.append("<div class=\"section-label\">答案</div>");
                    html.append("<div class=\"section-body\">").append(escape(q.getAnswer())).append("</div>");
                }
                if (StringUtils.hasText(q.getAnalysis())) {
                    html.append("<div class=\"section-label\">解析</div>");
                    html.append("<div class=\"section-body\">").append(escape(q.getAnalysis())).append("</div>");
                }
                html.append("</div>");
            }
        }
        html.append("</body></html>");
        return html.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private String inlineImage(String imageUrl) {
        if (!StringUtils.hasText(imageUrl)) {
            return null;
        }
        Path target = uploadRoot.resolve(imageUrl).normalize();
        if (!target.startsWith(uploadRoot.normalize()) || !Files.exists(target)) {
            return null;
        }
        try {
            byte[] data = Files.readAllBytes(target);
            String base64 = Base64.getEncoder().encodeToString(data);
            return "<img src=\"data:" + imageContentType(imageUrl) + ";base64," + base64 + "\" alt=\"错题图片\">";
        } catch (IOException ex) {
            return null;
        }
    }

    private String imageContentType(String imageUrl) {
        String ext = imageUrl.contains(".") ? imageUrl.substring(imageUrl.lastIndexOf('.') + 1).toLowerCase() : "";
        return switch (ext) {
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            default -> "image/jpeg";
        };
    }

    private String tag(String text, String extraClass) {
        return "<span class=\"" + extraClass + "\">" + escape(text) + "</span>";
    }

    private String difficultyText(String difficulty) {
        return "EASY".equals(difficulty) ? "简单" : "HARD".equals(difficulty) ? "困难" : "中等";
    }

    private String masteryText(String mastery) {
        return "MASTERED".equals(mastery) ? "已掌握" : "REVIEWING".equals(mastery) ? "复习中" : "未复习";
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String escape(String text) {
        return HtmlUtils.htmlEscape(text == null ? "" : text);
    }
}
