package com.interviewcoach.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.domain.Lesson;
import com.interviewcoach.domain.ProgressSnapshot;
import com.interviewcoach.dto.ConceptSectionDto;
import com.interviewcoach.dto.ExerciseDto;
import com.interviewcoach.dto.LessonDetailDto;
import com.interviewcoach.dto.LessonSummaryDto;
import com.interviewcoach.dto.ModelAnswerStepDto;
import com.interviewcoach.repo.ConceptSectionRepository;
import com.interviewcoach.repo.ExerciseRepository;
import com.interviewcoach.repo.LessonRepository;
import com.interviewcoach.repo.ModelAnswerStepRepository;
import com.interviewcoach.repo.ProgressSnapshotRepository;
import com.interviewcoach.web.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class LessonService {

    private final LessonRepository lessons;
    private final ConceptSectionRepository concepts;
    private final ModelAnswerStepRepository steps;
    private final ExerciseRepository exercises;
    private final ProgressSnapshotRepository progress;
    private final CurrentUserService currentUser;
    private final ObjectMapper objectMapper;

    public LessonService(LessonRepository lessons,
                         ConceptSectionRepository concepts,
                         ModelAnswerStepRepository steps,
                         ExerciseRepository exercises,
                         ProgressSnapshotRepository progress,
                         CurrentUserService currentUser,
                         ObjectMapper objectMapper) {
        this.lessons = lessons;
        this.concepts = concepts;
        this.steps = steps;
        this.exercises = exercises;
        this.progress = progress;
        this.currentUser = currentUser;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<LessonSummaryDto> listByModule(String moduleCode) {
        Long userId = currentUser.currentUser().getId();
        Map<Long, ProgressSnapshot> byLesson = progress.findByUserId(userId).stream()
                .collect(Collectors.toMap(ProgressSnapshot::getLessonId, Function.identity()));

        return lessons.findByModuleCodeOrderByOrdinal(moduleCode).stream()
                .map(lesson -> toSummary(lesson, byLesson.get(lesson.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public LessonDetailDto getBySlug(String slug) {
        Lesson lesson = lessons.findBySlug(slug)
                .orElseThrow(() -> new NotFoundException("No lesson with slug '%s'".formatted(slug)));

        Long userId = currentUser.currentUser().getId();
        String status = progress.findByUserIdAndLessonId(userId, lesson.getId())
                .map(p -> p.getStatus().name())
                .orElse(ProgressSnapshot.Status.NOT_STARTED.name());

        List<ConceptSectionDto> conceptDtos = concepts.findByLessonIdOrderByOrdinal(lesson.getId()).stream()
                .map(c -> new ConceptSectionDto(c.getOrdinal(), c.getTitle(), c.getBodyMd(), c.getDiagramMermaid()))
                .toList();

        List<ModelAnswerStepDto> stepDtos = steps.findByLessonIdOrderByOrdinal(lesson.getId()).stream()
                .map(s -> new ModelAnswerStepDto(s.getOrdinal(), s.getTitle(), s.getNarrationMd(), s.getDiagramMermaid()))
                .toList();

        List<ExerciseDto> exerciseDtos = exercises.findByLessonIdOrderByOrdinal(lesson.getId()).stream()
                .map(e -> new ExerciseDto(e.getId(), e.getOrdinal(), e.getKind(), e.getPromptMd(),
                        parseRubric(e.getRubricJson())))
                .toList();

        return new LessonDetailDto(
                lesson.getSlug(),
                lesson.getTitle(),
                lesson.getOrdinal(),
                lesson.getDifficulty(),
                lesson.getSummary(),
                lesson.getModule().getCode(),
                status,
                conceptDtos,
                stepDtos,
                exerciseDtos
        );
    }

    private LessonSummaryDto toSummary(Lesson lesson, ProgressSnapshot snapshot) {
        return new LessonSummaryDto(
                lesson.getSlug(),
                lesson.getTitle(),
                lesson.getOrdinal(),
                lesson.getDifficulty(),
                lesson.getSummary(),
                snapshot == null ? ProgressSnapshot.Status.NOT_STARTED.name() : snapshot.getStatus().name(),
                snapshot == null || snapshot.getBestScore() == null ? null : snapshot.getBestScore().intValue()
        );
    }

    private JsonNode parseRubric(String rubricJson) {
        try {
            return objectMapper.readTree(rubricJson);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Stored rubric_json is not valid JSON", e);
        }
    }
}
