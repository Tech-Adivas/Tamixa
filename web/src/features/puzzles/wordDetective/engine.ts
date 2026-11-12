/** Pure Word Detective rules — port of mobile `WordDetectiveEngine.kt` (DetectiveLevels + DetectiveEngine). */
import { javaHashCode, kotlinRandom, shuffled } from "../shared/random";
import { CATEGORIES } from "./catalog";
import { generatePuzzle, type TokenisedWord } from "./generator";
import {
  DirectionSets,
  cellKey,
  languageOrdinal,
  sameCell,
  wordIn,
  type Cell,
  type DetectiveCategory,
  type DetectiveLanguage,
  type DetectiveMode,
  type DetectiveSession,
  type LevelConfig,
  type PlacedWord,
  type Puzzle,
  type SelectionResult,
} from "./model";
import { tokenizerFor } from "./tokenizer";

export const findCategory = (id: string): DetectiveCategory | null => CATEGORIES.find((c) => c.id === id) ?? null;

const cfg = (level: number, size: number, wordCount: number, directions: LevelConfig["directions"], maxWordTiles: number, hints: number): LevelConfig => ({
  level,
  size,
  wordCount,
  directions,
  maxWordTiles,
  hints,
});

/**
 * 12 levels per category and language. Difficulty grows on several axes, not just grid size: longer words,
 * more words, diagonals, then backwards words, and fewer hints.
 */
export const DetectiveLevels = {
  COUNT: 12,

  config(level: number): LevelConfig {
    const { FORWARD, WITH_DIAGONAL, ALL_FORWARD, ALL } = DirectionSets;
    switch (Math.min(Math.max(level, 1), 12)) {
      case 1: return cfg(1, 4, 3, FORWARD, 4, 3);
      case 2: return cfg(2, 4, 3, WITH_DIAGONAL, 4, 3);
      case 3: return cfg(3, 5, 4, FORWARD, 4, 3);
      case 4: return cfg(4, 5, 4, FORWARD, 5, 3);
      case 5: return cfg(5, 6, 5, WITH_DIAGONAL, 5, 2);
      case 6: return cfg(6, 6, 5, ALL_FORWARD, 6, 2);
      case 7: return cfg(7, 6, 6, ALL_FORWARD, 6, 2);
      case 8: return cfg(8, 7, 6, ALL_FORWARD, 7, 2);
      case 9: return cfg(9, 7, 7, ALL, 7, 2);
      case 10: return cfg(10, 7, 7, ALL, 7, 1);
      case 11: return cfg(11, 8, 8, ALL, 8, 1);
      default: return cfg(12, 8, 9, ALL, 8, 1);
    }
  },

  /**
   * Words for a level, from this category only and in the session language. Early levels prefer short, simple words;
   * later ones mix in longer words. Deterministic per (category, language, level, round).
   */
  pickWords(category: DetectiveCategory, language: DetectiveLanguage, level: number, round: number): TokenisedWord[] {
    const c = DetectiveLevels.config(level);
    const tokenizer = tokenizerFor(language);
    const usable: TokenisedWord[] = [];
    for (const w of category.words) {
      const t = tokenizer.tokens(wordIn(language, w));
      if (t && t.length >= 2 && t.length <= c.maxWordTiles) usable.push([w, t]);
    }
    const random = kotlinRandom(DetectiveLevels.seed(category.id, language, level, round));
    const byLength = usable.slice().sort((a, b) => a[1].length - b[1].length);
    // Early levels draw from the shortest half; later levels from everything.
    const pool = level <= 4 ? byLength.slice(0, Math.max(c.wordCount + 2, Math.trunc(byLength.length / 2))) : byLength;
    const picked: TokenisedWord[] = [];
    for (const candidate of shuffled(pool, random)) {
      if (picked.length === c.wordCount) break;
      // Never two words where one hides inside the other: the shorter one would be findable twice.
      if (!picked.some((p) => DetectiveLevels.overlaps(p[1], candidate[1]))) picked.push(candidate);
    }
    return picked;
  },

  /** True when one tile run appears inside the other, forwards or backwards. */
  overlaps(a: readonly string[], b: readonly string[]): boolean {
    const [short, long] = a.length <= b.length ? [a, b] : [b, a];
    return containsRun(long, short) || containsRun(long, short.slice().reverse());
  },

  /** Kotlin Int arithmetic: (hash * 31 + ordinal) * 131 + level * 17 + round, wrapping at 32 bits. */
  seed(categoryId: string, language: DetectiveLanguage, level: number, round: number): number {
    const a = (Math.imul(javaHashCode(categoryId), 31) + languageOrdinal(language)) | 0;
    return (Math.imul(a, 131) + Math.imul(level, 17) + round) | 0;
  },

  /** Generates a valid puzzle, dropping a word if a grid can't fit them all. Null only if nothing fits. */
  puzzle(category: DetectiveCategory, language: DetectiveLanguage, level: number, round: number): Puzzle | null {
    const c = DetectiveLevels.config(level);
    let words = DetectiveLevels.pickWords(category, language, level, round);
    const random = kotlinRandom((DetectiveLevels.seed(category.id, language, level, round) + 7) | 0);
    const fillers = tokenizerFor(language).fillers;
    while (words.length > 0) {
      const p = generatePuzzle(words, c.size, c.directions, fillers, random);
      if (p) return p;
      words = words.slice(0, -1);
    }
    return null;
  },
};

