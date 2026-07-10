package com.interviewcoach.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.coach.CoachModelClient;
import com.interviewcoach.coach.FeedbackParseException;
import com.interviewcoach.coach.FeedbackParser;
import com.interviewcoach.coach.PromptBuilder;
import com.interviewcoach.config.CoachProperties;
import com.interviewcoach.domain.Attempt;
import com.interviewcoach.domain.CoachFeedback;
import com.interviewcoach.domain.Exercise;
import com.interviewcoach.domain.Lesson;
import com.interviewcoach.domain.ProgressSnapshot;
import com.interviewcoach.dto.FeedbackDto;
import com.interviewcoach.repo.AttemptRepository;
import com.interviewcoach.repo.CoachFeedbackRepository;
import com.interviewcoach.repo.ProgressSnapshotRepository;
import com.interviewcoach.web.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/**
 * Generates structured rubric feedback for an attempt (spec §6.1): builds the
 * prompt, calls the model, validates JSON-only output, retries once with a
 * corrective message, and falls back to a flagged zero-score payload if the
 * second attempt also fails. Feedback is generated at most once per attempt.
 */
@Service
public class FeedbackService {

    private static final Logger log = LoggerFactory.getLogger(FeedbackService.class);

    private final AttemptRepository attempts;
    private final CoachFeedbackRepository feedbacks;
    private final ProgressSnapshotRepository progress;
    private final CoachModelClient modelClient;
    private final PromptBuilder promptBuilder;
    private final FeedbackParser parser;
    private final FeedbackMapper mapper;
    private final CoachProperties coachProperties;
    private final ObjectMapper objectMapper;

    public FeedbackService(AttemptRepository attempts,
                           CoachFeedbackRepository feedbacks,
                           ProgressSnapshotRepository progress,
                           CoachModelClient modelClient,
                           PromptBuilder promptBuilder,
                           FeedbackParser parser,
                           FeedbackMapper mapper,
                           CoachProperties coachProperties,
                           ObjectMapper objectMapper) {
        this.attempts = attempts;
        this.feedbacks = feedbacks;
        this.progress = progress;
        this.modelClient = modelClient;
        this.promptBuilder = promptBuilder;
        this.parser = parser;
        this.mapper = mapper;
        this.coachProperties = coachProperties;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public FeedbackDto generateFeedback(long attemptId) {
        Attempt attempt = attempts.findById(attemptId)
                .orElseThrow(() -> new NotFoundException("No attempt with id %d".formatted(attemptId)));
        Exercise exercise = attempt.getExercise();

        // Idempotent: feedback is generated once per attempt (unique attempt_id).
        var existing = feedbacks.findByAttemptId(attemptId);
        if (existing.isPresent()) {
            return mapper.toDto(existing.get(), exercise.getRubricJson());
        }

        Lesson lesson = exercise.getLesson();
        JsonNode rubric = readRubric(exercise.getRubricJson());

        String system = promptBuilder.feedbackSystemPrompt();
        String user = promptBuilder.feedbackUserMessage(
                lesson.getTitle(), lesson.getSummary(), exercise.getPromptMd(),
                exercise.getRubricJson(), attempt.getAnswerText());

        String raw = modelClient.complete(system, user);
        JsonNode payload;
        try {
            payload = parser.parse(raw, rubric);
        } catch (FeedbackParseException firstFailure) {
            log.warn("Feedback output failed to parse ({}); retrying once with corrective message",
                    firstFailure.getMessage());
            String retryUser = user
                    + "\n\n## Your previous response (invalid)\n" + raw
                    + "\n\n" + promptBuilder.correctiveMessage(firstFailure.getMessage());
            raw = modelClient.complete(system, retryUser);
            try {
                payload = parser.parse(raw, rubric);
            } catch (FeedbackParseException secondFailure) {
                log.warn("Feedback output failed to parse again ({}); storing fallback",
                        secondFailure.getMessage());
                payload = parser.fallbackPayload(secondFailure.getMessage());
            }
        }

        CoachFeedback feedback = new CoachFeedback();
        feedback.setAttempt(attempt);
        feedback.setScore((short) payload.path("overall_score").asInt(0));
        feedback.setFeedbackJson(payload.toString());
        feedback.setRawModelOutput(raw);
        feedback.setModelId(coachProperties.modelId());
        feedback = feedbacks.save(feedback);
        feedbacks.flush(); // populate DB-generated created_at

        updateBestScore(attempt, feedback.getScore());

        return mapper.toDto(feedbacks.findById(feedback.getId()).orElseThrow(),
                exercise.getRubricJson());
    }

    private void updateBestScore(Attempt attempt, short score) {
        Long lessonId = attempt.getExercise().getLesson().getId();
        ProgressSnapshot snapshot = progress
                .findByUserIdAndLessonId(attempt.getUserId(), lessonId)
                .orElseGet(() -> {
                    ProgressSnapshot created = new ProgressSnapshot();
                    created.setUserId(attempt.getUserId());
                    created.setLessonId(lessonId);
                    created.setStatus(ProgressSnapshot.Status.IN_PROGRESS);
                    return created;
                });
        if (snapshot.getBestScore() == null || score > snapshot.getBestScore()) {
            snapshot.setBestScore(score);
        }
        snapshot.setUpdatedAt(OffsetDateTime.now());
        progress.save(snapshot);
    }

    private JsonNode readRubric(String rubricJson) {
        try {
            return objectMapper.readTree(rubricJson);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Stored rubric_json is invalid", e);
        }
    }
}
