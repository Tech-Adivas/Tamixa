import { describe, expect, it } from "vitest";
import { subtitleLines } from "./storyText";

describe("subtitleLines", () => {
  it("keeps a short sentence as one line with its own timing", () => {
    expect(subtitleLines([{ start: 1, end: 2, text: "A short line." }], 40)).toEqual([{ start: 1, end: 2, text: "A short line." }]);
  });

  it("splits a long sentence into lines that fit, in order, sharing its time", () => {
    const text = "one two three four five six seven eight nine ten eleven twelve";
    const lines = subtitleLines([{ start: 10, end: 16, text }], 25);
    expect(lines.length).toBeGreaterThan(1);
    expect(lines.every((l) => l.text.length <= 25)).toBe(true);
    expect(lines.map((l) => l.text).join(" ")).toBe(text);
    expect(lines[0].start).toBe(10);
    expect(lines[lines.length - 1].end).toBeCloseTo(16);
    for (let i = 1; i < lines.length; i++) expect(lines[i].start).toBeCloseTo(lines[i - 1].end);
  });
});
