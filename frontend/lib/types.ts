export type LessonStatus = "NOT_STARTED" | "IN_PROGRESS" | "COMPLETED";

export interface ModuleSummary {
  code: string;
  title: string;
  phase: number;
  lessonCount: number;
  completedCount: number;
}

export interface LessonSummary {
  slug: string;
  title: string;
  ordinal: number;
  difficulty: number;
  summary: string;
  status: LessonStatus;
  bestScore: number | null;
}

export interface ConceptSection {
  ordinal: number;
  title: string;
  bodyMd: string;
  diagramMermaid: string | null;
}

export interface ModelAnswerStep {
  ordinal: number;
  title: string;
  narrationMd: string;
  diagramMermaid: string;
}

export interface RubricDimension {
  key: string;
  label: string;
  weight: number;
}

export interface Exercise {
  id: number;
  ordinal: number;
  kind: string;
  promptMd: string;
  rubric: { dimensions: RubricDimension[] };
}

export interface LessonDetail {
  slug: string;
  title: string;
  ordinal: number;
  difficulty: number;
  summary: string;
  moduleCode: string;
  status: LessonStatus;
  concepts: ConceptSection[];
  modelAnswerSteps: ModelAnswerStep[];
  exercises: Exercise[];
}

export interface FeedbackDimension {
  key: string;
  label: string;
  weight: number | null;
  score: number;
  strengths: string | null;
  gaps: string | null;
  nextAction: string | null;
}

export interface Feedback {
  overallScore: number;
  summary: string | null;
  dimensions: FeedbackDimension[];
  strongestMoment: string | null;
  oneThingToFixFirst: string | null;
  parseFailed: boolean;
  modelId: string;
  createdAt: string;
}

export interface Attempt {
  id: number;
  exerciseId: number;
  lessonSlug: string;
  answerText: string;
  createdAt: string;
  feedback: Feedback | null;
}

export interface ProgressEntry {
  lessonSlug: string;
  lessonTitle: string;
  moduleCode: string;
  status: LessonStatus;
  bestScore: number | null;
  updatedAt: string;
}
