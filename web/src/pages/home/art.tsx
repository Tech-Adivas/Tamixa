/* Inline SVG illustrations for the home page. All decorative: callers mark them aria-hidden. */
import type { CSSProperties } from "react";

type ArtProps = { className?: string; style?: CSSProperties };

/* ------------------------------------------------------------ Kili mascot */

export function Kili({ className, style }: ArtProps) {
  return (
    <svg viewBox="0 0 120 150" className={`tx-kili ${className ?? ""}`} style={style} aria-hidden focusable="false">
      <path d="M52 112 C 40 135, 44 146, 52 148 C 56 140, 60 128, 62 114 Z" fill="#1f8f8a" />
      <path d="M62 112 C 70 134, 78 142, 86 140 C 82 130, 74 120, 70 110 Z" fill="#2fb7a8" />
      <ellipse cx="60" cy="88" rx="32" ry="38" fill="#2ec26a" />
      <ellipse cx="63" cy="98" rx="18" ry="24" fill="#b9f27c" />
      <g className="tx-kili-wing">
        <ellipse cx="34" cy="86" rx="12" ry="26" fill="#20a356" transform="rotate(14 34 86)" />
        <path d="M30 104 q 4 10 10 12" stroke="#178a47" strokeWidth="3" fill="none" strokeLinecap="round" />
      </g>
      <g className="tx-kili-head">
        <path d="M58 14 q 6 -12 14 -6 q -6 2 -8 10 Z" fill="#FFD447" />
        <circle cx="60" cy="42" r="28" fill="#34d27a" />
        <g className="tx-kili-eyes">
          <circle cx="49" cy="38" r="8.5" fill="#fff" />
          <circle cx="71" cy="38" r="8.5" fill="#fff" />
          <circle cx="50" cy="39" r="5" fill="#1b1030" />
          <circle cx="70" cy="39" r="5" fill="#1b1030" />
          <circle cx="52" cy="36.5" r="1.8" fill="#fff" />
          <circle cx="72" cy="36.5" r="1.8" fill="#fff" />
        </g>
        <ellipse cx="42" cy="52" rx="6" ry="3.5" fill="#ff8fb8" opacity="0.8" />
        <ellipse cx="78" cy="52" rx="6" ry="3.5" fill="#ff8fb8" opacity="0.8" />
        <path d="M54 48 q 6 -5 13 0 q 2 9 -7 15 q -6 -6 -6 -15 Z" fill="#ff6a3d" />
        <path d="M55 53 q 5 3 11 0" stroke="#c2410c" strokeWidth="1.5" fill="none" />
      </g>
      <path d="M50 124 l -4 6 M50 124 l 0 7 M50 124 l 4 6 M70 124 l -4 6 M70 124 l 0 7 M70 124 l 4 6" stroke="#FF934A" strokeWidth="3" strokeLinecap="round" />
    </svg>
  );
}

/* ---------------------------------------------------------------- kolam */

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

/* ------------------------------------------------------------- gopuram */

function gopuramPath(x: number, base: number, w: number, h: number, tiers: number) {
  const tierH = (h * 0.78) / tiers;
  let d = `M ${x - w / 2} ${base} `;
  const left: string[] = [];
  const right: string[] = [];
  for (let i = 0; i < tiers; i++) {
    const y0 = base - i * tierH;
    const y1 = y0 - tierH;
    const wi = w * (1 - (i / tiers) * 0.62);
    const wn = w * (1 - ((i + 1) / tiers) * 0.62);
    left.push(`L ${x - wi / 2} ${y0 - tierH * 0.15} L ${x - wi / 2 - 3} ${y0 - tierH * 0.22} L ${x - wn / 2} ${y1}`);
    right.unshift(`L ${x + wn / 2} ${y1} L ${x + wi / 2 + 3} ${y0 - tierH * 0.22} L ${x + wi / 2} ${y0 - tierH * 0.15}`);
  }
  const top = base - tiers * tierH;
  const tw = w * 0.38;
  d += left.join(" ");
  d += ` L ${x - tw / 2} ${top} Q ${x - tw / 2} ${top - h * 0.14} ${x} ${top - h * 0.15} Q ${x + tw / 2} ${top - h * 0.14} ${x + tw / 2} ${top} `;
  d += right.join(" ");
  d += ` L ${x + w / 2} ${base} Z`;
  return { d, top: top - h * 0.15 };
}

