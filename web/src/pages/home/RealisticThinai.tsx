/* Realistic-style Kurinji (mountain with waterfalls) and Mullai (forest and pasture) dioramas.
   Pure SVG: gradients for light and shade, turbulence filters for rock and foliage texture,
   CSS-animated waterfalls, mist, cloud and water shimmer (paused by the page's motion settings). */

function Textures({ p }: { p: string }) {
  return (
    <>
      {/* Fine grain multiplied over a shape: rock and moss texture */}
      <filter id={`${p}-grain`} x="-5%" y="-5%" width="110%" height="110%">
        <feTurbulence type="fractalNoise" baseFrequency="0.85" numOctaves="3" seed="4" result="noise" />
        <feColorMatrix in="noise" type="saturate" values="0" result="mono" />
        <feComponentTransfer in="mono" result="soft">
          <feFuncA type="linear" slope="0.55" />
        </feComponentTransfer>
        <feComposite in="soft" in2="SourceGraphic" operator="in" result="clipped" />
        <feBlend in="SourceGraphic" in2="clipped" mode="multiply" />
      </filter>
      {/* Rough, natural ridgelines */}
      <filter id={`${p}-rough`} x="-5%" y="-5%" width="110%" height="110%">
        <feTurbulence type="fractalNoise" baseFrequency="0.035" numOctaves="2" seed="9" result="warp" />
        <feDisplacementMap in="SourceGraphic" in2="warp" scale="7" xChannelSelector="R" yChannelSelector="G" />
      </filter>
      <filter id={`${p}-soft`} x="-30%" y="-30%" width="160%" height="160%">
        <feGaussianBlur stdDeviation="4" />
      </filter>
    </>
  );
}

/* ------------------------------------------------------------------ Kurinji */

