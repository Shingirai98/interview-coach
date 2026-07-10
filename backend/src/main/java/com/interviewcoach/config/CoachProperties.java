package com.interviewcoach.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * AI coach configuration. The endpoints themselves are built in M2; the
 * properties exist now so deployment config doesn't change when M2 lands.
 * {@code apiKey} is bound from the ANTHROPIC_API_KEY environment variable
 * (see application.yml) and must never be logged.
 */
@ConfigurationProperties(prefix = "coach")
public record CoachProperties(
        String modelId,
        String apiKey,
        int maxFeedbackTokens,
        int maxChatTokens
) {
}
