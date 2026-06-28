package com.yantu.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.yantu.ai.dto.AiPlanDraftSaveRequest;
import com.yantu.ai.dto.AiWrongQuestionDraftSaveRequest;
import com.yantu.ai.entity.AiConfig;
import com.yantu.ai.entity.AiMessage;
import com.yantu.ai.vo.AiAssistantResponse;
import com.yantu.ai.vo.AiMessageResponse;
import com.yantu.ai.vo.AiStructuredCard;
import com.yantu.common.exception.BusinessException;
import com.yantu.plan.dto.PlanRequest;
import com.yantu.plan.service.PlanService;
import com.yantu.plan.vo.PlanResponse;
import com.yantu.settings.service.SystemSettingService;
import com.yantu.wrong.dto.WrongQuestionRequest;
import com.yantu.wrong.service.WrongQuestionService;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AiAssistantService {
    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");

    private final AiConfigService configService;
    private final AiConversationService conversationService;
    private final AiModelClient modelClient;
    private final AiStructuredOutputParser parser;
    private final PlanService planService;
    private final WrongQuestionService wrongQuestionService;
    private final SystemSettingService systemSettingService;
    private final Path uploadRoot;

    public AiAssistantService(AiConfigService configService,
                              AiConversationService conversationService,
                              AiModelClient modelClient,
                              AiStructuredOutputParser parser,
                              PlanService planService,
                              WrongQuestionService wrongQuestionService,
                              SystemSettingService systemSettingService,
                              @Value("${yantu.upload.root}") String uploadRoot) {
        this.configService = configService;
        this.conversationService = conversationService;
        this.modelClient = modelClient;
        this.parser = parser;
        this.planService = planService;
        this.wrongQuestionService = wrongQuestionService;
        this.systemSettingService = systemSettingService;
        this.uploadRoot = Path.of(uploadRoot);
    }

    @Transactional
    public AiAssistantResponse send(Long userId, Long conversationId, String content, MultipartFile image) {
        AiConfig config = configService.requireEnabled();
        if (!StringUtils.hasText(content) && (image == null || image.isEmpty())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "消息内容和图片不能同时为空");
        }
        List<AiMessage> history = conversationService.messageEntities(userId, conversationId);
        String imagePath = storeImage(config, image);
        conversationService.saveUserMessage(userId, conversationId, content, imagePath == null ? null : "IMAGE", imagePath);
        Path absoluteImage = imagePath == null ? null : uploadRoot.resolve(imagePath).normalize();
        String aiText = modelClient.chat(config, history, content, absoluteImage);
        List<AiStructuredCard> cards = parser.parse(aiText);
        String structuredType = cards.isEmpty() ? "NONE" : cards.get(0).type();
        String structuredPayload = cards.isEmpty() ? null : cards.get(0).payload().toString();
        AiMessage assistant = conversationService.saveAssistantMessage(userId, conversationId,
                aiText, structuredType, structuredPayload);
        List<Object> autoSaved = autoSaveWrongQuestionIfNeeded(userId, cards, imagePath);
        return new AiAssistantResponse(toResponse(assistant), cards, autoSaved);
    }

    @Transactional
    public List<PlanResponse> savePlanDraft(Long userId, AiPlanDraftSaveRequest request) {
        conversationService.requireOwnedMessage(userId, request.conversationId(), request.assistantMessageId());
        List<PlanResponse> saved = new ArrayList<>();
        for (AiPlanDraftSaveRequest.PlanDraft plan : request.plans()) {
            saved.add(planService.create(userId,
                    new PlanRequest(plan.title(), plan.subject(), plan.dailyTargetMinutes(), plan.remark())));
        }
        return saved;
    }

    @Transactional
    public WrongQuestionResponse saveWrongQuestionDraft(Long userId, AiWrongQuestionDraftSaveRequest request) {
        conversationService.requireOwnedMessage(userId, request.conversationId(), request.assistantMessageId());
        String imageUrl = latestImagePath(userId, request.conversationId());
        return wrongQuestionService.createFromAi(userId, new WrongQuestionRequest(request.subject(), request.title(),
                request.content(), request.answer(), request.analysis(), request.difficulty()), imageUrl);
    }

    private List<Object> autoSaveWrongQuestionIfNeeded(Long userId, List<AiStructuredCard> cards, String imagePath) {
        boolean hasWrongQuestionDraft = cards.stream().anyMatch(card -> "WRONG_QUESTION_DRAFT".equals(card.type()));
        if (!hasWrongQuestionDraft || !"AUTO_SAVE".equals(systemSettingService.get(userId).aiWrongQuestionSaveMode())) {
            return List.of();
        }
        List<Object> saved = new ArrayList<>();
        for (AiStructuredCard card : cards) {
            if (!"WRONG_QUESTION_DRAFT".equals(card.type()) || !card.missingFields().isEmpty()) {
                continue;
            }
            JsonNode question = card.payload().path("question");
            try {
                WrongQuestionResponse response = wrongQuestionService.createFromAi(userId, new WrongQuestionRequest(
                        text(question, "subject"),
                        text(question, "title"),
                        text(question, "content"),
                        text(question, "answer"),
                        text(question, "analysis"),
                        StringUtils.hasText(text(question, "difficulty")) ? text(question, "difficulty") : "MEDIUM"
                ), imagePath);
                saved.add(response);
            } catch (BusinessException ignored) {
                return List.of();
            }
        }
        return saved;
    }

    private String latestImagePath(Long userId, Long conversationId) {
        List<AiMessage> messages = conversationService.messageEntities(userId, conversationId);
        for (int i = messages.size() - 1; i >= 0; i--) {
            AiMessage message = messages.get(i);
            if (StringUtils.hasText(message.getAttachmentPath())) {
                return message.getAttachmentPath();
            }
        }
        return null;
    }

    private String storeImage(AiConfig config, MultipartFile image) {
        if (image == null || image.isEmpty()) {
            return null;
        }
        long maxBytes = (long) config.getMaxImageSizeMb() * 1024 * 1024;
        if (image.getSize() > maxBytes) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "图片大小超过AI配置限制");
        }
        String original = image.getOriginalFilename() == null ? "" : image.getOriginalFilename();
        String extension = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!IMAGE_EXTENSIONS.contains(extension)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "图片类型不支持");
        }
        String month = YearMonth.now().toString().replace("-", "/");
        Path dir = uploadRoot.resolve("ai-images").resolve(month).normalize();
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

    private String text(JsonNode node, String field) {
        return node.hasNonNull(field) ? node.path(field).asText() : null;
    }

    private AiMessageResponse toResponse(AiMessage message) {
        return new AiMessageResponse(message.getId(), message.getRole(), message.getContent(),
                message.getAttachmentType(), message.getAttachmentPath(), message.getStructuredType(),
                message.getStructuredPayload(), message.getCreatedAt());
    }
}
