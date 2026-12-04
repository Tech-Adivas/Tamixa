import { useEffect, useState, type RefObject } from "react";

/** Splits a story text into paragraphs (blank lines between them). */
export function paragraphs(text: string) {
  return text
    .split(/\n\s*\n/)
    .map((p) => p.trim())
    .filter(Boolean);
}

/**
 * Split timed sentences into subtitle lines of at most `maxChars` characters (whole words), each with its
 * share of the sentence's time (by length), so a subtitle is always one line.
 */
export function subtitleLines(
  parts: { start: number; end: number; text: string }[],
  maxChars: number,
): { start: number; end: number; text: string }[] {
  const lines: { start: number; end: number; text: string }[] = [];
  for (const part of parts) {
    const pieces: string[] = [];
    let line = "";
    for (const word of part.text.split(/\s+/).filter(Boolean)) {
      if (line && line.length + 1 + word.length > maxChars) {
        pieces.push(line);
        line = word;
      } else {
        line = line ? `${line} ${word}` : word;
      }
    }
    if (line) pieces.push(line);
    // Even the pieces out: a long sentence becomes lines of similar length, not one full and one short.
    const balanced =
      pieces.length > 1 ? balance(part.text, pieces.length) : pieces;
    const total = balanced.reduce((n, t) => n + t.length, 0) || 1;
    let t = part.start;
    for (const text of balanced) {
      const end = t + ((part.end - part.start) * text.length) / total;
      lines.push({ start: t, end, text });
      t = end;
    }
  }
  return lines;
}

/** Split `text` into `count` runs of whole words of about equal length. */
function balance(text: string, count: number): string[] {
  const words = text.split(/\s+/).filter(Boolean);
  const target = text.length / count;
  const out: string[] = [];
  let line = "";
  for (const word of words) {
    const next = line ? `${line} ${word}` : word;
    if (
      line &&
      out.length < count - 1 &&
      next.length > target &&
      Math.abs(next.length - target) > Math.abs(line.length - target)
    ) {
      out.push(line);
      line = word;
    } else {
      line = next;
    }
  }
  if (line) out.push(line);
  return out;
}

/** How many characters fit on one subtitle line across the picture (follows its width). */
export function useLineChars(ref: RefObject<HTMLElement | null>) {
  const [chars, setChars] = useState(60);
  useEffect(() => {
    const el = ref.current;
    if (!el || typeof ResizeObserver === "undefined") return;
    const ro = new ResizeObserver(([entry]) => {
      const width = entry.contentRect.width;
      // About the width of one Tamil letter at the subtitle size (smaller text on a phone).
      const letter = width <= 760 ? 10.5 : 14;
      setChars(Math.max(18, Math.floor((width * 0.86) / letter)));
    });
    ro.observe(el);
    return () => ro.disconnect();
  }, [ref]);
  return chars;
}
