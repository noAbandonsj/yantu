package com.yantu.study.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ManualRecordRequest(Long planId, @NotBlank String subject, @NotNull LocalDate studyDate,
                                  @Min(1) @Max(720) Integer durationMinutes, @Size(max = 500) String remark) {
}
