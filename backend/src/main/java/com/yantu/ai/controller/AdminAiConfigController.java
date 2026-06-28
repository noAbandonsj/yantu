package com.yantu.ai.controller;

import com.yantu.ai.dto.AiConfigRequest;
import com.yantu.ai.entity.AiConfig;
import com.yantu.ai.service.AiConfigService;
import com.yantu.ai.service.AiModelClient;
import com.yantu.ai.vo.AiConfigResponse;
import com.yantu.common.api.ApiResponse;
import com.yantu.common.exception.BusinessException;
import com.yantu.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/ai-config")
public class AdminAiConfigController {
    private final AiConfigService service;
    private final ObjectProvider<AiModelClient> modelClientProvider;

    public AdminAiConfigController(AiConfigService service, ObjectProvider<AiModelClient> modelClientProvider) {
        this.service = service;
        this.modelClientProvider = modelClientProvider;
    }

    @GetMapping
    public ApiResponse<AiConfigResponse> get() {
        return ApiResponse.success(service.get());
    }

    @PutMapping
    public ApiResponse<AiConfigResponse> save(@AuthenticationPrincipal LoginUser user,
                                              @Valid @RequestBody AiConfigRequest request) {
        return ApiResponse.success(service.save(user.id(), request));
    }

    @PostMapping("/test")
    public ApiResponse<Boolean> test() {
        AiConfig config = service.requireEnabled();
        AiModelClient modelClient = modelClientProvider.getIfAvailable();
        if (modelClient == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "AI模型客户端未配置");
        }
        return ApiResponse.success(modelClient.test(config));
    }
}
