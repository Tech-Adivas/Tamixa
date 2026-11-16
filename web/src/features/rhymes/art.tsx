/**
 * Rhymes visuals — ports of mobile `RhymeArt.kt` and `catcher/CatcherArt.kt` (+ the Puzzle hub button / glow bar
 * they reuse). Modern keeps each game's own colours; Ancient switches to the heritage card / emerald button via CSS.
 */
import type { CSSProperties, ReactNode } from "react";
import { CatcherHeroStyle, rhymeTheme, styleVars, type HubStyle } from "./styles";
import { resolveCoverUrl } from "../../lib/api";
import { useRewardBalance } from "../../kid/rewards";
import { Common } from "../../kid/i18n";
import { Icons } from "../../kid/icons";
import { useReducedMotion } from "../../kid/useReducedMotion";
import "./rhymes.css";

// ------------------------------------------------------------------------------------------ pieces

/** Cover art: the admin-uploaded illustration, otherwise an original drawn card (category colours + icon + notes). */
export function RhymeArt({ category, coverUrl, className = "", iconSize = 44, animate = false, style }: { category: string; coverUrl?: string | null; className?: string; iconSize?: number; animate?: boolean; style?: CSSProperties }) {
  const theme = rhymeTheme(category);
  const reduced = useReducedMotion();
  const src = resolveCoverUrl(coverUrl ?? null);
  return (
    <div
      className={`rh-art ${animate && !reduced ? "rh-art--animate" : ""} ${className}`}
      style={{ background: `linear-gradient(135deg, ${theme.colors[0]}eb, ${theme.colors[1]}eb)`, ...style }}
      aria-hidden
    >
      {src ? (
        <img src={src} alt="" loading="lazy" />
      ) : (
        <>
          <span className="rh-art__halo" />
          {[0, 1, 2, 3, 4].map((i) => (
            <span key={i} className={`rh-art__note ${i % 2 === 0 ? "rh-art__note--big" : ""}`} style={{ left: `${12 + i * 19}%`, top: `${22 + (i % 2) * 55}%`, animationDelay: `${i * 0.5}s` }} />
          ))}
          <span className="rh-art__icon" style={{ fontSize: iconSize }}>
            {theme.icon}
          </span>
        </>
      )}
    </div>
  );
}

/** Tamixa mascot wearing headphones, holding a microphone, gently bobbing. */
export function SingingMascot({ size, animate }: { size: number; animate: boolean }) {
  const reduced = useReducedMotion();
  return (
    <div className={`rh-mascot ${animate && !reduced ? "rh-mascot--bob" : ""}`} style={{ width: size, height: size }} aria-hidden>
      <span className="rh-mascot__face" style={{ fontSize: size * 0.45 }}>
        🧸
      </span>
      <svg viewBox="0 0 100 100" className="rh-mascot__phones">
        <defs>
          <linearGradient id="rhCup" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0" stopColor="#F0ABFC" />
            <stop offset="1" stopColor="#D946EF" />
          </linearGradient>
        </defs>
        <path d="M14 46 A36 36 0 0 1 86 46" fill="none" stroke="#7C3AED" strokeWidth="7" strokeLinecap="round" />
        <rect x="5" y="37" width="16" height="26" rx="7" fill="url(#rhCup)" />
        <rect x="79" y="37" width="16" height="26" rx="7" fill="url(#rhCup)" />
      </svg>
      <span className="rh-mascot__mic" style={{ fontSize: size * 0.3 }}>
        🎤
      </span>
    </div>
  );
}

/** Glossy 3D game button (mobile `Play3DButton`). */
export function Play3DButton({ children, style = CatcherHeroStyle, onClick, label, disabled, icon = true, className = "" }: { children: ReactNode; style?: HubStyle; onClick: () => void; label?: string; disabled?: boolean; icon?: boolean; className?: string }) {
  return (
    <button type="button" className={`rh-3d ${className}`} style={styleVars(style)} onClick={onClick} aria-label={label} disabled={disabled}>
      <span className="rh-3d__face">
        {icon ? <span aria-hidden>▶</span> : null}
        <span>{children}</span>
      </span>
    </button>
  );
}

/** Glowing progress bar (mobile `GlowProgressBar`). */
export function GlowBar({ value, style = CatcherHeroStyle, label }: { value: number; style?: HubStyle; label?: string }) {
  const pct = Math.max(0, Math.min(1, value)) * 100;
  return (
    <div className="rh-glowbar" style={styleVars(style)} role="progressbar" aria-valuemin={0} aria-valuemax={100} aria-valuenow={Math.round(pct)} aria-label={label}>
      <span style={{ width: `${pct}%` }} />
    </div>
  );
}

/** 3 gold / outline stars (mobile `Stars` / `StarRow`). */
export function HubStars({ earned, size = 16 }: { earned: number; size?: number }) {
  return (
    <span className="rh-stars" aria-label={`${earned}/3 ★`} style={{ fontSize: size }}>
      {[0, 1, 2].map((i) => (
        <span key={i} className={i < earned ? "rh-star rh-star--on" : "rh-star"} aria-hidden>
          ★
        </span>
      ))}
    </span>
  );
}

/** Shared star / coin balance (mobile `RewardBalanceChip`). */
export function BalanceChip() {
  const balance = useRewardBalance();
  return (
    <span className="rh-balance" aria-label={`${Common.stars()}: ${balance?.stars ?? "–"}`}>
      ⭐ {balance?.stars ?? "–"}
      <span aria-hidden> 🪙 {balance?.coins ?? "–"}</span>
    </span>
  );
}

/** Mascot with a speech bubble (mobile `MascotSays`). */
export function MascotSays({ text, animate, size = 80 }: { text: string; animate: boolean; size?: number }) {
  return (
    <div className="rh-says">
      <SingingMascot size={size} animate={animate} />
      <div className="rh-panel rh-says__bubble" style={styleVars(CatcherHeroStyle)} aria-live="polite">
        {text}
      </div>
    </div>
  );
}

/** Rounded search box (library and Rhymes Catcher home). */
export function SearchField({ value, onChange, label }: { value: string; onChange: (v: string) => void; label: string }) {
  return (
    <label className="rh-search">
      <Icons.Search size={22} />
      <span className="k-sr-only">{label}</span>
      <input type="search" value={value} placeholder={label} maxLength={60} onChange={(e) => onChange(e.target.value.slice(0, 60))} />
    </label>
  );
}
