package com.yantu.ai.controller;

import com.yantu.ai.service.AiAssistantService;
import com.yantu.ai.service.AiConversationService;
import com.yantu.ai.service.AiStreamChunk;
import com.yantu.ai.vo.AiMessageResponse;
import com.yantu.security.LoginUser;
import org.junit.jupiter.api.Test;
import org.springframework.http.codec.ServerSentEvent;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiAssistantControllerTest {
    @Test
    void streamEventsSaveFullAssistantTextAndEmitDone() {
        AiConversationService conversationService = mock(AiConversationService.class);
        AiAssistantService assistantService = mock(AiAssistantService.class);
        AiAssistantController controller = new AiAssistantController(conversationService, assistantService);
        List<Object> toolResults = new ArrayList<>();
        when(assistantService.streamSend(2L, 10L, "你好", null))
                .thenReturn(new AiAssistantService.StreamResult(Flux.just(
                        new AiStreamChunk.ThinkingStart(),
                        new AiStreamChunk.ThinkingDelta("先分析"),
                        new AiStreamChunk.ThinkingEnd(12),
                        new AiStreamChunk.ContentDelta("你"),
                        new AiStreamChunk.ContentDelta("好")),
                        toolResults));
        AiMessageResponse saved = new AiMessageResponse(20L, "ASSISTANT", "你好", null, null,
                LocalDateTime.of(2026, 7, 2, 14, 0));
        when(assistantService.saveAssistantResponse(2L, 10L, "你好")).thenReturn(saved);

        List<ServerSentEvent<AiAssistantController.AiStreamEvent>> events = controller
                .send(new LoginUser(2L, "student", "学生", "STUDENT"), 10L, "你好", null)
                .collectList()
                .block();

        assertThat(events).isNotNull();
        assertThat(events).extracting(ServerSentEvent::event)
                .containsExactly("thinking_start", "thinking", "thinking_end", "chunk", "chunk", "done");
        assertThat(events.get(5).data().assistantMessage()).isEqualTo(saved);
        verify(assistantService).saveAssistantResponse(2L, 10L, "你好");
    }
}
