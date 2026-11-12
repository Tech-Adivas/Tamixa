/**
 * Shared chrome of the puzzle games — web counterparts of mobile `PuzzleAppUi.kt`, `FrostedUi.kt`
 * (FrostedControlButton), `TamixaMascot`, `RewardEarnedPanel` and the Word Detective hub art (Play3DButton, HubPanel).
 */
import { useEffect, useRef, type CSSProperties, type ReactNode } from "react";
import "./puzzles.css";
import type { Lang } from "../../../kid/i18n";
import { useRewardBalance, type RewardOutcome } from "../../../kid/rewards";
import { Icons, useReducedMotion } from "../../../kid/ui";
import { RewardStrings } from "./rewardStrings";

// ---------- extra icons (inline SVG, same style as kid Icons) ----------
const svg = (children: ReactNode, size = 24) => (
  <svg viewBox="0 0 24 24" width={size} height={size} fill="none" stroke="currentColor" strokeWidth={2.2} strokeLinecap="round" strokeLinejoin="round" aria-hidden>
    {children}
  </svg>
);

export const PzIcons = {
  RotateRight: () => svg(<><path d="M20 12a8 8 0 1 1-2.6-5.9" /><path d="M20 4v5h-5" /></>),
  Flip: () => svg(<><path d="M12 3v18" strokeDasharray="2 3" /><path d="M9 7 3 17h6z" /><path d="M15 7l6 10h-6z" fill="currentColor" /></>),
  Replay: () => svg(<><path d="M4 12a8 8 0 1 0 2.6-5.9" /><path d="M4 4v5h5" /><path d="M10.5 9.5v5l4-2.5z" fill="currentColor" /></>),
  GridView: () => svg(<><rect x="4" y="4" width="7" height="7" rx="1.5" /><rect x="13" y="4" width="7" height="7" rx="1.5" /><rect x="4" y="13" width="7" height="7" rx="1.5" /><rect x="13" y="13" width="7" height="7" rx="1.5" /></>),
  VolumeOff: () => svg(<><path d="M4 9v6h4l5 4V5L8 9z" /><path d="M17 9l5 6M22 9l-5 6" /></>),
  TouchApp: () => svg(<><path d="M9 11V5.5a1.5 1.5 0 0 1 3 0V11" /><path d="M12 10.5a1.5 1.5 0 0 1 3 0V12a1.5 1.5 0 0 1 3 0v3a6 6 0 0 1-6 6h-.5a6 6 0 0 1-5-2.7L4 14.5a1.5 1.5 0 0 1 2.4-1.8L9 15" /></>),
  Timer: () => svg(<><circle cx="12" cy="13" r="8" /><path d="M12 9v4l2.5 1.5M9 2h6" /></>),
  Cards: () => svg(<><rect x="3" y="6" width="12" height="15" rx="2" /><path d="M8 3h11a2 2 0 0 1 2 2v13" /></>),
};

/** Gold "art" star used for stars and rewards (same in both themes, like mobile `FrostedUi.star`). */
export const STAR_GOLD = "#FFC857";

export function StarShape({ size = 16, earned = true, className }: { size?: number; earned?: boolean; className?: string }) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} aria-hidden className={className}>
      <path
        d="M12 2.6l2.8 5.9 6.4.8-4.7 4.5 1.2 6.4L12 17.1l-5.7 3.1 1.2-6.4-4.7-4.5 6.4-.8z"
        fill={earned ? STAR_GOLD : "none"}
        stroke={earned ? "#C48A2C" : "var(--k-text-soft)"}
        strokeOpacity={earned ? 1 : 0.55}
        strokeWidth={earned ? 1.2 : 2}
        strokeLinejoin="round"
      />
    </svg>
  );
}

/** 3 stars, filled / outlined (mobile puzzle `StarRow`). */
export function PzStarRow({ earned, size = 16, label }: { earned: number; size?: number; label?: string }) {
  return (
    <span className="pz-starrow" role={label ? "img" : undefined} aria-label={label} aria-hidden={label ? undefined : true}>
      {[0, 1, 2].map((i) => (
        <StarShape key={i} size={size} earned={i < earned} />
      ))}
    </span>
  );
}

