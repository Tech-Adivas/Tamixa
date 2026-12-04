/** Port of mobile `commonTest/.../domain/DailyAnswerTest.kt` plus tests for the Daily item helpers. */
import { describe, expect, it } from "vitest";
import {
  acceptedAnswers,
  categoryPreview,
  dailyLevelKey,
  defaultContentLanguage,
  formatDailyDate,
  isCompleted,
  itemChoice,
  itemPlain,
  itemText,
  itemTexts,
  jsonAt,
  matchesAnswer,
  normalizeAnswer,
  starsForAttempts,
  withItemCompleted,
} from "./content";
import { DailyCategories, type DailyItem, type JsonObject } from "./types";

const item = (category: string, payload: JsonObject, extra: Partial<DailyItem> = {}): DailyItem => ({ id: 7, category, contentDate: "2026-11-05", payload, ...extra });

describe("DailyAnswer (mobile DailyAnswerTest)", () => {
  const accepted = ["Sun", "The Sun", "சூரியன்"];

  it("matches ignoring case, articles and punctuation", () => {
    expect(matchesAnswer("sun", accepted)).toBe(true);
    expect(matchesAnswer("  The SUN! ", accepted)).toBe(true);
    expect(matchesAnswer("a sun", accepted)).toBe(true);
  });

  it("matches an answer inside a short sentence", () => {
    expect(matchesAnswer("it is the sun", accepted)).toBe(true);
  });

  it("matches Tamil answers", () => {
    expect(matchesAnswer("சூரியன்", accepted)).toBe(true);
    expect(matchesAnswer("சூரியன்.", accepted)).toBe(true);
  });

  it("rejects wrong, blank and partial words", () => {
    expect(matchesAnswer("moon", accepted)).toBe(false);
    expect(matchesAnswer("   ", accepted)).toBe(false);
    expect(matchesAnswer("sunflower", accepted)).toBe(false);
  });

  it("normalises to lowercase words without articles", () => {
    expect(normalizeAnswer("  The   big, RED ball! ")).toBe("big red ball");
    expect(normalizeAnswer("?!")).toBe("");
  });
});

describe("payload helpers", () => {
  const riddle = item(DailyCategories.RIDDLE, {
    question: { ta: "கேள்வி", en: "Question" },
    title: { en: "Only English" },
    answer: { ta: "சூரியன்", en: "Sun" },
    acceptedAnswers: { ta: ["கதிரவன்"], en: ["The Sun", "Sun"] },
    emoji: "🌞",
    blank: "  ",
    steps: [{ ta: "படி 1", en: "Step 1" }, { en: "Step 2" }, "junk"],
    quiz: { question: { en: "Pick" }, options: [{ en: "A", ta: "அ" }, { en: "B" }], correctIndex: 1 },
  });

  it("reads dotted paths", () => {
    expect(jsonAt(riddle.payload, "quiz.question.en")).toBe("Pick");
    expect(jsonAt(riddle.payload, "steps.1.en")).toBe("Step 2");
    expect(jsonAt(riddle.payload, "steps.x")).toBeUndefined();
    expect(jsonAt(riddle.payload, "missing.deeper")).toBeUndefined();
  });

  it("reads bilingual text with fallback to the other language", () => {
    expect(itemText(riddle, "question", "ta")).toBe("கேள்வி");
    expect(itemText(riddle, "title", "ta")).toBe("Only English");
    expect(itemText(riddle, "nothing", "en")).toBeNull();
    expect(itemText(item("X", {}), "question", "en")).toBeNull();
  });

  it("reads plain strings and hides blanks", () => {
    expect(itemPlain(riddle, "emoji")).toBe("🌞");
    expect(itemPlain(riddle, "blank")).toBeNull();
    expect(itemPlain(riddle, "question")).toBeNull();
  });

  it("reads text lists", () => {
    expect(itemTexts(riddle, "steps", "ta")).toEqual(["படி 1", "Step 2"]);
    expect(itemTexts(riddle, "question", "ta")).toEqual([]);
  });

  it("collects accepted answers of both languages without duplicates", () => {
    expect(acceptedAnswers(riddle)).toEqual(["சூரியன்", "Sun", "கதிரவன்", "The Sun"]);
  });

  it("reads a choice block at a path and at the root", () => {
    expect(itemChoice(riddle, "quiz", "ta")).toEqual({ question: "Pick", options: ["அ", "B"], correctIndex: 1 });
    const teaser = item(DailyCategories.BRAIN_TEASER, { question: { en: "Q" }, options: [{ en: "1" }, { en: "2" }, { en: "3" }], correctIndex: 2 });
    expect(itemChoice(teaser, "", "en")).toEqual({ question: "Q", options: ["1", "2", "3"], correctIndex: 2 });
  });

  it("rejects invalid choice blocks", () => {
    const bad = (payload: JsonObject) => itemChoice(item("X", payload), "", "en");
    expect(bad({ question: { en: "Q" }, options: [{ en: "1" }], correctIndex: 0 })).toBeNull();
    expect(bad({ question: { en: "Q" }, options: [{ en: "1" }, { en: "2" }], correctIndex: 2 })).toBeNull();
    expect(bad({ question: { en: "Q" }, options: [{ en: "1" }, { en: "2" }] })).toBeNull();
    expect(bad({ options: [{ en: "1" }, { en: "2" }], correctIndex: 0 })).toBeNull();
    expect(itemChoice(riddle, "missing", "en")).toBeNull();
  });
});

