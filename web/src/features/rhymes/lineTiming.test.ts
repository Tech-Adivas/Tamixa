import { describe, expect, it } from "vitest";
import { clock, lineIndexAt, lineStarts } from "./lineTiming";

describe("RhymeLineTiming", () => {
  it("moves through lines in order", () => {
    const lines = [
      { text: "Jack and Jill went up the hill", verse: 0 },
      { text: "To fetch a pail of water.", verse: 0 },
      { text: "Up Jack got, and home did trot,", verse: 1 },
    ];
    const duration = 9_000;
    const starts = lineStarts(lines, duration);
    expect(starts).toHaveLength(3);
    expect(starts[0] < starts[1] && starts[1] < starts[2]).toBe(true);
    expect(lineIndexAt(lines, 0, duration)).toBe(-1);
    expect(lineIndexAt(lines, starts[0] + 1, duration)).toBe(0);
    expect(lineIndexAt(lines, starts[1] + 1, duration)).toBe(1);
    expect(lineIndexAt(lines, duration, duration)).toBe(2);
    expect(lineIndexAt([], 100, duration)).toBe(-1);
  });

  it("formats clocks", () => {
    expect(clock(0)).toBe("0:00");
    expect(clock(65_400)).toBe("1:05");
    expect(clock(-5)).toBe("0:00");
  });
});
