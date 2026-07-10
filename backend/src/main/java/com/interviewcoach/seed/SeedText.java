package com.interviewcoach.seed;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

public final class SeedText {

    private SeedText() {
    }

    /**
     * Seed files may express multi-line text as a JSON array of lines. Returns
     * the plain string, the lines joined with '\n', or null for absent values.
     */
    public static String joined(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        if (node.isTextual()) {
            return node.asText();
        }
        if (node.isArray()) {
            List<String> lines = new ArrayList<>();
            node.forEach(line -> lines.add(line.asText()));
            return String.join("\n", lines);
        }
        throw new IllegalArgumentException("Expected string or array of strings, got: " + node.getNodeType());
    }
}
