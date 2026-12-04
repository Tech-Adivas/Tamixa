/** Port of mobile `commonTest/.../AbacusEngineTest.kt`. */
import { describe, expect, it } from "vitest";
import { AbacusMethod, Sorobans } from "./engine";
import { ABACUS_OPS, AbacusLevels, AbacusMath, AbacusQuestionGenerator, questionText, type AbacusOp } from "./questions";
import { KotlinRandom } from "./random";

const empty = Sorobans.empty();
const S = Sorobans;

describe("Soroban", () => {
  it("bead values", () => {
    expect(S.value(empty)).toBe(0);
    expect(S.value(S.tapEarth(empty, 0, 0))).toBe(1);
    expect(S.value(S.tapEarth(empty, 0, 1))).toBe(2);
    expect(S.value(S.tapEarth(empty, 0, 3))).toBe(4);
    expect(S.value(S.tapHeaven(empty, 0))).toBe(5);
    expect(S.value(S.tapEarth(S.tapHeaven(empty, 0), 0, 2))).toBe(8);
    expect(S.value(S.tapEarth(S.tapHeaven(empty, 0), 0, 3))).toBe(9);
  });

  it("place values", () => {
    const s25 = S.tapHeaven(S.tapEarth(empty, 1, 1), 0);
    expect(S.value(s25)).toBe(25);
    expect(S.digit(s25, 1)).toBe(2);
    expect(S.digit(s25, 0)).toBe(5);
    const s138 = S.tapEarth(S.tapHeaven(S.tapEarth(S.tapEarth(empty, 2, 0), 1, 2), 0), 0, 2);
    expect(S.value(s138)).toBe(138);
    expect(S.value(S.of(99_999))).toBe(99_999);
    for (const n of [0, 7, 40, 506, 1234, 98765]) expect(S.value(S.of(n))).toBe(n);
  });

  it("tap toggles", () => {
    const one = S.tapEarth(empty, 0, 0);
    expect(S.value(S.tapEarth(one, 0, 0))).toBe(0);
    const four = S.tapEarth(empty, 0, 3);
    expect(S.value(S.tapEarth(four, 0, 1))).toBe(1);
    expect(S.value(S.tapHeaven(S.tapHeaven(empty, 0), 0))).toBe(0);
  });

  it("drag moves", () => {
    const up = S.dragEarth(empty, 0, 2, true);
    expect(S.value(up)).toBe(3);
    expect(S.value(S.dragEarth(up, 0, 1, true))).toBe(3);
    expect(S.value(S.dragEarth(up, 0, 1, false))).toBe(1);
    expect(S.value(S.dragHeaven(empty, 0, true))).toBe(5);
    expect(S.value(S.dragHeaven(S.dragHeaven(empty, 0, true), 0, false))).toBe(0);
  });

  it("invalid moves change nothing", () => {
    const s = S.of(42);
    expect(S.equals(s, S.tapEarth(s, 5, 0))).toBe(true);
    expect(S.equals(s, S.tapEarth(s, -1, 0))).toBe(true);
    expect(S.equals(s, S.tapEarth(s, 0, 4))).toBe(true);
    expect(S.equals(s, S.tapHeaven(s, 9))).toBe(true);
    expect(S.equals(s, S.withEarth(s, 0, 5))).toBe(true);
    expect(S.equals(s, S.withDigit(s, 0, 10))).toBe(true);
    expect(S.value(S.cleared(s))).toBe(0);
    expect(S.rods(S.cleared(s))).toBe(5);
  });
});

describe("AbacusMath", () => {
  it("arithmetic", () => {
    expect(AbacusMath.answer("add", 3, 4)).toBe(7);
    expect(AbacusMath.answer("add", 28, 17)).toBe(45);
    expect(AbacusMath.answer("sub", 52, 28)).toBe(24);
    expect(AbacusMath.answer("sub", 3, 8)).toBeNull();
    expect(AbacusMath.answer("mul", 12, 13)).toBe(156);
    expect(AbacusMath.answer("div", 144, 12)).toBe(12);
    expect(AbacusMath.answer("div", 5, 0)).toBeNull();
    expect(AbacusMath.answer("div", 10, 3)).toBeNull();
    expect(AbacusMath.divide(10, 3)).toEqual([3, 1]);
    expect(AbacusMath.divide(10, 0)).toBeNull();
    expect(AbacusMath.fits("mul", 316, 316)).toBe(true);
    expect(AbacusMath.fits("mul", 400, 400)).toBe(false);
    expect(AbacusMath.carries(23, 14)).toBe(0);
    expect(AbacusMath.carries(28, 17)).toBe(1);
    expect(AbacusMath.borrows(58, 23)).toBe(0);
    expect(AbacusMath.borrows(52, 28)).toBe(1);
    expect(AbacusMath.borrows(846, 379)).toBe(2);
  });
});

