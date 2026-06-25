package com.yantu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.yantu.dao.StudyRecordDao;
import com.yantu.entity.StudyRecord;
import com.yantu.exception.BusinessException;
import com.yantu.exception.ValidationException;
import com.yantu.service.impl.StudyTimerServiceImpl;
import com.yantu.tx.TransactionCallback;
import com.yantu.tx.TransactionExecutor;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class StudyTimerServiceTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 25, 9, 0);

    @Test
    void startCreatesOneRunningRecordForUser() {
        FakeStudyRecordDao dao = new FakeStudyRecordDao();
        StudyTimerService service = service(dao);

        StudyRecord record = service.startPomodoro(1L, null, "数学", 25);

        assertNotNull(record.getId());
        assertEquals(1L, record.getUserId());
        assertEquals("POMODORO", record.getRecordType());
        assertEquals("RUNNING", record.getStatus());
        assertEquals(NOW, record.getStartTime());
        assertEquals(25, record.getPlannedMinutes());
        assertTrue(dao.userLocked);
    }

    @Test
    void repeatedStartReturnsConflictWhenUserAlreadyHasRunningRecord() {
        FakeStudyRecordDao dao = new FakeStudyRecordDao();
        dao.runningRecord = runningRecord(7L, 1L, NOW.minusMinutes(5), 25);
        StudyTimerService service = service(dao);

        assertThrows(BusinessException.class, () -> service.startPomodoro(1L, null, "数学", 25));

        assertTrue(dao.insertedRecords.isEmpty());
    }

    @Test
    void completeBeforeAllowedTimeFails() {
        FakeStudyRecordDao dao = new FakeStudyRecordDao();
        dao.runningRecord = runningRecord(7L, 1L, NOW.minusMinutes(20), 25);
        StudyTimerService service = service(dao);

        assertThrows(ValidationException.class, () -> service.completePomodoro(1L));

        assertFalse(dao.completed);
    }

    @Test
    void cancelDoesNotAddDuration() {
        FakeStudyRecordDao dao = new FakeStudyRecordDao();
        dao.runningRecord = runningRecord(7L, 1L, NOW.minusMinutes(10), 25);
        StudyTimerService service = service(dao);

        service.cancelPomodoro(1L);

        assertTrue(dao.cancelled);
        assertEquals(0, dao.cancelledDurationMinutes);
        assertNull(dao.runningRecord);
    }

    @Test
    void staleRunningRecordOlderThan24HoursIsCancelledBeforeStart() {
        FakeStudyRecordDao dao = new FakeStudyRecordDao();
        dao.runningRecord = runningRecord(7L, 1L, NOW.minusHours(25), 25);
        StudyTimerService service = service(dao);

        StudyRecord record = service.startPomodoro(1L, null, "英语", 30);

        assertEquals(7L, dao.staleCancelledIds.get(0));
        assertEquals("RUNNING", record.getStatus());
        assertEquals("英语", record.getSubject());
    }

    private StudyTimerService service(FakeStudyRecordDao dao) {
        TransactionExecutor executor = new TransactionExecutor() {
            @Override
            public <T> T execute(TransactionCallback<T> callback) {
                try {
                    return callback.execute(null);
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new StudyTimerServiceImpl(dao, () -> NOW, executor);
    }

    private static StudyRecord runningRecord(Long id, Long userId, LocalDateTime startTime, int plannedMinutes) {
        StudyRecord record = new StudyRecord();
        record.setId(id);
        record.setUserId(userId);
        record.setSubject("数学");
        record.setRecordType("POMODORO");
        record.setStatus("RUNNING");
        record.setPlannedMinutes(plannedMinutes);
        record.setStartTime(startTime);
        return record;
    }

    private static final class FakeStudyRecordDao implements StudyRecordDao {
        private final List<StudyRecord> insertedRecords = new ArrayList<>();
        private final List<Long> staleCancelledIds = new ArrayList<>();
        private StudyRecord runningRecord;
        private boolean userLocked;
        private boolean completed;
        private boolean cancelled;
        private int cancelledDurationMinutes = -1;
        private long nextId = 100L;

        @Override
        public void lockUserForUpdate(Connection conn, Long userId) {
            userLocked = true;
        }

        @Override
        public int cancelStaleRunningRecords(
                Connection conn, Long userId, LocalDateTime beforeTime, LocalDateTime cancelledAt) {
            if (runningRecord != null && runningRecord.getStartTime().isBefore(beforeTime)) {
                staleCancelledIds.add(runningRecord.getId());
                runningRecord.setStatus("CANCELLED");
                runningRecord.setEndTime(cancelledAt);
                runningRecord.setDurationMinutes(0);
                runningRecord = null;
                return 1;
            }
            return 0;
        }

        @Override
        public StudyRecord findRunningByUserIdForUpdate(Connection conn, Long userId) {
            return runningRecord;
        }

        @Override
        public StudyRecord findRunningByUserId(Long userId) {
            return runningRecord;
        }

        @Override
        public long insert(Connection conn, StudyRecord record) {
            record.setId(nextId++);
            insertedRecords.add(record);
            runningRecord = record;
            return record.getId();
        }

        @Override
        public boolean completeRunning(
                Connection conn, Long id, Long userId, LocalDateTime endTime, int durationMinutes) {
            completed = true;
            runningRecord.setStatus("COMPLETED");
            runningRecord.setEndTime(endTime);
            runningRecord.setDurationMinutes(durationMinutes);
            runningRecord = null;
            return true;
        }

        @Override
        public boolean cancelRunning(
                Connection conn, Long id, Long userId, LocalDateTime endTime, int durationMinutes) {
            cancelled = true;
            cancelledDurationMinutes = durationMinutes;
            runningRecord.setStatus("CANCELLED");
            runningRecord.setEndTime(endTime);
            runningRecord.setDurationMinutes(durationMinutes);
            runningRecord = null;
            return true;
        }

        @Override
        public long insertManual(StudyRecord record) {
            record.setId(nextId++);
            insertedRecords.add(record);
            return record.getId();
        }

        @Override
        public int sumCompletedMinutes(Long userId, LocalDateTime startInclusive, LocalDateTime endExclusive) {
            return 0;
        }

        @Override
        public List<StudyRecord> findRecentByUserId(Long userId, int limit) {
            return Collections.emptyList();
        }

        @Override
        public List<LocalDate> findCompletedRecordDates(Long userId, LocalDate startDate, LocalDate endDate) {
            return Collections.emptyList();
        }
    }
}
