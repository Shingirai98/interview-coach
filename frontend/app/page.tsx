import Link from "next/link";
import ProgressRing from "@/components/ProgressRing";
import { StatusBadge } from "@/components/Badges";
import { fetchLessons, fetchModules, fetchProgress } from "@/lib/api";
import { completionPercent, continueTarget } from "@/lib/progress";

export default async function DashboardPage() {
  const [modules, lessons, progress] = await Promise.all([
    fetchModules(),
    fetchLessons("SYSTEM_DESIGN"),
    fetchProgress(),
  ]);

  const next = continueTarget(lessons);
  const percent = completionPercent(lessons);
  const lastTouched = progress[0] ?? null;

  return (
    <div className="space-y-12">
      <section>
        <p className="font-mono text-xs tracking-widest text-accent">ZERO → HERO</p>
        <h1 className="mt-2 text-3xl font-semibold tracking-tight">
          Technical interview prep, one lesson at a time.
        </h1>
        <p className="mt-2 max-w-2xl text-muted">
          Scenario-based system design lessons with visual model answers. Backend coding and
          behavioral modules follow in later phases.
        </p>
      </section>

      {next && (
        <section className="flex flex-wrap items-center justify-between gap-6 rounded-xl border border-accent-dim/50 bg-panel p-6">
          <div>
            <div className="font-mono text-[11px] tracking-widest text-muted">
              {lastTouched ? "CONTINUE WHERE YOU LEFT OFF" : "START HERE"}
            </div>
            <div className="mt-1 text-xl font-semibold">
              Lesson {next.ordinal}: {next.title}
            </div>
            <div className="mt-1 max-w-xl text-sm text-muted">{next.summary}</div>
          </div>
          <Link
            href={`/system-design/${next.slug}`}
            className="rounded bg-accent px-6 py-3 font-mono text-xs font-semibold tracking-wider text-ink transition hover:bg-accent-dim"
          >
            {next.status === "IN_PROGRESS" ? "RESUME →" : "BEGIN →"}
          </Link>
        </section>
      )}

      <section>
        <h2 className="mb-4 font-mono text-xs tracking-widest text-muted">MODULES</h2>
        <div className="grid gap-4 md:grid-cols-3">
          {modules.map((mod) => {
            const isLive = mod.code === "SYSTEM_DESIGN";
            const modulePercent = isLive ? percent : 0;
            const card = (
              <div
                className={`flex h-full items-center gap-5 rounded-xl border bg-panel p-5 transition ${
                  isLive
                    ? "border-line hover:border-accent"
                    : "border-line/60 opacity-50"
                }`}
              >
                <ProgressRing percent={modulePercent} size={64} />
                <div>
                  <div className="font-mono text-[11px] tracking-widest text-muted">
                    PHASE {mod.phase}
                  </div>
                  <div className="mt-0.5 font-semibold">{mod.title}</div>
                  <div className="mt-1 text-xs text-muted">
                    {isLive
                      ? `${mod.completedCount}/${mod.lessonCount} lessons complete`
                      : "Coming after the system design module"}
                  </div>
                </div>
              </div>
            );
            return isLive ? (
              <Link key={mod.code} href="/system-design">
                {card}
              </Link>
            ) : (
              <div key={mod.code}>{card}</div>
            );
          })}
        </div>
      </section>

      {progress.length > 0 && (
        <section>
          <h2 className="mb-4 font-mono text-xs tracking-widest text-muted">RECENT ACTIVITY</h2>
          <ul className="divide-y divide-line rounded-xl border border-line bg-panel">
            {progress.slice(0, 5).map((entry) => (
              <li key={entry.lessonSlug}>
                <Link
                  href={`/system-design/${entry.lessonSlug}`}
                  className="flex items-center justify-between gap-4 px-5 py-3.5 transition hover:bg-panel-2"
                >
                  <span className="text-sm">{entry.lessonTitle}</span>
                  <StatusBadge status={entry.status} />
                </Link>
              </li>
            ))}
          </ul>
        </section>
      )}
    </div>
  );
}
