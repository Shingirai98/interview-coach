import type { Attempt, Feedback } from "./types";

/**
 * Client-side calls for the practice flow. Uses relative /api URLs, which
 * Next rewrites to the backend.
 */

class ApiError extends Error {
  status: number;

  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

async function post<T>(path: string, body?: unknown): Promise<T> {
  const res = await fetch(path, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (!res.ok) {
    // Backend errors are RFC-7807 problem+json with a human-readable detail
    let detail = `Request failed (${res.status})`;
    try {
      const problem = await res.json();
      if (problem.detail) detail = problem.detail;
    } catch {
      // keep the generic message
    }
    throw new ApiError(res.status, detail);
  }
  return res.json() as Promise<T>;
}

export function submitAttempt(exerciseId: number, answerText: string): Promise<Attempt> {
  return post(`/api/exercises/${exerciseId}/attempts`, { answerText });
}

export function requestFeedback(attemptId: number): Promise<Feedback> {
  return post(`/api/attempts/${attemptId}/feedback`);
}
