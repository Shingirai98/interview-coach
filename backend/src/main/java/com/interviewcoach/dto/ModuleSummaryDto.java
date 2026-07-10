package com.interviewcoach.dto;

public record ModuleSummaryDto(
        String code,
        String title,
        int phase,
        long lessonCount,
        long completedCount
) {
}
