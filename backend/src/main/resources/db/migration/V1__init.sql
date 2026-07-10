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
  rubric_json JSONB NOT NULL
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
