/* Five-landscape (ஐந்திணை) diorama illustrations for the hero carousel. Decorative only. */
import { KurinjiRealistic, MullaiRealistic } from "./RealisticThinai";

/** Floating earth pedestal shared by every landscape (viewBox 0 0 300 500). */
function Pedestal({ top, side }: { top: string; side: string }) {
  return (
    <g>
      <ellipse cx="150" cy="486" rx="110" ry="12" fill="#000" opacity="0.28" />
      <path d="M28 392 Q 150 520 272 392 L 262 420 Q 150 540 38 420 Z" fill={side} />
      <path d="M40 410 Q 150 505 260 410 Q 230 470 150 478 Q 70 470 40 410 Z" fill="#6b4226" />
      <path d="M70 448 Q 150 482 230 448" stroke="#4a2c18" strokeWidth="4" fill="none" opacity="0.5" />
      <ellipse cx="150" cy="392" rx="122" ry="34" fill={top} />
      <ellipse cx="150" cy="386" rx="112" ry="25" fill="#fff" opacity="0.12" />
    </g>
  );
}

export function ThinaiFigure({ id }: { id: string }) {
  const gloss = `url(#tx-fig-gloss-${id})`;
  return (
    <svg viewBox="0 0 300 500" className="tx-figure-svg" aria-hidden focusable="false" preserveAspectRatio="xMidYMax meet">
      <defs>
        <linearGradient id={`tx-fig-gloss-${id}`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#fff" stopOpacity="0.35" />
          <stop offset="0.5" stopColor="#fff" stopOpacity="0" />
        </linearGradient>
      </defs>

      {id === "kurinji" && <KurinjiRealistic />}

      {id === "mullai" && <MullaiRealistic />}

      {id === "marutham" && (
        <g>
          <Pedestal top="#9ccc4a" side="#6b9a35" />
          {[0, 1, 2, 3, 4].map((r) => (
            <path key={r} d={`M42 ${300 + r * 18} Q 150 ${288 + r * 18} 258 ${300 + r * 18}`} stroke={r % 2 ? "#7fbf3f" : "#5ea832"} strokeWidth="13" fill="none" strokeLinecap="round" />
          ))}
          <path d="M60 392 Q 120 360 150 372 T 250 360" stroke="#5aa9e6" strokeWidth="16" fill="none" strokeLinecap="round" />
          <path d="M60 392 Q 120 360 150 372 T 250 360" stroke="#bfe8ff" strokeWidth="4" fill="none" strokeLinecap="round" opacity="0.7" />
          <g transform="translate(205 170)">
            <rect x="-9" y="40" width="18" height="100" rx="5" fill="#7a4a2a" />
            <circle cx="0" cy="30" r="58" fill="#3f9d4a" />
            <circle cx="-18" cy="10" r="30" fill="#55b85e" />
            {Array.from({ length: 9 }, (_, k) => (
              <circle key={k} cx={-40 + ((k * 23) % 80)} cy={-10 + ((k * 31) % 70)} r="5" fill="#ffd1dc" />
            ))}
            <circle cx="0" cy="30" r="58" fill={gloss} />
          </g>
          <g transform="translate(78 222)">
            <rect x="-26" y="10" width="52" height="40" fill="#f3c98b" />
            <path d="M-36 12 L 0 -20 L 36 12 Z" fill="#b4532a" />
            <rect x="-7" y="26" width="14" height="24" fill="#6b3a1e" />
          </g>
          <circle cx="70" cy="110" r="26" fill="#f2c14e" opacity="0.95" />
        </g>
      )}

      {id === "neithal" && (
        <g>
          <Pedestal top="#e9d29a" side="#c2a465" />
          <path d="M40 330 Q 150 300 260 330 L 262 392 Q 150 420 38 392 Z" fill="#2f7fd6" />
          <path d="M44 342 Q 100 328 150 342 T 256 340" stroke="#9fd8ff" strokeWidth="5" fill="none" strokeLinecap="round" />
          <path d="M44 366 Q 100 352 150 366 T 256 364" stroke="#7cc4f5" strokeWidth="4" fill="none" strokeLinecap="round" />
          <g transform="translate(150 300)">
            <path d="M-48 0 L 48 0 L 34 22 L -34 22 Z" fill="#8b5a2b" />
            <rect x="-3" y="-120" width="6" height="122" fill="#6b3a1e" />
            <path d="M3 -116 L 64 -12 L 3 -12 Z" fill="#fff8ec" />
            <path d="M-3 -100 L -46 -14 L -3 -14 Z" fill="#f2e6cf" />
            <path d="M3 -116 L 64 -12 L 3 -12 Z" fill={gloss} />
          </g>
          {[70, 228].map((x) => (
            <g key={x} transform={`translate(${x} 352)`}>
              <ellipse cx="0" cy="6" rx="18" ry="6" fill="#3fae62" />
              {[-50, -20, 10, 40].map((a) => (
                <ellipse key={a} cx="0" cy="-6" rx="5" ry="13" fill="#7a8cff" transform={`rotate(${a} 0 4)`} />
              ))}
            </g>
          ))}
          {[60, 92].map((x) => (
            <path key={x} d={`M${x} 400 l 14 -22 l 14 22 Z`} fill="#fbfbf5" />
          ))}
          <circle cx="230" cy="110" r="22" fill="#fff4cf" opacity="0.9" />
        </g>
      )}

      {id === "paalai" && (
        <g>
          <Pedestal top="#e0a35a" side="#b8742f" />
          <circle cx="210" cy="120" r="44" fill="#ffcf5a" />
          <circle cx="210" cy="120" r="64" fill="#ffcf5a" opacity="0.18" />
          {[0, 1, 2].map((k) => (
            <path key={k} d={`M70 ${190 + k * 22} q 20 -8 40 0 t 40 0 t 40 0`} stroke="#ffe0a0" strokeWidth="3" fill="none" opacity="0.5" />
          ))}
          <path d="M40 392 Q 120 340 190 360 T 262 380 L 262 395 L 38 395 Z" fill="#d48a3c" />
          <g transform="translate(110 255)">
            <path d="M0 135 C -4 90 6 60 0 20" stroke="#6b3e1a" strokeWidth="11" fill="none" strokeLinecap="round" />
            <path d="M0 60 L -38 22 M-14 46 L -22 6 M0 40 L 34 0 M18 20 L 46 18" stroke="#6b3e1a" strokeWidth="6" fill="none" strokeLinecap="round" />
          </g>
          {[
            [196, 372, 22],
            [228, 380, 14],
          ].map(([x, y, r]) => (
            <ellipse key={x} cx={x} cy={y} rx={r} ry={r * 0.7} fill="#9a6a3a" />
          ))}
          <path d="M70 384 l 12 -6 l 6 8 l 14 -4 M150 390 l 10 -8 l 12 6" stroke="#8a5424" strokeWidth="2" fill="none" />
        </g>
      )}
    </svg>
  );
}