export function Gopuram({ x, base, w, h, tiers = 6, fill }: { x: number; base: number; w: number; h: number; tiers?: number; fill: string }) {
  const { d, top } = gopuramPath(x, base, w, h, tiers);
  const k = w * 0.08;
  return (
    <g fill={fill}>
      <path d={d} />
      {[-1, 0, 1].map((i) => (
        <path key={i} d={`M ${x + i * k * 1.6 - k / 3} ${top + 2} q ${k / 3} ${-k * 1.4} ${(k * 2) / 3} 0 Z`} />
      ))}
    </g>
  );
}

export function TempleSkyline({ className, style }: ArtProps) {
  return (
    <svg viewBox="0 0 1200 260" preserveAspectRatio="xMidYMax slice" className={className} style={style} aria-hidden focusable="false">
      <defs>
        <linearGradient id="tx-sky-temple" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#7138DB" stopOpacity="0.28" />
          <stop offset="1" stopColor="#6ACDFF" stopOpacity="0.3" />
        </linearGradient>
      </defs>
      <path d="M0 230 Q 200 190 400 215 T 800 205 T 1200 220 V 260 H 0 Z" fill="#7138DB" opacity="0.18" />
      <Gopuram x={170} base={240} w={120} h={210} tiers={7} fill="url(#tx-sky-temple)" />
      <Gopuram x={980} base={240} w={150} h={240} tiers={8} fill="url(#tx-sky-temple)" />
      <Gopuram x={1110} base={240} w={70} h={120} tiers={4} fill="url(#tx-sky-temple)" />
      <Gopuram x={60} base={240} w={60} h={100} tiers={4} fill="url(#tx-sky-temple)" />
      {[300, 360, 820, 880].map((x, i) => (
        <g key={x} transform={`translate(${x} ${200 - (i % 2) * 6})`} fill="#5b2a86" opacity="0.22">
          <rect x="-3" y="0" width="6" height="40" rx="3" />
          {Array.from({ length: 6 }, (_, k) => (
            <path key={k} d={`M0 0 q ${Math.cos((k / 6) * Math.PI) * 34} ${-12 - (k % 2) * 6} ${Math.cos((k / 6) * Math.PI) * 44} ${8}`} stroke="#5b2a86" strokeWidth="5" fill="none" strokeLinecap="round" />
          ))}
        </g>
      ))}
      <path d="M0 245 Q 300 225 600 240 T 1200 238 V 260 H 0 Z" fill="#FFF9EE" />
    </svg>
  );
}

/* ----------------------------------------------------- small cultural art */

export function Lamp({ className, style }: ArtProps) {
  return (
    <svg viewBox="0 0 80 80" className={`tx-lamp ${className ?? ""}`} style={style} aria-hidden focusable="false">
      <ellipse cx="54" cy="32" rx="14" ry="18" fill="#ffcf6b" opacity="0.3" className="tx-lamp-glow" />
      <path className="tx-lamp-flame" d="M52 46 C 44 36, 50 22, 54 16 C 58 24, 64 34, 56 46 Z" fill="#FFD447" />
      <path d="M54 44 C 51 38, 53 32, 55 28 C 57 33, 59 39, 56 44 Z" fill="#fff6d6" />
      <path d="M10 52 Q 12 68 36 70 Q 58 70 66 52 L 70 48 L 56 50 Z" fill="#c0612e" />
      <path d="M10 52 Q 38 58 66 52" stroke="#8a3b18" strokeWidth="3" fill="none" />
    </svg>
  );
}

