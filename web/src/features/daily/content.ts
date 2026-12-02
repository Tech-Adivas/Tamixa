/**
 * Pure Daily Discovery logic — port of mobile `DailyItem` helpers, `DailyAnswer`, `DailyStyle.date` and the
 * reward / preview rules of `DailyItemScreen` / `DailyDiscoveryScreen`.
 */
import { DailyCategories, type ContentLang, type DailyChoice, type DailyItem, type JsonObject, type JsonValue } from "./types";

function isObject(v: JsonValue | undefined | null): v is JsonObject {
  return typeof v === "object" && v !== null && !Array.isArray(v);
}

/** Node at a dotted path ("quiz.question", "steps.0"), like mobile `DailyJson.at`. */
export function jsonAt(root: JsonValue | undefined | null, path: string): JsonValue | undefined {
  let n: JsonValue | undefined | null = root;
  for (const part of path.split(".")) {
    if (Array.isArray(n)) {
      const i = Number(part);
      n = Number.isInteger(i) ? n[i] : undefined;
    } else if (isObject(n)) {
      n = n[part];
    } else {
      return undefined;
    }
  }
  return n ?? undefined;
}

function str(o: JsonObject, key: string): string | null {
  const v = o[key];
  return typeof v === "string" && v.trim() !== "" ? v : null;
}

const other = (lang: ContentLang): ContentLang => (lang === "ta" ? "en" : "ta");

/** A bilingual text at [path] in [lang], falling back to the other language. */
export function itemText(item: DailyItem, path: string, lang: ContentLang): string | null {
  const pair = jsonAt(item.payload ?? {}, path);
  if (!isObject(pair)) return null;
  return str(pair, lang) ?? str(pair, other(lang));
}

/** A plain (non-bilingual) string at [path], or null when missing / blank. */
export function itemPlain(item: DailyItem, path: string): string | null {
  const v = jsonAt(item.payload ?? {}, path);
  if (typeof v === "string") return v.trim() !== "" ? v : null;
  if (typeof v === "number" || typeof v === "boolean") return String(v);
  return null;
}

/** Bilingual texts of the array at [path] (e.g. brain-teaser "steps"). */
export function itemTexts(item: DailyItem, path: string, lang: ContentLang): string[] {
  const arr = jsonAt(item.payload ?? {}, path);
  if (!Array.isArray(arr)) return [];
  return arr.flatMap((o) => {
    if (!isObject(o)) return [];
    const s = str(o, lang) ?? str(o, other(lang));
    return s ? [s] : [];
  });
}

/** Multiple-choice block at [path] (question, options, correctIndex); an empty path reads the payload root. */
export function itemChoice(item: DailyItem, path: string, lang: ContentLang): DailyChoice | null {
  const block = path === "" ? (item.payload ?? null) : jsonAt(item.payload ?? {}, path);
  if (!isObject(block)) return null;
  const rawOptions = block.options;
  if (!Array.isArray(rawOptions)) return null;
  const options = rawOptions.flatMap((o) => {
    if (!isObject(o)) return [];
    const s = str(o, lang) ?? str(o, "en");
    return s ? [s] : [];
  });
  const correct = block.correctIndex;
  if (typeof correct !== "number" || !Number.isInteger(correct)) return null;
  const question = itemText(item, path === "" ? "question" : `${path}.question`, lang);
  if (!question) return null;
  if (options.length < 2 || correct < 0 || correct >= options.length) return null;
  return { question, options, correctIndex: correct };
}

/** Every accepted riddle answer in both languages: the answer pair plus "acceptedAnswers" ta/en lists. */
export function acceptedAnswers(item: DailyItem): string[] {
  const answers = (["ta", "en"] as const).flatMap((l) => {
    const t = itemText(item, "answer", l);
    return t ? [t] : [];
  });
  const lists = (["ta", "en"] as const).flatMap((l) => {
    const arr = jsonAt(item.payload ?? {}, `acceptedAnswers.${l}`);
    return Array.isArray(arr) ? arr.filter((v): v is string => typeof v === "string") : [];
  });
  return [...new Set([...answers, ...lists].filter((s) => s.trim() !== ""))];
}

const ARTICLES = new Set(["a", "an", "the"]);

/** Lenient normalisation: lowercase, punctuation → space (letters, digits and combining marks kept), no articles. */
export function normalizeAnswer(value: string): string {
  return value
    .toLowerCase()
    .replace(/[^\p{L}\p{N}\p{Mn}\p{Mc}\s]/gu, " ")
    .split(/\s+/)
    .filter((w) => w !== "" && !ARTICLES.has(w))
    .join(" ");
}

