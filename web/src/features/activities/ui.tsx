/**
 * Shared building blocks of the Activities screens (mobile `ActivitiesUi.kt` + the dialogs of
 * `ActivityResultScreens.kt` / `MyCreationsScreens.kt`). Styling is in activities.css on top of the kid theme.
 */
import { useEffect, useRef, useState, type CSSProperties, type ReactNode } from "react";
import { useNavigate } from "react-router-dom";
import { Common } from "../../kid/i18n";
import { Icons, Modal, Page } from "../../kid/ui";
import "./activities.css";
import { ActivityMediaRegistry } from "./catalog";
import { creationDateLabel, newGateQuestion, smooth } from "./helpers";
import { AdultHelp, argbToCss, resolveL, type CraftActivity, type Creation } from "./model";
import { usePhotoUrl } from "./photoStorage";
import { ActivitiesStrings as S } from "./strings";

export const tintGradient = (tint: readonly [number, number]) => `linear-gradient(180deg, ${argbToCss(tint[0])}, ${argbToCss(tint[1])})`;

/** Screen frame shared by every Activities screen: themed header + content. */
export function ActivitiesScreen({ title, subtitle, onBack, closeIcon, actions, narrow = true, children }: { title: string; subtitle?: string; onBack?: () => void; closeIcon?: boolean; actions?: ReactNode; narrow?: boolean; children: ReactNode }) {
  const navigate = useNavigate();
  return (
    <Page className="ka-screen">
      <div className={narrow ? "ka-narrow" : undefined}>
        <header className="k-header k-header--banner">
          <button type="button" className="k-iconbtn" aria-label={closeIcon ? Common.close() : Common.back()} onClick={onBack ?? (() => navigate(-1))}>
            {closeIcon ? <Icons.Close /> : <Icons.Back />}
          </button>
          <div style={{ flex: 1, minWidth: 0 }}>
            {title ? <h1 className="ka-header-title">{title}</h1> : null}
            {subtitle ? <p>{subtitle}</p> : null}
          </div>
          {actions}
        </header>
        {children}
      </div>
    </Page>
  );
}

/** Card that gives a small, soft scale response while pressed. */
export function PressableCard({ onClick, description, className = "", style, expanded, children }: { onClick: () => void; description?: string; className?: string; style?: CSSProperties; expanded?: boolean; children: ReactNode }) {
  return (
    <button type="button" className={`k-card ka-press ${className}`} style={style} onClick={onClick} aria-label={description} aria-expanded={expanded}>
      {children}
    </button>
  );
}

/** Activity art: bundled image when there is one, otherwise the activity emoji on its soft tint. */
export function ActivityArt({ activity, hero, emojiSize = 48, className = "", style }: { activity: CraftActivity; hero?: boolean; emojiSize?: number; className?: string; style?: CSSProperties }) {
  const image = ActivityMediaRegistry.image(hero ? activity.heroImage : activity.thumbnail);
  return (
    <div className={`ka-art ${className}`} style={{ background: tintGradient(activity.tint), fontSize: emojiSize, ...style }} aria-hidden>
      {image ? <img src={image} alt="" /> : activity.icon}
    </div>
  );
}

/** Small rounded label with an emoji: "⏱ 15 min", "🎂 Age 6+". */
export function MetaPill({ emoji, text }: { emoji: string; text: string }) {
  return (
    <span className="ka-meta">
      <span aria-hidden>{emoji}</span>
      {text}
    </span>
  );
}

export function SectionTitle({ title, emoji, actionLabel, onAction }: { title: string; emoji: string; actionLabel?: string | null; onAction?: () => void }) {
  return (
    <div className="ka-section">
      <span className="ka-section-emoji" aria-hidden>
        {emoji}
      </span>
      <h2>{title}</h2>
      {actionLabel && onAction ? (
        <button type="button" className="k-link" onClick={onAction} style={{ minHeight: 44 }}>
          {actionLabel} →
        </button>
      ) : null}
    </div>
  );
}

