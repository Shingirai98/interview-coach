package com.interviewcoach.dto;

public record FeedbackDimensionDto(
        String key,
        String label,
        Integer weight,
        int score,
        String strengths,
        String gaps,
        String nextAction
) {
}
