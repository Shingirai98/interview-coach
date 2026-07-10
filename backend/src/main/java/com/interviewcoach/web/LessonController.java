package com.interviewcoach.web;

import com.interviewcoach.dto.LessonDetailDto;
import com.interviewcoach.dto.LessonSummaryDto;
import com.interviewcoach.service.LessonService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/lessons")
@Validated
public class LessonController {

    private final LessonService lessonService;

    public LessonController(LessonService lessonService) {
        this.lessonService = lessonService;
    }

    @GetMapping
    public List<LessonSummaryDto> listLessons(
            @RequestParam(name = "module", defaultValue = "SYSTEM_DESIGN") @NotBlank String module) {
        return lessonService.listByModule(module);
    }

    @GetMapping("/{slug}")
    public LessonDetailDto getLesson(@PathVariable String slug) {
        return lessonService.getBySlug(slug);
    }
}
