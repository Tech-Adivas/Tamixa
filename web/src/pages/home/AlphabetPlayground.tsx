import { useCallback, useEffect, useRef, useState, type CSSProperties, type PointerEvent } from "react";
import { AnimatePresence, motion } from "motion/react";
import { Check, Eraser, Volume2 } from "lucide-react";
import { LETTERS, type Letter } from "./content";
import { TAMIL_FONT, ensureTamilFont } from "./fonts";
import { recordActivity } from "./progress";
import { Reveal, SectionHead, VoiceNotice } from "./ui";
import { useSpeech } from "./useSpeech";

/** Block colour with a text colour that keeps strong contrast (plum on light colours, white on purple). */
const BLOCK_COLORS = [
  { bg: "#FFD447", ink: "#2E2055" },
  { bg: "#6ACDFF", ink: "#2E2055" },
  { bg: "#7138DB", ink: "#FFFFFF" },
  { bg: "#62D99B", ink: "#2E2055" },
  { bg: "#FF934A", ink: "#2E2055" },
  { bg: "#FF69AC", ink: "#2E2055" },
];

/* ----------------------------------------------------------- tracing */

const TRACE_SIZE = 280;
const BRUSH = 26;

function distToSegment(px: number, py: number, ax: number, ay: number, bx: number, by: number) {
  const dx = bx - ax;
  const dy = by - ay;
  const len = dx * dx + dy * dy;
  const t = len ? Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / len)) : 0;
  return Math.hypot(px - (ax + t * dx), py - (ay + t * dy));
}

function TraceCanvas({ letter, onTraced }: { letter: Letter; onTraced: () => void }) {
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const targets = useRef<{ x: number; y: number }[]>([]);
  const covered = useRef<Set<number>>(new Set());
  const last = useRef<{ x: number; y: number } | null>(null);
  const [coverage, setCoverage] = useState(0);
  const [done, setDone] = useState(false);

  const drawGuide = useCallback(async () => {
    const canvas = canvasRef.current;
    const ctx = canvas?.getContext("2d");
    if (!canvas || !ctx) return;
    await ensureTamilFont();
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    canvas.width = TRACE_SIZE * dpr;
    canvas.height = TRACE_SIZE * dpr;
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    ctx.clearRect(0, 0, TRACE_SIZE, TRACE_SIZE);
    const font = `800 ${Math.round(TRACE_SIZE * 0.62)}px ${TAMIL_FONT}`;
    ctx.font = font;
    ctx.textAlign = "center";
    ctx.textBaseline = "middle";
    ctx.fillStyle = "#efe6ff";
    ctx.fillText(letter.letter, TRACE_SIZE / 2, TRACE_SIZE * 0.56);
    ctx.setLineDash([8, 8]);
    ctx.lineWidth = 2.5;
    ctx.strokeStyle = "#7138DB";
    ctx.strokeText(letter.letter, TRACE_SIZE / 2, TRACE_SIZE * 0.56);
    ctx.setLineDash([]);

    // Sample the letter's pixels so tracing coverage can be measured honestly.
    const mask = document.createElement("canvas");
    mask.width = TRACE_SIZE;
    mask.height = TRACE_SIZE;
    const m = mask.getContext("2d");
    if (!m) return;
    m.font = font;
    m.textAlign = "center";
    m.textBaseline = "middle";
    m.fillText(letter.letter, TRACE_SIZE / 2, TRACE_SIZE * 0.56);
    const data = m.getImageData(0, 0, TRACE_SIZE, TRACE_SIZE).data;
    const pts: { x: number; y: number }[] = [];
    for (let y = 0; y < TRACE_SIZE; y += 5) {
      for (let x = 0; x < TRACE_SIZE; x += 5) {
        if (data[(y * TRACE_SIZE + x) * 4 + 3] > 128) pts.push({ x, y });
      }
    }
    targets.current = pts;
    covered.current = new Set();
    setCoverage(0);
    setDone(false);
  }, [letter]);

  useEffect(() => {
    void drawGuide();
  }, [drawGuide]);

  const point = (e: PointerEvent<HTMLCanvasElement>) => {
    const r = e.currentTarget.getBoundingClientRect();
    return { x: ((e.clientX - r.left) / r.width) * TRACE_SIZE, y: ((e.clientY - r.top) / r.height) * TRACE_SIZE };
  };

  const strokeTo = (p: { x: number; y: number }) => {
    const ctx = canvasRef.current?.getContext("2d");
    const from = last.current ?? p;
    if (ctx) {
      ctx.strokeStyle = "rgba(113, 56, 219, 0.7)";
      ctx.lineWidth = BRUSH;
      ctx.lineCap = "round";
      ctx.lineJoin = "round";
      ctx.beginPath();
      ctx.moveTo(from.x, from.y);
      ctx.lineTo(p.x, p.y);
      ctx.stroke();
    }
    targets.current.forEach((t, i) => {
      if (!covered.current.has(i) && distToSegment(t.x, t.y, from.x, from.y, p.x, p.y) <= BRUSH / 2) covered.current.add(i);
    });
    last.current = p;
    const total = targets.current.length || 1;
    const c = covered.current.size / total;
    setCoverage(c);
    if (c >= 0.65 && !done) {
      setDone(true);
      recordActivity("trace", letter.letter);
      onTraced();
    }
  };

  return (
    <div className="tx-trace">
      <canvas
        ref={canvasRef}
        className="tx-trace-canvas"
        width={TRACE_SIZE}
        height={TRACE_SIZE}
        aria-label={`Tracing area for the letter ${letter.letter}. Draw over the dotted letter with your finger or mouse.`}
        role="img"
        onPointerDown={(e) => {
          e.currentTarget.setPointerCapture(e.pointerId);
          last.current = null;
          strokeTo(point(e));
        }}
        onPointerMove={(e) => {
          if (e.buttons === 0 && e.pointerType === "mouse") return;
          if (!e.currentTarget.hasPointerCapture(e.pointerId)) return;
          strokeTo(point(e));
        }}
        onPointerUp={() => (last.current = null)}
      />
      <div className="tx-trace-bar">
        <div className="tx-progress" aria-hidden>
          <span className="tx-progress-fill" style={{ width: `${Math.min(100, (coverage / 0.65) * 100)}%` }} />
        </div>
        <button type="button" className="tx-ctrl" onClick={() => void drawGuide()} aria-label="Clear and try again">
          <Eraser size={18} aria-hidden />
        </button>
      </div>
      <p className="tx-trace-status" aria-live="polite">
        {done ? (
          <>
            <Check size={18} aria-hidden /> Wonderful tracing! ✨
          </>
        ) : (
          "Trace over the dotted letter"
        )}
      </p>
    </div>
  );
}

