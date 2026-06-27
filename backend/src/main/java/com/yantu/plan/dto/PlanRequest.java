package com.yantu.plan.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PlanRequest(
        @NotBlank @Size(max = 100) String title,
        @NotBlank @Size(max = 30) String subject,
        @Min(1) @Max(1440) Integer dailyTargetMinutes,
        @Size(max = 500) String remark
) {
}
