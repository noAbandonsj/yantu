package com.yantu.ai.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class SpringAiModelClientTest {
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
