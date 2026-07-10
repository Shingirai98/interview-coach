"use client";

import { useRouter } from "next/navigation";
import { useEffect, useState, useTransition } from "react";
import type { LessonStatus } from "@/lib/types";

async function putProgress(slug: string, status: LessonStatus) {
  await fetch(`/api/progress/${encodeURIComponent(slug)}`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ status }),
  });
}

/**
 * Marks a lesson IN_PROGRESS on first open and renders a toggle to mark it
 * COMPLETED (spec §7 PUT /api/progress/{lessonSlug}).
 */
export default function ProgressActions({
  slug,
  status,
}: {
  slug: string;
  status: LessonStatus;
}) {
  const router = useRouter();
  const [current, setCurrent] = useState<LessonStatus>(status);
  const [isPending, startTransition] = useTransition();

  useEffect(() => {
    if (status === "NOT_STARTED") {
      putProgress(slug, "IN_PROGRESS").then(() => setCurrent("IN_PROGRESS"));
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [slug]);

  const completed = current === "COMPLETED";

  function toggle() {
    const nextStatus: LessonStatus = completed ? "IN_PROGRESS" : "COMPLETED";
    startTransition(async () => {
      await putProgress(slug, nextStatus);
      setCurrent(nextStatus);
      router.refresh();
    });
  }

  return (
    <button
      type="button"
      onClick={toggle}
      disabled={isPending}
      data-testid="toggle-complete"
      className={`rounded border px-4 py-2 font-mono text-xs tracking-wider transition disabled:opacity-50 ${
        completed
          ? "border-good/50 text-good hover:border-good"
          : "border-accent-dim text-accent hover:border-accent"
      }`}
    >
      {completed ? "✓ COMPLETED" : "MARK COMPLETE"}
    </button>
  );
}