export function Lotus({ className, style }: ArtProps) {
  return (
    <svg viewBox="0 0 100 70" className={className} style={style} aria-hidden focusable="false">
      <ellipse cx="50" cy="62" rx="36" ry="6" fill="#62D99B" opacity="0.7" />
      {[-60, -30, 0, 30, 60].map((r, i) => (
        <ellipse key={r} cx="50" cy="38" rx="10" ry="24" transform={`rotate(${r} 50 60)`} fill={i % 2 ? "#FF8DC0" : "#FF69AC"} opacity={0.92} />
      ))}
      <circle cx="50" cy="52" r="6" fill="#FFD447" />
    </svg>
  );
}

export function Cloud({ className, style }: ArtProps) {
  return (
    <svg viewBox="0 0 160 70" className={className} style={style} aria-hidden focusable="false">
      <path d="M20 60 a 20 20 0 0 1 4 -38 a 28 28 0 0 1 52 -8 a 24 24 0 0 1 42 10 a 22 22 0 0 1 22 36 Z" fill="#fff" opacity="0.9" />
    </svg>
  );
}

export function Yazh({ className, style }: ArtProps) {
  return (
    <svg viewBox="0 0 140 160" className={className} style={style} aria-hidden focusable="false">
      <path d="M30 140 C 20 100, 30 40, 70 18 C 84 10, 100 14, 104 26 C 96 22, 86 24, 80 30 C 56 54, 50 100, 60 140 Z" fill="#a0522d" />
      <circle cx="98" cy="24" r="7" fill="#7a3b1c" />
      <circle cx="100" cy="22" r="2" fill="#FFD447" />
      <path d="M24 136 C 50 150, 110 150, 128 128 C 110 120, 60 120, 24 136 Z" fill="#c97b3d" />
      <path d="M30 136 C 60 144, 104 144, 122 130" stroke="#7a3b1c" strokeWidth="3" fill="none" />
      {[0, 1, 2, 3, 4, 5, 6].map((i) => (
        <line key={i} x1={44 + i * 10} y1={132 - i * 1.5} x2={44 + i * 6} y2={44 + i * 9} stroke="#FFD447" strokeWidth="1.6" className="tx-yazh-string" />
      ))}
    </svg>
  );
}

export function Parai({ className, style }: ArtProps) {
  return (
    <svg viewBox="0 0 160 140" className={className} style={style} aria-hidden focusable="false">
      <path d="M18 30 Q 80 -6 142 30" stroke="#FF69AC" strokeWidth="5" fill="none" />
      <circle cx="80" cy="78" r="54" fill="#8b4513" />
      <circle cx="80" cy="78" r="46" fill="#f6e3b8" className="tx-parai-skin" />
      <circle cx="80" cy="78" r="46" fill="none" stroke="#d6b77a" strokeWidth="2" />
      {Array.from({ length: 16 }, (_, k) => {
        const a = (k / 16) * Math.PI * 2;
        return <circle key={k} cx={80 + Math.cos(a) * 50} cy={78 + Math.sin(a) * 50} r="2.4" fill="#FFD447" />;
      })}
      <g className="tx-parai-stick">
        <rect x="112" y="16" width="8" height="64" rx="4" fill="#6b3a1e" transform="rotate(30 116 48)" />
      </g>
      <rect x="40" y="20" width="5" height="54" rx="2.5" fill="#6b3a1e" transform="rotate(-25 42 47)" />
    </svg>
  );
}

/* ------------------------------------------------------- treasure covers */