/* ------------------------------------------------------------ matching */

function questionFor(round: number) {
  const answer = LETTERS[(round * 5 + 2) % LETTERS.length];
  const others = [LETTERS[(round * 5 + 6) % LETTERS.length], LETTERS[(round * 5 + 9) % LETTERS.length]];
  const options = [answer, ...others];
  const shift = round % 3;
  return { answer, options: [...options.slice(shift), ...options.slice(0, shift)] };
}

function MatchGame({ speak }: { speak: (l: Letter) => void }) {
  const [round, setRound] = useState(0);
  const [feedback, setFeedback] = useState<{ pick: string; ok: boolean } | null>(null);
  const { answer, options } = questionFor(round);

  useEffect(() => {
    if (!feedback?.ok) return;
    const id = window.setTimeout(() => {
      setFeedback(null);
      setRound((r) => r + 1);
    }, 1200);
    return () => window.clearTimeout(id);
  }, [feedback]);

  const pick = (l: Letter) => {
    if (feedback?.ok) return;
    const ok = l.letter === answer.letter;
    setFeedback({ pick: l.letter, ok });
    if (ok) recordActivity("match");
  };

  return (
    <div className="tx-match">
      <div className="tx-match-q">
        <span className="tx-match-emoji" aria-hidden>
          {answer.emoji}
        </span>
        <p>
          Which letter does{" "}
          <strong lang="ta" className="tx-match-word">
            {answer.word}
          </strong>{" "}
          <span className="tx-match-meaning">({answer.meaning})</span> start with?
        </p>
        <button type="button" className="tx-ctrl" onClick={() => speak(answer)} aria-label={`Hear the word ${answer.wordTr}`}>
          <Volume2 size={18} aria-hidden />
        </button>
      </div>
      <div className="tx-match-options">
        {options.map((o) => {
          const state = feedback?.pick === o.letter ? (feedback.ok ? " is-right" : " is-wrong") : "";
          return (
            <button key={`${round}-${o.letter}`} type="button" className={`tx-match-option${state}`} onClick={() => pick(o)} lang="ta" aria-label={`Letter ${o.tr}`}>
              {o.letter}
            </button>
          );
        })}
      </div>
      <p className="tx-match-feedback" aria-live="polite">
        {feedback ? (feedback.ok ? "Yes! Well done! 🎉" : "Almost! Try another one 💪") : " "}
      </p>
    </div>
  );
}

