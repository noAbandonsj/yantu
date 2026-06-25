package com.yantu.dao;

import com.yantu.entity.StudyPlan;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface StatisticsDao {
    int sumCompletedMinutes(Long userId, LocalDateTime startInclusive, LocalDateTime endExclusive);

    Map<LocalDate, Integer> sumCompletedMinutesByDate(Long userId, LocalDate startDate, LocalDate endDate);

    Map<String, Integer> sumCompletedMinutesBySubject(
            Long userId, LocalDateTime startInclusive, LocalDateTime endExclusive);

    List<LocalDate> findCheckinDates(Long userId, LocalDate startDate, LocalDate endDate);

    List<StudyPlan> findPlansByUserId(Long userId);

    int sumPlanCompletedMinutes(Long userId, Long planId, LocalDate startDate, LocalDate endDate);
}
