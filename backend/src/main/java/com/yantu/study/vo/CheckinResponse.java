package com.yantu.study.vo;

import java.time.LocalDate;

/**
 * Recent checkin record. {@code studyMinutes} is the sum of completed study-record
 * durations for that day (the checkin row's own minutes column is vestigial), so the
 * frontend can show "今日学习 X 分钟" alongside the checkin.
 */
public record CheckinResponse(Long id, LocalDate checkinDate, Integer studyMinutes, String remark) {
}
