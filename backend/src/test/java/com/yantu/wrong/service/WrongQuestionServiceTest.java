package com.yantu.wrong.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.yantu.common.exception.BusinessException;
import com.yantu.wrong.dto.WrongQuestionRequest;
import com.yantu.wrong.mapper.WrongQuestionMapper;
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
class WrongQuestionServiceTest {
    @Mock
    private WrongQuestionMapper wrongQuestionMapper;

    private WrongQuestionService wrongQuestionService;

    @BeforeEach
    void setUp() {
        wrongQuestionService = new WrongQuestionService(wrongQuestionMapper, "E:/jsp/.tmp/uploads-test");
    }

    @Test
    void contentOrImageIsRequired() {
        WrongQuestionRequest request = new WrongQuestionRequest("数学", "标题", null, null, null, "MEDIUM");

        assertThatThrownBy(() -> wrongQuestionService.create(1L, request, null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("题目内容和图片不能同时为空");
    }

    @Test
    void updateRequiresOwner() {
        when(wrongQuestionMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        assertThatThrownBy(() -> wrongQuestionService.update(2L, 1L, validRequest(), null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("错题不存在");
    }

    private WrongQuestionRequest validRequest() {
        return new WrongQuestionRequest("数学", "标题", "题目内容", "答案", "解析", "MEDIUM");
    }
}
