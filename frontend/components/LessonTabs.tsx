"use client";

import { useState } from "react";
import Markdown from "./Markdown";
import MermaidDiagram from "./MermaidDiagram";
import ModelAnswerStepper from "./ModelAnswerStepper";
import type { LessonDetail } from "@/lib/types";

const TABS = [
  { id: "learn", label: "Learn" },
  { id: "model-answer", label: "Model Answer" },
  { id: "practice", label: "Practice" },
] as const;

type TabId = (typeof TABS)[number]["id"];

export default function LessonTabs({ lesson }: { lesson: LessonDetail }) {
  const [tab, setTab] = useState<TabId>("learn");

  return (
    <div>
      <div role="tablist" className="mb-8 flex gap-1 border-b border-line">
        {TABS.map(({ id, label }) => (
          <button
            key={id}
            role="tab"
            aria-selected={tab === id}
            data-testid={`tab-${id}`}
            onClick={() => setTab(id)}
            className={`-mb-px border-b-2 px-4 py-2.5 text-sm font-medium transition ${
              tab === id
                ? "border-accent text-accent"
                : "border-transparent text-muted hover:text-fg"
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      {tab === "learn" && (
        <div className="space-y-10">
          {lesson.concepts.map((concept) => (
            <section key={concept.ordinal} className="max-w-3xl">
              <h2 className="mb-3 flex items-baseline gap-3 text-xl font-semibold">
                <span className="font-mono text-sm text-accent">
                  {String(concept.ordinal).padStart(2, "0")}
                </span>
                {concept.title}
              </h2>
              <Markdown>{concept.bodyMd}</Markdown>
              {concept.diagramMermaid && (
                <div className="mt-5 rounded-xl border border-line bg-panel p-5">
                  <MermaidDiagram code={concept.diagramMermaid} />
                </div>
              )}
            </section>
          ))}
        </div>
      )}

      {tab === "model-answer" && <ModelAnswerStepper steps={lesson.modelAnswerSteps} />}

      {tab === "practice" && (
        <div className="max-w-3xl space-y-8">
          {lesson.exercises.map((exercise) => (
            <section key={exercise.id} className="rounded-xl border border-line bg-panel p-6">
              <div className="mb-3 font-mono text-[11px] tracking-widest text-muted">
                EXERCISE {exercise.ordinal} · {exercise.kind.replace("_", " ")}
              </div>
              <Markdown>{exercise.promptMd}</Markdown>

              <div className="mt-6">
                <div className="mb-2 font-mono text-[11px] tracking-widest text-muted">
                  SCORED AGAINST
                </div>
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
                placeholder="Write your answer as you would say it in the interview…"
                className="mt-6 h-56 w-full resize-y rounded-lg border border-line bg-ink p-4 text-sm leading-relaxed text-fg placeholder:text-muted/60 focus:border-accent focus:outline-none"
              />
              <div className="mt-3 flex items-center justify-between">
                <span className="font-mono text-[11px] text-muted">
                  AI feedback lands in the next milestone (M2)
                </span>
                <button
                  type="button"
                  disabled
                  title="Submitting for AI feedback arrives in M2"
                  className="cursor-not-allowed rounded border border-line bg-panel-2 px-5 py-2 font-mono text-xs tracking-wider text-muted opacity-60"
                >
                  SUBMIT FOR FEEDBACK
                </button>
              </div>
            </section>
          ))}
        </div>
      )}
    </div>
  );
}
