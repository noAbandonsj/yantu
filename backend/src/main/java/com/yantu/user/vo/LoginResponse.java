package com.yantu.user.vo;

public record LoginResponse(String accessToken, Long userId, String username, String nickname, String role) {
}
