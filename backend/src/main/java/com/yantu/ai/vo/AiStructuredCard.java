package com.yantu.ai.vo;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public record AiStructuredCard(String type, JsonNode payload, List<String> missingFields) {
}
