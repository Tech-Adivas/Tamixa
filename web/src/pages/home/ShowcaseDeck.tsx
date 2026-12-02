import { useCallback, useEffect, useRef, useState } from "react";
import { animate, motion } from "motion/react";
import { Pause, Play } from "lucide-react";
import { useMotionPrefs } from "./MotionPrefsProvider";

type DeckCard = {
  id: string;
  image: string;
  alt: string;
  position?: string;
  note: { label: string; text: string };
};

const CARDS: DeckCard[] = [
  {
    id: "voice",
    image: "/home-art/voice-recording.webp",
    alt: "A mother records a story on her phone while two children listen to it in her voice on a tablet",
    position: "center 45%",
    note: { label: "Your voice:", text: "Record a bedtime story once, and your children can hear it in your voice any time…" },
  },
  {
    id: "story",
    image: "/home-art/stories.webp",
    alt: "An open storybook where a girl and a deer cross a stone bridge towards a castle",
    position: "center 30%",
    note: { label: "Story idea:", text: "A brave girl and her deer friend cross the old stone bridge to find the castle on the hill. Make it a calm bedtime story…" },
  },
  {
    id: "pov",
    image: "/home-art/point-of-view-choice.webp",
    alt: "A child wearing headphones chooses between an ocean adventure and a space adventure",
    position: "center 40%",
    note: { label: "Point of view story:", text: "Your child picks the path, Ocean or Space, and the story follows their choice…" },
  },
  {
    id: "game",
    image: "/home-art/tamixa-game.webp",
    alt: "The Tamixa game: a boy looks out over Tamil villages, rice fields, a temple and a mountain at sunrise",
    note: { label: "Tamixa game:", text: "Step into a Tamil adventure: explore villages, rice fields and temples, level by level…" },
  },
];

// The deck loops: one shuffle every 5 seconds.
const SHUFFLE_EVERY = 5000;
const OUT_MS = 220;

// Where a card sits in the stack: the front card, the card peeking out above it, and the shuffle-out spot.
const FRONT = { x: "0%", y: 0, rotate: 0, scale: 1 };
const BEHIND = { x: "4%", y: -40, rotate: 4, scale: 0.95 };
const BEHIND_2 = { x: "-4%", y: -62, rotate: -4, scale: 0.9 };
const BEHIND_3 = { x: "0%", y: -80, rotate: 0, scale: 0.86 };
const OUT = { x: "18%", y: -12, rotate: 5, scale: 0.97 };

type Pt = [number, number];

/** Keeps the part of a polygon where f(point) >= 0 (one Sutherland–Hodgman step). */
function clipHalf(poly: Pt[], f: (p: Pt) => number): Pt[] {
  const out: Pt[] = [];
  for (let i = 0; i < poly.length; i++) {
    const a = poly[i];
    const b = poly[(i + 1) % poly.length];
    const fa = f(a);
    const fb = f(b);
    if (fa >= 0) out.push(a);
    if (fa >= 0 !== fb >= 0) {
      const t = fa / (fa - fb);
      out.push([a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t]);
    }
  }
  return out;
}

const toClip = (poly: Pt[]) => (poly.length < 3 ? "polygon(0 0, 0 0, 0 0)" : `polygon(${poly.map(([x, y]) => `${x.toFixed(1)}px ${y.toFixed(1)}px`).join(", ")})`);

/**
 * The note's peel at a given progress: the old sheet still lying flat, and the curled-back flap.
 * The fold line runs diagonally in from the top-right corner (where the note's folded corner is).
 */
function peelShapes(w: number, h: number, progress: number) {
  const s = progress * (w + h) * 1.05; // how far the fold has travelled from the corner
  const rect: Pt[] = [
    [0, 0],
    [w, 0],
    [w, h],
    [0, h],
  ];
  const side = ([x, y]: Pt) => w - x + y - s; // >= 0: still flat
  const flat = clipHalf(rect, side);
  const lifted = clipHalf(rect, (q) => -side(q));
  // The lifted part folds back over the fold line, then stays within the note.
  let flap: Pt[] = lifted.map(([x, y]) => [w - s + y, s - w + x]);
  flap = clipHalf(flap, ([x]) => x);
  flap = clipHalf(flap, ([x]) => w - x);
  flap = clipHalf(flap, ([, y]) => y);
  flap = clipHalf(flap, ([, y]) => h - y);
  return { flat: toClip(flat), flap: toClip(flap) };
}

/**
 * A small deck of picture cards that shuffles like playing cards: the front card slides out and tucks
 * in behind, bringing the next one to the front. Shuffles on its own, on click, and pauses on hover.
 */
