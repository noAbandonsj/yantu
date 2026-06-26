package com.yantu.admin.controller;

import com.yantu.common.api.ApiResponse;
import com.yantu.resource.dto.ResourceStatusRequest;
import com.yantu.resource.service.ResourceService;
import com.yantu.resource.vo.ResourceResponse;
import com.yantu.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/resources")
public class AdminResourceController {
    private final ResourceService resourceService;

    public AdminResourceController(ResourceService resourceService) {
        this.resourceService = resourceService;
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<ResourceResponse> review(@AuthenticationPrincipal LoginUser admin,
                                                @PathVariable Long id,
                                                @Valid @RequestBody ResourceStatusRequest request) {
        return ApiResponse.success(resourceService.review(admin.id(), id, request));
    }
}
