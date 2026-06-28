package com.yantu.ai.service;

import com.yantu.ai.entity.AiConfig;
import com.yantu.ai.entity.AiMessage;
import com.yantu.ai.vo.AiAssistantResponse;
import com.yantu.ai.vo.AiMessageResponse;
import com.yantu.common.exception.BusinessException;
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
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AiAssistantService {
    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");

    private final AiConfigService configService;
    private final AiConversationService conversationService;
    private final AiModelClient modelClient;
    private final AiToolExecutionContext toolExecutionContext;
    private final Path uploadRoot;

    public AiAssistantService(AiConfigService configService,
                              AiConversationService conversationService,
                              AiModelClient modelClient,
                              AiToolExecutionContext toolExecutionContext,
                              @Value("${yantu.upload.root}") String uploadRoot) {
        this.configService = configService;
        this.conversationService = conversationService;
        this.modelClient = modelClient;
        this.toolExecutionContext = toolExecutionContext;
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
        AiToolExecutionContext.Outcome<String> outcome = toolExecutionContext.execute(userId, imagePath,
                () -> modelClient.chat(config, history, content, absoluteImage));
        AiMessage assistant = conversationService.saveAssistantMessage(userId, conversationId, outcome.value());
        return new AiAssistantResponse(toResponse(assistant), outcome.toolResults());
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

    private AiMessageResponse toResponse(AiMessage message) {
        return new AiMessageResponse(message.getId(), message.getRole(), message.getContent(),
                message.getAttachmentType(), message.getAttachmentPath(), message.getCreatedAt());
    }
}
