package com.yantu.ai.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ai_message")
public class AiMessage {
    private Long id;
    private Long conversationId;
    private Long userId;
    private String role;
    private String content;
    private String attachmentType;
    private String attachmentPath;
    private String structuredType;
    private String structuredPayload;
    private LocalDateTime createdAt;
}
