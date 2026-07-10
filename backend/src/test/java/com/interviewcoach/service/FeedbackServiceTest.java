package com.interviewcoach.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.coach.CoachModelClient;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeedbackServiceTest {

    private static final String RUBRIC =
            "{\"dimensions\":[{\"key\":\"baseline\",\"label\":\"Baseline\",\"weight\":100}]}";

    private static final String VALID_OUTPUT = """
            {"overall_score":81,"summary":"Strong answer.","dimensions":[
              {"key":"baseline","score":81,"strengths":"solid","gaps":"minor","next_action":"practice"}
            ],"strongest_moment":"the API contract","one_thing_to_fix_first":"SLIs"}
            """;

    @Mock
    private AttemptRepository attempts;
    @Mock
    private CoachFeedbackRepository feedbacks;
    @Mock
    private ProgressSnapshotRepository progress;
    @Mock
    private CoachModelClient modelClient;

    private FeedbackService service;
    private Attempt attempt;

    @BeforeEach
    void setUp() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        service = new FeedbackService(attempts, feedbacks, progress, modelClient,
                new PromptBuilder(), new FeedbackParser(mapper), new FeedbackMapper(mapper),
                new CoachProperties("test-model", "key", 2000, 1000), mapper);

        Lesson lesson = new Lesson();
        setId(lesson, 5L);
        lesson.setTitle("Foundations");
        lesson.setSummary("The 5-step method.");
        lesson.setSlug("foundations");

        Exercise exercise = new Exercise();
        setId(exercise, 7L);
        exercise.setLesson(lesson);
        exercise.setPromptMd("Design a URL shortener");
        exercise.setRubricJson(RUBRIC);

        attempt = new Attempt();
        setId(attempt, 42L);
        attempt.setExercise(exercise);
        attempt.setUserId(1L);
        attempt.setAnswerText("My design: 3-tier plus cache.");

        lenient().when(attempts.findById(42L)).thenReturn(Optional.of(attempt));
        lenient().when(progress.findByUserIdAndLessonId(anyLong(), anyLong()))
                .thenReturn(Optional.empty());
    }

    private CoachFeedback lastSaved;

    /** Stubs the save path for tests that actually persist feedback. */
    private void captureSaves() {
        when(feedbacks.save(any())).thenAnswer(inv -> {
            CoachFeedback saved = inv.getArgument(0);
            setIdQuietly(saved, 9L);
            lastSaved = saved;
            return saved;
        });
        when(feedbacks.findById(9L)).thenAnswer(inv -> Optional.of(lastSaved));
    }

    @Test
    void happyPathPersistsFeedbackAndUpdatesBestScore() {
        captureSaves();
        when(feedbacks.findByAttemptId(42L)).thenReturn(Optional.empty());
        when(modelClient.complete(anyString(), anyString())).thenReturn(VALID_OUTPUT);

        FeedbackDto dto = service.generateFeedback(42L);

        assertThat(dto.overallScore()).isEqualTo(81);
        assertThat(dto.dimensions()).hasSize(1);
        assertThat(dto.dimensions().getFirst().label()).isEqualTo("Baseline");
        assertThat(dto.parseFailed()).isFalse();
        verify(modelClient, times(1)).complete(anyString(), anyString());

        ArgumentCaptor<ProgressSnapshot> snapshot = ArgumentCaptor.forClass(ProgressSnapshot.class);
        verify(progress).save(snapshot.capture());
        assertThat(snapshot.getValue().getBestScore()).isEqualTo((short) 81);
        assertThat(snapshot.getValue().getStatus()).isEqualTo(ProgressSnapshot.Status.IN_PROGRESS);
    }

    @Test
    void retriesOnceWithCorrectiveMessageThenSucceeds() {
        captureSaves();
        when(feedbacks.findByAttemptId(42L)).thenReturn(Optional.empty());
        when(modelClient.complete(anyString(), anyString()))
                .thenReturn("Sure! Here's my take: great answer.")
                .thenReturn(VALID_OUTPUT);

        FeedbackDto dto = service.generateFeedback(42L);

        assertThat(dto.overallScore()).isEqualTo(81);
        verify(modelClient, times(2)).complete(anyString(), anyString());
        verify(modelClient).complete(anyString(), contains("previous response"));
    }

    @Test
    void storesFlaggedFallbackWhenBothAttemptsFailToParse() {
        captureSaves();
        when(feedbacks.findByAttemptId(42L)).thenReturn(Optional.empty());
        when(modelClient.complete(anyString(), anyString())).thenReturn("not json at all");

        FeedbackDto dto = service.generateFeedback(42L);

        assertThat(dto.parseFailed()).isTrue();
        assertThat(dto.overallScore()).isZero();
        verify(modelClient, times(2)).complete(anyString(), anyString());
        assertThat(lastSaved.getRawModelOutput()).isEqualTo("not json at all");
    }

    @Test
    void isIdempotentWhenFeedbackAlreadyExists() {
        CoachFeedback existing = new CoachFeedback();
        existing.setAttempt(attempt);
        existing.setScore((short) 55);
        existing.setModelId("test-model");
        existing.setFeedbackJson("""
                {"overall_score":55,"summary":"ok","dimensions":[
                  {"key":"baseline","score":55,"strengths":"s","gaps":"g","next_action":"n"}]}
                """);
        when(feedbacks.findByAttemptId(42L)).thenReturn(Optional.of(existing));

        FeedbackDto dto = service.generateFeedback(42L);

        assertThat(dto.overallScore()).isEqualTo(55);
        verify(modelClient, never()).complete(anyString(), anyString());
    }

    @Test
    void keepsHigherExistingBestScore() {
        captureSaves();
        when(feedbacks.findByAttemptId(42L)).thenReturn(Optional.empty());
        when(modelClient.complete(anyString(), anyString())).thenReturn(VALID_OUTPUT);
        ProgressSnapshot existing = new ProgressSnapshot();
        existing.setUserId(1L);
        existing.setLessonId(5L);
        existing.setStatus(ProgressSnapshot.Status.COMPLETED);
        existing.setBestScore((short) 95);
        when(progress.findByUserIdAndLessonId(1L, 5L)).thenReturn(Optional.of(existing));

        service.generateFeedback(42L);

        ArgumentCaptor<ProgressSnapshot> snapshot = ArgumentCaptor.forClass(ProgressSnapshot.class);
        verify(progress).save(snapshot.capture());
        assertThat(snapshot.getValue().getBestScore()).isEqualTo((short) 95);
        assertThat(snapshot.getValue().getStatus()).isEqualTo(ProgressSnapshot.Status.COMPLETED);
    }

    private static void setId(Object entity, Long id) throws Exception {
        Field field = entity.getClass().getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }

    private static void setIdQuietly(Object entity, Long id) {
        try {
            setId(entity, id);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
