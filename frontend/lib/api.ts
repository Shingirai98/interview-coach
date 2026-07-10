import type { LessonDetail, LessonSummary, ModuleSummary, ProgressEntry } from "./types";

const BACKEND_URL = process.env.BACKEND_URL ?? "http://localhost:8080";

async function getJson<T>(path: string): Promise<T> {
  const res = await fetch(`${BACKEND_URL}${path}`, { cache: "no-store" });
  if (!res.ok) {
    throw new Error(`GET ${path} failed: ${res.status}`);
  }
  return res.json() as Promise<T>;
}

export function fetchModules(): Promise<ModuleSummary[]> {
  return getJson("/api/modules");
}

export function fetchLessons(module = "SYSTEM_DESIGN"): Promise<LessonSummary[]> {
  return getJson(`/api/lessons?module=${encodeURIComponent(module)}`);
}

export function fetchLesson(slug: string): Promise<LessonDetail | null> {
  return getJson<LessonDetail>(`/api/lessons/${encodeURIComponent(slug)}`).catch((e) => {
    if (String(e).includes("404")) return null;
    throw e;
  });
}

export function fetchProgress(): Promise<ProgressEntry[]> {
  return getJson("/api/progress");
}
