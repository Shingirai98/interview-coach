package com.interviewcoach.service;

import com.interviewcoach.domain.Lesson;
import com.interviewcoach.domain.ProgressSnapshot;
import com.interviewcoach.dto.ProgressDto;
import com.interviewcoach.repo.LessonRepository;
import com.interviewcoach.repo.ProgressSnapshotRepository;
import com.interviewcoach.web.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;

@Service
public class ProgressService {

    private final ProgressSnapshotRepository progress;
    private final LessonRepository lessons;
    private final CurrentUserService currentUser;

    public ProgressService(ProgressSnapshotRepository progress,
                           LessonRepository lessons,
                           CurrentUserService currentUser) {
        this.progress = progress;
        this.lessons = lessons;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<ProgressDto> listProgress() {
        Long userId = currentUser.currentUser().getId();
        return progress.findByUserId(userId).stream()
                .sorted(Comparator.comparing(ProgressSnapshot::getUpdatedAt).reversed())
                .map(snapshot -> {
                    Lesson lesson = lessons.findById(snapshot.getLessonId()).orElseThrow();
                    return new ProgressDto(
                            lesson.getSlug(),
                            lesson.getTitle(),
                            lesson.getModule().getCode(),
                            snapshot.getStatus().name(),
                            snapshot.getBestScore() == null ? null : snapshot.getBestScore().intValue(),
                            snapshot.getUpdatedAt()
                    );
                })
                .toList();
    }

    @Transactional
    public ProgressDto updateProgress(String lessonSlug, ProgressSnapshot.Status status) {
        Lesson lesson = lessons.findBySlug(lessonSlug)
                .orElseThrow(() -> new NotFoundException("No lesson with slug '%s'".formatted(lessonSlug)));
        Long userId = currentUser.currentUser().getId();

        ProgressSnapshot snapshot = progress.findByUserIdAndLessonId(userId, lesson.getId())
                .orElseGet(() -> {
                    ProgressSnapshot created = new ProgressSnapshot();
                    created.setUserId(userId);
                    created.setLessonId(lesson.getId());
                    return created;
                });
        snapshot.setStatus(status);
        snapshot.setUpdatedAt(OffsetDateTime.now());
        progress.save(snapshot);

        return new ProgressDto(
                lesson.getSlug(),
                lesson.getTitle(),
                lesson.getModule().getCode(),
                snapshot.getStatus().name(),
                snapshot.getBestScore() == null ? null : snapshot.getBestScore().intValue(),
                snapshot.getUpdatedAt()
        );
    }
}
