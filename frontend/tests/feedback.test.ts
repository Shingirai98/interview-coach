import { describe, expect, it } from "vitest";
import { barWidth, scoreTone, TONE_COLOR } from "@/lib/feedback";

describe("scoreTone", () => {
  it("buckets scores into strong/fair/weak", () => {
    expect(scoreTone(100)).toBe("strong");
    expect(scoreTone(75)).toBe("strong");
    expect(scoreTone(74)).toBe("fair");
    expect(scoreTone(50)).toBe("fair");
    expect(scoreTone(49)).toBe("weak");
    expect(scoreTone(0)).toBe("weak");
  });

  it("every tone has a display color", () => {
    for (const tone of ["strong", "fair", "weak"] as const) {
      expect(TONE_COLOR[tone]).toMatch(/^var\(--color-/);
    }
  });
});

describe("barWidth", () => {
  it("passes through normal scores", () => {
    expect(barWidth(75)).toBe(75);
  });

  it("keeps tiny scores visible and clamps the top", () => {
    expect(barWidth(0)).toBe(3);
    expect(barWidth(1)).toBe(3);
    expect(barWidth(100)).toBe(100);
    expect(barWidth(120)).toBe(100);
  });
});
