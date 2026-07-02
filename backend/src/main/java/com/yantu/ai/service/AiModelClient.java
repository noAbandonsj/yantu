package com.yantu.ai.service;

import com.yantu.ai.entity.AiConfig;
import com.yantu.ai.entity.AiMessage;
import org.springframework.ai.chat.model.ToolContext;
import reactor.core.publisher.Flux;

import java.nio.file.Path;
import java.util.List;

public interface AiModelClient {
    String chat(AiConfig config, List<AiMessage> history, String userText, Path imagePath, ToolContext toolContext);

    Flux<AiStreamChunk> streamChat(AiConfig config, List<AiMessage> history, String userText, Path imagePath, ToolContext toolContext);

    boolean test(AiConfig config);
}
