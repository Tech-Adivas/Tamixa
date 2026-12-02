/**
 * Operations, levels and the question generator — 1:1 port of mobile `game/abacus/AbacusQuestions.kt`.
 * Seeded draws use [KotlinRandom], so the same seed gives the same questions as the app.
 */
import { AbacusStrings as S } from "../strings";
import { DEFAULT_RODS, Sorobans } from "./engine";
import { KotlinRandom, mod, shuffled } from "./random";

export type AbacusOp = "add" | "sub" | "mul" | "div";
export const ABACUS_OPS: readonly AbacusOp[] = ["add", "sub", "mul", "div"];

export const OpInfo = {
  symbol(op: AbacusOp): string {
    return { add: "+", sub: "−", mul: "×", div: "÷" }[op];
  },
  title(op: AbacusOp): string {
    switch (op) {
      case "add":
        return S.opAddition();
      case "sub":
        return S.opSubtraction();
      case "mul":
        return S.opMultiplication();
      case "div":
        return S.opDivision();
    }
  },
  ordinal: (op: AbacusOp) => ABACUS_OPS.indexOf(op),
  byKey: (key: string): AbacusOp | null => (ABACUS_OPS as readonly string[]).includes(key) ? (key as AbacusOp) : null,
};

/** The arithmetic itself. The game always takes answers from here, never from the screen. */
export const AbacusMath = {
  /** The exact answer, or null when not allowed (negative result, division by zero, a remainder). */
  answer(op: AbacusOp, a: number, b: number): number | null {
    if (a < 0 || b < 0) return null;
    switch (op) {
      case "add":
        return a + b;
      case "sub":
        return a - b >= 0 ? a - b : null;
      case "mul":
        return a * b;
      case "div":
        return b === 0 || a % b !== 0 ? null : a / b;
    }
  },

  /** Quotient and remainder; null when dividing by zero. */
  divide(a: number, b: number): [number, number] | null {
    return b === 0 || a < 0 || b < 0 ? null : [Math.trunc(a / b), a % b];
  },

  /** Does the question, and every number set while solving it, fit on the abacus? */
  fits(op: AbacusOp, a: number, b: number, rods: number = DEFAULT_RODS): boolean {
    const result = AbacusMath.answer(op, a, b);
    if (result == null) return false;
    const cap = Sorobans.capacity(rods);
    return a <= cap && b <= cap && result <= cap;
  },

  /** How many places carry when adding a and b. */
  carries(a: number, b: number): number {
    let x = a;
    let y = b;
    let carry = 0;
    let count = 0;
    while (x > 0 || y > 0) {
      carry = (x % 10) + (y % 10) + carry >= 10 ? 1 : 0;
      count += carry;
      x = Math.trunc(x / 10);
      y = Math.trunc(y / 10);
    }
    return count;
  },

  /** How many places borrow when taking b from a (a ≥ b). */
  borrows(a: number, b: number): number {
    let x = a;
    let y = b;
    let borrow = 0;
    let count = 0;
    while (y > 0 || borrow > 0) {
      borrow = (x % 10) - borrow < y % 10 ? 1 : 0;
      count += borrow;
      x = Math.trunc(x / 10);
      y = Math.trunc(y / 10);
      if (x === 0 && y === 0) break;
    }
    return count;
  },
};

export interface AbacusQuestion {
  id: string;
  /** The campaign level (1–20), or 0 for a game mode. */
  level: number;
  op: AbacusOp;
  a: number;
  b: number;
  answer: number;
  /** Difficulty within the operation, 1 (beginner) to 5 (expert). */
  stage: number;
  targetSeconds?: number | null;
}

export const questionText = (q: Pick<AbacusQuestion, "a" | "b" | "op">) => `${q.a} ${OpInfo.symbol(q.op)} ${q.b}`;
export const questionExplanation = (q: AbacusQuestion) => `${questionText(q)} = ${q.answer}`;

export interface AbacusLevel {
  number: number;
  op: AbacusOp;
  stage: number;
  example: string;
  timeLimitSeconds: number;
}

/** Seconds for the 10 questions; it shrinks inside each operation as the questions get harder. */
const TIME_LIMITS = [180, 170, 160, 150, 140, 135, 125, 115, 105, 95, 100, 95, 90, 85, 80, 90, 85, 80, 75, 70];

const EXAMPLES = [
  "3 + 4", "8 + 7", "23 + 14", "28 + 17", "125 + 243",
  "9 − 4", "58 − 23", "52 − 28", "325 − 178", "846 − 379",
  "4 × 3", "8 × 7", "23 × 4", "12 × 13", "24 × 16",
  "12 ÷ 3", "48 ÷ 6", "96 ÷ 8", "144 ÷ 12", "360 ÷ 15",
];

