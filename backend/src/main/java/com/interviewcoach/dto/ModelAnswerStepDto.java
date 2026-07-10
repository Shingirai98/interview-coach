package com.interviewcoach.dto;

public record ModelAnswerStepDto(
        int ordinal,
        String title,
        String narrationMd,
        String diagramMermaid
) {
}
