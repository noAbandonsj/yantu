package com.yantu.plan.vo;

import java.time.LocalDate;

public record PlanResponse(Long id, String title, String subject, Integer dailyTargetMinutes,
                           LocalDate startDate, LocalDate targetDate, String status, String remark) {
}
