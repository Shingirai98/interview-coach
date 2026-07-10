package com.interviewcoach.web;

import com.interviewcoach.dto.ModuleSummaryDto;
import com.interviewcoach.service.ModuleService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/modules")
public class ModuleController {

    private final ModuleService moduleService;

    public ModuleController(ModuleService moduleService) {
        this.moduleService = moduleService;
    }

    @GetMapping
    public List<ModuleSummaryDto> listModules() {
        return moduleService.listModules();
    }
}
