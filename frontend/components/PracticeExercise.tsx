"use client";

import { useState } from "react";
import FeedbackPanel from "./FeedbackPanel";
import Markdown from "./Markdown";
import { requestFeedback, submitAttempt } from "@/lib/coach";
import type { Exercise, Feedback } from "@/lib/types";

type Phase = "editing" | "submitting" | "scoring" | "done";

/**
 * The practice flow (spec §9): textarea → submit attempt → synchronous AI
 * evaluation with a spinner (~5-15s) → structured feedback panel.
 */
export default function PracticeExercise({ exercise }: { exercise: Exercise }) {
  const [answer, setAnswer] = useState("");
  const [phase, setPhase] = useState<Phase>("editing");
  const [feedback, setFeedback] = useState<Feedback | null>(null);
  const [error, setError] = useState<string | null>(null);

  const busy = phase === "submitting" || phase === "scoring";

  async function onSubmit() {
    setError(null);
    setPhase("submitting");
    try {
      const attempt = await submitAttempt(exercise.id, answer);
      setPhase("scoring");
      const result = await requestFeedback(attempt.id);
      setFeedback(result);
      setPhase("done");
    } catch (e) {
      setError(e instanceof Error ? e.message : String(e));
      setPhase("editing");
    }
  }

  return (
    <section className="rounded-xl border border-line bg-panel p-6">
      <div className="mb-3 font-mono text-[11px] tracking-widest text-muted">
        EXERCISE {exercise.ordinal} · {exercise.kind.replace("_", " ")}
      </div>
      <Markdown>{exercise.promptMd}</Markdown>

      <div className="mt-6">
        <div className="mb-2 font-mono text-[11px] tracking-widest text-muted">SCORED AGAINST</div>
        <ul className="space-y-1.5">
          {exercise.rubric.dimensions.map((dim) => (
            <li key={dim.key} className="flex items-center justify-between gap-4 text-sm">
              <span className="text-fg/85">{dim.label}</span>
              <span className="font-mono text-xs text-accent">{dim.weight}%</span>
            </li>
          ))}
        </ul>
      </div>

      <textarea
        data-testid="practice-answer"
        value={answer}
        onChange={(e) => setAnswer(e.target.value)}
        disabled={busy}
        placeholder="Write your answer as you would say it in the interview…"
        className="mt-6 h-56 w-full resize-y rounded-lg border border-line bg-ink p-4 text-sm leading-relaxed text-fg placeholder:text-muted/60 focus:border-accent focus:outline-none disabled:opacity-60"
      />

      {error && (
        <div
          data-testid="feedback-error"
          className="mt-3 rounded-lg border border-danger/40 bg-panel-2 px-4 py-3 text-sm text-danger"
        >
          {error}
        </div>
      )}

      <div className="mt-3 flex items-center justify-between gap-4">
        <span className="font-mono text-[11px] text-muted" data-testid="practice-status">
          {phase === "submitting" && "SAVING ATTEMPT…"}
          {phase === "scoring" && "COACH IS SCORING AGAINST THE RUBRIC — USUALLY 5–15s"}
          {phase === "done" && "SCORED — SUBMIT AGAIN TO RETRY WITH A NEW ATTEMPT"}
          {phase === "editing" && !error && "FEEDBACK IS AI-SCORED AGAINST THE RUBRIC ABOVE"}
          {phase === "editing" && error && "FIX THE ISSUE AND TRY AGAIN"}
        </span>
        <button
          type="button"
          data-testid="practice-submit"
          onClick={onSubmit}
          disabled={busy || answer.trim().length === 0}
          className="rounded border border-accent-dim bg-panel-2 px-5 py-2 font-mono text-xs tracking-wider text-accent transition hover:border-accent disabled:cursor-not-allowed disabled:opacity-50"
        >
          {busy ? (
            <span className="inline-flex items-center gap-2">
              <span className="h-3 w-3 animate-spin rounded-full border-2 border-accent border-t-transparent" />
              {phase === "submitting" ? "SAVING…" : "SCORING…"}
            </span>
          ) : (
            "SUBMIT FOR FEEDBACK"
          )}
        </button>
      </div>

      {feedback && (
        <div className="mt-8">
          <FeedbackPanel feedback={feedback} />
        </div>
      )}
    </section>
  );
}
