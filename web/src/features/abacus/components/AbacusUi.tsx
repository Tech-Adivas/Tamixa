/**
 * Shared building blocks of the Abacus Speed Maths screens — web port of mobile `ui/screen/abacus/AbacusUi.kt`
 * (cards, buttons, stats, pills, stars, readout) plus the reward panel of `TamixaRewardViews.kt`.
 * Styling lives in `../abacus.css`; text roles follow the active kid theme.
 */
import type { CSSProperties, ReactNode } from "react";
import { Icons } from "../../../kid/icons";
import { pick } from "../../../kid/i18n";
import type { RewardOutcome } from "../../../kid/rewards";
import { AbacusStrings as S } from "../strings";
import { OpInfo, type AbacusOp } from "../logic/questions";
import { AbacusColors, opColor } from "./theme";
import { Pip, type PipMood } from "./Pip";
import "../abacus.css";


type CssVars = CSSProperties & Record<`--${string}`, string | number>;

// ---------------------------------------------------------------- layout

export function AbacusPage({ children }: { children: ReactNode }) {
  return <div className="ab-page">{children}</div>;
}

export function CircleIconButton({ label, onClick, children }: { label: string; onClick: () => void; children: ReactNode }) {
  return (
    <button type="button" className="ab-circle-btn" aria-label={label} title={label} onClick={onClick}>
      {children}
    </button>
  );
}

export function AbacusTopBar({ title, onBack, actions }: { title: string; onBack: () => void; actions?: ReactNode }) {
  return (
    <header className="ab-topbar">
      <CircleIconButton label={S.back()} onClick={onBack}>
        <Icons.Back />
      </CircleIconButton>
      <h1 className="ab-ink">{title}</h1>
      {actions}
    </header>
  );
}

/** A rounded card with a soft accent shadow (Modern) or the heritage card (Ancient). Clickable when [onClick] is set. */
export function AbacusCard({
  children,
  accent = AbacusColors.sky,
  onClick,
  label,
  className = "",
  disabled,
}: {
  children: ReactNode;
  accent?: string;
  onClick?: () => void;
  label?: string;
  className?: string;
  disabled?: boolean;
}) {
  const style = { "--ab-accent": accent } as CssVars;
  if (onClick) {
    return (
      <button type="button" className={`ab-card ${className}`} style={style} onClick={onClick} aria-label={label} disabled={disabled}>
        {children}
      </button>
    );
  }
  return (
    <div className={`ab-card ${className}`} style={style} role={label ? "group" : undefined} aria-label={label}>
      {children}
    </div>
  );
}

/** The main gradient button. */
export function AbacusButton({
  children,
  onClick,
  colors = [AbacusColors.orange, AbacusColors.orangeDeep],
  disabled,
  className = "ab-block",
  label,
}: {
  children: ReactNode;
  onClick: () => void;
  colors?: readonly [string, string];
  disabled?: boolean;
  className?: string;
  label?: string;
}) {
  return (
    <button type="button" className={`ab-btn ${className}`} style={{ "--ab-c1": colors[0], "--ab-c2": colors[1] } as CssVars} onClick={onClick} disabled={disabled} aria-label={label}>
      {children}
    </button>
  );
}

/** An outlined button for secondary actions. `color: null` uses the muted text colour. */
export function GhostButton({
  children,
  onClick,
  color = AbacusColors.purple,
  disabled,
  className = "",
  label,
}: {
  children: ReactNode;
  onClick: () => void;
  color?: string | null;
  disabled?: boolean;
  className?: string;
  label?: string;
}) {
  return (
    <button
      type="button"
      className={`ab-ghost ${color == null ? "ab-ghost--muted" : ""} ${className}`}
      style={color == null ? undefined : ({ "--ab-accent": color } as CssVars)}
      onClick={onClick}
      disabled={disabled}
      aria-label={label}
    >
      {children}
    </button>
  );
}

