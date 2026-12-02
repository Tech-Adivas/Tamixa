/**
 * Device-local Word Detective state — port of mobile `WordDetectiveProgress.kt`: last chosen language (a convenience),
 * best stars per level and the Discovery Album. Stars / coins balances live in the shared Tamixa reward service.
 */
import { createStoredStore, useStore, type StoredStore } from "../../../kid/storage";
import type { DetectiveCategory, DetectiveLanguage } from "./model";

/** One discovered word in the Discovery Album (a learning collection, not a reward wallet). */
export interface AlbumEntry {
  readonly wordId: string;
  readonly language: string;
  readonly categoryId: string;
  /** Epoch millis of the first discovery. */
  readonly firstFoundAt: number;
  readonly timesFound: number;
}

export interface WordDetectiveProgress {
  readonly lastLanguage: string | null;
  /** "lang:category" → level → best stars. */
  readonly levels: Readonly<Record<string, Readonly<Record<number, number>>>>;
  /** "lang:wordId" → entry. */
  readonly album: Readonly<Record<string, AlbumEntry>>;
}

export const emptyDetectiveProgress = (): WordDetectiveProgress => ({ lastLanguage: null, levels: {}, album: {} });

export const progressKey = (language: DetectiveLanguage, categoryId: string) => `${language}:${categoryId}`;
export const albumKey = (language: DetectiveLanguage, wordId: string) => `${language}:${wordId}`;

export const levelStars = (p: WordDetectiveProgress, language: DetectiveLanguage, categoryId: string, level: number): number =>
  p.levels[progressKey(language, categoryId)]?.[level] ?? 0;

export const completedLevels = (p: WordDetectiveProgress, language: DetectiveLanguage, categoryId: string): number =>
  Object.values(p.levels[progressKey(language, categoryId)] ?? {}).filter((s) => s > 0).length;

/** Level 1 is open; each finished level opens the next. */
export const isLevelUnlocked = (p: WordDetectiveProgress, language: DetectiveLanguage, categoryId: string, level: number): boolean =>
  level === 1 || levelStars(p, language, categoryId, level - 1) > 0 || levelStars(p, language, categoryId, level) > 0;

/** The first three worlds are open; each further world opens after two levels of the previous one. */
export const isCategoryUnlocked = (p: WordDetectiveProgress, language: DetectiveLanguage, index: number, categories: readonly DetectiveCategory[]): boolean =>
  index < 3 || completedLevels(p, language, categories[index - 1].id) >= 2;

export const albumFor = (p: WordDetectiveProgress, language: DetectiveLanguage): AlbumEntry[] =>
  Object.values(p.album)
    .filter((e) => e.language === language)
    .sort((a, b) => b.firstFoundAt - a.firstFoundAt);

// ---------- pure updates ----------

export const withLanguage = (p: WordDetectiveProgress, language: DetectiveLanguage): WordDetectiveProgress => ({ ...p, lastLanguage: language });

/** A word was discovered: add it to the album (or count another discovery). */
export function withDiscovered(p: WordDetectiveProgress, language: DetectiveLanguage, categoryId: string, wordId: string, now: number): WordDetectiveProgress {
  const k = albumKey(language, wordId);
  const old = p.album[k];
  const entry: AlbumEntry = old ? { ...old, timesFound: old.timesFound + 1 } : { wordId, language, categoryId, firstFoundAt: now, timesFound: 1 };
  return { ...p, album: { ...p.album, [k]: entry } };
}

/** Keeps the best stars of a finished level. */
export function withLevelCompleted(p: WordDetectiveProgress, language: DetectiveLanguage, categoryId: string, level: number, stars: number): WordDetectiveProgress {
  const k = progressKey(language, categoryId);
  const levels = p.levels[k] ?? {};
  return { ...p, levels: { ...p.levels, [k]: { ...levels, [level]: Math.max(levels[level] ?? 0, stars) } } };
}

/** Merges level results the shared reward service knows (other devices of the family). Keys "lang:category:level". */
export function withServerLevels(p: WordDetectiveProgress, levelKeys: ReadonlyMap<string, number>): WordDetectiveProgress {
  let levels = p.levels;
  for (const [key, stars] of levelKeys) {
    const parts = key.split(":");
    const level = parts.length === 3 && /^\d+$/.test(parts[2]) ? Number(parts[2]) : null;
    if (level === null || stars <= 0) continue;
    const k = `${parts[0]}:${parts[1]}`;
    const m = levels[k] ?? {};
    if ((m[level] ?? 0) < stars) levels = { ...levels, [k]: { ...m, [level]: stars } };
  }
  return levels === p.levels ? p : { ...p, levels };
}

/** Unknown / corrupt data gives empty progress (never crashes the game). */
export function sanitizeProgress(raw: unknown): WordDetectiveProgress {
  if (!raw || typeof raw !== "object") return emptyDetectiveProgress();
  const r = raw as Partial<WordDetectiveProgress>;
  return {
    lastLanguage: typeof r.lastLanguage === "string" ? r.lastLanguage : null,
    levels: r.levels && typeof r.levels === "object" ? r.levels : {},
    album: r.album && typeof r.album === "object" ? r.album : {},
  };
}

// ---------- store ----------

export type DetectiveProgressStore = StoredStore<WordDetectiveProgress>;

/** A progress store under [key] (tests use their own key). */
export function createDetectiveProgressStore(key = "wordDetective.progress"): DetectiveProgressStore {
  const store = createStoredStore<WordDetectiveProgress>(key, emptyDetectiveProgress());
  const clean = sanitizeProgress(store.get());
  if (clean !== store.get()) store.set(clean);
  return store;
}

export const detectiveProgressStore = createDetectiveProgressStore();

export const useDetectiveProgress = (): WordDetectiveProgress => useStore(detectiveProgressStore);