const clamp = (v: number, lo: number, hi: number) => Math.min(hi, Math.max(lo, v));

export const AbacusLevels = {
  COUNT: 20,
  QUESTIONS: 10,
  MAX_STARS: 60,

  opOf: (level: number): AbacusOp => ABACUS_OPS[clamp(Math.trunc((level - 1) / 5), 0, 3)],
  stageOf: (level: number) => mod(level - 1, 5) + 1,
  firstLevelOf: (op: AbacusOp) => OpInfo.ordinal(op) * 5 + 1,
  levelsOf: (op: AbacusOp): number[] => {
    const first = AbacusLevels.firstLevelOf(op);
    return [first, first + 1, first + 2, first + 3, first + 4];
  },

  get all(): AbacusLevel[] {
    return Array.from({ length: 20 }, (_, i) => ({
      number: i + 1,
      op: AbacusLevels.opOf(i + 1),
      stage: AbacusLevels.stageOf(i + 1),
      example: EXAMPLES[i],
      timeLimitSeconds: TIME_LIMITS[i],
    }));
  },

  level(n: number): AbacusLevel {
    const i = clamp(n - 1, 0, 19);
    return { number: i + 1, op: AbacusLevels.opOf(i + 1), stage: AbacusLevels.stageOf(i + 1), example: EXAMPLES[i], timeLimitSeconds: TIME_LIMITS[i] };
  },

  /** Difficulty name of a stage (1–5), in the app language. */
  difficultyName(stage: number): string {
    switch (stage) {
      case 1:
        return S.stageBeginner();
      case 2:
        return S.difficultyEasy();
      case 3:
        return S.difficultyMedium();
      case 4:
        return S.stageAdvanced();
      default:
        return S.stageExpert();
    }
  },

  /** What level [n] practises, in the app language. */
  rangeName(n: number): string {
    const names = [
      S.rangeSingleDigitAddition, S.rangeSingleDigitsAbove10, S.rangeTwoDigitNoCarrying, S.rangeTwoDigitWithCarrying, S.rangeThreeDigitAddition,
      S.rangeSingleDigitSubtraction, S.rangeTwoDigitNoBorrowing, S.rangeTwoDigitWithBorrowing, S.rangeThreeDigitSubtraction, S.rangeLargerThreeDigitSubtraction,
      S.rangeSingleDigitMultiplication, S.rangeBiggerSingleDigitProducts, S.rangeTwoByOneDigit, S.rangeTwoByTwoDigit, S.rangeLargerMultiplication,
      S.rangeBasicExactDivision, S.rangeTwoDigitExactDivision, S.rangeLargerExactDivision, S.rangeThreeDigitExactDivision, S.rangeLargerExactDivision,
    ];
    return (names[n - 1] ?? S.rangeLargerExactDivision)();
  },
};

export type AccuracyDifficulty = "easy" | "medium" | "hard";
export const ACCURACY_DIFFICULTIES: readonly AccuracyDifficulty[] = ["easy", "medium", "hard"];
export const AccuracyInfo = {
  stages(d: AccuracyDifficulty): [number, number] {
    return d === "easy" ? [1, 2] : d === "medium" ? [2, 3] : [4, 5];
  },
  title(d: AccuracyDifficulty): string {
    return d === "easy" ? S.difficultyEasy() : d === "medium" ? S.difficultyMedium() : S.difficultyHard();
  },
  byKey: (key: string): AccuracyDifficulty => ((ACCURACY_DIFFICULTIES as readonly string[]).includes(key) ? (key as AccuracyDifficulty) : "easy"),
};

type Pair = [number, number];
const between = (r: KotlinRandom, lo: number, hi: number) => r.nextIntRange(lo, hi + 1);

