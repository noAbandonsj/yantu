package com.yantu.ai.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ai_config")
public class AiConfig {
    private Long id;
    private Boolean enabled;
    private String provider;
    private String baseUrl;
    private String apiKeyCipher;
    private String apiKeyMask;
    private String textModel;
    private String visionModel;
    private Integer timeoutSeconds;
    private Integer maxImageSizeMb;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
