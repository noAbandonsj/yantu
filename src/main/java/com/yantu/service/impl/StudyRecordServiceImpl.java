package com.yantu.service.impl;

import com.yantu.dao.StudyPlanDao;
import com.yantu.dao.StudyRecordDao;
import com.yantu.dao.impl.StudyPlanDaoImpl;
import com.yantu.dao.impl.StudyRecordDaoImpl;
import com.yantu.entity.StudyRecord;
import com.yantu.exception.NotFoundException;
import com.yantu.exception.ValidationException;
import com.yantu.service.StudyRecordService;
import com.yantu.util.DateTimeUtil;
import com.yantu.util.ValidationUtil;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.function.Supplier;

public class StudyRecordServiceImpl implements StudyRecordService {
    private final StudyRecordDao studyRecordDao;
    private final StudyPlanDao studyPlanDao;
    private final Supplier<LocalDate> todaySupplier;

    public StudyRecordServiceImpl() {
        this(new StudyRecordDaoImpl(), new StudyPlanDaoImpl(), DateTimeUtil::today);
    }

    public StudyRecordServiceImpl(
            StudyRecordDao studyRecordDao, StudyPlanDao studyPlanDao, Supplier<LocalDate> todaySupplier) {
        this.studyRecordDao = studyRecordDao;
        this.studyPlanDao = studyPlanDao;
        this.todaySupplier = todaySupplier;
    }

    @Override
    public long createManualRecord(
            Long userId, Long planId, String subject, LocalDate studyDate, int durationMinutes, String note) {
        validatePlanOwnership(userId, planId);
        ValidationUtil.validateRequiredLength(subject, "科目", 1, 30);
        ValidationUtil.validateManualRecordMinutes(durationMinutes);
        if (studyDate == null) {
            throw new ValidationException("学习日期不能为空");
        }
        if (studyDate.isAfter(todaySupplier.get())) {
            throw new ValidationException("学习日期不能晚于今天");
        }
        LocalDateTime startTime = studyDate.atStartOfDay();
        StudyRecord record = new StudyRecord();
        record.setUserId(userId);
        record.setPlanId(planId);
        record.setSubject(subject.trim());
        record.setRecordType("MANUAL");
        record.setStatus("COMPLETED");
        record.setStartTime(startTime);
        record.setEndTime(startTime.plusMinutes(durationMinutes));
        record.setDurationMinutes(durationMinutes);
        record.setNote(note == null || note.isBlank() ? null : note.trim());
        return studyRecordDao.insertManual(record);
    }

    @Override
    public int getTodayMinutes(Long userId) {
        LocalDate today = todaySupplier.get();
        return studyRecordDao.sumCompletedMinutes(userId, today.atStartOfDay(), today.plusDays(1).atStartOfDay());
    }

    @Override
    public int getWeekMinutes(Long userId) {
        LocalDate today = todaySupplier.get();
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return studyRecordDao.sumCompletedMinutes(userId, monday.atStartOfDay(), today.plusDays(1).atStartOfDay());
    }

    @Override
    public List<StudyRecord> findRecentRecords(Long userId, int limit) {
        return studyRecordDao.findRecentByUserId(userId, limit);
    }

    @Override
    public List<LocalDate> findRecentCompletedDates(Long userId, int days) {
        LocalDate today = todaySupplier.get();
        return studyRecordDao.findCompletedRecordDates(userId, today.minusDays(days - 1L), today);
    }

    private void validatePlanOwnership(Long userId, Long planId) {
        if (planId == null) {
            return;
        }
        if (studyPlanDao.findByIdAndUserId(planId, userId) == null) {
            throw new NotFoundException("学习计划不存在");
        }
    }
}
