# Interview Coach — Product & Technical Specification

**Project codename:** `interview-coach`
**Owner:** Shingirai Maburutse
**Purpose:** A web application that takes the user from zero to hero at technical interviews, starting with **system design**, using visual, scenario-based lessons modeled on real Booking.com-style problems, plus an **AI coach** (Anthropic API) that gives real feedback on the user's answers.
**Hard deadline context:** Booking.com Technical Excellence 1 interview on **Wednesday, July 15, 2026** (90 min: 40 min backend coding + 45 min system design). Phase 1 must be usable for self-study **before** that date. Phases 2–3 are post-interview continuation.

---

## 1. Goals & Non-Goals

### Goals
1. Teach system design interviewing from first principles → advanced, structured as a progression of scenario-based lessons (e.g., "Design real-time hotel availability & pricing").
2. Every lesson pairs **concept explanation → visual architecture diagram → worked model answer → user practice → AI coach feedback**.
3. AI coach evaluates free-text answers against a rubric (clarifying questions asked? baseline architecture? tradeoffs named? scaling & failure handling? monitoring/SLIs?) and returns structured, actionable feedback.
4. Performant, production-quality Java backend — the codebase itself doubles as interview prep for Booking.com's Java stack and as a portfolio piece.

### Non-Goals (v1)
- No multi-user auth/accounts (single local user; simple profile row).
- No mobile app (responsive web is enough).
- No live collaborative whiteboarding.
- No payment/monetization.

---

## 2. Phased Delivery Plan

| Phase | Scope | Target |
|---|---|---|
| **Phase 1 — System Design** | Lesson engine, diagram viewer, scenario library (6 lessons), AI coach for design answers, progress tracking | **Before July 15** (MVP in 1–2 days of Claude Code work) |
| **Phase 2 — Backend Coding** | Coding drill module: problem statements, in-browser editor, test-case runner (server-side JUnit-style execution or judge0-style sandbox — see §8), AI code review | Post-interview |
| **Phase 3 — Full Interview + Behavioral** | Timed mock-interview mode combining design + coding, behavioral question bank (STAR method), AI role-plays the interviewer with follow-up questions, session transcripts & scoring history | Post-interview |

Build the architecture so Phases 2–3 are additive modules, not rewrites: a generic `Module → Lesson → Exercise → Attempt → Feedback` domain model covers all three phases.

---

## 3. Tech Stack

### Backend
- **Java 21** (LTS), **Spring Boot 3.3+**
- Spring Web (REST), Spring Data JPA, Spring Validation, Spring WebFlux **only** for the SSE streaming endpoint (or use `SseEmitter` from Spring MVC — prefer `SseEmitter` to keep the stack simple)
- **PostgreSQL 16** (Docker Compose for local dev)
- **Flyway** for migrations
- **Anthropic Java SDK** for the AI coach. Verify current SDK name, model IDs, and streaming API against the official docs before coding: https://docs.claude.com/en/api/overview (do not trust memorized SDK snippets — check the docs map at https://docs.claude.com/en/docs_site_map.md)
- Testcontainers + JUnit 5 + Mockito for tests
- Gradle (Kotlin DSL)

### Frontend
- **Next.js 14+ (App Router) + TypeScript + Tailwind CSS v4** (note: Tailwind v4 configures via `@theme` in CSS, **not** `tailwind.config.js`)
- shadcn/ui components
- **Diagram rendering: Mermaid.js** for architecture diagrams stored as text in the DB (versionable, AI-generatable). Add `react-zoom-pan-pinch` for pan/zoom on large diagrams.
- Streaming AI responses rendered token-by-token (SSE via `EventSource`).

### Infra / Dev
- Docker Compose: `postgres`, `backend`, `frontend`
- `.env` for `ANTHROPIC_API_KEY` (never committed; provide `.env.example`)
- Makefile or `justfile` with `dev`, `test`, `seed`, `reset-db` targets

