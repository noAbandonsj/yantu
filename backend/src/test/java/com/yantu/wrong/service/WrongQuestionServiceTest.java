package com.yantu.wrong.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.yantu.common.exception.BusinessException;
import com.yantu.wrong.dto.WrongQuestionRequest;
import com.yantu.wrong.entity.WrongQuestion;
import com.yantu.wrong.mapper.WrongQuestionMapper;
import com.yantu.wrong.vo.WrongQuestionResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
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

    @Test
    void createReturnsCreatedAt() {
        when(wrongQuestionMapper.insert(any(WrongQuestion.class))).thenAnswer(invocation -> {
            WrongQuestion question = invocation.getArgument(0);
            question.setId(10L);
            return 1;
        });

        WrongQuestionResponse response = wrongQuestionService.create(1L, validRequest(), null);

        assertThat(response.createdAt()).isNotNull();
    }

    @Test
    void createFromAiReusesExistingImageUrl() {
        when(wrongQuestionMapper.insert(any(WrongQuestion.class))).thenAnswer(invocation -> {
            WrongQuestion question = invocation.getArgument(0);
            question.setId(10L);
            return 1;
        });

        WrongQuestionResponse response = wrongQuestionService.createFromAi(
                1L, validRequest(), "ai-images/2026/06/question.png");

        assertThat(response.imageUrl()).isEqualTo("ai-images/2026/06/question.png");
    }

    private WrongQuestionRequest validRequest() {
        return new WrongQuestionRequest("数学", "标题", "题目内容", "答案", "解析", "MEDIUM");
    }
}
