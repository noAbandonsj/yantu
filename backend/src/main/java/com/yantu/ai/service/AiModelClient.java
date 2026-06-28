package com.yantu.ai.service;

import com.yantu.ai.entity.AiConfig;
import com.yantu.ai.entity.AiMessage;

import java.nio.file.Path;
import java.util.List;

public interface AiModelClient {
    String chat(AiConfig config, List<AiMessage> history, String userText, Path imagePath);

    boolean test(AiConfig config);
}
