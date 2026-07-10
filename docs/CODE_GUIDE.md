# Code Guide

How the codebase works, where things live, and where to look when you need to
change something. Companion docs: [RUNNING.md](RUNNING.md) (how to run),
[PROGRESS.md](PROGRESS.md) (status), [../interview-coach-spec.md](../interview-coach-spec.md)
(the product/technical spec — section numbers below refer to it).

## The 60-second mental model

```
 browser ──▶ Next.js frontend (:3000) ──▶ Spring Boot backend (:8080) ──▶ Postgres
             server components fetch          REST /api/*                  Flyway-managed
             directly; client code hits       DTO records ⇄ JPA entities   schema (§5)
             /api/* via Next rewrites         seeded from JSON on startup
```

- **Content is data, not code.** Lessons (markdown + Mermaid + rubrics) live in
  JSON seed files, go through Flyway-created tables, and come out as DTOs. The
  frontend renders whatever the API returns — adding Lesson 3 requires zero
  frontend changes.
- **Domain model (§4):** `Module → Lesson → {ConceptSection[], ModelAnswerStep[], Exercise[]}`,
  plus `ProgressSnapshot` per user+lesson. Model-answer steps map 1:1 to diagram
  states — that invariant is what makes the stepper work.
- **Single user (v1):** every request acts as the first `app_user` row
  (`CurrentUserService`). No auth anywhere yet.

## Backend (`backend/`)

Package root: `com.interviewcoach`. Standard layering — controller → service → repository → entity.

| Package | What's there | Look here when… |
|---|---|---|
| `web/` | `ModuleController`, `LessonController`, `ProgressController`, `AttemptController`, `GlobalExceptionHandler`, `NotFoundException` | adding/changing endpoints; error shapes (RFC-7807 comes from `ResponseEntityExceptionHandler` + `spring.mvc.problemdetails.enabled=true`; coach errors map to 503/502) |
| `service/` | `LessonService`, `ModuleService`, `ProgressService`, `AttemptService`, `FeedbackService`, `FeedbackMapper`, `CurrentUserService` | business logic, entity→DTO mapping, the single-user rule; `FeedbackService` owns the call→parse→retry→fallback loop and best-score updates |
| `coach/` | `CoachModelClient` (interface), `AnthropicCoachModelClient` (SDK impl), `PromptBuilder`, `FeedbackParser`, coach exceptions | anything AI: prompts, model config, output validation. Tests mock `CoachModelClient`, never the SDK |
| `repo/` | Spring Data JPA repositories | queries — all derived methods, no JPQL yet |
| `domain/` | JPA entities; `ModuleEntity` (table `module`), `ProgressSnapshot` has a composite `@IdClass` key | schema mapping; `Exercise.rubricJson` is a JSONB column mapped as String via `@JdbcTypeCode(SqlTypes.JSON)` |
| `dto/` | Java records only — never entities over the wire | changing API response shapes (`ExerciseDto.rubric` is a parsed `JsonNode`, not a string) |
| `seed/` | `SeedImporter` (ApplicationRunner), `LessonSeedFile` (file shape), `SeedText` (string-or-array-of-lines), `RubricValidator` | seed format changes, import behavior |
| `config/` | `CoachProperties` (M2 AI config), `WebConfig` (ETag filter) | wiring for M2; caching behavior |

**Key resources** (`backend/src/main/resources/`):
- `application.yml` — all config; env-var overridable (`DB_URL`, `ANTHROPIC_API_KEY`, `COACH_MODEL_ID`, `SEED_ENABLED`)
- `db/migration/V1__init.sql` — the §5 schema verbatim. Schema changes = new `V2__*.sql`, never edit V1 (`ddl-auto: validate` enforces entity/schema agreement)
- `seed/lesson-*.json` — lesson content. Format documented in `LessonSeedFile` javadoc: long text fields may be a string **or** an array of lines

**Seeding semantics** (important before touching it):
- Runs on every startup when `app.seed.enabled=true`; also via `make seed` (boots with `web-application-type=none`, seeds, exits)
- Lessons upsert **by slug** → progress FKs survive; concepts/steps are delete-and-recreate; exercises upsert **by (lesson, ordinal)** so future attempt rows (M2) survive
- `SeedImporter.run()` carries `@Transactional` deliberately — `run() → importAll()` is a self-invocation, so the proxy must open the tx at `run()` (bug found the hard way; see git history)
- Rubrics are validated at import: §6 shape, weights sum to 100

**Gotchas encoded in `build.gradle.kts`:**
- `test` excludes `**/*IntegrationTest*`; `integrationTest` task includes only those
- Docker 29 compatibility for Testcontainers: pinned `testcontainers.version=1.21.3`, forced docker-java 3.5.1, and `systemProperty("api.version", "1.44")` on the `integrationTest` task. Colima env (`DOCKER_HOST`, socket override) comes from the Makefile.

## Frontend (`frontend/`)

App Router. Server components fetch; a handful of client components own interactivity.

