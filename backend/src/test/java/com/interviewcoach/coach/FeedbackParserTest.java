package com.interviewcoach.coach;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FeedbackParserTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private final FeedbackParser parser = new FeedbackParser(mapper);

    private JsonNode rubric() throws Exception {
        return mapper.readTree("""
                {"dimensions":[
                  {"key":"baseline","label":"Baseline","weight":50},
                  {"key":"scaling","label":"Scaling","weight":50}
                ]}
                """);
    }

    private static final String VALID = """
            {"overall_score":75,"summary":"Good baseline, thin on scale.","dimensions":[
              {"key":"baseline","score":90,"strengths":"clear","gaps":"none","next_action":"keep"},
              {"key":"scaling","score":60,"strengths":"cache named","gaps":"no numbers","next_action":"estimate QPS"}
            ],"strongest_moment":"API-first","one_thing_to_fix_first":"define scale"}
            """;

    @Test
    void acceptsValidPayload() throws Exception {
        JsonNode payload = parser.parse(VALID, rubric());

        assertThat(payload.get("overall_score").asInt()).isEqualTo(75);
        assertThat(payload.get("dimensions")).hasSize(2);
    }

    @Test
    void stripsMarkdownFencesDefensively() throws Exception {
        String fenced = "```json\n" + VALID + "\n```";

        JsonNode payload = parser.parse(fenced, rubric());

        assertThat(payload.get("overall_score").asInt()).isEqualTo(75);
    }

    @Test
    void rejectsNonJsonOutput() throws Exception {
        JsonNode rubric = rubric();
        assertThatThrownBy(() -> parser.parse("Here is my assessment: great job!", rubric))
                .isInstanceOf(FeedbackParseException.class)
                .hasMessageContaining("not valid JSON");
    }

    @Test
    void rejectsScoresOutOfRange() throws Exception {
        String bad = VALID.replace("\"overall_score\":75", "\"overall_score\":140");
        JsonNode rubric = rubric();

        assertThatThrownBy(() -> parser.parse(bad, rubric))
                .isInstanceOf(FeedbackParseException.class)
                .hasMessageContaining("0..100");
    }

    @Test
    void rejectsMissingRubricDimension() throws Exception {
        String missing = """
                {"overall_score":75,"summary":"ok","dimensions":[
                  {"key":"baseline","score":90}
                ]}
                """;
        JsonNode rubric = rubric();

        assertThatThrownBy(() -> parser.parse(missing, rubric))
                .isInstanceOf(FeedbackParseException.class)
                .hasMessageContaining("scaling");
    }

    @Test
    void rejectsUnknownDimensionKey() throws Exception {
        String unknown = VALID.replace("\"key\":\"scaling\"", "\"key\":\"vibes\"");
        JsonNode rubric = rubric();

        assertThatThrownBy(() -> parser.parse(unknown, rubric))
                .isInstanceOf(FeedbackParseException.class)
                .hasMessageContaining("vibes");
    }

    @Test
    void rejectsBlankSummary() throws Exception {
        String noSummary = VALID.replace("\"summary\":\"Good baseline, thin on scale.\"", "\"summary\":\"\"");
        JsonNode rubric = rubric();

        assertThatThrownBy(() -> parser.parse(noSummary, rubric))
                .isInstanceOf(FeedbackParseException.class)
                .hasMessageContaining("summary");
    }

    @Test
    void fallbackPayloadIsFlaggedAndZeroScored() {
        JsonNode fallback = parser.fallbackPayload("boom");

        assertThat(fallback.get("parse_failed").asBoolean()).isTrue();
        assertThat(fallback.get("overall_score").asInt()).isZero();
        assertThat(fallback.get("summary").asText()).contains("boom");
    }
}
