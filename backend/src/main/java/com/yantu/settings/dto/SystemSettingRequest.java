package com.yantu.settings.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SystemSettingRequest(
        @NotEmpty List<@NotBlank @Size(max = 30) String> subjects,
        @Size(max = 30) String defaultSubject,
        @NotBlank @Size(max = 50) String musicId,
        @NotNull Boolean musicEnabled,
        @NotNull @Min(1) @Max(180) Integer defaultPomodoroMinutes,
        @NotBlank @Size(max = 30) String theme,
        @Size(max = 30) String aiWrongQuestionSaveMode
) {
}
