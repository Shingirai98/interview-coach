package com.interviewcoach.seed;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

/**
 * Shape of a lesson seed JSON file (src/main/resources/seed/*.json).
 * Long markdown / Mermaid fields may be either a plain string or an array of
 * lines (joined with newlines on import) so seed files stay hand-editable.
 */
public record LessonSeedFile(
        String module,
        String slug,
        String title,
        int ordinal,
        int difficulty,
        JsonNode summary,
        List<ConceptSeed> concepts,
        List<StepSeed> modelAnswerSteps,
        List<ExerciseSeed> exercises
) {

    public record ConceptSeed(int ordinal, String title, JsonNode bodyMd, JsonNode diagramMermaid) {
    }

    public record StepSeed(int ordinal, String title, JsonNode narrationMd, JsonNode diagramMermaid) {
    }

    public record ExerciseSeed(int ordinal, String kind, JsonNode promptMd, JsonNode rubric) {
    }
}
