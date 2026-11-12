import { describe, expect, it } from "vitest";
import type { RhymeDetail, RhymeNarration, RhymeWordTiming, SingAttemptResult } from "../api";
import {
  blankCount,
  buildCatcherRhyme,
  challengeSynced,
  challengeWordCount,
  PAUSE_LEAD_MS,
  PHRASE_WORDS,
  rangeIndices,
  rhymeSynced,
  wordKey,
  wordsOf,
} from "./adapter";
import * as E from "./engine";
import { applyCompletion, cardProgress, decodeProgress, emptyProgress, recordFor, serverResultsByRhyme } from "./progress";
import { seededRandom, shuffled } from "./random";

const TWINKLE: [string, number][] = [
  ["Twinkle, twinkle, little star,", 0],
  ["How I wonder what you are!", 0],
  ["Up above the world so high,", 0],
  ["Like a diamond in the sky.", 0],
  ["Twinkle, twinkle, little star,", 0],
  ["How I wonder what you are!", 0],
];

function detail(id = 7, lines: [string, number][] = TWINKLE): RhymeDetail {
  return {
    id,
    title: "Twinkle",
    language: "en",
    category: "bedtime",
    ageMin: 0,
    ageMax: 18,
    lyrics: lines.map((l) => l[0]).join("\n"),
    lines: lines.map(([text, verse]) => ({ text, verse })),
    lyricsVersion: 1,
  };
}

const trimP = (s: string) => s.replace(/^[,!.]+|[,!.]+$/g, "");

/** Real-looking timings: every lyric word 400 ms apart. */
function timings(d: RhymeDetail, skip: Set<number> = new Set()): RhymeWordTiming[] {
  return wordsOf(d)
    .words.filter((w) => !skip.has(w.index))
    .map((w) => ({ text: trimP(w.text), startMs: 1000 + w.index * 400, endMs: 1000 + w.index * 400 + 350 }));
}

function narration(d: RhymeDetail, status = "READY", seconds = 20, words: RhymeWordTiming[] = timings(d)): RhymeNarration {
  return { rhymeId: d.id, voiceKey: "default", audioUrl: "https://x/a.mp3", durationSeconds: seconds, timingStatus: status, words: status === "READY" ? words : [] };
}

function result(accuracy: number, total = 1, status = "SCORED"): SingAttemptResult {
  return {
    rhymeId: 7,
    status,
    heardText: "star",
    words: Array.from({ length: total }, () => ({ expected: "star", heard: "star", matched: accuracy >= 50 })),
    correct: Math.floor((accuracy * total + 50) / 100),
    total,
    accuracy,
  };
}

const lineNums = (n: number): [string, number][] => Array.from({ length: n }, (_, i) => [`Line number ${i + 1} goes here`, 0]);

describe("RhymeCatcherAdapter", () => {
  it("keeps the original rhyme id, title and words", () => {
    const d = detail();
    const r = buildCatcherRhyme(d, narration(d));
    expect(r.rhymeId).toBe(7);
    expect(r.title).toBe("Twinkle");
    expect(r.lines).toHaveLength(6);
    expect(r.words[0].text).toBe("Twinkle,");
    expect(r.words[0].key).toBe("twinkle");
  });

  it("attaches real timings and makes the rhyme synced", () => {
    const d = detail();
    const r = buildCatcherRhyme(d, narration(d));
    expect(rhymeSynced(r)).toBe(true);
    expect(r.words[0].startMs).toBe(1000);
    expect(r.challenges.every(challengeSynced)).toBe(true);
  });

  it("invents no timings when there are none", () => {
    const d = detail();
    for (const status of ["PENDING", "FAILED", "UNAVAILABLE"]) {
      const r = buildCatcherRhyme(d, narration(d, status));
      expect(rhymeSynced(r)).toBe(false);
      expect(r.words.every((w) => w.startMs == null)).toBe(true);
      expect(r.challenges.some(challengeSynced)).toBe(false);
    }
    const noAudio = buildCatcherRhyme(d, null);
    expect(noAudio.audioUrl).toBeNull();
    expect(noAudio.timingStatus).toBe("NO_AUDIO");
    expect(noAudio.challenges.length).toBeGreaterThan(0);
  });

  it("leaves a word the aligner skipped untimed", () => {
    const d = detail();
    const r = buildCatcherRhyme(d, narration(d, "READY", 20, timings(d, new Set([3]))));
    expect(r.words[3].startMs).toBeNull();
    expect(r.words[4].startMs).not.toBeNull();
  });

  it("builds challenges from this rhyme's own words", () => {
    const d = detail();
    const r = buildCatcherRhyme(d, narration(d));
    for (const ch of r.challenges) {
      expect(ch.expectedText).toBe(rangeIndices(ch.words).map((i) => r.words[i].text).join(" "));
      const line = r.lines[ch.line];
      expect(rangeIndices(ch.words).every((i) => i >= line.firstWord && i <= line.lastWord)).toBe(true);
      expect(ch.line).toBeGreaterThanOrEqual(1);
      if (ch.type === "MissingLine") expect(ch.words).toEqual({ first: line.firstWord, last: line.lastWord });
      else {
        expect(ch.words.last).toBe(line.lastWord);
        expect(challengeWordCount(ch)).toBe(PHRASE_WORDS);
      }
    }
  });

  it("pauses just before the hidden words of a synced challenge", () => {
    const d = detail();
    const ch = buildCatcherRhyme(d, narration(d)).challenges[0];
    expect(ch.pauseAtMs).toBe((ch.gapStartMs as number) - PAUSE_LEAD_MS);
    expect(ch.gapEndMs as number).toBeGreaterThan(ch.gapStartMs as number);
    expect(ch.lineStartMs as number).toBeLessThanOrEqual(ch.gapStartMs as number);
  });

  it("keeps Indic vowel signs in keys", () => {
    expect(wordKey("நிலா,")).toBe("நிலா");
    expect(wordKey("Don’t")).toBe("dont");
  });

  it("falls back to the plain lyrics with verses when the server sends no lines", () => {
    const d = { ...detail(), lines: [], lyrics: "One two three\n\nFour five six" };
    const { lines } = wordsOf(d);
    expect(lines.map((l) => l.verse)).toEqual([0, 1]);
  });
});

