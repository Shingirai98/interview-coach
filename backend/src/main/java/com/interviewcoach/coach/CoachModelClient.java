package com.interviewcoach.coach;

/**
 * Thin abstraction over the model API so services can be tested with a fake
 * (§11: "mock the Anthropic client in tests").
 */
public interface CoachModelClient {

    /**
     * Sends one system + user turn and returns the model's text output.
     *
     * @throws CoachUnavailableException when no API key is configured
     * @throws CoachUpstreamException    when the API call fails after retries
     */
    String complete(String systemPrompt, String userMessage);
}
