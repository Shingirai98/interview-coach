package com.interviewcoach.seed;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RubricValidatorTest {

    private final ObjectMapper mapper = new ObjectMapper();

    private JsonNode json(String content) {
        try {
            return mapper.readTree(content);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(e);
        }
    }

    @Test
    void acceptsSpecShapedRubric() {
        JsonNode rubric = json("""
                {"dimensions": [
                  {"key": "clarifying_questions", "label": "Asked clarifying questions", "weight": 40},
                  {"key": "baseline", "label": "Baseline first", "weight": 60}
                ]}
                """);
        assertThatCode(() -> RubricValidator.validate(rubric)).doesNotThrowAnyException();
    }

    @Test
    void rejectsWeightsNotSummingTo100() {
        JsonNode rubric = json("""
                {"dimensions": [
                  {"key": "a", "label": "A", "weight": 50},
                  {"key": "b", "label": "B", "weight": 40}
                ]}
                """);
        assertThatThrownBy(() -> RubricValidator.validate(rubric))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sum to 100");
    }

    @Test
    void rejectsMissingDimensionFields() {
        JsonNode rubric = json("""
                {"dimensions": [{"key": "a", "weight": 100}]}
                """);
        assertThatThrownBy(() -> RubricValidator.validate(rubric))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("label");
    }

    @Test
    void rejectsEmptyDimensions() {
        assertThatThrownBy(() -> RubricValidator.validate(json("{\"dimensions\": []}")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsNonObjectRubric() {
        assertThatThrownBy(() -> RubricValidator.validate(json("[]")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