describe("AbacusMethod", () => {
  /** Every worked method ends with the right answer, and every step is one real bead move on one rod. */
  it("methods are real bead moves", () => {
    const check = (op: AbacusOp, a: number, b: number) => {
      const steps = AbacusMethod.steps(op, a, b);
      const expected = AbacusMath.answer(op, a, b);
      const last = steps[steps.length - 1];
      if (S.value(last.soroban) !== expected) throw new Error(`${a} ${op} ${b}: got ${S.value(last.soroban)}`);
      for (let k = 1; k < steps.length; k++) {
        const prev = steps[k - 1];
        const step = steps[k];
        if (step.rod < 0) continue;
        const changed = [0, 1, 2, 3, 4].filter((r) => S.digit(prev.soroban, r) !== S.digit(step.soroban, r));
        if (changed.length !== 1 || changed[0] !== step.rod) throw new Error(`a bead move changes only its own rod: ${step.caption}`);
        const heavenMoved = prev.soroban.heaven[step.rod] !== step.soroban.heaven[step.rod];
        const earthMoved = prev.soroban.earth[step.rod] !== step.soroban.earth[step.rod];
        if (heavenMoved === earthMoved) throw new Error(`one kind of bead per step: ${step.caption}`);
      }
    };
    for (let a = 0; a <= 120; a++) {
      for (let b = 0; b <= 120; b++) {
        check("add", a, b);
        if (a >= b) check("sub", a, b);
      }
    }
    for (const a of [999, 846, 500, 1000, 9999]) {
      for (const b of [1, 99, 379, 999]) {
        check("add", a, b);
        if (a >= b) check("sub", a, b);
      }
    }
    for (let a = 1; a <= 60; a++) for (let b = 1; b <= 30; b++) check("mul", a, b);
    for (let b = 1; b <= 25; b++) for (let q = 1; q <= 39; q++) check("div", b * q, b);
    const division = AbacusMethod.division(144, 12);
    expect(division[division.length - 1].tally).toBe(12);
  });

  it("tutorial examples carry and borrow", () => {
    expect(AbacusMethod.addition(8, 4).some((s) => s.caption.includes("10's friend"))).toBe(true);
    expect(AbacusMethod.addition(3, 2).some((s) => s.caption.includes("5's friend"))).toBe(true);
    expect(AbacusMethod.subtraction(52, 28).some((s) => s.caption.includes("borrow"))).toBe(true);
    const sub = AbacusMethod.subtraction(12, 5);
    expect(S.value(sub[sub.length - 1].soroban)).toBe(7);
    const mul = AbacusMethod.multiplication(12, 13);
    expect(S.value(mul[mul.length - 1].soroban)).toBe(156);
  });
});

