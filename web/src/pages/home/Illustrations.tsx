/* Inline SVG illustrations for the home page. All decorative: callers mark them aria-hidden. */
import type { CSSProperties } from "react";

type ArtProps = { className?: string; style?: CSSProperties };

export function Kolam({ className, style, animated = true }: ArtProps & { animated?: boolean }) {
  const dots: [number, number][] = [];
  for (let i = -2; i <= 2; i++) for (let j = -2; j <= 2; j++) if (Math.abs(i) + Math.abs(j) <= 2) dots.push([100 + i * 26, 100 + j * 26]);
  return (
    <svg viewBox="0 0 200 200" className={`tx-kolam ${animated ? "is-drawing" : ""} ${className ?? ""}`} style={style} aria-hidden focusable="false">
      {Array.from({ length: 8 }, (_, k) => (
        <ellipse key={k} cx="100" cy="58" rx="16" ry="40" transform={`rotate(${k * 45} 100 100)`} pathLength={1} className="tx-kolam-line" />
      ))}
      <circle cx="100" cy="100" r="22" pathLength={1} className="tx-kolam-line" />
      <circle cx="100" cy="100" r="86" pathLength={1} className="tx-kolam-line" />
      {Array.from({ length: 12 }, (_, k) => {
        const a = (k / 12) * Math.PI * 2;
        return <circle key={k} cx={100 + Math.cos(a) * 86} cy={100 + Math.sin(a) * 86} r="9" pathLength={1} className="tx-kolam-line" />;
      })}
      {dots.map(([x, y]) => (
        <circle key={`${x}-${y}`} cx={x} cy={y} r="3" className="tx-kolam-dot" />
      ))}
    </svg>
  );
}
