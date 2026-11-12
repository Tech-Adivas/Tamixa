/**
 * Everything Abacus Speed Maths keeps on the device — 1:1 port of mobile `game/abacus/AbacusProgress.kt`
 * (AbacusSave, AbacusTutorials and the record rules of AbacusProgressStore). Pure functions here; the reactive
 * localStorage store is in `store.ts`.
 */
import { AbacusStrings as S } from "../strings";
import type { GameLevelResult } from "../../../kid/rewards";
import { logger } from "../../../lib/logger";
import { ABACUS_OPS, AbacusLevels, type AbacusOp } from "./questions";
import { AbacusScoring, RunStats, isDone, isFirstTry, type AbacusRun, type AbacusRunKind } from "./run";

export interface AbacusLevelBest {
  stars: number;
  score: number;
  accuracy: number;
  /** Fastest completion in ms (0 = never completed). */
  bestTimeMs: number;
  plays: number;
}
export interface AbacusOpStats {
  attempted: number;
  firstTryCorrect: number;
  solved: number;
}
export interface AbacusModeBest {
  plays: number;
  bestScore: number;
  mostCorrect: number;
  bestStreak: number;
  bestAccuracy: number;
}
export interface AbacusDailyRecord {
  date: string;
  score: number;
  correct: number;
  accuracy: number;
  timeMs: number;
}
export type AbacusMotion = "full" | "gentle" | "off";
export const MOTIONS: readonly AbacusMotion[] = ["full", "gentle", "off"];
export const motionTitle = (m: AbacusMotion) => (m === "full" ? S.motionFull() : m === "gentle" ? S.motionGentle() : S.motionOff());

export interface AbacusSettings {
  soundEffects: boolean;
  motion: AbacusMotion;
  /** Show the number the beads make under the abacus. */
  showReadout: boolean;
}

export interface AbacusSave {
  version: number;
  /** Random id made on first launch; seeds the daily challenge. */
  playerId: string;
  levels: Record<string, AbacusLevelBest>;
  tutorialsSeen: string[];
  ops: Record<string, AbacusOpStats>;
  practiceMs: number;
  totalScore: number;
  modes: Record<string, AbacusModeBest>;
  daily: AbacusDailyRecord[];
  /** The day's difficulty is fixed the first time the day's challenge opens. */
  dailyStageDate: string;
  dailyStage: number;
  /** A level in progress (paused, or left), with its questions and the time already used. */
  suspended: AbacusRun | null;
  settings: AbacusSettings;
}

export const DEFAULT_SETTINGS: AbacusSettings = { soundEffects: true, motion: "full", showReadout: true };
const EMPTY_BEST: AbacusLevelBest = { stars: 0, score: 0, accuracy: 0, bestTimeMs: 0, plays: 0 };
const EMPTY_OP: AbacusOpStats = { attempted: 0, firstTryCorrect: 0, solved: 0 };
const EMPTY_MODE: AbacusModeBest = { plays: 0, bestScore: 0, mostCorrect: 0, bestStreak: 0, bestAccuracy: 0 };

export function emptySave(): AbacusSave {
  return {
    version: 1,
    playerId: "",
    levels: {},
    tutorialsSeen: [],
    ops: {},
    practiceMs: 0,
    totalScore: 0,
    modes: {},
    daily: [],
    dailyStageDate: "",
    dailyStage: 1,
    suspended: null,
    settings: DEFAULT_SETTINGS,
  };
}

/** Tutorial ids: the Soroban basics and one per operation. */
export const AbacusTutorials = {
  BASICS: "basics",
  of: (op: AbacusOp) => op as string,
  all: ["basics", ...ABACUS_OPS] as readonly string[],
  /** The tutorial the player still has to see before [level], or null. Skipping a tutorial counts as seeing it. */
  requiredBefore(level: number, seen: readonly string[]): string | null {
    if (!seen.includes("basics")) return "basics";
    const op = AbacusLevels.opOf(level);
    return level === AbacusLevels.firstLevelOf(op) && !seen.includes(op) ? op : null;
  },
};

