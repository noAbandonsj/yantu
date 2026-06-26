package com.yantu.plan.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yantu.common.api.PageResponse;
import com.yantu.common.exception.BusinessException;
import com.yantu.plan.dto.PlanRequest;
import com.yantu.plan.dto.PlanStatusRequest;
import com.yantu.plan.entity.StudyPlan;
import com.yantu.plan.mapper.StudyPlanMapper;
import com.yantu.plan.vo.PlanResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class PlanService {
    private final StudyPlanMapper planMapper;

    public PlanService(StudyPlanMapper planMapper) {
        this.planMapper = planMapper;
    }

    public PageResponse<PlanResponse> list(Long userId, int page, int size, String status, String subject) {
        LambdaQueryWrapper<StudyPlan> wrapper = new LambdaQueryWrapper<StudyPlan>()
                .eq(StudyPlan::getUserId, userId)
                .eq(StringUtils.hasText(status), StudyPlan::getStatus, status)
                .eq(StringUtils.hasText(subject), StudyPlan::getSubject, subject)
                .orderByDesc(StudyPlan::getCreatedAt);
        Page<StudyPlan> result = planMapper.selectPage(Page.of(page, size), wrapper);
        return new PageResponse<>(
                result.getRecords().stream().map(this::toResponse).toList(),
                result.getCurrent(),
                result.getSize(),
                result.getTotal()
        );
    }

    @Transactional
    public PlanResponse create(Long userId, PlanRequest request) {
        validateDates(request);
        StudyPlan plan = new StudyPlan();
        fill(plan, request);
        plan.setUserId(userId);
        plan.setStatus("ACTIVE");
        planMapper.insert(plan);
        return toResponse(plan);
    }

    @Transactional
    public PlanResponse update(Long userId, Long planId, PlanRequest request) {
        validateDates(request);
        StudyPlan plan = requireOwned(userId, planId);
        fill(plan, request);
        planMapper.updateById(plan);
        return toResponse(plan);
    }

    @Transactional
    public void delete(Long userId, Long planId) {
        StudyPlan plan = requireOwned(userId, planId);
        planMapper.deleteById(plan.getId());
    }

    @Transactional
    public PlanResponse updateStatus(Long userId, Long planId, PlanStatusRequest request) {
        StudyPlan plan = requireOwned(userId, planId);
        plan.setStatus(request.status());
        planMapper.updateById(plan);
        return toResponse(plan);
    }

    private void validateDates(PlanRequest request) {
        if (request.startDate().isAfter(request.targetDate())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "开始日期不能晚于目标日期");
        }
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
        plan.setStartDate(request.startDate());
        plan.setTargetDate(request.targetDate());
        plan.setRemark(request.remark());
    }

    private PlanResponse toResponse(StudyPlan plan) {
        return new PlanResponse(plan.getId(), plan.getTitle(), plan.getSubject(), plan.getDailyTargetMinutes(),
                plan.getStartDate(), plan.getTargetDate(), plan.getStatus(), plan.getRemark());
    }
}
