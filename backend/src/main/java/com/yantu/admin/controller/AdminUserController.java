package com.yantu.admin.controller;

import com.yantu.common.api.ApiResponse;
import com.yantu.security.LoginUser;
import com.yantu.user.dto.AdminUserStatusRequest;
import com.yantu.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {
    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<Void> status(@AuthenticationPrincipal LoginUser admin,
                                    @PathVariable Long id,
                                    @Valid @RequestBody AdminUserStatusRequest request) {
        userService.updateUserStatus(admin.id(), id, request);
        return ApiResponse.success(null);
    }
}
