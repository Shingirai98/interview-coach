import { defineConfig } from "@playwright/test";

/**
 * Smoke tests run against a live stack (postgres + backend + frontend).
 * Start it with `make dev` (or `docker-compose up`), then `npm run test:e2e`.
 */
export default defineConfig({
  testDir: "./e2e",
  timeout: 60_000,
  retries: 0,
  use: {
    baseURL: process.env.E2E_BASE_URL ?? "http://localhost:3000",
  },
});
