package com.interviewcoach.seed;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Validates the rubric shape defined in spec §6 before it is persisted, so a
 * malformed seed fails at import time rather than at AI-feedback time (M2).
 */
public final class RubricValidator {

    private RubricValidator() {
    }

    public static void validate(JsonNode rubric) {
        if (rubric == null || !rubric.isObject()) {
            throw new IllegalArgumentException("Rubric must be a JSON object");
        }
        JsonNode dimensions = rubric.get("dimensions");
        if (dimensions == null || !dimensions.isArray() || dimensions.isEmpty()) {
            throw new IllegalArgumentException("Rubric must have a non-empty 'dimensions' array");
        }
        int weightSum = 0;
        for (JsonNode dimension : dimensions) {
            for (String field : new String[]{"key", "label", "weight"}) {
                if (!dimension.hasNonNull(field)) {
                    throw new IllegalArgumentException("Rubric dimension is missing '%s': %s".formatted(field, dimension));
                }
            }
            int weight = dimension.get("weight").asInt();
            if (weight <= 0) {
                throw new IllegalArgumentException("Rubric dimension weight must be positive: " + dimension);
            }
            weightSum += weight;
        }
        if (weightSum != 100) {
            throw new IllegalArgumentException("Rubric dimension weights must sum to 100, got " + weightSum);
        }
    }
}