export function CoverArt({ id, from, to }: { id: string; from: string; to: string }) {
  const gid = `tx-cover-${id}`;
  return (
    <svg viewBox="0 0 200 280" className="tx-cover-art" aria-hidden focusable="false" preserveAspectRatio="xMidYMid slice">
      <defs>
        <linearGradient id={gid} x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor={from} />
          <stop offset="1" stopColor={to} />
        </linearGradient>
      </defs>
      <rect width="200" height="280" fill={`url(#${gid})`} />
      <rect x="10" y="10" width="180" height="260" rx="10" fill="none" stroke="#fff" strokeOpacity="0.55" strokeWidth="3" />
      {id === "aathichoodi" && (
        <g className="tx-cover-float">
          <circle cx="150" cy="56" r="22" fill="#fff3b0" opacity="0.9" />
          {["அ", "ஆ", "இ"].map((l, i) => (
            <text key={l} x={40 + i * 50} y={110 + (i % 2) * 22} fontSize="44" fontWeight="800" fill="#fff" stroke="#5b1a3a" strokeWidth="1.5" lang="ta" fontFamily="'Baloo Thambi 2', sans-serif">
              {l}
            </text>
          ))}
        </g>
      )}
      {id === "thirukkural" && (
        <g>
          {[0, 1, 2, 3].map((i) => (
            <g key={i} transform={`translate(28 ${54 + i * 15}) rotate(${-6 + i * 4})`}>
              <rect width="144" height="14" rx="7" fill="#efd395" stroke="#a8742c" />
              <circle cx="16" cy="7" r="2.5" fill="#6b3a10" />
            </g>
          ))}
          <path d="M100 160 C 92 150, 96 138, 100 132 C 104 138, 108 150, 100 160 Z" fill="#FFD447" className="tx-cover-flame" />
          <path d="M80 164 Q 100 176 120 164 L 116 172 Q 100 180 84 172 Z" fill="#c0612e" />
        </g>
      )}
      {id === "kondrai-vendhan" && (
        <g>
          <path d="M0 40 Q 100 20 200 46" stroke="#5a3b16" strokeWidth="6" fill="none" />
          {[30, 70, 110, 150, 185].map((x, i) => (
            <g key={x} className="tx-cover-sway" style={{ transformOrigin: `${x}px 36px`, animationDelay: `${i * -0.6}s` }}>
              {Array.from({ length: 6 }, (_, k) => (
                <circle key={k} cx={x + Math.sin(k) * 4} cy={44 + k * 12} r={7 - k * 0.6} fill="#FFD447" stroke="#e0a800" />
              ))}
            </g>
          ))}
        </g>
      )}
      {id === "purananuru" && (
        <g>
          <circle cx="100" cy="110" r="52" fill="#6ACDFF" />
          <path d="M70 90 q 14 -16 30 -4 q 8 12 -6 20 q -14 4 -24 -16 Z M108 120 q 18 -10 26 6 q -4 18 -20 14 q -10 -8 -6 -20 Z" fill="#62D99B" />
          {Array.from({ length: 8 }, (_, k) => {
            const a = (k / 8) * Math.PI * 2;
            return <circle key={k} cx={100 + Math.cos(a) * 70} cy={110 + Math.sin(a) * 70} r="8" fill={["#FFD447", "#FF69AC", "#fff", "#FF934A"][k % 4]} className="tx-cover-orbit" />;
          })}
        </g>
      )}
      {id === "silappathikaram" && (
        <g>
          <Gopuram x={100} base={190} w={70} h={110} tiers={5} fill="#a8321b" />
          <g className="tx-cover-float">
            <circle cx="100" cy="64" r="30" fill="none" stroke="#FFD447" strokeWidth="7" />
            {Array.from({ length: 9 }, (_, k) => {
              const a = Math.PI * 0.15 + (k / 8) * Math.PI * 0.7;
              return <circle key={k} cx={100 + Math.cos(a) * 30} cy={64 + Math.sin(a) * 30 + 6} r="4" fill="#fff3b0" />;
            })}
            <circle cx="100" cy="34" r="5" fill="#ff3b5c" />
          </g>
        </g>
      )}
      {id === "manimekalai" && (
        <g>
          <path d="M0 200 Q 50 186 100 200 T 200 200 V 280 H 0 Z" fill="#2fd3c6" opacity="0.8" className="tx-cover-wave" />
          <path d="M0 214 Q 50 200 100 214 T 200 214 V 280 H 0 Z" fill="#1f9fb0" opacity="0.8" />
          <ellipse cx="100" cy="110" rx="60" ry="40" fill="#fff" opacity="0.18" className="tx-cover-glow" />
          <path d="M64 104 Q 100 150 136 104 Z" fill="#FFD447" stroke="#b07a00" strokeWidth="2" />
          <ellipse cx="100" cy="104" rx="36" ry="8" fill="#fff3b0" />
          {[0, 1, 2].map((i) => (
            <path key={i} d={`M${88 + i * 12} 92 q 4 -10 0 -18`} stroke="#fff" strokeWidth="3" fill="none" strokeLinecap="round" className="tx-cover-steam" style={{ animationDelay: `${i * 0.4}s` }} />
          ))}
        </g>
      )}
    </svg>
  );
}

