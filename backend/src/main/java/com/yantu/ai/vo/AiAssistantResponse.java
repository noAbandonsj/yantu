package com.yantu.ai.vo;

import java.util.List;

public record AiAssistantResponse(AiMessageResponse assistantMessage,
                                  List<AiStructuredCard> structuredCards,
                                  List<Object> autoSavedResults) {
}
