package com.yantu.ai.service;

import com.yantu.ai.entity.AiConfig;
import com.yantu.ai.entity.AiMessage;
import com.yantu.common.exception.BusinessException;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeTypeUtils;
import org.springframework.util.StringUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Service
public class SpringAiModelClient implements AiModelClient {
    private static final int MAX_HISTORY_MESSAGES = 12;
    private static final String SYSTEM_PROMPT = """
            你是研途助手的学习智能体，只处理学习计划、错题整理、题目识别和学习建议。
            当你生成学习计划时，回复中必须包含一个 json 代码块，格式为：
            {"type":"PLAN_DRAFT","advice":"建议说明","plans":[{"title":"计划标题","subject":"科目","dailyTargetMinutes":60,"remark":"备注"}]}
            当你识别错题时，回复中必须包含一个 json 代码块，格式为：
            {"type":"WRONG_QUESTION_DRAFT","question":{"subject":"科目","title":"标题","content":"题干","answer":"答案","analysis":"解析","difficulty":"MEDIUM"}}
            不要要求用户提供账号、密码、JWT、API Key 或数据库信息。
            """;

    private final AiConfigService configService;

    public SpringAiModelClient(AiConfigService configService) {
        this.configService = configService;
    }

    @Override
    public String chat(AiConfig config, List<AiMessage> history, String userText, Path imagePath) {
        try {
            OpenAiChatModel model = model(config, imagePath == null ? config.getTextModel() : config.getVisionModel());
            List<Message> messages = new ArrayList<>();
            messages.add(new SystemMessage(SYSTEM_PROMPT));
            messages.addAll(historyMessages(history));
            messages.add(userMessage(userText, imagePath));
            ChatResponse response = model.call(new Prompt(messages));
            if (response == null || response.getResult() == null || response.getResult().getOutput() == null) {
                throw new BusinessException(HttpStatus.BAD_GATEWAY, "AI没有返回内容");
            }
            return response.getResult().getOutput().getText();
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "AI调用失败");
        }
    }

    @Override
    public boolean test(AiConfig config) {
        String result = chat(config, List.of(), "请回复：连接正常", null);
        return StringUtils.hasText(result);
    }

    private OpenAiChatModel model(AiConfig config, String modelName) {
        OpenAiApi api = OpenAiApi.builder()
                .baseUrl(config.getBaseUrl())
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
