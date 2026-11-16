/**
 * Rhymes Catcher shared pieces — web ports of mobile `RewardEarnedPanel`, `Confetti`, `MessagePanel` / `InfoPanel`
 * and the round icon buttons used in the session footer.
 */
import { useMemo, type ReactNode } from "react";
import type { RewardOutcome } from "../../kid/rewards";
import { useReducedMotion } from "../../kid/useReducedMotion";
import { Play3DButton } from "./art";
import { RewardStrings } from "./strings";
import { CatcherHeroStyle, styleVars, type HubStyle } from "./styles";

/** What a finished rhyme earned. `outcome` undefined = still being confirmed by the server. */
export function RewardPanel({ outcome }: { outcome: RewardOutcome | undefined }) {
  let body: ReactNode;
  if (outcome === undefined) {
    body = (
      <span className="rh-status" style={{ color: "var(--k-text)" }}>
        <span className="rh-spinner" aria-hidden />
        {RewardStrings.saving()}
      </span>
    );
  } else if (outcome.kind === "pending") {
    body = <span>{RewardStrings.pending()}</span>;
  } else if (outcome.kind === "rejected") {
    body = <span className="rh-small">{RewardStrings.notCounted()}</span>;
  } else {
    const r = outcome.result;
    body =
      r.starsEarned > 0 || r.coinsEarned > 0 ? (
        <>
          <span className="rh-small" style={{ fontWeight: 800 }}>
            {RewardStrings.earned()}
          </span>
          <span className="rh-reward__gain">
            {r.starsEarned > 0 ? <span>+{r.starsEarned} ⭐</span> : null}
            {r.coinsEarned > 0 ? <span>+{r.coinsEarned} 🪙</span> : null}
          </span>
        </>
      ) : (
        <span>{RewardStrings.alreadyEarned()}</span>
      );
  }
  return (
    <div className="rh-reward" role="status" aria-live="polite">
      {body}
    </div>
  );
}

const CONFETTI_COLORS = ["#F0ABFC", "#FFC857", "#7DF9FF", "#86EFAC", "#FF8A5B", "#93C5FD"];

/** One celebratory burst of falling confetti (skipped with reduced motion). */
export function Confetti() {
  const reduced = useReducedMotion();
  const pieces = useMemo(
    () =>
      Array.from({ length: 36 }, (_, i) => ({
        left: Math.random() * 100,
        delay: Math.random() * 0.8,
        duration: 2.2 + Math.random() * 1.4,
        color: CONFETTI_COLORS[i % CONFETTI_COLORS.length],
      })),
    [],
  );
  if (reduced) return null;
  return (
    <div className="rh-confetti" aria-hidden>
      {pieces.map((p, i) => (
        <span key={i} style={{ left: `${p.left}%`, background: p.color, animationDelay: `${p.delay}s`, animationDuration: `${p.duration}s` }} />
      ))}
    </div>
  );
}

/** Centered panel with a message and an optional 3D action (mobile `MessagePanel` / `InfoPanel`). */
export function MessagePanel({ text, emoji, action, onAction, style = CatcherHeroStyle }: { text: string; emoji?: string; action?: string | null; onAction?: () => void; style?: HubStyle }) {
  return (
    <div className="rh-panel rh-message" style={styleVars(style)} role="status">
      {emoji ? (
        <div style={{ fontSize: 36 }} aria-hidden>
          {emoji}
        </div>
      ) : null}
      <p style={{ margin: 0, fontSize: 16, fontWeight: 600 }}>{text}</p>
      {action && onAction ? (
        <Play3DButton style={style} onClick={onAction} icon={false}>
          {action}
        </Play3DButton>
      ) : null}
    </div>
  );
}
