package com.yantu.plan.dto;

import jakarta.validation.constraints.Pattern;

public record PlanStatusRequest(@Pattern(regexp = "ACTIVE|PAUSED|COMPLETED") String status) {
}
