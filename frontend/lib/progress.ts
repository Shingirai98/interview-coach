import type { LessonSummary } from "./types";

/** Percentage (0-100, rounded) of lessons completed. */
export function completionPercent(lessons: Pick<LessonSummary, "status">[]): number {
  if (lessons.length === 0) return 0;
  const done = lessons.filter((l) => l.status === "COMPLETED").length;
  return Math.round((done / lessons.length) * 100);
}

/**
 * The lesson to surface as "continue where you left off": the first
 * IN_PROGRESS lesson in course order, otherwise the first not-yet-completed
 * one, otherwise null (course finished).
 */
export function continueTarget<T extends Pick<LessonSummary, "status" | "ordinal">>(
  lessons: T[],
): T | null {
  const ordered = [...lessons].sort((a, b) => a.ordinal - b.ordinal);
  return (
    ordered.find((l) => l.status === "IN_PROGRESS") ??
    ordered.find((l) => l.status !== "COMPLETED") ??
    null
  );
}

/** Label for a difficulty rating 1..5. */
export function difficultyLabel(difficulty: number): string {
  const labels = ["Intro", "Easy", "Core", "Hard", "Expert"];
  return labels[Math.min(Math.max(difficulty, 1), 5) - 1];
}
