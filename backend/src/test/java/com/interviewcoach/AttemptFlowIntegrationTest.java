package com.interviewcoach;

import com.interviewcoach.coach.CoachModelClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * End-to-end attempt → AI feedback flow against real Postgres, with the
 * model client mocked (§11: "mock the Anthropic client in tests").
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AttemptFlowIntegrationTest {

    private static final String MODEL_OUTPUT = """
            {"overall_score":78,"summary":"Solid structure, thin on operations.","dimensions":[
              {"key":"clarifying_questions","score":85,"strengths":"numbers stated","gaps":"none","next_action":"keep"},
              {"key":"baseline","score":90,"strengths":"clean 3-tier","gaps":"none","next_action":"keep"},
              {"key":"scaling","score":80,"strengths":"cache + LB","gaps":"no hit-rate math","next_action":"estimate"},
              {"key":"consistency","score":70,"strengths":"TTL named","gaps":"no invalidation story","next_action":"study events"},
              {"key":"resilience","score":65,"strengths":"redis-down path","gaps":"no broker durability","next_action":"failure drills"},
              {"key":"observability","score":75,"strengths":"P95 named","gaps":"no invalidation lag","next_action":"define SLIs"}
            ],"strongest_moment":"the cache-aside walkthrough","one_thing_to_fix_first":"tell the invalidation story"}
            """;

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @TestConfiguration
    static class NoErrorRestTemplate {
        @Bean
        RestTemplate restTemplate() {
            RestTemplate template = new RestTemplate();
            template.setErrorHandler(new org.springframework.web.client.DefaultResponseErrorHandler() {
                @Override
                public boolean hasError(org.springframework.http.client.ClientHttpResponse response) {
                    return false;
                }
            });
            return template;
        }
    }

    @LocalServerPort
    int port;

    @Autowired
    RestTemplate rest;

    @MockBean
    CoachModelClient modelClient;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @SuppressWarnings("unchecked")
    private long hotelExerciseId() {
        Map<String, Object> lesson =
                rest.getForEntity(url("/api/lessons/hotel-availability-pricing"), Map.class).getBody();
        List<Map<String, Object>> exercises = (List<Map<String, Object>>) lesson.get("exercises");
        return ((Number) exercises.getFirst().get("id")).longValue();
    }

    private ResponseEntity<Map> postJson(String path, Object body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return rest.exchange(url(path), HttpMethod.POST, new HttpEntity<>(body, headers), Map.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void fullAttemptFeedbackFlow() {
        when(modelClient.complete(anyString(), anyString())).thenReturn(MODEL_OUTPUT);
        long exerciseId = hotelExerciseId();

        // 1. submit an attempt
        ResponseEntity<Map> created = postJson(
                "/api/exercises/" + exerciseId + "/attempts",
                Map.of("answerText", "I would start with a 3-tier baseline, then add Redis..."));
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        long attemptId = ((Number) created.getBody().get("id")).longValue();
        assertThat(created.getBody().get("feedback")).isNull();

        // 2. request feedback
        ResponseEntity<Map> feedback = postJson("/api/attempts/" + attemptId + "/feedback", Map.of());
        assertThat(feedback.getStatusCode().value()).isEqualTo(200);
        assertThat(feedback.getBody().get("overallScore")).isEqualTo(78);
        List<Map<String, Object>> dimensions = (List<Map<String, Object>>) feedback.getBody().get("dimensions");
        assertThat(dimensions).hasSize(6);
        assertThat(dimensions.getFirst()).containsKeys("key", "label", "weight", "score", "strengths", "gaps");
        assertThat(feedback.getBody().get("oneThingToFixFirst")).isEqualTo("tell the invalidation story");

        // 3. repeat call is idempotent — model not called again
        ResponseEntity<Map> repeat = postJson("/api/attempts/" + attemptId + "/feedback", Map.of());
        assertThat(repeat.getBody().get("overallScore")).isEqualTo(78);
        verify(modelClient, times(1)).complete(anyString(), anyString());

        // 4. attempt now carries the feedback
        Map<String, Object> attempt = rest.getForEntity(url("/api/attempts/" + attemptId), Map.class).getBody();
        assertThat(((Map<String, Object>) attempt.get("feedback")).get("overallScore")).isEqualTo(78);

        // 5. best score reflected in lesson list / progress
        List<Map<String, Object>> lessons =
                rest.getForEntity(url("/api/lessons?module=SYSTEM_DESIGN"), List.class).getBody();
        Map<String, Object> hotel = lessons.stream()
                .filter(l -> l.get("slug").equals("hotel-availability-pricing")).findFirst().orElseThrow();
        assertThat(hotel.get("bestScore")).isEqualTo(78);
    }

    @Test
    void blankAnswerIsRejectedWithProblemJson() {
        long exerciseId = hotelExerciseId();

        ResponseEntity<Map> response = postJson(
                "/api/exercises/" + exerciseId + "/attempts", Map.of("answerText", "  "));

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).containsEntry("status", 400);
    }

    @Test
    void feedbackForUnknownAttemptIs404() {
        ResponseEntity<Map> response = postJson("/api/attempts/999999/feedback", Map.of());

        assertThat(response.getStatusCode().value()).isEqualTo(404);
    }

    @Test
    @SuppressWarnings("unchecked")
    void unparsableModelOutputFallsBackToFlaggedZeroScore() {
        when(modelClient.complete(anyString(), anyString())).thenReturn("I think it's a great answer!");
        long exerciseId = hotelExerciseId();

        long attemptId = ((Number) postJson(
                "/api/exercises/" + exerciseId + "/attempts",
                Map.of("answerText", "another answer")).getBody().get("id")).longValue();
        ResponseEntity<Map> feedback = postJson("/api/attempts/" + attemptId + "/feedback", Map.of());

        assertThat(feedback.getStatusCode().value()).isEqualTo(200);
        assertThat(feedback.getBody().get("parseFailed")).isEqualTo(true);
        assertThat(feedback.getBody().get("overallScore")).isEqualTo(0);
        // one original call + one corrective retry
        verify(modelClient, times(2)).complete(anyString(), anyString());
    }
}
