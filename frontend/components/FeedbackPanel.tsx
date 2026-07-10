import { barWidth, scoreTone, TONE_COLOR } from "@/lib/feedback";
import type { Feedback } from "@/lib/types";

/**
 * Structured feedback display (spec §9): per-dimension horizontal score bars,
 * strengths/gaps, and "one thing to fix first" highlighted.
 */
export default function FeedbackPanel({ feedback }: { feedback: Feedback }) {
  const tone = scoreTone(feedback.overallScore);

  if (feedback.parseFailed) {
    return (
      <div
        data-testid="feedback-panel"
        className="rounded-xl border border-danger/40 bg-panel p-5 text-sm text-fg/90"
      >
        <div className="mb-1 font-mono text-[11px] tracking-widest text-danger">
          FEEDBACK UNAVAILABLE
        </div>
        {feedback.summary}
      </div>
    );
  }

  return (
    <div data-testid="feedback-panel" className="space-y-6">
      {/* Overall */}
      <div className="flex items-center gap-5 rounded-xl border border-line bg-panel p-5">
        <div
          className="font-mono text-5xl font-semibold"
          style={{ color: TONE_COLOR[tone] }}
          data-testid="overall-score"
        >
          {feedback.overallScore}
        </div>
        <div>
          <div className="font-mono text-[11px] tracking-widest text-muted">
            OVERALL / 100 · SCORED BY {feedback.modelId.toUpperCase()}
          </div>
          <p className="mt-1 text-sm leading-relaxed text-fg/90">{feedback.summary}</p>
        </div>
      </div>

      {/* Per-dimension bars */}
      <div className="rounded-xl border border-line bg-panel p-5">
        <div className="mb-4 font-mono text-[11px] tracking-widest text-muted">BY DIMENSION</div>
        <ul className="space-y-4">
          {feedback.dimensions.map((dim) => (
            <li key={dim.key} data-testid={`dimension-${dim.key}`}>
              <div className="mb-1 flex items-baseline justify-between gap-4">
                <span className="text-sm font-medium">{dim.label}</span>
                <span className="font-mono text-xs text-muted">
                  {dim.weight != null && <span className="mr-2 opacity-60">w{dim.weight}%</span>}
                  <span style={{ color: TONE_COLOR[scoreTone(dim.score)] }}>{dim.score}</span>
                </span>
              </div>
              <div className="h-2 overflow-hidden rounded-full bg-panel-2">
                <div
                  className="h-full rounded-full transition-all"
                  style={{
                    width: `${barWidth(dim.score)}%`,
                    background: TONE_COLOR[scoreTone(dim.score)],
                  }}
                />
              </div>
              <div className="mt-2 grid gap-x-6 gap-y-1 text-[13px] leading-relaxed sm:grid-cols-2">
                {dim.strengths && (
                  <div>
                    <span className="font-mono text-[10px] tracking-widest text-good">GOOD </span>
                    <span className="text-fg/80">{dim.strengths}</span>
                  </div>
                )}
                {dim.gaps && (
                  <div>
                    <span className="font-mono text-[10px] tracking-widest text-danger">GAPS </span>
                    <span className="text-fg/80">{dim.gaps}</span>
                  </div>
                )}
              </div>
              {dim.nextAction && (
                <div className="mt-1 text-[13px] text-muted">→ {dim.nextAction}</div>
              )}
            </li>
          ))}
        </ul>
      </div>

      {/* One thing to fix first — highlighted per spec */}
      {feedback.oneThingToFixFirst && (
        <div
          data-testid="fix-first"
          className="rounded-xl border border-accent-dim bg-panel p-5"
        >
          <div className="mb-1 font-mono text-[11px] tracking-widest text-accent">
            FIX THIS FIRST
          </div>
          <p className="text-sm leading-relaxed text-fg/90">{feedback.oneThingToFixFirst}</p>
        </div>
      )}

      {feedback.strongestMoment && (
        <blockquote className="border-l-2 border-good/50 pl-4 text-sm italic text-muted">
          <span className="mr-2 font-mono text-[10px] not-italic tracking-widest text-good">
            STRONGEST MOMENT
          </span>
          {feedback.strongestMoment}
        </blockquote>
      )}
    </div>
  );
}
