/**
 * Pure Rhymes Catcher session rules — port of mobile `RhymeCatcherEngine.kt`. Every function returns a new state.
 */
import type { SingAttemptResult, SungWord } from "../api";
import { challengeSynced, challengeWordCount, rangeIndices, wordKey, type CatcherChallenge, type CatcherRhyme } from "./adapter";

export type { ChallengeType } from "./adapter";

/** How an attempt went. Never negative: below the pass mark the child is taught and tries again. */
export type CatcherBand = "Excellent" | "Great" | "GuidedRetry" | "PatientTeaching";

export const PASS_ACCURACY = 75;

export function bandOf(accuracy: number): CatcherBand {
  if (accuracy >= 90) return "Excellent";
  if (accuracy >= PASS_ACCURACY) return "Great";
  if (accuracy >= 50) return "GuidedRetry";
  return "PatientTeaching";
}

export const bandPassed = (b: CatcherBand | null | undefined) => b === "Excellent" || b === "Great";

export type MicState = "IDLE" | "REQUESTING_PERMISSION" | "READY" | "LISTENING" | "PROCESSING" | "RESULT" | "ERROR";

export type CatcherPhase =
  | { kind: "intro" }
  | { kind: "learning" }
  | { kind: "learned" }
  | { kind: "approaching"; index: number }
  | { kind: "challenge"; index: number }
  | { kind: "finale" }
  | { kind: "completed" };

/** Stable string for comparing phases (effects / equality). */
export const phaseKey = (p: CatcherPhase) => ("index" in p ? `${p.kind}:${p.index}` : p.kind);

export type CatcherNotice = "Unclear" | "MicDenied" | "MicUnavailable" | "RecordingFailed" | "NetworkError" | "RhymeChanged" | "ListeningUnavailable";

/** Best outcome of one challenge. */
export interface ChallengeOutcome {
  bestAccuracy: number;
  correctWords: number;
  totalWords: number;
  attempts: number;
  passed: boolean;
  /** Finished together with the mascot after repeated difficulty (not by passing). */
  assisted: boolean;
  firstAccuracy: number;
}

export interface CatcherSessionState {
  rhyme: CatcherRhyme;
  phase: CatcherPhase;
  mic: MicState;
  attempts: number;
  lastResult: SingAttemptResult | null;
  lastBand: CatcherBand | null;
  outcomes: Record<number, ChallengeOutcome>;
  notice: CatcherNotice | null;
}

export const ATTEMPTS_BEFORE_GUIDED = 3;

export function challengeIndex(s: CatcherSessionState): number | null {
  return s.phase.kind === "approaching" || s.phase.kind === "challenge" ? s.phase.index : null;
}
export function currentChallenge(s: CatcherSessionState): CatcherChallenge | null {
  const i = challengeIndex(s);
  return i == null ? null : (s.rhyme.challenges[i] ?? null);
}
export function currentOutcome(s: CatcherSessionState): ChallengeOutcome | null {
  const i = challengeIndex(s);
  return i == null ? null : (s.outcomes[i] ?? null);
}
/** Repeated difficulty: offer finishing together instead of endless retries. */
export function offerGuidedFinish(s: CatcherSessionState): boolean {
  return s.attempts >= ATTEMPTS_BEFORE_GUIDED && currentOutcome(s)?.passed !== true;
}
export const isBeforeSinging = (s: CatcherSessionState) => ["intro", "learning", "learned"].includes(s.phase.kind);
export const isUnclear = (r: SingAttemptResult) => r.status === "UNCLEAR";

export function start(rhyme: CatcherRhyme): CatcherSessionState {
  return { rhyme, phase: { kind: "intro" }, mic: "IDLE", attempts: 0, lastResult: null, lastBand: null, outcomes: {}, notice: null };
}