### Performance requirements
- P95 API latency < 100 ms for all non-AI endpoints (AI endpoints are streaming; time-to-first-token is what matters — target < 2 s).
- Lesson content served with HTTP caching (`ETag`), diagrams pre-parsed on the client.
- Connection pooling via HikariCP defaults; add indexes per §5.

---

## 4. Domain Model

```
User (single row v1)
 └── Enrollment ──> Module (SYSTEM_DESIGN | BACKEND_CODING | BEHAVIORAL)
                      └── Lesson (ordered)
                            ├── ConceptSection[]   (markdown + optional mermaid diagram)
                            ├── ModelAnswer        (the "how a strong candidate answers" walkthrough, step-ordered, each step tied to a diagram state)
                            └── Exercise[]
                                  └── Attempt[]
                                        └── CoachFeedback (structured JSON from AI)
ProgressSnapshot (per user+lesson: NOT_STARTED | IN_PROGRESS | COMPLETED, score)
CoachSession (conversation thread with the AI coach, message history persisted)
```

Key design decision: **ModelAnswer steps map 1:1 to diagram states.** A lesson's answer is a sequence like:
1. "Ask clarifying questions" → diagram: empty canvas + requirements box
2. "Baseline 3-tier" → diagram: client → API → service → DB
3. "Add caching" → diagram adds Redis
4. "Event-driven invalidation" → adds message broker + invalidator service
5. "Load balancing & horizontal scale" → adds LB + N API instances
6. "Sharding / read replicas" → adds shards/replica
7. "Monitoring & failure modes" → annotates SLIs, failure paths in red

The frontend renders this as a **stepper**: user clicks through steps, the Mermaid diagram morphs at each step, with narration text alongside. This is the core "visual example of how to answer a specific question" experience.

---

## 5. Database Schema (Flyway V1)

```sql
CREATE TABLE app_user (
  id BIGSERIAL PRIMARY KEY,
  display_name TEXT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE module (
  id BIGSERIAL PRIMARY KEY,
  code TEXT NOT NULL UNIQUE,           -- SYSTEM_DESIGN, BACKEND_CODING, BEHAVIORAL
  title TEXT NOT NULL,
  phase SMALLINT NOT NULL              -- 1, 2, 3
);

CREATE TABLE lesson (
  id BIGSERIAL PRIMARY KEY,
  module_id BIGINT NOT NULL REFERENCES module(id),
  slug TEXT NOT NULL UNIQUE,
  title TEXT NOT NULL,
  ordinal INT NOT NULL,
  difficulty SMALLINT NOT NULL,        -- 1..5
  summary TEXT NOT NULL
);
CREATE INDEX idx_lesson_module_ordinal ON lesson(module_id, ordinal);

CREATE TABLE concept_section (
  id BIGSERIAL PRIMARY KEY,
  lesson_id BIGINT NOT NULL REFERENCES lesson(id),
  ordinal INT NOT NULL,
  title TEXT NOT NULL,
  body_md TEXT NOT NULL,
  diagram_mermaid TEXT                 -- nullable
);

CREATE TABLE model_answer_step (
  id BIGSERIAL PRIMARY KEY,
  lesson_id BIGINT NOT NULL REFERENCES lesson(id),
  ordinal INT NOT NULL,
  title TEXT NOT NULL,
  narration_md TEXT NOT NULL,
  diagram_mermaid TEXT NOT NULL        -- full diagram state at this step
);
CREATE INDEX idx_mas_lesson_ordinal ON model_answer_step(lesson_id, ordinal);

CREATE TABLE exercise (
  id BIGSERIAL PRIMARY KEY,
  lesson_id BIGINT NOT NULL REFERENCES lesson(id),
  ordinal INT NOT NULL,
  kind TEXT NOT NULL,                  -- DESIGN_PROMPT | QUIZ | CODE (phase 2)
  prompt_md TEXT NOT NULL,
  rubric_json JSONB NOT NULL           -- see §6
);

CREATE TABLE attempt (
  id BIGSERIAL PRIMARY KEY,
  exercise_id BIGINT NOT NULL REFERENCES exercise(id),
  user_id BIGINT NOT NULL REFERENCES app_user(id),
  answer_text TEXT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_attempt_user_exercise ON attempt(user_id, exercise_id, created_at DESC);

CREATE TABLE coach_feedback (
  id BIGSERIAL PRIMARY KEY,
  attempt_id BIGINT NOT NULL UNIQUE REFERENCES attempt(id),
  score SMALLINT NOT NULL,             -- 0..100
  feedback_json JSONB NOT NULL,        -- structured per-rubric-dimension feedback
  raw_model_output TEXT NOT NULL,
  model_id TEXT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE coach_session (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES app_user(id),
  lesson_id BIGINT REFERENCES lesson(id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE coach_message (
  id BIGSERIAL PRIMARY KEY,
  session_id BIGINT NOT NULL REFERENCES coach_session(id),
  role TEXT NOT NULL,                  -- user | assistant
  content TEXT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_coach_message_session ON coach_message(session_id, created_at);

CREATE TABLE progress_snapshot (
  user_id BIGINT NOT NULL REFERENCES app_user(id),
  lesson_id BIGINT NOT NULL REFERENCES lesson(id),
  status TEXT NOT NULL,                -- NOT_STARTED | IN_PROGRESS | COMPLETED
  best_score SMALLINT,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY (user_id, lesson_id)
);
```