/* ------------------------------------------------------- story settings */

function Person({ x, y, scale = 1, skin = "#8d5524", cloth = "#FF69AC", hair = "#1b1030", bun = false }: { x: number; y: number; scale?: number; skin?: string; cloth?: string; hair?: string; bun?: boolean }) {
  return (
    <g transform={`translate(${x} ${y}) scale(${scale})`}>
      <g className="tx-person">
        <path d="M-14 0 Q -16 -30 0 -34 Q 16 -30 14 0 Z" fill={cloth} />
        <circle cx="0" cy="-44" r="11" fill={skin} />
        <path d="M-11 -46 Q 0 -60 11 -46 Q 6 -52 0 -52 Q -6 -52 -11 -46 Z" fill={hair} />
        {bun && <circle cx="9" cy="-52" r="5" fill={hair} />}
      </g>
    </g>
  );
}

export function StoryStage({ setting, scene, palette }: { setting: "city" | "island" | "forest"; scene: number; palette: { sky: string; ground: string; glow: string } }) {
  const id = `tx-stage-${setting}`;
  return (
    <svg viewBox="0 0 400 260" className="tx-stage-svg" aria-hidden focusable="false" preserveAspectRatio="xMidYMid slice">
      <defs>
        <linearGradient id={id} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor={palette.sky} />
          <stop offset="1" stopColor="#FFF9EE" />
        </linearGradient>
      </defs>
      <rect width="400" height="260" fill={`url(#${id})`} />
      <circle cx="330" cy="54" r="26" fill={palette.glow} opacity="0.9" className="tx-stage-sun" />
      {setting === "city" && (
        <g>
          <Gopuram x={70} base={200} w={70} h={130} tiers={6} fill="#c2410c" />
          <Gopuram x={300} base={200} w={54} h={96} tiers={5} fill="#d9622b" />
          <g fill="#f3c98b" stroke="#a0522d" strokeWidth="2">
            <rect x="130" y="140" width="120" height="60" />
            <path d="M120 140 L 190 110 L 260 140 Z" fill="#b4532a" />
            {[145, 170, 195, 220].map((x) => (
              <rect key={x} x={x} y="150" width="8" height="50" fill="#fff3d6" />
            ))}
          </g>
          <rect x="0" y="200" width="400" height="60" fill={palette.ground} />
          {scene >= 2 && (
            <g transform="translate(200 120)">
              <g className="tx-stage-pop">
                <circle r="22" fill="none" stroke="#FFD447" strokeWidth="6" />
                {Array.from({ length: 7 }, (_, k) => {
                  const a = Math.PI * 0.2 + (k / 6) * Math.PI * 0.6;
                  return <circle key={k} cx={Math.cos(a) * 22} cy={Math.sin(a) * 22 + 5} r="3.5" fill="#fff3b0" />;
                })}
              </g>
            </g>
          )}
          {scene >= 4 &&
            Array.from({ length: 7 }, (_, k) => <circle key={`r${k}`} cx={176 + k * 8} cy={232 + (k % 2) * 4} r="4" fill="#e11d48" className="tx-stage-pop" />)}
          {scene >= 5 &&
            Array.from({ length: 6 }, (_, k) => <circle key={`p${k}`} cx={250 + k * 8} cy={234 + (k % 2) * 3} r="3.5" fill="#fff" stroke="#ccc" className="tx-stage-pop" />)}
          <Person x={120} y={236} cloth="#FF69AC" bun />
          {scene !== 3 && scene !== 4 && scene !== 5 && <Person x={150} y={236} cloth="#6ACDFF" />}
          {scene >= 3 && <Person x={300} y={236} cloth="#7138DB" scale={1.1} />}
        </g>
      )}
      {setting === "island" && (
        <g>
          {scene === 1 &&
            Array.from({ length: 6 }, (_, k) => (
              <path key={k} d={`M200 0 L ${150 + k * 20} 200`} stroke="#fff" strokeOpacity="0.35" strokeWidth="10" className="tx-stage-pop" />
            ))}
          <path d="M0 170 Q 100 150 200 170 T 400 168 V 260 H 0 Z" fill="#6ACDFF" className="tx-stage-wave" />
          <ellipse cx="200" cy="190" rx="130" ry="26" fill="#f6dfa4" />
          {[110, 290].map((x) => (
            <g key={x}>
              <path d={`M${x} 190 Q ${x + 6} 150 ${x + 2} 110`} stroke="#8b5a2b" strokeWidth="6" fill="none" />
              {[0, 1, 2, 3].map((k) => (
                <path key={k} d={`M${x + 2} 110 q ${(k - 1.5) * 26} -6 ${(k - 1.5) * 34} 18`} stroke="#2f9e5b" strokeWidth="7" fill="none" strokeLinecap="round" />
              ))}
            </g>
          ))}
          <path d="M0 210 Q 100 196 200 212 T 400 208 V 260 H 0 Z" fill="#2fb7a8" className="tx-stage-wave tx-stage-wave--slow" />
          {scene >= 2 && (
            <g transform="translate(200 160)">
              <g className="tx-stage-pop">
                <ellipse cx="0" cy="-6" rx="40" ry="24" fill="#fff" opacity="0.35" className="tx-cover-glow" />
                <path d="M-24 -8 Q 0 22 24 -8 Z" fill="#FFD447" stroke="#b07a00" strokeWidth="2" />
                <ellipse cx="0" cy="-8" rx="24" ry="5" fill="#fff3b0" />
              </g>
            </g>
          )}
          <Person x={200} y={scene >= 2 ? 150 : 186} cloth="#7138DB" bun />
          {scene >= 4 && [140, 260, 300].map((x) => <Person key={x} x={x} y={188} scale={0.85} cloth={x === 260 ? "#FF934A" : "#62D99B"} />)}
        </g>
      )}
      {setting === "forest" && (
        <g>
          <path d="M0 200 Q 200 180 400 200 V 260 H 0 Z" fill={palette.ground} />
          <rect x="0" y="214" width="400" height="46" fill="#f2d79c" />
          <path d="M250 214 Q 244 150 258 90" stroke="#6b3a1e" strokeWidth="18" fill="none" />
          <path d="M256 120 Q 300 100 340 112" stroke="#6b3a1e" strokeWidth="8" fill="none" className={scene === 3 ? "tx-stage-shake" : undefined} />
          <circle cx="262" cy="80" r="70" fill="#2f9e5b" />
          <circle cx="210" cy="96" r="44" fill="#3fb36a" />
          <circle cx="316" cy="92" r="46" fill="#38a862" />
          {Array.from({ length: 12 }, (_, k) => (
            <circle key={k} cx={200 + (k * 37) % 150} cy={60 + (k * 23) % 70} r="5" fill="#5b2a86" />
          ))}
          {scene >= 3 && [170, 186, 204, 216].map((x) => <circle key={x} cx={x} cy={222} r="5" fill="#5b2a86" className="tx-stage-drop" />)}
          {scene >= 2 && <Person x={322} y={124} scale={0.7} cloth="#FFD447" skin="#a0642d" />}
          <Person x={150} y={232} cloth="#fff" hair="#cfcfcf" skin="#8d5524" bun />
          {scene === 0 && <circle cx="330" cy="54" r="40" fill="#FFD447" opacity="0.35" className="tx-stage-sun" />}
        </g>
      )}
    </svg>
  );
}