/** Continues an interrupted session at challenge [index] with its saved outcomes (same blanks). */
export function resume(rhyme: CatcherRhyme, index: number, outcomes: Record<number, ChallengeOutcome>): CatcherSessionState {
  const kept: Record<number, ChallengeOutcome> = {};
  for (const [k, v] of Object.entries(outcomes)) {
    const i = Number(k);
    if (i >= 0 && i < rhyme.challenges.length) kept[i] = v;
  }
  const base: CatcherSessionState = { ...start(rhyme), outcomes: kept, phase: { kind: "learned" } };
  return goTo(base, Math.max(0, Math.min(index, rhyme.challenges.length)));
}

/** Fallback without the microphone: the child taps the missing words in order; scored by position. */
export function choiceResult(s: CatcherSessionState, picked: string[]): SingAttemptResult {
  const ch = currentChallenge(s);
  if (!ch) return { rhymeId: s.rhyme.rhymeId, status: "UNCLEAR", heardText: "", words: [], correct: 0, total: 0, accuracy: 0 };
  const expected = rangeIndices(ch.words).map((i) => s.rhyme.words[i]);
  const sung: SungWord[] = expected.map((w, i) => {
    const tapped = picked[i];
    return { expected: w.text, heard: tapped ?? null, matched: tapped != null && wordKey(tapped) === w.key };
  });
  const correct = sung.filter((w) => w.matched).length;
  const n = expected.length;
  return {
    rhymeId: s.rhyme.rhymeId,
    status: "SCORED",
    heardText: picked.join(" "),
    words: sung,
    correct,
    total: n,
    accuracy: n === 0 ? 0 : Math.floor((correct * 100 + Math.floor(n / 2)) / n),
  };
}

export const startLearning = (s: CatcherSessionState): CatcherSessionState => ({ ...s, phase: { kind: "learning" } });
export const finishLearning = (s: CatcherSessionState): CatcherSessionState => (s.phase.kind === "learning" ? { ...s, phase: { kind: "learned" } } : s);
/** "Let's sing together": first challenge (synced ones are reached by playing the narration). */
export const startSinging = (s: CatcherSessionState) => goTo(s, 0);

/** Narration reached the pause point of the challenge being approached. */
export function reachedPause(s: CatcherSessionState): CatcherSessionState {
  if (s.phase.kind !== "approaching") return s;
  return { ...s, phase: { kind: "challenge", index: s.phase.index }, mic: "READY" };
}

export const micRequesting = (s: CatcherSessionState): CatcherSessionState => ({ ...s, mic: "REQUESTING_PERMISSION", notice: null });
export const micListening = (s: CatcherSessionState): CatcherSessionState => ({ ...s, mic: "LISTENING", notice: null });
export const micProcessing = (s: CatcherSessionState): CatcherSessionState => ({ ...s, mic: "PROCESSING" });
export const micError = (s: CatcherSessionState, notice: CatcherNotice): CatcherSessionState => ({ ...s, mic: "ERROR", notice });
export const micReady = (s: CatcherSessionState): CatcherSessionState => ({ ...s, mic: "READY", notice: null });

/** A real score came back for the current challenge. */
export function onResult(s: CatcherSessionState, result: SingAttemptResult): CatcherSessionState {
  if (s.phase.kind !== "challenge") return s;
  const index = s.phase.index;
  if (isUnclear(result) || result.total === 0) {
    // Too little heard to judge: no score, no attempt used — just ask again.
    return { ...s, mic: "ERROR", notice: "Unclear", lastResult: null, lastBand: null };
  }
  const band = bandOf(result.accuracy);
  const attempts = s.attempts + 1;
  const previous = s.outcomes[index];
  const outcome: ChallengeOutcome = {
    bestAccuracy: Math.max(previous?.bestAccuracy ?? 0, result.accuracy),
    correctWords: Math.max(previous?.correctWords ?? 0, result.correct),
    totalWords: result.total,
    attempts,
    passed: bandPassed(band) || previous?.passed === true,
    assisted: false,
    firstAccuracy: previous?.firstAccuracy ?? result.accuracy,
  };
  return { ...s, mic: "RESULT", attempts, lastResult: result, lastBand: band, outcomes: { ...s.outcomes, [index]: outcome }, notice: null };
}

