package com.interviewcoach.dto;

import java.time.OffsetDateTime;

public record AttemptDto(
        long id,
        long exerciseId,
        String lessonSlug,
        String answerText,
        OffsetDateTime createdAt,
        FeedbackDto feedback
) {
}
