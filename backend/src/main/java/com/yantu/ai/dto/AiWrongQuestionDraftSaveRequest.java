package com.yantu.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AiWrongQuestionDraftSaveRequest(
        @NotNull Long conversationId,
        @NotNull Long assistantMessageId,
        @NotBlank @Size(max = 30) String subject,
        @NotBlank @Size(max = 120) String title,
        String content,
        String answer,
        String analysis,
        @Size(max = 20) String difficulty
) {
}