describe("ChallengePlanner", () => {
  it("uses two blanks for short/medium rhymes and three for long ones", () => {
    expect(blankCount(45_000, 8)).toBe(2);
    expect(blankCount(110_000, 8)).toBe(2);
    expect(blankCount(150_000, 8)).toBe(3);
    expect(blankCount(60_000, 14)).toBe(3);
    expect(blankCount(150_000, 1)).toBe(1);
    for (let seed = 0; seed < 50; seed++) {
      const n = buildCatcherRhyme(detail(), null, { seed }).challenges.length;
      expect(n >= 2 && n <= 3).toBe(true);
    }
  });

  it("never blanks two repeated lines", () => {
    for (let seed = 0; seed < 100; seed++) {
      const r = buildCatcherRhyme(detail(), null, { seed });
      const texts = r.challenges.map((ch) => rangeIndices(ch.words).map((i) => r.words[i].key).join(" "));
      expect(new Set(texts).size).toBe(texts.length);
    }
  });

  it("varies blanks between sessions but keeps a session stable", () => {
    const d = detail(7, lineNums(16));
    const picks = new Set(Array.from({ length: 20 }, (_, seed) => buildCatcherRhyme(d, null, { seed }).challenges.map((c) => c.line).join(",")));
    expect(picks.size).toBeGreaterThan(5);
    const a = buildCatcherRhyme(d, null, { seed: 42 }).challenges.map((c) => c.line);
    expect(buildCatcherRhyme(d, null, { seed: 42 }).challenges.map((c) => c.line)).toEqual(a);
    expect(buildCatcherRhyme(d, null, { seed: 999, fixedBlankLines: a }).challenges.map((c) => c.line)).toEqual(a);
  });

  it("avoids last session's lines in the next session", () => {
    const d = detail(7, lineNums(16));
    for (let seed = 0; seed < 30; seed++) {
      const first = buildCatcherRhyme(d, null, { seed }).challenges.map((c) => c.line);
      const next = buildCatcherRhyme(d, null, { seed: seed + 1000, avoidLines: new Set(first) }).challenges.map((c) => c.line);
      expect(next.some((l) => first.includes(l))).toBe(false);
    }
  });

  it("turns long lines into short phrase blanks", () => {
    const d = detail(7, [
      ["A short opening line", 0],
      ["This is a very long line with far too many words to sing back", 0],
      ["Another short line here", 0],
      ["And one more line", 0],
    ]);
    const r = buildCatcherRhyme(d, null, { fixedBlankLines: [1] });
    expect(r.challenges).toHaveLength(1);
    expect(r.challenges[0].type).toBe("MissingPhrase");
    expect(r.challenges[0].expectedText).toBe("words to sing back");
  });

  it("still gives very short rhymes a challenge", () => {
    const r = buildCatcherRhyme(detail(7, [["Ding, dong, bell,", 0], ["Pussy's in the well.", 0]]), null);
    expect(r.challenges.length).toBeGreaterThan(0);
  });

  it("seeded shuffles are deterministic", () => {
    const a = shuffled([1, 2, 3, 4, 5, 6], seededRandom(5));
    expect(shuffled([1, 2, 3, 4, 5, 6], seededRandom(5))).toEqual(a);
    expect([...a].sort()).toEqual([1, 2, 3, 4, 5, 6]);
  });
});

