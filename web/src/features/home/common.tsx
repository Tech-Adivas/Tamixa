/**
 * Small shared pieces of the home feature: extra icons, the heritage laurel, story rows and profile menu rows.
 */
import { useLayoutEffect, useRef, useState, type ReactNode } from "react";
import { resolveCoverUrl } from "../../lib/api";
import { useTheme } from "../../kid/theme";
import { fittedLabelSize, longestWord } from "./homeLogic";

type IconProps = { size?: number };
function Svg({ size = 24, children }: IconProps & { children: ReactNode }) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} fill="none" stroke="currentColor" strokeWidth={2.2} strokeLinecap="round" strokeLinejoin="round" aria-hidden>
      {children}
    </svg>
  );
}
export const MicIcon = (p: IconProps) => (
  <Svg {...p}>
    <rect x="9" y="3" width="6" height="11" rx="3" />
    <path d="M5 11a7 7 0 0 0 14 0M12 18v3" />
  </Svg>
);
export const ChevronRightIcon = (p: IconProps) => (
  <Svg {...p}>
    <path d="M9 6l6 6-6 6" />
  </Svg>
);
export const ChevronLeftIcon = (p: IconProps) => (
  <Svg {...p}>
    <path d="M15 6l-6 6 6 6" />
  </Svg>
);
export const FlameIcon = (p: IconProps) => (
  <Svg {...p}>
    <path d="M12 3c1 3.5 5 5.5 5 10a5 5 0 0 1-10 0c0-2.5 1.5-4 2.5-5 .3 1.6 1 2.6 2 3 0-3 .5-5.5.5-8z" />
  </Svg>
);
export const CrownIcon = (p: IconProps) => (
  <Svg {...p}>
    <path d="M3 8l4.5 4L12 5l4.5 7L21 8l-2 10H5z" />
  </Svg>
);
export const LogoutIcon = (p: IconProps) => (
  <Svg {...p}>
    <path d="M15 4h4a1 1 0 0 1 1 1v14a1 1 0 0 1-1 1h-4M10 17l-5-5 5-5M5 12h11" />
  </Svg>
);
export const GlobeIcon = (p: IconProps) => (
  <Svg {...p}>
    <circle cx="12" cy="12" r="9" />
    <path d="M3 12h18M12 3c2.5 2.7 3.8 5.7 3.8 9s-1.3 6.3-3.8 9c-2.5-2.7-3.8-5.7-3.8-9S9.5 5.7 12 3z" />
  </Svg>
);
export const PaletteIcon = (p: IconProps) => (
  <Svg {...p}>
    <path d="M12 3a9 9 0 1 0 0 18c1.2 0 1.8-.8 1.8-1.7 0-1.2-1-1.5-1-2.6 0-1 .8-1.7 1.8-1.7H17a4 4 0 0 0 4-4C21 6.6 17 3 12 3z" />
    <circle cx="7.5" cy="11" r="1" fill="currentColor" />
    <circle cx="10" cy="7" r="1" fill="currentColor" />
    <circle cx="15" cy="7.5" r="1" fill="currentColor" />
  </Svg>
);
export const GridIcon = (p: IconProps) => (
  <Svg {...p}>
    <rect x="4" y="4" width="7" height="7" rx="1.5" />
    <rect x="13" y="4" width="7" height="7" rx="1.5" />
    <rect x="4" y="13" width="7" height="7" rx="1.5" />
    <rect x="13" y="13" width="7" height="7" rx="1.5" />
  </Svg>
);

/** Gold laurel sprig (mobile `Laurel`), mirrored for the right side. */
export function Laurel({ mirrored = false }: { mirrored?: boolean }) {
  return (
    <svg width="38" height="26" viewBox="0 0 38 26" aria-hidden style={{ transform: mirrored ? "scaleX(-1)" : undefined, flexShrink: 0 }}>
      <defs>
        <linearGradient id="hm-laurel-gold" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#FFE9A0" />
          <stop offset="1" stopColor="#B07A26" />
        </linearGradient>
      </defs>
      <path d="M2 16 Q19 13 38 14.3" stroke="url(#hm-laurel-gold)" strokeWidth="1.6" fill="none" />
      {[0, 1, 2, 3].map((i) => {
        const x = 38 * (0.18 + i * 0.2);
        return (
          <g key={i} fill="url(#hm-laurel-gold)">
            <path d={`M${x} 14.6 Q${x - 0.5} 7 ${x - 6} 3.6 Q${x - 6.5} 12 ${x} 14.6z`} />
            <path d={`M${x + 2.3} 15.6 Q${x + 1.9} 22 ${x - 2.8} 25 Q${x - 3.3} 17.5 ${x + 2.3} 15.6z`} />
          </g>
        );
      })}
    </svg>
  );
}

