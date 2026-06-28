package com.yantu.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yantu.ai.entity.AiConfig;
import com.yantu.ai.entity.AiMessage;
import com.yantu.ai.vo.AiAssistantResponse;
import com.yantu.ai.vo.AiStructuredCard;
import com.yantu.common.exception.BusinessException;
import com.yantu.plan.service.PlanService;
import com.yantu.settings.service.SystemSettingService;
import com.yantu.wrong.service.WrongQuestionService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiAssistantServiceTest {
    @Test
    void returnsBusinessErrorWhenAiDisabled() {
        AiConfigService configService = mock(AiConfigService.class);
        when(configService.requireEnabled()).thenThrow(new BusinessException(HttpStatus.BAD_REQUEST, "AI暂不可用"));
        AiAssistantService service = service(configService, mock(AiConversationService.class), mock(AiModelClient.class));

        assertThatThrownBy(() -> service.send(1L, 10L, "帮我制定计划", null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("AI暂不可用");
    }

    @Test
    void savesAssistantMessageWithStructuredPlanCard() {
        AiConfigService configService = mock(AiConfigService.class);
        AiConfig config = new AiConfig();
        config.setEnabled(true);
        config.setTextModel("gpt-4.1-mini");
        config.setVisionModel("gpt-4.1-mini");
        when(configService.requireEnabled()).thenReturn(config);
        AiConversationService conversationService = mock(AiConversationService.class);
        when(conversationService.messageEntities(1L, 10L)).thenReturn(List.of());
        when(conversationService.saveUserMessage(eq(1L), eq(10L), anyString(), isNull(), isNull()))
                .thenReturn(message(1L, "USER", "帮我制定计划"));
        when(conversationService.saveAssistantMessage(eq(1L), eq(10L), anyString(), eq("PLAN_DRAFT"), anyString()))
                .thenReturn(message(2L, "ASSISTANT", "好的"));
        AiModelClient modelClient = mock(AiModelClient.class);
        when(modelClient.chat(any(), anyList(), anyString(), isNull())).thenReturn("""
                好的。
                ```json
                {"type":"PLAN_DRAFT","advice":"数学优先","plans":[{"title":"数学强化","subject":"数学","dailyTargetMinutes":90,"remark":"高数"}]}
                ```
                """);
        AiAssistantService service = service(configService, conversationService, modelClient);

        AiAssistantResponse response = service.send(1L, 10L, "帮我制定计划", null);

        assertThat(response.structuredCards()).extracting(AiStructuredCard::type).contains("PLAN_DRAFT");
        verify(conversationService).saveAssistantMessage(eq(1L), eq(10L), anyString(), eq("PLAN_DRAFT"), anyString());
    }

    private AiAssistantService service(AiConfigService configService,
                                       AiConversationService conversationService,
                                       AiModelClient modelClient) {
        return new AiAssistantService(
                configService,
                conversationService,
                modelClient,
                new AiStructuredOutputParser(new ObjectMapper()),
                mock(PlanService.class),
                mock(WrongQuestionService.class),
                mock(SystemSettingService.class),
                Path.of("D:/tmp/yantu-ai-test").toString()
        );
    }

    private AiMessage message(Long id, String role, String content) {
        AiMessage message = new AiMessage();
        message.setId(id);
        message.setUserId(1L);
        message.setConversationId(10L);
        message.setRole(role);
        message.setContent(content);
        message.setStructuredType("NONE");
        message.setCreatedAt(LocalDateTime.of(2026, 6, 28, 17, 30));
        return message;
    }
}
