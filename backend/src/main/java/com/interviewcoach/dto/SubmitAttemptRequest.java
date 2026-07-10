package com.interviewcoach.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SubmitAttemptRequest(
        @NotBlank(message = "answerText is required")
        @Size(max = 40_000, message = "answerText must be at most 40000 characters")
        String answerText
) {
}