/** After repeated difficulty: finish this challenge together (kept as assisted, best real score kept). */
export function finishTogether(s: CatcherSessionState): CatcherSessionState {
  if (s.phase.kind !== "challenge") return s;
  const index = s.phase.index;
  const ch = s.rhyme.challenges[index];
  const previous = s.outcomes[index];
  const outcome: ChallengeOutcome = {
    bestAccuracy: previous?.bestAccuracy ?? 0,
    correctWords: previous?.correctWords ?? 0,
    totalWords: previous?.totalWords ?? challengeWordCount(ch),
    attempts: s.attempts,
    passed: false,
    assisted: true,
    firstAccuracy: previous?.firstAccuracy ?? 0,
  };
  return next({ ...s, outcomes: { ...s.outcomes, [index]: outcome } });
}

/** Try the current challenge again (after teaching). */
export const retry = (s: CatcherSessionState): CatcherSessionState => ({ ...s, mic: "READY", lastResult: null, lastBand: null, notice: null });

/** Moves on after a passed (or assisted) challenge. */
export function next(s: CatcherSessionState): CatcherSessionState {
  const index = challengeIndex(s);
  if (index == null) return s;
  const done = s.outcomes[index];
  if (!done || (!done.passed && !done.assisted)) return s;
  return goTo(s, index + 1);
}

function goTo(s: CatcherSessionState, index: number): CatcherSessionState {
  const base: CatcherSessionState = { ...s, attempts: 0, lastResult: null, lastBand: null, notice: null };
  // After the last challenge, the rest of the rhyme plays only if the narration was actually paused mid-way.
  const cur = currentChallenge(s);
  const leftPausedAudio = cur != null && challengeSynced(cur) && s.rhyme.audioUrl != null;
  const ch = s.rhyme.challenges[index];
  if (!ch) return { ...base, phase: leftPausedAudio ? { kind: "finale" } : { kind: "completed" }, mic: "IDLE" };
  return challengeSynced(ch) && s.rhyme.audioUrl != null
    ? { ...base, phase: { kind: "approaching", index }, mic: "IDLE" }
    : { ...base, phase: { kind: "challenge", index }, mic: "READY" };
}

export const finishFinale = (s: CatcherSessionState): CatcherSessionState => (s.phase.kind === "finale" ? { ...s, phase: { kind: "completed" } } : s);

export interface SessionSummary {
  score: number;
  correctWords: number;
  totalWords: number;
  challengesCompleted: number;
  challengesPassed: number;
  challengeCount: number;
  improvedChallenges: number;
  excellentChallenges: number;
  assistedChallenges: number;
}

/** Overall performance across all challenges (each challenge's best real score). */
export function summary(s: CatcherSessionState): SessionSummary {
  const outcomes = s.rhyme.challenges.map((_, i) => s.outcomes[i]).filter((o): o is ChallengeOutcome => o != null);
  const sum = (f: (o: ChallengeOutcome) => number) => outcomes.reduce((a, o) => a + f(o), 0);
  return {
    score: outcomes.length === 0 ? 0 : Math.round(sum((o) => o.bestAccuracy) / outcomes.length),
    correctWords: sum((o) => o.correctWords),
    totalWords: sum((o) => o.totalWords),
    challengesCompleted: outcomes.filter((o) => o.passed || o.assisted).length,
    challengesPassed: outcomes.filter((o) => o.passed).length,
    challengeCount: s.rhyme.challenges.length,
    improvedChallenges: outcomes.filter((o) => o.bestAccuracy > o.firstAccuracy).length,
    excellentChallenges: outcomes.filter((o) => o.passed && o.bestAccuracy >= 90).length,
    assistedChallenges: outcomes.filter((o) => o.assisted).length,
  };
}

/** The game's own star rating of a finished rhyme (finishing always earns a star). */
export function catcherStars(score: number): number {
  if (score >= 90) return 3;
  if (score >= PASS_ACCURACY) return 2;
  return 1;
}

/** Level key reported to the shared reward service (same as mobile). */
export const catcherLevelKey = (rhymeId: number) => `rhyme-${rhymeId}`;
