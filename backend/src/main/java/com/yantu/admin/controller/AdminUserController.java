package com.yantu.admin.controller;

import com.yantu.common.api.ApiResponse;
import com.yantu.common.api.PageResponse;
import com.yantu.security.LoginUser;
import com.yantu.user.dto.AdminUserStatusRequest;
import com.yantu.user.service.UserService;
import com.yantu.user.vo.AdminUserResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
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

    @GetMapping
    public ApiResponse<PageResponse<AdminUserResponse>> list(@RequestParam(defaultValue = "1") int page,
                                                             @RequestParam(defaultValue = "10") int size,
                                                             @RequestParam(required = false) String keyword,
                                                             @RequestParam(required = false) String status) {
        return ApiResponse.success(userService.listAdmin(page, size, keyword, status));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<Void> status(@AuthenticationPrincipal LoginUser admin,
                                    @PathVariable Long id,
                                    @Valid @RequestBody AdminUserStatusRequest request) {
        userService.updateUserStatus(admin.id(), id, request);
        return ApiResponse.success(null);
    }
}