/* ---------------------------------------------------------- five thinai */

export function ThinaiArt({ id, colors }: { id: string; colors: [string, string] }) {
  const gid = `tx-thinai-${id}`;
  return (
    <svg viewBox="0 0 200 120" className="tx-thinai-art" aria-hidden focusable="false" preserveAspectRatio="xMidYMid slice">
      <defs>
        <linearGradient id={gid} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor={colors[0]} />
          <stop offset="1" stopColor={colors[1]} />
        </linearGradient>
      </defs>
      <rect width="200" height="120" fill={`url(#${gid})`} />
      {id === "kurinji" && (
        <g>
          <path d="M0 120 L 50 40 L 90 90 L 130 30 L 200 120 Z" fill="#4b2a9e" />
          <path d="M130 30 L 115 52 L 130 46 L 142 56 Z M50 40 L 40 56 L 52 52 L 62 60 Z" fill="#fff" />
          {[20, 70, 160].map((x) => <circle key={x} cx={x} cy={110} r="6" fill="#8fa8ff" />)}
        </g>
      )}
      {id === "mullai" && (
        <g>
          {[30, 80, 140, 180].map((x, i) => (
            <g key={x}>
              <rect x={x - 3} y={70} width="6" height="40" fill="#6b3a1e" />
              <circle cx={x} cy={62 - (i % 2) * 6} r="22" fill="#1f7a45" />
            </g>
          ))}
          <path d="M0 108 Q 100 96 200 110 V 120 H 0 Z" fill="#8fd16a" />
          {[60, 110].map((x) => <circle key={x} cx={x} cy={104} r="4" fill="#fff" />)}
        </g>
      )}
      {id === "marutham" && (
        <g>
          <circle cx="160" cy="28" r="14" fill="#fff3b0" />
          {[0, 1, 2, 3].map((r) => (
            <path key={r} d={`M0 ${70 + r * 14} Q 100 ${62 + r * 14} 200 ${72 + r * 14}`} stroke="#3f9d4a" strokeWidth="6" fill="none" />
          ))}
          <path d="M0 112 Q 100 104 200 114 V 120 H 0 Z" fill="#6ACDFF" />
        </g>
      )}
      {id === "neithal" && (
        <g>
          <path d="M0 70 Q 50 62 100 70 T 200 70 V 120 H 0 Z" fill="#1f6fd0" className="tx-stage-wave" />
          <path d="M70 66 L 130 66 L 120 78 L 80 78 Z" fill="#8b5a2b" />
          <path d="M100 66 L 100 32 L 124 60 Z" fill="#fff" />
          <path d="M0 100 Q 100 92 200 102 V 120 H 0 Z" fill="#f6dfa4" />
        </g>
      )}
      {id === "paalai" && (
        <g>
          <circle cx="150" cy="34" r="18" fill="#fff3b0" />
          <path d="M0 96 Q 60 70 120 92 T 200 88 V 120 H 0 Z" fill="#e0a35a" />
          <path d="M40 96 L 40 70 M40 76 L 30 68 M40 80 L 50 72" stroke="#7a4a1c" strokeWidth="4" strokeLinecap="round" />
        </g>
      )}
    </svg>
  );
}