/** Story cover with an emoji placeholder when the story has none. */
export function StoryCover({ url, className = "" }: { url: string | null | undefined; className?: string }) {
  const src = resolveCoverUrl(url);
  return (
    <span className={`hm-cover ${className}`} aria-hidden>
      {src ? <img src={src} alt="" loading="lazy" /> : <span className="hm-cover-ph">📖</span>}
    </span>
  );
}

/** One story in a list (search, favorites): cover, title, theme, optional trailing action. */
export function StoryRow({ title, meta, cover, onOpen, trailing, openLabel }: { title: string; meta?: string; cover: string | null | undefined; onOpen: () => void; trailing?: ReactNode; openLabel: string }) {
  return (
    <div className="k-card hm-story-row">
      <button type="button" className="hm-story-main" onClick={onOpen} aria-label={`${openLabel}: ${title}`}>
        <StoryCover url={cover} />
        <span className="hm-story-text">
          <span className="hm-story-title">{title}</span>
          {meta ? <span className="hm-story-meta">{meta}</span> : null}
        </span>
      </button>
      {trailing}
    </div>
  );
}

/** Profile section card with a title badge (mobile `ProfileSectionCard`). */
export function ProfileSection({ title, icon, children }: { title: string; icon: ReactNode; children: ReactNode }) {
  return (
    <section className="k-card hm-psection" aria-label={title}>
      <div className="hm-psection-head">
        <span className="hm-pbadge">{icon}</span>
        <h2>{title}</h2>
      </div>
      {children}
    </section>
  );
}

/** Row inside a profile section (mobile `ProfileMenuItem` compact): icon / theme art, label, chevron. */
export function ProfileMenuRow({ icon, art, label, onClick }: { icon: ReactNode; art?: string | null; label: string; onClick: () => void }) {
  const { isAncient } = useTheme();
  return (
    <button type="button" className="hm-prow" onClick={onClick}>
      {art ? <img src={art} alt="" className="hm-prow-art" /> : <span className={`hm-prow-icon ${isAncient ? "hm-prow-icon--ancient" : ""}`}>{icon}</span>}
      <span className="hm-prow-label">{label}</span>
      <ChevronRightIcon size={20} />
    </button>
  );
}

let measureCanvas: HTMLCanvasElement | null = null;
/** Width of `text` at `size`px in the element's font, or 0 when measuring is unavailable (tests / old browsers). */
function measureWord(el: HTMLElement, text: string, size: number): number {
  if (typeof document === "undefined") return 0;
  measureCanvas ??= document.createElement("canvas");
  const ctx = measureCanvas.getContext?.("2d");
  if (!ctx) return 0;
  const cs = getComputedStyle(el);
  ctx.font = `${cs.fontWeight} ${size}px ${cs.fontFamily}`;
  return ctx.measureText(text).width;
}

/**
 * Tile label that never breaks inside a word (mobile `FittedTileLabel`): shrinks from 13px down to 10px until its
 * longest word fits the available width; at most two lines.
 */
export function FitLabel({ text }: { text: string }) {
  const ref = useRef<HTMLSpanElement>(null);
  const [size, setSize] = useState(13);
  useLayoutEffect(() => {
    const el = ref.current;
    if (!el) return;
    const word = longestWord(text);
    const fit = () => setSize(fittedLabelSize(measureWord(el, word, 13), el.clientWidth));
    fit();
    if (typeof ResizeObserver === "undefined") return;
    const ro = new ResizeObserver(fit);
    ro.observe(el);
    return () => ro.disconnect();
  }, [text]);
  return (
    <span ref={ref} className="hm-fit" style={{ fontSize: size, lineHeight: `${size + 3}px` }}>
      {text}
    </span>
  );
}

export const HeartFilledIcon = (p: IconProps) => (
  <Svg {...p}>
    <path d="M12 20s-7-4.4-9-9a5 5 0 0 1 9-3 5 5 0 0 1 9 3c-2 4.6-9 9-9 9z" />
  </Svg>
);

/** Pastel tile gradients (mobile `TamixaPastel.tint*`). */
export const Tints = {
  yellow: "linear-gradient(180deg, #FFF4D6, #FFE9B8)",
  pink: "linear-gradient(180deg, #FFE6F0, #FFD6E6)",
  lavender: "linear-gradient(180deg, #F0EBFF, #E3DAFF)",
  mint: "linear-gradient(180deg, #E3F8EF, #CDEFE1)",
  sky: "linear-gradient(180deg, #E5F1FF, #D3E6FF)",
  peach: "linear-gradient(180deg, #FFEEE3, #FFE0CC)",
} as const;