/** "Easy to Make" card: art, title, time / age / difficulty, adult-help badge. */
export function ActivityCard({ activity, onClick }: { activity: CraftActivity; onClick: () => void }) {
  const title = resolveL(activity.title);
  return (
    <PressableCard onClick={onClick} description={title}>
      <div className="ka-card-art">
        <ActivityArt activity={activity} emojiSize={52} style={{ height: "100%" }} />
        {activity.safety.adultHelp !== AdultHelp.None ? (
          <span className="ka-help-badge" role="img" aria-label={S.adultHelpShort()} title={S.adultHelpShort()}>
            🧑‍🤝‍🧑
          </span>
        ) : null}
      </div>
      <div className="ka-card-body">
        <div className="ka-card-title">{title}</div>
        <div className="ka-pills">
          <MetaPill emoji="⏱" text={S.minutes(activity.durationMin)} />
          <MetaPill emoji="🎂" text={S.agePlus(activity.ageBand.min)} />
        </div>
        <div className="ka-pills">
          <MetaPill emoji="⭐" text={S.difficulty(activity.difficulty)} />
        </div>
      </div>
    </PressableCard>
  );
}

/** Full-width primary CTA with a large tap target. */
export function BigButton({ text, onClick, disabled, className = "" }: { text: string; onClick: () => void; disabled?: boolean; className?: string }) {
  return (
    <button type="button" className={`k-btn ka-big ${className}`} onClick={onClick} disabled={disabled}>
      {text}
    </button>
  );
}

export function SoftButton({ text, onClick, style }: { text: string; onClick: () => void; style?: CSSProperties }) {
  return (
    <button type="button" className="k-btn k-btn--secondary ka-soft-btn" onClick={onClick} style={style}>
      {text}
    </button>
  );
}

/** Plain card container used for text blocks. */
export function InfoCard({ children, style }: { children: ReactNode; style?: CSSProperties }) {
  return (
    <div className="k-card ka-info" style={style}>
      {children}
    </div>
  );
}

export function Headline({ text }: { text: string }) {
  return (
    <h2 className="ka-headline" aria-live="polite">
      {text}
    </h2>
  );
}

export function Body({ text }: { text: string }) {
  return <p className="ka-body">{text}</p>;
}

export function PulsingEmoji({ emoji }: { emoji: string }) {
  return (
    <div className="ka-pulse" aria-hidden>
      {emoji}
    </div>
  );
}

/** Big round badge medallion. */
export function BadgeMedal({ icon, size = 96, label }: { icon: string; size?: number; label?: string }) {
  return (
    <div className="ka-medal" style={{ width: size, height: size, fontSize: size * 0.45 }} role={label ? "img" : undefined} aria-label={label} aria-hidden={label ? undefined : true}>
      {icon}
    </div>
  );
}

/** Emoji tile used on large picture cards (materials, categories). */
export function EmojiTile({ emoji, background, size }: { emoji: string; background: string; size: number }) {
  return (
    <div className="ka-emoji-tile" style={{ width: size, height: size, fontSize: size * 0.5, background }} aria-hidden>
      {emoji}
    </div>
  );
}

/** A creation's photo (once read from the device photo store). */
export function CreationPhoto({ photoRef, alt, className = "ka-photo", style }: { photoRef: string | null; alt: string; className?: string; style?: CSSProperties }) {
  const url = usePhotoUrl(photoRef);
  return url ? <img className={className} src={url} alt={alt} style={style} /> : null;
}

/** Gallery card: the photo when there is one, otherwise the activity art; title + date. */
export function CreationTile({ creation, activity, onClick, fresh }: { creation: Creation; activity: CraftActivity; onClick: () => void; fresh?: boolean }) {
  const title = resolveL(activity.title);
  return (
    <PressableCard onClick={onClick} description={`${title}, ${creationDateLabel(creation.completedAt)}`} className={fresh ? "ka-fresh" : ""}>
      <div className="ka-tile-media">
        <ActivityArt activity={activity} emojiSize={44} />
        <CreationPhoto photoRef={creation.photoUri} alt={S.photoOf(title)} />
      </div>
      <div className="ka-tile-body">
        <div className="ka-tile-title ka-ellipsis">{title}</div>
        <div className="ka-tile-date">{creationDateLabel(creation.completedAt)}</div>
      </div>
    </PressableCard>
  );
}

// ---------- Celebration ----------

const CONFETTI_COLORS = ["#ff6b6b", "#ffd43b", "#6cc56b", "#4dabf7", "#9775fa", "#f783ac"];
const CONFETTI_MS = 1600;

