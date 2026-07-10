"use client";

import { useEffect, useId, useRef, useState } from "react";
import type MermaidType from "mermaid";

let mermaidPromise: Promise<typeof MermaidType> | null = null;

function getMermaid(): Promise<typeof MermaidType> {
  if (!mermaidPromise) {
    mermaidPromise = import("mermaid").then((mod) => {
      const mermaid = mod.default;
      mermaid.initialize({
        startOnLoad: false,
        theme: "dark",
        darkMode: true,
        fontFamily: "var(--font-jetbrains), ui-monospace, monospace",
        themeVariables: {
          background: "#131826",
          primaryColor: "#1e293b",
          primaryBorderColor: "#64748b",
          primaryTextColor: "#f8fafc",
          lineColor: "#8b97ab",
          fontSize: "14px",
        },
      });
      return mermaid;
    });
  }
  return mermaidPromise;
}

interface Props {
  code: string;
  className?: string;
  /**
   * Render at the diagram's natural pixel size instead of shrinking to fit
   * the container — use inside a pan/zoom viewport (the stepper) so node
   * text stays readable.
   */
  natural?: boolean;
}

export default function MermaidDiagram({ code, className, natural = false }: Props) {
  const hostId = useId().replace(/[^a-zA-Z0-9]/g, "");
  const renderCount = useRef(0);
  const [svg, setSvg] = useState<string>("");
  const [naturalWidth, setNaturalWidth] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;
    renderCount.current += 1;
    const renderId = `mmd-${hostId}-${renderCount.current}`;

    getMermaid()
      .then((mermaid) => mermaid.render(renderId, code))
      .then(({ svg }) => {
        if (cancelled) return;
        setSvg(svg);
        setError(null);
        // mermaid encodes the diagram's natural size as an inline max-width
        const match = svg.match(/max-width:\s*([\d.]+)px/);
        setNaturalWidth(match ? Math.ceil(parseFloat(match[1])) : null);
      })
      .catch((err) => {
        if (!cancelled) setError(String(err));
        // mermaid.render leaves an orphaned error element behind on failure
        document.getElementById(`d${renderId}`)?.remove();
      });

    return () => {
      cancelled = true;
    };
  }, [code, hostId]);

  if (error) {
    return (
      <pre className="overflow-x-auto rounded-lg border border-danger/40 bg-panel p-4 font-mono text-xs text-danger">
        Diagram failed to render: {error}
      </pre>
    );
  }

  return (
    <div
      className={`mermaid-host flex justify-center ${className ?? ""}`}
      data-testid="mermaid-diagram"
      style={natural && naturalWidth ? { width: naturalWidth, maxWidth: "none" } : undefined}
      dangerouslySetInnerHTML={{ __html: svg }}
    />
  );
}
