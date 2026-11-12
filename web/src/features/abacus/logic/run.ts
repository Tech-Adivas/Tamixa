/**
 * A run (a campaign level or one of the four modes), its scoring and its rules — 1:1 port of mobile
 * `game/abacus/AbacusRun.kt`. Pure and JSON-serialisable, so a paused level survives a reload.
 */
import { AbacusStrings as S } from "../strings";
import { AbacusLevels, AbacusQuestionGenerator, AccuracyInfo, type AbacusQuestion, type AccuracyDifficulty } from "./questions";
import { KotlinRandom, randomSeed } from "./random";

export type AbacusRunKind = "level" | "time-attack" | "accuracy" | "endless" | "daily";
export const RUN_KINDS: readonly AbacusRunKind[] = ["level", "time-attack", "accuracy", "endless", "daily"];

export function runKindTitle(kind: AbacusRunKind): string {
  switch (kind) {
    case "level":
      return S.modeLevel();
    case "time-attack":
      return S.timeAttack();
    case "accuracy":
      return S.accuracyChallenge();
    case "endless":
      return S.endlessChallenge();
    case "daily":
      return S.dailyAbacusChallenge();
  }
}

export type AbacusEnd = "none" | "complete" | "time-up" | "mistake" | "stopped";

/** One question of a run and how the player did on it. */
export interface AbacusAnswer {
  question: AbacusQuestion;
  wrongAttempts: number;
  solved: boolean;
  /** Moved on without solving it. */
  skipped: boolean;
  points: number;
}

export const answerOf = (question: AbacusQuestion): AbacusAnswer => ({ question, wrongAttempts: 0, solved: false, skipped: false, points: 0 });
export const isFirstTry = (a: AbacusAnswer) => a.solved && a.wrongAttempts === 0;
export const isDone = (a: AbacusAnswer) => a.solved || a.skipped;

export type AbacusFeedback =
  | { kind: "correct"; points: number; firstTry: boolean }
  | { kind: "wrong"; shown: number; expected: number }
  /** The question was already answered; nothing changed (no double points). */
  | { kind: "ignored" };

export interface AbacusRun {
  kind: AbacusRunKind;
  /** Campaign level (1–20), or 0. */
  level: number;
  answers: AbacusAnswer[];
  index: number;
  elapsedMs: number;
  /** Null = no time limit. */
  limitMs: number | null;
  streak: number;
  bestStreak: number;
  end: AbacusEnd;
  /** Seed of the open-ended modes, so the next question is reproducible. */
  seed: number;
  /** A replay of an already finished daily challenge: it does not change the official score. */
  practice: boolean;
  label: string;
}

function baseRun(kind: AbacusRunKind, answers: AbacusAnswer[], extra: Partial<AbacusRun> = {}): AbacusRun {
  return { kind, level: 0, answers, index: 0, elapsedMs: 0, limitMs: null, streak: 0, bestStreak: 0, end: "none", seed: 0, practice: false, label: "", ...extra };
}

/** Derived values of a run (Kotlin computed properties). */
export const RunStats = {
  current: (r: AbacusRun): AbacusAnswer | undefined => r.answers[r.index],
  ended: (r: AbacusRun) => r.end !== "none",
  correct: (r: AbacusRun) => r.answers.filter((a) => a.solved).length,
  firstTryCorrect: (r: AbacusRun) => r.answers.filter(isFirstTry).length,
  wrongAttempts: (r: AbacusRun) => r.answers.reduce((s, a) => s + a.wrongAttempts, 0),
  answered: (r: AbacusRun) => r.answers.filter(isDone).length,
  points: (r: AbacusRun) => r.answers.reduce((s, a) => s + a.points, 0),
  remainingMs: (r: AbacusRun): number | null => (r.limitMs == null ? null : Math.max(0, r.limitMs - r.elapsedMs)),
  fixedLength: (r: AbacusRun) => r.kind === "level" || r.kind === "accuracy" || r.kind === "daily",
  /** Accuracy in percent: first-attempt correct answers out of the questions in the run. */
  accuracy(r: AbacusRun): number {
    const total = RunStats.fixedLength(r) ? r.answers.length : r.answers.filter((a) => isDone(a) || a.wrongAttempts > 0).length;
    return total === 0 ? 0 : Math.trunc((RunStats.firstTryCorrect(r) * 100) / total);
  },
};

export const AbacusScoring = {
  FIRST_TRY: 100,
  AFTER_CORRECTION: 50,
  COMPLETION_BONUS: 100,
  /** The speed bonus is capped well below one question's points, so accuracy always matters more. */
  MAX_SPEED_BONUS: 50,

  speedBonus(run: AbacusRun): number {
    if (run.end !== "complete") return 0;
    const left = RunStats.remainingMs(run);
    if (left == null) return 0;
    return Math.min(Math.trunc(left / 2000), AbacusScoring.MAX_SPEED_BONUS);
  },

  completionBonus: (run: AbacusRun) => (RunStats.fixedLength(run) && run.end === "complete" ? AbacusScoring.COMPLETION_BONUS : 0),

  total: (run: AbacusRun) => RunStats.points(run) + AbacusScoring.completionBonus(run) + AbacusScoring.speedBonus(run),

  /** 3 stars for 90–100 % accuracy, 2 for 70–89 %, 1 when completed with a correct answer, else 0. */
  stars(run: AbacusRun): number {
    if (run.end !== "complete" || RunStats.correct(run) === 0) return 0;
    const acc = RunStats.accuracy(run);
    return acc >= 90 ? 3 : acc >= 70 ? 2 : 1;
  },
};

