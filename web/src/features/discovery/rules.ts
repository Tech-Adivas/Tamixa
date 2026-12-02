/**
 * Pure "Do You Know?" rules — port of mobile `DiscoveryRules.kt` (DailySelector, SeasonalCalendar, ReviewScheduler,
 * DiscoveryFlow) plus the ExploreLink keys from `DiscoveryServices.kt`.
 */
import {
  isAssignable,
  isDone,
  recentDailyIds,
  type AgeGroup,
  type Discovery,
  type DiscoveryCategory,
  type DiscoveryHistory,
  type AnimationTemplate,
  type InteractionType,
  type LocalDate,
  type ProfileDiscoveryState,
} from "./model";

// ---------- Dates ----------

const pad = (n: number) => String(n).padStart(2, "0");

export function makeDate(year: number, month: number, day: number): LocalDate {
  return `${year}-${pad(month)}-${pad(day)}`;
}

function parts(date: LocalDate): [number, number, number] {
  const [y, m, d] = date.slice(0, 10).split("-").map(Number);
  return [y, m, d];
}

/** Calendar arithmetic (timezone independent). */
export function plusDays(date: LocalDate, days: number): LocalDate {
  const [y, m, d] = parts(date);
  const t = new Date(Date.UTC(y, m - 1, d + days));
  return makeDate(t.getUTCFullYear(), t.getUTCMonth() + 1, t.getUTCDate());
}

export function isValidDate(value: string): boolean {
  if (!/^\d{4}-\d{2}-\d{2}/.test(value)) return false;
  const [y, m, d] = parts(value);
  const t = new Date(Date.UTC(y, m - 1, d));
  return t.getUTCFullYear() === y && t.getUTCMonth() === m - 1 && t.getUTCDate() === d;
}

/** Time zone used to turn instants into local days (the device zone in the app, UTC in tests). */
export interface Zone {
  dateOf(epochMs: number): LocalDate;
  startOfDay(date: LocalDate): number;
}

export const LOCAL_ZONE: Zone = {
  dateOf(ms) {
    const t = new Date(ms);
    return makeDate(t.getFullYear(), t.getMonth() + 1, t.getDate());
  },
  startOfDay(date) {
    const [y, m, d] = parts(date);
    return new Date(y, m - 1, d).getTime();
  },
};

export const UTC_ZONE: Zone = {
  dateOf(ms) {
    const t = new Date(ms);
    return makeDate(t.getUTCFullYear(), t.getUTCMonth() + 1, t.getUTCDate());
  },
  startOfDay(date) {
    const [y, m, d] = parts(date);
    return Date.UTC(y, m - 1, d);
  },
};

/** Whole years between a date of birth and today; null when unparseable or outside 0..18 (mobile `ageFrom`). */
export function ageFrom(dateOfBirth: string, today: LocalDate): number | null {
  if (!isValidDate(dateOfBirth)) return null;
  const [by, bm, bd] = parts(dateOfBirth);
  const [ty, tm, td] = parts(today);
  let years = ty - by;
  if (tm < bm || (tm === bm && td < bd)) years--;
  return years >= 0 && years <= 18 ? years : null;
}

// ---------- Seasonal calendar ----------

/** Fixed calendar for seasonal tags. A tag is "active" from 3 days before its date until 1 day after. */
const FIXED: Record<string, [number, number]> = {
  childrens_day: [11, 14],
  world_tiger_day: [7, 29],
  republic_day: [1, 26],
  independence_day: [8, 15],
  national_science_day: [2, 28],
  world_environment_day: [6, 5],
  space_week: [10, 4],
};

/** Festivals that move each year (add new years here as the editorial calendar is set). */
const MOVABLE: Record<string, LocalDate[]> = {
  diwali: ["2025-10-20", "2026-11-08", "2027-10-29"],
};

export function activeSeasonalTags(today: LocalDate): Set<string> {
  const near = (date: LocalDate) => today >= plusDays(date, -3) && today <= plusDays(date, 1);
  const [year, month, day] = parts(today);
  const tags = new Set<string>();
  for (const [tag, [m, d]] of Object.entries(FIXED)) if (near(makeDate(year, m, d))) tags.add(tag);
  for (const [tag, dates] of Object.entries(MOVABLE)) if (dates.some(near)) tags.add(tag);
  // World Space Week runs 4–10 October.
  if (month === 10 && day >= 4 && day <= 10) tags.add("space_week");
  return tags;
}

// ---------- Daily selector ----------

/**
 * Picks today's new discovery. Rule-based and deterministic: the inputs are content metadata, what this profile has
 * already been shown, and the calendar — never clicks, dwell time or "favourite" categories.
 *
 * A candidate must be assignable and never shown to this profile before. Among those, in queue order, the first one
 * meeting the strongest tier wins:
 *   1. seasonal for today AND category not in the last 3 Daily Discoveries
 *   2. category not in the last 3
 *   3. category different from yesterday
 *   4. anything left
 */
