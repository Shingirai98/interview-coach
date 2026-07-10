package com.interviewcoach.service;

import com.interviewcoach.domain.Attempt;
import com.interviewcoach.domain.Exercise;
import com.interviewcoach.dto.AttemptDto;
import com.interviewcoach.dto.FeedbackDto;
import com.interviewcoach.repo.AttemptRepository;
import com.interviewcoach.repo.CoachFeedbackRepository;
import com.interviewcoach.repo.ExerciseRepository;
import com.interviewcoach.web.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttemptService {

    private final AttemptRepository attempts;
    private final ExerciseRepository exercises;
    private final CoachFeedbackRepository feedbacks;
    private final FeedbackMapper feedbackMapper;
    private final CurrentUserService currentUser;

    public AttemptService(AttemptRepository attempts,
                          ExerciseRepository exercises,
                          CoachFeedbackRepository feedbacks,
                          FeedbackMapper feedbackMapper,
                          CurrentUserService currentUser) {
        this.attempts = attempts;
        this.exercises = exercises;
        this.feedbacks = feedbacks;
        this.feedbackMapper = feedbackMapper;
        this.currentUser = currentUser;
    }

    @Transactional
    public AttemptDto submitAttempt(long exerciseId, String answerText) {
        Exercise exercise = exercises.findById(exerciseId)
                .orElseThrow(() -> new NotFoundException("No exercise with id %d".formatted(exerciseId)));

        Attempt attempt = new Attempt();
        attempt.setExercise(exercise);
        attempt.setUserId(currentUser.currentUser().getId());
        attempt.setAnswerText(answerText);
        attempt = attempts.save(attempt);
        attempts.flush(); // populate DB-generated created_at

        return toDto(attempts.findById(attempt.getId()).orElseThrow());
    }

    @Transactional(readOnly = true)
    public AttemptDto getAttempt(long attemptId) {
        Attempt attempt = attempts.findById(attemptId)
                .orElseThrow(() -> new NotFoundException("No attempt with id %d".formatted(attemptId)));
        return toDto(attempt);
    }

    private AttemptDto toDto(Attempt attempt) {
        FeedbackDto feedback = feedbacks.findByAttemptId(attempt.getId())
                .map(f -> feedbackMapper.toDto(f, attempt.getExercise().getRubricJson()))
                .orElse(null);
        return new AttemptDto(
                attempt.getId(),
                attempt.getExercise().getId(),
                attempt.getExercise().getLesson().getSlug(),
                attempt.getAnswerText(),
                attempt.getCreatedAt(),
                feedback
        );
    }
}
