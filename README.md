# Interview Coach

A web app that takes you from zero to hero at technical interviews, starting with
system design. Visual, scenario-based lessons (concept sections → Mermaid model-answer
stepper → practice exercises) with an AI coach arriving in M2.

Full product/technical spec: [interview-coach-spec.md](interview-coach-spec.md).

**Docs:** [How to run & troubleshoot](docs/RUNNING.md) ·
[Progress & roadmap](docs/PROGRESS.md) ·
[Code guide (how it works, where things live)](docs/CODE_GUIDE.md)

## Stack

- **Backend** — Java 21, Spring Boot 3.3, Spring Data JPA, Flyway, PostgreSQL 16 (Gradle Kotlin DSL)
- **Frontend** — Next.js (App Router), TypeScript, Tailwind CSS v4 (`@theme` in CSS), Mermaid.js, react-zoom-pan-pinch
- **Tests** — JUnit 5 + Mockito, Testcontainers, Vitest, Playwright

## Prerequisites

- JDK 21 (`make` falls back to `~/.jdks/temurin-21` if the system default is older)
- Node 20+
- Docker (for Postgres, Testcontainers, and the full compose stack)

## Run it

```sh
make dev          # postgres (docker) + backend :8080 + frontend :3000
```

Then open http://localhost:3000. Lessons seed automatically on backend startup
(idempotent). Alternatively, run everything in containers:

```sh
docker-compose up --build
```

## Other targets

```sh
make test              # backend unit tests + frontend unit tests
make test-integration  # Testcontainers API tests (needs Docker)
make test-e2e          # Playwright smoke tests (needs `make dev` running)
make seed              # re-run the seed importer, then exit
make reset-db          # drop + recreate the database volume
```

## Configuration

Copy `.env.example` to `.env`. `ANTHROPIC_API_KEY` and `COACH_MODEL_ID`
(config property `coach.model-id`) are wired through now but only used from
M2 (AI coach endpoints) onward.

## Milestones

- **M1 (this)** — scaffold, Flyway V1 schema, seed importer + Lessons 1–2, dashboard,
  lesson list, lesson page with the Mermaid model-answer stepper
- **M2** — attempts + structured AI feedback (Anthropic API), feedback UI
- **M3** — streaming coach chat, Lessons 3–6, polish
- **M4+** — coding drills, mock interviews, behavioral
