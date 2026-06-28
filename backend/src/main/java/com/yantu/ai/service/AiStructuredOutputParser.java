package com.yantu.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yantu.ai.vo.AiStructuredCard;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class AiStructuredOutputParser {
    private static final Pattern JSON_BLOCK = Pattern.compile("```json\\s*([\\s\\S]*?)\\s*```", Pattern.CASE_INSENSITIVE);
    private static final List<String> SUPPORTED_TYPES = List.of("PLAN_DRAFT", "WRONG_QUESTION_DRAFT");

    private final ObjectMapper objectMapper;

    public AiStructuredOutputParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<AiStructuredCard> parse(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        List<String> candidates = candidates(text);
        List<AiStructuredCard> cards = new ArrayList<>();
        for (String candidate : candidates) {
            parseCandidate(candidate, cards);
        }
        return cards;
    }

    private List<String> candidates(String text) {
        List<String> result = new ArrayList<>();
        Matcher matcher = JSON_BLOCK.matcher(text);
        while (matcher.find()) {
            result.add(matcher.group(1));
        }
        if (!result.isEmpty()) {
            return result;
        }
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start >= 0 && end > start) {
            result.add(text.substring(start, end + 1));
        }
        return result;
    }

    private void parseCandidate(String candidate, List<AiStructuredCard> cards) {
        try {
            JsonNode payload = objectMapper.readTree(candidate);
            String type = payload.path("type").asText("");
            if (SUPPORTED_TYPES.contains(type)) {
                cards.add(new AiStructuredCard(type, payload, missingFields(type, payload)));
            }
        } catch (Exception ignored) {
            // Invalid model JSON is treated as a plain assistant reply.
        }
    }

    private List<String> missingFields(String type, JsonNode payload) {
        if ("PLAN_DRAFT".equals(type)) {
            return missingPlanFields(payload);
        }
        if ("WRONG_QUESTION_DRAFT".equals(type)) {
            return missingQuestionFields(payload.path("question"));
        }
        return List.of();
    }

    private List<String> missingPlanFields(JsonNode payload) {
        List<String> missing = new ArrayList<>();
        JsonNode plans = payload.path("plans");
        if (!plans.isArray() || plans.isEmpty()) {
            missing.add("plans");
            return missing;
        }
        for (JsonNode plan : plans) {
            requireText(plan, "title", missing);
            requireText(plan, "subject", missing);
            if (!plan.hasNonNull("dailyTargetMinutes") || plan.path("dailyTargetMinutes").asInt(0) <= 0) {
                missing.add("dailyTargetMinutes");
            }
        }
        return missing.stream().distinct().toList();
    }

    private List<String> missingQuestionFields(JsonNode question) {
        List<String> missing = new ArrayList<>();
        requireText(question, "subject", missing);
        requireText(question, "title", missing);
        if (!hasText(question, "content") && !hasText(question, "imageUrl")) {
            missing.add("content");
        }
        return missing;
    }

    private void requireText(JsonNode node, String field, List<String> missing) {
        if (!hasText(node, field)) {
            missing.add(field);
        }
    }

    private boolean hasText(JsonNode node, String field) {
        return node.hasNonNull(field) && !node.path(field).asText("").isBlank();
    }
}
