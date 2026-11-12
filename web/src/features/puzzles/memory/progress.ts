/** Device-local Memory Match progress — port of mobile `MemoryProgress.kt` (same "v1|s1|..." encoding). */
import { createStoredStore } from "../../../kid/storage";
import { calculateStars } from "./engine";
import { MemoryLevels, type MemoryLevel } from "./levels";

/** Best result for one level. */
export interface MemoryLevelResult {
  readonly stars: number;
  readonly bestMoves: number;
  readonly bestTimeMs: number;
}

/** Completed levels with their best results, plus the sound setting. */
export interface MemoryMatchProgress {
  readonly results: ReadonlyMap<number, MemoryLevelResult>;
  readonly soundOn: boolean;
}

export const emptyMemoryProgress = (): MemoryMatchProgress => ({ results: new Map(), soundOn: true });

export const completedCount = (p: MemoryMatchProgress): number => p.results.size;
export const totalStars = (p: MemoryMatchProgress): number => [...p.results.values()].reduce((s, r) => s + r.stars, 0);

/** Level 1 is always open; finishing a level opens the next one. */
export function highestUnlocked(p: MemoryMatchProgress): number {
  const max = p.results.size === 0 ? 0 : Math.max(...p.results.keys());
  return Math.min(max + 1, MemoryLevels.count);
}
export const isUnlocked = (p: MemoryMatchProgress, level: number): boolean => (level >= 1 && level <= highestUnlocked(p)) || p.results.has(level);
export const isLevelCompleted = (p: MemoryMatchProgress, level: number): boolean => p.results.has(level);
export const resultFor = (p: MemoryMatchProgress, level: number): MemoryLevelResult | null => p.results.get(level) ?? null;

/** Records a finish, keeping the best of old and new (stars up, moves / time down). Unlocks the next level. */
export function withResult(p: MemoryMatchProgress, level: number, stars: number, moves: number, timeMs: number): MemoryMatchProgress {
  const next: MemoryLevelResult = { stars: Math.max(1, Math.min(3, stars)), bestMoves: Math.max(moves, 0), bestTimeMs: Math.max(timeMs, 0) };
  const old = p.results.get(level);
  const best = old ? { stars: Math.max(old.stars, next.stars), bestMoves: Math.min(old.bestMoves, next.bestMoves), bestTimeMs: Math.min(old.bestTimeMs, next.bestTimeMs) } : next;
  const results = new Map(p.results);
  results.set(level, best);
  return { ...p, results };
}

/** "v1|s1|level:stars:moves:timeMs,..." — tiny and forward-compatible. */
export function encodeMemoryProgress(p: MemoryMatchProgress): string {
  return (
    `v1|s${p.soundOn ? 1 : 0}|` +
    [...p.results.entries()]
      .sort((a, b) => a[0] - b[0])
      .map(([n, r]) => `${n}:${r.stars}:${r.bestMoves}:${r.bestTimeMs}`)
      .join(",")
  );
}

const toInt = (s: string | undefined): number | null => (s !== undefined && /^[+-]?\d+$/.test(s) ? Number.parseInt(s, 10) : null);

/** Unknown / corrupt data gives empty progress (never crashes the game). */
export function decodeMemoryProgress(raw: string): MemoryMatchProgress {
  if (typeof raw !== "string") return emptyMemoryProgress();
  const parts = raw.split("|");
  if (parts.length !== 3 || parts[0] !== "v1") return emptyMemoryProgress();
  const results = new Map<number, MemoryLevelResult>();
  for (const row of parts[2].split(",")) {
    const f = row.split(":").map((x) => x.trim());
    const [level, stars, moves, time] = [toInt(f[0]), toInt(f[1]), toInt(f[2]), toInt(f[3])];
    if (f.length !== 4 || level === null || stars === null || moves === null || time === null) continue;
    if (level < 1 || level > MemoryLevels.count || stars < 1 || stars > 3) continue;
    results.set(level, { stars, bestMoves: Math.max(moves, 0), bestTimeMs: Math.max(time, 0) });
  }
  return { results, soundOn: parts[1] !== "s0" };
}

/**
 * Best stars the shared reward service knows (other devices of the family) merged in for display and unlocking.
 * Moves / time of server-only levels are unknown (0); nothing is written back.
 */
export function mergeServerStars(p: MemoryMatchProgress, server: ReadonlyMap<number, number>): MemoryMatchProgress {
  let results: Map<number, MemoryLevelResult> | null = null;
  for (const [level, s] of server) {
    if (level < 1 || level > MemoryLevels.count || s < 1) continue;
    const old = p.results.get(level);
    if (old && old.stars >= s) continue;
    results ??= new Map(p.results);
    results.set(level, old ? { ...old, stars: Math.min(3, s) } : { stars: Math.min(3, s), bestMoves: 0, bestTimeMs: 0 });
  }
  return results ? { ...p, results } : p;
}

/** Encoded progress in localStorage (same format as the app's preferences). */
export const memoryProgressStore = createStoredStore<string>("puzzles.memory.progress", "");

export const loadMemoryProgress = (): MemoryMatchProgress => decodeMemoryProgress(memoryProgressStore.get());

/** Records a finished level (unlocking the next one) and returns the stars earned this time. */
export function recordMemoryCompletion(level: MemoryLevel, moves: number, timeMs: number): number {
  const stars = calculateStars(level, moves);
  memoryProgressStore.set(encodeMemoryProgress(withResult(loadMemoryProgress(), level.number, stars, moves, timeMs)));
  return stars;
}

export function setMemorySoundOn(on: boolean): void {
  memoryProgressStore.set(encodeMemoryProgress({ ...loadMemoryProgress(), soundOn: on }));
}
