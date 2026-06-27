package com.yantu.statistics.vo;

public record PlanProgressResponse(Long planId, String title, String subject,
                                   int completedMinutes, int todayCompletedMinutes,
                                   int progressPercent) {
}
