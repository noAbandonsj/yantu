package com.yantu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.yantu.dao.StatisticsDao;
import com.yantu.entity.StudyPlan;
import com.yantu.service.impl.StatisticsServiceImpl;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StatisticsServiceTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 6, 25);

    @Test
    void dailyMinutesFillMissingDatesWithZero() {
        FakeStatisticsDao dao = new FakeStatisticsDao();
        dao.dailyMinutes.put(LocalDate.of(2026, 6, 23), 40);
        dao.dailyMinutes.put(LocalDate.of(2026, 6, 25), 80);
        StatisticsService service = new StatisticsServiceImpl(dao, () -> TODAY);

        List<StatisticsService.DailyMinutes> daily = service.getDailyMinutes(1L, 3);

        assertEquals("2026-06-23", daily.get(0).getDate());
        assertEquals(40, daily.get(0).getMinutes());
        assertEquals("2026-06-24", daily.get(1).getDate());
        assertEquals(0, daily.get(1).getMinutes());
        assertEquals("2026-06-25", daily.get(2).getDate());
        assertEquals(80, daily.get(2).getMinutes());
    }

    @Test
    void overviewReturnsTodayWeekMonthAndContinuousCheckins() {
        FakeStatisticsDao dao = new FakeStatisticsDao();
        dao.todayMinutes = 50;
        dao.weekMinutes = 180;
        dao.monthMinutes = 900;
        dao.checkinDates.add(LocalDate.of(2026, 6, 24));
        dao.checkinDates.add(LocalDate.of(2026, 6, 23));
        dao.checkinDates.add(LocalDate.of(2026, 6, 22));
        StatisticsService service = new StatisticsServiceImpl(dao, () -> TODAY);

        StatisticsService.Overview overview = service.getOverview(1L);

        assertEquals(50, overview.getTodayMinutes());
        assertEquals(180, overview.getWeekMinutes());
        assertEquals(900, overview.getMonthMinutes());
        assertEquals(3, overview.getContinuousCheckinDays());
    }

    @Test
    void subjectGroupingUsesRequestedRange() {
        FakeStatisticsDao dao = new FakeStatisticsDao();
        dao.subjectMinutes.put("数学", 120);
        dao.subjectMinutes.put("英语", 60);
        StatisticsService service = new StatisticsServiceImpl(dao, () -> TODAY);

        List<StatisticsService.SubjectMinutes> subjects = service.getSubjectMinutes(1L, "month");

        assertEquals("数学", subjects.get(0).getSubject());
        assertEquals(120, subjects.get(0).getMinutes());
        assertEquals("英语", subjects.get(1).getSubject());
        assertEquals(60, subjects.get(1).getMinutes());
        assertEquals(TODAY.withDayOfMonth(1).atStartOfDay(), dao.lastSubjectStart);
        assertEquals(TODAY.plusDays(1).atStartOfDay(), dao.lastSubjectEnd);
    }

    @Test
    void checkinsFillRangeWithCheckedFlags() {
        FakeStatisticsDao dao = new FakeStatisticsDao();
        dao.checkinDates.add(LocalDate.of(2026, 6, 24));
        StatisticsService service = new StatisticsServiceImpl(dao, () -> TODAY);

        List<StatisticsService.CheckinDay> checkins = service.getCheckins(1L, 3);

        assertEquals("2026-06-23", checkins.get(0).getDate());
        assertEquals(false, checkins.get(0).isChecked());
        assertEquals("2026-06-24", checkins.get(1).getDate());
        assertEquals(true, checkins.get(1).isChecked());
        assertEquals("2026-06-25", checkins.get(2).getDate());
        assertEquals(false, checkins.get(2).isChecked());
    }

    @Test
    void planCompletionUsesElapsedDaysAndCapsAt100Percent() {
        FakeStatisticsDao dao = new FakeStatisticsDao();
        dao.plans.add(plan(7L, "数学强化", "数学", 100,
                LocalDate.of(2026, 6, 20), LocalDate.of(2026, 6, 30)));
        dao.planMinutes.put(7L, 750);
        StatisticsService service = new StatisticsServiceImpl(dao, () -> TODAY);

        List<StatisticsService.PlanProgress> plans = service.getPlanProgress(1L);

        assertEquals(1, plans.size());
        StatisticsService.PlanProgress progress = plans.get(0);
        assertEquals(7L, progress.getPlanId());
        assertEquals(600, progress.getTargetMinutes());
        assertEquals(750, progress.getActualMinutes());
        assertEquals(100, progress.getProgressPercent());
    }

    private StudyPlan plan(
            Long id, String planName, String subject, int minutes, LocalDate startDate, LocalDate targetDate) {
        StudyPlan plan = new StudyPlan();
        plan.setId(id);
        plan.setUserId(1L);
        plan.setPlanName(planName);
        plan.setSubject(subject);
        plan.setTargetMinutesPerDay(minutes);
        plan.setStartDate(startDate);
        plan.setTargetDate(targetDate);
        plan.setStatus("ACTIVE");
        return plan;
    }

    private static final class FakeStatisticsDao implements StatisticsDao {
        private final Map<LocalDate, Integer> dailyMinutes = new LinkedHashMap<>();
        private final Map<String, Integer> subjectMinutes = new LinkedHashMap<>();
        private final List<LocalDate> checkinDates = new ArrayList<>();
        private final List<StudyPlan> plans = new ArrayList<>();
        private final Map<Long, Integer> planMinutes = new LinkedHashMap<>();
        private int todayMinutes;
        private int weekMinutes;
        private int monthMinutes;
        private LocalDateTime lastSubjectStart;
        private LocalDateTime lastSubjectEnd;

        @Override
        public int sumCompletedMinutes(Long userId, LocalDateTime startInclusive, LocalDateTime endExclusive) {
            if (startInclusive.equals(TODAY.atStartOfDay())
                    && endExclusive.equals(TODAY.plusDays(1).atStartOfDay())) {
                return todayMinutes;
            }
            if (startInclusive.equals(LocalDate.of(2026, 6, 22).atStartOfDay())
                    && endExclusive.equals(TODAY.plusDays(1).atStartOfDay())) {
                return weekMinutes;
            }
            if (startInclusive.equals(TODAY.withDayOfMonth(1).atStartOfDay())
                    && endExclusive.equals(TODAY.plusDays(1).atStartOfDay())) {
                return monthMinutes;
            }
            return 0;
        }

        @Override
        public Map<LocalDate, Integer> sumCompletedMinutesByDate(
                Long userId, LocalDate startDate, LocalDate endDate) {
            return dailyMinutes;
        }

        @Override
        public Map<String, Integer> sumCompletedMinutesBySubject(
                Long userId, LocalDateTime startInclusive, LocalDateTime endExclusive) {
            lastSubjectStart = startInclusive;
            lastSubjectEnd = endExclusive;
            return subjectMinutes;
        }

        @Override
        public List<LocalDate> findCheckinDates(Long userId, LocalDate startDate, LocalDate endDate) {
            return checkinDates;
        }

        @Override
        public List<StudyPlan> findPlansByUserId(Long userId) {
            return plans;
        }

        @Override
        public int sumPlanCompletedMinutes(Long userId, Long planId, LocalDate startDate, LocalDate endDate) {
            return planMinutes.getOrDefault(planId, 0);
        }
    }
}