/** Tamixa mascot: an emoji in a warm glossy disc (mobile `TamixaMascot`). */
export function Mascot({ size = 64, emoji = "🧸", className = "", style }: { size?: number; emoji?: string; className?: string; style?: CSSProperties }) {
  return (
    <span className={`pz-mascot ${className}`} style={{ width: size, height: size, fontSize: size * 0.46, ...style }} aria-hidden>
      {emoji}
    </span>
  );
}

/** Mascot with a speech bubble: title + one line (mobile `MascotBubble`). [mascotSize] 0 = bubble only. */
export function MascotBubble({ title, body, highlightBody = false, mascotSize = 64, live = false }: { title: ReactNode; body: ReactNode; highlightBody?: boolean; mascotSize?: number; live?: boolean }) {
  return (
    <div className="pz-bubble-row">
      {mascotSize > 0 ? <Mascot size={mascotSize} /> : null}
      <div className="k-card pz-bubble">
        <p className="pz-bubble-title">{title}</p>
        <p className={`pz-bubble-body ${highlightBody ? "pz-bubble-body--hl" : ""}`} aria-live={live ? "polite" : undefined}>
          {body}
        </p>
      </div>
    </div>
  );
}

/** Frosted label pill (mobile `FrostedPill`). */
export function Pill({ children, strong = false }: { children: ReactNode; strong?: boolean }) {
  return <span className={`pz-pill ${strong ? "pz-pill--strong" : ""}`}>{children}</span>;
}

/** Game control: icon over label; primary = theme primary button, active = soft brand fill (mobile `FrostedControlButton`). */
export function ControlButton({
  icon,
  label,
  onClick,
  primary = false,
  active = false,
  disabled = false,
  badge,
  className = "",
}: {
  icon: ReactNode;
  label: string;
  onClick: () => void;
  primary?: boolean;
  active?: boolean;
  disabled?: boolean;
  badge?: string;
  className?: string;
}) {
  const cls = ["pz-ctrl", primary ? "pz-ctrl--primary" : active ? "pz-ctrl--active" : "", className].join(" ");
  return (
    <button type="button" className={cls} onClick={onClick} disabled={disabled} aria-label={badge !== undefined ? `${label}, ${badge}` : label}>
      <span className={primary ? "pz-ctrl-icon pz-ctrl-icon--big" : "pz-ctrl-icon"}>{icon}</span>
      <span className="pz-ctrl-label">{label}</span>
      {badge !== undefined ? (
        <span className="pz-ctrl-badge" aria-hidden>
          {badge}
        </span>
      ) : null}
    </button>
  );
}

/** Stat chip: small icon + bold text (mobile memory `StatChip`). */
export function StatChip({ icon, text, className = "" }: { icon: ReactNode; text: string; className?: string }) {
  return (
    <span className={`pz-stat ${className}`}>
      <span className="pz-stat-icon">{icon}</span>
      <span>{text}</span>
    </span>
  );
}

/** Falling confetti in the Tangram piece colours (hidden under reduced motion). */
export const CONFETTI_COLORS = ["#4FB3F6", "#FF9A3C", "#FF6FA8", "#3B4FB0", "#FFD23F", "#4FD1A5", "#FF7B6B"];

export function Confetti() {
  const reduced = useReducedMotion();
  if (reduced) return null;
  return (
    <div className="pz-confetti" aria-hidden>
      {Array.from({ length: 36 }, (_, i) => {
        const seed = ((i * 7919) % 1000) / 1000;
        const left = ((i * 0.137 + seed) % 1) * 100;
        return <span key={i} style={{ left: `${left}%`, background: CONFETTI_COLORS[i % CONFETTI_COLORS.length], animationDelay: `${-seed * 3.2}s` }} />;
      })}
    </div>
  );
}

/**
 * Dims the screen and shows [children] in a solid panel (pause menu, celebration) — mobile `PuzzleOverlay`.
 * Focus moves into the panel; Escape calls [onEscape] when given.
 */
