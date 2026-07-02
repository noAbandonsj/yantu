package com.yantu.study.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.yantu.common.exception.BusinessException;
import com.yantu.plan.entity.StudyPlan;
import com.yantu.plan.mapper.StudyPlanMapper;
import com.yantu.study.dto.CheckinRequest;
import com.yantu.study.dto.TimerRecordRequest;
import com.yantu.study.dto.TimerStartRequest;
import com.yantu.study.entity.Checkin;
import com.yantu.study.entity.StudyRecord;
import com.yantu.study.mapper.CheckinMapper;
import com.yantu.study.mapper.StudyRecordMapper;
import com.yantu.study.vo.CheckinResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({"rawtypes", "unchecked"})
class StudyServiceTest {
    @Mock
    private StudyRecordMapper recordMapper;
    @Mock
    private CheckinMapper checkinMapper;
    @Mock
    private StudyPlanMapper planMapper;

    private StudyService studyService;

    @BeforeEach
    void setUp() {
        studyService = new StudyService(recordMapper, checkinMapper, planMapper);
    }

    @Test
    void oneUserCanOnlyHaveOneRunningTimer() {
        StudyRecord running = new StudyRecord();
        running.setStatus("RUNNING");
        when(recordMapper.selectOne(any(Wrapper.class))).thenReturn(running);

        assertThatThrownBy(() -> studyService.startTimer(1L, new TimerStartRequest(null, "英语", 25)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("已有运行中的番茄钟");
    }

    @Test
    void startTimerLinksOwnedActivePlan() {
        when(recordMapper.selectOne(any(Wrapper.class))).thenReturn(null);
        StudyPlan plan = activePlan(8L, 1L, "数学");
        when(planMapper.selectOne(any(Wrapper.class))).thenReturn(plan);

        studyService.startTimer(1L, new TimerStartRequest(8L, "数学", 25));

        verify(recordMapper).insert(org.mockito.ArgumentMatchers.<StudyRecord>argThat(record ->
                record.getPlanId().equals(8L)
                        && record.getSubject().equals("数学")
                        && record.getStatus().equals("RUNNING")));
    }

    @Test
    void startTimerRejectsPlanOutsideCurrentUser() {
        when(recordMapper.selectOne(any(Wrapper.class))).thenReturn(null);
        when(planMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        assertThatThrownBy(() -> studyService.startTimer(1L, new TimerStartRequest(99L, "数学", 25)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("计划不存在");

        verify(recordMapper, never()).insert(any(StudyRecord.class));
    }

    @Test
    void startTimerRejectsInactivePlan() {
        when(recordMapper.selectOne(any(Wrapper.class))).thenReturn(null);
        StudyPlan plan = activePlan(8L, 1L, "数学");
        plan.setStatus("PAUSED");
        when(planMapper.selectOne(any(Wrapper.class))).thenReturn(plan);

        assertThatThrownBy(() -> studyService.startTimer(1L, new TimerStartRequest(8L, "数学", 25)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("只能关联进行中的计划");

        verify(recordMapper, never()).insert(any(StudyRecord.class));
    }

    @Test
    void pauseTimerMarksRunningRecordPaused() {
        StudyRecord running = runningRecord();
        when(recordMapper.selectOne(any(Wrapper.class))).thenReturn(running);

        var response = studyService.pauseTimer(1L, new TimerRecordRequest(12L));

        assertThat(response.pausedAt()).isNotNull();
        assertThat(response.pausedSeconds()).isZero();
        verify(recordMapper).update(org.mockito.ArgumentMatchers.isNull(), any(Wrapper.class));
    }

    @Test
    void resumeTimerAccumulatesPausedSecondsAndClearsPausedAt() {
        StudyRecord running = runningRecord();
        running.setPausedAt(LocalDateTime.now().minusSeconds(65));
        running.setPausedSeconds(10);
        when(recordMapper.selectOne(any(Wrapper.class))).thenReturn(running);

        var response = studyService.resumeTimer(1L, new TimerRecordRequest(12L));

        assertThat(response.pausedAt()).isNull();
        assertThat(response.pausedSeconds()).isGreaterThanOrEqualTo(75);
        verify(recordMapper).update(org.mockito.ArgumentMatchers.isNull(), any(Wrapper.class));
    }

    @Test
    void completeTimerRejectsPausedRecord() {
        StudyRecord running = runningRecord();
        running.setStartTime(LocalDateTime.now().minusMinutes(30));
        running.setPausedAt(LocalDateTime.now().minusMinutes(1));
        when(recordMapper.selectOne(any(Wrapper.class))).thenReturn(running);

        assertThatThrownBy(() -> studyService.completeTimer(1L, new TimerRecordRequest(12L)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("番茄钟已暂停，请先继续");

        verify(recordMapper, never()).updateById(any(StudyRecord.class));
    }

    @Test
    void completeTimerDeductsPausedSecondsFromElapsedTime() {
        StudyRecord running = runningRecord();
        running.setStartTime(LocalDateTime.now().minusMinutes(30));
        running.setPausedSeconds(10 * 60);
        when(recordMapper.selectOne(any(Wrapper.class))).thenReturn(running);

        assertThatThrownBy(() -> studyService.completeTimer(1L, new TimerRecordRequest(12L)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("番茄钟尚未完成");

        verify(recordMapper, never()).updateById(any(StudyRecord.class));
    }

    @Test
    void duplicateCheckinReturnsConflict() {
        // Service rule: a user may only check in once per day. When a row for today
        // already exists, StudyService.checkin must throw 409 "今天已经打卡" and
        // must NOT insert a second row. The DB UNIQUE KEY uk_checkin_user_date is
        // a hard backstop, but the service-layer guard is what produces the
        // user-friendly 409 instead of a raw DuplicateKeyException.
        when(checkinMapper.exists(any(Wrapper.class))).thenReturn(true);

        assertThatThrownBy(() -> studyService.checkin(1L, new CheckinRequest("再打卡一次")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("今天已经打卡");

        verify(checkinMapper, never()).insert(any(Checkin.class));
    }

    @Test
    void recentCheckinsAggregatesStudyMinutesPerDate() {
        LocalDate today = LocalDate.now();
        Checkin checkin = new Checkin();
        checkin.setId(7L);
        checkin.setUserId(1L);
        checkin.setCheckinDate(today);
        checkin.setRemark("坚持");
        when(checkinMapper.selectList(any(Wrapper.class))).thenReturn(List.of(checkin));

        StudyRecord completed = new StudyRecord();
        completed.setStudyDate(today);
        completed.setStatus("COMPLETED");
        completed.setDurationMinutes(40);
        // recordMapper.selectList is stubbed once and reused for the minutes query.
        when(recordMapper.selectList(any(Wrapper.class))).thenReturn(List.of(completed));

        List<CheckinResponse> result = studyService.recentCheckins(1L, 30);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo(7L);
        assertThat(result.get(0).checkinDate()).isEqualTo(today);
        assertThat(result.get(0).studyMinutes()).isEqualTo(40);
        assertThat(result.get(0).remark()).isEqualTo("坚持");
    }

    @Test
    void recentCheckinsReturnsEmptyWhenNoCheckins() {
        when(checkinMapper.selectList(any(Wrapper.class))).thenReturn(List.of());

        assertThat(studyService.recentCheckins(1L, 30)).isEmpty();
    }

    @Test
    void updateCheckinRemarkUpdatesOnlyCurrentUsersRow() {
        when(checkinMapper.update(any(Checkin.class), any(Wrapper.class))).thenReturn(1);

        studyService.updateCheckinRemark(1L, 7L, new CheckinRequest("新的复盘"));

        verify(checkinMapper).update(any(Checkin.class), any(Wrapper.class));
    }

    @Test
    void updateCheckinRemarkReturnsNotFoundWhenRowDoesNotBelongToUser() {
        when(checkinMapper.update(any(Checkin.class), any(Wrapper.class))).thenReturn(0);

        assertThatThrownBy(() -> studyService.updateCheckinRemark(1L, 99L, new CheckinRequest("越权修改")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("打卡记录不存在");
    }

    private StudyPlan activePlan(Long id, Long userId, String subject) {
        StudyPlan plan = new StudyPlan();
        plan.setId(id);
        plan.setUserId(userId);
        plan.setTitle("数学强化");
        plan.setSubject(subject);
        plan.setDailyTargetMinutes(60);
        plan.setStartDate(LocalDate.now());
        plan.setTargetDate(LocalDate.now().plusDays(6));
        plan.setStatus("ACTIVE");
        return plan;
    }

    private StudyRecord runningRecord() {
        StudyRecord record = new StudyRecord();
        record.setId(12L);
        record.setUserId(1L);
        record.setSubject("英语");
        record.setRecordType("POMODORO");
        record.setStatus("RUNNING");
        record.setPlannedMinutes(25);
        record.setStartTime(LocalDateTime.now());
        record.setStudyDate(LocalDate.now());
        record.setPausedSeconds(0);
        return record;
    }
}
