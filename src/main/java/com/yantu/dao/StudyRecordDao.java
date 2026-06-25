package com.yantu.dao;

import com.yantu.entity.StudyRecord;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface StudyRecordDao {
    void lockUserForUpdate(Connection conn, Long userId);

    int cancelStaleRunningRecords(Connection conn, Long userId, LocalDateTime beforeTime, LocalDateTime cancelledAt);

    StudyRecord findRunningByUserIdForUpdate(Connection conn, Long userId);

    StudyRecord findRunningByUserId(Long userId);

    long insert(Connection conn, StudyRecord record);

    boolean completeRunning(Connection conn, Long id, Long userId, LocalDateTime endTime, int durationMinutes);

    boolean cancelRunning(Connection conn, Long id, Long userId, LocalDateTime endTime, int durationMinutes);

    long insertManual(StudyRecord record);

    int sumCompletedMinutes(Long userId, LocalDateTime startInclusive, LocalDateTime endExclusive);

    List<StudyRecord> findRecentByUserId(Long userId, int limit);

    List<LocalDate> findCompletedRecordDates(Long userId, LocalDate startDate, LocalDate endDate);
}
