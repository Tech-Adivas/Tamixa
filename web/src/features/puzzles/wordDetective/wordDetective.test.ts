/** Port of mobile `commonTest/.../game/worddetective/WordDetectiveTest.kt`. */
import { describe, expect, it } from "vitest";
import { kotlinRandom } from "../shared/random";
import { CATEGORIES } from "./catalog";
import { DetectiveEngine, DetectiveLevels, currentMystery, findCategory, isCompleted } from "./engine";
import { generatePuzzle, isValidPuzzle, selectionLine } from "./generator";
import { DETECTIVE_LANGUAGES, DirectionSets, cell, hasBackwards, tileAt, wordIn, type DetectiveMode, type DetectiveLanguage, type DetectiveSession } from "./model";
import {
  albumFor,
  createDetectiveProgressStore,
  emptyDetectiveProgress,
  isCategoryUnlocked,
  isLevelUnlocked,
  levelStars,
  withDiscovered,
  withLanguage,
  withLevelCompleted,
  withServerLevels,
} from "./progress";
import { EnglishTokenizer, TamilTokenizer, tokenizerFor } from "./tokenizer";

const all = CATEGORIES.flatMap((c) => c.words);

describe("WordDetectiveCatalog", () => {
  it("has ten worlds with twelve words each", () => {
    expect(CATEGORIES.map((c) => c.id)).toEqual(["animals", "fruits", "birds", "ocean", "vehicles", "food", "nature", "body", "objects", "space"]);
    CATEGORIES.forEach((c) => expect(c.words.length, c.id).toBe(12));
    expect(new Set(all.map((w) => w.id)).size, "word ids are unique").toBe(all.length);
  });

  it("every word tokenises in both languages and fits the biggest grid", () => {
    for (const w of all) {
      const en = EnglishTokenizer.tokens(w.en);
      const ta = TamilTokenizer.tokens(w.ta);
      expect(en, `en ${w.id}`).not.toBeNull();
      expect(ta, `ta ${w.id} '${w.ta}'`).not.toBeNull();
      expect(en!.length >= 3 && en!.length <= 8, `en length ${w.id}`).toBe(true);
      expect(ta!.length >= 2 && ta!.length <= 8, `ta length ${w.id} = ${ta!.length}`).toBe(true);
    }
  });

  it("beginner grids have enough short words in every world", () => {
    for (const c of CATEGORIES)
      for (const lang of DETECTIVE_LANGUAGES) {
        const short = c.words.filter((w) => (tokenizerFor(lang).tokens(wordIn(lang, w))?.length ?? 99) <= 4).length;
        expect(short >= 4, `${c.id} ${lang} has ${short} short words`).toBe(true);
      }
  });

  it("clues never give away the answer", () => {
    for (const w of all) {
      expect(w.clueEn.toUpperCase().split(/[^A-Z]+/).includes(w.en), `en clue ${w.id}`).toBe(false);
      expect(w.clueTa.includes(w.ta), `ta clue ${w.id}`).toBe(false);
    }
  });

  it("pictures have no variation selectors or joiners", () => {
    for (const w of all) {
      expect(w.emoji.includes("️") || w.emoji.includes("‍"), `emoji ${w.id}`).toBe(false);
      expect(w.emoji.trim().length > 0).toBe(true);
    }
  });
});

describe("TamilTokenizer", () => {
  it("keeps graphemes as whole tiles", () => {
    expect(TamilTokenizer.tokens("பூனை")).toEqual(["பூ", "னை"]);
    expect(TamilTokenizer.tokens("யானை")).toEqual(["யா", "னை"]);
    expect(TamilTokenizer.tokens("மரம்")).toEqual(["ம", "ர", "ம்"]);
    expect(TamilTokenizer.tokens("சிங்கம்")).toEqual(["சி", "ங்", "க", "ம்"]);
    expect(TamilTokenizer.tokens("நாய்")).toEqual(["நா", "ய்"]);
    expect(TamilTokenizer.tokens("ஆடு")).toEqual(["ஆ", "டு"]);
  });

  it("composes split two-part vowel signs", () => {
    // கொ typed as க + ெ + ா must be the same tile as the composed கொ.
    expect(TamilTokenizer.tokens("கொ")).toEqual(TamilTokenizer.tokens("கொ"));
    expect(TamilTokenizer.tokens("கொ")!.length).toBe(1);
  });

  it("rejects invalid text", () => {
    expect(TamilTokenizer.tokens("ூனை"), "a vowel sign can't start a word").toBeNull();
    expect(TamilTokenizer.tokens("பூூ"), "two vowel signs on one consonant").toBeNull();
    expect(TamilTokenizer.tokens("cat")).toBeNull();
    expect(EnglishTokenizer.tokens("பூனை")).toBeNull();
    expect(EnglishTokenizer.tokens("cat")).toEqual(["C", "A", "T"]);
  });

  it("fillers are valid single tiles", () => {
    TamilTokenizer.fillers.forEach((f) => expect(TamilTokenizer.tokens(f), f).toEqual([f]));
    EnglishTokenizer.fillers.forEach((f) => expect(EnglishTokenizer.tokens(f)).toEqual([f]));
  });
});

