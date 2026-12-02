/**
 * Device-local Rhymes Catcher records — port of mobile `RhymeCatcherProgress.kt`. Stars/coins balances are NOT kept
 * here: they come from the shared Tamixa reward service. Server level results (`getLevelResults`) are merged in for
 * display so progress made on another device still shows.
 */
import type { GameLevelResult } from "../../../kid/rewards";
import { createStoredStore } from "../../../kid/storage";
import { logger } from "../../../lib/logger";
import { catcherLevelKey, catcherStars, type ChallengeOutcome, type SessionSummary } from "./engine";

export interface RhymeCatcherRecord {
  rhymeId: number;
  bestScore: number;
  stars: number;
  timesCompleted: number;
  lastScore: number;
  bestWordsCaught: number;
}

/** A resumable session: same rhyme, same lyrics version, same blanks, next challenge and outcomes so far. */
export interface ActiveCatcherSession {
  rhymeId: number;
  lyricsVersion: number;
  seed: number;
  blankLines: number[];
  challengeIndex: number;
  outcomes: Record<number, ChallengeOutcome>;
}

export interface RhymeCatcherProgress {
  records: Record<string, RhymeCatcherRecord>;
  active: ActiveCatcherSession | null;
  /** Lines that were blanks in the last session of each rhyme, so the next session picks others. */
  lastBlankLines: Record<string, number[]>;
}

export interface CatcherResult {
  stars: number;
  personalBest: number;
  /** True when this run beat an earlier best (first runs set a best but do not "beat" one). */
  beatPersonalBest: boolean;
}

export const emptyProgress = (): RhymeCatcherProgress => ({ records: {}, active: null, lastBlankLines: {} });

const num = (v: unknown, d = 0) => (typeof v === "number" && Number.isFinite(v) ? v : d);
const isObj = (v: unknown): v is Record<string, unknown> => typeof v === "object" && v !== null && !Array.isArray(v);

/** Tolerant decode (old / partial / corrupt data → defaults; unknown fields such as old local coins ignored). */
export function decodeProgress(raw: unknown): RhymeCatcherProgress {
  let v: unknown = raw;
  if (typeof v === "string") {
    if (v.trim() === "") return emptyProgress();
    try {
      v = JSON.parse(v);
    } catch {
      return emptyProgress();
    }
  }
  if (!isObj(v)) return emptyProgress();
  const records: Record<string, RhymeCatcherRecord> = {};
  if (isObj(v.records)) {
    for (const [k, r] of Object.entries(v.records)) {
      if (!isObj(r)) continue;
      const rhymeId = num(r.rhymeId, Number(k));
      if (!Number.isFinite(rhymeId)) continue;
      records[String(rhymeId)] = {
        rhymeId,
        bestScore: num(r.bestScore),
        stars: num(r.stars),
        timesCompleted: num(r.timesCompleted),
        lastScore: num(r.lastScore),
        bestWordsCaught: num(r.bestWordsCaught),
      };
    }
  }
  const lastBlankLines: Record<string, number[]> = {};
  if (isObj(v.lastBlankLines)) {
    for (const [k, l] of Object.entries(v.lastBlankLines)) if (Array.isArray(l)) lastBlankLines[k] = l.filter((x): x is number => typeof x === "number");
  }
  let active: ActiveCatcherSession | null = null;
  const a = v.active;
  if (isObj(a) && typeof a.rhymeId === "number") {
    active = {
      rhymeId: a.rhymeId,
      lyricsVersion: num(a.lyricsVersion, 1),
      seed: num(a.seed),
      blankLines: Array.isArray(a.blankLines) ? a.blankLines.filter((x): x is number => typeof x === "number") : [],
      challengeIndex: num(a.challengeIndex),
      outcomes: isObj(a.outcomes) ? (a.outcomes as Record<number, ChallengeOutcome>) : {},
    };
  }
  return { records, active, lastBlankLines };
}

