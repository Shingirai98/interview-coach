package com.interviewcoach.web;

import com.interviewcoach.dto.AttemptDto;
import com.interviewcoach.dto.SubmitAttemptRequest;
import com.interviewcoach.service.AttemptService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AttemptController {

    private final AttemptService attemptService;

    public AttemptController(AttemptService attemptService) {
        this.attemptService = attemptService;
    }

    @PostMapping("/api/exercises/{exerciseId}/attempts")
    public ResponseEntity<AttemptDto> submitAttempt(@PathVariable long exerciseId,
                                                    @Valid @RequestBody SubmitAttemptRequest request) {
        AttemptDto attempt = attemptService.submitAttempt(exerciseId, request.answerText());
        return ResponseEntity.status(HttpStatus.CREATED).body(attempt);
    }

    @GetMapping("/api/attempts/{attemptId}")
    public AttemptDto getAttempt(@PathVariable long attemptId) {
        return attemptService.getAttempt(attemptId);
    }
}
