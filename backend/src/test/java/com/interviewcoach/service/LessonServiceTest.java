package com.interviewcoach.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.domain.AppUser;
import com.interviewcoach.domain.Exercise;
import com.interviewcoach.domain.Lesson;
import com.interviewcoach.domain.ModelAnswerStep;
import com.interviewcoach.domain.ModuleEntity;
import com.interviewcoach.dto.LessonDetailDto;
import com.interviewcoach.repo.ConceptSectionRepository;
import com.interviewcoach.repo.ExerciseRepository;
import com.interviewcoach.repo.LessonRepository;
import com.interviewcoach.repo.ModelAnswerStepRepository;
import com.interviewcoach.repo.ProgressSnapshotRepository;
import com.interviewcoach.web.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LessonServiceTest {

    @Mock
    private LessonRepository lessons;
    @Mock
    private ConceptSectionRepository concepts;
    @Mock
    private ModelAnswerStepRepository steps;
    @Mock
    private ExerciseRepository exercises;
    @Mock
    private ProgressSnapshotRepository progress;
    @Mock
    private CurrentUserService currentUser;

    private LessonService service;

    @BeforeEach
    void setUp() throws Exception {
        service = new LessonService(lessons, concepts, steps, exercises, progress,
                currentUser, new ObjectMapper());
        AppUser user = new AppUser();
        setId(user, 1L);
        lenient().when(currentUser.currentUser()).thenReturn(user);
    }

    @Test
    void getBySlugThrowsNotFoundForUnknownSlug() {
        when(lessons.findBySlug("nope")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getBySlug("nope"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("nope");
    }

    @Test
    void getBySlugMapsStepsInOrderAndParsesRubric() throws Exception {
        Lesson lesson = lessonFixture();
        when(lessons.findBySlug("hotel-availability-pricing")).thenReturn(Optional.of(lesson));
        when(progress.findByUserIdAndLessonId(anyLong(), anyLong())).thenReturn(Optional.empty());
        when(concepts.findByLessonIdOrderByOrdinal(42L)).thenReturn(List.of());
        when(steps.findByLessonIdOrderByOrdinal(42L)).thenReturn(List.of(
                step(lesson, 1, "Clarify"), step(lesson, 2, "Baseline")));
        when(exercises.findByLessonIdOrderByOrdinal(42L)).thenReturn(List.of(exercise(lesson)));

        LessonDetailDto detail = service.getBySlug("hotel-availability-pricing");

        assertThat(detail.status()).isEqualTo("NOT_STARTED");
        assertThat(detail.moduleCode()).isEqualTo("SYSTEM_DESIGN");
        assertThat(detail.modelAnswerSteps()).extracting("title")
                .containsExactly("Clarify", "Baseline");
        assertThat(detail.exercises()).hasSize(1);
        assertThat(detail.exercises().getFirst().rubric().get("dimensions")).hasSize(1);
    }

    private Lesson lessonFixture() throws Exception {
        ModuleEntity module = new ModuleEntity();
        module.setCode("SYSTEM_DESIGN");
        Lesson lesson = new Lesson();
        setId(lesson, 42L);
        lesson.setModule(module);
        lesson.setSlug("hotel-availability-pricing");
        lesson.setTitle("Hotel Availability");
        lesson.setOrdinal(2);
        lesson.setDifficulty((short) 3);
        lesson.setSummary("summary");
        return lesson;
    }

    private ModelAnswerStep step(Lesson lesson, int ordinal, String title) {
        ModelAnswerStep step = new ModelAnswerStep();
        step.setLesson(lesson);
        step.setOrdinal(ordinal);
        step.setTitle(title);
        step.setNarrationMd("narration");
        step.setDiagramMermaid("flowchart LR\n  A --> B");
        return step;
    }

    private Exercise exercise(Lesson lesson) throws Exception {
        Exercise exercise = new Exercise();
        setId(exercise, 7L);
        exercise.setLesson(lesson);
        exercise.setOrdinal(1);
        exercise.setKind("DESIGN_PROMPT");
        exercise.setPromptMd("prompt");
        exercise.setRubricJson("{\"dimensions\":[{\"key\":\"baseline\",\"label\":\"B\",\"weight\":100}]}");
        return exercise;
    }

    private static void setId(Object entity, Long id) throws Exception {
        Field field = entity.getClass().getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
