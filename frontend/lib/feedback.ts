/** Pure helpers for rendering feedback — unit-tested with Vitest. */

export type ScoreTone = "strong" | "fair" | "weak";

/** Bucket a 0-100 score into a display tone. */
export function scoreTone(score: number): ScoreTone {
  if (score >= 75) return "strong";
  if (score >= 50) return "fair";
  return "weak";
}

export const TONE_COLOR: Record<ScoreTone, string> = {
  strong: "var(--color-good)",
  fair: "var(--color-accent)",
  weak: "var(--color-danger)",
};

/** Width (0-100) for a score bar, clamped so tiny scores stay visible. */
export function barWidth(score: number): number {
  return Math.min(100, Math.max(3, score));
}
