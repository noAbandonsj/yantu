package com.yantu.ai.service;

public sealed interface AiStreamChunk {

    record ThinkingStart() implements AiStreamChunk {}

    record ThinkingDelta(String delta) implements AiStreamChunk {}

    record ThinkingEnd(long durationMs) implements AiStreamChunk {}

    record ToolCall(String name, String args) implements AiStreamChunk {}

    record ToolResult(String name, boolean success, Object result) implements AiStreamChunk {}

    record ContentDelta(String text) implements AiStreamChunk {}
}