describe("RhymeCatcherEngine", () => {
  const guided = () => buildCatcherRhyme(detail(), null);
  const synced = () => {
    const d = detail();
    return buildCatcherRhyme(d, narration(d));
  };

  it("uses the 75 % pass mark", () => {
    expect(E.bandOf(90)).toBe("Excellent");
    expect(E.bandOf(75)).toBe("Great");
    expect(E.bandOf(74)).toBe("GuidedRetry");
    expect(E.bandOf(50)).toBe("GuidedRetry");
    expect(E.bandOf(49)).toBe("PatientTeaching");
    expect(E.bandPassed("Great")).toBe(true);
    expect(E.bandPassed("GuidedRetry")).toBe(false);
  });

  it("approaches then pauses at each challenge in a synced session", () => {
    let s = E.start(synced());
    s = E.finishLearning(E.startLearning(s));
    expect(s.phase.kind).toBe("learned");
    s = E.startSinging(s);
    expect(s.phase.kind).toBe("approaching");
    s = E.reachedPause(s);
    expect(s.phase).toEqual({ kind: "challenge", index: 0 });
    expect(s.mic).toBe("READY");
  });

  it("goes straight to challenges in a guided session", () => {
    expect(E.startSinging(E.start(guided())).phase).toEqual({ kind: "challenge", index: 0 });
  });

  it("teaches below the pass mark and does not advance", () => {
    let s = E.startSinging(E.start(guided()));
    s = E.onResult(s, result(40));
    expect(s.lastBand).toBe("PatientTeaching");
    expect(E.currentOutcome(s)?.passed).toBe(false);
    expect(E.next(s).phase).toEqual({ kind: "challenge", index: 0 });
    s = E.retry(s);
    expect(s.mic).toBe("READY");
    s = E.onResult(s, result(80));
    expect(E.currentOutcome(s)?.passed).toBe(true);
    expect(E.currentOutcome(s)?.bestAccuracy).toBe(80);
    expect(E.currentOutcome(s)?.firstAccuracy).toBe(40);
    expect(E.next(s).phase).toEqual({ kind: "challenge", index: 1 });
  });

  it("does not score or count unclear recordings", () => {
    let s = E.startSinging(E.start(guided()));
    s = E.onResult(s, result(0, 1, "UNCLEAR"));
    expect(s.mic).toBe("ERROR");
    expect(s.notice).toBe("Unclear");
    expect(s.attempts).toBe(0);
    expect(E.currentOutcome(s)).toBeNull();
  });

  it("offers finishing together after repeated difficulty", () => {
    let s = E.startSinging(E.start(guided()));
    for (let i = 0; i < E.ATTEMPTS_BEFORE_GUIDED; i++) {
      expect(E.offerGuidedFinish(s)).toBe(false);
      s = E.retry(E.onResult(s, result(30)));
    }
    expect(E.offerGuidedFinish(s)).toBe(true);
    s = E.finishTogether(s);
    expect(s.phase).toEqual({ kind: "challenge", index: 1 });
    expect(s.outcomes[0].assisted).toBe(true);
    expect(s.outcomes[0].bestAccuracy).toBe(30);
  });

  it("finishes after all challenges and summarises the real scores", () => {
    let s = E.startSinging(E.start(guided()));
    const n = s.rhyme.challenges.length;
    for (let i = 0; i < n; i++) s = E.next(E.onResult(s, result(i === 0 ? 100 : 80)));
    expect(s.phase.kind).toBe("completed");
    const sum = E.summary(s);
    expect(sum.challengesCompleted).toBe(n);
    expect(sum.score).toBe(Math.round((100 + 80 * (n - 1)) / n));
  });

  it("resumes an interrupted session at the same blank", () => {
    let s = E.startSinging(E.start(guided()));
    s = E.next(E.onResult(s, result(90)));
    const resumed = E.resume(guided(), 1, s.outcomes);
    expect(resumed.phase).toEqual({ kind: "challenge", index: 1 });
    expect(resumed.outcomes[0].bestAccuracy).toBe(90);
  });

  it("scores tapped words by what was actually tapped", () => {
    const s = E.startSinging(E.start(guided()));
    const ch = E.currentChallenge(s);
    if (!ch) throw new Error("no challenge");
    const words = rangeIndices(ch.words).map((i) => trimP(s.rhyme.words[i].text));
    expect(E.choiceResult(s, words).accuracy).toBe(100);
    const half = E.choiceResult(s, words.slice(0, Math.floor(words.length / 2)));
    expect(half.correct).toBe(Math.floor(words.length / 2));
    expect(half.accuracy).toBeLessThan(75);
    expect(E.choiceResult(s, [...words].reverse()).accuracy).toBeLessThan(100);
  });

  it("plays the rest of the rhyme after the last synced challenge", () => {
    let s = E.startSinging(E.start(synced()));
    const n = s.rhyme.challenges.length;
    for (let i = 0; i < n; i++) {
      s = E.reachedPause(s);
      s = E.next(E.onResult(s, result(95)));
    }
    expect(s.phase.kind).toBe("finale");
    expect(E.finishFinale(s).phase.kind).toBe("completed");
  });

  it("uses the mobile level key", () => {
    expect(E.catcherLevelKey(12)).toBe("rhyme-12");
  });
});

