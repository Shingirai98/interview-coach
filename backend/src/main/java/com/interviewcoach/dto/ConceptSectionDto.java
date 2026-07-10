package com.interviewcoach.dto;

public record ConceptSectionDto(
        int ordinal,
        String title,
        String bodyMd,
        String diagramMermaid
) {
}
