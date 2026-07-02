package com.yantu.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yantu.ai.entity.AiConfig;
import com.yantu.ai.entity.AiMessage;
import com.yantu.common.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.content.Media;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeTypeUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Service
public class SpringAiModelClient implements AiModelClient {
    private static final Logger log = LoggerFactory.getLogger(SpringAiModelClient.class);
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final int MAX_HISTORY_MESSAGES = 12;
    private static final String SYSTEM_PROMPT = """
            你是研途助手的学习智能体，只处理学习计划、错题整理、题目识别和学习建议。
            当用户明确要求创建、保存或整理学习计划时，调用 create_study_plan 工具。
            当用户上传题目图片、输入题目并要求整理或保存错题时，调用 create_wrong_question 工具。
            工具已经绑定当前登录用户，不要向用户索要 userId、角色或系统权限信息。
            工具调用成功后，用简短自然语言说明已创建的内容。
            不要要求用户提供账号、密码、JWT、API Key 或数据库信息。
            """;

    private final AiConfigService configService;
    private final AiAssistantTools aiAssistantTools;

    public SpringAiModelClient(AiConfigService configService, AiAssistantTools aiAssistantTools) {
        this.configService = configService;
        this.aiAssistantTools = aiAssistantTools;
    }

    @Override
    public String chat(AiConfig config, List<AiMessage> history, String userText, Path imagePath, ToolContext toolContext) {
        try {
            OpenAiChatModel model = model(config, imagePath == null ? config.getTextModel() : config.getVisionModel());
            List<Message> messages = new ArrayList<>();
            messages.add(new SystemMessage(SYSTEM_PROMPT));
            messages.addAll(historyMessages(history));
            messages.add(userMessage(userText, imagePath));
            String content = ChatClient.create(model)
                    .prompt()
                    .messages(messages)
                    .tools(aiAssistantTools)
                    .toolContext(toolContext.getContext())
                    .call()
                    .content();
            if (!StringUtils.hasText(content)) {
                throw new BusinessException(HttpStatus.BAD_GATEWAY, "AI没有返回内容");
            }
            return content;
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("AI 调用失败: baseUrl={}, model={}", config.getBaseUrl(),
                    imagePath == null ? config.getTextModel() : config.getVisionModel(), ex);
            throw new BusinessException(HttpStatus.BAD_GATEWAY, upstreamMessage(ex));
        }
    }

    @Override
    public boolean test(AiConfig config) {
        String result = chat(config, List.of(), "请回复：连接正常", null, new ToolContext(java.util.Map.of()));
        return StringUtils.hasText(result);
    }

    @Override
    public Flux<AiStreamChunk> streamChat(AiConfig config, List<AiMessage> history, String userText, Path imagePath, ToolContext toolContext) {
        try {
            OpenAiChatModel model = model(config, imagePath == null ? config.getTextModel() : config.getVisionModel());
            List<Message> messages = new ArrayList<>();
            messages.add(new SystemMessage(SYSTEM_PROMPT));
            messages.addAll(historyMessages(history));
            messages.add(userMessage(userText, imagePath));

            StreamState state = new StreamState(System.currentTimeMillis());

            return ChatClient.create(model)
                    .prompt()
                    .messages(messages)
                    .tools(aiAssistantTools)
                    .toolContext(toolContext.getContext())
                    .stream()
                    .chatResponse()
                    .flatMapIterable(response -> {
                        if (response == null || response.getResults() == null || response.getResults().isEmpty()) {
                            return List.of();
                        }
                        AssistantMessage output = response.getResults().get(0).getOutput();
                        return chunksFromOutput(output, state);
                    })
                    .doOnError(ex -> log.warn("AI 流式调用失败: baseUrl={}, model={}", config.getBaseUrl(),
                            imagePath == null ? config.getTextModel() : config.getVisionModel(), ex))
                    .onErrorMap(ex -> ex instanceof BusinessException
                            ? ex
                            : new BusinessException(HttpStatus.BAD_GATEWAY, upstreamMessage(ex)));
        } catch (BusinessException ex) {
            return Flux.error(ex);
        } catch (Exception ex) {
            log.warn("AI 流式调用初始化失败: baseUrl={}, model={}", config.getBaseUrl(),
                    imagePath == null ? config.getTextModel() : config.getVisionModel(), ex);
            return Flux.error(new BusinessException(HttpStatus.BAD_GATEWAY, upstreamMessage(ex)));
        }
    }

