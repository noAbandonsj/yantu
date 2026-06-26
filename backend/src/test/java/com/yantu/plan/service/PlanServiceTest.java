package com.yantu.plan.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.yantu.common.exception.BusinessException;
import com.yantu.plan.dto.PlanRequest;
import com.yantu.plan.mapper.StudyPlanMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({"rawtypes", "unchecked"})
class PlanServiceTest {
    @Mock
    private StudyPlanMapper planMapper;

    private PlanService planService;

    @BeforeEach
    void setUp() {
        planService = new PlanService(planMapper);
    }

    @Test
    void rejectsStartDateAfterTargetDate() {
        PlanRequest request = new PlanRequest("数学强化", "数学", 60,
                LocalDate.of(2026, 9, 1), LocalDate.of(2026, 8, 1), "备注");

        assertThatThrownBy(() -> planService.create(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("开始日期不能晚于目标日期");
    }

    @Test
    void updateRequiresOwner() {
        when(planMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        assertThatThrownBy(() -> planService.update(1L, 99L, validRequest()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("计划不存在");
    }

    private PlanRequest validRequest() {
        return new PlanRequest("数学强化", "数学", 60,
                LocalDate.of(2026, 8, 1), LocalDate.of(2026, 9, 1), "备注");
    }
}
