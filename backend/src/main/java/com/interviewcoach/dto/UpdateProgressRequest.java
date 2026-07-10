package com.interviewcoach.dto;

import com.interviewcoach.domain.ProgressSnapshot;
import jakarta.validation.constraints.NotNull;

public record UpdateProgressRequest(
        @NotNull(message = "status is required")
        ProgressSnapshot.Status status
) {
}