export function ShowcaseDeck() {
  const { reduced, paused: pagePaused, togglePaused: togglePagePaused } = useMotionPrefs();
  const [order, setOrder] = useState(CARDS.map((c) => c.id));
  const [leaving, setLeaving] = useState<string | null>(null);
  const [userPaused, setUserPaused] = useState(false);
  const busy = useRef(false);
  // Paused only on request (the deck button or the footer's "Pause animations"), never just because the mouse is over it.
  const isPaused = pagePaused || userPaused;
  const auto = !reduced && !isPaused;

  const shuffle = useCallback(() => {
    if (busy.current) return;
    busy.current = true;
    const top = order[0];
    if (reduced) {
      setOrder((o) => [...o.slice(1), o[0]]);
      busy.current = false;
      return;
    }
    setLeaving(top);
    window.setTimeout(() => {
      setOrder((o) => [...o.slice(1), o[0]]);
      setLeaving(null);
      window.setTimeout(() => (busy.current = false), 360);
    }, OUT_MS);
  }, [order, reduced]);

  // A steady beat: the timer is not restarted by each shuffle, so the loop stays at exactly 5 seconds.
  const shuffleRef = useRef(shuffle);
  shuffleRef.current = shuffle;
  useEffect(() => {
    if (!auto) return;
    const id = window.setInterval(() => shuffleRef.current(), SHUFFLE_EVERY);
    return () => window.clearInterval(id);
  }, [auto]);

  // While a card is leaving, the next one is already the front card.
  const visible = leaving ? order.filter((id) => id !== leaving) : order;
  const front = CARDS.find((c) => c.id === visible[0]) ?? CARDS[0];

  // The note peels like a sticky note: the old sheet curls away from its folded corner, uncovering the next.
  const noteRef = useRef<HTMLDivElement>(null);
  const sheetRef = useRef<HTMLDivElement>(null);
  const flapRef = useRef<HTMLDivElement>(null);
  const [peeling, setPeeling] = useState<DeckCard | null>(null);
  const shown = useRef(front);
  useEffect(() => {
    if (shown.current.id === front.id) return;
    const old = shown.current;
    shown.current = front;
    if (reduced) return;
    setPeeling(old);
  }, [front, reduced]);
  useEffect(() => {
    if (!peeling) return;
    const note = noteRef.current;
    if (!note) return;
    const w = note.offsetWidth;
    const h = note.offsetHeight;
    const paint = (v: number) => {
      const { flat, flap } = peelShapes(w, h, v);
      if (sheetRef.current) sheetRef.current.style.clipPath = flat;
      if (flapRef.current) flapRef.current.style.clipPath = flap;
    };
    paint(0);
    const controls = animate(0, 1, { duration: 0.95, ease: [0.5, 0, 0.3, 1], onUpdate: paint, onComplete: () => setPeeling(null) });
    return () => controls.stop();
  }, [peeling]);

  return (
    <>
      <div className="tx-deck">
        {CARDS.map((card) => {
          const isLeaving = card.id === leaving;
          const index = visible.indexOf(card.id);
          const target = isLeaving ? OUT : index === 0 ? FRONT : index === 1 ? BEHIND : index === 2 ? BEHIND_2 : BEHIND_3;
          const z = isLeaving ? 5 : 4 - index;
          return (
            <motion.button
              key={card.id}
              type="button"
              className="tx-deck-card"
              style={{ zIndex: z }}
              initial={false}
              animate={target}
              transition={{ duration: reduced ? 0 : isLeaving ? OUT_MS / 1000 : 0.35, ease: "easeOut" }}
              onClick={shuffle}
              aria-label={index === 0 && !isLeaving ? `${card.alt}. Show the next picture` : card.alt}
              tabIndex={index === 0 && !isLeaving ? 0 : -1}
              aria-hidden={index === 0 && !isLeaving ? undefined : true}
            >
              <img src={card.image} alt="" draggable={false} style={card.position ? { objectPosition: card.position } : undefined} />
            </motion.button>
          );
        })}
        {!reduced && (
          <button type="button" className="tx-deck-pause" onClick={() => {
              // The button always does what it shows: play resumes the deck even if the whole page was paused.
              if (isPaused) {
                setUserPaused(false);
                if (pagePaused) togglePagePaused();
              } else {
                setUserPaused(true);
              }
            }}
            aria-pressed={isPaused}
            aria-label={isPaused ? "Play the picture shuffle" : "Pause the picture shuffle"}
          >
            {isPaused ? <Play size={14} aria-hidden /> : <Pause size={14} aria-hidden />}
          </button>
        )}
      </div>

      <div ref={noteRef} className="tx-note" aria-live="polite">
        <p className="tx-note-label">{front.note.label}</p>
        <p className="tx-note-text">{front.note.text}</p>
        {peeling && (
          <>
            <div ref={sheetRef} className="tx-note-sheet" aria-hidden>
              <p className="tx-note-label">{peeling.note.label}</p>
              <p className="tx-note-text">{peeling.note.text}</p>
            </div>
            <div ref={flapRef} className="tx-note-flap" aria-hidden />
          </>
        )}
      </div>
    </>
  );
}
