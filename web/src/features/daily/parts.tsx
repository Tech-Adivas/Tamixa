/**
 * Shared Daily Discovery pieces: themed panels, emoji badge, glossy 3D button styles, titled sections, the reward
 * panel and the confetti burst (web ports of HubPanel / LightPanel, EmojiBadge, Play3DButton, Section,
 * RewardEarnedPanel and Confetti).
 */
import { useMemo, type CSSProperties, type ReactNode } from "react";
import { Icons } from "../../kid/icons";
import { useReducedMotion } from "../../kid/useReducedMotion";
import type { RewardOutcome } from "../../kid/rewards";
import { RewardText } from "./strings";
import { useGlowInk, type ButtonStyle, type CssVars } from "./styles";

export function Panel({ glow, hero, className = "", children, style }: { glow: string; hero?: boolean; className?: string; children: ReactNode; style?: CSSProperties }) {
  return (
    <div className={`d-panel ${hero ? "d-panel--hero" : ""} ${className}`} style={{ "--glow": glow, ...style } as CssVars}>
      {children}
    </div>
  );
}

export function EmojiBadge({ emoji, glow, size = 52 }: { emoji: string; glow: string; size?: number }) {
  return (
    <span className="d-badge" aria-hidden style={{ "--glow": glow, width: size, height: size, fontSize: size * 0.48 } as CssVars}>
      {emoji}
    </span>
  );
}

export function Play3DButton({ label, style, onClick, icon = true, disabled, ariaLabel }: { label: ReactNode; style: ButtonStyle; onClick: () => void; icon?: boolean; disabled?: boolean; ariaLabel?: string }) {
  const vars = { "--b1": style.face[0], "--b2": style.face[1], "--b3": style.face[2], "--depth": style.depth } as CssVars;
  return (
    <button type="button" className="d-play" style={vars} onClick={onClick} disabled={disabled} aria-label={ariaLabel}>
      {icon ? <Icons.Play /> : null}
      <span>{label}</span>
    </button>
  );
}

/** A titled panel with one text; hidden when the text is missing. */
export function Section({ title, text, glow, emphasize }: { title: string; text: string | null | undefined; glow: string; emphasize?: boolean }) {
  const ink = useGlowInk();
  if (!text || text.trim() === "") return null;
  return (
    <Panel glow={glow} style={{ borderRadius: 22 }}>
      <div className="d-pad d-stack" style={{ gap: 6 }}>
        <h2 className="d-section-title" style={{ color: ink(glow), fontFamily: "inherit" }}>
          {title}
        </h2>
        <p className={`d-section-body ${emphasize ? "d-section-body--em" : ""}`}>{text}</p>
      </div>
    </Panel>
  );
}

export function Note({ text }: { text: string }) {
  return <p className="d-note">{text}</p>;
}

/** What a solved item earned. `outcome` undefined = still being confirmed with the server. */
export function RewardPanel({ outcome }: { outcome: RewardOutcome | undefined }) {
  let body: ReactNode;
  if (!outcome) {
    body = (
      <span className="d-row" style={{ gap: 8 }}>
        <span className="d-spinner" aria-hidden />
        <span style={{ fontSize: 14 }}>{RewardText.saving()}</span>
      </span>
    );
  } else if (outcome.kind === "pending") {
    body = <span style={{ fontSize: 14 }}>{RewardText.pending()}</span>;
  } else if (outcome.kind === "rejected") {
    body = <span className="d-soft" style={{ fontSize: 13 }}>{RewardText.notCounted()}</span>;
  } else {
    const r = outcome.result;
    body = (
      <>
        {r.starsEarned > 0 || r.coinsEarned > 0 ? (
          <>
            <span className="d-soft d-small">{RewardText.earned()}</span>
            <span className="d-row" style={{ gap: 14 }}>
              {r.starsEarned > 0 ? <span className="d-reward-big">+{r.starsEarned} ⭐</span> : null}
              {r.coinsEarned > 0 ? <span className="d-reward-big">+{r.coinsEarned} 🪙</span> : null}
            </span>
          </>
        ) : (
          <span style={{ fontSize: 14 }}>{RewardText.alreadyEarned()}</span>
        )}
        {r.balance ? (
          <span className="d-balance">
            ⭐ {r.balance.stars}&nbsp;&nbsp; 🪙 {r.balance.coins}
          </span>
        ) : null}
      </>
    );
  }
  return (
    <div className="d-reward" role="status" aria-live="polite">
      {body}
    </div>
  );
}

const CONFETTI = ["🎉", "⭐", "✨", "🌟", "🎊", "💫"];

/** Short celebration burst; nothing when the user prefers reduced motion. */
export function Confetti() {
  const reduced = useReducedMotion();
  const pieces = useMemo(
    () =>
      Array.from({ length: 24 }, (_, i) => ({
        left: `${(i * 37) % 100}%`,
        delay: `${(i % 8) * 0.12}s`,
        emoji: CONFETTI[i % CONFETTI.length],
      })),
    [],
  );
  if (reduced) return null;
  return (
    <div className="d-confetti" aria-hidden>
      {pieces.map((p, i) => (
        <span key={i} style={{ left: p.left, animationDelay: p.delay }}>
          {p.emoji}
        </span>
      ))}
    </div>
  );
}
