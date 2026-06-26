package com.yantu.study.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record TimerStartRequest(Long planId, @NotBlank String subject, @Min(1) @Max(180) Integer plannedMinutes) {
}
