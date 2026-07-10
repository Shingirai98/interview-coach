import Link from "next/link";
import { DifficultyBadge, StatusBadge } from "@/components/Badges";
import { fetchLessons } from "@/lib/api";

export default async function LessonListPage() {
  const lessons = await fetchLessons("SYSTEM_DESIGN");

  return (
    <div>
      <p className="font-mono text-xs tracking-widest text-accent">PHASE 1</p>
      <h1 className="mt-2 text-3xl font-semibold tracking-tight">System Design</h1>
      <p className="mt-2 max-w-2xl text-muted">
        Ordered lessons — each builds on the last. Lessons 1–3 are the pre-interview priority.
      </p>

      <ol className="mt-8 space-y-3">
        {lessons.map((lesson) => (
          <li key={lesson.slug}>
            <Link
              href={`/system-design/${lesson.slug}`}
              data-testid={`lesson-${lesson.slug}`}
              className="group flex items-start gap-5 rounded-xl border border-line bg-panel p-5 transition hover:border-accent"
            >
              <span className="mt-0.5 font-mono text-2xl font-semibold text-line transition group-hover:text-accent">
                {String(lesson.ordinal).padStart(2, "0")}
              </span>
              <span className="flex-1">
                <span className="flex flex-wrap items-center gap-3">
                  <span className="text-lg font-semibold">{lesson.title}</span>
                  <DifficultyBadge difficulty={lesson.difficulty} />
                  <StatusBadge status={lesson.status} />
                </span>
                <span className="mt-1.5 block max-w-3xl text-sm leading-relaxed text-muted">
                  {lesson.summary}
                </span>
              </span>
              <span className="mt-1 font-mono text-muted transition group-hover:translate-x-1 group-hover:text-accent">
                →
              </span>
            </Link>
          </li>
        ))}
      </ol>
    </div>
  );
}
