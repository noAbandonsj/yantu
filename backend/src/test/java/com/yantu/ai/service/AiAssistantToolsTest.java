package com.yantu.ai.service;

import com.yantu.plan.dto.PlanRequest;
import com.yantu.plan.service.PlanService;
import com.yantu.plan.vo.PlanResponse;
import com.yantu.wrong.dto.WrongQuestionRequest;
import com.yantu.wrong.service.WrongQuestionService;
import com.yantu.wrong.vo.WrongQuestionResponse;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.annotation.Tool;

import java.lang.reflect.Method;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiAssistantToolsTest {
    @Test
    void exposesSpringAiToolMethods() throws Exception {
        Method planTool = AiAssistantTools.class.getMethod("createStudyPlan",
                String.class, String.class, Integer.class, String.class);
        Method wrongTool = AiAssistantTools.class.getMethod("createWrongQuestion",
                String.class, String.class, String.class, String.class, String.class, String.class);

        assertThat(planTool.getAnnotation(Tool.class).name()).isEqualTo("create_study_plan");
        assertThat(wrongTool.getAnnotation(Tool.class).name()).isEqualTo("create_wrong_question");
    }

    @Test
    void createStudyPlanUsesBackendUserContext() {
        PlanService planService = mock(PlanService.class);
        WrongQuestionService wrongQuestionService = mock(WrongQuestionService.class);
        AiToolExecutionContext context = new AiToolExecutionContext();
        AiAssistantTools tools = new AiAssistantTools(context, planService, wrongQuestionService);
        PlanResponse saved = new PlanResponse(20L, "数学强化", "数学", 90, "ACTIVE",
                "IN_PROGRESS", "高数", 0, 0, 0, 0);
        when(planService.create(eq(7L), any(PlanRequest.class))).thenReturn(saved);

        AiToolExecutionContext.Outcome<PlanResponse> outcome = context.execute(7L, null,
                () -> tools.createStudyPlan("数学强化", "数学", 90, "高数"));

        assertThat(outcome.value()).isEqualTo(saved);
        assertThat(outcome.toolResults()).containsExactly(saved);
        verify(planService).create(eq(7L), any(PlanRequest.class));
    }

    @Test
    void createWrongQuestionReusesUploadedAiImage() {
        PlanService planService = mock(PlanService.class);
        WrongQuestionService wrongQuestionService = mock(WrongQuestionService.class);
        AiToolExecutionContext context = new AiToolExecutionContext();
        AiAssistantTools tools = new AiAssistantTools(context, planService, wrongQuestionService);
        WrongQuestionResponse saved = new WrongQuestionResponse(30L, "数学", "极限题", "题干",
                "答案", "解析", "ai-images/2026/06/q.png", "UNREVIEWED", "MEDIUM",
                LocalDateTime.of(2026, 6, 28, 18, 0));
        when(wrongQuestionService.createFromAi(eq(7L), any(WrongQuestionRequest.class), eq("ai-images/2026/06/q.png")))
                .thenReturn(saved);

        AiToolExecutionContext.Outcome<WrongQuestionResponse> outcome = context.execute(7L,
                "ai-images/2026/06/q.png",
                () -> tools.createWrongQuestion("数学", "极限题", "题干", "答案", "解析", "MEDIUM"));

        assertThat(outcome.value()).isEqualTo(saved);
        assertThat(outcome.toolResults()).containsExactly(saved);
        verify(wrongQuestionService).createFromAi(eq(7L), any(WrongQuestionRequest.class),
                eq("ai-images/2026/06/q.png"));
    }
}
