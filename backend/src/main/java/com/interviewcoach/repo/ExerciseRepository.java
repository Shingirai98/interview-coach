package com.interviewcoach.repo;

import com.interviewcoach.domain.Exercise;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExerciseRepository extends JpaRepository<Exercise, Long> {

    List<Exercise> findByLessonIdOrderByOrdinal(Long lessonId);

    Optional<Exercise> findByLessonIdAndOrdinal(Long lessonId, int ordinal);
}
