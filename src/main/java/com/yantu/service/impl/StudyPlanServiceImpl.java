package com.yantu.service.impl;

import com.yantu.dao.StudyPlanDao;
import com.yantu.dao.impl.StudyPlanDaoImpl;
import com.yantu.dto.PageResult;
import com.yantu.entity.StudyPlan;
import com.yantu.exception.NotFoundException;
import com.yantu.exception.ValidationException;
import com.yantu.service.StudyPlanService;
import com.yantu.util.DateTimeUtil;
import com.yantu.util.ValidationUtil;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

public class StudyPlanServiceImpl implements StudyPlanService {
    private static final Set<String> ALLOWED_STATUSES = Set.of("ACTIVE", "PAUSED", "COMPLETED");

    private final StudyPlanDao studyPlanDao;
    private final Supplier<LocalDate> todaySupplier;

    public StudyPlanServiceImpl() {
        this(new StudyPlanDaoImpl(), DateTimeUtil::today);
    }

    public StudyPlanServiceImpl(StudyPlanDao studyPlanDao, Supplier<LocalDate> todaySupplier) {
        this.studyPlanDao = studyPlanDao;
        this.todaySupplier = todaySupplier;
    }

    @Override
    public PageResult<StudyPlan> listPlans(Long userId, int page, int size, String status, String subject) {
        validateOptionalStatus(status);
        PageResult<StudyPlan> result = studyPlanDao.findPage(userId, page, size, status, subject);
        for (StudyPlan plan : result.getItems()) {
            plan.setProgressPercent(calculateProgressPercent(userId, plan));
        }
        return result;
    }

    @Override
    public StudyPlan getPlan(Long userId, Long id) {
        StudyPlan plan = studyPlanDao.findByIdAndUserId(id, userId);
        if (plan == null) {
            throw new NotFoundException("学习计划不存在");
        }
        plan.setProgressPercent(calculateProgressPercent(userId, plan));
        return plan;
    }

    @Override
    public long createPlan(
            Long userId,
            String planName,
            String subject,
            int targetMinutesPerDay,
            LocalDate startDate,
            LocalDate targetDate,
            String remark) {
        StudyPlan plan = buildPlan(userId, null, planName, subject, targetMinutesPerDay, startDate, targetDate, remark);
        plan.setStatus("ACTIVE");
        return studyPlanDao.insert(plan);
    }

    @Override
    public void updatePlan(
            Long userId,
            Long id,
            String planName,
            String subject,
            int targetMinutesPerDay,
            LocalDate startDate,
            LocalDate targetDate,
            String remark) {
        ensureOwnedPlan(userId, id);
        StudyPlan plan = buildPlan(userId, id, planName, subject, targetMinutesPerDay, startDate, targetDate, remark);
        if (!studyPlanDao.update(plan)) {
            throw new NotFoundException("学习计划不存在");
        }
    }

    @Override
    public void deletePlan(Long userId, Long id) {
        ensureOwnedPlan(userId, id);
        if (!studyPlanDao.deleteByIdAndUserId(id, userId)) {
            throw new NotFoundException("学习计划不存在");
        }
    }

    @Override
    public void updateStatus(Long userId, Long id, String status) {
        validateRequiredStatus(status);
        ensureOwnedPlan(userId, id);
        if (!studyPlanDao.updateStatus(id, userId, status.trim())) {
            throw new NotFoundException("学习计划不存在");
        }
    }

    @Override
    public int calculateProgressPercent(Long userId, StudyPlan plan) {
        LocalDate today = todaySupplier.get();
        if (today.isBefore(plan.getStartDate())) {
            return 0;
        }
        LocalDate endDate = today.isAfter(plan.getTargetDate()) ? plan.getTargetDate() : today;
        long elapsedDays = ChronoUnit.DAYS.between(plan.getStartDate(), endDate) + 1;
        long targetMinutes = elapsedDays * plan.getTargetMinutesPerDay();
        if (targetMinutes <= 0) {
            return 0;
        }
        int actualMinutes = studyPlanDao.sumCompletedMinutes(userId, plan.getId(), plan.getStartDate(), endDate);
        int percent = (int) Math.floor(actualMinutes * 100.0 / targetMinutes);
        return Math.min(percent, 100);
    }

    @Override
    public List<StudyPlan> listActivePlans(Long userId) {
        return studyPlanDao.findActivePlansByUserId(userId);
    }

    private void ensureOwnedPlan(Long userId, Long id) {
        if (studyPlanDao.findByIdAndUserId(id, userId) == null) {
            throw new NotFoundException("学习计划不存在");
        }
    }

    private StudyPlan buildPlan(
            Long userId,
            Long id,
            String planName,
            String subject,
            int targetMinutesPerDay,
            LocalDate startDate,
            LocalDate targetDate,
            String remark) {
        ValidationUtil.validateRequiredLength(planName, "计划名称", 1, 100);
        ValidationUtil.validateRequiredLength(subject, "科目", 1, 30);
        ValidationUtil.validatePlanMinutes(targetMinutesPerDay);
        if (startDate == null) {
            throw new ValidationException("开始日期不能为空");
        }
        if (targetDate == null) {
            throw new ValidationException("目标日期不能为空");
        }
        if (startDate.isAfter(targetDate)) {
            throw new ValidationException("开始日期不能晚于目标日期");
        }
        StudyPlan plan = new StudyPlan();
        plan.setId(id);
        plan.setUserId(userId);
        plan.setPlanName(planName.trim());
        plan.setSubject(subject.trim());
        plan.setTargetMinutesPerDay(targetMinutesPerDay);
        plan.setStartDate(startDate);
        plan.setTargetDate(targetDate);
        plan.setRemark(remark == null || remark.isBlank() ? null : remark.trim());
        return plan;
    }

    private void validateOptionalStatus(String status) {
        if (status != null && !status.isBlank()) {
            validateRequiredStatus(status);
        }
    }

    private void validateRequiredStatus(String status) {
        if (status == null || !ALLOWED_STATUSES.contains(status.trim())) {
            throw new ValidationException("计划状态不正确");
        }
    }
}
