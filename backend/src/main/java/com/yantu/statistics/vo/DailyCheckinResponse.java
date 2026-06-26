package com.yantu.statistics.vo;

import java.time.LocalDate;

public record DailyCheckinResponse(LocalDate date, boolean checked) {
}
