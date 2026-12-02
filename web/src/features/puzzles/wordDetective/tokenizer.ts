/** Splits a word into grid tiles and supplies filler tiles, per language — port of mobile `WordTokenizer.kt`. */
import type { DetectiveLanguage } from "./model";

export interface WordTokenizer {
  /** Tiles of [word] in reading order, or null when the word contains something that is not a valid tile. */
  tokens(word: string): string[] | null;
  /** Tiles used to fill empty cells (look natural in that language). */
  readonly fillers: readonly string[];
}

/** English: one uppercase letter per tile. */
export const EnglishTokenizer: WordTokenizer = {
  tokens(word: string): string[] | null {
    const w = word.trim().toUpperCase();
    if (w.length === 0) return null;
    const out: string[] = [];
    for (let i = 0; i < w.length; i++) {
      const c = w.charCodeAt(i);
      if (c < 65 || c > 90) return null; // 'A'..'Z'
      out.push(w[i]);
    }
    return out;
  },
  /** Letter frequency in children's English, so the grid looks like words but is easy to scan. */
  fillers: "AAAABBCCDDEEEEEFFGGHHIIIIKLLLMMNNNOOOOPPRRRSSSTTTTUUWY".split(""),
};

const VIRAMA = 0x0bcd;
const AYTHAM = 0x0b83;
const isVowel = (c: number) => c >= 0x0b85 && c <= 0x0b94; // அ..ஔ
const isConsonant = (c: number) => c >= 0x0b95 && c <= 0x0bb9; // க..ஹ
const isVowelSign = (c: number) => (c >= 0x0bbe && c <= 0x0bcc) || c === 0x0bd7; // ா..ௌ, ௗ
const isMark = (c: number) => isVowelSign(c) || c === VIRAMA;

/**
 * Tamil: one grapheme per tile — an independent vowel, ஃ, or a consonant with at most one following vowel sign or the
 * pulli. Split two-part vowel signs (ெ + ா → ொ, ே + ா → ோ, ெ + ௗ → ௌ) are composed first.
 */
export const TamilTokenizer: WordTokenizer & { normalize(s: string): string } = {
  normalize(s: string): string {
    return s.split("ொ").join("ொ").split("ோ").join("ோ").split("ௌ").join("ௌ");
  },
  tokens(word: string): string[] | null {
    const w = TamilTokenizer.normalize(word.trim());
    if (w.length === 0) return null;
    const out: string[] = [];
    for (let i = 0; i < w.length; i++) {
      const c = w.charCodeAt(i);
      if (isMark(c)) {
        if (out.length === 0) return null;
        const last = out[out.length - 1];
        // A consonant takes at most one vowel sign or pulli; anything else is not a valid grapheme.
        if (last.length !== 1 || !isConsonant(last.charCodeAt(0))) return null;
        out[out.length - 1] = last + w[i];
      } else if (isConsonant(c) || isVowel(c) || c === AYTHAM) {
        out.push(w[i]);
      } else {
        return null;
      }
    }
    return out;
  },
  /** Common Tamil syllables (uyirmei), a few vowels and pulli consonants — natural-looking fillers. */
  fillers: [
    "க", "கா", "கி", "கு", "கை", "ச", "சா", "சி", "சு", "ட", "டி", "டு", "த", "தா", "தி", "து", "தை",
    "ப", "பா", "பி", "பு", "பூ", "ம", "மா", "மி", "மு", "மை", "ய", "யா", "ர", "ரா", "ரு", "ல", "லா",
    "லி", "வ", "வா", "வி", "வு", "ள", "ளி", "ன", "னை", "ண", "ந", "நா", "நி", "ற", "றி", "ழ",
    "அ", "ஆ", "இ", "உ", "எ", "ஒ", "க்", "ம்", "ன்", "ல்", "ர்", "ட்", "ப்", "த்", "ங்", "ண்",
  ],
};

export const tokenizerFor = (l: DetectiveLanguage): WordTokenizer => (l === "ta" ? TamilTokenizer : EnglishTokenizer);
