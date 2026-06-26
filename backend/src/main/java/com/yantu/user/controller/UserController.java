package com.yantu.user.controller;

import com.yantu.common.api.ApiResponse;
import com.yantu.security.LoginUser;
import com.yantu.user.dto.ChangePasswordRequest;
import com.yantu.user.dto.UpdateProfileRequest;
import com.yantu.user.service.UserService;
import com.yantu.user.vo.UserProfileResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ApiResponse<UserProfileResponse> me(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(userService.getProfile(user.id()));
    }

    @PutMapping("/me")
    public ApiResponse<UserProfileResponse> update(@AuthenticationPrincipal LoginUser user,
                                                   @Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.success(userService.updateProfile(user.id(), request));
    }

    @PutMapping("/password")
    public ApiResponse<Void> password(@AuthenticationPrincipal LoginUser user,
                                      @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(user.id(), request);
        return ApiResponse.success(null);
    }
}