function candidate(op: AbacusOp, s: number, r: KotlinRandom): Pair {
  switch (op) {
    case "add":
      switch (s) {
        case 1:
          return [between(r, 1, 8), between(r, 1, 8)];
        case 2:
          return [between(r, 2, 9), between(r, 2, 9)];
        case 3:
          return [between(r, 10, 88), between(r, 10, 88)];
        case 4:
          return [between(r, 11, 98), between(r, 11, 98)];
        default:
          return [between(r, 100, 999), between(r, 100, 999)];
      }
    case "sub": {
      const pick = (alo: number, ahi: number, blo: number): Pair => {
        const a = between(r, alo, ahi);
        return [a, between(r, blo, a - 1)];
      };
      switch (s) {
        case 1:
          return pick(2, 9, 1);
        case 2:
          return pick(21, 99, 10);
        case 3:
          return pick(21, 99, 11);
        case 4:
          return pick(200, 999, 100);
        default:
          return pick(500, 999, 100);
      }
    }
    case "mul":
      switch (s) {
        case 1:
          return [between(r, 2, 5), between(r, 2, 5)];
        case 2:
          return [between(r, 3, 9), between(r, 3, 9)];
        case 3:
          return [between(r, 11, 99), between(r, 2, 9)];
        case 4:
          return [between(r, 11, 19), between(r, 11, 19)];
        default:
          return [between(r, 21, 59), between(r, 13, 29)];
      }
    case "div": {
      let divisor: number;
      let quotient: number;
      switch (s) {
        case 1:
          divisor = between(r, 2, 5);
          quotient = between(r, 2, 5);
          break;
        case 2:
          divisor = between(r, 2, 9);
          quotient = between(r, 3, 9);
          break;
        case 3:
          divisor = between(r, 2, 9);
          quotient = between(r, 10, 24);
          break;
        case 4:
          divisor = between(r, 11, 19);
          quotient = between(r, 6, 19);
          break;
        default:
          divisor = between(r, 12, 25);
          quotient = between(r, 12, 39);
      }
      return [divisor * quotient, divisor];
    }
  }
}

const inR = (v: number, lo: number, hi: number) => v >= lo && v <= hi;

/**
 * Random questions inside each difficulty's boundaries. Anything outside the rules (negative, remainder, division
 * by zero, too big for the abacus) is never produced.
 */
