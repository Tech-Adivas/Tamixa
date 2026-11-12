import { describe, expect, it } from "vitest";
import { KotlinRandom, mod, shuffled } from "./random";

describe("KotlinRandom", () => {
  it("is deterministic for a seed and differs between seeds", () => {
    const a = KotlinRandom.ofInt(42);
    const b = KotlinRandom.ofInt(42);
    const c = KotlinRandom.ofInt(43);
    const xs = Array.from({ length: 20 }, () => a.nextInt());
    expect(Array.from({ length: 20 }, () => b.nextInt())).toEqual(xs);
    expect(Array.from({ length: 20 }, () => c.nextInt())).not.toEqual(xs);
    expect(xs.every((x) => Number.isInteger(x) && x >= -(2 ** 31) && x < 2 ** 31)).toBe(true);
  });

  it("Long seeds use both 32-bit halves", () => {
    const small = KotlinRandom.ofLong(5n).nextInt();
    expect(KotlinRandom.ofLong(5n).nextInt()).toBe(small);
    expect(KotlinRandom.ofLong(5n + (1n << 32n)).nextInt()).not.toBe(small);
    // A Long seed that fits in an Int (and is non-negative) seeds like Random(Int).
    expect(KotlinRandom.ofLong(7n).nextInt()).toBe(KotlinRandom.ofInt(7).nextInt());
  });

  it("nextIntRange stays in range and covers it", () => {
    const r = KotlinRandom.ofInt(1);
    const seen = new Set<number>();
    for (let i = 0; i < 2000; i++) {
      const v = r.nextIntRange(3, 10);
      expect(v >= 3 && v < 10).toBe(true);
      seen.add(v);
    }
    expect(seen.size).toBe(7);
    for (let i = 0; i < 200; i++) {
      const v = r.nextIntUntil(4); // power of two: uses nextBits
      expect(v >= 0 && v < 4).toBe(true);
    }
    expect(() => r.nextIntRange(5, 5)).toThrow();
  });

  it("shuffled keeps the elements", () => {
    const list = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10];
    const out = shuffled(list, KotlinRandom.ofInt(9));
    expect([...out].sort((a, b) => a - b)).toEqual(list);
    expect(list).toEqual([1, 2, 3, 4, 5, 6, 7, 8, 9, 10]);
  });

  it("mod is non-negative like Kotlin Int.mod", () => {
    expect(mod(-1, 4)).toBe(3);
    expect(mod(9, 4)).toBe(1);
  });
});
