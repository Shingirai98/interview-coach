package com.interviewcoach.repo;

import com.interviewcoach.domain.ProgressSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProgressSnapshotRepository extends JpaRepository<ProgressSnapshot, ProgressSnapshot.Key> {

    List<ProgressSnapshot> findByUserId(Long userId);

    Optional<ProgressSnapshot> findByUserIdAndLessonId(Long userId, Long lessonId);
}
