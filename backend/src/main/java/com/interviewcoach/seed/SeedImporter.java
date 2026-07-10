package com.interviewcoach.seed;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.domain.AppUser;
import com.interviewcoach.domain.ConceptSection;
import com.interviewcoach.domain.Exercise;
import com.interviewcoach.domain.Lesson;
import com.interviewcoach.domain.ModelAnswerStep;
import com.interviewcoach.domain.ModuleEntity;
import com.interviewcoach.repo.AppUserRepository;
import com.interviewcoach.repo.ConceptSectionRepository;
import com.interviewcoach.repo.ExerciseRepository;
import com.interviewcoach.repo.LessonRepository;
import com.interviewcoach.repo.ModelAnswerStepRepository;
import com.interviewcoach.repo.ModuleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;

/**
 * Idempotent seed importer (spec §10): reads lesson JSON files from
 * classpath:seed/ and upserts them. Lessons are matched by slug, so re-running
 * refreshes content without breaking progress rows; exercises are matched by
 * (lesson, ordinal) so future attempt rows (M2) survive reseeding.
 */
@Component
public class SeedImporter implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedImporter.class);

    private static final Map<String, ModuleSeed> MODULES = Map.of(
            "SYSTEM_DESIGN", new ModuleSeed("System Design", (short) 1),
            "BACKEND_CODING", new ModuleSeed("Backend Coding", (short) 2),
            "BEHAVIORAL", new ModuleSeed("Behavioral", (short) 3)
    );

    private record ModuleSeed(String title, short phase) {
    }

    private final SeedProperties properties;
    private final ObjectMapper objectMapper;
    private final ModuleRepository modules;
    private final LessonRepository lessons;
    private final ConceptSectionRepository concepts;
    private final ModelAnswerStepRepository steps;
    private final ExerciseRepository exercises;
    private final AppUserRepository users;

    public SeedImporter(SeedProperties properties,
                        ObjectMapper objectMapper,
                        ModuleRepository modules,
                        LessonRepository lessons,
                        ConceptSectionRepository concepts,
                        ModelAnswerStepRepository steps,
                        ExerciseRepository exercises,
                        AppUserRepository users) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.modules = modules;
        this.lessons = lessons;
        this.concepts = concepts;
        this.steps = steps;
        this.exercises = exercises;
        this.users = users;
    }

    @Override
    @Transactional // run() -> importAll() is a self-invocation, so the tx must start here
    public void run(ApplicationArguments args) {
        if (!properties.enabled()) {
            log.info("Seed import disabled (app.seed.enabled=false)");
            return;
        }
        importAll();
    }

    @Transactional
    public void importAll() {
        ensureModules();
        ensureUser();
        for (LessonSeedFile seed : loadSeedFiles()) {
            importLesson(seed);
        }
    }

    List<LessonSeedFile> loadSeedFiles() {
        try {
            Resource[] resources = new PathMatchingResourcePatternResolver()
                    .getResources("classpath:seed/*.json");
            return java.util.Arrays.stream(resources)
                    .map(this::parse)
                    .sorted(java.util.Comparator.comparingInt(LessonSeedFile::ordinal))
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to list seed resources", e);
        }
    }

    LessonSeedFile parse(Resource resource) {
        try (var in = resource.getInputStream()) {
            return objectMapper.readValue(in, LessonSeedFile.class);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to parse seed file " + resource.getFilename(), e);
        }
    }

    private void ensureModules() {
        MODULES.forEach((code, seed) -> modules.findByCode(code).orElseGet(() -> {
            ModuleEntity module = new ModuleEntity();
            module.setCode(code);
            module.setTitle(seed.title());
            module.setPhase(seed.phase());
            return modules.save(module);
        }));
    }

    private void ensureUser() {
        if (users.count() == 0) {
            AppUser user = new AppUser();
            user.setDisplayName("Shingirai");
            users.save(user);
        }
    }

    private void importLesson(LessonSeedFile seed) {
        ModuleEntity module = modules.findByCode(seed.module())
                .orElseThrow(() -> new IllegalArgumentException("Unknown module code: " + seed.module()));

        Lesson lesson = lessons.findBySlug(seed.slug()).orElseGet(Lesson::new);
        lesson.setModule(module);
        lesson.setSlug(seed.slug());
        lesson.setTitle(seed.title());
        lesson.setOrdinal(seed.ordinal());
        lesson.setDifficulty((short) seed.difficulty());
        lesson.setSummary(SeedText.joined(seed.summary()));
        lesson = lessons.save(lesson);

        // Concepts and steps carry no dependent rows: replace wholesale.
        concepts.deleteByLessonId(lesson.getId());
        for (LessonSeedFile.ConceptSeed conceptSeed : seed.concepts()) {
            ConceptSection concept = new ConceptSection();
            concept.setLesson(lesson);
            concept.setOrdinal(conceptSeed.ordinal());
            concept.setTitle(conceptSeed.title());
            concept.setBodyMd(SeedText.joined(conceptSeed.bodyMd()));
            concept.setDiagramMermaid(SeedText.joined(conceptSeed.diagramMermaid()));
            concepts.save(concept);
        }

        steps.deleteByLessonId(lesson.getId());
        for (LessonSeedFile.StepSeed stepSeed : seed.modelAnswerSteps()) {
            ModelAnswerStep step = new ModelAnswerStep();
            step.setLesson(lesson);
            step.setOrdinal(stepSeed.ordinal());
            step.setTitle(stepSeed.title());
            step.setNarrationMd(SeedText.joined(stepSeed.narrationMd()));
            step.setDiagramMermaid(SeedText.joined(stepSeed.diagramMermaid()));
            steps.save(step);
        }

        for (LessonSeedFile.ExerciseSeed exerciseSeed : seed.exercises()) {
            RubricValidator.validate(exerciseSeed.rubric());
            Exercise exercise = exercises
                    .findByLessonIdAndOrdinal(lesson.getId(), exerciseSeed.ordinal())
                    .orElseGet(Exercise::new);
            exercise.setLesson(lesson);
            exercise.setOrdinal(exerciseSeed.ordinal());
            exercise.setKind(exerciseSeed.kind());
            exercise.setPromptMd(SeedText.joined(exerciseSeed.promptMd()));
            exercise.setRubricJson(exerciseSeed.rubric().toString());
            exercises.save(exercise);
        }

        log.info("Seeded lesson '{}' ({} concepts, {} steps, {} exercises)",
                seed.slug(), seed.concepts().size(), seed.modelAnswerSteps().size(), seed.exercises().size());
    }
}
