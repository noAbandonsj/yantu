package com.yantu.ai.vo;

public record AiConfigResponse(Boolean enabled, String provider, String baseUrl, String apiKeyMask,
                               String textModel, String visionModel, Integer timeoutSeconds,
                               Integer maxImageSizeMb) {
}
