/**
 * Daily Discovery DTOs — mirror backend `DailyContentController` responses and mobile `domain/DailyContent.kt`.
 * Child-facing texts in `payload` are bilingual objects `{ "ta": …, "en": … }`.
 */

/** Daily content exists in Tamil and English only. */
export type ContentLang = "ta" | "en";

export interface DailyKural {
  number: number;
  chapterNumber: number;
  chapterNameTa: string;
  chapterNameEn: string;
  sectionNameTa: string;
  sectionNameEn: string;
  iyalNameTa?: string;
  iyalNameEn?: string;
  /** The verified original couplet (never AI-generated). */
  line1: string;
  line2: string;
  textSource?: string;
}

/** A sourced traditional Tamil proverb (never AI-generated). */
export interface DailyProverb {
  id: number;
  text: string;
  note?: string | null;
  source?: string;
}

export interface DailySource {
  name?: string | null;
  url?: string | null;
}

export interface DailyItemProgress {
  completed: boolean;
  correct?: boolean | null;
  attempts: number;
  hintsUsed: number;
}

export type JsonValue = string | number | boolean | null | JsonValue[] | { [key: string]: JsonValue };
export type JsonObject = { [key: string]: JsonValue };

export interface DailyItem {
  id: number;
  category: string;
  contentDate: string;
  fromEarlierDay?: boolean;
  topic?: string | null;
  difficulty?: string | null;
  ageMin?: number;
  ageMax?: number;
  payload?: JsonObject | null;
  kural?: DailyKural | null;
  proverb?: DailyProverb | null;
  source?: DailySource | null;
  humanReviewed?: boolean;
  progress?: DailyItemProgress | null;
  favorite?: boolean;
}

/** GET /daily-content — the day's items, one per enabled category. */
export interface DailyPackage {
  date: string;
  timezone?: string;
  total: number;
  completed: number;
  streakDays: number;
  items: DailyItem[];
  missing?: string[];
}

export interface DailyProgressRequest {
  completed: boolean;
  correct?: boolean | null;
  attempts?: number | null;
  hintsUsed?: number | null;
  language?: string | null;
  ageBand?: string | null;
}

export interface DailyChoice {
  question: string;
  options: string[];
  correctIndex: number;
}

/** Category codes from the server. */
export const DailyCategories = {
  RIDDLE: "RIDDLE",
  TONGUE_TWISTER: "TONGUE_TWISTER",
  WORD_OF_THE_DAY: "WORD_OF_THE_DAY",
  AFFIRMATION: "AFFIRMATION",
  BRAIN_TEASER: "BRAIN_TEASER",
  PROVERB: "PROVERB",
  THIRUKKURAL: "THIRUKKURAL",
} as const;

/** Age bands of the age-adapted explanations ("ageNotes" keys). */
export type DailyAgeBand = "TODDLER" | "EARLY" | "MIDDLE" | "TEEN";
export const DAILY_AGE_BANDS: readonly DailyAgeBand[] = ["TODDLER", "EARLY", "MIDDLE", "TEEN"];
export const AGE_BAND_KEY: Record<DailyAgeBand, string> = { TODDLER: "1-3", EARLY: "4-7", MIDDLE: "8-11", TEEN: "12-15" };
