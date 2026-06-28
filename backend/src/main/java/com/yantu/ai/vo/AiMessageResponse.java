package com.yantu.ai.vo;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record AiMessageResponse(Long id, String role, String content, String attachmentType,
                                String attachmentPath, String structuredType, String structuredPayload,
                                @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime createdAt) {
}