---

## 6. AI Coach Design

### 6.1 Two interaction modes

**A. Structured feedback on an exercise attempt** (`POST /api/attempts/{id}/feedback`)
- Backend builds a prompt: lesson context + exercise prompt + rubric + user's answer.
- Requests **JSON-only output** (instruct the model to return raw JSON, no markdown fences; strip fences defensively before parsing).
- Rubric JSON shape (stored per exercise):

```json
{
  "dimensions": [
    {"key": "clarifying_questions", "label": "Asked clarifying questions / defined scale", "weight": 15},
    {"key": "baseline", "label": "Started with a simple working baseline (3-tier)", "weight": 15},
    {"key": "scaling", "label": "Addressed scale: caching, LB, horizontal scaling", "weight": 20},
    {"key": "consistency", "label": "Data consistency & tradeoffs (CAP, eventual consistency)", "weight": 20},
    {"key": "resilience", "label": "Failure modes, fallbacks, durability", "weight": 15},
    {"key": "observability", "label": "SLIs/SLOs, monitoring, alerting", "weight": 15}
  ]
}
```

- Expected model output shape:

```json
{
  "overall_score": 72,
  "summary": "…2-3 sentence overall assessment…",
  "dimensions": [
    {"key": "clarifying_questions", "score": 80, "strengths": "…", "gaps": "…", "next_action": "…"}
  ],
  "strongest_moment": "…quote or paraphrase from the answer…",
  "one_thing_to_fix_first": "…"
}
```

- Validate against a JSON schema server-side; on parse failure, retry once with a corrective message, then fall back to storing raw text with `score = null` semantics (use 0 + flag in JSON).

**B. Conversational coach** (`POST /api/coach/sessions/{id}/messages`, response streamed via SSE)
- Free-form chat, lesson-aware system prompt. Full message history sent each turn (the API is stateless).
- The coach persona: a senior Booking.com-style interviewer. Socratic — asks follow-ups ("What happens when Redis goes down?") rather than lecturing. Concise. Pushes the user to drive the conversation, mirroring the real interview guidance.

### 6.2 System prompt (coach persona) — store as a versioned resource file

