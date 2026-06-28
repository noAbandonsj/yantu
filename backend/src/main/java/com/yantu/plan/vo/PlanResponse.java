package com.yantu.plan.vo;

public record PlanResponse(Long id, String title, String subject, Integer dailyTargetMinutes,
                           String status, String todayStatus, String remark, Integer completedMinutes,
                           Integer todayCompletedMinutes, Integer progressPercent, Integer streakDays) {
}
