package com.yantu.admin.vo;

public record AdminDashboardResponse(long userCount, long resourceCount, long pendingResourceCount, long totalStudyMinutes) {
}