describe("rules", () => {
  it("gives 3 / 2 / 1 stars by attempts", () => {
    expect([1, 2, 3, 9].map(starsForAttempts)).toEqual([3, 2, 1, 1]);
  });

  it("builds the reward level key like mobile", () => {
    expect(dailyLevelKey(42)).toBe("item-42");
  });

  it("formats the date in Tamil and English", () => {
    expect(formatDailyDate("2026-11-05", "en")).toBe("5 November 2026");
    expect(formatDailyDate("2026-11-05", "ta")).toBe("5 நவம்பர் 2026");
    expect(formatDailyDate("today", "en")).toBe("today");
  });

  it("uses Tamil content only for the Tamil app language", () => {
    expect(defaultContentLanguage("ta")).toBe("ta");
    expect(["en", "hi", "te", "kn", "ml"].map(defaultContentLanguage)).toEqual(["en", "en", "en", "en", "en"]);
  });

  it("picks the preview line per category", () => {
    expect(categoryPreview(item(DailyCategories.PROVERB, {}, { proverb: { id: 1, text: "பழமொழி" } }), "en")).toBe("பழமொழி");
    expect(categoryPreview(item(DailyCategories.RIDDLE, { question: { en: "Q?" }, title: { en: "T" } }), "en")).toBe("Q?");
    expect(categoryPreview(item(DailyCategories.BRAIN_TEASER, { title: { en: "T" } }), "en")).toBe("T");
    expect(categoryPreview(item(DailyCategories.TONGUE_TWISTER, { twister: { ta: "ட்விஸ்டர்" } }), "en")).toBe("ட்விஸ்டர்");
    expect(categoryPreview(item(DailyCategories.WORD_OF_THE_DAY, {}), "en")).toBeNull();
  });

  it("marks an item completed once", () => {
    const pkg = { completed: 0, items: [item("RIDDLE", {}), item("PROVERB", {}, { id: 8, progress: { completed: true, attempts: 2, hintsUsed: 1 } })] };
    const next = withItemCompleted(pkg, 7);
    expect(next.completed).toBe(1);
    expect(isCompleted(next.items[0])).toBe(true);
    expect(pkg.items[0].progress).toBeUndefined();
    expect(withItemCompleted(next, 7)).toBe(next);
    expect(withItemCompleted(next, 8)).toBe(next);
    expect(withItemCompleted(next, 99)).toBe(next);
  });
});
