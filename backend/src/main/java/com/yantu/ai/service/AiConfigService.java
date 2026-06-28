package com.yantu.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantu.ai.dto.AiConfigRequest;
import com.yantu.ai.entity.AiConfig;
import com.yantu.ai.mapper.AiConfigMapper;
import com.yantu.ai.vo.AiConfigResponse;
import com.yantu.common.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class AiConfigService {
    private static final String PROVIDER_OPENAI_COMPATIBLE = "OPENAI_COMPATIBLE";

    private final AiConfigMapper configMapper;
    private final AiKeyCipher keyCipher;

    public AiConfigService(AiConfigMapper configMapper, AiKeyCipher keyCipher) {
        this.configMapper = configMapper;
        this.keyCipher = keyCipher;
    }

    public AiConfigResponse get() {
        AiConfig config = currentConfig();
        if (config == null) {
            return new AiConfigResponse(false, PROVIDER_OPENAI_COMPATIBLE, "", null, "", "", 60, 5);
        }
        return toResponse(config);
    }

    @Transactional
    public AiConfigResponse save(Long adminUserId, AiConfigRequest request) {
        AiConfig existing = currentConfig();
        Normalized normalized = normalize(request, existing);
        AiConfig config = existing == null ? new AiConfig() : existing;
        config.setEnabled(normalized.enabled());
        config.setProvider(normalized.provider());
        config.setBaseUrl(normalized.baseUrl());
        if (StringUtils.hasText(normalized.apiKey())) {
            config.setApiKeyCipher(keyCipher.encrypt(normalized.apiKey()));
            config.setApiKeyMask(mask(normalized.apiKey()));
        }
        if (!normalized.enabled() && !StringUtils.hasText(normalized.apiKey())
                && !StringUtils.hasText(config.getApiKeyCipher())) {
            config.setApiKeyCipher(null);
            config.setApiKeyMask(null);
        }
        config.setTextModel(normalized.textModel());
        config.setVisionModel(normalized.visionModel());
        config.setTimeoutSeconds(normalized.timeoutSeconds());
        config.setMaxImageSizeMb(normalized.maxImageSizeMb());
        config.setUpdatedBy(adminUserId);
        if (config.getId() == null) {
            configMapper.insert(config);
        } else {
            configMapper.updateById(config);
        }
        return toResponse(config);
    }

    public AiConfig requireEnabled() {
        AiConfig config = currentConfig();
        if (config == null || !Boolean.TRUE.equals(config.getEnabled())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "AI暂不可用");
        }
        if (!StringUtils.hasText(config.getBaseUrl())
                || !StringUtils.hasText(config.getApiKeyCipher())
                || !StringUtils.hasText(config.getTextModel())
                || !StringUtils.hasText(config.getVisionModel())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "AI配置不完整");
        }
        return config;
    }

    public String apiKey(AiConfig config) {
        return keyCipher.decrypt(config.getApiKeyCipher());
    }

    private AiConfig currentConfig() {
        List<AiConfig> configs = configMapper.selectList(new LambdaQueryWrapper<AiConfig>()
                .orderByDesc(AiConfig::getUpdatedAt)
                .orderByDesc(AiConfig::getId)
                .last("LIMIT 1"));
        return configs.isEmpty() ? null : configs.get(0);
    }

    private Normalized normalize(AiConfigRequest request, AiConfig existing) {
        boolean enabled = Boolean.TRUE.equals(request.enabled());
        String provider = StringUtils.hasText(request.provider()) ? request.provider() : PROVIDER_OPENAI_COMPATIBLE;
        if (!PROVIDER_OPENAI_COMPATIBLE.equals(provider)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "AI供应商不存在");
        }
        String baseUrl = clean(request.baseUrl());
        String apiKey = clean(request.apiKey());
        String textModel = clean(request.textModel());
        String visionModel = clean(request.visionModel());
        int timeoutSeconds = request.timeoutSeconds() == null ? 60 : request.timeoutSeconds();
        int maxImageSizeMb = request.maxImageSizeMb() == null ? 5 : request.maxImageSizeMb();

        if (timeoutSeconds < 5 || timeoutSeconds > 180) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "AI超时时间范围为5到180秒");
        }
        if (maxImageSizeMb < 1 || maxImageSizeMb > 20) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "AI图片大小范围为1到20MB");
        }
        if (enabled) {
            boolean hasExistingKey = existing != null && StringUtils.hasText(existing.getApiKeyCipher());
            if (!StringUtils.hasText(baseUrl)
                    || (!StringUtils.hasText(apiKey) && !hasExistingKey)
                    || !StringUtils.hasText(textModel)
                    || !StringUtils.hasText(visionModel)) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "AI配置不完整");
            }
        }
        return new Normalized(enabled, provider, baseUrl, apiKey, textModel, visionModel,
                timeoutSeconds, maxImageSizeMb);
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private String mask(String apiKey) {
        if (apiKey.length() <= 4) {
            return "****";
        }
        String prefix = apiKey.length() >= 3 ? apiKey.substring(0, 3) : "";
        return prefix + "****" + apiKey.substring(apiKey.length() - 4);
    }

    private AiConfigResponse toResponse(AiConfig config) {
        return new AiConfigResponse(Boolean.TRUE.equals(config.getEnabled()), config.getProvider(),
                config.getBaseUrl(), config.getApiKeyMask(), config.getTextModel(), config.getVisionModel(),
                config.getTimeoutSeconds(), config.getMaxImageSizeMb());
    }

    private record Normalized(boolean enabled, String provider, String baseUrl, String apiKey,
                              String textModel, String visionModel, int timeoutSeconds, int maxImageSizeMb) {
    }
}
