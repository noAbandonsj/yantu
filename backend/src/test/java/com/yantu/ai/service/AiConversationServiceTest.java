package com.yantu.ai.service;

import com.yantu.ai.entity.AiConversation;
import com.yantu.ai.entity.AiMessage;
import com.yantu.ai.mapper.AiConversationMapper;
import com.yantu.ai.mapper.AiMessageMapper;
import com.yantu.ai.vo.AiConversationResponse;
import com.yantu.ai.vo.AiMessageResponse;
import com.yantu.common.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiConversationServiceTest {
    @Test
    void createsConversationForCurrentUser() {
        AiConversationMapper conversationMapper = mock(AiConversationMapper.class);
        AiMessageMapper messageMapper = mock(AiMessageMapper.class);
        AiConversationService service = new AiConversationService(conversationMapper, messageMapper);

        AiConversationResponse response = service.create(7L, "数学计划");

        ArgumentCaptor<AiConversation> captor = ArgumentCaptor.forClass(AiConversation.class);
        verify(conversationMapper).insert(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(7L);
        assertThat(captor.getValue().getTitle()).isEqualTo("数学计划");
        assertThat(response.title()).isEqualTo("数学计划");
    }

    @Test
    void rejectsMessagesForOtherUsersConversation() {
        AiConversationMapper conversationMapper = mock(AiConversationMapper.class);
        AiMessageMapper messageMapper = mock(AiMessageMapper.class);
        when(conversationMapper.selectOne(any())).thenReturn(null);

        AiConversationService service = new AiConversationService(conversationMapper, messageMapper);

        assertThatThrownBy(() -> service.messages(7L, 99L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("AI会话不存在");
    }

    @Test
    void savesUserMessageForOwnedConversation() {
        AiConversationMapper conversationMapper = mock(AiConversationMapper.class);
        AiMessageMapper messageMapper = mock(AiMessageMapper.class);
        AiConversation conversation = new AiConversation();
        conversation.setId(10L);
        conversation.setUserId(7L);
        conversation.setTitle("会话");
        when(conversationMapper.selectOne(any())).thenReturn(conversation);

        AiConversationService service = new AiConversationService(conversationMapper, messageMapper);

        AiMessage message = service.saveUserMessage(7L, 10L, "帮我制定计划", "IMAGE", "ai-images/a.png");

        ArgumentCaptor<AiMessage> captor = ArgumentCaptor.forClass(AiMessage.class);
        verify(messageMapper).insert(captor.capture());
        assertThat(captor.getValue().getRole()).isEqualTo("USER");
        assertThat(captor.getValue().getAttachmentPath()).isEqualTo("ai-images/a.png");
        assertThat(message.getRole()).isEqualTo("USER");
    }

    @Test
    void mapsMessagesInCreatedOrder() {
        AiConversationMapper conversationMapper = mock(AiConversationMapper.class);
        AiMessageMapper messageMapper = mock(AiMessageMapper.class);
        AiConversation conversation = new AiConversation();
        conversation.setId(10L);
        conversation.setUserId(7L);
        conversation.setTitle("会话");
        when(conversationMapper.selectOne(any())).thenReturn(conversation);
        AiMessage message = new AiMessage();
        message.setId(22L);
        message.setUserId(7L);
        message.setConversationId(10L);
        message.setRole("ASSISTANT");
        message.setContent("回复");
        message.setCreatedAt(LocalDateTime.of(2026, 6, 28, 15, 0));
        when(messageMapper.selectList(any())).thenReturn(List.of(message));

        AiConversationService service = new AiConversationService(conversationMapper, messageMapper);

        List<AiMessageResponse> messages = service.messages(7L, 10L);

        assertThat(messages).hasSize(1);
        assertThat(messages.get(0).content()).isEqualTo("回复");
    }

    @Test
    void deletesOwnedConversation() {
        AiConversationMapper conversationMapper = mock(AiConversationMapper.class);
        AiMessageMapper messageMapper = mock(AiMessageMapper.class);
        AiConversation conversation = new AiConversation();
        conversation.setId(10L);
        conversation.setUserId(7L);
        conversation.setTitle("会话");
        when(conversationMapper.selectOne(any())).thenReturn(conversation);

        AiConversationService service = new AiConversationService(conversationMapper, messageMapper);

        service.delete(7L, 10L);

        verify(conversationMapper).deleteById(10L);
        verify(messageMapper, never()).delete(any());
    }

    @Test
    void rejectsDeletingOtherUsersConversation() {
        AiConversationMapper conversationMapper = mock(AiConversationMapper.class);
        AiMessageMapper messageMapper = mock(AiMessageMapper.class);
        when(conversationMapper.selectOne(any())).thenReturn(null);

        AiConversationService service = new AiConversationService(conversationMapper, messageMapper);

        assertThatThrownBy(() -> service.delete(7L, 99L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("AI会话不存在");
        verify(conversationMapper, never()).deleteById(99L);
    }
}