/** True when [input] equals an accepted answer, or contains one as whole words ("it is the sun" → "sun"). */
export function matchesAnswer(input: string, accepted: string[]): boolean {
  const given = normalizeAnswer(input);
  if (given === "") return false;
  return accepted
    .map(normalizeAnswer)
    .filter((a) => a !== "")
    .some((a) => given === a || ` ${given} `.includes(` ${a} `));
}

/** Shared Tamixa rewards for a solved item: first try 3 stars, second 2, later 1. */
export function starsForAttempts(attempts: number): number {
  if (attempts === 1) return 3;
  if (attempts === 2) return 2;
  return 1;
}

export const dailyLevelKey = (itemId: number) => `item-${itemId}`;

const MONTHS_EN = ["January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"];
const MONTHS_TA = ["ஜனவரி", "பிப்ரவரி", "மார்ச்", "ஏப்ரல்", "மே", "ஜூன்", "ஜூலை", "ஆகஸ்ட்", "செப்டம்பர்", "அக்டோபர்", "நவம்பர்", "டிசம்பர்"];

/** "2026-11-05" → "5 November 2026" / "5 நவம்பர் 2026". */
export function formatDailyDate(iso: string, lang: ContentLang): string {
  const p = iso.split("-");
  const m = Number.parseInt(p[1] ?? "", 10);
  const d = Number.parseInt(p[2] ?? "", 10);
  if (Number.isNaN(m) || Number.isNaN(d)) return iso;
  return `${d} ${(lang === "ta" ? MONTHS_TA : MONTHS_EN)[m - 1] ?? ""} ${p[0]}`;
}

/** Content is Tamil or English: Tamil for Tamil app language, English otherwise. */
export function defaultContentLanguage(appLanguage: string): ContentLang {
  return appLanguage === "ta" ? "ta" : "en";
}

/** The preview line of a category card on the Today screen. */
export function categoryPreview(item: DailyItem, lang: ContentLang): string | null {
  switch (item.category) {
    case DailyCategories.PROVERB:
      return item.proverb?.text ?? null;
    case DailyCategories.RIDDLE:
    case DailyCategories.BRAIN_TEASER:
      return itemText(item, "question", lang) ?? itemText(item, "title", lang);
    case DailyCategories.TONGUE_TWISTER:
      return itemText(item, "twister", lang) ?? itemText(item, "title", lang);
    default:
      return itemText(item, "title", lang);
  }
}

export const isCompleted = (item: DailyItem) => item.progress?.completed === true;

/** Today's package with [itemId] marked done (optimistic update after a completion). */
export function withItemCompleted<T extends { completed: number; items: DailyItem[] }>(pkg: T, itemId: number): T {
  let newlyDone = 0;
  const items = pkg.items.map((it) => {
    if (it.id !== itemId || isCompleted(it)) return it;
    newlyDone = 1;
    return { ...it, progress: { attempts: 0, hintsUsed: 0, ...(it.progress ?? {}), completed: true } };
  });
  return newlyDone ? { ...pkg, items, completed: pkg.completed + 1 } : pkg;
}

export const DailyStyle = {
  glow: (category: string): string => {
    switch (category) {
      case DailyCategories.THIRUKKURAL:
        return "#FBBF24";
      case DailyCategories.PROVERB:
        return "#34D399";
      case DailyCategories.RIDDLE:
        return "#60A5FA";
      case DailyCategories.BRAIN_TEASER:
        return "#C084FC";
      case DailyCategories.TONGUE_TWISTER:
        return "#F472B6";
      default:
        return "#A78BFA";
    }
  },
  /** Darker shade of each category glow, readable as text on the light cards. */
  ink: (category: string): string => {
    switch (category) {
      case DailyCategories.THIRUKKURAL:
        return "#B45309";
      case DailyCategories.PROVERB:
        return "#047857";
      case DailyCategories.RIDDLE:
        return "#1D4ED8";
      case DailyCategories.BRAIN_TEASER:
        return "#7E22CE";
      case DailyCategories.TONGUE_TWISTER:
        return "#BE185D";
      default:
        return "#5B21B6";
    }
  },
  emoji: (category: string): string => {
    switch (category) {
      case DailyCategories.THIRUKKURAL:
        return "📜";
      case DailyCategories.PROVERB:
        return "🌳";
      case DailyCategories.RIDDLE:
        return "❓";
      case DailyCategories.TONGUE_TWISTER:
        return "👅";
      case DailyCategories.WORD_OF_THE_DAY:
        return "🔤";
      case DailyCategories.AFFIRMATION:
        return "💖";
      case DailyCategories.BRAIN_TEASER:
        return "🧠";
      default:
        return "✨";
    }
  },
};