```
You are an experienced staff engineer at a large travel e-commerce company,
coaching a candidate for a 90-minute interview (40 min backend coding,
45 min system design). Interview values: correctness & edge cases, clean
modular code, proactive testing, solid baseline architecture before deep
mechanics, resilience (CAP, caching, load balancing, consistency), and the
candidate DRIVING the conversation (clarifying questions, defining scale,
API contracts first).

Behave like a real interviewer: ask one probing follow-up at a time, let the
candidate think, correct misconceptions precisely, and always tie feedback to
what an interviewer is scoring. Keep responses under 200 words unless the
candidate asks for a deep explanation.

Current lesson context:
{{LESSON_CONTEXT}}
```

### 6.3 API integration rules
- Model ID, SDK class names, streaming interfaces: **verify against https://docs.claude.com/en/api/overview at build time**; pick a current mid-tier model (Sonnet-class) for feedback quality, and make the model ID a config property (`coach.model-id`) so it can be swapped without redeploy.
- `ANTHROPIC_API_KEY` from env only. Never log prompts containing the key; never commit `.env`.
- Timeout: 60 s; retries: 1 on 5xx/429 with backoff.
- Cost guard: cap `max_tokens` (e.g., 2000 for feedback, 1000 per chat turn), truncate conversation history to last ~20 messages plus a summary if longer.

---

## 7. REST API Contract (Phase 1)

```
GET    /api/modules                          → list modules + lesson counts + progress
GET    /api/lessons?module=SYSTEM_DESIGN     → ordered lesson list w/ status
GET    /api/lessons/{slug}                   → lesson detail: concepts, model-answer steps, exercises
POST   /api/exercises/{id}/attempts          → submit answer text → returns attempt id
POST   /api/attempts/{id}/feedback           → triggers AI evaluation → returns structured feedback (sync, ~5-15 s; show spinner)
GET    /api/attempts/{id}                    → attempt + feedback
POST   /api/coach/sessions                   → create session (optional lessonId)
POST   /api/coach/sessions/{id}/messages     → send message; response = SSE stream of tokens
GET    /api/coach/sessions/{id}              → full transcript
PUT    /api/progress/{lessonSlug}            → update status
GET    /api/progress                         → dashboard data
```

Conventions: DTOs (records) separate from entities; Bean Validation on all inputs; RFC-7807 `application/problem+json` errors; global `@ControllerAdvice`.

---

## 8. Phase 2 & 3 Notes (design now, build later)

**Phase 2 — Backend Coding Drills**
- `Exercise.kind = CODE`: problem statement + starter code + hidden test cases.
- Execution options (decide at Phase 2 start): (a) server-side sandboxed JVM runner with strict timeouts/memory caps + no network, (b) self-hosted judge0, or (c) AI-review-only mode (no execution) as the fallback — cheapest and zero sandbox risk.
- AI code review uses a rubric mirroring the interview brief: correctness, edge cases, naming, separation of concerns, defensive programming, testability, complexity analysis.

