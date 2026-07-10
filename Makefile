# Interview Coach — dev workflow
#
#   make dev          postgres (docker) + backend (bootRun) + frontend (next dev)
#   make test         backend unit tests + frontend unit tests
#   make seed         re-run the seed importer against the running database
#   make reset-db     drop the database volume and recreate it
#
# Requires JDK 21. If the system default is older, point JAVA_HOME at one
# (make dev falls back to ~/.jdks/temurin-21 automatically).

# Force a JDK 21 regardless of the shell's JAVA_HOME (override with
# `make JAVA_HOME=/path/to/jdk21` if needed). ~/.jdks/temurin-21 is checked
# first because older java_home builds return non-matching JDKs with exit 0.
JAVA_HOME := $(shell if [ -x "$(HOME)/.jdks/temurin-21/bin/java" ]; then echo "$(HOME)/.jdks/temurin-21"; else /usr/libexec/java_home -v 21 2>/dev/null; fi)
export JAVA_HOME

# Testcontainers needs DOCKER_HOST when Docker runs via Colima.
ifneq ($(wildcard $(HOME)/.colima/default/docker.sock),)
export DOCKER_HOST ?= unix://$(HOME)/.colima/default/docker.sock
export TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE ?= /var/run/docker.sock
endif

COMPOSE ?= docker-compose

.PHONY: dev dev-backend dev-frontend db-up test test-integration test-e2e seed reset-db build docker-up

db-up:
	$(COMPOSE) up -d postgres
	@until $(COMPOSE) exec -T postgres pg_isready -U coach -d interview_coach >/dev/null 2>&1; do \
		echo "waiting for postgres…"; sleep 1; \
	done

dev: db-up
	$(MAKE) -j2 dev-backend dev-frontend

dev-backend:
	cd backend && ./gradlew bootRun

dev-frontend:
	cd frontend && npm run dev

test:
	cd backend && ./gradlew test
	cd frontend && npm test

test-integration:
	cd backend && ./gradlew integrationTest

test-e2e:
	cd frontend && npx playwright test

# Boots the app without the web server: Flyway migrates, the seed importer
# upserts lessons, then the JVM exits.
seed: db-up
	cd backend && SPRING_MAIN_WEB_APPLICATION_TYPE=none ./gradlew bootRun

reset-db:
	$(COMPOSE) rm -sfv postgres
	docker volume rm -f interview-coach_pgdata
	$(MAKE) db-up

build:
	cd backend && ./gradlew build -x test
	cd frontend && npm run build

docker-up:
	$(COMPOSE) up --build
