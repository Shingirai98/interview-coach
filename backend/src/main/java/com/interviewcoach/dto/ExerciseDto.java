package com.interviewcoach.dto;

import com.fasterxml.jackson.databind.JsonNode;

public record ExerciseDto(
        long id,
        int ordinal,
        String kind,
        String promptMd,
        JsonNode rubric
) {
}
