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

        String generatedAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        long masteredCount = questions.stream().filter(q -> "MASTERED".equals(q.getMasteryStatus())).count();
        long reviewingCount = questions.stream().filter(q -> "REVIEWING".equals(q.getMasteryStatus())).count();
        long unreviewedCount = questions.size() - masteredCount - reviewingCount;

        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html lang=\"zh-CN\"><head><meta charset=\"utf-8\">");
        html.append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">");
        html.append("<title>错题复盘档案</title><style>");
        html.append(":root{--paper:#f7f1e6;--surface:#fffaf2;--ink:#241f1a;--muted:#7f7467;--line:#eadfce;");
        html.append("--seal:#b63a2b;--seal-soft:#f6ded8;--gold:#b7821d;--gold-soft:#fff2d6;--green:#2f7d55;--green-soft:#e4f5ea;--blue:#49677d;--blue-soft:#e8f0f6;--slate:#6b6472;--slate-soft:#eeeaf1;}");
        html.append("*{box-sizing:border-box;}body{margin:0;background:linear-gradient(180deg,#f1e6d6 0,#faf6ee 36%,#f7f1e6 100%);");
        html.append("color:var(--ink);font-family:'Noto Sans SC','PingFang SC','Microsoft YaHei',-apple-system,BlinkMacSystemFont,'Segoe UI',sans-serif;line-height:1.72;}");
        html.append(".export-shell{max-width:960px;margin:0 auto;padding:38px 24px 56px;}");
        html.append(".hero{position:relative;overflow:hidden;border:1px solid var(--line);border-radius:24px;padding:30px 34px;background:var(--surface);box-shadow:0 24px 70px rgba(94,66,32,.12);}");
        html.append(".hero:after{content:'研';position:absolute;right:28px;top:18px;width:82px;height:82px;border:3px solid var(--seal);border-radius:18px;color:var(--seal);opacity:.12;font-family:serif;font-size:48px;font-weight:700;display:grid;place-items:center;transform:rotate(-9deg);}");
        html.append(".eyebrow{margin:0 0 8px;color:var(--seal);font-size:12px;font-weight:700;letter-spacing:.18em;text-transform:uppercase;}");
        html.append("h1{margin:0;font-family:'Noto Serif SC','Source Han Serif SC','Songti SC',serif;font-size:34px;line-height:1.18;letter-spacing:.02em;}");
        html.append(".hero-note{max-width:620px;margin:12px 0 0;color:var(--muted);font-size:14px;}");
        html.append(".meta{margin-top:16px;color:var(--muted);font-size:13px;}");
        html.append(".summary-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:12px;margin-top:24px;}");
        html.append(".summary-item{border:1px solid var(--line);border-radius:16px;padding:13px 14px;background:#fffdf8;}");
        html.append(".summary-label{display:block;color:var(--muted);font-size:12px;}.summary-value{display:block;margin-top:3px;font-size:22px;font-weight:700;font-variant-numeric:tabular-nums;}");
        html.append(".archive{margin-top:24px;}.question-card{position:relative;border:1px solid var(--line);border-radius:20px;padding:22px 24px 20px;margin-bottom:18px;background:rgba(255,250,242,.94);box-shadow:0 10px 34px rgba(87,62,33,.08);page-break-inside:avoid;break-inside:avoid;}");
        html.append(".question-card:before{content:'';position:absolute;left:0;top:20px;bottom:20px;width:4px;border-radius:0 999px 999px 0;background:var(--seal);}");
        html.append(".question-title{margin:0 0 10px;font-family:'Noto Serif SC','Source Han Serif SC','Songti SC',serif;font-size:20px;line-height:1.35;}");
        html.append(".tags{display:flex;flex-wrap:wrap;gap:8px;margin-bottom:14px;}.tag{display:inline-flex;align-items:center;border-radius:999px;padding:3px 11px;font-size:12px;font-weight:650;border:1px solid transparent;background:#f4efe6;color:var(--muted);}");
        html.append(".tag-subject{background:var(--blue-soft);color:var(--blue);}.tag-hard{background:var(--seal-soft);color:var(--seal);}.tag-medium{background:var(--gold-soft);color:var(--gold);}.tag-easy{background:var(--green-soft);color:var(--green);}");
        html.append(".tag-mastered{background:var(--green-soft);color:var(--green);}.tag-reviewing{background:var(--gold-soft);color:var(--gold);}.tag-unreviewed{background:var(--slate-soft);color:var(--slate);}");
        html.append(".qa-section{padding-top:12px;margin-top:12px;border-top:1px dashed var(--line);}.section-label{margin-bottom:5px;color:var(--seal);font-size:13px;font-weight:700;letter-spacing:.08em;}");
        html.append(".section-body{white-space:pre-wrap;word-break:break-word;color:#322b24;}");
        html.append("img{max-width:100%;border-radius:14px;margin-top:14px;border:1px solid var(--line);box-shadow:0 8px 22px rgba(36,31,26,.08);}");
        html.append(".empty{border:1px dashed var(--line);border-radius:20px;padding:42px 24px;text-align:center;color:var(--muted);background:rgba(255,250,242,.72);}");
        html.append("@media(max-width:720px){.export-shell{padding:22px 14px 36px;}.hero{padding:24px 20px;border-radius:18px;}h1{font-size:28px;}.summary-grid{grid-template-columns:repeat(2,minmax(0,1fr));}.question-card{padding:19px 18px 18px;}}");
        html.append("@media print{body{background:#fff;}.export-shell{max-width:none;padding:0;}.hero,.question-card,.empty{box-shadow:none;background:#fff;}.hero{border-radius:0;border-width:0 0 2px 0;padding:0 0 18px;}.hero:after{display:none;}.question-card{border-radius:10px;margin-bottom:14px;}.summary-grid{grid-template-columns:repeat(4,1fr);}.tag{-webkit-print-color-adjust:exact;print-color-adjust:exact;}}");
        html.append("</style></head><body><main class=\"export-shell\">");
        html.append("<section class=\"hero\"><p class=\"eyebrow\">YANTU REVIEW ARCHIVE</p><h1>错题复盘档案</h1>");
        html.append("<p class=\"hero-note\">把错过的题目整理成一份可离线保存、打印和复盘的学习档案。</p>");
        html.append("<div class=\"summary-grid\">");
        html.append(summaryItem("错题总数", questions.size() + " 道"));
        html.append(summaryItem("已掌握", masteredCount + " 道"));
        html.append(summaryItem("复习中", reviewingCount + " 道"));
        html.append(summaryItem("未复习", unreviewedCount + " 道"));
        html.append("</div><div class=\"meta\">生成于 ").append(escape(generatedAt)).append("</div></section>");
        html.append("<section class=\"archive\">");

        if (questions.isEmpty()) {
            html.append("<div class=\"empty\">暂无符合条件的错题，可以调整筛选条件后重新导出。</div>");
        } else {
            for (WrongQuestion q : questions) {
                html.append("<article class=\"question-card\">");
                html.append("<h2 class=\"question-title\">").append(escape(safe(q.getTitle()))).append("</h2>");
                html.append("<div class=\"tags\">");
                html.append(tag("科目 · " + safe(q.getSubject()), "tag-subject"));
                html.append(tag(difficultyText(q.getDifficulty()), "tag-" + q.getDifficulty().toLowerCase()));
                html.append(tag(masteryText(q.getMasteryStatus()), masteryClass(q.getMasteryStatus())));
                html.append("</div>");
                appendSection(html, "题目", q.getContent());
                String img = inlineImage(q.getImageUrl());
                if (img != null) {
                    html.append(img);
                }
                appendSection(html, "答案", q.getAnswer());
                appendSection(html, "解析", q.getAnalysis());
                html.append("</article>");
            }
        }
        html.append("</section></main></body></html>");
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

    private String summaryItem(String label, String value) {
        return "<div class=\"summary-item\"><span class=\"summary-label\">" + escape(label)
                + "</span><span class=\"summary-value\">" + escape(value) + "</span></div>";
    }

    private void appendSection(StringBuilder html, String label, String body) {
        if (!StringUtils.hasText(body)) {
            return;
        }
        html.append("<section class=\"qa-section\"><div class=\"section-label\">")
                .append(escape(label))
                .append("</div><div class=\"section-body\">")
                .append(escape(body))
                .append("</div></section>");
    }

    private String tag(String text, String extraClass) {
        String classes = StringUtils.hasText(extraClass) ? "tag " + extraClass : "tag";
        return "<span class=\"" + classes + "\">" + escape(text) + "</span>";
    }

    private String difficultyText(String difficulty) {
        return "EASY".equals(difficulty) ? "简单" : "HARD".equals(difficulty) ? "困难" : "中等";
    }

    private String masteryText(String mastery) {
        return "MASTERED".equals(mastery) ? "已掌握" : "REVIEWING".equals(mastery) ? "复习中" : "未复习";
    }

    private String masteryClass(String mastery) {
        return "MASTERED".equals(mastery) ? "tag-mastered" : "REVIEWING".equals(mastery) ? "tag-reviewing" : "tag-unreviewed";
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String escape(String text) {
        return HtmlUtils.htmlEscape(text == null ? "" : text);
    }
}