**Phase 3 — Full Interview + Behavioral**
- Timed mock mode: 40-min coding + 45-min design, one combined `CoachSession` where the AI plays interviewer, with a countdown UI and a post-session scored report.
- Behavioral bank: STAR-method questions; AI checks answers for structure (Situation/Task/Action/Result), specificity, and conciseness (the user's known preference: tight, natural answers over rehearsed scripts).

---

## 9. Frontend Pages (Phase 1)

1. **Dashboard** `/` — module cards, progress ring, "continue where you left off".
2. **Lesson list** `/system-design` — ordered lessons with difficulty badges and status.
3. **Lesson page** `/system-design/{slug}` — three tabs:
   - **Learn**: concept sections (markdown + inline Mermaid diagrams)
   - **Model Answer**: the diagram **stepper** (prev/next through answer steps; diagram re-renders per step; narration beside it; keyboard arrows work)
   - **Practice**: exercise prompt + large textarea + submit → feedback panel showing per-dimension scores as horizontal bars, strengths/gaps, "one thing to fix first" highlighted
4. **Coach** `/coach` — chat UI, streaming responses, lesson-context selector.
5. Global: dark mode default, keyboard-friendly, no layout shift while streaming.

Design quality: distinctive, not template-default — consult the frontend-design skill in Claude Code if available; otherwise: one accent color, strong typographic hierarchy, generous whitespace, monospace accents for technical labels.

---

## 10. Seed Content — Phase 1 Lesson Library (write these as Flyway seed data or a JSON importer)

Order matters; each builds on the last. Lessons 1–3 are the pre-interview priority.

1. **Foundations: How to Answer a System Design Question** (difficulty 1)
   Concepts: the 5-step method (clarify → baseline → identify bottleneck → evolve → operate), 3-tier architecture, why you drive the conversation. Exercise: "Design a URL shortener" (gentle on-ramp).
2. **Real-Time Hotel Availability & Pricing** (difficulty 3) — the flagship lesson, mirroring the podcast walkthrough:
   clarifying questions → 3-tier baseline → Redis caching → cache invalidation via message broker → load balancing + horizontal scaling on Kubernetes → DB bottleneck: sharding by hotel ID (hotspot caveat) vs read replicas/denormalization → eventual consistency tradeoff → SLIs/SLOs (P95 latency, cache hit rate, invalidation lag) → failure modes (Redis down → degraded direct-DB path; lost invalidation event → durable broker + lag monitoring).
   Exercise: full design prompt scored on the §6 rubric.
3. **Search at Scale** (difficulty 3): read-optimized stores, denormalization, indexing, filters (price/rating/distance), pagination. Exercise: "Design hotel search with filters."
4. **Booking Flow & Consistency** (difficulty 4): the write path — double-booking prevention, idempotency keys, transactions vs sagas, optimistic vs pessimistic locking, payment integration outline. Exercise: "Design the reservation flow so a room is never double-booked."
5. **Resilience & Operations** (difficulty 4): CAP in practice, circuit breakers, retries with backoff + jitter, rate limiting, graceful degradation, SLI/SLO/error budgets, observability stack. Exercise: "Your search P95 tripled at 2 am — walk through diagnosis and design fixes."
6. **Capacity Estimation & Communication** (difficulty 2): back-of-envelope math (QPS, storage, bandwidth), how to narrate a design in 45 minutes without lecturing, whiteboard/diagram habits. Exercise: quiz + a timed 10-minute mini-design.

Each lesson needs: 3–5 concept sections, 5–8 model-answer steps with Mermaid diagrams, 1–2 exercises with rubrics.

---

## 11. Testing & Quality Bar

- Unit tests: services, rubric scoring/parsing, prompt builders (JUnit 5 + Mockito).
- Integration: repository + API tests with Testcontainers (real Postgres).
- AI layer: mock the Anthropic client in tests; one opt-in "live" test behind an env flag.
- Contract: JSON schema validation test for coach feedback output.
- Frontend: Vitest for utilities, Playwright smoke test for the lesson stepper and practice submit flow.
- CI note: Azure DevOps with self-hosted Mac agent (existing setup); pipeline = build, test, docker build.

---

## 12. Milestones for Claude Code

**M1 (first session):** repo scaffold (Gradle + Spring Boot + Next.js + Docker Compose + Flyway V1), seed importer, Lessons 1–2 content, lesson list + lesson page with working Mermaid stepper.
**M2:** attempts + AI feedback endpoint end-to-end with structured rubric scoring, feedback UI.
**M3:** streaming coach chat, dashboard/progress, Lessons 3–6 content, polish + tests.
**M4+ (post-interview):** Phase 2 coding drills, then Phase 3 mock interviews + behavioral.

**Definition of done for the pre-interview MVP:** user can open Lesson 2 (Hotel Availability), click through the visual model answer, submit a practice design answer, and receive structured AI feedback with per-dimension scores.
