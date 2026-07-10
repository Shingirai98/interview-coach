package com.interviewcoach.coach;

/** The model API call failed after retries — surfaces as 502. */
public class CoachUpstreamException extends CoachException {

    public CoachUpstreamException(String message, Throwable cause) {
        super(message, cause);
    }
}