export const AbacusQuestionGenerator = {
  /** Draws one (a, b) pair for an operation at a difficulty stage (1–5). */
  draw(op: AbacusOp, stage: number, random: KotlinRandom): Pair {
    const s = clamp(stage, 1, 5);
    for (let i = 0; i < 1000; i++) {
      const pair = candidate(op, s, random);
      if (AbacusQuestionGenerator.accepts(op, s, pair[0], pair[1])) return pair;
    }
    throw new Error(`no question for ${op} stage ${s}`);
  },

  /** The boundary rules of each difficulty stage (also used by the tests). */
  accepts(op: AbacusOp, s: number, a: number, b: number): boolean {
    if (!AbacusMath.fits(op, a, b)) return false;
    const result = AbacusMath.answer(op, a, b);
    if (result == null) return false;
    switch (op) {
      case "add":
        switch (s) {
          case 1:
            return inR(a, 1, 9) && inR(b, 1, 9) && result <= 9;
          case 2:
            return inR(a, 2, 9) && inR(b, 2, 9) && result > 10;
          case 3:
            return inR(a, 10, 99) && inR(b, 10, 99) && AbacusMath.carries(a, b) === 0;
          case 4:
            return inR(a, 10, 99) && inR(b, 10, 99) && (a % 10) + (b % 10) >= 10;
          default:
            return inR(a, 100, 999) && inR(b, 100, 999);
        }
      case "sub":
        if (result < 1) return false;
        switch (s) {
          case 1:
            return inR(a, 2, 9) && inR(b, 1, 9);
          case 2:
            return inR(a, 10, 99) && inR(b, 10, 99) && AbacusMath.borrows(a, b) === 0;
          case 3:
            return inR(a, 10, 99) && inR(b, 10, 99) && AbacusMath.borrows(a, b) >= 1;
          case 4:
            return inR(a, 100, 999) && inR(b, 100, 999) && AbacusMath.borrows(a, b) >= 1;
          default:
            return inR(a, 500, 999) && inR(b, 100, 999) && AbacusMath.borrows(a, b) >= 2;
        }
      case "mul":
        switch (s) {
          case 1:
            return inR(a, 2, 5) && inR(b, 2, 5);
          case 2:
            return inR(a, 3, 9) && inR(b, 3, 9) && result >= 30;
          case 3:
            return inR(a, 11, 99) && inR(b, 2, 9);
          case 4:
            return inR(a, 11, 19) && inR(b, 11, 19);
          default:
            return inR(a, 21, 59) && inR(b, 13, 29);
        }
      case "div":
        switch (s) {
          case 1:
            return inR(b, 2, 5) && inR(result, 2, 5);
          case 2:
            return inR(b, 2, 9) && inR(result, 3, 9) && a >= 10;
          case 3:
            return inR(b, 2, 9) && result >= 10 && a <= 99;
          case 4:
            return inR(b, 11, 19) && inR(a, 100, 999);
          default:
            return inR(b, 12, 25) && result >= 12 && inR(a, 150, 999);
        }
    }
  },

  question(id: string, level: number, op: AbacusOp, stage: number, a: number, b: number, targetSeconds: number | null = null): AbacusQuestion {
    const answer = AbacusMath.answer(op, a, b);
    if (answer == null) throw new Error(`invalid question ${a} ${op} ${b}`);
    return { id, level, op, a, b, answer, stage, targetSeconds };
  },

  /** The 10 questions of a fresh level attempt: random, inside the level's range, no repeats. */
  levelQuestions(level: number, random: KotlinRandom): AbacusQuestion[] {
    const spec = AbacusLevels.level(level);
    const n = AbacusLevels.QUESTIONS;
    return unique(Array(n).fill(spec.op), Array(n).fill(spec.stage), random).map(([op, [a, b]], i) =>
      AbacusQuestionGenerator.question(`L${level}-${i + 1}`, level, op, spec.stage, a, b, Math.trunc(spec.timeLimitSeconds / n)),
    );
  },

  /** A shuffled, balanced list of operations: 3 + 3 + 2 + 2 for 10 questions, the extra ones rotating with [rotate]. */
  balancedOps(count: number, random: KotlinRandom, rotate = 0): AbacusOp[] {
    const list = Array.from({ length: count }, (_, i) => ABACUS_OPS[mod(i + rotate, 4)]);
    return shuffled(list, random);
  },

  /** Question [index] of an open-ended run (Time Attack, Endless): a new stage every [perStage] correct answers. */
  runQuestion(seed: number, index: number, progress: number, perStage: number): AbacusQuestion {
    const random = KotlinRandom.ofLong(BigInt(seed) * 31n + BigInt(index));
    const stage = clamp(1 + Math.trunc(progress / perStage), 1, 5);
    const op = ABACUS_OPS[random.nextIntUntil(4)];
    const [a, b] = AbacusQuestionGenerator.draw(op, stage, random);
    return AbacusQuestionGenerator.question(`R${index}`, 0, op, stage, a, b);
  },

  /** The Accuracy Challenge: 10 questions, all four operations, inside the chosen stage band. */
  accuracyQuestions(difficulty: AccuracyDifficulty, random: KotlinRandom): AbacusQuestion[] {
    const rotate = random.nextIntUntil(4);
    const ops = AbacusQuestionGenerator.balancedOps(AbacusLevels.QUESTIONS, random, rotate);
    const [first, last] = AccuracyInfo.stages(difficulty);
    const count = last - first + 1;
    const stages = shuffled(
      Array.from({ length: ops.length }, (_, i) => first + Math.trunc((i * count) / ops.length)),
      random,
    );
    return unique(ops, stages, random).map(([op, [a, b]], i) => AbacusQuestionGenerator.question(`A${i + 1}`, 0, op, stages[i], a, b));
  },

  /** Today's Daily Abacus Challenge: the same 10 questions all day for the same player, all four operations balanced. */
  dailyQuestions(dateIso: string, playerId: string, stage: number): AbacusQuestion[] {
    const random = KotlinRandom.ofInt(AbacusQuestionGenerator.seedOf(`${dateIso}|${playerId}`));
    const ops = AbacusQuestionGenerator.balancedOps(AbacusLevels.QUESTIONS, random, mod(AbacusQuestionGenerator.seedOf(dateIso), 4));
    const stages = ops.map(() => clamp(stage, 1, 5));
    return unique(ops, stages, random).map(([op, [a, b]], i) => AbacusQuestionGenerator.question(`D${dateIso}-${i + 1}`, 0, op, stages[i], a, b));
  },

  /** A stable string hash (the same on every device and platform; Kotlin Int overflow semantics). */
  seedOf(text: string): number {
    let h = 17;
    for (let i = 0; i < text.length; i++) h = (Math.imul(h, 31) + text.charCodeAt(i)) | 0;
    return h;
  },
};

/** Questions for ops/stages given position by position, with no (op, a, b) repeated. */
function unique(ops: AbacusOp[], stages: number[], random: KotlinRandom): [AbacusOp, Pair][] {
  const seen = new Set<string>();
  const add = (op: AbacusOp, p: Pair) => {
    const key = `${op}|${p[0]}|${p[1]}`;
    if (seen.has(key)) return false;
    seen.add(key);
    return true;
  };
  return ops.map((op, i) => {
    let pair = AbacusQuestionGenerator.draw(op, stages[i], random);
    let tries = 0;
    while (!add(op, pair) && tries++ < 200) pair = AbacusQuestionGenerator.draw(op, stages[i], random);
    return [op, pair];
  });
}
