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
import static org.mockito.Mockito.times;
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
    void multipleCheckinsOnSameDaySucceed() {
        // Daily check-in allows multiple entries per day; neither call should throw.
        when(checkinMapper.insert(any(Checkin.class))).thenReturn(1);

        studyService.checkin(1L, new CheckinRequest("今天完成复习"));
        studyService.checkin(1L, new CheckinRequest("再学一会儿"));

        verify(checkinMapper, times(2)).insert(any(Checkin.class));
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
}
