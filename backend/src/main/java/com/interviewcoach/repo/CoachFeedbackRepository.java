package com.interviewcoach.repo;

import com.interviewcoach.domain.CoachFeedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CoachFeedbackRepository extends JpaRepository<CoachFeedback, Long> {

    Optional<CoachFeedback> findByAttemptId(Long attemptId);
}
