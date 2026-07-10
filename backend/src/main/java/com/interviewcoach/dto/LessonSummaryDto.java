package com.interviewcoach.dto;

public record LessonSummaryDto(
        String slug,
        String title,
        int ordinal,
        int difficulty,
        String summary,
        String status,
        Integer bestScore
) {
}