function containsRun(words: readonly string[], run: readonly string[]): boolean {
  if (run.length === 0) return false;
  for (let start = 0; start <= words.length - run.length; start++) {
    if (run.every((t, i) => words[start + i] === t)) return true;
  }
  return false;
}

// ---------- session helpers ----------

export const remainingTargets = (s: DetectiveSession): PlacedWord[] => s.puzzle.placed.filter((p) => !s.foundIds.includes(p.word.id));
export const isCompleted = (s: DetectiveSession): boolean => remainingTargets(s).length === 0;
/** Mystery / AI modes present one target at a time (in board order). */
export const currentMystery = (s: DetectiveSession): PlacedWord | null => remainingTargets(s)[0] ?? null;
export const isFoundCell = (s: DetectiveSession, c: Cell): boolean => s.puzzle.placed.some((p) => s.foundIds.includes(p.word.id) && p.cells.some((x) => sameCell(x, c)));

const sameCellSet = (a: readonly Cell[], b: readonly Cell[]): boolean => {
  if (a.length !== b.length) return false;
  const keys = new Set(a.map(cellKey));
  return keys.size === new Set(b.map(cellKey)).size && b.every((c) => keys.has(cellKey(c)));
};

export const DetectiveEngine = {
  start(language: DetectiveLanguage, mode: DetectiveMode, category: DetectiveCategory, level: number, round = 0): DetectiveSession | null {
    const puzzle = DetectiveLevels.puzzle(category, language, level, round);
    if (!puzzle) return null;
    const config = DetectiveLevels.config(level);
    return { language, mode, category, config, puzzle, foundIds: [], hintsLeft: config.hints, hintsUsed: 0, misses: 0, hintCell: null };
  },

  /** Checks the straight line [cells]; a word counts when the line is exactly its cells (either direction). */
  select(s: DetectiveSession, cells: readonly Cell[]): [DetectiveSession, SelectionResult] {
    if (cells.length < 2) return [s, { kind: "NoMatch" }];
    const hit = s.puzzle.placed.find((p) => sameCellSet(p.cells, cells));
    if (!hit) return [{ ...s, misses: s.misses + 1 }, { kind: "NoMatch" }];
    if (s.foundIds.includes(hit.word.id)) return [s, { kind: "AlreadyFound", placed: hit }];
    const remaining = remainingTargets(s);
    const hint = s.hintCell && remaining.some((p) => p.word.id !== hit.word.id && sameCell(p.cells[0], s.hintCell as Cell)) ? s.hintCell : null;
    return [{ ...s, foundIds: [...s.foundIds, hit.word.id], hintCell: hint }, { kind: "Found", placed: hit }];
  },

  /** Lights up the first tile of the next word to find. */
  hint(s: DetectiveSession): DetectiveSession {
    if (s.hintsLeft <= 0 || isCompleted(s) || s.hintCell !== null) return s;
    const target = currentMystery(s);
    if (!target) return s;
    return { ...s, hintsLeft: s.hintsLeft - 1, hintsUsed: s.hintsUsed + 1, hintCell: target.cells[0] };
  },

  /** 3 stars without hints and few misses; finishing always earns at least one. */
  stars(s: DetectiveSession): number {
    const n = s.puzzle.placed.length;
    if (s.hintsUsed === 0 && s.misses <= n) return 3;
    if (s.hintsUsed <= 1 && s.misses <= n * 3) return 2;
    return 1;
  },
};

/** Reward level key of the shared service: "<lang>:<category>:<level>". */
export const detectiveLevelKey = (language: DetectiveLanguage, categoryId: string, level: number): string => `${language}:${categoryId}:${level}`;