/* ------------------------------------------------------ adventure islands */

export function IslandArt({ id }: { id: string }) {
  return (
    <svg viewBox="0 0 220 180" className="tx-island-art" aria-hidden focusable="false">
      <path d="M30 96 Q 110 210 190 96 Z" fill="#a0643a" />
      <path d="M50 104 Q 110 180 170 104" fill="#7a4a24" />
      <ellipse cx="110" cy="96" rx="82" ry="22" fill="#62D99B" />
      <ellipse cx="110" cy="92" rx="76" ry="16" fill="#7ff0c4" />
      {id === "alphabet" &&
        ["அ", "ஆ", "இ"].map((l, i) => (
          <g key={l} transform={`translate(${70 + i * 34} ${46 + (i % 2) * 10})`}>
            <rect width="30" height="30" rx="6" fill={["#FFD447", "#FF69AC", "#6ACDFF"][i]} />
            <text x="15" y="23" textAnchor="middle" fontSize="20" fontWeight="800" fill="#fff" lang="ta" fontFamily="'Baloo Thambi 2', sans-serif">
              {l}
            </text>
          </g>
        ))}
      {id === "stories" && (
        <g>
          <rect x="80" y="44" width="60" height="44" fill="#C7A7FF" />
          <rect x="72" y="30" width="18" height="58" fill="#7138DB" />
          <rect x="130" y="30" width="18" height="58" fill="#7138DB" />
          <path d="M72 30 l 9 -14 l 9 14 Z M130 30 l 9 -14 l 9 14 Z" fill="#FF69AC" />
          <path d="M102 88 v -18 a 8 8 0 0 1 16 0 v 18 Z" fill="#5b2a86" />
        </g>
      )}
      {id === "songs" && (
        <g>
          {[78, 104, 132].map((x, i) => (
            <g key={x}>
              <path d={`M${x} 90 v -26`} stroke="#2f9e5b" strokeWidth="3" />
              <circle cx={x} cy={60} r="10" fill={["#FF69AC", "#FFD447", "#C7A7FF"][i]} />
            </g>
          ))}
          <text x="150" y="44" fontSize="26" fill="#7138DB" className="tx-island-note">♪</text>
          <text x="58" y="40" fontSize="22" fill="#FF69AC" className="tx-island-note">♫</text>
        </g>
      )}
      {id === "wisdom" && (
        <g>
          <path d="M50 92 L 110 20 L 170 92 Z" fill="#6ACDFF" />
          <path d="M110 20 L 94 40 L 110 34 L 124 42 Z" fill="#fff" />
          <path d="M104 92 C 98 80, 104 70, 110 64 C 116 70, 122 80, 116 92 Z" fill="#FFD447" className="tx-lamp-flame" />
        </g>
      )}
      {id === "heritage" && <Gopuram x={110} base={92} w={70} h={90} tiers={5} fill="#FF934A" />}
    </svg>
  );
}

