package com.yantu.ai.service;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.http.HttpHeaders;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SpringAiModelClientTest {
    @Test
    void preservesFirstContentChunkAfterThinkingEnds() {
        SpringAiModelClient.StreamState state = new SpringAiModelClient.StreamState(System.currentTimeMillis());

        List<AiStreamChunk> thinking = SpringAiModelClient.chunksFromOutput(
                new AssistantMessage("", Map.of("reasoning_content", "先分析")), state);
        List<AiStreamChunk> answer = SpringAiModelClient.chunksFromOutput(new AssistantMessage("答案"), state);

        assertThat(thinking).containsExactly(
                new AiStreamChunk.ThinkingStart(),
                new AiStreamChunk.ThinkingDelta("先分析"));
        assertThat(answer).hasSize(2);
        assertThat(answer.get(0)).isInstanceOf(AiStreamChunk.ThinkingEnd.class);
        assertThat(answer.get(1)).isEqualTo(new AiStreamChunk.ContentDelta("答案"));
    }

    @Test
    void emitsContentChunkWhenNoThinkingMetadataExists() {
        SpringAiModelClient.StreamState state = new SpringAiModelClient.StreamState(System.currentTimeMillis());

        assertThat(SpringAiModelClient.chunksFromOutput(new AssistantMessage("直接回答"), state))
                .containsExactly(new AiStreamChunk.ContentDelta("直接回答"));
    }

    @Test
    void stripsTrailingV1FromBaseUrl() {
        // 阿里云百炼等厂商文档里的 base_url 已含 /v1，Spring AI 会再补 /v1，需剥离末尾 /v1。
        assertThat(SpringAiModelClient.normalizeBaseUrl(
                "https://ws-349aevl43vx6m0h5.cn-beijing.maas.aliyuncs.com/compatible-mode/v1"))
                .isEqualTo("https://ws-349aevl43vx6m0h5.cn-beijing.maas.aliyuncs.com/compatible-mode");
    }

    @Test
    void stripsTrailingSlashBeforeV1() {
        assertThat(SpringAiModelClient.normalizeBaseUrl("https://api.example.com/v1/"))
                .isEqualTo("https://api.example.com");
    }

    @Test
    void leavesBaseUrlWithoutV1Unchanged() {
        assertThat(SpringAiModelClient.normalizeBaseUrl("https://api.openai.com"))
                .isEqualTo("https://api.openai.com");
    }

    @Test
    void doesNotStripV1ThatIsNotTheVersionSegment() {
        // /api/v1/something 不以 /v1 结尾，不应被剥离。
        assertThat(SpringAiModelClient.normalizeBaseUrl("https://api.example.com/api/v1/something"))
                .isEqualTo("https://api.example.com/api/v1/something");
    }

    @Test
    void extractsProviderErrorMessageFromOpenAiCompatibleResponse() {
        WebClientResponseException exception = WebClientResponseException.create(
                400,
                "Bad Request",
                HttpHeaders.EMPTY,
                """
                        {"error":{"message":"The image length and width do not meet the model restrictions."}}
                        """.getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8);

        assertThat(SpringAiModelClient.upstreamMessage(exception))
                .isEqualTo("The image length and width do not meet the model restrictions.");
    }
}
