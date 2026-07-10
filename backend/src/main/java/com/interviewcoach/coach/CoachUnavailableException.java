package com.interviewcoach.coach;

/** The AI coach is not configured (no API key) — surfaces as 503. */
public class CoachUnavailableException extends CoachException {

    public CoachUnavailableException(String message) {
        super(message);
    }
}
