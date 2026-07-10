package com.interviewcoach.dto;

import java.time.OffsetDateTime;

public record ProgressDto(
        String lessonSlug,
        String lessonTitle,
        String moduleCode,
        String status,
        Integer bestScore,
        OffsetDateTime updatedAt
) {
}