const range = (from: number, to: number) => Array.from({ length: to - from + 1 }, (_, i) => from + i);
const LEVELS = range(1, 20);

// ---------------------------------------------------------------- dates (ISO yyyy-mm-dd, local calendar)

export function isoDate(d: Date): string {
  const p = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`;
}
/** Today's date on this device (mobile: `Clock.System.todayIn(TimeZone.currentSystemDefault())`). */
export const abacusToday = () => isoDate(new Date());

/** Epoch day of an ISO date, or null when it is not a valid date. */
export function epochDay(iso: string): number | null {
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(iso);
  if (!m) return null;
  const y = Number(m[1]);
  const mo = Number(m[2]);
  const d = Number(m[3]);
  const t = Date.UTC(y, mo - 1, d);
  const back = new Date(t);
  if (back.getUTCFullYear() !== y || back.getUTCMonth() !== mo - 1 || back.getUTCDate() !== d) return null;
  return Math.round(t / 86_400_000);
}
export function fromEpochDay(day: number): string {
  return new Date(day * 86_400_000).toISOString().slice(0, 10);
}

// ---------------------------------------------------------------- derived values (Kotlin computed properties)

export const SaveView = {
  best: (s: AbacusSave, level: number): AbacusLevelBest => s.levels[String(level)] ?? EMPTY_BEST,
  isCompleted: (s: AbacusSave, level: number) => SaveView.best(s, level).stars > 0,
  isUnlocked: (s: AbacusSave, level: number) => level === 1 || SaveView.isCompleted(s, level) || SaveView.isCompleted(s, level - 1),
  completedLevels: (s: AbacusSave) => LEVELS.filter((l) => SaveView.isCompleted(s, l)).length,
  totalStars: (s: AbacusSave) => LEVELS.reduce((sum, l) => sum + SaveView.best(s, l).stars, 0),
  totalAttempted: (s: AbacusSave) => Object.values(s.ops).reduce((sum, o) => sum + o.attempted, 0),
  totalFirstTry: (s: AbacusSave) => Object.values(s.ops).reduce((sum, o) => sum + o.firstTryCorrect, 0),
  totalSolved: (s: AbacusSave) => Object.values(s.ops).reduce((sum, o) => sum + o.solved, 0),
  accuracy(s: AbacusSave): number {
    const total = SaveView.totalAttempted(s);
    return total === 0 ? 0 : Math.trunc((SaveView.totalFirstTry(s) * 100) / total);
  },
  opStats: (s: AbacusSave, op: AbacusOp): AbacusOpStats => s.ops[op] ?? EMPTY_OP,
  opAccuracy: (o: AbacusOpStats) => (o.attempted === 0 ? 0 : Math.trunc((o.firstTryCorrect * 100) / o.attempted)),
  mode: (s: AbacusSave, kind: AbacusRunKind): AbacusModeBest => s.modes[kind] ?? EMPTY_MODE,
  levelsCompleted: (s: AbacusSave, op: AbacusOp) => AbacusLevels.levelsOf(op).filter((l) => SaveView.isCompleted(s, l)).length,
  stars: (s: AbacusSave, op: AbacusOp) => AbacusLevels.levelsOf(op).reduce((sum, l) => sum + SaveView.best(s, l).stars, 0),
  bestTime(s: AbacusSave, op: AbacusOp): number | null {
    const times = AbacusLevels.levelsOf(op).map((l) => SaveView.best(s, l).bestTimeMs).filter((t) => t > 0);
    return times.length ? Math.min(...times) : null;
  },
  /** The first open level not completed yet (the one "Continue" plays). */
  nextLevel: (s: AbacusSave) => LEVELS.find((l) => !SaveView.isCompleted(s, l) && SaveView.isUnlocked(s, l)) ?? AbacusLevels.COUNT,
  dailyRecord: (s: AbacusSave, date: string) => s.daily.find((d) => d.date === date) ?? null,

  /** Consecutive days with an official daily challenge, ending today (or yesterday, if today is not played yet). */
  dailyStreak(s: AbacusSave, todayIso: string): number {
    const today = epochDay(todayIso);
    if (today == null) return 0;
    const days = new Set(s.daily.map((d) => epochDay(d.date)).filter((d): d is number => d != null));
    let day = days.has(today) ? today : today - 1;
    let count = 0;
    while (days.has(day)) {
      count++;
      day--;
    }
    return count;
  },

  longestDailyStreak(s: AbacusSave): number {
    const days = s.daily.map((d) => epochDay(d.date)).filter((d): d is number => d != null).sort((a, b) => a - b);
    let best = 0;
    let run = 0;
    let prev: number | null = null;
    for (const d of days) {
      run = prev != null && prev + 1 === d ? run + 1 : 1;
      best = Math.max(best, run);
      prev = d;
    }
    return best;
  },

  dailyBest: (s: AbacusSave) => s.daily.reduce((m, d) => Math.max(m, d.score), 0),

  rank(s: AbacusSave): string {
    const stars = SaveView.totalStars(s);
    if (SaveView.completedLevels(s) === AbacusLevels.COUNT && stars >= 50) return S.rankAbacusMaster();
    if (stars >= 40) return S.rankAbacusAce();
    if (stars >= 25) return S.rankSpeedCounter();
    if (stars >= 10) return S.rankRodRanger();
    return S.rankBeadBeginner();
  },

  /** The difficulty stage that suits the player now: one stage up for every 4 completed levels. */
  suggestedStage: (s: AbacusSave) => Math.min(5, Math.max(1, 1 + Math.trunc(SaveView.completedLevels(s) / 4))),
};

// ---------------------------------------------------------------- decoding (broken or tampered saves never crash)

const isObj = (v: unknown): v is Record<string, unknown> => typeof v === "object" && v !== null && !Array.isArray(v);
const num = (v: unknown, fallback = 0) => (typeof v === "number" && Number.isFinite(v) ? v : fallback);
const clamp = (v: number, lo: number, hi: number) => Math.min(hi, Math.max(lo, v));

function decodeRun(v: unknown): AbacusRun | null {
  if (!isObj(v) || v.kind !== "level" || (v.end ?? "none") !== "none" || !Array.isArray(v.answers) || v.answers.length !== AbacusLevels.QUESTIONS) return null;
  const okAnswers = v.answers.every((a) => isObj(a) && isObj(a.question) && typeof a.question.answer === "number" && typeof a.question.op === "string");
  const level = num(v.level);
  if (!okAnswers || level < 1 || level > AbacusLevels.COUNT) return null;
  return {
    kind: "level",
    level,
    answers: v.answers as AbacusRun["answers"],
    index: clamp(num(v.index), 0, AbacusLevels.QUESTIONS - 1),
    elapsedMs: Math.max(0, num(v.elapsedMs)),
    limitMs: typeof v.limitMs === "number" ? v.limitMs : null,
    streak: num(v.streak),
    bestStreak: num(v.bestStreak),
    end: "none",
    seed: num(v.seed),
    practice: v.practice === true,
    label: typeof v.label === "string" ? v.label : "",
  };
}

/** Reads a save; anything broken or out of range is dropped or clamped instead of crashing. */
export function decodeSave(raw: unknown): AbacusSave {
  if (!isObj(raw)) return emptySave();
  const base = emptySave();
  const levels: Record<string, AbacusLevelBest> = {};
  if (isObj(raw.levels)) {
    for (const [k, b] of Object.entries(raw.levels)) {
      const n = Number(k);
      if (!Number.isInteger(n) || n < 1 || n > AbacusLevels.COUNT || !isObj(b)) continue;
      levels[String(n)] = {
        stars: clamp(num(b.stars), 0, 3),
        score: Math.max(0, num(b.score)),
        accuracy: clamp(num(b.accuracy), 0, 100),
        bestTimeMs: Math.max(0, num(b.bestTimeMs)),
        plays: Math.max(0, num(b.plays)),
      };
    }
  }
  const ops: Record<string, AbacusOpStats> = {};
  if (isObj(raw.ops)) {
    for (const [k, o] of Object.entries(raw.ops)) {
      if (isObj(o)) ops[k] = { attempted: num(o.attempted), firstTryCorrect: num(o.firstTryCorrect), solved: num(o.solved) };
    }
  }
  const modes: Record<string, AbacusModeBest> = {};
  if (isObj(raw.modes)) {
    for (const [k, m] of Object.entries(raw.modes)) {
      if (isObj(m)) modes[k] = { plays: num(m.plays), bestScore: num(m.bestScore), mostCorrect: num(m.mostCorrect), bestStreak: num(m.bestStreak), bestAccuracy: num(m.bestAccuracy) };
    }
  }
  const seenDates = new Set<string>();
  const daily: AbacusDailyRecord[] = [];
  if (Array.isArray(raw.daily)) {
    for (const d of raw.daily) {
      if (!isObj(d) || typeof d.date !== "string" || seenDates.has(d.date)) continue;
      seenDates.add(d.date);
      daily.push({ date: d.date, score: num(d.score), correct: num(d.correct), accuracy: num(d.accuracy), timeMs: num(d.timeMs) });
    }
  }
  const settings = isObj(raw.settings) ? raw.settings : {};
  return {
    version: num(raw.version, 1),
    playerId: typeof raw.playerId === "string" ? raw.playerId : "",
    levels,
    tutorialsSeen: Array.isArray(raw.tutorialsSeen) ? [...new Set(raw.tutorialsSeen.filter((t): t is string => typeof t === "string" && AbacusTutorials.all.includes(t)))] : [],
    ops,
    practiceMs: Math.max(0, num(raw.practiceMs)),
    totalScore: Math.max(0, num(raw.totalScore)),
    modes,
    daily: daily.slice(-400),
    dailyStageDate: typeof raw.dailyStageDate === "string" ? raw.dailyStageDate : "",
    dailyStage: clamp(num(raw.dailyStage, 1), 1, 5),
    suspended: decodeRun(raw.suspended),
    settings: {
      soundEffects: typeof settings.soundEffects === "boolean" ? settings.soundEffects : base.settings.soundEffects,
      motion: MOTIONS.includes(settings.motion as AbacusMotion) ? (settings.motion as AbacusMotion) : base.settings.motion,
      showReadout: typeof settings.showReadout === "boolean" ? settings.showReadout : base.settings.showReadout,
    },
  };
}

/** Decodes save text (e.g. an export); invalid JSON gives an empty save. */
export function decodeSaveText(text: string): AbacusSave {
  if (!text.trim()) return emptySave();
  let parsed: unknown;
  try {
    parsed = JSON.parse(text);
  } catch (err) {
    logger.warn("abacus", "save is not valid JSON, starting fresh", { err: String(err) });
    return emptySave();
  }
  return decodeSave(parsed);
}

// ---------------------------------------------------------------- recording a finished run

/** What a finished run changed, for the results screen. */
export interface AbacusOutcome {
  score: number;
  stars: number;
  previous: AbacusLevelBest | null;
  newBest: boolean;
  firstCompletion: boolean;
  /** Daily: false when today's official score was already recorded (this was practice). */
  officialDaily: boolean;
  previousModeBest: AbacusModeBest | null;
}

/** Records a finished run. Replays keep the best result; the daily score is recorded once per day. */
export function recordRun(before: AbacusSave, run: AbacusRun, dateIso: string): { save: AbacusSave; outcome: AbacusOutcome } {
  const score = AbacusScoring.total(run);
  const stars = run.kind === "level" ? AbacusScoring.stars(run) : 0;
  const ops = { ...before.ops };
  for (const answer of run.answers.filter((a) => isDone(a) || a.wrongAttempts > 0)) {
    const key = answer.question.op;
    const old = ops[key] ?? EMPTY_OP;
    ops[key] = {
      attempted: old.attempted + 1,
      firstTryCorrect: old.firstTryCorrect + (isFirstTry(answer) ? 1 : 0),
      solved: old.solved + (answer.solved ? 1 : 0),
    };
  }
  let after: AbacusSave = { ...before, ops, practiceMs: before.practiceMs + run.elapsedMs, totalScore: before.totalScore + score };
  let outcome: AbacusOutcome;
  if (run.kind === "level") {
    const old = SaveView.best(before, run.level);
    const completed = stars > 0;
    after = {
      ...after,
      levels: {
        ...after.levels,
        [String(run.level)]: {
          stars: Math.max(old.stars, stars),
          score: Math.max(old.score, score),
          accuracy: Math.max(old.accuracy, completed ? RunStats.accuracy(run) : 0),
          bestTimeMs: !completed ? old.bestTimeMs : old.bestTimeMs === 0 ? run.elapsedMs : Math.min(old.bestTimeMs, run.elapsedMs),
          plays: old.plays + 1,
        },
      },
      suspended: before.suspended && before.suspended.level !== run.level ? before.suspended : null,
    };
    outcome = {
      score,
      stars,
      previous: old.plays > 0 ? old : null,
      newBest: stars > old.stars || score > old.score,
      firstCompletion: completed && !SaveView.isCompleted(before, run.level),
      officialDaily: false,
      previousModeBest: null,
    };
  } else if (run.kind === "daily") {
    const official = !run.practice && SaveView.dailyRecord(before, dateIso) == null && run.end === "complete";
    if (official) {
      after = { ...after, daily: [...after.daily, { date: dateIso, score, correct: RunStats.correct(run), accuracy: RunStats.accuracy(run), timeMs: run.elapsedMs }] };
    }
    outcome = { score, stars: 0, previous: null, newBest: official && score >= SaveView.dailyBest(before), firstCompletion: false, officialDaily: official, previousModeBest: null };
  } else {
    const old = SaveView.mode(before, run.kind);
    const counts = run.kind !== "accuracy" || run.end === "complete";
    const updated: AbacusModeBest = !counts
      ? { ...old, plays: old.plays + 1 }
      : {
          plays: old.plays + 1,
          bestScore: Math.max(old.bestScore, score),
          mostCorrect: Math.max(old.mostCorrect, RunStats.correct(run)),
          bestStreak: Math.max(old.bestStreak, run.bestStreak),
          bestAccuracy: Math.max(old.bestAccuracy, RunStats.accuracy(run)),
        };
    after = { ...after, modes: { ...after.modes, [run.kind]: updated } };
    outcome = { score, stars: 0, previous: null, newBest: counts && score > old.bestScore && old.plays > 0, firstCompletion: false, officialDaily: false, previousModeBest: old };
  }
  return { save: after, outcome };
}

/** Fixes today's difficulty the first time the day's challenge opens. */
export function withDailyStage(s: AbacusSave, dateIso: string): AbacusSave {
  return s.dailyStageDate === dateIso ? s : { ...s, dailyStageDate: dateIso, dailyStage: SaveView.suggestedStage(s) };
}

/**
 * Web addition: best stars confirmed by the server (shared rewards, `level-<n>`) count as completed levels here too,
 * so levels finished on another device stay unlocked. Local bests are never lowered.
 */
export function mergeServerResults(s: AbacusSave, results: readonly GameLevelResult[]): AbacusSave {
  let levels = s.levels;
  for (const r of results) {
    const m = /^level-(\d+)$/.exec(r.levelKey);
    if (!m) continue;
    const n = Number(m[1]);
    if (n < 1 || n > AbacusLevels.COUNT) continue;
    const stars = clamp(Math.round(num(r.bestStars)), 0, 3);
    const old = SaveView.best(s, n);
    if (stars > old.stars) {
      if (levels === s.levels) levels = { ...s.levels };
      levels[String(n)] = { ...old, stars, plays: Math.max(old.plays, num(r.completions)) };
    }
  }
  return levels === s.levels ? s : { ...s, levels };
}

/** A new random player id (12 chars of a–z / 0–9). */
export function newPlayerId(): string {
  const chars = "abcdefghijklmnopqrstuvwxyz0123456789";
  const bytes = new Uint8Array(12);
  crypto.getRandomValues(bytes);
  return Array.from(bytes, (b) => chars[b % 36]).join("");
}