/** One-shot confetti burst (~1.6 s). Nothing with reduced motion. */
export function ConfettiBurst({ reducedMotion }: { reducedMotion: boolean }) {
  const ref = useRef<HTMLCanvasElement>(null);
  const [done, setDone] = useState(false);
  useEffect(() => {
    const canvas = ref.current;
    const ctx = canvas?.getContext("2d");
    if (!canvas || !ctx || reducedMotion) return;
    const w = (canvas.width = window.innerWidth);
    const h = (canvas.height = window.innerHeight);
    const particles = Array.from({ length: 70 }, (_, i) => ({
      x: 0.5 + (Math.random() - 0.5) * 0.2,
      vx: (Math.random() - 0.5) * 1.4,
      vy: -0.9 - Math.random() * 0.8,
      color: CONFETTI_COLORS[i % CONFETTI_COLORS.length],
      size: 6 + Math.random() * 6,
      spin: Math.random() * 720,
    }));
    const start = performance.now();
    let frame = 0;
    const tick = (now: number) => {
      const k = (now - start) / CONFETTI_MS;
      ctx.clearRect(0, 0, w, h);
      if (k >= 1) {
        setDone(true);
        return;
      }
      ctx.globalAlpha = 1 - smooth((k - 0.7) / 0.3);
      for (const p of particles) {
        const x = (p.x + p.vx * k) * w;
        const y = h * 0.45 + (p.vy * k + 1.6 * k * k) * h * 0.5;
        ctx.save();
        ctx.translate(x, y);
        ctx.rotate((p.spin * k * Math.PI) / 180);
        ctx.fillStyle = p.color;
        ctx.fillRect(0, 0, p.size, p.size * 0.6);
        ctx.restore();
      }
      frame = requestAnimationFrame(tick);
    };
    frame = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(frame);
  }, [reducedMotion]);
  if (reducedMotion || done) return null;
  return <canvas ref={ref} className="ka-confetti" aria-hidden />;
}

// ---------- Dialogs ----------

/**
 * Grown-up check before a photo leaves the device / before the grown-up settings. Uses a multiplication question
 * (a common kids-app parent gate).
 * TODO(consent): replace with the account-level parent PIN / verified consent once that exists (same as mobile).
 */
export function ParentGateDialog({ message, onApproved, onDeclined }: { message: string; onApproved: () => void; onDeclined: () => void }) {
  const [question, setQuestion] = useState(() => newGateQuestion());
  return (
    <Modal open onClose={onDeclined} label={S.askGrownUp()}>
      <div className="ka-stack ka-center">
        <div style={{ fontSize: 40, lineHeight: 1 }} aria-hidden>
          🧑‍🤝‍🧑
        </div>
        <h2 className="ka-title-xl ka-text" style={{ fontSize: 22 }}>
          {S.askGrownUp()}
        </h2>
        <p className="ka-soft" style={{ margin: 0, fontSize: 14 }}>
          {message}
        </p>
        <p className="ka-text" style={{ margin: 0, fontSize: 17, fontWeight: 700 }} aria-live="polite">
          {S.parentGateQuestion(question.a, question.b)}
        </p>
        <div className="ka-gate-choices">
          {question.choices.map((choice) => (
            <SoftButton key={choice} text={String(choice)} onClick={() => (choice === question.a * question.b ? onApproved() : setQuestion(newGateQuestion()))} />
          ))}
        </div>
        <SoftButton text={S.notNow()} onClick={onDeclined} />
      </div>
    </Modal>
  );
}

export function BadgeDialog({ activity, onDismiss }: { activity: CraftActivity; onDismiss: () => void }) {
  const title = resolveL(activity.badge.title);
  return (
    <Modal open onClose={onDismiss} label={title}>
      <div className="ka-stack ka-center">
        <BadgeMedal icon={activity.badge.icon} size={120} />
        <h2 className="ka-title-xl ka-text">{title}</h2>
        <BigButton text={S.ok()} onClick={onDismiss} />
      </div>
    </Modal>
  );
}

export function ConfirmDialog({ title, message, confirm, onConfirm, onDismiss }: { title: string; message: string; confirm: string; onConfirm: () => void; onDismiss: () => void }) {
  return (
    <Modal open onClose={onDismiss} label={title}>
      <div className="ka-stack">
        <h2 className="ka-title-xl ka-text" style={{ fontSize: 22 }}>
          {title}
        </h2>
        <p className="ka-soft" style={{ margin: 0, fontSize: 16 }}>
          {message}
        </p>
        <div className="ka-btnrow">
          <SoftButton text={S.cancel()} onClick={onDismiss} />
          <BigButton text={confirm} onClick={onConfirm} />
        </div>
      </div>
    </Modal>
  );
}
