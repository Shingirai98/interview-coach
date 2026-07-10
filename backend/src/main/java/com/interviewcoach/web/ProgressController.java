package com.interviewcoach.web;

import com.interviewcoach.dto.ProgressDto;
import com.interviewcoach.dto.UpdateProgressRequest;
import com.interviewcoach.service.ProgressService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/progress")
public class ProgressController {

    private final ProgressService progressService;

    public ProgressController(ProgressService progressService) {
        this.progressService = progressService;
    }

    @GetMapping
    public List<ProgressDto> listProgress() {
        return progressService.listProgress();
    }

    @PutMapping("/{lessonSlug}")
    public ProgressDto updateProgress(@PathVariable String lessonSlug,
                                      @Valid @RequestBody UpdateProgressRequest request) {
        return progressService.updateProgress(lessonSlug, request.status());
    }
}
