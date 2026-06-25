package com.yantu.servlet.study;

import com.yantu.entity.StudyRecord;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

final class StudyRecordResponseUtil {
    private StudyRecordResponseUtil() {
    }

    static Map<String, Object> toTimerData(StudyRecord record, LocalDateTime serverTime) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", record.getId());
        data.put("planId", record.getPlanId());
        data.put("subject", record.getSubject());
        data.put("status", record.getStatus());
        data.put("plannedMinutes", record.getPlannedMinutes());
        data.put("startTime", record.getStartTime() == null ? null : record.getStartTime().toString());
        data.put("endTime", record.getEndTime() == null ? null : record.getEndTime().toString());
        data.put("durationMinutes", record.getDurationMinutes());
        data.put("serverTime", serverTime.toString());
        data.put("remainingSeconds", remainingSeconds(record, serverTime));
        return data;
    }

    private static long remainingSeconds(StudyRecord record, LocalDateTime serverTime) {
        if (record.getStartTime() == null || record.getPlannedMinutes() == null) {
            return 0;
        }
        long plannedSeconds = record.getPlannedMinutes() * 60L;
        long elapsedSeconds = Math.max(0L, Duration.between(record.getStartTime(), serverTime).getSeconds());
        return Math.max(0L, plannedSeconds - elapsedSeconds);
    }
}