export function PuzzleOverlay({ label, children, confetti = false, onEscape }: { label: string; children: ReactNode; confetti?: boolean; onEscape?: () => void }) {
  const panel = useRef<HTMLDivElement>(null);
  useEffect(() => {
    const first = panel.current?.querySelector<HTMLElement>("button, [href], [tabindex]:not([tabindex='-1'])");
    first?.focus();
  }, []);
  useEffect(() => {
    if (!onEscape) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") onEscape();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onEscape]);
  return (
    <div className="pz-overlay">
      {confetti ? <Confetti /> : null}
      <div ref={panel} className="k-card pz-overlay-panel" role="dialog" aria-modal="true" aria-label={label}>
        {children}
      </div>
    </div>
  );
}

/** One of the three big celebration stars; pops in after [delayMs] (mobile `AnimatedStar`). */
export function AnimatedStars({ earned }: { earned: number }) {
  return (
    <div className="pz-bigstars" role="img" aria-label={`${earned}/3 ★`}>
      {[0, 1, 2].map((i) => (
        <span key={i} className="pz-bigstar" style={{ animationDelay: `${200 * i}ms` }}>
          <StarShape size={52} earned={i < earned} />
        </span>
      ))}
    </div>
  );
}

/** Shared family balance "⭐ n   🪙 n" (mobile `RewardBalanceChip`). */
export function BalanceChip() {
  const balance = useRewardBalance();
  if (!balance) return null;
  return (
    <span className="pz-balance" aria-label={`⭐ ${balance.stars}, 🪙 ${balance.coins}`}>
      ⭐ {balance.stars}&nbsp;&nbsp; 🪙 {balance.coins}
    </span>
  );
}

/** What the shared reward service decided for this completion (mobile `RewardEarnedPanel`). null = still saving. */
export function RewardPanel({ outcome, lang }: { outcome: RewardOutcome | null; lang?: Lang }) {
  let content: ReactNode;
  if (!outcome) {
    content = (
      <span className="pz-reward-row">
        <span className="pz-spinner" aria-hidden />
        {RewardStrings.saving(lang)}
      </span>
    );
  } else if (outcome.kind === "pending") {
    content = <span>{RewardStrings.pending(lang)}</span>;
  } else if (outcome.kind === "rejected") {
    content = <span className="k-muted">{RewardStrings.notCounted(lang)}</span>;
  } else {
    const r = outcome.result;
    content =
      r.starsEarned > 0 || r.coinsEarned > 0 ? (
        <>
          <span className="pz-reward-earned">{RewardStrings.earned(lang)}</span>
          <span className="pz-reward-amounts">
            {r.starsEarned > 0 ? <span>+{r.starsEarned} ⭐</span> : null}
            {r.coinsEarned > 0 ? <span>+{r.coinsEarned} 🪙</span> : null}
          </span>
        </>
      ) : (
        <span>{RewardStrings.alreadyEarned(lang)}</span>
      );
  }
  return (
    <div className="pz-reward" aria-live="polite">
      {content}
      {outcome?.kind === "confirmed" && outcome.result.balance ? (
        <span className="pz-balance">
          ⭐ {outcome.result.balance.stars}&nbsp;&nbsp; 🪙 {outcome.result.balance.coins}
        </span>
      ) : null}
    </div>
  );
}

/** Level tile of the Tangram / Memory grids: number, art, stars; gradient when open (mobile `LevelTile`). */
export function LevelTile({
  number,
  unlocked,
  stars,
  gradient,
  label,
  onClick,
  children,
}: {
  number: number;
  unlocked: boolean;
  stars: number | null;
  gradient: readonly [string, string];
  label: string;
  onClick: () => void;
  children: ReactNode;
}) {
  const current = unlocked && stars === null;
  const cls = ["pz-tile", unlocked ? "pz-tile--open" : "pz-tile--locked", stars !== null ? "pz-tile--done" : "", current ? "pz-tile--current" : ""].join(" ");
  return (
    <button
      type="button"
      className={cls}
      disabled={!unlocked}
      aria-label={label}
      onClick={onClick}
      style={unlocked ? { background: `linear-gradient(135deg, ${gradient[0]}eb, ${gradient[1]}eb)` } : undefined}
    >
      <span className="pz-tile-num">{number}</span>
      <span className="pz-tile-art">
        {unlocked ? (
          children
        ) : (
          <span className="pz-lock">
            <Icons.Lock size={22} />
          </span>
        )}
      </span>
      <PzStarRow earned={stars ?? 0} size={15} />
    </button>
  );
}

/** Colours of a Word Detective / hub game card (mobile `HubCardStyle`). */
export interface HubStyle {
  glow: string;
  button: readonly [string, string, string];
  buttonDepth: string;
  platform: string;
  progress: readonly [string, string];
}

export const DetectiveStyle: HubStyle = { glow: "#818CF8", button: ["#A5B4FC", "#6366F1", "#4338CA"], buttonDepth: "#312E81", platform: "#818CF8", progress: ["#C7D2FE", "#6366F1"] };
export const EnglishCardStyle: HubStyle = { glow: "#22D3EE", button: ["#6EF0E0", "#14C3D6", "#0B8FB0"], buttonDepth: "#075E78", platform: "#22D3EE", progress: ["#7DF9FF", "#14B8D6"] };
export const TamilCardStyle: HubStyle = { glow: "#FF9A5B", button: ["#FFB86B", "#FF7A45", "#D9468F"], buttonDepth: "#8E2A5E", platform: "#FF9A3C", progress: ["#FFC16B", "#FF5E7E"] };
export const CatcherHeroStyle: HubStyle = { glow: "#E879F9", button: ["#F0ABFC", "#D946EF", "#9333EA"], buttonDepth: "#6B21A8", platform: "#E879F9", progress: ["#F9A8D4", "#D946EF"] };
export const HUB_GOLD = "#FFC857";

const hubVars = (style: HubStyle): CSSProperties =>
  ({
    "--pz-glow": style.glow,
    "--pz-face": `linear-gradient(180deg, ${style.button.join(", ")})`,
    "--pz-depth": style.buttonDepth,
    "--pz-platform": style.platform,
  }) as CSSProperties;

/** Glossy 3D game button with a coloured depth layer (mobile `Play3DButton`); Ancient uses the heritage button. */
export function Play3DButton({ label, style, onClick, showIcon = true, ariaLabel, disabled }: { label: string; style: HubStyle; onClick: () => void; showIcon?: boolean; ariaLabel?: string; disabled?: boolean }) {
  return (
    <button type="button" className="pz-3d" style={hubVars(style)} onClick={onClick} aria-label={ariaLabel} disabled={disabled}>
      <span className="pz-3d-face">
        {showIcon ? <Icons.Play size={26} /> : null}
        <span>{label}</span>
      </span>
    </button>
  );
}

/** Themed card with a soft glow rim (mobile `HubPanel`). */
export function HubPanel({ glow = "#8B5CF6", children, className = "", corner = 24, onClick, label, disabled }: { glow?: string; children: ReactNode; className?: string; corner?: number; onClick?: () => void; label?: string; disabled?: boolean }) {
  const style = { "--pz-glow": glow, borderRadius: corner } as CSSProperties;
  if (onClick) {
    return (
      <button type="button" className={`k-card pz-hub ${className}`} style={style} onClick={onClick} aria-label={label} disabled={disabled}>
        {children}
      </button>
    );
  }
  return (
    <div className={`k-card pz-hub ${className}`} style={style}>
      {children}
    </div>
  );
}

/** Game card with the game's tinted glass and a breathing neon edge (mobile `hubCard`). */
export function HubCard({ style, children, onClick, label }: { style: HubStyle; children: ReactNode; onClick?: () => void; label?: string }) {
  if (onClick) {
    return (
      <button type="button" className="pz-hubcard" style={hubVars(style)} onClick={onClick} aria-label={label}>
        {children}
      </button>
    );
  }
  return (
    <div className="pz-hubcard" style={hubVars(style)}>
      {children}
    </div>
  );
}

/** Glowing progress bar (mobile `GlowProgressBar`). */
export function GlowProgressBar({ value, style, label }: { value: number; style: HubStyle; label?: string }) {
  const pct = Math.max(0, Math.min(1, value)) * 100;
  return (
    <div className="pz-glowbar" role="progressbar" aria-valuemin={0} aria-valuemax={100} aria-valuenow={Math.round(pct)} aria-label={label} style={hubVars(style)}>
      <span style={{ width: `${pct}%`, background: `linear-gradient(90deg, ${style.progress[0]}, ${style.progress[1]})` }} />
    </div>
  );
}
