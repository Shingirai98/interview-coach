package com.interviewcoach.web;

import com.interviewcoach.coach.CoachUnavailableException;
import com.interviewcoach.coach.CoachUpstreamException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * RFC-7807 problem+json errors. Extending {@link ResponseEntityExceptionHandler}
 * with spring.mvc.problemdetails.enabled=true means framework exceptions
 * (validation failures, unreadable bodies, 404 routes) already come back as
 * ProblemDetail; we only add our domain exceptions here.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail handleNotFound(NotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Not Found");
        return problem;
    }

    @ExceptionHandler(CoachUnavailableException.class)
    public ProblemDetail handleCoachUnavailable(CoachUnavailableException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
        problem.setTitle("AI Coach Unavailable");
        return problem;
    }

    @ExceptionHandler(CoachUpstreamException.class)
    public ProblemDetail handleCoachUpstream(CoachUpstreamException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, ex.getMessage());
        problem.setTitle("AI Coach Error");
        return problem;
    }
}
