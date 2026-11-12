/**
 * Word Detective data types — web port of mobile `game/worddetective` (DetectiveWord / DetectiveCategory from
 * WordDetectiveCatalog.kt, Cell / Direction / PlacedWord / Puzzle from PuzzleGenerator.kt, DetectiveLanguage from
 * WordTokenizer.kt and DetectiveMode / LevelConfig / DetectiveSession / SelectionResult from WordDetectiveEngine.kt).
 */

/** One vocabulary item. English and Tamil are separate puzzle words; a session uses only one language. */
export interface DetectiveWord {
  /** Stable lowercase slug, unique across the whole catalogue, e.g. "cat". */
  readonly id: string;
  /** The picture. */
  readonly emoji: string;
  readonly en: string;
  readonly ta: string;
  readonly descEn: string;
  readonly descTa: string;
  readonly factEn: string;
  readonly factTa: string;
  /** Riddle that does NOT contain the word. */
  readonly clueEn: string;
  readonly clueTa: string;
}

export interface DetectiveCategory {
  readonly id: string;
  readonly emoji: string;
  readonly nameEn: string;
  readonly nameTa: string;
  readonly words: readonly DetectiveWord[];
}

export interface Cell {
  readonly row: number;
  readonly col: number;
}

export const cell = (row: number, col: number): Cell => ({ row, col });
export const sameCell = (a: Cell, b: Cell): boolean => a.row === b.row && a.col === b.col;
export const cellKey = (c: Cell): string => `${c.row},${c.col}`;

/** Directions a word may run. The last four read backwards (advanced levels only). */
export interface Direction {
  readonly name: "Right" | "Down" | "DownRight" | "UpRight" | "Left" | "Up" | "UpLeft" | "DownLeft";
  readonly ordinal: number;
  readonly dr: number;
  readonly dc: number;
}

const dir = (name: Direction["name"], ordinal: number, dr: number, dc: number): Direction => ({ name, ordinal, dr, dc });

export const Directions = {
  Right: dir("Right", 0, 0, 1),
  Down: dir("Down", 1, 1, 0),
  DownRight: dir("DownRight", 2, 1, 1),
  UpRight: dir("UpRight", 3, -1, 1),
  Left: dir("Left", 4, 0, -1),
  Up: dir("Up", 5, -1, 0),
  UpLeft: dir("UpLeft", 6, -1, -1),
  DownLeft: dir("DownLeft", 7, 1, -1),
} as const;

/** All directions in declaration order (Kotlin `Direction.entries`). */
export const DIRECTION_ENTRIES: readonly Direction[] = [
  Directions.Right,
  Directions.Down,
  Directions.DownRight,
  Directions.UpRight,
  Directions.Left,
  Directions.Up,
  Directions.UpLeft,
  Directions.DownLeft,
];

export const DirectionSets = {
  FORWARD: [Directions.Right, Directions.Down] as readonly Direction[],
  WITH_DIAGONAL: [Directions.Right, Directions.Down, Directions.DownRight] as readonly Direction[],
  ALL_FORWARD: [Directions.Right, Directions.Down, Directions.DownRight, Directions.UpRight] as readonly Direction[],
  ALL: DIRECTION_ENTRIES,
};

/** A target word and the exact cells where it was placed. */
export interface PlacedWord {
  readonly word: DetectiveWord;
  readonly tokens: readonly string[];
  readonly cells: readonly Cell[];
  readonly direction: Direction;
}

export interface Puzzle {
  readonly size: number;
  readonly grid: readonly (readonly string[])[];
  readonly placed: readonly PlacedWord[];
}

export const tileAt = (p: Puzzle, c: Cell): string => p.grid[c.row][c.col];

/** Session language code. One language per game session — never mixed. Order = Kotlin ordinal (en 0, ta 1). */
export type DetectiveLanguage = "en" | "ta";
export const DETECTIVE_LANGUAGES: readonly DetectiveLanguage[] = ["en", "ta"];
export const languageOrdinal = (l: DetectiveLanguage): number => (l === "ta" ? 1 : 0);
export const languageFromCode = (code: string | null | undefined): DetectiveLanguage | null => (code === "en" || code === "ta" ? code : null);
export const wordIn = (l: DetectiveLanguage, w: DetectiveWord): string => (l === "ta" ? w.ta : w.en);
export const clueIn = (l: DetectiveLanguage, w: DetectiveWord): string => (l === "ta" ? w.clueTa : w.clueEn);
export const categoryName = (c: DetectiveCategory, l: DetectiveLanguage): string => (l === "ta" ? c.nameTa : c.nameEn);

/** Four ways to play — all on the same puzzle engine. */
export type DetectiveMode = "WordHunter" | "MysteryPicture" | "PictureQuest" | "AiDetective";
export const DETECTIVE_MODES: readonly DetectiveMode[] = ["WordHunter", "MysteryPicture", "PictureQuest", "AiDetective"];
export const modeFromName = (name: string | null | undefined): DetectiveMode | null =>
  (DETECTIVE_MODES as readonly string[]).includes(name ?? "") ? (name as DetectiveMode) : null;

/** Difficulty of one level: grid, number and length of words, directions, hints. Same rules for both languages. */
export interface LevelConfig {
  readonly level: number;
  readonly size: number;
  readonly wordCount: number;
  readonly directions: readonly Direction[];
  readonly maxWordTiles: number;
  readonly hints: number;
}

export const hasBackwards = (c: LevelConfig): boolean => c.directions.some((d) => d.ordinal >= Directions.Left.ordinal);

export interface DetectiveSession {
  readonly language: DetectiveLanguage;
  readonly mode: DetectiveMode;
  readonly category: DetectiveCategory;
  readonly config: LevelConfig;
  readonly puzzle: Puzzle;
  readonly foundIds: readonly string[];
  readonly hintsLeft: number;
  readonly hintsUsed: number;
  readonly misses: number;
  /** First cell of the word a hint points at (glows until that word is found). */
  readonly hintCell: Cell | null;
}

/** Result of releasing a drag selection. NoMatch = not a target — reset gently, never "wrong". */
export type SelectionResult = { kind: "Found"; placed: PlacedWord } | { kind: "AlreadyFound"; placed: PlacedWord } | { kind: "NoMatch" };
