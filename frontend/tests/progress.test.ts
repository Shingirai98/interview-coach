import { describe, expect, it } from "vitest";
import { completionPercent, continueTarget, difficultyLabel } from "@/lib/progress";
import type { LessonStatus } from "@/lib/types";

function lesson(ordinal: number, status: LessonStatus) {
  return { ordinal, status };
}

describe("completionPercent", () => {
  it("is 0 for an empty course", () => {
    expect(completionPercent([])).toBe(0);
  });

  it("rounds to whole percent", () => {
    expect(
      completionPercent([
        lesson(1, "COMPLETED"),
        lesson(2, "IN_PROGRESS"),
        lesson(3, "NOT_STARTED"),
      ]),
    ).toBe(33);
  });

  it("is 100 when everything is complete", () => {
    expect(completionPercent([lesson(1, "COMPLETED"), lesson(2, "COMPLETED")])).toBe(100);
  });
});

describe("continueTarget", () => {
  it("prefers an in-progress lesson over an unstarted earlier one", () => {
    const target = continueTarget([
      lesson(1, "NOT_STARTED"),
      lesson(2, "IN_PROGRESS"),
    ]);
    expect(target?.ordinal).toBe(2);
  });

  it("falls back to the first not-completed lesson in course order", () => {
    const target = continueTarget([
      lesson(3, "NOT_STARTED"),
      lesson(1, "COMPLETED"),
      lesson(2, "NOT_STARTED"),
    ]);
    expect(target?.ordinal).toBe(2);
  });

  it("returns null when the course is finished", () => {
    expect(continueTarget([lesson(1, "COMPLETED")])).toBeNull();
  });
});

describe("difficultyLabel", () => {
  it("maps 1..5 and clamps out-of-range values", () => {
    expect(difficultyLabel(1)).toBe("Intro");
    expect(difficultyLabel(3)).toBe("Core");
    expect(difficultyLabel(5)).toBe("Expert");
    expect(difficultyLabel(9)).toBe("Expert");
    expect(difficultyLabel(0)).toBe("Intro");
  });
});
