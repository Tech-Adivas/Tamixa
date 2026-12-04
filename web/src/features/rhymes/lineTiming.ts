/**
 * Approximate read-along — port of mobile `RhymeLineTiming`: which lyric line is being spoken at a position.
 * Each line gets a share of the audio proportional to its length plus a fixed pause (longer between verses).
 */
import type { RhymeLine } from "./api";

const PAUSE_WEIGHT = 6.0;
const VERSE_PAUSE_WEIGHT = 14.0;
const LEAD_IN_FRACTION = 0.03;

/** Start time (ms) of each line for a narration of [durationMs]. */
export function lineStarts(lines: RhymeLine[], durationMs: number): number[] {
  if (lines.length === 0 || durationMs <= 0) return lines.map(() => 0);
  const weights = lines.map((line, i) => {
    const verseBreak = i > 0 && lines[i - 1].verse !== line.verse;
    return line.text.length + PAUSE_WEIGHT + (verseBreak ? VERSE_PAUSE_WEIGHT : 0);
  });
  const leadIn = durationMs * LEAD_IN_FRACTION;
  const total = weights.reduce((a, b) => a + b, 0);
  let acc = 0;
  return weights.map((w) => {
    const start = leadIn + (durationMs - leadIn) * (acc / total);
    acc += w;
    return Math.trunc(start);
  });
}

/** Index of the line being spoken, or -1 before narration starts. */
export function lineIndexAt(lines: RhymeLine[], positionMs: number, durationMs: number): number {
  if (lines.length === 0 || durationMs <= 0 || positionMs <= 0) return -1;
  const starts = lineStarts(lines, durationMs);
  let idx = -1;
  starts.forEach((s, i) => {
    if (s <= positionMs) idx = i;
  });
  return Math.max(idx, 0);
}

/** "m:ss" clock (mobile `clock`). */
export function clock(ms: number): string {
  const s = Math.max(0, Math.floor(ms / 1000));
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, "0")}`;
}
