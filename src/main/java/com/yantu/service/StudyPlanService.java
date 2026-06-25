package com.yantu.service;

import com.yantu.dto.PageResult;
import com.yantu.entity.StudyPlan;
import java.time.LocalDate;
import java.util.List;

public interface StudyPlanService {
    PageResult<StudyPlan> listPlans(Long userId, int page, int size, String status, String subject);

    StudyPlan getPlan(Long userId, Long id);

    long createPlan(
            Long userId,
            String planName,
            String subject,
            int targetMinutesPerDay,
            LocalDate startDate,
            LocalDate targetDate,
            String remark);

    void updatePlan(
            Long userId,
            Long id,
            String planName,
            String subject,
            int targetMinutesPerDay,
            LocalDate startDate,
            LocalDate targetDate,
            String remark);

    void deletePlan(Long userId, Long id);

    void updateStatus(Long userId, Long id, String status);

    int calculateProgressPercent(Long userId, StudyPlan plan);

    List<StudyPlan> listActivePlans(Long userId);
}
