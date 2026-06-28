package com.yantu.plan.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yantu.common.exception.BusinessException;
import com.yantu.plan.dto.PlanRequest;
import com.yantu.plan.entity.StudyPlan;
import com.yantu.plan.mapper.StudyPlanMapper;
import com.yantu.plan.vo.PlanResponse;
import com.yantu.study.entity.StudyRecord;
import com.yantu.study.mapper.StudyRecordMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({"rawtypes", "unchecked"})
class PlanServiceTest {
    @Mock
    private StudyPlanMapper planMapper;
    @Mock
    private StudyRecordMapper recordMapper;

    private PlanService planService;

    @BeforeEach
    void setUp() {
        planService = new PlanService(planMapper, recordMapper);
    }

    @Test
    void createDoesNotRequireDatesAndInitializesHiddenDateColumns() {
        PlanRequest request = new PlanRequest("数学强化", "数学", 60, "备注");

        PlanResponse response = planService.create(1L, request);

        var captor = forClass(StudyPlan.class);
        org.mockito.Mockito.verify(planMapper).insert(captor.capture());
        StudyPlan inserted = captor.getValue();
        assertThat(inserted.getStartDate()).isEqualTo(LocalDate.now());
        assertThat(inserted.getTargetDate()).isEqualTo(LocalDate.now());
        assertThat(response.title()).isEqualTo("数学强化");
        assertThat(response.progressPercent()).isZero();
    }

    @Test
    void updateRequiresOwner() {
        when(planMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        assertThatThrownBy(() -> planService.update(1L, 99L, validRequest()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("计划不存在");
    }

    @Test
    void listReturnsCompletedMinutesAndProgressPercent() {
        StudyPlan plan = new StudyPlan();
        plan.setId(8L);
        plan.setUserId(1L);
        plan.setTitle("数学强化");
        plan.setSubject("数学");
        plan.setDailyTargetMinutes(60);
        plan.setStatus("ACTIVE");

        Page<StudyPlan> page = Page.of(1, 10);
        page.setRecords(List.of(plan));
        page.setTotal(1);
        when(planMapper.selectPage(any(Page.class), any(Wrapper.class))).thenReturn(page);

        StudyRecord first = completedRecord(8L, 25);
        StudyRecord second = completedRecord(8L, 20);
        StudyRecord previousDay = completedRecord(8L, 60);
        previousDay.setStudyDate(LocalDate.now().minusDays(1));
        when(recordMapper.selectList(any(Wrapper.class))).thenReturn(List.of(first, second, previousDay));

        PlanResponse response = planService.list(1L, 1, 10, null, null).records().get(0);

        assertThat(response.completedMinutes()).isEqualTo(105);
        assertThat(response.todayCompletedMinutes()).isEqualTo(45);
        assertThat(response.progressPercent()).isEqualTo(75);
    }

    @Test
    void listMarksTodayCompletedWhenTodayTargetReached() {
        StudyPlan plan = plan(8L, 60);
        Page<StudyPlan> page = pageOf(plan);
        when(planMapper.selectPage(any(Page.class), any(Wrapper.class))).thenReturn(page);
        when(recordMapper.selectList(any(Wrapper.class))).thenReturn(List.of(completedRecord(8L, 60)));

        PlanResponse response = planService.list(1L, 1, 10, null, null).records().get(0);

        assertThat(response.todayStatus()).isEqualTo("COMPLETED");
        assertThat(response.streakDays()).isEqualTo(1);
    }

    @Test
    void listKeepsPreviousStreakWhenTodayIsIncomplete() {
        StudyPlan plan = plan(8L, 60);
        Page<StudyPlan> page = pageOf(plan);
        when(planMapper.selectPage(any(Page.class), any(Wrapper.class))).thenReturn(page);
        StudyRecord today = completedRecord(8L, 20);
        StudyRecord yesterday = completedRecord(8L, 60);
        yesterday.setStudyDate(LocalDate.now().minusDays(1));
        StudyRecord twoDaysAgo = completedRecord(8L, 80);
        twoDaysAgo.setStudyDate(LocalDate.now().minusDays(2));
        StudyRecord threeDaysAgo = completedRecord(8L, 30);
        threeDaysAgo.setStudyDate(LocalDate.now().minusDays(3));
        when(recordMapper.selectList(any(Wrapper.class))).thenReturn(List.of(today, yesterday, twoDaysAgo, threeDaysAgo));

        PlanResponse response = planService.list(1L, 1, 10, null, null).records().get(0);

        assertThat(response.todayStatus()).isEqualTo("IN_PROGRESS");
        assertThat(response.streakDays()).isEqualTo(2);
    }

    @Test
    void listCountsTodayInStreakWhenTodayIsCompleted() {
        StudyPlan plan = plan(8L, 60);
        Page<StudyPlan> page = pageOf(plan);
        when(planMapper.selectPage(any(Page.class), any(Wrapper.class))).thenReturn(page);
        StudyRecord today = completedRecord(8L, 60);
        StudyRecord yesterday = completedRecord(8L, 70);
        yesterday.setStudyDate(LocalDate.now().minusDays(1));
        StudyRecord twoDaysAgo = completedRecord(8L, 59);
        twoDaysAgo.setStudyDate(LocalDate.now().minusDays(2));
        when(recordMapper.selectList(any(Wrapper.class))).thenReturn(List.of(today, yesterday, twoDaysAgo));

        PlanResponse response = planService.list(1L, 1, 10, null, null).records().get(0);

        assertThat(response.todayStatus()).isEqualTo("COMPLETED");
        assertThat(response.streakDays()).isEqualTo(2);
    }

    private PlanRequest validRequest() {
        return new PlanRequest("数学强化", "数学", 60, "备注");
    }

    private StudyPlan plan(Long id, int dailyTargetMinutes) {
        StudyPlan plan = new StudyPlan();
        plan.setId(id);
        plan.setUserId(1L);
        plan.setTitle("数学强化");
        plan.setSubject("数学");
        plan.setDailyTargetMinutes(dailyTargetMinutes);
        plan.setStatus("ACTIVE");
        return plan;
    }

    private Page<StudyPlan> pageOf(StudyPlan plan) {
        Page<StudyPlan> page = Page.of(1, 10);
        page.setRecords(List.of(plan));
        page.setTotal(1);
        return page;
    }

    private StudyRecord completedRecord(Long planId, int minutes) {
        StudyRecord record = new StudyRecord();
        record.setPlanId(planId);
        record.setStatus("COMPLETED");
        record.setDurationMinutes(minutes);
        record.setStudyDate(LocalDate.now());
        return record;
    }
}
