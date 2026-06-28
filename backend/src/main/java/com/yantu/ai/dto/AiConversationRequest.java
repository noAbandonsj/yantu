package com.yantu.ai.dto;

import jakarta.validation.constraints.Size;

public record AiConversationRequest(@Size(max = 100) String title) {
}
