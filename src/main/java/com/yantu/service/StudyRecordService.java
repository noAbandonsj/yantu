package com.yantu.service;

import com.yantu.entity.StudyRecord;
import java.time.LocalDate;
import java.util.List;

public interface StudyRecordService {
    long createManualRecord(Long userId, Long planId, String subject, LocalDate studyDate, int durationMinutes, String note);

    int getTodayMinutes(Long userId);

    int getWeekMinutes(Long userId);

    List<StudyRecord> findRecentRecords(Long userId, int limit);

    List<LocalDate> findRecentCompletedDates(Long userId, int days);
}
