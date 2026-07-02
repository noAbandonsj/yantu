package com.yantu.ai.service;

import com.yantu.ai.entity.AiConfig;
import com.yantu.ai.entity.AiMessage;
import com.yantu.ai.vo.AiAssistantResponse;
import com.yantu.common.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import reactor.core.publisher.Flux;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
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
    void savesAssistantMessageWithToolResults() {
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
        when(conversationService.saveAssistantMessage(eq(1L), eq(10L), anyString()))
                .thenReturn(message(2L, "ASSISTANT", "好的"));
        AiModelClient modelClient = mock(AiModelClient.class);
        when(modelClient.chat(any(), anyList(), anyString(), isNull(), any(ToolContext.class))).thenReturn("已创建学习计划。");
        AiAssistantService service = service(configService, conversationService, modelClient);

        AiAssistantResponse response = service.send(1L, 10L, "帮我制定计划", null);

        assertThat(response.assistantMessage().content()).isEqualTo("好的");
        assertThat(response.toolResults()).isEmpty();
        verify(conversationService).saveAssistantMessage(eq(1L), eq(10L), anyString());
    }

    @Test
    void buildsToolContextWithoutNullValuesWhenImageAbsent() {
        // Spring AI 的 toolContext(Map) 断言不能含 null 值；无图片时 imagePath 为 null，不能直接放进 map。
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
        when(conversationService.saveAssistantMessage(eq(1L), eq(10L), anyString()))
                .thenReturn(message(2L, "ASSISTANT", "好的"));
        AiModelClient modelClient = mock(AiModelClient.class);
        ArgumentCaptor<ToolContext> captor = ArgumentCaptor.forClass(ToolContext.class);
        when(modelClient.chat(any(), anyList(), anyString(), isNull(), captor.capture()))
                .thenReturn("好的");
        AiAssistantService service = service(configService, conversationService, modelClient);

        service.send(1L, 10L, "帮我制定计划", null);

        assertToolContextWithoutImage(captor.getValue());
    }

    @Test
    void streamSendBuildsNullSafeToolContextAndReturnsEventStream() {
        AiConfigService configService = mock(AiConfigService.class);
        AiConfig config = new AiConfig();
        config.setEnabled(true);
        config.setTextModel("gpt-4.1-mini");
        config.setVisionModel("gpt-4.1-mini");
        when(configService.requireEnabled()).thenReturn(config);
        AiConversationService conversationService = mock(AiConversationService.class);
        when(conversationService.messageEntities(1L, 10L)).thenReturn(List.of());
        when(conversationService.saveUserMessage(eq(1L), eq(10L), anyString(), isNull(), isNull()))
                .thenReturn(message(1L, "USER", "你好"));
        AiModelClient modelClient = mock(AiModelClient.class);
        ArgumentCaptor<ToolContext> captor = ArgumentCaptor.forClass(ToolContext.class);
        when(modelClient.streamChat(any(), anyList(), anyString(), isNull(), captor.capture()))
                .thenReturn(Flux.just(new AiStreamChunk.ContentDelta("你"), new AiStreamChunk.ContentDelta("好")));
        AiAssistantService service = service(configService, conversationService, modelClient);

        AiAssistantService.StreamResult result = service.streamSend(1L, 10L, "你好", null);

        assertThat(result.eventStream().collectList().block())
                .containsExactly(new AiStreamChunk.ContentDelta("你"), new AiStreamChunk.ContentDelta("好"));
        assertThat(result.toolResults()).isEmpty();
        assertToolContextWithoutImage(captor.getValue());
        verify(conversationService).saveUserMessage(eq(1L), eq(10L), eq("你好"), isNull(), isNull());
    }

    @Test
    void streamSendRejectsImagesBelowProviderMinimumDimensions() {
        AiConfigService configService = mock(AiConfigService.class);
        AiConfig config = new AiConfig();
        config.setEnabled(true);
        config.setTextModel("qwen3.5-plus");
        config.setVisionModel("qwen3.5-plus");
        config.setMaxImageSizeMb(5);
        when(configService.requireEnabled()).thenReturn(config);
        AiConversationService conversationService = mock(AiConversationService.class);
        when(conversationService.messageEntities(1L, 10L)).thenReturn(List.of());
        AiModelClient modelClient = mock(AiModelClient.class);
        AiAssistantService service = service(configService, conversationService, modelClient);

        assertThatThrownBy(() -> service.streamSend(1L, 10L, "请描述这张图片", tinyPng()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("图片宽高需大于10像素");
        verify(modelClient, never()).streamChat(any(), anyList(), anyString(), any(), any(ToolContext.class));
    }

    @Test
    void saveAssistantResponsePersistsStreamedText() {
        AiConfigService configService = mock(AiConfigService.class);
        AiConversationService conversationService = mock(AiConversationService.class);
        when(conversationService.saveAssistantMessage(eq(1L), eq(10L), eq("你好")))
                .thenReturn(message(2L, "ASSISTANT", "你好"));
        AiAssistantService service = service(configService, conversationService, mock(AiModelClient.class));

        assertThat(service.saveAssistantResponse(1L, 10L, "你好").content()).isEqualTo("你好");
        verify(conversationService).saveAssistantMessage(1L, 10L, "你好");
    }

    private void assertToolContextWithoutImage(ToolContext toolContext) {
        assertThat(toolContext.getContext().values()).doesNotContainNull();
        assertThat(toolContext.getContext().get(AiAssistantTools.USER_ID_KEY)).isEqualTo(1L);
        assertThat(toolContext.getContext().get(AiAssistantTools.TOOL_RESULTS_KEY)).isNotNull();
        // 无图片时不应出现 imagePath 键（避免 null 值）。
        assertThat(toolContext.getContext()).doesNotContainKey(AiAssistantTools.IMAGE_PATH_KEY);
    }

    private AiAssistantService service(AiConfigService configService,
                                       AiConversationService conversationService,
                                       AiModelClient modelClient) {
        return new AiAssistantService(
                configService,
                conversationService,
                modelClient,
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
        message.setCreatedAt(LocalDateTime.of(2026, 6, 28, 17, 30));
        return message;
    }

    private MockMultipartFile tinyPng() {
        byte[] bytes = Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/p9sAAAAASUVORK5CYII=");
        return new MockMultipartFile("image", "tiny.png", "image/png", bytes);
    }
}