const replace = <T,>(list: T[], i: number, value: T): T[] => list.map((x, k) => (k === i ? value : x));

/** The rules of a run; every function returns a new run. */
export const AbacusRuns = {
  TIME_ATTACK_MS: 60_000,
  ACCURACY_TIMER_MS: 180_000,
  TIME_ATTACK_PER_STAGE: 4,
  ENDLESS_PER_STAGE: 3,

  level(level: number, random: KotlinRandom = KotlinRandom.unseeded()): AbacusRun {
    const spec = AbacusLevels.level(level);
    return baseRun("level", AbacusQuestionGenerator.levelQuestions(spec.number, random).map(answerOf), {
      level: spec.number,
      limitMs: spec.timeLimitSeconds * 1000,
      label: S.level(spec.number),
    });
  },

  timeAttack(seed: number = randomSeed()): AbacusRun {
    return baseRun("time-attack", [answerOf(AbacusQuestionGenerator.runQuestion(seed, 0, 0, AbacusRuns.TIME_ATTACK_PER_STAGE))], {
      limitMs: AbacusRuns.TIME_ATTACK_MS,
      seed,
      label: runKindTitle("time-attack"),
    });
  },

  endless(seed: number = randomSeed()): AbacusRun {
    return baseRun("endless", [answerOf(AbacusQuestionGenerator.runQuestion(seed, 0, 0, AbacusRuns.ENDLESS_PER_STAGE))], {
      seed,
      label: runKindTitle("endless"),
    });
  },

  accuracy(difficulty: AccuracyDifficulty, timed: boolean, random: KotlinRandom = KotlinRandom.unseeded()): AbacusRun {
    return baseRun("accuracy", AbacusQuestionGenerator.accuracyQuestions(difficulty, random).map(answerOf), {
      limitMs: timed ? AbacusRuns.ACCURACY_TIMER_MS : null,
      label: S.accuracyWithDifficulty(AccuracyInfo.title(difficulty)),
    });
  },

  daily(dateIso: string, playerId: string, stage: number, practice: boolean): AbacusRun {
    return baseRun("daily", AbacusQuestionGenerator.dailyQuestions(dateIso, playerId, stage).map(answerOf), {
      practice,
      label: practice ? S.dailyPractice() : S.dailyChallenge(),
    });
  },

  /** Checks the number read from the abacus against the current question. */
  submit(run: AbacusRun, abacusValue: number): [AbacusRun, AbacusFeedback] {
    const current = RunStats.current(run);
    if (RunStats.ended(run) || current == null || isDone(current)) return [run, { kind: "ignored" }];
    if (abacusValue === current.question.answer) {
      const points = current.wrongAttempts === 0 ? AbacusScoring.FIRST_TRY : AbacusScoring.AFTER_CORRECTION;
      const streak = run.streak + 1;
      return [
        { ...run, answers: replace(run.answers, run.index, { ...current, solved: true, points }), streak, bestStreak: Math.max(run.bestStreak, streak) },
        { kind: "correct", points, firstTry: current.wrongAttempts === 0 },
      ];
    }
    return [
      {
        ...run,
        answers: replace(run.answers, run.index, { ...current, wrongAttempts: current.wrongAttempts + 1 }),
        streak: 0,
        end: run.kind === "endless" ? "mistake" : run.end,
      },
      { kind: "wrong", shown: abacusValue, expected: current.question.answer },
    ];
  },

  /** Leaves an unsolved question (only after at least one wrong try) and moves on. */
  skip(run: AbacusRun): AbacusRun {
    const current = RunStats.current(run);
    if (current == null) return run;
    if (RunStats.ended(run) || isDone(current) || current.wrongAttempts === 0) return run;
    return AbacusRuns.next({ ...run, answers: replace(run.answers, run.index, { ...current, skipped: true }) });
  },

  /** Moves on once the current question is done; ends a fixed-length run after its last question. */
  next(run: AbacusRun): AbacusRun {
    const current = RunStats.current(run);
    if (RunStats.ended(run) || current == null || !isDone(current)) return run;
    if (RunStats.fixedLength(run)) {
      return run.index >= run.answers.length - 1 ? { ...run, end: "complete" } : { ...run, index: run.index + 1 };
    }
    const perStage = run.kind === "time-attack" ? AbacusRuns.TIME_ATTACK_PER_STAGE : AbacusRuns.ENDLESS_PER_STAGE;
    const nextQuestion = AbacusQuestionGenerator.runQuestion(run.seed, run.answers.length, RunStats.correct(run), perStage);
    return { ...run, answers: [...run.answers, answerOf(nextQuestion)], index: run.answers.length };
  },

  /** Updates the time; a timed run ends when its time is up. */
  tick(run: AbacusRun, elapsedMs: number): AbacusRun {
    if (RunStats.ended(run)) return run;
    const updated = { ...run, elapsedMs: Math.max(elapsedMs, run.elapsedMs) };
    const limit = updated.limitMs;
    if (limit == null || updated.elapsedMs < limit) return updated;
    return { ...updated, elapsedMs: limit, end: run.kind === "time-attack" ? "complete" : "time-up" };
  },

  /** The player chose to stop (Endless: a normal ending; elsewhere: not completed). */
  stop: (run: AbacusRun): AbacusRun => (RunStats.ended(run) ? run : { ...run, end: "stopped" }),
};
