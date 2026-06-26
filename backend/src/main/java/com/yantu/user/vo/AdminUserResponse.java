package com.yantu.user.vo;

import java.time.LocalDateTime;

public record AdminUserResponse(Long id, String username, String nickname, String email, String avatar,
                                String role, String status, LocalDateTime lastLoginAt, LocalDateTime createdAt) {
}
