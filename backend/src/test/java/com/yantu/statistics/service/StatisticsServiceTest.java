package com.yantu.statistics.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.yantu.plan.entity.StudyPlan;
import com.yantu.plan.mapper.StudyPlanMapper;
import com.yantu.statistics.vo.DailyMinutesResponse;
import com.yantu.statistics.vo.OverviewResponse;
import com.yantu.statistics.vo.PlanProgressResponse;
import com.yantu.study.entity.StudyRecord;
import com.yantu.study.mapper.CheckinMapper;
import com.yantu.study.mapper.StudyRecordMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({"rawtypes", "unchecked"})
class StatisticsServiceTest {
    @Mock
    private StudyRecordMapper recordMapper;
    @Mock
    private CheckinMapper checkinMapper;
    @Mock
    private StudyPlanMapper planMapper;

    private StatisticsService statisticsService;

    @BeforeEach
    void setUp() {
        statisticsService = new StatisticsService(recordMapper, checkinMapper, planMapper);
    }

    @Test
    void dailyTrendFillsMissingDatesWithZero() {
        StudyRecord record = completedRecord(LocalDate.now(), 60);
        when(recordMapper.selectList(any(Wrapper.class))).thenReturn(List.of(record));

        List<DailyMinutesResponse> result = statisticsService.daily(1L, 7);

        assertThat(result).hasSize(7);
        assertThat(result).extracting(DailyMinutesResponse::minutes).contains(0);
        assertThat(result.get(result.size() - 1).minutes()).isEqualTo(60);
    }

    @Test
    void overviewOnlyCountsCompletedRecordsReturnedByQuery() {
        when(recordMapper.selectList(any(Wrapper.class))).thenReturn(List.of(completedRecord(LocalDate.now(), 60)));

        OverviewResponse overview = statisticsService.overview(1L);

        assertThat(overview.todayMinutes()).isEqualTo(60);
        assertThat(overview.todayChecked()).isFalse();
    }

    @Test
    void overviewReportsTodayCheckedWhenCheckinRowExists() {
        when(recordMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        when(checkinMapper.exists(any(Wrapper.class))).thenReturn(true);

        OverviewResponse overview = statisticsService.overview(1L);

        assertThat(overview.todayChecked()).isTrue();
    }

    @Test
    void planProgressUsesCompletedMinutesLinkedToPlan() {
        StudyPlan plan = new StudyPlan();
        plan.setId(8L);
        plan.setTitle("数学强化");
        plan.setSubject("数学");
        plan.setDailyTargetMinutes(60);
        plan.setStatus("ACTIVE");
        when(planMapper.selectList(any(Wrapper.class))).thenReturn(List.of(plan));

        StudyRecord first = completedRecord(LocalDate.now(), 25);
        first.setPlanId(8L);
        StudyRecord second = completedRecord(LocalDate.now(), 20);
        second.setPlanId(8L);
        StudyRecord previousDay = completedRecord(LocalDate.now().minusDays(1), 60);
        previousDay.setPlanId(8L);
        when(recordMapper.selectList(any(Wrapper.class))).thenReturn(List.of(first, second, previousDay));

        List<PlanProgressResponse> result = statisticsService.plans(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).planId()).isEqualTo(8L);
        assertThat(result.get(0).subject()).isEqualTo("数学");
        assertThat(result.get(0).completedMinutes()).isEqualTo(105);
        assertThat(result.get(0).todayCompletedMinutes()).isEqualTo(45);
        assertThat(result.get(0).progressPercent()).isEqualTo(75);
    }

    private StudyRecord completedRecord(LocalDate date, int minutes) {
        StudyRecord record = new StudyRecord();
        record.setStudyDate(date);
        record.setStartTime(LocalDateTime.now());
        record.setDurationMinutes(minutes);
        record.setSubject("数学");
        record.setStatus("COMPLETED");
        return record;
    }
}
