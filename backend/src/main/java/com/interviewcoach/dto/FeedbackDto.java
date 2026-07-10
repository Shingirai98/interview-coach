package com.interviewcoach.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record FeedbackDto(
        int overallScore,
        String summary,
        List<FeedbackDimensionDto> dimensions,
        String strongestMoment,
        String oneThingToFixFirst,
        boolean parseFailed,
        String modelId,
        OffsetDateTime createdAt
) {
}