export function KurinjiRealistic() {
  const p = "tx-kur";
  return (
    <g>
      <defs>
        <Textures p={p} />
        <linearGradient id={`${p}-water`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#5fb3e6" />
          <stop offset="0.55" stopColor="#2f7fbf" />
          <stop offset="1" stopColor="#1b4f8a" />
        </linearGradient>
        <linearGradient id={`${p}-shade`} x1="1" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#8e8e8a" />
          <stop offset="1" stopColor="#4c4f4e" />
        </linearGradient>
        <linearGradient id={`${p}-lit`} x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor="#d9d8cf" />
          <stop offset="1" stopColor="#9b9a92" />
        </linearGradient>
        <linearGradient id={`${p}-moss`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#8cc152" />
          <stop offset="0.6" stopColor="#5e9a3a" />
          <stop offset="1" stopColor="#3f7429" />
        </linearGradient>
        <clipPath id={`${p}-mount`}>
          <path d="M18 398 L38 372 L60 354 L82 334 L98 320 L112 298 L128 272 L140 242 L152 208 L162 176 L172 150 L182 134 L192 146 L202 170 L216 196 L232 226 L246 262 L260 300 L272 340 L284 398 Z" />
        </clipPath>
      </defs>

      {/* Mirror lake that fades into the background (no earth base) */}
      <defs>
        <radialGradient id={`${p}-lake`} cx="0.5" cy="0.5" r="0.5">
          <stop offset="0" stopColor="#2f7fbf" />
          <stop offset="0.75" stopColor="#1b4f8a" />
          <stop offset="1" stopColor="#1b4f8a" stopOpacity="0" />
        </radialGradient>
        <clipPath id={`${p}-lake-clip`}>
          <ellipse cx="150" cy="412" rx="140" ry="40" />
        </clipPath>
      </defs>
      <ellipse cx="150" cy="412" rx="150" ry="46" fill={`url(#${p}-lake)`} />
      {/* Soft reflection of the peak */}
      <g clipPath={`url(#${p}-lake-clip)`}>
      <g opacity="0.3" transform="translate(0 796) scale(1 -1)">
        <path d="M18 398 L60 354 L98 320 L128 272 L152 208 L172 150 L182 134 L202 170 L232 226 L260 300 L284 398 Z" fill="#3f6a3a" />
        <path d="M172 150 L182 134 L202 170 L192 176 Z" fill="#ffffff" />
      </g>
      </g>
      <g className="tx-shimmer" stroke="#e6f6ff" strokeWidth="1.6" strokeLinecap="round" opacity="0.6">
        <path d="M60 424 h 22 M98 432 h 16 M196 430 h 24 M226 420 h 14 M140 440 h 18" />
      </g>

      {/* Mountain body */}
      <g filter={`url(#${p}-rough)`}>
        <g clipPath={`url(#${p}-mount)`} filter={`url(#${p}-grain)`}>
          <rect x="0" y="100" width="300" height="320" fill={`url(#${p}-lit)`} />
          {/* shadowed western face */}
          <path d="M182 134 L172 150 L162 176 L152 208 L140 242 L128 272 L112 298 L98 320 L82 334 L60 354 L38 372 L18 398 L170 398 L176 250 Z" fill={`url(#${p}-shade)`} />
          {/* rock crevices */}
          <path d="M182 138 L174 210 L166 300 M190 160 L204 240 L214 310 M152 220 L132 310 M220 214 L240 300 M236 250 L254 330 M118 300 L100 350" stroke="#3b3d3c" strokeWidth="2.4" fill="none" opacity="0.55" />
          <path d="M196 168 L208 250 M164 196 L156 270 M228 236 L244 300" stroke="#f3f2ea" strokeWidth="1.4" fill="none" opacity="0.5" />
          {/* moss and forest cover */}
          <path
            d="M18 398 L36 376 Q 58 356 72 338 Q 92 326 102 310 Q 118 304 126 284 Q 138 276 146 252 Q 152 270 160 262 Q 166 300 178 296 Q 186 330 196 326 Q 200 300 206 306 Q 214 340 226 334 Q 232 300 244 304 Q 254 330 266 336 L 284 398 Z"
            fill={`url(#${p}-moss)`}
          />
          <path d="M146 252 Q 152 222 160 200 Q 162 232 160 262 Z M226 334 Q 230 290 238 270 Q 242 300 244 304 Z M100 312 Q 108 290 118 280 Q 120 300 126 284 Z" fill="#6aa843" opacity="0.85" />
          {/* snow cap */}
          <path d="M150 214 L162 176 L172 150 L182 134 L192 146 L202 170 L214 194 Q 200 186 192 198 Q 184 184 176 200 Q 168 188 160 206 Q 156 200 150 214 Z" fill="#f4f7fb" />
          {/* lighter ridge highlight from the sun (upper right) */}
          <path d="M182 134 L192 146 L202 170 L216 196 L232 226 L246 262 L260 300" stroke="#fffbea" strokeWidth="3" fill="none" opacity="0.55" />
        </g>
      </g>

      {/* Waterfalls */}
      <g>
        <path d="M212 236 C 216 290 208 340 214 394" stroke="#cfeaff" strokeWidth="7" fill="none" strokeLinecap="round" opacity="0.85" />
        <path className="tx-fall" d="M212 236 C 216 290 208 340 214 394" stroke="#ffffff" strokeWidth="3.4" fill="none" strokeLinecap="round" />
        <path d="M116 300 C 120 330 112 360 118 396" stroke="#cfeaff" strokeWidth="5" fill="none" strokeLinecap="round" opacity="0.8" />
        <path className="tx-fall tx-fall--slow" d="M116 300 C 120 330 112 360 118 396" stroke="#ffffff" strokeWidth="2.4" fill="none" strokeLinecap="round" />
        <ellipse className="tx-mist" cx="214" cy="394" rx="20" ry="8" fill="#ffffff" filter={`url(#${p}-soft)`} />
        <ellipse className="tx-mist tx-mist--late" cx="118" cy="396" rx="14" ry="6" fill="#ffffff" filter={`url(#${p}-soft)`} />
      </g>

      {/* Kurinji flowers on the lower slopes */}
      {[
        [62, 384],
        [74, 378],
        [88, 386],
        [232, 380],
        [246, 386],
        [258, 380],
      ].map(([x, y]) => (
        <g key={`${x}-${y}`}>
          <circle cx={x} cy={y} r="3.4" fill="#6f7cf2" />
          <circle cx={x + 3} cy={y - 3} r="2.6" fill="#8e6cf0" />
        </g>
      ))}

      {/* Cloud drifting past the peak */}
      <g className="tx-cloud-drift" opacity="0.85">
        <ellipse cx="206" cy="160" rx="42" ry="12" fill="#ffffff" filter={`url(#${p}-soft)`} />
        <ellipse cx="176" cy="172" rx="26" ry="9" fill="#ffffff" filter={`url(#${p}-soft)`} />
      </g>
    </g>
  );
}

/* -------------------------------------------------------------------- Mullai */

const TREES: [number, number, number][] = [
  [64, 290, 30],
  [96, 268, 36],
  [134, 252, 40],
  [176, 258, 38],
  [214, 272, 34],
  [244, 292, 28],
  [84, 318, 26],
  [196, 312, 26],
];

export function MullaiRealistic() {
  const p = "tx-mul";
  return (
    <g>
      <defs>
        <Textures p={p} />
        <radialGradient id={`${p}-canopy`} cx="0.62" cy="0.3" r="0.8">
          <stop offset="0" stopColor="#7ec455" />
          <stop offset="0.55" stopColor="#3f8a3a" />
          <stop offset="1" stopColor="#1f5a2c" />
        </radialGradient>
        <linearGradient id={`${p}-hill`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#4f8f3c" />
          <stop offset="1" stopColor="#2f6a2c" />
        </linearGradient>
        <linearGradient id={`${p}-meadow`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#a6d36a" />
          <stop offset="1" stopColor="#6fae45" />
        </linearGradient>
      </defs>

      {/* Soft ground shadow (no earth base) */}
      <ellipse cx="150" cy="410" rx="140" ry="26" fill="#000" opacity="0.18" />
      <ellipse cx="150" cy="398" rx="130" ry="30" fill="#5b9a3c" />

      {/* Rolling forested hill */}
      <g filter={`url(#${p}-rough)`}>
        <path d="M22 396 Q 40 300 120 262 Q 160 236 200 262 Q 262 296 278 396 Z" fill={`url(#${p}-hill)`} filter={`url(#${p}-grain)`} />
      </g>

      {/* Tree canopies, back to front */}
      {TREES.map(([x, y, r], i) => (
        <g key={i} className={i % 3 === 0 ? "tx-sway" : undefined} style={{ transformOrigin: `${x}px ${y + r}px` }}>
          <rect x={x - 3} y={y + r * 0.5} width="6" height={r * 0.9} fill="#4a2f1a" />
          <circle cx={x} cy={y} r={r} fill={`url(#${p}-canopy)`} filter={`url(#${p}-grain)`} />
          <circle cx={x - r * 0.45} cy={y + r * 0.15} r={r * 0.62} fill={`url(#${p}-canopy)`} />
          <circle cx={x + r * 0.42} cy={y + r * 0.25} r={r * 0.55} fill={`url(#${p}-canopy)`} />
        </g>
      ))}

      {/* Meadow (pasture) in front */}
      <path d="M20 398 Q 60 350 150 352 Q 240 350 280 398 Q 150 430 20 398 Z" fill={`url(#${p}-meadow)`} filter={`url(#${p}-grain)`} />

      {/* Stream winding through the pasture */}
      <path d="M232 360 Q 196 372 170 368 Q 130 362 110 384 Q 100 396 112 410" stroke="#5fb3e6" strokeWidth="9" fill="none" strokeLinecap="round" />
      <path className="tx-fall tx-fall--slow" d="M232 360 Q 196 372 170 368 Q 130 362 110 384 Q 100 396 112 410" stroke="#e6f6ff" strokeWidth="2.4" fill="none" strokeLinecap="round" />

      {/* Jasmine (mullai) flowers */}
      {Array.from({ length: 16 }, (_, k) => (
        <circle key={k} cx={44 + ((k * 41) % 214)} cy={372 + ((k * 17) % 26)} r="2.4" fill="#ffffff" />
      ))}

      {/* Grazing cattle */}
      {[
        [68, 380, 1],
        [196, 386, 0.85],
      ].map(([x, y, s]) => (
        <g key={x} transform={`translate(${x} ${y}) scale(${s})`}>
          <ellipse cx="0" cy="0" rx="18" ry="9" fill="#efe6d6" />
          <ellipse cx="-4" cy="-2" rx="6" ry="5" fill="#7a5232" opacity="0.8" />
          <path d="M16 -2 q 10 -2 12 6 q -2 6 -8 6 q -4 -2 -4 -12 Z" fill="#e6dccb" />
          <path d="M20 -4 l -2 -6 M26 -4 l 2 -6" stroke="#5a3a1e" strokeWidth="1.6" strokeLinecap="round" />
          {[-12, -5, 6, 12].map((lx) => (
            <rect key={lx} x={lx} y="6" width="3" height="9" rx="1" fill="#d6cab6" />
          ))}
        </g>
      ))}
    </g>
  );
}
