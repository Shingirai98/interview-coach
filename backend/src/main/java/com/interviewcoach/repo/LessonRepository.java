package com.interviewcoach.repo;

import com.interviewcoach.domain.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LessonRepository extends JpaRepository<Lesson, Long> {

    Optional<Lesson> findBySlug(String slug);

    List<Lesson> findByModuleCodeOrderByOrdinal(String moduleCode);

    long countByModuleId(Long moduleId);
}
