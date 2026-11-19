import { useState, type CSSProperties } from "react";
import { AYTHAM, CONSONANTS, VOWELS } from "./reference";
import { Reveal, SectionHead, VoiceNotice } from "./SectionUi";
import { useSpeech } from "./useSpeech";

const VOWEL_TR = ["a", "aa", "i", "ii", "u", "uu", "e", "ee", "ai", "o", "oo", "au"];
const CONSONANT_TR = ["k", "ng", "ch", "nj", "ṭ", "ṇ", "th", "n", "p", "m", "y", "r", "l", "v", "zh", "ḷ", "ṟ", "ṉ"];
/** க combined with each vowel: the pattern that produces all 216 vowel-consonants. */
const KA_ROW = ["க", "கா", "கி", "கீ", "கு", "கூ", "கெ", "கே", "கை", "கொ", "கோ", "கௌ"];

/**
 * Tamil letters drifting behind the script section. x/y place each letter (% of the section),
 * dx/dy set how far and which way it drifts (vw/vh), so letters move toward every side.
 */
const DRIFT_LETTERS: { ch: string; x: number; y: number; size: number; dx: number; dy: number; dur: number; delay: number }[] = [
  { ch: "அ", x: 6, y: 10, size: 7, dx: 6, dy: 4, dur: 18, delay: 0 },
  { ch: "க", x: 22, y: 72, size: 5, dx: -4, dy: -8, dur: 22, delay: -4 },
  { ch: "ழ", x: 38, y: 18, size: 6, dx: 0, dy: 10, dur: 20, delay: -8 },
  { ch: "த", x: 54, y: 88, size: 4.5, dx: 8, dy: 0, dur: 16, delay: -2 },
  { ch: "ம", x: 70, y: 8, size: 5.5, dx: -7, dy: 6, dur: 24, delay: -10 },
  { ch: "ஆ", x: 88, y: 40, size: 7, dx: -6, dy: -5, dur: 19, delay: -6 },
  { ch: "ஞ", x: 12, y: 46, size: 4, dx: 9, dy: -3, dur: 21, delay: -12 },
  { ch: "ண", x: 94, y: 78, size: 5, dx: -9, dy: -6, dur: 17, delay: -3 },
  { ch: "இ", x: 46, y: 52, size: 5, dx: -5, dy: 8, dur: 23, delay: -9 },
  { ch: "ஔ", x: 78, y: 62, size: 4.5, dx: 4, dy: -9, dur: 20, delay: -14 },
  { ch: "ங", x: 30, y: 34, size: 3.5, dx: -8, dy: 5, dur: 15, delay: -5 },
  { ch: "ஃ", x: 62, y: 30, size: 4, dx: 6, dy: 7, dur: 18, delay: -11 },
  { ch: "ற", x: 4, y: 90, size: 5.5, dx: 7, dy: -7, dur: 22, delay: -7 },
  { ch: "ஊ", x: 84, y: 14, size: 4, dx: 0, dy: -8, dur: 16, delay: -13 },
];

export function ScriptSection() {
  const [current, setCurrent] = useState<string | null>(null);
  const speech = useSpeech(() => setCurrent(null));

  const say = (letter: string) => {
    setCurrent(letter);
    const ok = speech.play([{ text: letter, lang: "ta" }], 0, { rate: 0.75, onEnd: () => setCurrent(null) });
    if (!ok) setCurrent(null);
  };

  const tile = (letter: string, tr: string, kind: string) => (
    <li key={letter}>
      <button type="button" className={`tx-letter${current === letter ? " is-speaking" : ""}`} onClick={() => say(letter)} aria-label={`${kind} ${tr}`}>
        <span lang="ta">{letter}</span>
        <small>{tr}</small>
      </button>
    </li>
  );

  return (
    <section id="script" className="tx-section tx-script" aria-labelledby="tx-script-title">
      <div className="tx-script-letters" aria-hidden>
        {DRIFT_LETTERS.map((l) => (
          <span
            key={l.ch}
            lang="ta"
            className="tx-drift-letter"
            style={
              {
                left: `${l.x}%`,
                top: `${l.y}%`,
                fontSize: `clamp(${(l.size * 0.55).toFixed(2)}rem, ${l.size}vw, ${l.size * 1.4}rem)`,
                "--dx": `${l.dx}vw`,
                "--dy": `${l.dy}vh`,
                animationDuration: `${l.dur}s`,
                animationDelay: `${l.delay}s`,
              } as CSSProperties
            }
          >
            {l.ch}
          </span>
        ))}
      </div>
      <SectionHead
        id="tx-script-title"
        eyebrow="The script"
        tamil="தமிழ் எழுத்துகள்"
        title="247 letters from 31 building blocks"
        sub="12 vowels and 18 consonants combine into 216 vowel-consonants; with the special letter ஃ, that makes 247. Select a letter to hear it."
      />

      <div className="tx-script-grid">
        <Reveal className="tx-script-panel">
          <h3 className="tx-script-head">
            <span lang="ta">உயிர் எழுத்துகள்</span> Vowels <span className="tx-count">12</span>
          </h3>
          <ul className="tx-letters">{VOWELS.map((v, i) => tile(v, VOWEL_TR[i], "Vowel"))}</ul>
        </Reveal>
        <Reveal className="tx-script-panel" delay={0.06}>
          <h3 className="tx-script-head">
            <span lang="ta">மெய் எழுத்துகள்</span> Consonants <span className="tx-count">18</span>
          </h3>
          <ul className="tx-letters">{CONSONANTS.map((c, i) => tile(c, CONSONANT_TR[i], "Consonant"))}</ul>
        </Reveal>
      </div>

      <Reveal className="tx-script-panel tx-script-combo">
        <h3 className="tx-script-head">
          <span lang="ta">உயிர்மெய்</span> How they combine <span className="tx-count">216</span>
        </h3>
        <p className="tx-script-note">
          Each consonant joins each vowel. Here is <span lang="ta">க்</span> (k) with all twelve vowels; the same pattern
          repeats for all 18 consonants. The special letter <span lang="ta">{AYTHAM}</span> (aytham) completes the set.
        </p>
        <ul className="tx-letters tx-letters--row">{KA_ROW.map((l, i) => tile(l, `k${VOWEL_TR[i]}`, "Letter"))}</ul>
      </Reveal>
      <VoiceNotice supported={speech.supported} voicesLoaded={speech.voicesLoaded} hasTamilVoice={speech.hasTamilVoice} />
    </section>
  );
}
