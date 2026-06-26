package com.yantu.plan.controller;

import com.yantu.common.api.ApiResponse;
import com.yantu.common.api.PageResponse;
import com.yantu.plan.dto.PlanRequest;
import com.yantu.plan.dto.PlanStatusRequest;
import com.yantu.plan.service.PlanService;
import com.yantu.plan.vo.PlanResponse;
import com.yantu.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/plans")
public class PlanController {
    private final PlanService planService;

    public PlanController(PlanService planService) {
        this.planService = planService;
    }

    @GetMapping
    public ApiResponse<PageResponse<PlanResponse>> list(@AuthenticationPrincipal LoginUser user,
                                                        @RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size,
                                                        @RequestParam(required = false) String status,
                                                        @RequestParam(required = false) String subject) {
        return ApiResponse.success(planService.list(user.id(), page, size, status, subject));
    }

    @PostMapping
    public ApiResponse<PlanResponse> create(@AuthenticationPrincipal LoginUser user,
                                            @Valid @RequestBody PlanRequest request) {
        return ApiResponse.success(planService.create(user.id(), request));
    }

    @PutMapping("/{id}")
    public ApiResponse<PlanResponse> update(@AuthenticationPrincipal LoginUser user,
                                            @PathVariable Long id,
                                            @Valid @RequestBody PlanRequest request) {
        return ApiResponse.success(planService.update(user.id(), id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal LoginUser user, @PathVariable Long id) {
        planService.delete(user.id(), id);
        return ApiResponse.success(null);
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<PlanResponse> status(@AuthenticationPrincipal LoginUser user,
                                            @PathVariable Long id,
                                            @Valid @RequestBody PlanStatusRequest request) {
        return ApiResponse.success(planService.updateStatus(user.id(), id, request));
    }
}