describe("AbacusQuestionGenerator", () => {
  it("stays inside every level", () => {
    const random = KotlinRandom.ofInt(7);
    for (let level = 1; level <= AbacusLevels.COUNT; level++) {
      const spec = AbacusLevels.level(level);
      for (let k = 0; k < 40; k++) {
        const questions = AbacusQuestionGenerator.levelQuestions(level, random);
        expect(questions).toHaveLength(10);
        expect(new Set(questions.map((q) => `${q.a}|${q.b}`)).size).toBe(10);
        for (const q of questions) {
          expect(q.op).toBe(spec.op);
          expect(q.answer).toBe(AbacusMath.answer(q.op, q.a, q.b));
          expect(AbacusQuestionGenerator.accepts(q.op, spec.stage, q.a, q.b)).toBe(true);
          expect(q.answer >= 0 && q.answer <= 99_999).toBe(true);
          if (q.op === "div") {
            expect(q.b).toBeGreaterThan(0);
            expect(q.a % q.b).toBe(0);
          }
          if (q.op === "sub") expect(q.answer).toBeGreaterThanOrEqual(1);
        }
      }
    }
  });

  it("levels order and times", () => {
    expect(AbacusLevels.all).toHaveLength(20);
    for (let l = 1; l <= 5; l++) expect(AbacusLevels.opOf(l)).toBe("add");
    for (let l = 6; l <= 10; l++) expect(AbacusLevels.opOf(l)).toBe("sub");
    for (let l = 11; l <= 15; l++) expect(AbacusLevels.opOf(l)).toBe("mul");
    for (let l = 16; l <= 20; l++) expect(AbacusLevels.opOf(l)).toBe("div");
    expect(AbacusLevels.all.map((l) => l.timeLimitSeconds)).toEqual([180, 170, 160, 150, 140, 135, 125, 115, 105, 95, 100, 95, 90, 85, 80, 90, 85, 80, 75, 70]);
    for (const op of ABACUS_OPS) {
      const times = AbacusLevels.levelsOf(op).map((l) => AbacusLevels.level(l).timeLimitSeconds);
      expect([...times].sort((a, b) => b - a)).toEqual(times);
    }
  });

  /** Each level is harder than the one before: more digits; then more carrying / borrowing; then bigger answers. */
  it("difficulty grows", () => {
    const random = KotlinRandom.ofInt(3);
    const digits = (n: number) => String(n).length;
    const avg = (xs: number[]) => xs.reduce((s, x) => s + x, 0) / xs.length;
    for (const op of ABACUS_OPS) {
      const profiles = [1, 2, 3, 4, 5].map((stage) => {
        const qs = Array.from({ length: 400 }, () => AbacusQuestionGenerator.draw(op, stage, random));
        return [
          avg(qs.map(([a, b]) => digits(a) + digits(b))),
          avg(qs.map(([a, b]) => (op === "add" ? AbacusMath.carries(a, b) : op === "sub" ? AbacusMath.borrows(a, b) : 0))),
          avg(qs.map(([a, b]) => AbacusMath.answer(op, a, b) ?? 0)),
        ];
      });
      for (let s = 0; s < 4; s++) {
        const easier = profiles[s];
        const harder = profiles[s + 1];
        const k = easier.findIndex((e, i) => Math.abs(e - harder[i]) > 1e-9);
        expect(k >= 0 && harder[k] > easier[k], `${op} stage ${s + 1} → ${s + 2}`).toBe(true);
      }
    }
  });

  it("fresh attempts are random", () => {
    const a = AbacusQuestionGenerator.levelQuestions(4, KotlinRandom.ofInt(1)).map(questionText);
    const b = AbacusQuestionGenerator.levelQuestions(4, KotlinRandom.ofInt(2)).map(questionText);
    expect(a).not.toEqual(b);
  });

  it("daily is stable for the day and changes next day", () => {
    const today = AbacusQuestionGenerator.dailyQuestions("2026-11-06", "player1", 2);
    expect(AbacusQuestionGenerator.dailyQuestions("2026-11-06", "player1", 2)).toEqual(today);
    expect(AbacusQuestionGenerator.dailyQuestions("2026-11-07", "player1", 2)).not.toEqual(today);
    expect(AbacusQuestionGenerator.dailyQuestions("2026-11-06", "player2", 2)).not.toEqual(today);
    expect(today).toHaveLength(10);
    expect(new Set(today.map((q) => q.op))).toEqual(new Set(ABACUS_OPS));
    const counts = ABACUS_OPS.map((op) => today.filter((q) => q.op === op).length);
    expect(counts.every((c) => c >= 2 && c <= 3)).toBe(true);
    expect(new Set(today.map((q) => `${q.op}|${q.a}|${q.b}`)).size).toBe(10);
  });

  it("seedOf matches Kotlin's Int string hash", () => {
    // 17 * 31 + 'a'(97) = 624; Kotlin Int overflow wraps like Math.imul.
    expect(AbacusQuestionGenerator.seedOf("a")).toBe(624);
    expect(AbacusQuestionGenerator.seedOf("")).toBe(17);
    expect(Number.isInteger(AbacusQuestionGenerator.seedOf("2026-11-06|abcdefghijkl"))).toBe(true);
    expect(Math.abs(AbacusQuestionGenerator.seedOf("2026-11-06|abcdefghijkl"))).toBeLessThanOrEqual(2 ** 31);
  });
});
