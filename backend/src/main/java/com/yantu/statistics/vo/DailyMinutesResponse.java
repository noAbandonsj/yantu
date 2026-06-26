package com.yantu.statistics.vo;

import java.time.LocalDate;

public record DailyMinutesResponse(LocalDate date, int minutes) {
}
