package com.interviewcoach.coach;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

/**
 * Parses and validates the model's feedback output against the §6.1 contract:
 * fences stripped defensively, overall/dimension scores in 0..100, and one
 * entry per rubric dimension (matched by key).
 */
@Component
public class FeedbackParser {

    private final ObjectMapper objectMapper;

    public FeedbackParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public JsonNode parse(String rawModelOutput, JsonNode rubric) {
        JsonNode payload = readJson(stripFences(rawModelOutput));

        requireScore(payload, "overall_score");

        JsonNode dimensions = payload.path("dimensions");
        if (!dimensions.isArray() || dimensions.isEmpty()) {
            throw new FeedbackParseException("'dimensions' must be a non-empty array");
        }

        Set<String> rubricKeys = new HashSet<>();
        rubric.path("dimensions").forEach(dim -> rubricKeys.add(dim.path("key").asText()));

        Set<String> seen = new HashSet<>();
        for (JsonNode dimension : dimensions) {
            String key = dimension.path("key").asText("");
            if (!rubricKeys.contains(key)) {
                throw new FeedbackParseException("Unknown rubric dimension key '%s'".formatted(key));
            }
            if (!seen.add(key)) {
                throw new FeedbackParseException("Duplicate dimension key '%s'".formatted(key));
            }
            requireScore(dimension, "score");
        }
        if (!seen.equals(rubricKeys)) {
            Set<String> missing = new HashSet<>(rubricKeys);
            missing.removeAll(seen);
            throw new FeedbackParseException("Missing rubric dimensions: " + missing);
        }

        if (payload.path("summary").asText("").isBlank()) {
            throw new FeedbackParseException("'summary' is required");
        }

        return payload;
    }

    /** The §6.1 fallback payload stored when parsing fails twice: score 0 + flag. */
    public JsonNode fallbackPayload(String reason) {
        var node = objectMapper.createObjectNode();
        node.put("parse_failed", true);
        node.put("overall_score", 0);
        node.put("summary", "The coach's response could not be parsed (" + reason
                + "). The raw output was stored; try requesting feedback again.");
        node.putArray("dimensions");
        return node;
    }

    static String stripFences(String raw) {
        String trimmed = raw == null ? "" : raw.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            if (firstNewline > 0) {
                trimmed = trimmed.substring(firstNewline + 1);
            }
            int closing = trimmed.lastIndexOf("```");
            if (closing >= 0) {
                trimmed = trimmed.substring(0, closing);
            }
            trimmed = trimmed.trim();
        }
        return trimmed;
    }

    private JsonNode readJson(String text) {
        try {
            JsonNode node = objectMapper.readTree(text);
            if (!node.isObject()) {
                throw new FeedbackParseException("Output is not a JSON object");
            }
            return node;
        } catch (JsonProcessingException e) {
            throw new FeedbackParseException("Output is not valid JSON: " + e.getOriginalMessage(), e);
        }
    }

    private int requireScore(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (!value.isIntegralNumber()) {
            throw new FeedbackParseException("'%s' must be an integer".formatted(field));
        }
        int score = value.asInt();
        if (score < 0 || score > 100) {
            throw new FeedbackParseException("'%s' must be within 0..100, got %d".formatted(field, score));
        }
        return score;
    }
}
