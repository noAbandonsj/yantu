package com.yantu.service.impl;

import com.yantu.dao.StudyPlanDao;
import com.yantu.dao.StudyRecordDao;
import com.yantu.dao.impl.StudyPlanDaoImpl;
import com.yantu.dao.impl.StudyRecordDaoImpl;
import com.yantu.entity.StudyRecord;
import com.yantu.exception.BusinessException;
import com.yantu.exception.NotFoundException;
import com.yantu.exception.ValidationException;
import com.yantu.service.StudyTimerService;
import com.yantu.tx.JdbcTransactionExecutor;
import com.yantu.tx.TransactionExecutor;
import com.yantu.util.DateTimeUtil;
import com.yantu.util.ValidationUtil;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.function.Supplier;

public class StudyTimerServiceImpl implements StudyTimerService {
    private static final long STALE_RUNNING_HOURS = 24;

    private final StudyRecordDao studyRecordDao;
    private final StudyPlanDao studyPlanDao;
    private final Supplier<LocalDateTime> nowSupplier;
    private final TransactionExecutor transactionExecutor;

    public StudyTimerServiceImpl() {
        this(new StudyRecordDaoImpl(), new StudyPlanDaoImpl(), DateTimeUtil::now, new JdbcTransactionExecutor());
    }

    public StudyTimerServiceImpl(
            StudyRecordDao studyRecordDao,
            Supplier<LocalDateTime> nowSupplier,
            TransactionExecutor transactionExecutor) {
        this(studyRecordDao, null, nowSupplier, transactionExecutor);
    }

    public StudyTimerServiceImpl(
            StudyRecordDao studyRecordDao,
            StudyPlanDao studyPlanDao,
            Supplier<LocalDateTime> nowSupplier,
            TransactionExecutor transactionExecutor) {
        this.studyRecordDao = studyRecordDao;
        this.studyPlanDao = studyPlanDao;
        this.nowSupplier = nowSupplier;
        this.transactionExecutor = transactionExecutor;
    }

    @Override
    public StudyRecord startPomodoro(Long userId, Long planId, String subject, int plannedMinutes) {
        validateSubject(subject);
        ValidationUtil.validateTimerMinutes(plannedMinutes);
        validatePlanOwnership(userId, planId);
        LocalDateTime now = nowSupplier.get();
        return transactionExecutor.execute(conn -> {
            studyRecordDao.lockUserForUpdate(conn, userId);
            cancelStaleRunningRecords(conn, userId, now);
            StudyRecord running = studyRecordDao.findRunningByUserIdForUpdate(conn, userId);
            if (running != null) {
                throw new BusinessException("RUNNING_RECORD_EXISTS", "已有正在进行的番茄钟", 409);
            }
            StudyRecord record = new StudyRecord();
            record.setUserId(userId);
            record.setPlanId(planId);
            record.setSubject(subject.trim());
            record.setRecordType("POMODORO");
            record.setStatus("RUNNING");
            record.setPlannedMinutes(plannedMinutes);
            record.setStartTime(now);
            record.setDurationMinutes(null);
            long id = studyRecordDao.insert(conn, record);
            record.setId(id);
            return record;
        });
    }

    @Override
    public StudyRecord getRunningRecord(Long userId) {
        LocalDateTime now = nowSupplier.get();
        return transactionExecutor.execute(conn -> {
            studyRecordDao.lockUserForUpdate(conn, userId);
            cancelStaleRunningRecords(conn, userId, now);
            return studyRecordDao.findRunningByUserIdForUpdate(conn, userId);
        });
    }

    @Override
    public StudyRecord completePomodoro(Long userId) {
        LocalDateTime now = nowSupplier.get();
        return transactionExecutor.execute(conn -> {
            studyRecordDao.lockUserForUpdate(conn, userId);
            cancelStaleRunningRecords(conn, userId, now);
            StudyRecord running = requireRunningRecord(conn, userId);
            int plannedMinutes = running.getPlannedMinutes() == null ? 0 : running.getPlannedMinutes();
            long elapsedMinutes = Duration.between(running.getStartTime(), now).toMinutes();
            if (elapsedMinutes < plannedMinutes) {
                throw new ValidationException("番茄钟尚未完成");
            }
            if (!studyRecordDao.completeRunning(conn, running.getId(), userId, now, plannedMinutes)) {
                throw new NotFoundException("运行中的番茄钟不存在");
            }
            running.setStatus("COMPLETED");
            running.setEndTime(now);
            running.setDurationMinutes(plannedMinutes);
            return running;
        });
    }

    @Override
    public void cancelPomodoro(Long userId) {
        LocalDateTime now = nowSupplier.get();
        transactionExecutor.execute(conn -> {
            studyRecordDao.lockUserForUpdate(conn, userId);
            StudyRecord running = requireRunningRecord(conn, userId);
            if (!studyRecordDao.cancelRunning(conn, running.getId(), userId, now, 0)) {
                throw new NotFoundException("运行中的番茄钟不存在");
            }
            return null;
        });
    }

    private StudyRecord requireRunningRecord(java.sql.Connection conn, Long userId) {
        StudyRecord running = studyRecordDao.findRunningByUserIdForUpdate(conn, userId);
        if (running == null) {
            throw new NotFoundException("没有正在进行的番茄钟");
        }
        return running;
    }

    private void cancelStaleRunningRecords(java.sql.Connection conn, Long userId, LocalDateTime now) {
        studyRecordDao.cancelStaleRunningRecords(conn, userId, now.minusHours(STALE_RUNNING_HOURS), now);
    }

    private void validatePlanOwnership(Long userId, Long planId) {
        if (planId == null || studyPlanDao == null) {
            return;
        }
        if (studyPlanDao.findByIdAndUserId(planId, userId) == null) {
            throw new NotFoundException("学习计划不存在");
        }
    }

    private void validateSubject(String subject) {
        ValidationUtil.validateRequiredLength(subject, "科目", 1, 30);
    }
}
