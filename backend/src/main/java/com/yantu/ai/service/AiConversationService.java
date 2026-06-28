package com.yantu.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantu.ai.entity.AiConversation;
import com.yantu.ai.entity.AiMessage;
import com.yantu.ai.mapper.AiConversationMapper;
import com.yantu.ai.mapper.AiMessageMapper;
import com.yantu.ai.vo.AiConversationResponse;
import com.yantu.ai.vo.AiMessageResponse;
import com.yantu.common.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AiConversationService {
    private final AiConversationMapper conversationMapper;
    private final AiMessageMapper messageMapper;

    public AiConversationService(AiConversationMapper conversationMapper, AiMessageMapper messageMapper) {
        this.conversationMapper = conversationMapper;
        this.messageMapper = messageMapper;
    }

    public List<AiConversationResponse> list(Long userId) {
        return conversationMapper.selectList(new LambdaQueryWrapper<AiConversation>()
                        .eq(AiConversation::getUserId, userId)
                        .orderByDesc(AiConversation::getUpdatedAt)
                        .orderByDesc(AiConversation::getId))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public AiConversationResponse create(Long userId, String title) {
        AiConversation conversation = new AiConversation();
        conversation.setUserId(userId);
        conversation.setTitle(normalizeTitle(title));
        LocalDateTime now = LocalDateTime.now();
        conversation.setCreatedAt(now);
        conversation.setUpdatedAt(now);
        conversationMapper.insert(conversation);
        return toResponse(conversation);
    }

    public List<AiMessageResponse> messages(Long userId, Long conversationId) {
        requireOwnedConversation(userId, conversationId);
        return messageEntities(userId, conversationId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<AiMessage> messageEntities(Long userId, Long conversationId) {
        requireOwnedConversation(userId, conversationId);
        return messageMapper.selectList(new LambdaQueryWrapper<AiMessage>()
                .eq(AiMessage::getConversationId, conversationId)
                .eq(AiMessage::getUserId, userId)
                .orderByAsc(AiMessage::getCreatedAt)
                .orderByAsc(AiMessage::getId));
    }

    @Transactional
    public AiMessage saveUserMessage(Long userId, Long conversationId, String content,
                                     String attachmentType, String attachmentPath) {
        return saveMessage(userId, conversationId, "USER", content, attachmentType, attachmentPath,
                "NONE", null);
    }

    @Transactional
    public AiMessage saveAssistantMessage(Long userId, Long conversationId, String content,
                                          String structuredType, String structuredPayload) {
        return saveMessage(userId, conversationId, "ASSISTANT", content, null, null,
                StringUtils.hasText(structuredType) ? structuredType : "NONE", structuredPayload);
    }

    public AiMessage requireOwnedMessage(Long userId, Long conversationId, Long messageId) {
        AiMessage message = messageMapper.selectOne(new LambdaQueryWrapper<AiMessage>()
                .eq(AiMessage::getId, messageId)
                .eq(AiMessage::getConversationId, conversationId)
                .eq(AiMessage::getUserId, userId));
        if (message == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "AI消息不存在");
        }
        return message;
    }

    public AiConversation requireOwnedConversation(Long userId, Long conversationId) {
        AiConversation conversation = conversationMapper.selectOne(new LambdaQueryWrapper<AiConversation>()
                .eq(AiConversation::getId, conversationId)
                .eq(AiConversation::getUserId, userId));
        if (conversation == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "AI会话不存在");
        }
        return conversation;
    }

    private AiMessage saveMessage(Long userId, Long conversationId, String role, String content,
                                  String attachmentType, String attachmentPath,
                                  String structuredType, String structuredPayload) {
        AiConversation conversation = requireOwnedConversation(userId, conversationId);
        AiMessage message = new AiMessage();
        message.setConversationId(conversationId);
        message.setUserId(userId);
        message.setRole(role);
        message.setContent(content);
        message.setAttachmentType(attachmentType);
        message.setAttachmentPath(attachmentPath);
        message.setStructuredType(structuredType);
        message.setStructuredPayload(structuredPayload);
        message.setCreatedAt(LocalDateTime.now());
        messageMapper.insert(message);
        conversation.setUpdatedAt(LocalDateTime.now());
        conversationMapper.updateById(conversation);
        return message;
    }

    private String normalizeTitle(String title) {
        if (!StringUtils.hasText(title)) {
            return "新的 AI 会话";
        }
        String trimmed = title.trim();
        return trimmed.length() > 100 ? trimmed.substring(0, 100) : trimmed;
    }

    private AiConversationResponse toResponse(AiConversation conversation) {
        return new AiConversationResponse(conversation.getId(), conversation.getTitle(),
                conversation.getCreatedAt(), conversation.getUpdatedAt());
    }

    private AiMessageResponse toResponse(AiMessage message) {
        return new AiMessageResponse(message.getId(), message.getRole(), message.getContent(),
                message.getAttachmentType(), message.getAttachmentPath(), message.getStructuredType(),
                message.getStructuredPayload(), message.getCreatedAt());
    }
}
