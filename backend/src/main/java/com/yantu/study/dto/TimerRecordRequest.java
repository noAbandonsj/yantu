package com.yantu.study.dto;

import jakarta.validation.constraints.NotNull;

public record TimerRecordRequest(@NotNull Long recordId) {
}