export function selectDaily(
  candidatesInQueueOrder: Discovery[],
  profile: ProfileDiscoveryState,
  today: LocalDate,
  categoryOf: (id: string) => DiscoveryCategory | null | undefined,
  seasonalToday: Set<string> = activeSeasonalTags(today),
): Discovery | null {
  const shown = new Set(Object.values(profile.history).filter((h) => h.firstAssignedDate != null).map((h) => h.discoveryId));
  const pool = candidatesInQueueOrder.filter((d) => isAssignable(d, today) && !shown.has(d.id));
  if (pool.length === 0) return null;
  const recent = recentDailyIds(profile)
    .slice(0, 3)
    .map(categoryOf)
    .filter((c): c is DiscoveryCategory => c != null);
  const yesterday = recent[0];
  const tiers: ((d: Discovery) => boolean)[] = [
    (d) => (d.seasonalTags ?? []).some((t) => seasonalToday.has(t)) && !recent.includes(d.category),
    (d) => !recent.includes(d.category),
    (d) => d.category !== yesterday,
    () => true,
  ];
  for (const tier of tiers) {
    const hit = pool.find(tier);
    if (hit) return hit;
  }
  return null;
}

// ---------- Remember? reviews ----------

export type ReviewKind = "day2" | "day7";

export interface DueReview {
  discoveryId: string;
  kind: ReviewKind;
}

/**
 * Spaced "Remember?" reviews: 2 and 7 days after the first view (from the start of that local day). Overdue reviews
 * show on the next visit; at most one Remember? card a day, so they never pile up.
 */
export const ReviewScheduler = {
  schedule(history: DiscoveryHistory, viewedAt: number, viewedDate: LocalDate, zone: Zone): DiscoveryHistory {
    if (history.firstViewedAt != null) return { ...history, lastViewedAt: viewedAt, savedToDiscoveries: true };
    return {
      ...history,
      firstViewedAt: viewedAt,
      lastViewedAt: viewedAt,
      savedToDiscoveries: true,
      review2Day: { dueAt: zone.startOfDay(plusDays(viewedDate, 2)) },
      review7Day: { dueAt: zone.startOfDay(plusDays(viewedDate, 7)) },
    };
  },

  due(profile: ProfileDiscoveryState, now: number, today: LocalDate): DueReview | null {
    if (profile.lastReviewDate === today) return null;
    let best: (DueReview & { at: number }) | null = null;
    const consider = (c: DueReview & { at: number }) => {
      if (!best || c.at < best.at) best = c;
    };
    for (const h of Object.values(profile.history)) {
      const r2 = h.review2Day;
      const r7 = h.review7Day;
      if (r2 && !isDone(r2) && r2.dueAt <= now) consider({ discoveryId: h.discoveryId, kind: "day2", at: r2.dueAt });
      // The day-7 review waits for the day-2 one, so one discovery never asks twice on the same visit.
      const day2Finished = r2 == null || isDone(r2);
      if (r7 && !isDone(r7) && r7.dueAt <= now && day2Finished) consider({ discoveryId: h.discoveryId, kind: "day7", at: r7.dueAt });
    }
    const b = best as (DueReview & { at: number }) | null;
    return b ? { discoveryId: b.discoveryId, kind: b.kind } : null;
  },

  complete(history: DiscoveryHistory, kind: ReviewKind, correct: boolean, at: number): DiscoveryHistory {
    if (kind === "day2") return { ...history, review2Day: history.review2Day ? { ...history.review2Day, completedAt: at, correct } : history.review2Day };
    return { ...history, review7Day: history.review7Day ? { ...history.review7Day, completedAt: at, correct } : history.review7Day };
  },
};

// ---------- Screen flow ----------

/** How the discovery screen unfolds for an age group (pure, so the order is testable). */
export type DiscoveryStage = "teaser" | "tell" | "choose" | "reveal" | "explain" | "goFurther";

export function discoveryStages(age: AgeGroup, type: InteractionType, hasQuestion: boolean): DiscoveryStage[] {
  const choose = hasQuestion && type !== "fact";
  // 4–6: never asked to guess something unfamiliar — tell and show first, then find / choose.
  if (age === "age4to6" && choose) return ["tell", "choose", "explain", "goFurther"];
  if (age === "age4to6") return ["tell", "explain", "goFurther"];
  // 7–10: what do you think? → choices → reveal → why.
  if (choose) return ["teaser", "choose", "reveal", "explain", "goFurther"];
  return ["teaser", "reveal", "explain", "goFurther"];
}

// ---------- Explore links ----------

/** Existing app destinations a discovery may link to (no duplicate educational pages). */
export type ExploreLink = "tales" | "rhymes" | "learn" | "activities" | "games" | "today";

const EXPLORE_KEYS: readonly ExploreLink[] = ["tales", "rhymes", "learn", "activities", "games", "today"];

export function exploreLinkFromKey(key: string | null | undefined): ExploreLink | null {
  return EXPLORE_KEYS.find((k) => k === key) ?? null;
}

// ---------- "Seen" date label (mobile `creationDateLabel`) ----------

const MONTHS = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];

/** "today" / "yesterday" / "Nov 3" for an instant, relative to [nowMs] in [zone]. */
export function dayLabel(atMs: number, nowMs: number, zone: Zone): { kind: "today" | "yesterday" } | { kind: "date"; text: string } {
  const day = zone.dateOf(atMs);
  const today = zone.dateOf(nowMs);
  if (day === today) return { kind: "today" };
  if (plusDays(day, 1) === today) return { kind: "yesterday" };
  const [, m, d] = parts(day);
  return { kind: "date", text: `${MONTHS[m - 1]} ${d}` };
}

// ---------- Reveal layout ----------

/** Angle (radians) of reveal symbol [i] of [count] for a template (mobile layout). */
export function symbolAngle(template: AnimationTemplate, i: number, count: number): number {
  if (template === "nature" || template === "india") return Math.PI / 2 + (i - (count - 1) / 2) * 0.6;
  return -Math.PI / 2 + i * ((2 * Math.PI) / count);
}