| Path | What it is | Look here when… |
|---|---|---|
| `app/layout.tsx` | shell: header/nav, fonts (Inter + JetBrains Mono via `next/font`) | global chrome |
| `app/page.tsx` | dashboard (server component) | dashboard sections |
| `app/system-design/page.tsx` | lesson list (server) | list rendering |
| `app/system-design/[slug]/page.tsx` | lesson page (server) → hands off to `LessonTabs` | lesson-level layout, 404 handling |
| `app/globals.css` | **all Tailwind v4 design tokens** in `@theme` (colors, fonts) + `.prose-coach` markdown styles | any visual/theming change — there is *no* tailwind.config.js by design (§3) |
| `components/LessonTabs.tsx` | client; Learn / Model Answer / Practice tab state | tab behavior, practice section (M2 submit goes here) |
| `components/ModelAnswerStepper.tsx` | client; **the core §4 experience** — step state, keyboard arrows, dots, pan/zoom viewport | stepper UX |
| `components/MermaidDiagram.tsx` | client; lazy-loads mermaid once, `render()` per diagram, error fallback. `natural` prop = render at intrinsic size (used in the stepper viewport); default = fit width (Learn tab) | diagram rendering/theming (mermaid theme vars are initialized here) |
| `components/ProgressActions.tsx` | client; auto-marks IN_PROGRESS on open, complete toggle (PUT via `/api` rewrite) | progress UX |
| `components/PracticeExercise.tsx` | client; the M2 submit flow: textarea → attempt → feedback with spinner phases and error banner | practice UX |
| `components/FeedbackPanel.tsx` | presentational; overall score, per-dimension bars, "fix this first" | feedback rendering |
| `lib/coach.ts` | client-side POSTs for attempts/feedback; surfaces problem+json `detail` as `Error` | M2/M3 client calls |
| `lib/feedback.ts` | pure score-tone/bar helpers — unit-tested | feedback display logic |
| `components/` (rest) | `Markdown` (react-markdown+gfm), `Badges`, `ProgressRing` | small presentational bits |
| `lib/api.ts` | typed fetchers, server-side, `BACKEND_URL` env (`cache: "no-store"`) | data fetching; M2 endpoints get added here |
| `lib/types.ts` | TS mirrors of the backend DTOs — **keep in sync with `dto/` records** | any API shape change |
| `lib/progress.ts` | pure helpers (completion %, continue target) — unit-tested | dashboard logic |

**Networking rule:** server components call the backend directly (`BACKEND_URL`,
default `http://localhost:8080`); browser code always calls relative `/api/*`,
which `next.config.ts` rewrites to the backend — that's why there is no CORS
config anywhere.

## Tests — where and what

| Suite | Location | Runs with | Covers |
|---|---|---|---|
| Backend unit | `backend/src/test/java/**` (except `*IntegrationTest*`) | `make test` | seed parsing, rubric validation, LessonService, AttemptService, FeedbackService (mocked model client), prompt builder, feedback parser |
| Backend integration | `ApiIntegrationTest`, `AttemptFlowIntegrationTest` | `make test-integration` | real-Postgres API behavior incl. the full attempt→feedback flow with a mocked model client |
| Live AI smoke | `CoachLiveTest` | `ANTHROPIC_LIVE_TEST=true ANTHROPIC_API_KEY=… ./gradlew test` | one real API round-trip that must parse (opt-in, skipped otherwise) |
| Frontend unit | `frontend/tests/` | `make test` | `lib/progress.ts`, `lib/feedback.ts` |
| E2E smoke | `frontend/e2e/stepper.spec.ts` | `make test-e2e` (stack must be up) | M1 definition of done (stepper click-through) + M2 practice submit flow (works with or without an API key) |

## Where to find information

| I need… | Go to |
|---|---|
| Product requirements, API contract, rubric shape, prompts | `interview-coach-spec.md` (§6 rubric/feedback JSON, §7 API, §10 lesson briefs) |
| How to run / troubleshoot | `docs/RUNNING.md` |
| What's done / next | `docs/PROGRESS.md` |
| DB schema truth | `backend/src/main/resources/db/migration/V1__init.sql` |
| API response shapes | `backend/src/main/java/com/interviewcoach/dto/` (mirrored in `frontend/lib/types.ts`) |
| Lesson content | `backend/src/main/resources/seed/` |
| Design tokens / theming | `frontend/app/globals.css` (`@theme` block) |
| AI coach config | `CoachProperties` + `coach.*` in `application.yml`; SDK usage lives in `coach/AnthropicCoachModelClient` (anthropic-java 2.47.1, verified 2026-07-10 against platform.claude.com — re-verify before M3's streaming chat) |
| Feedback JSON contract | spec §6.1; enforced by `coach/FeedbackParser`, stored in `coach_feedback.feedback_json` |
| Env vars | `.env.example` + `application.yml` defaults |

## Conventions to keep

- DTOs are records; entities never leave the service layer
- Errors: throw `NotFoundException` (or add a sibling + handler) — everything surfaces as RFC-7807 problem+json
- New endpoints under `/api/**`; add them to the ETag filter in `WebConfig` only if they serve cacheable content
- Schema changes: additive Flyway migrations (`V2__…`), keep entities in sync (startup validates)
- Lesson content: edit seed JSON, never the DB directly; run `make seed`
- Frontend types in `lib/types.ts` must track backend DTOs — there is no codegen (candidate improvement)
