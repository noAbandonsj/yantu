package com.yantu.statistics.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantu.plan.entity.StudyPlan;
import com.yantu.plan.mapper.StudyPlanMapper;
import com.yantu.statistics.vo.DailyCheckinResponse;
import com.yantu.statistics.vo.DailyMinutesResponse;
import com.yantu.statistics.vo.OverviewResponse;
import com.yantu.statistics.vo.PlanProgressResponse;
import com.yantu.statistics.vo.SubjectMinutesResponse;
import com.yantu.study.entity.Checkin;
import com.yantu.study.entity.StudyRecord;
import com.yantu.study.mapper.CheckinMapper;
import com.yantu.study.mapper.StudyRecordMapper;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class StatisticsService {
    private final StudyRecordMapper recordMapper;
    private final CheckinMapper checkinMapper;
    private final StudyPlanMapper planMapper;

    public StatisticsService(StudyRecordMapper recordMapper, CheckinMapper checkinMapper, StudyPlanMapper planMapper) {
        this.recordMapper = recordMapper;
        this.checkinMapper = checkinMapper;
        this.planMapper = planMapper;
    }

    public OverviewResponse overview(Long userId) {
        LocalDate today = LocalDate.now();
        List<StudyRecord> records = completedRecordsSince(userId, today.withDayOfMonth(1));
        int todayMinutes = sumBetween(records, today, today);
        int weekMinutes = sumBetween(records, today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)), today);
        int monthMinutes = records.stream().mapToInt(this::minutes).sum();
        return new OverviewResponse(todayMinutes, weekMinutes, monthMinutes, checkinStreak(userId), todayChecked(userId));
    }

    public List<DailyMinutesResponse> daily(Long userId, int days) {
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(days - 1L);
        Map<LocalDate, Integer> minutesByDate = new HashMap<>();
        for (StudyRecord record : completedRecordsSince(userId, start)) {
            minutesByDate.merge(record.getStudyDate(), minutes(record), Integer::sum);
        }
        return start.datesUntil(end.plusDays(1))
                .map(date -> new DailyMinutesResponse(date, minutesByDate.getOrDefault(date, 0)))
                .toList();
    }

    public List<SubjectMinutesResponse> subjects(Long userId, String range) {
        LocalDate start = switch (range == null ? "month" : range) {
            case "today" -> LocalDate.now();
            case "week" -> LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            default -> LocalDate.now().withDayOfMonth(1);
        };
        Map<String, Integer> minutesBySubject = new HashMap<>();
        for (StudyRecord record : completedRecordsSince(userId, start)) {
            minutesBySubject.merge(record.getSubject(), minutes(record), Integer::sum);
        }
        return minutesBySubject.entrySet().stream()
                .map(entry -> new SubjectMinutesResponse(entry.getKey(), entry.getValue()))
                .toList();
    }

    public List<DailyCheckinResponse> checkins(Long userId, int days) {
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(days - 1L);
        List<Checkin> rows = checkinMapper.selectList(new LambdaQueryWrapper<Checkin>()
                .eq(Checkin::getUserId, userId)
                .ge(Checkin::getCheckinDate, start)
                .le(Checkin::getCheckinDate, end));
        Set<LocalDate> checkedDates = new HashSet<>(rows.stream().map(Checkin::getCheckinDate).toList());
        return start.datesUntil(end.plusDays(1))
                .map(date -> new DailyCheckinResponse(date, checkedDates.contains(date)))
                .toList();
    }

    public List<PlanProgressResponse> plans(Long userId) {
        List<StudyPlan> plans = planMapper.selectList(new LambdaQueryWrapper<StudyPlan>().eq(StudyPlan::getUserId, userId));
        if (plans.isEmpty()) {
            return List.of();
        }
        List<Long> planIds = plans.stream().map(StudyPlan::getId).toList();
        Map<Long, MinuteSummary> minutesByPlan = new HashMap<>();
        LocalDate today = LocalDate.now();
        for (StudyRecord record : recordMapper.selectList(new LambdaQueryWrapper<StudyRecord>()
                .eq(StudyRecord::getUserId, userId)
                .eq(StudyRecord::getStatus, "COMPLETED")
                .in(StudyRecord::getPlanId, planIds))) {
            minutesByPlan.computeIfAbsent(record.getPlanId(), ignored -> new MinuteSummary())
                    .add(minutes(record), today.equals(record.getStudyDate()));
        }
        return plans.stream()
                .map(plan -> {
                    MinuteSummary minutes = minutesByPlan.getOrDefault(plan.getId(), MinuteSummary.empty());
                    return new PlanProgressResponse(plan.getId(), plan.getTitle(), plan.getSubject(),
                            minutes.completedMinutes, minutes.todayCompletedMinutes,
                            progressPercent(plan, minutes.todayCompletedMinutes));
                })
                .toList();
    }

    private int progressPercent(StudyPlan plan, int todayCompletedMinutes) {
        int targetMinutes = plan.getDailyTargetMinutes();
        if (targetMinutes <= 0) {
            return 0;
        }
        return Math.min(100, (int) Math.floor(todayCompletedMinutes * 100.0 / targetMinutes));
    }

    private List<StudyRecord> completedRecordsSince(Long userId, LocalDate start) {
        return recordMapper.selectList(new LambdaQueryWrapper<StudyRecord>()
                .eq(StudyRecord::getUserId, userId)
                .eq(StudyRecord::getStatus, "COMPLETED")
                .ge(StudyRecord::getStudyDate, start));
    }

    private int sumBetween(List<StudyRecord> records, LocalDate start, LocalDate end) {
        return records.stream()
                .filter(record -> !record.getStudyDate().isBefore(start) && !record.getStudyDate().isAfter(end))
                .mapToInt(this::minutes)
                .sum();
    }

    private int minutes(StudyRecord record) {
        return record.getDurationMinutes() == null ? 0 : record.getDurationMinutes();
    }

    private static final class MinuteSummary {
        private int completedMinutes;
        private int todayCompletedMinutes;

        private static MinuteSummary empty() {
            return new MinuteSummary();
        }

        private void add(int minutes, boolean today) {
            completedMinutes += minutes;
            if (today) {
                todayCompletedMinutes += minutes;
            }
        }
    }

    private long checkinStreak(Long userId) {
        LocalDate today = LocalDate.now();
        List<Checkin> rows = checkinMapper.selectList(new LambdaQueryWrapper<Checkin>()
                .eq(Checkin::getUserId, userId)
                .ge(Checkin::getCheckinDate, today.minusDays(60))
                .le(Checkin::getCheckinDate, today));
        Set<LocalDate> dates = new HashSet<>(rows.stream().map(Checkin::getCheckinDate).toList());
        LocalDate cursor = dates.contains(today) ? today : today.minusDays(1);
        long streak = 0;
        while (dates.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private boolean todayChecked(Long userId) {
        return checkinMapper.exists(new LambdaQueryWrapper<Checkin>()
                .eq(Checkin::getUserId, userId)
                .eq(Checkin::getCheckinDate, LocalDate.now()));
    }
}
