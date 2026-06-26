package com.yantu.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9_]{4,30}$") String username,
        @NotBlank @Size(min = 8, max = 30) String password,
        @NotBlank @Size(min = 1, max = 50) String nickname,
        @Email String email
) {
}
