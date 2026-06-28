package com.yantu.ai.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record AiConfigRequest(
        Boolean enabled,
        @Size(max = 30) String provider,
        @Size(max = 255) String baseUrl,
        String apiKey,
        @Size(max = 100) String textModel,
        @Size(max = 100) String visionModel,
        @Min(5) @Max(180) Integer timeoutSeconds,
        @Min(1) @Max(20) Integer maxImageSizeMb
) {
}
