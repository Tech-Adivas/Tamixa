/**
 * Shared kid-experience UI primitives (web counterparts of mobile ThemedUi / TamixaButton / TamixaCard ...).
 * Styling lives in kid.css; every component follows the active theme through CSS variables.
 */
import { useEffect, useState, type ReactNode, type CSSProperties } from "react";
import { useNavigate } from "react-router-dom";
import { Common } from "./i18n";
import { img } from "./theme";
import { useRewardBalance } from "./rewards";

// ---------- Icons (inline SVG; no icon dependency) ----------
const icon = (d: ReactNode) =>
  function Icon(props: { size?: number; className?: string }) {
    return (
      <svg viewBox="0 0 24 24" width={props.size ?? 24} height={props.size ?? 24} fill="none" stroke="currentColor" strokeWidth={2.2} strokeLinecap="round" strokeLinejoin="round" aria-hidden className={props.className}>
        {d}
      </svg>
    );
  };

export const Icons = {
  Home: icon(<path d="M3 11.5 12 4l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z" />),
  Grid: icon(<><rect x="4" y="4" width="7" height="7" rx="1.5" /><rect x="13" y="4" width="7" height="7" rx="1.5" /><rect x="4" y="13" width="7" height="7" rx="1.5" /><rect x="13" y="13" width="7" height="7" rx="1.5" /></>),
  Sparkle: icon(<><path d="M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8z" /><path d="M19 15l.8 2.2L22 18l-2.2.8L19 21l-.8-2.2L16 18l2.2-.8z" /></>),
  Person: icon(<><circle cx="12" cy="8" r="4" /><path d="M4 21c0-4 3.6-7 8-7s8 3 8 7" /></>),
  Back: icon(<path d="M15 5l-7 7 7 7" />),
  Forward: icon(<path d="M5 12h14M13 6l6 6-6 6" />),
  Search: icon(<><circle cx="11" cy="11" r="7" /><path d="M20 20l-3.5-3.5" /></>),
  Bell: icon(<><path d="M6 16V11a6 6 0 1 1 12 0v5l2 2H4z" /><path d="M10 20a2 2 0 0 0 4 0" /></>),
  Book: icon(<><path d="M4 5a2 2 0 0 1 2-2h5v17H6a2 2 0 0 0-2 2z" /><path d="M20 5a2 2 0 0 0-2-2h-5v17h5a2 2 0 0 1 2 2z" /></>),
  Star: icon(<path d="M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z" />),
  Game: icon(<><rect x="2.5" y="7" width="19" height="11" rx="5" /><path d="M7 11v3M5.5 12.5h3" /><circle cx="16" cy="11.5" r="1" /><circle cx="18" cy="13.5" r="1" /></>),
  Settings: icon(<><circle cx="12" cy="12" r="3" /><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z" /></>),
  Heart: icon(<path d="M12 20s-7-4.4-9-9a5 5 0 0 1 9-3 5 5 0 0 1 9 3c-2 4.6-9 9-9 9z" />),
  Clock: icon(<><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /></>),
  Lock: icon(<><rect x="5" y="11" width="14" height="10" rx="2" /><path d="M8 11V8a4 4 0 0 1 8 0v3" /></>),
  Check: icon(<path d="M5 12.5l4.5 4.5L19 7" />),
  Close: icon(<path d="M6 6l12 12M18 6L6 18" />),
  Play: icon(<path d="M7 4.5v15l12-7.5z" fill="currentColor" />),
  Pause: icon(<><rect x="6" y="5" width="4" height="14" rx="1" fill="currentColor" /><rect x="14" y="5" width="4" height="14" rx="1" fill="currentColor" /></>),
  Volume: icon(<><path d="M4 9v6h4l5 4V5L8 9z" /><path d="M16.5 8.5a5 5 0 0 1 0 7M19 6a8.5 8.5 0 0 1 0 12" /></>),
  Refresh: icon(<><path d="M20 11a8 8 0 1 0-2.3 5.7" /><path d="M20 4v7h-7" /></>),
  Trophy: icon(<><path d="M8 4h8v5a4 4 0 0 1-8 0z" /><path d="M16 5h3a3 3 0 0 1-3 4M8 5H5a3 3 0 0 0 3 4" /><path d="M12 13v4M8 21h8M9 17h6v4H9z" /></>),
  Camera: icon(<><path d="M4 8h3l2-3h6l2 3h3v11H4z" /><circle cx="12" cy="13" r="3.5" /></>),
  Plus: icon(<path d="M12 5v14M5 12h14" />),
  Lightbulb: icon(<><path d="M9 18h6M10 21h4" /><path d="M12 3a6 6 0 0 0-3.5 10.9c.6.5 1 1.2 1 2.1h5c0-.9.4-1.6 1-2.1A6 6 0 0 0 12 3z" /></>),
};

// ---------- Layout ----------

/** Standard page wrapper (centered, gutter, max width). */
export function Page({ children, className = "", style }: { children: ReactNode; className?: string; style?: CSSProperties }) {
  return (
    <div className={`k-page ${className}`} style={style}>
      {children}
    </div>
  );
}

/** Screen header with a back button, title and optional subtitle / trailing action. */
export function ScreenHeader({ title, subtitle, onBack, trailing }: { title: ReactNode; subtitle?: ReactNode; onBack?: () => void; trailing?: ReactNode }) {
  const navigate = useNavigate();
  return (
    <header className="k-header k-header--banner">
      <button type="button" className="k-iconbtn" aria-label={Common.back()} onClick={onBack ?? (() => navigate(-1))}>
        <Icons.Back />
      </button>
      <div style={{ flex: 1, minWidth: 0 }}>
        <h1>{title}</h1>
        {subtitle ? <p>{subtitle}</p> : null}
      </div>
      {trailing}
    </header>
  );
}

export function SectionHeader({ title, icon, actionLabel, onAction }: { title: ReactNode; icon?: ReactNode; actionLabel?: string; onAction?: () => void }) {
  return (
    <div className="k-section">
      {icon}
      <h2>{title}</h2>
      {actionLabel && onAction ? (
        <button type="button" className="k-link" onClick={onAction}>
          {actionLabel} →
        </button>
      ) : null}
    </div>
  );
}

export function Card({ children, className = "", style, onClick, label }: { children: ReactNode; className?: string; style?: CSSProperties; onClick?: () => void; label?: string }) {
  if (onClick) {
    return (
      <button type="button" className={`k-card ${className}`} style={{ textAlign: "left", cursor: "pointer", color: "inherit", font: "inherit", ...style }} onClick={onClick} aria-label={label}>
        {children}
      </button>
    );
  }
  return (
    <div className={`k-card ${className}`} style={style}>
      {children}
    </div>
  );
}

export function PrimaryButton({ children, onClick, disabled, variant = "primary", small, block, type = "button", label }: { children: ReactNode; onClick?: () => void; disabled?: boolean; variant?: "primary" | "secondary" | "gold"; small?: boolean; block?: boolean; type?: "button" | "submit"; label?: string }) {
  const cls = ["k-btn", variant !== "primary" ? `k-btn--${variant}` : "", small ? "k-btn--small" : "", block ? "k-btn--block" : ""].join(" ");
  return (
    <button type={type} className={cls} onClick={onClick} disabled={disabled} aria-label={label}>
      {children}
    </button>
  );
}

export function Chip({ children, selected, onClick }: { children: ReactNode; selected?: boolean; onClick?: () => void }) {
  return (
    <button type="button" className={`k-chip ${selected ? "k-chip--selected" : ""}`} aria-pressed={selected} onClick={onClick}>
      {children}
    </button>
  );
}

export function ProgressBar({ value, label }: { value: number; label?: string }) {
  const pct = Math.max(0, Math.min(1, value)) * 100;
  return (
    <div className="k-progress" role="progressbar" aria-valuemin={0} aria-valuemax={100} aria-valuenow={Math.round(pct)} aria-label={label}>
      <span style={{ width: `${pct}%` }} />
    </div>
  );
}

/** Star balance pill (shared rewards). */
export function StarsPill() {
  const balance = useRewardBalance();
  return (
    <span className="k-stars-pill" aria-label={`${Common.stars()}: ${balance?.stars ?? "–"}`}>
      <img src={img("icon_star.png")} alt="" />
      {balance?.stars ?? "–"}
    </span>
  );
}

/** Row of 0..max stars (level results). */
export function StarRow({ stars, max = 3, size = 22 }: { stars: number; max?: number; size?: number }) {
  return (
    <span aria-label={`${stars}/${max} ★`} style={{ display: "inline-flex", gap: 2 }}>
      {Array.from({ length: max }, (_, i) => (
        <img key={i} src={img("icon_star.png")} alt="" width={size} height={size} style={{ opacity: i < stars ? 1 : 0.25, filter: i < stars ? "none" : "grayscale(1)" }} />
      ))}
    </span>
  );
}

export function Skeleton({ height = 80, width = "100%", style }: { height?: number | string; width?: number | string; style?: CSSProperties }) {
  return <div className="k-skeleton" style={{ height, width, ...style }} aria-hidden />;
}

export function EmptyState({ emoji = "✨", text, action }: { emoji?: string; text: ReactNode; action?: ReactNode }) {
  return (
    <div className="k-empty">
      <div style={{ fontSize: 44 }}>{emoji}</div>
      <p style={{ fontSize: 17, fontWeight: 700 }}>{text}</p>
      {action}
    </div>
  );
}

export function ErrorState({ onRetry, text }: { onRetry?: () => void; text?: string }) {
  return <EmptyState emoji="🌧️" text={text ?? Common.couldNotLoad()} action={onRetry ? <PrimaryButton onClick={onRetry}>{Common.retry()}</PrimaryButton> : undefined} />;
}

export function Modal({ open, onClose, children, label }: { open: boolean; onClose: () => void; children: ReactNode; label: string }) {
  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => e.key === "Escape" && onClose();
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [open, onClose]);
  if (!open) return null;
  return (
    <div className="k-modal-scrim" onClick={onClose}>
      <div className="k-card k-modal" role="dialog" aria-modal="true" aria-label={label} onClick={(e) => e.stopPropagation()} style={{ background: "var(--k-card-strong)" }}>
        {children}
      </div>
    </div>
  );
}

