package com.interviewcoach.repo;

import com.interviewcoach.domain.ConceptSection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConceptSectionRepository extends JpaRepository<ConceptSection, Long> {

    List<ConceptSection> findByLessonIdOrderByOrdinal(Long lessonId);

    void deleteByLessonId(Long lessonId);
}