describe("PuzzleGenerator", () => {
  it("every level of every world in both languages is a valid puzzle", () => {
    for (const c of CATEGORIES)
      for (const lang of DETECTIVE_LANGUAGES)
        for (let level = 1; level <= DetectiveLevels.COUNT; level++) {
          const cfg = DetectiveLevels.config(level);
          const p = DetectiveLevels.puzzle(c, lang, level, 0);
          const tag = `${c.id} ${lang} L${level}`;
          expect(p, tag).not.toBeNull();
          expect(p!.size).toBe(cfg.size);
          expect(p!.placed.length >= cfg.wordCount - 1, `${tag} has ${p!.placed.length} words`).toBe(true);
          expect(isValidPuzzle(p!), "every target appears exactly once").toBe(true);
          for (const pw of p!.placed) {
            expect(pw.tokens, "only the session language").toEqual(tokenizerFor(lang).tokens(wordIn(lang, pw.word)));
            expect(pw.cells.map((x) => tileAt(p!, x))).toEqual(pw.tokens);
            expect(cfg.directions.includes(pw.direction), `direction allowed at L${level}`).toBe(true);
            expect(c.words.includes(pw.word), "words come from the chosen world").toBe(true);
          }
        }
  }, 60_000);

  it("never puts words hidden inside other words in the same puzzle", () => {
    expect(DetectiveLevels.overlaps(TamilTokenizer.tokens("கோழி")!, TamilTokenizer.tokens("வான்கோழி")!)).toBe(true);
    expect(DetectiveLevels.overlaps(EnglishTokenizer.tokens("ANT")!, EnglishTokenizer.tokens("ELEPHANT")!)).toBe(true);
    expect(DetectiveLevels.overlaps(EnglishTokenizer.tokens("TAR")!, EnglishTokenizer.tokens("STAR")!.reverse())).toBe(true);
    expect(DetectiveLevels.overlaps(EnglishTokenizer.tokens("CAT")!, EnglishTokenizer.tokens("DOG")!)).toBe(false);
    for (const c of CATEGORIES)
      for (const lang of DETECTIVE_LANGUAGES)
        for (let level = 1; level <= DetectiveLevels.COUNT; level++) {
          const words = DetectiveLevels.pickWords(c, lang, level, 0).map((w) => w[1]);
          for (let i = 0; i < words.length; i++) for (let j = i + 1; j < words.length; j++) expect(DetectiveLevels.overlaps(words[i], words[j]), `${c.id} ${lang} L${level}`).toBe(false);
        }
  });

  it("early levels are forward only and later levels use backwards", () => {
    expect(hasBackwards(DetectiveLevels.config(1))).toBe(false);
    expect(hasBackwards(DetectiveLevels.config(6))).toBe(false);
    expect(hasBackwards(DetectiveLevels.config(9))).toBe(true);
    expect(DetectiveLevels.config(1).size).toBe(4);
    expect(DetectiveLevels.config(12).size).toBe(8);
    expect(DetectiveLevels.config(12).hints < DetectiveLevels.config(1).hints).toBe(true);
  });

  it("refuses words that cannot fit", () => {
    const w = CATEGORIES[0].words[0];
    expect(generatePuzzle([[w, Array(9).fill("A")]], 8, DirectionSets.ALL, EnglishTokenizer.fillers, kotlinRandom(1))).toBeNull();
  });

  it("snaps a selection to straight lines", () => {
    expect(selectionLine(cell(0, 0), cell(0, 2), 5)).toEqual([cell(0, 0), cell(0, 1), cell(0, 2)]);
    expect(selectionLine(cell(0, 0), cell(2, 2), 5)).toEqual([cell(0, 0), cell(1, 1), cell(2, 2)]);
    // A slightly wobbly drag still gives a clean horizontal line.
    expect(selectionLine(cell(1, 0), cell(2, 3), 5)).toEqual([cell(1, 0), cell(1, 1), cell(1, 2), cell(1, 3)]);
  });
});