describe("RhymeCatcherProgress", () => {
  const summary = (score: number): E.SessionSummary => ({
    score,
    correctWords: 5,
    totalWords: 6,
    challengesCompleted: 3,
    challengesPassed: 3,
    challengeCount: 3,
    improvedChallenges: 0,
    excellentChallenges: 0,
    assistedChallenges: 0,
  });

  it("always gives at least one star for finishing", () => {
    expect(E.catcherStars(10)).toBe(1);
    expect(E.catcherStars(75)).toBe(2);
    expect(E.catcherStars(90)).toBe(3);
  });

  it("keeps records per original rhyme id and keeps bests", () => {
    const a = applyCompletion(emptyProgress(), 7, summary(80));
    expect(recordFor(a.progress, 7)?.bestScore).toBe(80);
    expect(a.result.beatPersonalBest).toBe(false);
    const b = applyCompletion(a.progress, 7, summary(60));
    expect(recordFor(b.progress, 7)?.bestScore).toBe(80);
    expect(recordFor(b.progress, 7)?.lastScore).toBe(60);
    expect(recordFor(b.progress, 7)?.timesCompleted).toBe(2);
    expect(b.result.beatPersonalBest).toBe(false);
    const c = applyCompletion(b.progress, 7, summary(95));
    expect(c.result.beatPersonalBest).toBe(true);
    expect(recordFor(c.progress, 7)?.stars).toBe(3);
    expect(recordFor(c.progress, 8)).toBeNull();
  });

  it("clears the active session of a finished rhyme only", () => {
    const p = { ...emptyProgress(), active: { rhymeId: 7, lyricsVersion: 1, seed: 1, blankLines: [1, 3], challengeIndex: 1, outcomes: {} } };
    expect(applyCompletion(p, 7, summary(80)).progress.active).toBeNull();
    expect(applyCompletion(p, 8, summary(80)).progress.active?.rhymeId).toBe(7);
  });

  it("still loads old saved data with local coins", () => {
    const old = '{"records":{"7":{"rhymeId":7,"bestScore":88,"stars":2,"timesCompleted":1}},"coins":40,"trophies":1}';
    expect(recordFor(decodeProgress(old), 7)?.bestScore).toBe(88);
  });

  it("gives empty progress for corrupt data", () => {
    expect(decodeProgress("{not json")).toEqual(emptyProgress());
    expect(decodeProgress("")).toEqual(emptyProgress());
    expect(decodeProgress(null)).toEqual(emptyProgress());
  });

  it("merges server level results into card progress", () => {
    const server = serverResultsByRhyme([
      { levelKey: "rhyme-7", bestStars: 3, completions: 2 },
      { levelKey: "level-1", bestStars: 1, completions: 1 },
    ]);
    expect([...server.keys()]).toEqual([7]);
    expect(cardProgress(null, server.get(7))).toEqual({ done: true, stars: 3, bestScore: null });
    const rec = { rhymeId: 7, bestScore: 70, stars: 1, timesCompleted: 1, lastScore: 70, bestWordsCaught: 3 };
    expect(cardProgress(rec, undefined)).toEqual({ done: true, stars: 1, bestScore: 70 });
    expect(cardProgress(null, undefined)).toEqual({ done: false, stars: 0, bestScore: null });
  });
});
