package com.yantu.ai.dto;

import jakarta.validation.constraints.Size;

public record AiMessageRequest(@Size(max = 1000) String content) {
}
