import { motion, useReducedMotion } from "framer-motion";

/** Kolam: loops drawn around a 5×5 dot grid, the threshold pattern of Tamil homes. */
function Kolam({ className }: { className?: string }) {
  const dots: [number, number][] = [];
  for (let r = 0; r < 5; r++) for (let c = 0; c < 5; c++) dots.push([20 + c * 40, 20 + r * 40]);
  return (
    <svg className={className} viewBox="0 0 200 200" aria-hidden focusable="false">
      <g fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round">
        <path d="M100 4 C150 30 170 50 196 100 C170 150 150 170 100 196 C50 170 30 150 4 100 C30 50 50 30 100 4 Z" />
        <path d="M100 44 C128 60 140 72 156 100 C140 128 128 140 100 156 C72 140 60 128 44 100 C60 72 72 60 100 44 Z" />
        <circle cx="100" cy="100" r="22" />
        <path d="M60 20 Q100 60 140 20 M180 60 Q140 100 180 140 M140 180 Q100 140 60 180 M20 140 Q60 100 20 60" />
      </g>
      <g fill="currentColor">
        {dots.map(([x, y]) => (
          <circle key={`${x}-${y}`} cx={x} cy={y} r="2.6" />
        ))}
      </g>
    </svg>
  );
}

/** Gopuram: the stepped temple gateway tower, in fine line art. */
function Gopuram({ className }: { className?: string }) {
  const tiers = [0, 1, 2, 3, 4, 5];
  return (
    <svg className={className} viewBox="0 0 220 260" aria-hidden focusable="false">
      <g fill="none" stroke="currentColor" strokeWidth="2" strokeLinejoin="round">
        {tiers.map((i) => {
          const w = 180 - i * 26;
          const x = (220 - w) / 2;
          const y = 220 - i * 30;
          return <rect key={i} x={x} y={y} width={w} height={30} rx={2} />;
        })}
        <path d="M80 40 Q110 4 140 40 Z" />
        <line x1="110" y1="4" x2="110" y2="-8" />
        <path d="M92 250 V226 Q110 206 128 226 V250" />
        {tiers.slice(0, 5).map((i) => {
          const w = 180 - i * 26;
          const y = 232 - i * 30;
          return [0.25, 0.5, 0.75].map((f) => <rect key={`${i}-${f}`} x={(220 - w) / 2 + w * f - 4} y={y} width={8} height={10} rx={1} />);
        })}
      </g>
    </svg>
  );
}

const LETTERS = [
  { ch: "அ", x: "8%", y: "70%", s: 2.4, d: 16 },
  { ch: "த", x: "26%", y: "22%", s: 1.8, d: 19 },
  { ch: "ழ", x: "44%", y: "80%", s: 2.1, d: 21 },
  { ch: "மி", x: "60%", y: "14%", s: 1.6, d: 17 },
  { ch: "ஃ", x: "88%", y: "62%", s: 1.9, d: 23 },
];

/** Subtle animated backdrop for the Home hero, inspired by Tamil heritage. Rests under reduced motion. */
export function HeritageBackdrop() {
  const reduced = useReducedMotion();
  return (
    <div className="hh-backdrop" aria-hidden>
      <span className="hh-sun" />
      <motion.div
        className="hh-kolam-wrap"
        animate={reduced ? undefined : { rotate: 360 }}
        transition={reduced ? undefined : { duration: 120, repeat: Infinity, ease: "linear" }}
      >
        <Kolam className="hh-kolam" />
      </motion.div>
      <Gopuram className="hh-gopuram" />
      {LETTERS.map((l) => (
        <motion.span
          key={l.ch}
          lang="ta"
          className="hh-float-letter"
          style={{ left: l.x, top: l.y, fontSize: `${l.s}rem` }}
          animate={reduced ? undefined : { y: [0, -14, 0], opacity: [0.18, 0.32, 0.18] }}
          transition={reduced ? undefined : { duration: l.d, repeat: Infinity, ease: "easeInOut" }}
        >
          {l.ch}
        </motion.span>
      ))}
    </div>
  );
}
