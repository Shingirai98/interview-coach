package com.interviewcoach.repo;

import com.interviewcoach.domain.ModelAnswerStep;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ModelAnswerStepRepository extends JpaRepository<ModelAnswerStep, Long> {

    List<ModelAnswerStep> findByLessonIdOrderByOrdinal(Long lessonId);

    void deleteByLessonId(Long lessonId);
}
