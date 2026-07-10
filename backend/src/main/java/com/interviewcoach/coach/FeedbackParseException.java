package com.interviewcoach.coach;

/** The model's output could not be parsed/validated as §6.1 feedback JSON. */
public class FeedbackParseException extends CoachException {

    public FeedbackParseException(String message) {
        super(message);
    }

    public FeedbackParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
