package com.yantu.study.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.yantu.common.exception.BusinessException;
import com.yantu.study.dto.CheckinRequest;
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

    private StudyService studyService;

    @BeforeEach
    void setUp() {
        studyService = new StudyService(recordMapper, checkinMapper);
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
        Checkin checkin = new Checkin();
        checkin.setId(7L);
        checkin.setUserId(1L);
        checkin.setRemark("旧备注");
        when(checkinMapper.selectOne(any(Wrapper.class))).thenReturn(checkin);

        studyService.updateCheckinRemark(1L, 7L, new CheckinRequest("新的复盘"));

        assertThat(checkin.getRemark()).isEqualTo("新的复盘");
        verify(checkinMapper).updateById(checkin);
    }

    @Test
    void updateCheckinRemarkReturnsNotFoundWhenRowDoesNotBelongToUser() {
        when(checkinMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        assertThatThrownBy(() -> studyService.updateCheckinRemark(1L, 99L, new CheckinRequest("越权修改")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("打卡记录不存在");

        verify(checkinMapper, never()).updateById(any(Checkin.class));
    }
}
