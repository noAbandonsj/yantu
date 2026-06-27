package com.yantu.settings.controller;

import com.yantu.common.api.ApiResponse;
import com.yantu.security.LoginUser;
import com.yantu.settings.dto.SystemSettingRequest;
import com.yantu.settings.service.SystemSettingService;
import com.yantu.settings.vo.SystemSettingResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings")
public class SystemSettingController {
    private final SystemSettingService settingService;

    public SystemSettingController(SystemSettingService settingService) {
        this.settingService = settingService;
    }

    @GetMapping
    public ApiResponse<SystemSettingResponse> get(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(settingService.get(user.id()));
    }

    @PutMapping
    public ApiResponse<SystemSettingResponse> save(@AuthenticationPrincipal LoginUser user,
                                                   @Valid @RequestBody SystemSettingRequest request) {
        return ApiResponse.success(settingService.save(user.id(), request));
    }
}