export interface Stat {
  value: string;
  label: string;
  accent: string;
}

export function StatBox({ value, label, accent, onClick, className = "" }: Stat & { onClick?: () => void; className?: string }) {
  const inner = (
    <>
      <b className={value.length > 9 ? "ab-stat-long" : undefined}>{value}</b>
      <span>{label}</span>
    </>
  );
  const style = { "--ab-accent": accent } as CssVars;
  return onClick ? (
    <button type="button" className={`ab-stat ${className}`} style={style} onClick={onClick}>
      {inner}
    </button>
  ) : (
    <div className={`ab-stat ${className}`} style={style}>
      {inner}
    </div>
  );
}

/** Two stat boxes per row. */
export function StatGrid({ items }: { items: Stat[] }) {
  return (
    <div className="ab-grid2">
      {items.map((s, i) => (
        <StatBox key={i} {...s} />
      ))}
    </div>
  );
}

/** Stars that pop in one by one when [celebrate] is on. */
export function AbacusStarRow({ stars, size = 22, celebrate = false, max = 3 }: { stars: number; size?: number; celebrate?: boolean; max?: number }) {
  return (
    <span className="ab-stars" role="img" aria-label={S.starsOfMax(stars, max)}>
      {Array.from({ length: max }, (_, i) => {
        const on = i < stars;
        const pop = celebrate && on;
        return (
          <span
            key={i}
            aria-hidden
            className={`ab-star ${on ? "ab-star--on" : ""} ${pop ? "ab-star--pop" : ""}`}
            style={{ fontSize: size, animationDelay: pop ? `${250 + i * 280}ms` : undefined }}
          >
            {on ? "★" : "☆"}
          </span>
        );
      })}
    </span>
  );
}

export function SectionTitle({ children }: { children: ReactNode }) {
  return <h2 className="ab-section-title ab-ink">{children}</h2>;
}

export function BodyText({ children, ink, size = 15, className = "" }: { children: ReactNode; ink?: boolean; size?: number; className?: string }) {
  return (
    <p className={`ab-body ${ink ? "ab-ink" : "ab-soft"} ${className}`} style={size !== 15 ? { fontSize: size } : undefined}>
      {children}
    </p>
  );
}

/** A round coloured badge with an operation symbol. */
export function OpBadge({ op, size = 44 }: { op: AbacusOp; size?: number }) {
  const c = opColor(op);
  return (
    <span className="ab-opbadge" aria-hidden style={{ width: size, height: size, fontSize: size * 0.55, background: `linear-gradient(180deg, color-mix(in srgb, ${c} 85%, transparent), ${c})` }}>
      {OpInfo.symbol(op)}
    </span>
  );
}

export function ThinProgress({ fraction, color, label }: { fraction: number; color: string; label?: string }) {
  const pct = Math.max(0, Math.min(1, fraction)) * 100;
  return (
    <span
      className="ab-thin"
      style={{ background: `color-mix(in srgb, ${color} 15%, transparent)` }}
      role={label ? "progressbar" : undefined}
      aria-label={label}
      aria-valuemin={label ? 0 : undefined}
      aria-valuemax={label ? 100 : undefined}
      aria-valuenow={label ? Math.round(pct) : undefined}
      aria-hidden={label ? undefined : true}
    >
      <span style={{ width: `${pct}%`, background: color }} />
    </span>
  );
}

