package com.interviewcoach.coach;

import org.springframework.stereotype.Component;

/**
 * Builds the prompts for structured exercise feedback (spec §6.1). The model
 * is instructed to return raw JSON only; {@link FeedbackParser} still strips
 * fences defensively before parsing.
 */
@Component
public class PromptBuilder {

    public String feedbackSystemPrompt() {
        return """
                You are an experienced staff engineer at a large travel e-commerce company, \
                evaluating a candidate's written answer to a system design exercise the way \
                a real interviewer scores a 45-minute design round.

                Score strictly but fairly against the rubric you are given. Reward reasoning, \
                explicit tradeoffs, and numbers; penalize name-dropping without justification. \
                Feedback must be specific and actionable — refer to what the candidate actually \
                wrote, not generic advice.

                Respond with RAW JSON ONLY — no markdown fences, no commentary before or after. \
                The JSON must have exactly this shape:
                {
                  "overall_score": <int 0-100, weighted by the rubric weights>,
                  "summary": "<2-3 sentence overall assessment>",
                  "dimensions": [
                    {"key": "<rubric dimension key>", "score": <int 0-100>, \
                "strengths": "<what was good>", "gaps": "<what was missing or wrong>", \
                "next_action": "<one concrete thing to practice>"}
                  ],
                  "strongest_moment": "<quote or paraphrase of the best part of the answer>",
                  "one_thing_to_fix_first": "<the single highest-leverage improvement>"
                }
                Include one dimensions entry for every rubric dimension, using its exact key.""";
    }

    public String feedbackUserMessage(String lessonTitle,
                                      String lessonSummary,
                                      String exercisePromptMd,
                                      String rubricJson,
                                      String answerText) {
        return """
                ## Lesson context
                %s — %s

                ## Exercise the candidate answered
                %s

                ## Scoring rubric (weights sum to 100)
                %s

                ## Candidate's answer
                %s""".formatted(lessonTitle, lessonSummary, exercisePromptMd, rubricJson, answerText);
    }

    /** Appended as a follow-up user turn when the first output failed to parse. */
    public String correctiveMessage(String parseError) {
        return """
                Your previous response could not be parsed as the required JSON (%s). \
                Respond again with RAW JSON ONLY in exactly the shape specified — no markdown \
                fences, no text outside the JSON object.""".formatted(parseError);
    }
}
