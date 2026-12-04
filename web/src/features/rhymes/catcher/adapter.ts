/**
 * Maps an existing rhyme (+ its narration) into the Rhymes Catcher gameplay format and plans the session's blanks —
 * port of mobile `RhymeCatcherAdapter.kt` (`RhymeCatcherAdapter` + `ChallengePlanner`).
 */
import type { RhymeDetail, RhymeLine, RhymeNarration, RhymeWordTiming } from "../api";
import { seededRandom, shuffled } from "./random";

/** One lyric word with its real narration timing when the server provided one. */
export interface CatcherWord {
  index: number;
  line: number;
  /** As written in the lyrics (keeps punctuation, e.g. "star,"). */
  text: string;
  /** Lower-case letters/digits (+ Indic vowel signs) only, for matching. */
  key: string;
  startMs: number | null;
  endMs: number | null;
}

export interface CatcherLine {
  index: number;
  verse: number;
  text: string;
  firstWord: number;
  lastWord: number;
}

/** Inclusive word index range (Kotlin `IntRange`). */
export interface WordRange {
  first: number;
  last: number;
}

export type ChallengeType = "MissingLine" | "MissingPhrase";

export interface CatcherChallenge {
  index: number;
  type: ChallengeType;
  line: number;
  words: WordRange;
  expectedText: string;
  pauseAtMs: number | null;
  gapStartMs: number | null;
  gapEndMs: number | null;
  lineStartMs: number | null;
}

export interface CatcherRhyme {
  rhymeId: number;
  title: string;
  language: string;
  category: string;
  coverImageUrl: string | null;
  lyricsVersion: number;
  lines: CatcherLine[];
  words: CatcherWord[];
  audioUrl: string | null;
  durationMs: number | null;
  /** READY / PENDING / FAILED / UNAVAILABLE / NO_AUDIO */
  timingStatus: string;
  challenges: CatcherChallenge[];
}

export const lineWordCount = (l: CatcherLine) => l.lastWord - l.firstWord + 1;
export const rangeIndices = (r: WordRange): number[] => Array.from({ length: r.last - r.first + 1 }, (_, i) => r.first + i);
export const inRange = (r: WordRange, i: number) => i >= r.first && i <= r.last;
export const lineRange = (l: CatcherLine): WordRange => ({ first: l.firstWord, last: l.lastWord });
export const challengeWordCount = (c: CatcherChallenge) => c.words.last - c.words.first + 1;

export function challengeSynced(c: CatcherChallenge): boolean {
  return c.pauseAtMs != null && c.gapStartMs != null && c.gapEndMs != null && c.lineStartMs != null;
}

/** True when the narration has real word timings for (nearly) every word. */
export function rhymeSynced(r: CatcherRhyme): boolean {
  return r.timingStatus === "READY" && r.words.length > 0 && r.words.filter((w) => w.startMs != null).length * 10 >= r.words.length * 9;
}

/** Narration pauses this long before the first hidden word so the word itself is not heard. */
export const PAUSE_LEAD_MS = 140;
const LOOKAHEAD = 4;

const KEY_CHAR = /[\p{L}\p{N}\p{Mn}\p{Mc}]/u;

