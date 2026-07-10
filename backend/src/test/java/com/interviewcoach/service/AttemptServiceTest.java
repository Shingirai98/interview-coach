package com.interviewcoach.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.domain.AppUser;
import com.interviewcoach.domain.Attempt;
import com.interviewcoach.domain.CoachFeedback;
import com.interviewcoach.domain.Exercise;
import com.interviewcoach.domain.Lesson;
import com.interviewcoach.dto.AttemptDto;
import com.interviewcoach.repo.AttemptRepository;
import com.interviewcoach.repo.CoachFeedbackRepository;
import com.interviewcoach.repo.ExerciseRepository;
import com.interviewcoach.web.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttemptServiceTest {

    private static final String RUBRIC =
            "{\"dimensions\":[{\"key\":\"baseline\",\"label\":\"Baseline first\",\"weight\":100}]}";

    @Mock
    private AttemptRepository attempts;
    @Mock
    private ExerciseRepository exercises;
    @Mock
    private CoachFeedbackRepository feedbacks;
    @Mock
    private CurrentUserService currentUser;

    private AttemptService service;
    private Exercise exercise;

    @BeforeEach
    void setUp() throws Exception {
        service = new AttemptService(attempts, exercises, feedbacks,
                new FeedbackMapper(new ObjectMapper()), currentUser);

        AppUser user = new AppUser();
        setId(user, 1L);
        lenient().when(currentUser.currentUser()).thenReturn(user);

        Lesson lesson = new Lesson();
        lesson.setSlug("foundations");
        exercise = new Exercise();
        setId(exercise, 7L);
        exercise.setLesson(lesson);
        exercise.setRubricJson(RUBRIC);
    }

    @Test
    void submitRejectsUnknownExercise() {
        when(exercises.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.submitAttempt(99L, "my answer"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void submitPersistsAttemptForCurrentUser() throws Exception {
        when(exercises.findById(7L)).thenReturn(Optional.of(exercise));
        when(attempts.save(any())).thenAnswer(inv -> {
            Attempt saved = inv.getArgument(0);
            setId(saved, 42L);
            return saved;
        });
        when(attempts.findById(42L)).thenAnswer(inv -> {
            Attempt reloaded = new Attempt();
            setId(reloaded, 42L);
            reloaded.setExercise(exercise);
            reloaded.setUserId(1L);
            reloaded.setAnswerText("my answer");
            return Optional.of(reloaded);
        });
        when(feedbacks.findByAttemptId(42L)).thenReturn(Optional.empty());

        AttemptDto dto = service.submitAttempt(7L, "my answer");

        assertThat(dto.id()).isEqualTo(42L);
        assertThat(dto.exerciseId()).isEqualTo(7L);
        assertThat(dto.lessonSlug()).isEqualTo("foundations");
        assertThat(dto.answerText()).isEqualTo("my answer");
        assertThat(dto.feedback()).isNull();
    }

    @Test
    void getAttemptJoinsFeedbackWithRubricLabels() throws Exception {
        Attempt attempt = new Attempt();
        setId(attempt, 42L);
        attempt.setExercise(exercise);
        attempt.setUserId(1L);
        attempt.setAnswerText("answer");
        when(attempts.findById(42L)).thenReturn(Optional.of(attempt));

        CoachFeedback feedback = new CoachFeedback();
        feedback.setAttempt(attempt);
        feedback.setScore((short) 72);
        feedback.setModelId("claude-sonnet-5");
        feedback.setFeedbackJson("""
                {"overall_score":72,"summary":"Solid.","dimensions":[
                  {"key":"baseline","score":80,"strengths":"good","gaps":"none","next_action":"keep going"}
                ],"strongest_moment":"the cache analysis","one_thing_to_fix_first":"name SLIs"}
                """);
        when(feedbacks.findByAttemptId(42L)).thenReturn(Optional.of(feedback));

        AttemptDto dto = service.getAttempt(42L);

        assertThat(dto.feedback()).isNotNull();
        assertThat(dto.feedback().overallScore()).isEqualTo(72);
        assertThat(dto.feedback().dimensions()).hasSize(1);
        assertThat(dto.feedback().dimensions().getFirst().label()).isEqualTo("Baseline first");
        assertThat(dto.feedback().dimensions().getFirst().weight()).isEqualTo(100);
        assertThat(dto.feedback().dimensions().getFirst().nextAction()).isEqualTo("keep going");
        assertThat(dto.feedback().oneThingToFixFirst()).isEqualTo("name SLIs");
        assertThat(dto.feedback().parseFailed()).isFalse();
    }

    @Test
    void getAttemptThrowsNotFound() {
        when(attempts.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getAttempt(1L)).isInstanceOf(NotFoundException.class);
    }

    private static void setId(Object entity, Long id) throws Exception {
        Field field = entity.getClass().getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
