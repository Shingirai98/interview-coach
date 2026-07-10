package com.interviewcoach.coach;

public class CoachException extends RuntimeException {

    public CoachException(String message) {
        super(message);
    }

    public CoachException(String message, Throwable cause) {
        super(message, cause);
    }
}
