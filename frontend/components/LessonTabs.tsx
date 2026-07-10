"use client";

import { useState } from "react";
import Markdown from "./Markdown";
import MermaidDiagram from "./MermaidDiagram";
import ModelAnswerStepper from "./ModelAnswerStepper";
import PracticeExercise from "./PracticeExercise";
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
            <PracticeExercise key={exercise.id} exercise={exercise} />
          ))}
        </div>
      )}
    </div>
  );
}
