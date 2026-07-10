# Progress

Tracking against the milestones in [interview-coach-spec.md](../interview-coach-spec.md) §12.
Interview date: **Wednesday, July 15, 2026** — Lessons 1–3 and the AI feedback loop are the
pre-interview priority.

> **Pre-interview MVP definition of done (spec §12) is met as of M2:** open Lesson 2,
> click through the visual model answer, submit a practice answer, receive structured
> AI feedback with per-dimension scores (requires `ANTHROPIC_API_KEY` in `.env`).

## ✅ M1 — Scaffold, schema, Lessons 1–2, Mermaid stepper (DONE, 2026-07-10)

**Backend**
- [x] Gradle (Kotlin DSL) + Spring Boot 3.3.5 + Java 21 project
- [x] Flyway `V1__init.sql` — full §5 schema including M2/M3 tables (attempt, coach_feedback, coach_session, coach_message)
- [x] REST API (§7 subset): `GET /api/modules`, `GET /api/lessons?module=`, `GET /api/lessons/{slug}`, `GET/PUT /api/progress`
- [x] Conventions: record DTOs, Bean Validation, RFC-7807 problem+json via `@ControllerAdvice`, ETag caching (`ShallowEtagHeaderFilter`, verified 304)
- [x] Idempotent JSON seed importer with rubric validation (weights must sum to 100)
- [x] M2 hooks: `coach.model-id` property (default `claude-sonnet-5`), `ANTHROPIC_API_KEY` from env, token caps in config
- [x] Single-user model (first `app_user` row, created by seeder)

**Content**
- [x] Lesson 1 *Foundations* — 4 concepts, 6-step model answer (URL shortener), 1 exercise + rubric
- [x] Lesson 2 *Real-Time Hotel Availability & Pricing* — 5 concepts, 8-step model answer (full §10 arc: clarify → baseline → Redis → event-driven invalidation → K8s → shard-vs-replica → consistency/SLIs → failure modes), 1 exercise with the §6 rubric

**Frontend**
- [x] Next.js 15 + TS + Tailwind v4 (`@theme` in CSS, no tailwind.config.js), dark theme, amber accent, mono technical labels
- [x] Dashboard: module cards + progress rings, "continue where you left off", recent activity
- [x] Lesson list with difficulty/status badges
- [x] Lesson page: Learn / Model Answer / Practice tabs
- [x] **Mermaid stepper**: prev/next, clickable dots, ← → keys, pan/zoom (react-zoom-pan-pinch), narration beside diagram
- [x] Practice tab: prompt + rubric weights + textarea (submit disabled until M2)
- [x] Progress: auto-IN_PROGRESS on open, mark-complete toggle

**Tests & infra**
- [x] Unit: rubric/seed parsing, LessonService (JUnit 5 + Mockito) — green
- [x] Integration: 7 Testcontainers API tests (list/detail/ETag 304/404 problem+json/progress/seed idempotency) — green
- [x] Frontend: 7 Vitest tests (progress utils) — green
- [x] Playwright: 4 smoke tests incl. the definition-of-done click-through — green
- [x] Docker Compose (postgres/backend/frontend) + Dockerfiles, Makefile (`dev/test/seed/reset-db/…`), `.env.example`

**Known gaps / notes**
- `docker-compose up --build` images are written but not built/verified locally (only `make dev` path verified)
- Practice submit button is a stub (by design — M2)
- Coach nav item is a disabled placeholder (M3)

## ✅ M2 — Attempts + AI feedback (DONE, 2026-07-10)

- [x] Anthropic Java SDK verified against live docs before coding: `com.anthropic:anthropic-java:2.47.1`, `AnthropicOkHttpClient`, string model IDs
- [x] `POST /api/exercises/{id}/attempts` — persists answer text (validated, 201)
- [x] `POST /api/attempts/{id}/feedback` — §6.1 prompt (lesson context + exercise + rubric + answer), JSON-only output, fences stripped defensively; **idempotent per attempt**
- [x] Output validation (scores 0-100, one entry per rubric key); one corrective retry; flagged zero-score fallback with raw output stored (§6.1)
- [x] `GET /api/attempts/{id}` — attempt + feedback (rubric labels/weights joined in)
- [x] `progress_snapshot.best_score` updated (keeps the higher score)
- [x] Feedback UI: overall score, per-dimension horizontal bars (tone-colored, weight labels), strengths/gaps/next-action, "fix this first" highlighted, strongest-moment quote; submit enabled with scoring spinner
- [x] §6.3 guards: 60s timeout, 1 retry (SDK-native, 429/5xx), `max_tokens` from `coach.max-feedback-tokens`, key never logged; 503/502 problem+json when unconfigured/failing
- [x] Tests: prompt-builder + parser unit tests, FeedbackService with mocked client (retry/fallback/idempotency/best-score), Testcontainers flow test with mocked model, opt-in live test (`ANTHROPIC_LIVE_TEST=true`), Playwright submit-flow smoke (passes with or without a key)

**Known gaps / notes**
- The corrective retry re-sends the original prompt + bad output in one user turn (single-turn client abstraction) rather than a true multi-turn conversation
- Feedback is one-shot per attempt; retrying means submitting a new attempt (by design — attempts are the history)

## 🔜 M3 — Coach chat, dashboard polish, Lessons 3–6

- [ ] `POST /api/coach/sessions`, `POST …/messages` (SSE streaming via `SseEmitter`), `GET …/{id}` transcript
- [ ] Coach persona system prompt as versioned resource file (§6.2), lesson-context injection, history truncation (~20 msgs + summary)
- [ ] `/coach` chat UI: EventSource streaming, token-by-token render, no layout shift, lesson-context selector
- [ ] Lessons 3–6 content (Search at Scale, Booking Flow & Consistency, Resilience & Operations, Capacity Estimation)
- [ ] Polish pass + remaining §11 tests

## 🗓 M4+ — Post-interview (Phases 2–3)

- [ ] Coding drills: `Exercise.kind = CODE`, execution strategy decision (sandboxed JVM vs judge0 vs AI-review-only), AI code review rubric
- [ ] Timed mock-interview mode (40 min coding + 45 min design), countdown UI, post-session scored report
- [ ] Behavioral bank (STAR method), AI interviewer role-play

## 💡 Ideas / future improvements (not committed)

- Diagram "diff highlighting": color the nodes added at each stepper step so the evolution pops visually
- Spaced-repetition review queue over completed lessons
- Export a lesson's model answer as a printable one-pager / cheat sheet for pre-interview review
- Answer timer in Practice tab (simulate the 45-minute pressure), plus word-count hint
- Keyboard shortcut map (`?` overlay); `j/k` for lesson navigation
- Local attempt history diffing: show how your answer improved between attempts
- Voice-input for practice answers (interviews are spoken, not typed)
- Seed content linting in CI (rubric weights, Mermaid parse check) — mermaid-cli could validate diagrams at build time
- CI pipeline (Azure DevOps self-hosted Mac agent per §11): build, unit tests, docker build; integration tests nightly
- Auth + multi-user (post-v1; schema already has `app_user`)
