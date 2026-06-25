package com.yantu.service.impl;

import com.yantu.dao.StatisticsDao;
import com.yantu.dao.impl.StatisticsDaoImpl;
import com.yantu.entity.StudyPlan;
import com.yantu.exception.ValidationException;
import com.yantu.service.StatisticsService;
import com.yantu.util.DateTimeUtil;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

public class StatisticsServiceImpl implements StatisticsService {
    private static final int MAX_RANGE_DAYS = 366;

    private final StatisticsDao statisticsDao;
    private final Supplier<LocalDate> todaySupplier;

    public StatisticsServiceImpl() {
        this(new StatisticsDaoImpl(), DateTimeUtil::today);
    }

    public StatisticsServiceImpl(StatisticsDao statisticsDao, Supplier<LocalDate> todaySupplier) {
        this.statisticsDao = statisticsDao;
        this.todaySupplier = todaySupplier;
    }

    @Override
    public Overview getOverview(Long userId) {
        LocalDate today = todaySupplier.get();
        int todayMinutes = statisticsDao.sumCompletedMinutes(
                userId, today.atStartOfDay(), today.plusDays(1).atStartOfDay());
        int weekMinutes = statisticsDao.sumCompletedMinutes(
                userId, startOfWeek(today).atStartOfDay(), today.plusDays(1).atStartOfDay());
        int monthMinutes = statisticsDao.sumCompletedMinutes(
                userId, today.withDayOfMonth(1).atStartOfDay(), today.plusDays(1).atStartOfDay());
        int continuousCheckinDays = countContinuousCheckins(userId, today);
        return new Overview(todayMinutes, weekMinutes, monthMinutes, continuousCheckinDays);
    }

    @Override
    public List<DailyMinutes> getDailyMinutes(Long userId, int days) {
        validateDays(days);
        LocalDate today = todaySupplier.get();
        LocalDate startDate = today.minusDays(days - 1L);
        Map<LocalDate, Integer> minutesByDate = statisticsDao.sumCompletedMinutesByDate(userId, startDate, today);
        List<DailyMinutes> result = new ArrayList<>();
        for (LocalDate date = startDate; !date.isAfter(today); date = date.plusDays(1)) {
            result.add(new DailyMinutes(date.toString(), minutesByDate.getOrDefault(date, 0)));
        }
        return result;
    }

    @Override
    public List<SubjectMinutes> getSubjectMinutes(Long userId, String range) {
        LocalDate today = todaySupplier.get();
        LocalDateTime start = resolveRangeStart(range, today);
        LocalDateTime end = today.plusDays(1).atStartOfDay();
        Map<String, Integer> minutesBySubject = statisticsDao.sumCompletedMinutesBySubject(userId, start, end);
        List<SubjectMinutes> result = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : minutesBySubject.entrySet()) {
            result.add(new SubjectMinutes(entry.getKey(), entry.getValue()));
        }
        return result;
    }

    @Override
    public List<CheckinDay> getCheckins(Long userId, int days) {
        validateDays(days);
        LocalDate today = todaySupplier.get();
        LocalDate startDate = today.minusDays(days - 1L);
        Set<LocalDate> dates = new HashSet<>(statisticsDao.findCheckinDates(userId, startDate, today));
        List<CheckinDay> result = new ArrayList<>();
        for (LocalDate date = startDate; !date.isAfter(today); date = date.plusDays(1)) {
            result.add(new CheckinDay(date.toString(), dates.contains(date)));
        }
        return result;
    }

    @Override
    public List<PlanProgress> getPlanProgress(Long userId) {
        LocalDate today = todaySupplier.get();
        List<PlanProgress> result = new ArrayList<>();
        for (StudyPlan plan : statisticsDao.findPlansByUserId(userId)) {
            result.add(toPlanProgress(userId, plan, today));
        }
        return result;
    }

    private int countContinuousCheckins(Long userId, LocalDate today) {
        LocalDate startDate = today.minusDays(MAX_RANGE_DAYS - 1L);
        Set<LocalDate> dates = new HashSet<>(statisticsDao.findCheckinDates(userId, startDate, today));
        LocalDate cursor = dates.contains(today) ? today : today.minusDays(1);
        int count = 0;
        while (dates.contains(cursor)) {
            count++;
            cursor = cursor.minusDays(1);
        }
        return count;
    }

    private PlanProgress toPlanProgress(Long userId, StudyPlan plan, LocalDate today) {
        int targetMinutes = 0;
        int actualMinutes = 0;
        int progressPercent = 0;
        if (!today.isBefore(plan.getStartDate())) {
            LocalDate endDate = today.isAfter(plan.getTargetDate()) ? plan.getTargetDate() : today;
            long elapsedDays = ChronoUnit.DAYS.between(plan.getStartDate(), endDate) + 1;
            targetMinutes = Math.toIntExact(elapsedDays * plan.getTargetMinutesPerDay());
            if (targetMinutes > 0) {
                actualMinutes = statisticsDao.sumPlanCompletedMinutes(userId, plan.getId(), plan.getStartDate(), endDate);
                progressPercent = Math.min((int) Math.floor(actualMinutes * 100.0 / targetMinutes), 100);
            }
        }
        return new PlanProgress(
                plan.getId(),
                plan.getPlanName(),
                plan.getSubject(),
                plan.getStatus(),
                plan.getStartDate().toString(),
                plan.getTargetDate().toString(),
                plan.getTargetMinutesPerDay(),
                targetMinutes,
                actualMinutes,
                progressPercent);
    }

    private LocalDateTime resolveRangeStart(String range, LocalDate today) {
        String normalized = range == null || range.isBlank() ? "month" : range.trim();
        return switch (normalized) {
            case "today" -> today.atStartOfDay();
            case "week" -> startOfWeek(today).atStartOfDay();
            case "month" -> today.withDayOfMonth(1).atStartOfDay();
            default -> throw new ValidationException("统计范围不正确");
        };
    }

    private LocalDate startOfWeek(LocalDate today) {
        return today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private void validateDays(int days) {
        if (days < 1 || days > MAX_RANGE_DAYS) {
            throw new ValidationException("统计天数范围为 1 到 366");
        }
    }
}