describe("DetectiveEngine", () => {
  const animals = findCategory("animals")!;
  const session = (mode: DetectiveMode = "WordHunter", level = 3, lang: DetectiveLanguage = "ta"): DetectiveSession => DetectiveEngine.start(lang, mode, animals, level)!;

  it("selecting a word forwards or backwards finds it once", () => {
    const s = session();
    const target = s.puzzle.placed[0];
    const [s1, r1] = DetectiveEngine.select(s, target.cells.slice().reverse());
    expect(r1.kind).toBe("Found");
    expect(s1.foundIds).toEqual([target.word.id]);
    const [s2, r2] = DetectiveEngine.select(s1, target.cells);
    expect(r2.kind).toBe("AlreadyFound");
    expect(s2.foundIds.length, "no duplicate discovery").toBe(1);
    expect(isCompleted(s2)).toBe(false);
  });

  it("a wrong line is a gentle miss, not a discovery", () => {
    const s = session();
    const key = (cs: readonly { row: number; col: number }[]) => cs.map((c) => `${c.row},${c.col}`).sort().join("|");
    const first = [cell(0, 0), cell(1, 0)];
    const wrong = s.puzzle.placed.some((p) => key(p.cells) === key(first)) ? [cell(0, 1), cell(1, 1)] : first;
    const [s1, r] = DetectiveEngine.select(s, wrong);
    expect(r).toEqual({ kind: "NoMatch" });
    expect(s1.misses).toBe(1);
    expect(s1.foundIds.length).toBe(0);
  });

  it("level completes only when every word is found", () => {
    let s = session("MysteryPicture", 5, "en");
    const targets = s.puzzle.placed;
    targets.slice(0, -1).forEach((t) => (s = DetectiveEngine.select(s, t.cells)[0]));
    expect(isCompleted(s)).toBe(false);
    expect(currentMystery(s)?.word.id, "mystery mode moves to the next riddle").toBe(targets[targets.length - 1].word.id);
    s = DetectiveEngine.select(s, targets[targets.length - 1].cells)[0];
    expect(isCompleted(s)).toBe(true);
    expect(DetectiveEngine.stars(s)).toBe(3);
  });

  it("hints light the next word and cost a star", () => {
    let s = session();
    s = DetectiveEngine.hint(s);
    expect(s.hintCell).toEqual(currentMystery(s)!.cells[0]);
    expect(s.hintsLeft).toBe(DetectiveLevels.config(3).hints - 1);
    expect(DetectiveEngine.hint(s), "one hint at a time").toBe(s);
    s.puzzle.placed.forEach((t) => (s = DetectiveEngine.select(s, t.cells)[0]));
    expect(DetectiveEngine.stars(s)).toBe(2);
  });

  it("different rounds shuffle the grid", () => {
    const a = DetectiveEngine.start("en", "WordHunter", animals, 6, 0)!.puzzle.grid;
    const b = DetectiveEngine.start("en", "WordHunter", animals, 6, 1)!.puzzle.grid;
    expect(a).not.toEqual(b);
  });
});

describe("WordDetectiveProgress", () => {
  it("unlocks levels in order and worlds after two levels", () => {
    const cats = CATEGORIES;
    let p = emptyDetectiveProgress();
    expect(isLevelUnlocked(p, "ta", "animals", 1)).toBe(true);
    expect(isLevelUnlocked(p, "ta", "animals", 2)).toBe(false);
    expect(isCategoryUnlocked(p, "ta", 2, cats)).toBe(true);
    expect(isCategoryUnlocked(p, "ta", 3, cats)).toBe(false);
    p = withLevelCompleted(p, "ta", cats[2].id, 1, 2);
    p = withLevelCompleted(p, "ta", cats[2].id, 2, 3);
    expect(isLevelUnlocked(p, "ta", cats[2].id, 3)).toBe(true);
    expect(isCategoryUnlocked(p, "ta", 3, cats)).toBe(true);
    expect(isCategoryUnlocked(p, "en", 3, cats), "each language has its own progress").toBe(false);
  });

  it("album and language persist across restarts", () => {
    const key = `wordDetective.test.${Math.random()}`;
    const store = createDetectiveProgressStore(key);
    store.set((p) => withLanguage(p, "ta"));
    store.set((p) => withDiscovered(p, "ta", "animals", "cat", 1000));
    store.set((p) => withDiscovered(p, "ta", "animals", "cat", 2000));
    const reopened = createDetectiveProgressStore(key).get();
    expect(reopened.lastLanguage).toBe("ta");
    const entries = albumFor(reopened, "ta");
    expect(entries.length).toBe(1);
    expect(entries[0].firstFoundAt).toBe(1000);
    expect(entries[0].timesFound).toBe(2);
    expect(albumFor(reopened, "en").length).toBe(0);
  });

  it("server levels from other devices unlock here", () => {
    const p = withServerLevels(emptyDetectiveProgress(), new Map([["en:fruits:1", 3], ["en:fruits:2", 1], ["bad", 3]]));
    expect(levelStars(p, "en", "fruits", 1)).toBe(3);
    expect(isLevelUnlocked(p, "en", "fruits", 3)).toBe(true);
  });
});
