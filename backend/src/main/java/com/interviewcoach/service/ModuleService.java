package com.interviewcoach.service;

import com.interviewcoach.domain.ProgressSnapshot;
import com.interviewcoach.dto.ModuleSummaryDto;
import com.interviewcoach.repo.LessonRepository;
import com.interviewcoach.repo.ModuleRepository;
import com.interviewcoach.repo.ProgressSnapshotRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ModuleService {

    private final ModuleRepository modules;
    private final LessonRepository lessons;
    private final ProgressSnapshotRepository progress;
    private final CurrentUserService currentUser;

    public ModuleService(ModuleRepository modules,
                         LessonRepository lessons,
                         ProgressSnapshotRepository progress,
                         CurrentUserService currentUser) {
        this.modules = modules;
        this.lessons = lessons;
        this.progress = progress;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<ModuleSummaryDto> listModules() {
        Long userId = currentUser.currentUser().getId();
        Set<Long> completedLessonIds = progress.findByUserId(userId).stream()
                .filter(p -> p.getStatus() == ProgressSnapshot.Status.COMPLETED)
                .map(ProgressSnapshot::getLessonId)
                .collect(Collectors.toSet());

        return modules.findAll().stream()
                .sorted((a, b) -> Short.compare(a.getPhase(), b.getPhase()))
                .map(module -> {
                    long completed = lessons.findByModuleCodeOrderByOrdinal(module.getCode()).stream()
                            .filter(l -> completedLessonIds.contains(l.getId()))
                            .count();
                    return new ModuleSummaryDto(
                            module.getCode(),
                            module.getTitle(),
                            module.getPhase(),
                            lessons.countByModuleId(module.getId()),
                            completed
                    );
                })
                .toList();
    }
}
