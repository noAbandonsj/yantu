package com.yantu.dao;

import com.yantu.dto.PageResult;
import com.yantu.entity.StudyPlan;
import java.time.LocalDate;
import java.util.List;

public interface StudyPlanDao {
    PageResult<StudyPlan> findPage(Long userId, int page, int size, String status, String subject);

    StudyPlan findByIdAndUserId(Long id, Long userId);

    long insert(StudyPlan plan);

    boolean update(StudyPlan plan);

    boolean deleteByIdAndUserId(Long id, Long userId);

    boolean updateStatus(Long id, Long userId, String status);

    int sumCompletedMinutes(Long userId, Long planId, LocalDate startDate, LocalDate endDate);

    List<StudyPlan> findActivePlansByUserId(Long userId);
}
