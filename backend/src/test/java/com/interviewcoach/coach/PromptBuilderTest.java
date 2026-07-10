package com.interviewcoach.coach;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PromptBuilderTest {

    private final PromptBuilder builder = new PromptBuilder();

    @Test
    void systemPromptDemandsRawJsonInSpecShape() {
        String system = builder.feedbackSystemPrompt();

        assertThat(system).contains("RAW JSON ONLY");
        assertThat(system).contains("overall_score");
        assertThat(system).contains("one_thing_to_fix_first");
        assertThat(system).contains("strongest_moment");
        assertThat(system).contains("next_action");
        assertThat(system).contains("every rubric dimension");
    }

    @Test
    void userMessageEmbedsAllContext() {
        String message = builder.feedbackUserMessage(
                "Hotel Availability",
                "The flagship lesson.",
                "Design the system.",
                "{\"dimensions\":[{\"key\":\"scaling\",\"label\":\"Scale\",\"weight\":100}]}",
                "My answer: cache everything."
        );

        assertThat(message).contains("Hotel Availability");
        assertThat(message).contains("The flagship lesson.");
        assertThat(message).contains("Design the system.");
        assertThat(message).contains("\"key\":\"scaling\"");
        assertThat(message).contains("My answer: cache everything.");
        // ordering: rubric before answer so the model reads criteria first
        assertThat(message.indexOf("Scoring rubric")).isLessThan(message.indexOf("Candidate's answer"));
    }

    @Test
    void correctiveMessageNamesTheParseError() {
        String message = builder.correctiveMessage("'summary' is required");

        assertThat(message).contains("'summary' is required");
        assertThat(message).contains("RAW JSON ONLY");
    }
}
