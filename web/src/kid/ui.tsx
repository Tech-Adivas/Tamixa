/**
 * Shared kid-experience UI primitives (web counterparts of mobile ThemedUi / TamixaButton / TamixaCard ...).
 * Styling lives in kid.css; every component follows the active theme through CSS variables.
 */
import { useEffect, useState, type ReactNode, type CSSProperties } from "react";
import { useNavigate } from "react-router-dom";
import { Common } from "./i18n";
import { Icons } from "./icons";
import { img } from "./theme";
import { useRewardBalance } from "./rewards";
import { subscribeToast } from "./toast";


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
      <button type="button" className={`k-card ${className}`} style={{ textAlign: "left", cursor: "var(--cursor-point)", color: "inherit", font: "inherit", ...style }} onClick={onClick} aria-label={label}>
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
export function ToastHost() {
  const [msg, setMsg] = useState<string | null>(null);
  useEffect(() => {
    return subscribeToast(setMsg);
  }, []);
  return msg ? (
    <div className="k-toast" role="status" aria-live="polite">
      {msg}
    </div>
  ) : null;
}