    static List<AiStreamChunk> chunksFromOutput(AssistantMessage output, StreamState state) {
        if (output == null) {
            return List.of();
        }
        String reasoning = extractReasoning(output);
        if (StringUtils.hasText(reasoning)) {
            if (!state.thinkingStarted) {
                state.thinkingStarted = true;
                return List.of(new AiStreamChunk.ThinkingStart(), new AiStreamChunk.ThinkingDelta(reasoning));
            }
            return List.of(new AiStreamChunk.ThinkingDelta(reasoning));
        }

        List<AiStreamChunk> events = new ArrayList<>();
        String text = output.getText();
        if (state.thinkingStarted && !state.thinkingEnded && StringUtils.hasText(text)) {
            state.thinkingEnded = true;
            events.add(new AiStreamChunk.ThinkingEnd(System.currentTimeMillis() - state.startTime));
        }
        if (output.hasToolCalls()) {
            for (var toolCall : output.getToolCalls()) {
                events.add(new AiStreamChunk.ToolCall(toolCall.name(), toolCall.arguments() == null ? "" : toolCall.arguments()));
            }
        }
        if (StringUtils.hasText(text)) {
            events.add(new AiStreamChunk.ContentDelta(text));
        }
        return events;
    }

    static final class StreamState {
        private final long startTime;
        private boolean thinkingStarted;
        private boolean thinkingEnded;

        StreamState(long startTime) {
            this.startTime = startTime;
        }
    }

    private static String extractReasoning(AssistantMessage output) {
        if (output.getMetadata() != null) {
            Object reasoning = output.getMetadata().get("reasoning_content");
            if (reasoning instanceof String s && !s.isEmpty()) {
                return s;
            }
        }
        return null;
    }

    private OpenAiChatModel model(AiConfig config, String modelName) {
        OpenAiApi api = OpenAiApi.builder()
                .baseUrl(normalizeBaseUrl(config.getBaseUrl()))
                .apiKey(configService.apiKey(config))
                .build();
        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .model(modelName)
                .temperature(0.2)
                .build();
        return OpenAiChatModel.builder()
                .openAiApi(api)
                .defaultOptions(options)
                .build();
    }

    /**
     * Spring AI 的 OpenAiApi 默认 completionsPath 为 /v1/chat/completions，会拼到 baseUrl 之后。
     * 多数 OpenAI 兼容厂商（如阿里云百炼）文档里的 base_url 已含 /v1，直接使用会拼成 /v1/v1/... 返回 404。
     * 这里剥离末尾的 /v1（及多余的斜杠），由 Spring AI 自行补回 /v1。
     */
    static String normalizeBaseUrl(String baseUrl) {
        if (!StringUtils.hasText(baseUrl)) {
            return baseUrl;
        }
        String normalized = baseUrl.trim();
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        if (normalized.endsWith("/v1")) {
            normalized = normalized.substring(0, normalized.length() - 3);
        }
        return normalized;
    }

    static String upstreamMessage(Throwable ex) {
        WebClientResponseException responseException = responseException(ex);
        if (responseException == null) {
            return "AI调用失败";
        }
        String body = responseException.getResponseBodyAsString(StandardCharsets.UTF_8);
        if (!StringUtils.hasText(body)) {
            return "AI调用失败";
        }
        try {
            JsonNode root = JSON.readTree(body);
            JsonNode nested = root.path("error").path("message");
            if (nested.isTextual() && StringUtils.hasText(nested.asText())) {
                return nested.asText();
            }
            JsonNode message = root.path("message");
            if (message.isTextual() && StringUtils.hasText(message.asText())) {
                return message.asText();
            }
        } catch (Exception ignored) {
            // Some compatible providers return non-JSON errors.
        }
        return "AI调用失败";
    }

    private static WebClientResponseException responseException(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof WebClientResponseException responseException) {
                return responseException;
            }
            current = current.getCause();
        }
        return null;
    }

    private List<Message> historyMessages(List<AiMessage> history) {
        if (history == null || history.isEmpty()) {
            return List.of();
        }
        return history.stream()
                .filter(message -> StringUtils.hasText(message.getContent()))
                .skip(Math.max(0, history.size() - MAX_HISTORY_MESSAGES))
                .map(this::toSpringMessage)
                .toList();
    }

    private Message toSpringMessage(AiMessage message) {
        if ("ASSISTANT".equals(message.getRole())) {
            return new AssistantMessage(message.getContent());
        }
        return new UserMessage(message.getContent());
    }

    private UserMessage userMessage(String userText, Path imagePath) {
        if (imagePath == null) {
            return new UserMessage(userText);
        }
        if (!Files.exists(imagePath)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "图片文件不存在");
        }
        Media media = new Media(MimeTypeUtils.parseMimeType(contentType(imagePath)), new FileSystemResource(imagePath));
        return UserMessage.builder()
                .text(userText)
                .media(media)
                .build();
    }

    private String contentType(Path imagePath) {
        String name = imagePath.getFileName().toString().toLowerCase();
        if (name.endsWith(".png")) {
            return "image/png";
        }
        if (name.endsWith(".webp")) {
            return "image/webp";
        }
        return "image/jpeg";
    }
}
