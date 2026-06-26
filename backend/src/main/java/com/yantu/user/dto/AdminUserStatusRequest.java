package com.yantu.user.dto;

import jakarta.validation.constraints.Pattern;

public record AdminUserStatusRequest(@Pattern(regexp = "ACTIVE|DISABLED") String status) {
}
