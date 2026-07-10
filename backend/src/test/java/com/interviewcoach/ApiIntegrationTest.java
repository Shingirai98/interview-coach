package com.interviewcoach;

import com.interviewcoach.repo.ConceptSectionRepository;
import com.interviewcoach.repo.ExerciseRepository;
import com.interviewcoach.repo.ModelAnswerStepRepository;
import com.interviewcoach.seed.SeedImporter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Full-stack API tests against a real Postgres (Testcontainers). Excluded
 * from `gradlew test`; run via `gradlew integrationTest` (requires Docker).
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiIntegrationTest {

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
                    return false; // let tests assert on 4xx directly
                }
            });
            return template;
        }
    }

    @LocalServerPort
    int port;

    @Autowired
    RestTemplate rest;

    @Autowired
    SeedImporter seedImporter;

    @Autowired
    ConceptSectionRepository concepts;

    @Autowired
    ModelAnswerStepRepository steps;

    @Autowired
    ExerciseRepository exercises;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    @SuppressWarnings("unchecked")
    void listsSeededLessonsInOrder() {
        ResponseEntity<java.util.List> response =
                rest.getForEntity(url("/api/lessons?module=SYSTEM_DESIGN"), java.util.List.class);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        java.util.List<Map<String, Object>> lessons = response.getBody();
        assertThat(lessons).hasSize(2);
        assertThat(lessons.get(0)).containsEntry("slug", "foundations").containsEntry("ordinal", 1);
        assertThat(lessons.get(1)).containsEntry("slug", "hotel-availability-pricing").containsEntry("ordinal", 2);
        assertThat(lessons.get(0)).containsEntry("status", "NOT_STARTED");
    }

    @Test
    @SuppressWarnings("unchecked")
    void lessonDetailContainsConceptsStepsAndRubric() {
        ResponseEntity<Map> response =
                rest.getForEntity(url("/api/lessons/hotel-availability-pricing"), Map.class);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        Map<String, Object> lesson = response.getBody();
        assertThat((java.util.List<?>) lesson.get("concepts")).hasSize(5);
        assertThat((java.util.List<?>) lesson.get("modelAnswerSteps")).hasSize(8);

        java.util.List<Map<String, Object>> steps =
                (java.util.List<Map<String, Object>>) lesson.get("modelAnswerSteps");
        assertThat(steps.getFirst().get("diagramMermaid").toString()).startsWith("flowchart");

        java.util.List<Map<String, Object>> exercises =
                (java.util.List<Map<String, Object>>) lesson.get("exercises");
        assertThat(exercises).hasSize(1);
        Map<String, Object> rubric = (Map<String, Object>) exercises.getFirst().get("rubric");
        java.util.List<Map<String, Object>> dimensions =
                (java.util.List<Map<String, Object>>) rubric.get("dimensions");
        int weightSum = dimensions.stream().mapToInt(d -> (int) d.get("weight")).sum();
        assertThat(weightSum).isEqualTo(100);
    }

    @Test
    void lessonDetailSupportsEtagCaching() {
        ResponseEntity<String> first = rest.getForEntity(url("/api/lessons/foundations"), String.class);
        String etag = first.getHeaders().getETag();
        assertThat(etag).isNotNull();

        HttpHeaders headers = new HttpHeaders();
        headers.setIfNoneMatch(etag);
        ResponseEntity<String> second = rest.exchange(
                url("/api/lessons/foundations"), HttpMethod.GET, new HttpEntity<>(headers), String.class);

        assertThat(second.getStatusCode().value()).isEqualTo(304);
        assertThat(second.getBody()).isNull();
    }

    @Test
    void unknownLessonReturnsRfc7807Problem() {
        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(java.util.List.of(MediaType.APPLICATION_PROBLEM_JSON, MediaType.APPLICATION_JSON));
        ResponseEntity<Map> response = rest.exchange(
                url("/api/lessons/does-not-exist"), HttpMethod.GET, new HttpEntity<>(headers), Map.class);

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getHeaders().getContentType())
                .hasToString(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat(response.getBody()).containsEntry("status", 404);
        assertThat(response.getBody().get("detail").toString()).contains("does-not-exist");
    }

    @Test
    @SuppressWarnings("unchecked")
    void progressCanBeUpdatedAndIsReflectedInLessonList() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map> update = rest.exchange(
                url("/api/progress/foundations"), HttpMethod.PUT,
                new HttpEntity<>(Map.of("status", "COMPLETED"), headers), Map.class);

        assertThat(update.getStatusCode().value()).isEqualTo(200);
        assertThat(update.getBody()).containsEntry("status", "COMPLETED");

        java.util.List<Map<String, Object>> lessons =
                rest.getForEntity(url("/api/lessons?module=SYSTEM_DESIGN"), java.util.List.class).getBody();
        Map<String, Object> foundations = lessons.stream()
                .filter(l -> l.get("slug").equals("foundations")).findFirst().orElseThrow();
        assertThat(foundations).containsEntry("status", "COMPLETED");

        // modules endpoint counts the completion
        java.util.List<Map<String, Object>> modules =
                rest.getForEntity(url("/api/modules"), java.util.List.class).getBody();
        Map<String, Object> systemDesign = modules.stream()
                .filter(m -> m.get("code").equals("SYSTEM_DESIGN")).findFirst().orElseThrow();
        assertThat(((Number) systemDesign.get("completedCount")).intValue()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void invalidProgressStatusReturnsProblemJson() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map> response = rest.exchange(
                url("/api/progress/foundations"), HttpMethod.PUT,
                new HttpEntity<>(Map.of("status", "BANANAS"), headers), Map.class);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).containsEntry("status", 400);
    }

    @Test
    void seedImportIsIdempotent() {
        long conceptsBefore = concepts.count();
        long stepsBefore = steps.count();
        long exercisesBefore = exercises.count();

        seedImporter.importAll();

        assertThat(concepts.count()).isEqualTo(conceptsBefore);
        assertThat(steps.count()).isEqualTo(stepsBefore);
        assertThat(exercises.count()).isEqualTo(exercisesBefore);
    }
}
