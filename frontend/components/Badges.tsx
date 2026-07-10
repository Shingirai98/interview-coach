import { difficultyLabel } from "@/lib/progress";
import type { LessonStatus } from "@/lib/types";

export function DifficultyBadge({ difficulty }: { difficulty: number }) {
  return (
    <span className="inline-flex items-center gap-1.5 rounded border border-line bg-panel-2 px-2 py-0.5 font-mono text-[11px] tracking-wider text-muted">
      <span className="text-accent">
        {"●".repeat(difficulty)}
        <span className="opacity-25">{"●".repeat(5 - difficulty)}</span>
      </span>
      {difficultyLabel(difficulty).toUpperCase()}
    </span>
  );
}

const STATUS_STYLES: Record<LessonStatus, { label: string; className: string }> = {
  NOT_STARTED: { label: "NOT STARTED", className: "text-muted border-line" },
  IN_PROGRESS: { label: "IN PROGRESS", className: "text-accent border-accent-dim" },
  COMPLETED: { label: "COMPLETED", className: "text-good border-good/40" },
};

export function StatusBadge({ status }: { status: LessonStatus }) {
  const { label, className } = STATUS_STYLES[status];
  return (
    <span
      className={`inline-flex rounded border bg-panel-2 px-2 py-0.5 font-mono text-[11px] tracking-wider ${className}`}
    >
      {label}
    </span>
  );
}
