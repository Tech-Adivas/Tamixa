/**
 * Small pure helpers shared by the Activities screens (mobile `ActivitiesUi.kt` / `ActivityResultScreens.kt`):
 * creation date labels, the grown-up gate question, the tutorial scene timing and the read-aloud text.
 */
import { getLanguage } from "../../kid/i18n";
import { argbToCss, resolveL, type LText, type P } from "./model";
import { ActivitiesStrings } from "./strings";

const MONTHS = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];

/** Whole local days between two instants (calendar days, not 24h blocks). */
function localDayNumber(ms: number): number {
  const d = new Date(ms);
  return Math.round(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()) / 86_400_000);
}

/** "Today", "Yesterday" or "Nov 9". */
export function creationDateLabel(completedAt: number, nowMs: number = Date.now()): string {
  const diff = localDayNumber(nowMs) - localDayNumber(completedAt);
  if (diff === 0) return ActivitiesStrings.today();
  if (diff === 1) return ActivitiesStrings.yesterday();
  const day = new Date(completedAt);
  return `${MONTHS[day.getMonth()]} ${day.getDate()}`;
}

// ---------- Grown-up gate ----------

export interface GateQuestion {
  a: number;
  b: number;
  choices: number[];
}

const GATE_OFFSETS = [-12, -7, -3, 3, 7, 12];

/** A multiplication question (6–9 × 6–9) with the answer and two different near misses, shuffled. */
export function newGateQuestion(random: () => number = Math.random): GateQuestion {
  const int = (n: number) => Math.min(n - 1, Math.floor(random() * n));
  const a = 6 + int(4);
  const b = 6 + int(4);
  const answer = a * b;
  const offsets = [...GATE_OFFSETS];
  const wrong: number[] = [];
  while (wrong.length < 2) wrong.push(answer + offsets.splice(int(offsets.length), 1)[0]);
  const choices = [...wrong, answer];
  for (let i = choices.length - 1; i > 0; i--) {
    const j = int(i + 1);
    [choices[i], choices[j]] = [choices[j], choices[i]];
  }
  return { a, b, choices };
}

// ---------- Tutorial scene timing ----------

export function smooth(x: number): number {
  const t = Math.min(Math.max(x, 0), 1);
  return t * t * (3 - 2 * t);
}

export const lerpP = (a: P, b: P, t: number): P => ({ x: a.x + (b.x - a.x) * t, y: a.y + (b.y - a.y) * t });

/** Where in one loop the motion happens: still → move (20–75%) → hold the result. */
export const motionOf = (t: number) => smooth((t - 0.2) / 0.55);

/** Pause on the finished picture before the loop starts again. */
export const SCENE_HOLD_MS = 700;

/** Loop position (0..1) after [elapsedMs] of un-paused time: runs to 1 over [durationMs], then holds. */
export function sceneProgress(elapsedMs: number, durationMs: number): number {
  const cycle = durationMs + SCENE_HOLD_MS;
  const inCycle = ((elapsedMs % cycle) + cycle) % cycle;
  return Math.min(1, inCycle / Math.max(durationMs, 1));
}

// ---------- Noticing read-aloud ----------

/** What "Read it to me" says: heading, the noticed lines, the bonus idea and the maker tip. */
export function readAloudText(heading: string, lines: string[], bonus: LText | null, tip: LText | null): string {
  const lower = heading.toLowerCase();
  const parts = [lower.charAt(0).toUpperCase() + lower.slice(1), ...lines];
  if (bonus) parts.push(`${ActivitiesStrings.bonusIdea().replace(/^✨ /, "")} ${resolveL(bonus)}`);
  if (tip) parts.push(`${ActivitiesStrings.makerTip().replace(/^🛠 /, "")}. ${resolveL(tip)}`);
  return parts.join(". ");
}

/** Wraps already-localized text so the narrator speaks it with the current language's voice. */
export function spokenText(text: string): LText {
  const lang = getLanguage();
  return lang === "en" ? { en: text } : { en: text, [lang]: text };
}

/** Vertical gradient between an activity's two ARGB tint colours. */
/** A tint as one solid colour (the site uses no gradients): the tint's first colour. */
export const tintGradient = (tint: readonly [number, number]) => argbToCss(tint[0]);