/* ---------------------------------------------------------- playground */

export function AlphabetPlayground() {
  const [selected, setSelected] = useState<Letter>(LETTERS[0]);
  const [bounce, setBounce] = useState(0);
  const speech = useSpeech();

  const speakLetter = (l: Letter) => {
    speech.play(
      [
        { text: l.letter, lang: "ta" },
        { text: l.word, lang: "ta" },
        { text: `${l.wordTr} means ${l.meaning}`, lang: "en" },
      ],
      0,
      { rate: 0.8 },
    );
  };

  const speakWord = (l: Letter) => speech.play([{ text: l.word, lang: "ta" }, { text: l.meaning, lang: "en" }], 0, { rate: 0.8 });

  const choose = (l: Letter) => {
    setSelected(l);
    setBounce((b) => b + 1);
    recordActivity("letter", l.letter);
    speakLetter(l);
  };

  return (
    <section id="alphabet" className="tx-section tx-alphabet" aria-labelledby="tx-alphabet-title">
      <SectionHead
        id="tx-alphabet-title"
        eyebrow="Learn Tamil"
        tamil="எழுத்து விளையாட்டு"
        title="The Tamil Alphabet Playground"
        sub="Tap a letter block to hear it, see a word that starts with it, then trace it and play the matching game."
      />

      <div className="tx-abc-grid">
        <Reveal className="tx-abc-blocks">
          <p className="tx-abc-label">
            <span lang="ta">உயிர் எழுத்துகள்</span> · Vowels
          </p>
          <div className="tx-blocks">
            {LETTERS.map((l, i) => (
              <button
                key={l.letter}
                type="button"
                className={`tx-block${l.letter === selected.letter ? " is-selected" : ""}`}
                style={{ "--block": BLOCK_COLORS[i % BLOCK_COLORS.length].bg, "--block-ink": BLOCK_COLORS[i % BLOCK_COLORS.length].ink, "--i": i } as CSSProperties}
                onClick={() => choose(l)}
                aria-label={`Letter ${l.tr}, as in ${l.wordTr}`}
                aria-pressed={l.letter === selected.letter}
              >
                <motion.span
                  key={l.letter === selected.letter ? bounce : 0}
                  className="tx-block-face"
                  lang="ta"
                  initial={l.letter === selected.letter && bounce > 0 ? { y: 0, scale: 1 } : false}
                  animate={l.letter === selected.letter && bounce > 0 ? { y: [0, -22, 0, -8, 0], scale: [1, 1.12, 0.96, 1.04, 1] } : undefined}
                  transition={{ duration: 0.7 }}
                >
                  {l.letter}
                </motion.span>
              </button>
            ))}
          </div>
        </Reveal>

        <Reveal className="tx-abc-card" delay={0.08}>
          <AnimatePresence mode="wait">
            <motion.div
              key={selected.letter}
              className="tx-abc-card-inner"
              initial={{ opacity: 0, y: 20, scale: 0.95 }}
              animate={{ opacity: 1, y: 0, scale: 1 }}
              exit={{ opacity: 0, y: -12 }}
              transition={{ duration: 0.35 }}
            >
              <span className="tx-abc-big" lang="ta">
                {selected.letter}
              </span>
              <span className="tx-abc-sound">sounds like “{selected.tr}”</span>
              <span className="tx-abc-emoji" aria-hidden>
                {selected.emoji}
              </span>
              <span className="tx-abc-word" lang="ta">
                {selected.word}
              </span>
              <span className="tx-abc-word-tr">
                {selected.wordTr} · {selected.meaning}
              </span>
              <button type="button" className="tx-btn tx-btn--primary" onClick={() => speakLetter(selected)} disabled={!speech.supported}>
                <Volume2 size={18} aria-hidden /> Hear it again
              </button>
            </motion.div>
          </AnimatePresence>
        </Reveal>
      </div>

      <div className="tx-abc-games">
        <Reveal className="tx-game-card">
          <h3 className="tx-game-title">
            ✍️ Trace <span lang="ta">{selected.letter}</span>
          </h3>
          <TraceCanvas letter={selected} onTraced={() => setBounce((b) => b + 1)} />
        </Reveal>
        <Reveal className="tx-game-card" delay={0.08}>
          <h3 className="tx-game-title">🧩 Letter Match</h3>
          <MatchGame speak={speakWord} />
        </Reveal>
      </div>
      <VoiceNotice supported={speech.supported} voicesLoaded={speech.voicesLoaded} hasTamilVoice={speech.hasTamilVoice} />
    </section>
  );
}
