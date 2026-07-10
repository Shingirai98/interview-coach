package com.interviewcoach.coach;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.config.CoachProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Opt-in live smoke test against the real Anthropic API (§11). Skipped unless
 * both env vars are set:
 *
 *   ANTHROPIC_LIVE_TEST=true ANTHROPIC_API_KEY=sk-... ./gradlew test --tests CoachLiveTest
 */
@EnabledIfEnvironmentVariable(named = "ANTHROPIC_LIVE_TEST", matches = "true")
class CoachLiveTest {

    @Test
    void liveFeedbackRoundTripParses() throws Exception {
        String apiKey = System.getenv("ANTHROPIC_API_KEY");
        assertThat(apiKey).as("ANTHROPIC_API_KEY must be set for the live test").isNotBlank();
        String modelId = System.getenv().getOrDefault("COACH_MODEL_ID", "claude-sonnet-5");

        CoachProperties properties = new CoachProperties(modelId, apiKey, 2000, 1000);
        AnthropicCoachModelClient client = new AnthropicCoachModelClient(properties);
        PromptBuilder prompts = new PromptBuilder();
        ObjectMapper mapper = new ObjectMapper();

        String rubric = """
                {"dimensions":[
                  {"key":"baseline","label":"Started with a simple baseline","weight":50},
                  {"key":"scaling","label":"Addressed scale","weight":50}
                ]}
                """;
        String output = client.complete(
                prompts.feedbackSystemPrompt(),
                prompts.feedbackUserMessage(
                        "Foundations", "The 5-step method.",
                        "Design a URL shortener.",
                        rubric,
                        "I would use one API server writing to Postgres, and add a Redis cache "
                                + "for redirects because reads outnumber writes 100:1."));

        JsonNode payload = new FeedbackParser(mapper).parse(output, mapper.readTree(rubric));

        assertThat(payload.get("overall_score").asInt()).isBetween(0, 100);
        assertThat(payload.get("dimensions")).hasSize(2);
    }
}
