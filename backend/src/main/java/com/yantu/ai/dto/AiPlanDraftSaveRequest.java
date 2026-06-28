package com.yantu.ai.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AiPlanDraftSaveRequest(
        @NotNull Long conversationId,
        @NotNull Long assistantMessageId,
        @NotEmpty List<@Valid PlanDraft> plans
) {
    public record PlanDraft(
            @NotBlank @Size(max = 100) String title,
            @NotBlank @Size(max = 30) String subject,
            @NotNull @Min(1) @Max(1440) Integer dailyTargetMinutes,
            @Size(max = 500) String remark
    ) {
    }
}