/** Matching key: lower-case, apostrophes dropped, letters/digits and combining vowel signs only. */
export function wordKey(word: string): string {
  return Array.from(word.toLowerCase().replace(/['’]/g, ""))
    .filter((c) => KEY_CHAR.test(c))
    .join("");
}

/** Lines (with verses) and their words, in reading order. Lines come from the server; fall back to the lyrics. */
export function wordsOf(detail: RhymeDetail): { lines: CatcherLine[]; words: CatcherWord[] } {
  let source: RhymeLine[] = detail.lines;
  if (source.length === 0) {
    let verse = 0;
    source = [];
    for (const raw of detail.lyrics.split(/\r\n|\n|\r/)) {
      const t = raw.trim();
      if (t === "") verse++;
      else source.push({ text: t, verse });
    }
  }
  const lines: CatcherLine[] = [];
  const words: CatcherWord[] = [];
  for (const line of source) {
    const pieces = line.text.split(/\s+/).filter((p) => wordKey(p) !== "");
    if (pieces.length === 0) continue;
    const first = words.length;
    for (const p of pieces) words.push({ index: words.length, line: lines.length, text: p, key: wordKey(p), startMs: null, endMs: null });
    lines.push({ index: lines.length, verse: line.verse, text: line.text, firstWord: first, lastWord: words.length - 1 });
  }
  return { lines, words };
}

/** Attaches real word timings in order; a word the aligner skipped or split stays untimed — never guessed. */
export function attachTimings(words: CatcherWord[], timings: RhymeWordTiming[]): CatcherWord[] {
  if (timings.length === 0) return words;
  const keys = timings.map((t) => wordKey(t.text));
  let j = 0;
  return words.map((w) => {
    let found = -1;
    for (let k = j; k < keys.length && k < j + LOOKAHEAD; k++) {
      if (keys[k] !== "" && keys[k] === w.key) {
        found = k;
        break;
      }
    }
    if (found < 0) return w;
    j = found + 1;
    const t = timings[found];
    return t.endMs > t.startMs && t.startMs >= 0 ? { ...w, startMs: t.startMs, endMs: t.endMs } : w;
  });
}

// ------------------------------------------------------------------------------------------ planner

export const MAX_LINE_WORDS = 7;
export const PHRASE_WORDS = 4;
export const MAX_BLANKS = 3;

/** Rough spoken length when the narration duration is unknown. */
export function estimateDurationMs(lines: CatcherLine[], words: CatcherWord[]): number {
  return words.length * 430 + lines.length * 450;
}

/** Short and medium rhymes (up to 2 minutes): 2 blanks; longer rhymes: 3. */
export function blankCount(durationMs: number, eligibleLines: number): number {
  const wanted = durationMs > 120_000 || eligibleLines >= 12 ? 3 : 2;
  return Math.min(wanted, eligibleLines, MAX_BLANKS);
}

export function planChallenges(
  lines: CatcherLine[],
  words: CatcherWord[],
  durationMs: number | null,
  seed: number,
  avoidLines: ReadonlySet<number> = new Set(),
): CatcherChallenge[] {
  if (lines.length === 0) return [];
  const rng = seededRandom(seed);
  // The child hears the first line before any blank (unless the rhyme is very short).
  const eligible = lines.filter((l) => (l.index > 0 || lines.length <= 2) && lineWordCount(l) >= 2);
  if (eligible.length === 0) return [];
  const count = blankCount(durationMs ?? estimateDurationMs(lines, words), eligible.length);
  const textKey = (l: CatcherLine) => rangeIndices(lineRange(l)).map((i) => words[i].key).join(" ");

  // Prefer lines not used last time; then any. Keep a gap between blanks so the child hears context.
  const ordered = shuffled(eligible, rng).sort((a, b) => (avoidLines.has(a.index) ? 1 : 0) - (avoidLines.has(b.index) ? 1 : 0));
  const picked: CatcherLine[] = [];
  const usedText = new Set<string>();
  for (const minGap of [2, 1]) {
    for (const line of ordered) {
      if (picked.length === count) break;
      if (picked.includes(line) || usedText.has(textKey(line))) continue;
      if (picked.some((p) => Math.abs(p.index - line.index) < minGap)) continue;
      picked.push(line);
      usedText.add(textKey(line));
    }
  }
  return challengesFromLines(lines, words, picked.map((l) => l.index));
}

/** Challenges for exactly these lines (used to rebuild or resume a session with the same blanks). */
export function challengesFromLines(lines: CatcherLine[], words: CatcherWord[], lineIndices: number[]): CatcherChallenge[] {
  return [...new Set(lineIndices)]
    .filter((i) => i >= 0 && i < lines.length && lineWordCount(lines[i]) >= 2)
    .sort((a, b) => a - b)
    .map((i, k) => {
      const line = lines[i];
      const long = lineWordCount(line) > MAX_LINE_WORDS;
      const type: ChallengeType = long ? "MissingPhrase" : "MissingLine";
      const range: WordRange = long ? { first: line.lastWord - PHRASE_WORDS + 1, last: line.lastWord } : lineRange(line);
      return buildChallenge(k, type, line, range, words);
    });
}

function buildChallenge(k: number, type: ChallengeType, line: CatcherLine, range: WordRange, words: CatcherWord[]): CatcherChallenge {
  const first = words[range.first];
  const last = words[range.last];
  const lineStart = words[line.firstWord].startMs;
  const synced = first.startMs != null && last.endMs != null && lineStart != null && rangeIndices(range).every((i) => words[i].startMs != null);
  return {
    index: k,
    type,
    line: line.index,
    words: range,
    expectedText: rangeIndices(range).map((i) => words[i].text).join(" "),
    pauseAtMs: synced ? Math.max(0, (first.startMs as number) - PAUSE_LEAD_MS) : null,
    gapStartMs: synced ? first.startMs : null,
    gapEndMs: synced ? last.endMs : null,
    lineStartMs: synced ? lineStart : null,
  };
}

export interface BuildOptions {
  /** Picks this session's blanks (fresh per session; saved so a resumed session keeps them). */
  seed?: number;
  /** Lines blanked in the previous session. */
  avoidLines?: ReadonlySet<number>;
  /** The exact blank lines of a session being resumed / rebuilt (overrides [seed]). */
  fixedBlankLines?: number[] | null;
}

export function buildCatcherRhyme(detail: RhymeDetail, narration: RhymeNarration | null, opts: BuildOptions = {}): CatcherRhyme {
  const { lines, words } = wordsOf(detail);
  const timed = narration && narration.timingStatus === "READY" ? attachTimings(words, narration.words) : words;
  const durationMs = narration && narration.durationSeconds > 0 ? narration.durationSeconds * 1000 : null;
  const challenges = opts.fixedBlankLines
    ? challengesFromLines(lines, timed, opts.fixedBlankLines)
    : planChallenges(lines, timed, durationMs, opts.seed ?? detail.id, opts.avoidLines);
  return {
    rhymeId: detail.id,
    title: detail.title,
    language: detail.language,
    category: detail.category,
    coverImageUrl: detail.coverImageUrl ?? null,
    lyricsVersion: detail.lyricsVersion,
    lines,
    words: timed,
    audioUrl: narration?.audioUrl ?? null,
    durationMs,
    timingStatus: narration?.timingStatus ?? "NO_AUDIO",
    challenges,
  };
}