/** A group of selectable pills (difficulty, motion): a keyboard-usable radio group. */
export function ChoicePills<T extends string>({ options, value, onChange, color, label }: { options: readonly { value: T; label: string }[]; value: T; onChange: (v: T) => void; color: string; label: string }) {
  const onKey = (e: React.KeyboardEvent<HTMLDivElement>) => {
    const i = options.findIndex((o) => o.value === value);
    let next = -1;
    if (e.key === "ArrowRight" || e.key === "ArrowDown") next = (i + 1) % options.length;
    else if (e.key === "ArrowLeft" || e.key === "ArrowUp") next = (i - 1 + options.length) % options.length;
    if (next < 0) return;
    e.preventDefault();
    onChange(options[next].value);
    const buttons = e.currentTarget.querySelectorAll<HTMLButtonElement>("button");
    buttons[next]?.focus();
  };
  return (
    <div className="ab-row ab-row--tight" role="radiogroup" aria-label={label} onKeyDown={onKey}>
      {options.map((o) => {
        const selected = o.value === value;
        return (
          <button
            key={o.value}
            type="button"
            role="radio"
            aria-checked={selected}
            tabIndex={selected ? 0 : -1}
            className="ab-pill"
            style={{ "--ab-accent": color } as CssVars}
            onClick={() => onChange(o.value)}
          >
            {o.label}
          </button>
        );
      })}
    </div>
  );
}

/** A labelled on/off switch row. */
export function ToggleRow({ title, detail, checked, onChange }: { title: string; detail: string; checked: boolean; onChange: (v: boolean) => void }) {
  return (
    <button type="button" role="switch" aria-checked={checked} className="ab-toggle" onClick={() => onChange(!checked)}>
      <span className="ab-grow">
        <span className="ab-ink ab-bold" style={{ display: "block", fontSize: 16 }}>
          {title}
        </span>
        <span className="ab-soft ab-small" style={{ display: "block" }}>
          {detail}
        </span>
      </span>
      <span className={`ab-switch ${checked ? "ab-switch--on" : ""}`} aria-hidden />
    </button>
  );
}

/** "The abacus shows 38", read from the beads. */
export function Readout({ value, target, compact = false, className = "" }: { value: number; target?: number; compact?: boolean; className?: string }) {
  const match = target != null && value === target;
  return (
    <span className={`ab-readout ${compact ? "ab-readout--compact" : ""} ${match ? "ab-readout--match" : ""} ${className}`} aria-live="polite">
      {compact ? `= ${value}` : S.abacusShows(value)}
    </span>
  );
}

/** Pip with a title and a line of text (tutorials, demos). */
export function PipCard({ title, text, mood, animate }: { title: string; text: string; mood: PipMood; animate: boolean }) {
  return (
    <AbacusCard accent={AbacusColors.purple} className="ab-card--hero">
      <div className="ab-row ab-row--top">
        <Pip mood={mood} size={58} animate={animate} />
        <div className="ab-grow">
          <h2 className="ab-ink ab-black" style={{ fontSize: 18, margin: 0 }}>
            {title}
          </h2>
          <p className="ab-ink" style={{ fontSize: 15, lineHeight: 1.4, margin: 0 }} aria-live="polite">
            {text}
          </p>
        </div>
      </div>
    </AbacusCard>
  );
}

// ---------------------------------------------------------------- rewards

