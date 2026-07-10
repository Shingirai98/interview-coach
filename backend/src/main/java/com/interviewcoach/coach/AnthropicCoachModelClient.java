package com.interviewcoach.coach;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicException;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.interviewcoach.config.CoachProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.stream.Collectors;

/**
 * Real Anthropic-backed implementation. API usage verified against
 * https://platform.claude.com/docs/en/cli-sdks-libraries/sdks/java
 * (anthropic-java 2.47.1, 2026-07-10).
 *
 * Spec §6.3: 60s timeout, 1 retry on 429/5xx (the SDK retries those itself),
 * max_tokens capped from config, model swappable via coach.model-id. The API
 * key is never logged.
 */
@Component
public class AnthropicCoachModelClient implements CoachModelClient {

    private final CoachProperties properties;
    private volatile AnthropicClient client;

    public AnthropicCoachModelClient(CoachProperties properties) {
        this.properties = properties;
    }

    @Override
    public String complete(String systemPrompt, String userMessage) {
        if (properties.apiKey() == null || properties.apiKey().isBlank()) {
            throw new CoachUnavailableException(
                    "AI coach is not configured: set ANTHROPIC_API_KEY to enable feedback");
        }

        MessageCreateParams params = MessageCreateParams.builder()
                .model(properties.modelId())
                .maxTokens((long) properties.maxFeedbackTokens())
                .system(systemPrompt)
                .addUserMessage(userMessage)
                .build();

        try {
            Message message = client().messages().create(params);
            return message.content().stream()
                    .flatMap(block -> block.text().stream())
                    .map(text -> text.text())
                    .collect(Collectors.joining("\n"));
        } catch (AnthropicException e) {
            throw new CoachUpstreamException("Model API call failed: " + e.getMessage(), e);
        }
    }

    private AnthropicClient client() {
        AnthropicClient existing = client;
        if (existing == null) {
            synchronized (this) {
                if (client == null) {
                    client = AnthropicOkHttpClient.builder()
                            .apiKey(properties.apiKey())
                            .timeout(Duration.ofSeconds(60))
                            .maxRetries(1)
                            .build();
                }
                existing = client;
            }
        }
        return existing;
    }
}
