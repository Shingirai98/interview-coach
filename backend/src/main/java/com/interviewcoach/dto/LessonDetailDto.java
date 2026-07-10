package com.interviewcoach.dto;

import java.util.List;

public record LessonDetailDto(
        String slug,
        String title,
        int ordinal,
        int difficulty,
        String summary,
        String moduleCode,
        String status,
        List<ConceptSectionDto> concepts,
        List<ModelAnswerStepDto> modelAnswerSteps,
        List<ExerciseDto> exercises
) {
}