// ---------- Toast ----------
type ToastListener = (msg: string | null) => void;
const toastListeners = new Set<ToastListener>();
let toastTimer: ReturnType<typeof setTimeout> | undefined;

/** Show a short message at the bottom (e.g. "Coming soon!"). */
export function showToast(message: string) {
  toastListeners.forEach((l) => l(message));
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toastListeners.forEach((l) => l(null)), 2400);
}

export function ToastHost() {
  const [msg, setMsg] = useState<string | null>(null);
  useEffect(() => {
    toastListeners.add(setMsg);
    return () => {
      toastListeners.delete(setMsg);
    };
  }, []);
  return msg ? (
    <div className="k-toast" role="status" aria-live="polite">
      {msg}
    </div>
  ) : null;
}

/** True when the user asked for reduced motion. */
export function useReducedMotion(): boolean {
  const [reduced, setReduced] = useState(() => typeof window !== "undefined" && window.matchMedia?.("(prefers-reduced-motion: reduce)").matches);
  useEffect(() => {
    const mq = window.matchMedia?.("(prefers-reduced-motion: reduce)");
    if (!mq) return;
    const on = () => setReduced(mq.matches);
    mq.addEventListener("change", on);
    return () => mq.removeEventListener("change", on);
  }, []);
  return reduced;
}
