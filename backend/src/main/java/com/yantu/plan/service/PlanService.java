package com.yantu.plan.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yantu.common.api.PageResponse;
import com.yantu.common.exception.BusinessException;
import com.yantu.plan.dto.PlanRequest;
import com.yantu.plan.entity.StudyPlan;
import com.yantu.plan.mapper.StudyPlanMapper;
import com.yantu.plan.vo.PlanResponse;
import com.yantu.study.entity.StudyRecord;
import com.yantu.study.mapper.StudyRecordMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PlanService {
    private final StudyPlanMapper planMapper;
    private final StudyRecordMapper recordMapper;

    public PlanService(StudyPlanMapper planMapper, StudyRecordMapper recordMapper) {
        this.planMapper = planMapper;
        this.recordMapper = recordMapper;
    }

    public PageResponse<PlanResponse> list(Long userId, int page, int size, String status, String subject) {
        LambdaQueryWrapper<StudyPlan> wrapper = new LambdaQueryWrapper<StudyPlan>()
                .eq(StudyPlan::getUserId, userId)
                .eq(StringUtils.hasText(status), StudyPlan::getStatus, status)
                .eq(StringUtils.hasText(subject), StudyPlan::getSubject, subject)
                .orderByDesc(StudyPlan::getCreatedAt);
        Page<StudyPlan> result = planMapper.selectPage(Page.of(page, size), wrapper);
        Map<Long, MinuteSummary> minutes = minutesByPlan(userId, result.getRecords());
        return new PageResponse<>(
                result.getRecords().stream()
                        .map(plan -> toResponse(plan, minutes.getOrDefault(plan.getId(), MinuteSummary.empty())))
                        .toList(),
                result.getCurrent(),
                result.getSize(),
                result.getTotal()
        );
    }

    @Transactional
    public PlanResponse create(Long userId, PlanRequest request) {
        StudyPlan plan = new StudyPlan();
        fill(plan, request);
        plan.setUserId(userId);
        plan.setStatus("ACTIVE");
        LocalDate today = LocalDate.now();
        plan.setStartDate(today);
        plan.setTargetDate(today);
        planMapper.insert(plan);
        return toResponse(plan, MinuteSummary.empty());
    }

    @Transactional
    public PlanResponse update(Long userId, Long planId, PlanRequest request) {
        StudyPlan plan = requireOwned(userId, planId);
        fill(plan, request);
        planMapper.updateById(plan);
        return toResponse(plan, minutesForPlan(userId, plan));
    }

    @Transactional
    public void delete(Long userId, Long planId) {
        StudyPlan plan = requireOwned(userId, planId);
        planMapper.deleteById(plan.getId());
    }

    private StudyPlan requireOwned(Long userId, Long planId) {
        StudyPlan plan = planMapper.selectOne(new LambdaQueryWrapper<StudyPlan>()
                .eq(StudyPlan::getId, planId)
                .eq(StudyPlan::getUserId, userId));
        if (plan == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "计划不存在");
        }
        return plan;
    }

    private void fill(StudyPlan plan, PlanRequest request) {
        plan.setTitle(request.title());
        plan.setSubject(request.subject());
        plan.setDailyTargetMinutes(request.dailyTargetMinutes());
        plan.setRemark(request.remark());
    }

    private Map<Long, MinuteSummary> minutesByPlan(Long userId, List<StudyPlan> plans) {
        if (plans.isEmpty()) {
            return Map.of();
        }
        List<Long> planIds = plans.stream().map(StudyPlan::getId).toList();
        Map<Long, MinuteSummary> result = new HashMap<>();
        for (StudyRecord record : recordMapper.selectList(new LambdaQueryWrapper<StudyRecord>()
                .eq(StudyRecord::getUserId, userId)
                .eq(StudyRecord::getStatus, "COMPLETED")
                .in(StudyRecord::getPlanId, planIds))) {
            int minutes = record.getDurationMinutes() == null ? 0 : record.getDurationMinutes();
            result.computeIfAbsent(record.getPlanId(), ignored -> new MinuteSummary())
                    .add(record.getStudyDate(), minutes);
        }
        return result;
    }

    private MinuteSummary minutesForPlan(Long userId, StudyPlan plan) {
        return minutesByPlan(userId, List.of(plan)).getOrDefault(plan.getId(), MinuteSummary.empty());
    }

    private int progressPercent(StudyPlan plan, int todayCompletedMinutes) {
        int targetMinutes = targetMinutes(plan);
        if (targetMinutes <= 0) {
            return 0;
        }
        return Math.min(100, (int) Math.floor(todayCompletedMinutes * 100.0 / targetMinutes));
    }

    private String todayStatus(StudyPlan plan, MinuteSummary minutes) {
        int targetMinutes = targetMinutes(plan);
        if (targetMinutes <= 0) {
            return "IN_PROGRESS";
        }
        return minutes.minutesOn(LocalDate.now()) >= targetMinutes ? "COMPLETED" : "IN_PROGRESS";
    }

    private int streakDays(StudyPlan plan, MinuteSummary minutes) {
        int targetMinutes = targetMinutes(plan);
        if (targetMinutes <= 0) {
            return 0;
        }
        LocalDate today = LocalDate.now();
        LocalDate cursor = minutes.minutesOn(today) >= targetMinutes ? today : today.minusDays(1);
        int streak = 0;
        while (minutes.minutesOn(cursor) >= targetMinutes) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private int targetMinutes(StudyPlan plan) {
        return plan.getDailyTargetMinutes() == null ? 0 : plan.getDailyTargetMinutes();
    }

    private PlanResponse toResponse(StudyPlan plan, MinuteSummary minutes) {
        int todayCompletedMinutes = minutes.minutesOn(LocalDate.now());
        return new PlanResponse(plan.getId(), plan.getTitle(), plan.getSubject(), plan.getDailyTargetMinutes(),
                plan.getStatus(), todayStatus(plan, minutes), plan.getRemark(), minutes.completedMinutes,
                todayCompletedMinutes, progressPercent(plan, todayCompletedMinutes), streakDays(plan, minutes));
    }

    private static final class MinuteSummary {
        private int completedMinutes;
        private final Map<LocalDate, Integer> minutesByDate = new HashMap<>();

        private static MinuteSummary empty() {
            return new MinuteSummary();
        }

        private int minutesOn(LocalDate date) {
            return minutesByDate.getOrDefault(date, 0);
        }

        private void add(LocalDate date, int minutes) {
            completedMinutes += minutes;
            if (date != null) {
                minutesByDate.merge(date, minutes, Integer::sum);
            }
        }
    }
}
