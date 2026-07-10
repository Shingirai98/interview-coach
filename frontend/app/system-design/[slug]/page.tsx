import Link from "next/link";
import { notFound } from "next/navigation";
import { DifficultyBadge } from "@/components/Badges";
import LessonTabs from "@/components/LessonTabs";
import ProgressActions from "@/components/ProgressActions";
import { fetchLesson } from "@/lib/api";

export default async function LessonPage({
  params,
}: {
  params: Promise<{ slug: string }>;
}) {
  const { slug } = await params;
  const lesson = await fetchLesson(slug);
  if (!lesson) notFound();

  return (
    <div>
      <div className="mb-8 flex flex-wrap items-start justify-between gap-4">
        <div>
          <Link
            href="/system-design"
            className="font-mono text-xs tracking-widest text-muted hover:text-accent"
          >
            ← SYSTEM DESIGN
          </Link>
          <h1 className="mt-2 flex flex-wrap items-center gap-4 text-3xl font-semibold tracking-tight">
            <span className="font-mono text-accent">{String(lesson.ordinal).padStart(2, "0")}</span>
            {lesson.title}
          </h1>
          <div className="mt-3 flex items-center gap-3">
            <DifficultyBadge difficulty={lesson.difficulty} />
          </div>
        </div>
        <ProgressActions slug={lesson.slug} status={lesson.status} />
      </div>

      <LessonTabs lesson={lesson} />
    </div>
  );
}
