package com.yantu.study.vo;

import java.time.LocalDateTime;

public record StudyRecordResponse(Long id, Long planId, String subject, Integer plannedMinutes,
                                  LocalDateTime startTime, LocalDateTime endTime, Integer durationMinutes,
                                  LocalDateTime pausedAt, Integer pausedSeconds,
                                  LocalDateTime serverTime, String status) {
}
