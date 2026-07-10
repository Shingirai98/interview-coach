"use client";

import { useCallback, useEffect, useState } from "react";
import { TransformComponent, TransformWrapper } from "react-zoom-pan-pinch";
import MermaidDiagram from "./MermaidDiagram";
import Markdown from "./Markdown";
import type { ModelAnswerStep } from "@/lib/types";

interface Props {
  steps: ModelAnswerStep[];
}

/**
 * The core "visual model answer" experience (spec §4): step through the
 * answer with prev/next or arrow keys; the diagram re-renders to the state
 * for each step, narration alongside.
 */
export default function ModelAnswerStepper({ steps }: Props) {
  const [index, setIndex] = useState(0);
  const step = steps[index];

  const prev = useCallback(() => setIndex((i) => Math.max(0, i - 1)), []);
  const next = useCallback(
    () => setIndex((i) => Math.min(steps.length - 1, i + 1)),
    [steps.length],
  );

  useEffect(() => {
    function onKey(event: KeyboardEvent) {
      const target = event.target as HTMLElement | null;
      if (target && ["INPUT", "TEXTAREA", "SELECT"].includes(target.tagName)) return;
      if (event.key === "ArrowLeft") {
        event.preventDefault();
        prev();
      } else if (event.key === "ArrowRight") {
        event.preventDefault();
        next();
      }
    }
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [prev, next]);

  if (steps.length === 0) {
    return <p className="text-muted">No model answer steps for this lesson yet.</p>;
  }

  return (
    <div data-testid="model-answer-stepper">
      {/* Step header + controls */}
      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <div>
          <div className="font-mono text-xs tracking-widest text-muted" data-testid="step-counter">
            STEP {index + 1} OF {steps.length}
          </div>
          <h3 className="mt-1 text-xl font-semibold">{step.title}</h3>
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={prev}
            disabled={index === 0}
            data-testid="step-prev"
            className="rounded border border-line bg-panel px-4 py-2 font-mono text-xs tracking-wider text-fg transition hover:border-accent disabled:cursor-not-allowed disabled:opacity-30"
          >
            ← PREV
          </button>
          <button
            type="button"
            onClick={next}
            disabled={index === steps.length - 1}
            data-testid="step-next"
            className="rounded border border-accent-dim bg-panel px-4 py-2 font-mono text-xs tracking-wider text-accent transition hover:border-accent disabled:cursor-not-allowed disabled:opacity-30"
          >
            NEXT →
          </button>
        </div>
      </div>

      {/* Step dots */}
      <div className="mb-6 flex items-center gap-2">
        {steps.map((s, i) => (
          <button
            key={s.ordinal}
            type="button"
            aria-label={`Go to step ${i + 1}: ${s.title}`}
            title={s.title}
            onClick={() => setIndex(i)}
            className={`h-2 rounded-full transition-all ${
              i === index
                ? "w-8 bg-accent"
                : i < index
                  ? "w-2 bg-accent-dim"
                  : "w-2 bg-line hover:bg-muted"
            }`}
          />
        ))}
        <span className="ml-2 font-mono text-[11px] text-muted">← → keys work</span>
      </div>

      {/* Diagram + narration */}
      <div className="grid gap-6 lg:grid-cols-[3fr_2fr]">
        <div className="overflow-hidden rounded-xl border border-line bg-panel">
          <div className="flex items-center justify-between border-b border-line px-4 py-2">
            <span className="font-mono text-[11px] tracking-widest text-muted">
              ARCHITECTURE — STATE {index + 1}/{steps.length}
            </span>
            <span className="font-mono text-[11px] text-muted">scroll to zoom · drag to pan</span>
          </div>
          <TransformWrapper
            minScale={0.3}
            maxScale={4}
            centerOnInit
            wheel={{ step: 0.15 }}
            doubleClick={{ mode: "reset" }}
          >
            <TransformComponent
              wrapperStyle={{ width: "100%", height: "480px" }}
              contentStyle={{ padding: "1.5rem" }}
            >
              <MermaidDiagram code={step.diagramMermaid} natural />
            </TransformComponent>
          </TransformWrapper>
        </div>
        <aside className="rounded-xl border border-line bg-panel p-5" data-testid="step-narration">
          <Markdown>{step.narrationMd}</Markdown>
        </aside>
      </div>
    </div>
  );
}
