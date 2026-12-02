/** Device-local Tangram progress — port of mobile `TangramProgress.kt` (same "v1|..." encoding). */
import { createStoredStore } from "../../../kid/storage";
import { stars as starsFor } from "./engine";
import { TangramLevels } from "./model";

/** Best result for one level. */
export interface TangramLevelResult {
  readonly stars: number;
  readonly bestMoves: number;
  readonly fewestHintSteps: number;
}

export type TangramProgress = ReadonlyMap<number, TangramLevelResult>;

export const emptyTangramProgress = (): TangramProgress => new Map();

export const completedCount = (p: TangramProgress): number => p.size;
export const totalStars = (p: TangramProgress): number => [...p.values()].reduce((s, r) => s + r.stars, 0);

/** Level 1 is always open; finishing a level opens the next one. */
export function highestUnlocked(p: TangramProgress): number {
  const max = p.size === 0 ? 0 : Math.max(...p.keys());
  return Math.min(max + 1, TangramLevels.count);
}

export const isUnlocked = (p: TangramProgress, level: number): boolean => (level >= 1 && level <= highestUnlocked(p)) || p.has(level);

/** Keeps the best of the old and new result (stars up, moves / hints down). */
export function withResult(p: TangramProgress, level: number, moves: number, hintSteps: number): TangramProgress {
  const next: TangramLevelResult = { stars: starsFor(hintSteps), bestMoves: moves, fewestHintSteps: hintSteps };
  const old = p.get(level);
  const best = old
    ? { stars: Math.max(old.stars, next.stars), bestMoves: Math.min(old.bestMoves, next.bestMoves), fewestHintSteps: Math.min(old.fewestHintSteps, next.fewestHintSteps) }
    : next;
  const m = new Map(p);
  m.set(level, best);
  return m;
}

/** "v1|level:stars:moves:hints,..." — tiny and forward-compatible. */
export function encodeTangramProgress(p: TangramProgress): string {
  return (
    "v1|" +
    [...p.entries()]
      .sort((a, b) => a[0] - b[0])
      .map(([n, r]) => `${n}:${r.stars}:${r.bestMoves}:${r.fewestHintSteps}`)
      .join(",")
  );
}

const toInt = (s: string): number | null => (/^-?\d+$/.test(s.trim()) ? Number.parseInt(s.trim(), 10) : null);

/** Unknown / corrupt data gives empty progress (never crashes the game). */
export function decodeTangramProgress(raw: string): TangramProgress {
  if (typeof raw !== "string" || !raw.startsWith("v1|")) return new Map();
  const m = new Map<number, TangramLevelResult>();
  for (const row of raw.substring(3).split(",")) {
    const f = row
      .split(":")
      .map(toInt)
      .filter((n): n is number => n !== null);
    if (f.length !== 4 || f[0] < 1 || f[0] > TangramLevels.count || f[1] < 1 || f[1] > 3) continue;
    m.set(f[0], { stars: f[1], bestMoves: Math.max(f[2], 0), fewestHintSteps: Math.max(f[3], 0) });
  }
  return m;
}

/**
 * Best stars the shared reward service knows (other devices of the family) merged into the local progress for display
 * and unlocking. Moves / hints of server-only levels are unknown (0); nothing is written back.
 */
export function mergeServerStars(p: TangramProgress, server: ReadonlyMap<number, number>): TangramProgress {
  let m: Map<number, TangramLevelResult> | null = null;
  for (const [level, s] of server) {
    if (level < 1 || level > TangramLevels.count || s < 1) continue;
    const old = p.get(level);
    if (old && old.stars >= s) continue;
    m ??= new Map(p);
    m.set(level, old ? { ...old, stars: Math.min(3, s) } : { stars: Math.min(3, s), bestMoves: 0, fewestHintSteps: 0 });
  }
  return m ?? p;
}

/** Encoded progress in localStorage (same format as the app's preferences). */
export const tangramProgressStore = createStoredStore<string>("puzzles.tangram.progress", "");

export const loadTangramProgress = (): TangramProgress => decodeTangramProgress(tangramProgressStore.get());

/** Records a finished level and returns the stars earned this time. */
export function recordTangramCompletion(level: number, moves: number, hintSteps: number): number {
  const updated = withResult(loadTangramProgress(), level, moves, hintSteps);
  tangramProgressStore.set(encodeTangramProgress(updated));
  return starsFor(hintSteps);
}
