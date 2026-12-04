import { describe, expect, it } from "vitest";
import { formatClock, formatDuration, parseSetup, setupRoute, type AbacusSetup } from "./format";
import { boardGeometry } from "./components/geometry";

describe("formatClock", () => {
  it("rounds up to the next second and pads", () => {
    expect(formatClock(0)).toBe("00:00");
    expect(formatClock(1)).toBe("00:01");
    expect(formatClock(1000)).toBe("00:01");
    expect(formatClock(60_000)).toBe("01:00");
    expect(formatClock(179_001)).toBe("03:00");
    expect(formatClock(-50_000)).toBe("00:00");
    expect(formatClock(11 * 60_000 + 5_000)).toBe("11:05");
  });
});

describe("formatDuration", () => {
  it("uses the biggest two units", () => {
    expect(formatDuration(999)).toBe("0s");
    expect(formatDuration(42_000)).toBe("42s");
    expect(formatDuration(125_000)).toBe("2m 5s");
    expect(formatDuration(3_725_000)).toBe("1h 2m");
  });
});

describe("AbacusSetup", () => {
  it("parses every play route", () => {
    expect(parseSetup("level", "7")).toEqual({ kind: "level", level: 7 });
    expect(parseSetup("level", "99")).toEqual({ kind: "level", level: 20 });
    expect(parseSetup("level", "0")).toEqual({ kind: "level", level: 1 });
    expect(parseSetup("level", "abc")).toEqual({ kind: "level", level: 1 });
    expect(parseSetup("time-attack", "0")).toEqual({ kind: "time-attack" });
    expect(parseSetup("accuracy", "hard-1")).toEqual({ kind: "accuracy", difficulty: "hard", timed: true });
    expect(parseSetup("accuracy", "medium-0")).toEqual({ kind: "accuracy", difficulty: "medium", timed: false });
    expect(parseSetup("accuracy", "0")).toEqual({ kind: "accuracy", difficulty: "easy", timed: false });
    expect(parseSetup("endless", "0")).toEqual({ kind: "endless" });
    expect(parseSetup("daily", "practice")).toEqual({ kind: "daily", practice: true });
    expect(parseSetup("daily", "official")).toEqual({ kind: "daily", practice: false });
    expect(parseSetup("nonsense", "x")).toEqual({ kind: "time-attack" });
  });

  it("round-trips through the route", () => {
    const setups: AbacusSetup[] = [
      { kind: "level", level: 12 },
      { kind: "time-attack" },
      { kind: "accuracy", difficulty: "medium", timed: true },
      { kind: "endless" },
      { kind: "daily", practice: true },
      { kind: "daily", practice: false },
    ];
    for (const s of setups) {
      const [mode, arg] = setupRoute(s);
      expect(parseSetup(mode, arg)).toEqual(s);
    }
  });
});

describe("boardGeometry", () => {
  const g = boardGeometry(328, 236, 5);

  it("puts the ones rod on the right", () => {
    expect(g.centerX(0)).toBeGreaterThan(g.centerX(4));
    expect(g.rodAt(g.centerX(0))).toBe(0);
    expect(g.rodAt(g.centerX(3))).toBe(3);
    expect(g.rodAt(2)).toBeNull();
    expect(g.rodAt(327)).toBeNull();
  });

  it("keeps beads inside the frame and touching the beam when active", () => {
    const half = (g.bead * 0.92) / 2;
    expect(g.heavenY(0) - half).toBeGreaterThanOrEqual(g.top);
    expect(g.heavenY(1) + half).toBeLessThanOrEqual(g.beamTop + 0.001);
    expect(g.earthY(0, 1) - half).toBeGreaterThanOrEqual(g.beamBottom - 0.001);
    expect(g.earthY(3, 0) + half).toBeLessThanOrEqual(g.top + g.innerH + 0.001);
    expect(g.beadW).toBeLessThanOrEqual(g.colW);
  });

  it("finds the earth bead nearest to a touch", () => {
    expect(g.earthBeadAt(g.earthY(2, 0), 0)).toBe(2);
    expect(g.earthBeadAt(g.earthY(1, 1), 3)).toBe(1);
    expect(g.earthBeadAt(g.earthY(3, 0), 3)).toBe(3);
  });
});