/* --------------------------------------------------------- village scene */

export function Village({ className, style }: ArtProps) {
  return (
    <svg viewBox="0 0 1200 200" preserveAspectRatio="xMidYMax slice" className={className} style={style} aria-hidden focusable="false">
      <path d="M0 140 Q 300 100 600 130 T 1200 120 V 200 H 0 Z" fill="#62D99B" opacity="0.5" />
      <path d="M0 160 Q 300 140 600 158 T 1200 150 V 200 H 0 Z" fill="#3fbf8f" opacity="0.6" />
      <Gopuram x={600} base={150} w={70} h={96} tiers={5} fill="#a98bff" />
      {[180, 320, 860, 1000].map((x, i) => (
        <g key={x} transform={`translate(${x} ${150 - (i % 2) * 4})`}>
          <rect x="-22" y="-26" width="44" height="26" fill="#f3c98b" />
          <path d="M-32 -24 L 0 -52 L 32 -24 Z" fill="#b4532a" />
          <rect x="-6" y="-16" width="12" height="16" fill="#6b3a1e" />
        </g>
      ))}
      {[90, 440, 760, 1120].map((x) => (
        <g key={x} transform={`translate(${x} 150)`}>
          <path d="M0 0 Q 6 -40 2 -80" stroke="#8b5a2b" strokeWidth="6" fill="none" />
          {[0, 1, 2, 3].map((k) => (
            <path key={k} d={`M2 -80 q ${(k - 1.5) * 24} -6 ${(k - 1.5) * 32} 16`} stroke="#2f9e5b" strokeWidth="7" fill="none" strokeLinecap="round" />
          ))}
        </g>
      ))}
    </svg>
  );
}