export const recordFor = (p: RhymeCatcherProgress, rhymeId: number): RhymeCatcherRecord | null => p.records[String(rhymeId)] ?? null;

/** Saves a finished rhyme against its original id and returns this play's result. */
export function applyCompletion(progress: RhymeCatcherProgress, rhymeId: number, s: SessionSummary): { progress: RhymeCatcherProgress; result: CatcherResult } {
  const old = recordFor(progress, rhymeId);
  const beat = old != null && old.timesCompleted > 0 && s.score > old.bestScore;
  const stars = catcherStars(s.score);
  const record: RhymeCatcherRecord = {
    rhymeId,
    bestScore: Math.max(old?.bestScore ?? 0, s.score),
    stars: Math.max(old?.stars ?? 0, stars),
    timesCompleted: (old?.timesCompleted ?? 0) + 1,
    lastScore: s.score,
    bestWordsCaught: Math.max(old?.bestWordsCaught ?? 0, s.correctWords),
  };
  return {
    progress: {
      ...progress,
      records: { ...progress.records, [String(rhymeId)]: record },
      active: progress.active && progress.active.rhymeId !== rhymeId ? progress.active : null,
    },
    result: { stars, personalBest: record.bestScore, beatPersonalBest: beat },
  };
}

export function withActive(p: RhymeCatcherProgress, session: ActiveCatcherSession): RhymeCatcherProgress {
  return { ...p, active: session, lastBlankLines: { ...p.lastBlankLines, [String(session.rhymeId)]: session.blankLines } };
}

export function withoutActive(p: RhymeCatcherProgress, rhymeId: number): RhymeCatcherProgress {
  return p.active?.rhymeId === rhymeId ? { ...p, active: null } : p;
}

/** What a rhyme card shows: local record merged with the server's best stars for "rhyme-<id>". */
export interface CardProgress {
  done: boolean;
  stars: number;
  bestScore: number | null;
}

export function cardProgress(record: RhymeCatcherRecord | null, server: GameLevelResult | undefined): CardProgress {
  const localDone = (record?.timesCompleted ?? 0) > 0;
  const serverDone = (server?.completions ?? 0) > 0;
  return {
    done: localDone || serverDone,
    stars: Math.max(record?.stars ?? 0, server?.bestStars ?? 0),
    bestScore: localDone && record ? record.bestScore : null,
  };
}

export function serverResultsByRhyme(results: GameLevelResult[]): Map<number, GameLevelResult> {
  const m = new Map<number, GameLevelResult>();
  for (const r of results) {
    const match = /^rhyme-(\d+)$/.exec(r.levelKey);
    if (match) m.set(Number(match[1]), r);
  }
  return m;
}

export { catcherLevelKey };

// ------------------------------------------------------------------------------------------ store

const STORE_KEY = "rhymeCatcher.progress";
export const catcherProgressStore = createStoredStore<RhymeCatcherProgress>(STORE_KEY, emptyProgress());
/** Normalizes whatever was saved before (old shape, corrupt text) once at start-up. */
function normalizeStoredProgress(): void {
  const raw: unknown = catcherProgressStore.get();
  const normalized = decodeProgress(raw);
  if (JSON.stringify(normalized) !== JSON.stringify(raw)) {
    logger.info("rhyme-catcher", "progress normalized");
    catcherProgressStore.set(normalized);
  }
}
normalizeStoredProgress();

export function recordCompletion(rhymeId: number, s: SessionSummary): CatcherResult {
  let out: CatcherResult = { stars: catcherStars(s.score), personalBest: s.score, beatPersonalBest: false };
  catcherProgressStore.set((p) => {
    const r = applyCompletion(p, rhymeId, s);
    out = r.result;
    return r.progress;
  });
  return out;
}

export function saveActive(session: ActiveCatcherSession): void {
  catcherProgressStore.set((p) => withActive(p, session));
}

export function clearActive(rhymeId: number): void {
  catcherProgressStore.set((p) => withoutActive(p, rhymeId));
}
