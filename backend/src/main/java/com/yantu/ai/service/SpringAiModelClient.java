package com.yantu.ai.service;

import com.yantu.ai.entity.AiConfig;
import com.yantu.ai.entity.AiMessage;
import com.yantu.common.exception.BusinessException;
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

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Service
public class SpringAiModelClient implements AiModelClient {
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
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "AI调用失败");
        }
    }

    @Override
    public boolean test(AiConfig config) {
        String result = chat(config, List.of(), "请回复：连接正常", null, new ToolContext(java.util.Map.of()));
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
