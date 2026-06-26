package com.yantu.study.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.yantu.common.exception.BusinessException;
import com.yantu.study.dto.CheckinRequest;
import com.yantu.study.dto.TimerStartRequest;
import com.yantu.study.entity.StudyRecord;
import com.yantu.study.mapper.CheckinMapper;
import com.yantu.study.mapper.StudyRecordMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
        when(checkinMapper.exists(any(Wrapper.class))).thenReturn(true);

        assertThatThrownBy(() -> studyService.checkin(1L, new CheckinRequest("今天完成复习")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("今天已经打卡");
    }
}
