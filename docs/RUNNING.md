# Running Interview Coach

Everything you need to start, test, seed, and troubleshoot the app locally.

## Prerequisites

| Tool | Version | Notes |
|---|---|---|
| JDK | 21 | If your system default is older, the Makefile automatically uses `~/.jdks/temurin-21` (installed on this machine). Override with `make JAVA_HOME=/path/to/jdk21 <target>`. |
| Node | 20+ | Node 23 is installed on this machine. |
| Docker | any recent | Used for Postgres, Testcontainers, and the full compose stack. On this machine Docker runs via **Colima** — start it with `colima start` if `docker ps` fails. |
| make | — | Ships with macOS. |

No global Gradle needed — the repo has the Gradle wrapper (`backend/gradlew`).

## Day-to-day commands

```sh
make dev            # THE command: postgres (docker) + backend :8080 + frontend :3000
make test           # backend unit tests + frontend unit tests (fast, no Docker)
make test-integration  # Testcontainers API tests against real Postgres (needs Docker)
make test-e2e       # Playwright smoke tests (needs the stack running: `make dev` first)
make seed           # re-run the lesson seed importer against the running DB, then exit
make reset-db       # DESTROYS the db volume and recreates it (progress is lost)
make build          # production build of both apps (no tests)
make docker-up      # full stack in containers: docker-compose up --build
```

`make dev` runs three things: `docker-compose up -d postgres`, `./gradlew bootRun`
(backend), and `npm run dev` (frontend). Ctrl-C stops backend+frontend; Postgres
keeps running in Docker (`docker-compose stop postgres` to stop it too).

First backend start runs Flyway migrations and the seed importer automatically —
no manual DB setup.

## URLs

| What | URL |
|---|---|
| App | http://localhost:3000 |
| Backend API | http://localhost:8080/api/... |
| Health check | http://localhost:8080/actuator/health |
| Postgres | `localhost:5432`, db `interview_coach`, user/pass `coach`/`coach` |

Quick API smoke checks:

```sh
curl localhost:8080/api/modules
curl "localhost:8080/api/lessons?module=SYSTEM_DESIGN"
curl localhost:8080/api/lessons/hotel-availability-pricing
```

## Environment variables

Copy `.env.example` → `.env` (never committed):

- `ANTHROPIC_API_KEY` — required for AI feedback on practice answers. Without it
  the app runs fine, but "Submit for feedback" returns a clear 503 error banner.
  For `make dev`, export it in your shell (or `set -a; . ./.env; set +a` first).
- `COACH_MODEL_ID` — model for the coach; maps to Spring property `coach.model-id`

Optional: one live AI round-trip test exists behind an env flag:

```sh
ANTHROPIC_LIVE_TEST=true ANTHROPIC_API_KEY=sk-... make test
```

The backend also honours `DB_URL`, `DB_USER`, `DB_PASSWORD`, `SEED_ENABLED`
(see `backend/src/main/resources/application.yml` for defaults).

## Editing lesson content

Lessons live in `backend/src/main/resources/seed/*.json`. Long markdown/Mermaid
fields are written as JSON arrays of lines (joined with newlines on import).
After editing, run `make seed` (or just restart the backend) — the importer
upserts by lesson slug, so progress data survives.

## Troubleshooting

| Symptom | Fix |
|---|---|
| `Dependency requires at least JVM runtime version 17` | Gradle picked up an old JDK. Use `make …` (it forces JDK 21) or export `JAVA_HOME=~/.jdks/temurin-21`. |
| `failed to connect to the docker API … colima …` | Docker daemon not running: `colima start`. |
| Testcontainers: `Could not find a valid Docker environment` | Run via `make test-integration` — it exports `DOCKER_HOST` for Colima. The Docker-29 API-version fix (`api.version=1.44`) is already wired into the Gradle task. |
| Testcontainers: Ryuk `Could not start container` | Same — the Makefile exports `TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock`. |
| Frontend 500s after running `npm run build` | A prod build clobbers the dev server's `.next` dir. Restart `npm run dev`. |
| Port 8080/3000 already in use | `lsof -i :8080` / `lsof -i :3000` and kill the stale process. |
| Lesson content looks stale | `make seed` re-imports; hard-refresh the browser (lesson responses are ETag-cached). |
