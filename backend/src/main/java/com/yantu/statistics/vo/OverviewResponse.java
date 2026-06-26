package com.yantu.statistics.vo;

public record OverviewResponse(int todayMinutes, int weekMinutes, int monthMinutes, long checkinStreak, boolean todayChecked) {
}