/** Reward panel copy (app language) — mobile `RewardStrings`. */
const RewardText = {
  saving: () => pick("Saving your rewards…", { ta: "பரிசுகளைச் சேமிக்கிறது…", kn: "ಬಹುಮಾನಗಳನ್ನು ಉಳಿಸಲಾಗುತ್ತಿದೆ…", ml: "സമ്മാനങ്ങൾ സേവ് ചെയ്യുന്നു…", te: "బహుమతులు సేవ్ అవుతున్నాయి…", hi: "इनाम सहेजे जा रहे हैं…" }),
  pending: () =>
    pick("Your rewards are safe and will be added when you're back online.", {
      ta: "உன் பரிசுகள் பாதுகாப்பாக உள்ளன; இணையம் வந்ததும் சேர்க்கப்படும்.",
      kn: "ನಿನ್ನ ಬಹುಮಾನಗಳು ಸುರಕ್ಷಿತ; ಇಂಟರ್ನೆಟ್ ಬಂದಾಗ ಸೇರಿಸಲಾಗುವುದು.",
      ml: "നിന്റെ സമ്മാനങ്ങൾ സുരക്ഷിതം; ഇന്റർനെറ്റ് വന്നാൽ ചേർക്കും.",
      te: "నీ బహుమతులు భద్రంగా ఉన్నాయి; ఇంటర్నెట్ రాగానే జోడిస్తాం.",
      hi: "तुम्हारे इनाम सुरक्षित हैं; इंटरनेट आते ही जुड़ जाएँगे।",
    }),
  notCounted: () => pick("No rewards for this one.", { ta: "இந்த முறை பரிசு இல்லை.", kn: "ಈ ಬಾರಿ ಬಹುಮಾನವಿಲ್ಲ.", ml: "ഇത്തവണ സമ്മാനമില്ല.", te: "ఈసారి బహుమతి లేదు.", hi: "इस बार कोई इनाम नहीं।" }),
  earned: () => pick("You earned", { ta: "நீ பெற்றது", kn: "ನೀನು ಗಳಿಸಿದ್ದು", ml: "നീ നേടിയത്", te: "నువ్వు సంపాదించినవి", hi: "तुमने कमाया" }),
  alreadyEarned: () =>
    pick("You already have this level's stars. Play even better to earn more!", {
      ta: "இந்த நிலைக்கான நட்சத்திரங்கள் ஏற்கனவே உன்னிடம் உள்ளன. இன்னும் சிறப்பாகச் செய்து புதியவை பெறு!",
      kn: "ಈ ಹಂತದ ನಕ್ಷತ್ರಗಳು ಈಗಾಗಲೇ ನಿನ್ನ ಬಳಿ ಇವೆ. ಇನ್ನೂ ಚೆನ್ನಾಗಿ ಆಡಿ ಹೊಸವು ಗಳಿಸು!",
      ml: "ഈ ലെവലിന്റെ നക്ഷത്രങ്ങൾ നിന്റെ കയ്യിലുണ്ട്. കൂടുതൽ നന്നായി കളിച്ച് പുതിയവ നേടൂ!",
      te: "ఈ స్థాయి నక్షత్రాలు ఇప్పటికే నీ దగ్గర ఉన్నాయి. ఇంకా బాగా ఆడి కొత్తవి సంపాదించు!",
      hi: "इस स्तर के सितारे तुम्हारे पास पहले से हैं। और अच्छा खेलकर नए पाओ!",
    }),
};

/**
 * What a finished level earned. [outcome] null = still being confirmed. Pending = saved on the device and sent when
 * online (nothing is shown as earned until the server confirms it).
 */
export function RewardEarnedPanel({ outcome }: { outcome: RewardOutcome | null }) {
  let body: ReactNode;
  if (outcome == null) {
    body = (
      <span>
        <span className="ab-spinner" aria-hidden />
        {RewardText.saving()}
      </span>
    );
  } else if (outcome.kind === "pending") {
    body = <span>{RewardText.pending()}</span>;
  } else if (outcome.kind === "rejected") {
    body = <span style={{ color: "var(--k-text-soft)", fontSize: 13 }}>{RewardText.notCounted()}</span>;
  } else {
    const r = outcome.result;
    body =
      r.starsEarned > 0 || r.coinsEarned > 0 ? (
        <>
          <span style={{ color: "var(--k-text-soft)", fontSize: 13, fontWeight: 700 }}>{RewardText.earned()}</span>
          <span className="ab-row" style={{ gap: 14 }}>
            {r.starsEarned > 0 ? <span className="ab-reward-big">+{r.starsEarned} ⭐</span> : null}
            {r.coinsEarned > 0 ? <span className="ab-reward-big">+{r.coinsEarned} 🪙</span> : null}
          </span>
        </>
      ) : (
        <span>{RewardText.alreadyEarned()}</span>
      );
  }
  return (
    <div className="ab-reward" role="status" aria-live="polite">
      {body}
    </div>
  );
}
