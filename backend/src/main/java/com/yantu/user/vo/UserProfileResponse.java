package com.yantu.user.vo;

public record UserProfileResponse(Long id, String username, String nickname, String email, String avatar, String role, String status) {
}
