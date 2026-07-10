package com.interviewcoach.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.domain.CoachFeedback;
import com.interviewcoach.dto.FeedbackDimensionDto;
import com.interviewcoach.dto.FeedbackDto;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Maps a stored {@link CoachFeedback} row (feedback_json in the §6.1 model
 * output shape) to the API DTO, enriching each dimension with the label and
 * weight from the exercise's rubric.
 */
@Component
public class FeedbackMapper {

    private final ObjectMapper objectMapper;

    public FeedbackMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public FeedbackDto toDto(CoachFeedback feedback, String rubricJson) {
        JsonNode payload = parse(feedback.getFeedbackJson());
        JsonNode rubric = parse(rubricJson);

        Map<String, JsonNode> rubricByKey = new HashMap<>();
        JsonNode rubricDimensions = rubric.path("dimensions");
        rubricDimensions.forEach(dim -> rubricByKey.put(dim.path("key").asText(), dim));

        List<FeedbackDimensionDto> dimensions = new ArrayList<>();
        payload.path("dimensions").forEach(dim -> {
            String key = dim.path("key").asText();
            JsonNode rubricDim = rubricByKey.get(key);
            dimensions.add(new FeedbackDimensionDto(
                    key,
                    rubricDim != null ? rubricDim.path("label").asText() : key,
                    rubricDim != null ? rubricDim.path("weight").asInt() : null,
                    dim.path("score").asInt(),
                    dim.path("strengths").asText(null),
                    dim.path("gaps").asText(null),
                    dim.path("next_action").asText(null)
            ));
        });

        return new FeedbackDto(
                feedback.getScore(),
                payload.path("summary").asText(null),
                dimensions,
                payload.path("strongest_moment").asText(null),
                payload.path("one_thing_to_fix_first").asText(null),
                payload.path("parse_failed").asBoolean(false),
                feedback.getModelId(),
                feedback.getCreatedAt()
        );
    }

    private JsonNode parse(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Stored feedback/rubric JSON is invalid", e);
        }
    }
}
