/**
 * Memory Match card — web port of mobile `MemoryCardView.kt`: teal back with a gold star, tinted face with a big
 * picture, 3D flip, match pop + sparkles, hint glow and a gentle wiggle on a mismatch. Taps are forwarded; the engine
 * decides whether they count.
 */
import { useEffect, useRef, useState, type CSSProperties } from "react";
import { StarShape } from "../shared/PuzzleUi";
import { darken } from "./colors";
import "./memory.css";

/** Card back pattern: inner frame, dots and a gold star (drawn in a 100×100 box). */
function CardBack() {
  const dots: { x: number; y: number }[] = [];
  for (let ix = 1; ix <= 4; ix++) for (let iy = 1; iy <= 4; iy++) if ((ix + iy) % 2 === 0) dots.push({ x: ix * 20, y: iy * 20 });
  return (
    <svg viewBox="0 0 100 100" aria-hidden>
      <rect x="10" y="10" width="80" height="80" rx="10" fill="none" stroke="rgba(255,255,255,0.35)" strokeWidth="2.5" />
      {dots.map((d) => (
        <circle key={`${d.x}-${d.y}`} cx={d.x} cy={d.y} r="1.8" fill="rgba(255,255,255,0.16)" />
      ))}
      <g transform="translate(28 28) scale(1.83)">
        <path d="M12 2.6l2.8 5.9 6.4.8-4.7 4.5 1.2 6.4L12 17.1l-5.7 3.1 1.2-6.4-4.7-4.5 6.4-.8z" fill="#FFC857" stroke="#C48A2C" strokeWidth="1.2" strokeLinejoin="round" />
      </g>
    </svg>
  );
}

export interface MemoryCardViewProps {
  glyph: string;
  tint: string;
  size: number;
  showFace: boolean;
  matched: boolean;
  hinted: boolean;
  mismatched: boolean;
  label: string;
  onClick: () => void;
}

export function MemoryCardView({ glyph, tint, size, showFace, matched, hinted, mismatched, label, onClick }: MemoryCardViewProps) {
  // Pop + sparkles only when the card becomes matched while on screen (not when it mounts already matched).
  const wasMatched = useRef(matched);
  const [celebrating, setCelebrating] = useState(false);
  useEffect(() => {
    if (matched && !wasMatched.current) {
      setCelebrating(true);
      const t = setTimeout(() => setCelebrating(false), 750);
      wasMatched.current = matched;
      return () => clearTimeout(t);
    }
    wasMatched.current = matched;
    return undefined;
  }, [matched]);

  const cls = ["mm-card", showFace ? "mm-card--face" : "", matched ? "mm-card--matched" : "", celebrating ? "mm-card--pop" : "", mismatched ? "mm-card--wiggle" : ""].join(" ");
  const style = { width: size, height: size, "--mm-tint": tint, "--mm-tint-dark": darken(tint, 0.12) } as CSSProperties;

  return (
    <button type="button" className={cls} style={style} aria-label={label} onClick={onClick}>
      {hinted ? <span className="mm-hint-glow" aria-hidden /> : null}
      <span className="mm-card-inner" aria-hidden>
        <span className="mm-side mm-back">
          <CardBack />
        </span>
        <span className="mm-side mm-face" style={{ fontSize: size * 0.56 }}>
          {glyph}
        </span>
      </span>
      {celebrating ? (
        <span className="mm-sparkles" aria-hidden>
          {Array.from({ length: 8 }, (_, i) => (
            <span key={i} style={{ "--a": `${(i / 8) * 360 + 17}deg`, "--r0": `${size * 0.35}px`, "--r1": `${size * 0.75}px` } as CSSProperties}>
              {i % 2 === 0 ? <StarShape size={size * 0.2} /> : null}
            </span>
          ))}
        </span>
      ) : null}
    </button>
  );
}
