/**
 * Pure rules of the Home / Categories / small kid screens (no React, no I/O) so they can be unit tested.
 * Mirrors mobile DashboardScreen / TamixaNavHost (`onHomeDestination`) / LibraryCategoriesScreen behaviour.
 */
import { KidPaths } from "../../kid/paths";
import { isHiddenPath } from "../../kid/hidden";
import type { GameLevelResult } from "../../kid/rewards";

/** Everything a Home tile or button can open (mobile `HomeDestination`, plus the Create Story slide). */
export type HomeDestination =
  | "riddles"
  | "tongueTwisters"
  | "didYouKnow"
  | "brainTeasers"
  | "proverbs"
  | "thirukkural"
  | "tales"
  | "rhymes"
  | "series"
  | "pov"
  | "learnWithTamixa"
  | "activities"
  | "tangram"
  | "abacus"
  | "dailyDiscovery"
  | "dailyChallenge"
  | "notifications"
  | "listeningHistory"
  | "allCategories"
  | "allGames"
  | "createStory";

export type DestinationTarget = { kind: "path"; to: string } | { kind: "comingSoon" };

/** Library (parent Stories page) deep links matching mobile `Screen.Library` hubs. */
export const StoryLinks = {
  tales: `${KidPaths.parent.stories}?tab=library`,
  learn: `${KidPaths.parent.stories}?tab=library&hub=learn_safety`,
  create: `${KidPaths.parent.stories}?tab=mine`,
  /** Resume a story where it was left (Stories page reads `?resume=&source=`). */
  resume: (storyId: number, storySource: string) =>
    `${KidPaths.parent.stories}?resume=${encodeURIComponent(String(storyId))}&source=${encodeURIComponent(storySource)}`,
};

/** Same mapping as mobile TamixaNavHost `onHomeDestination`, onto web paths. */
export function resolveHomeDestination(destination: HomeDestination, kuralItemId: number | null): DestinationTarget {
  // A hidden section (kid/hidden.ts) is "coming soon" instead of a page that is not there.
  const path = (to: string): DestinationTarget => (isHiddenPath(to) ? { kind: "comingSoon" } : { kind: "path", to });
  switch (destination) {
    // Live in Fun & Learn → Today (Daily Discovery).
    case "riddles":
    case "tongueTwisters":
    case "brainTeasers":
    case "proverbs":
    case "dailyDiscovery":
    case "dailyChallenge":
    case "allCategories":
      return path(KidPaths.funAndLearn);
    case "thirukkural":
      return path(kuralItemId != null ? KidPaths.dailyItem(kuralItemId) : KidPaths.funAndLearn);
    case "activities":
      return path(KidPaths.activities);
    case "tales":
      return path(StoryLinks.tales);
    case "createStory":
      return path(StoryLinks.create);
    case "rhymes":
      return path(KidPaths.rhymes);
    case "learnWithTamixa":
      return path(StoryLinks.learn);
    case "allGames":
      return path(KidPaths.allGames);
    case "tangram":
      return path(KidPaths.tangram);
    case "abacus":
      return path(KidPaths.abacus);
    // No content/screen exists yet (or it was removed from the site): say so instead of doing nothing.
    case "listeningHistory":
    case "didYouKnow":
    case "series":
    case "pov":
    case "notifications":
      return { kind: "comingSoon" };
  }
}

export type GreetingKind = "morning" | "afternoon" | "evening";

/** Mobile: hour < 12 → morning, < 17 → afternoon, else evening. */
export function greetingKind(hour: number): GreetingKind {
  if (hour < 12) return "morning";
  if (hour < 17) return "afternoon";
  return "evening";
}

/** "This Week" dots on the stats card: streak days, 0..5. */
export function weekStarsFilled(streakDays: number | null | undefined): number {
  const d = Math.floor(streakDays ?? 0);
  return Math.max(0, Math.min(5, d));
}

/** Continue-story progress 0..1: server fraction when valid, else position / reading time, else 0. */
export function continueProgress(progress: number | null | undefined, positionSeconds: number, readingTimeMinutes?: number | null): number {
  if (progress != null && Number.isFinite(progress) && progress >= 0 && progress <= 1) return progress;
  if (readingTimeMinutes && readingTimeMinutes > 0) {
    return Math.max(0, Math.min(1, positionSeconds / 60 / readingTimeMinutes));
  }
  return 0;
}

/** Mobile `CurrentUser.displayNameOrFallback`: nickname > display name > email part (not a synthetic OTP email) > fallback. */
export function displayNameOrFallback(user: { email?: string | null; displayName?: string | null; nickname?: string | null } | null | undefined, fallback: string): string {
  const cap = (v: string) => v.charAt(0).toUpperCase() + v.slice(1);
  const nick = user?.nickname?.trim();
  if (nick) return cap(nick);
  const disp = user?.displayName?.trim();
  if (disp) return cap(disp);
  const email = user?.email ?? "";
  const emailPart = email.split("@")[0];
  if (emailPart && !email.endsWith("@otp.tamixa.in")) return cap(emailPart);
  return fallback;
}

/**
 * Mobile `FittedTileLabel`: font size (13 down to 10, 0.5 steps) at which the label's longest word fits the width.
 * `wordWidthAtBase` is that word's measured width at `base` px (text width scales linearly with font size).
 */
export function fittedLabelSize(wordWidthAtBase: number, available: number, base = 13, min = 10): number {
  if (wordWidthAtBase <= 0 || available <= 0) return base;
  let size = base;
  while (size > min && (wordWidthAtBase * size) / base > available) size -= 0.5;
  return size;
}

export function longestWord(text: string): string {
  return text.split(" ").reduce((a, b) => (b.length > a.length ? b : a), "");
}

/** Listening-history row "Continue from Xm Ys". */
export function splitMinutesSeconds(totalSeconds: number): { min: number; sec: number } {
  const s = Math.max(0, Math.floor(totalSeconds || 0));
  return { min: Math.floor(s / 60), sec: s % 60 };
}

// ---------- Today's Discovery carousel ----------

export type SlideKey = "kural" | "doYouKnow" | "createStory" | "riddle";

/** Slide order: Thirukkural (if loaded), Do You Know? (if loaded), Create Story, Riddles. */
export function discoverySlideOrder(hasKural: boolean, hasDoYouKnow: boolean): SlideKey[] {
  const keys: SlideKey[] = [];
  if (hasKural) keys.push("kural");
  if (hasDoYouKnow) keys.push("doYouKnow");
  keys.push("createStory", "riddle");
  return keys;
}

/** Next pager page, clamped like Compose HorizontalPager (no wrap-around). */
export function clampPage(index: number, delta: number, count: number): number {
  if (count <= 0) return 0;
  return Math.max(0, Math.min(count - 1, index + delta));
}

/** Nearest slide for a scroll offset (slides of equal width separated by `gap`). */
export function pageForScroll(scrollLeft: number, slideWidth: number, gap: number, count: number): number {
  if (count <= 0 || slideWidth <= 0) return 0;
  return clampPage(Math.round(scrollLeft / (slideWidth + gap)), 0, count);
}

// ---------- Categories ----------

export type StoryCategory = "tales" | "pov" | "series" | "learnWithTamixa" | "rhymes";
export const STORY_CATEGORIES: StoryCategory[] = ["tales", "pov", "series", "learnWithTamixa", "rhymes"];

export interface LibraryStoryLike {
  title?: string | null;
  theme: string;
  category?: string | null;
  interactiveGraph?: unknown;
}

const LEARN_PREFIX = /^learn\b/i;
const SIMULATOR_PREFIX = /^learn\s*·\s*simulator\b/i;

/** Mobile `isInteractivePracticeLibraryStory` (+ web simulator naming). */
export function isInteractiveStory(s: LibraryStoryLike): boolean {
  if (SIMULATOR_PREFIX.test(s.category?.trim() ?? "") || SIMULATOR_PREFIX.test(s.theme?.trim() ?? "")) return true;
  const g = s.interactiveGraph as { segments?: unknown } | null | undefined;
  if (g == null || typeof g !== "object" || Array.isArray(g)) return false;
  const segs = g.segments;
  if (segs && typeof segs === "object") return Object.keys(segs as object).length > 0;
  return false;
}

/** Mobile `isLearnOrDigitalSafetyStory`. */
export function isLearnOrSafetyStory(s: LibraryStoryLike): boolean {
  const theme = s.theme?.trim() ?? "";
  const cat = s.category?.trim() ?? "";
  if (LEARN_PREFIX.test(theme) || LEARN_PREFIX.test(cat)) return true;
  if (theme.toLowerCase().includes("digital safety") || cat.toLowerCase().includes("digital safety")) return true;
  if ((s.title ?? "").toLowerCase().includes("[dsg]")) return true;
  return isInteractiveStory(s);
}

export interface CategoryCounts {
  /** Regular (non-interactive) stories → Tales badge. */
  plain: number;
  /** Learn & digital-safety stories (non-interactive) → unlocks Learn with Tamixa. */
  learn: number;
}

export function countLibraryCategories(stories: LibraryStoryLike[]): CategoryCounts {
  let plain = 0;
  let learn = 0;
  for (const s of stories) {
    if (isInteractiveStory(s)) continue;
    plain++;
    if (isLearnOrSafetyStory(s)) learn++;
  }
  return { plain, learn };
}

export type CategoryBadge = { kind: "count"; count: number } | { kind: "comingSoon" } | null;

/** Badge + lock of a Categories card; `counts` is null while unknown (loading / error). */
export function categoryCardState(category: StoryCategory, counts: CategoryCounts | null): { badge: CategoryBadge; locked: boolean } {
  const learnOpen = (counts?.learn ?? 0) > 0;
  switch (category) {
    case "tales":
      return { badge: counts ? { kind: "count", count: counts.plain } : null, locked: false };
    case "rhymes":
      return { badge: null, locked: false };
    case "learnWithTamixa":
      return { badge: learnOpen && counts ? { kind: "count", count: counts.learn } : { kind: "comingSoon" }, locked: !learnOpen };
    default:
      return { badge: { kind: "comingSoon" }, locked: true };
  }
}

/** Where a Categories card goes (mobile LibraryCategoriesScreen wiring). */
export function resolveCategory(category: StoryCategory, counts: CategoryCounts | null): DestinationTarget {
  switch (category) {
    case "tales":
      return { kind: "path", to: StoryLinks.tales };
    case "rhymes":
      return isHiddenPath(KidPaths.rhymes) ? { kind: "comingSoon" } : { kind: "path", to: KidPaths.rhymes };
    case "learnWithTamixa":
      return counts && counts.learn === 0 ? { kind: "comingSoon" } : { kind: "path", to: StoryLinks.learn };
    default:
      return { kind: "comingSoon" };
  }
}

// ---------- Games ----------

/** Completed levels and earned stars from the server's per-level results. */
export function summarizeLevels(results: GameLevelResult[]): { completed: number; stars: number } {
  let completed = 0;
  let stars = 0;
  for (const r of results) {
    const best = Math.max(0, Math.min(3, r.bestStars || 0));
    if (best > 0 || r.completions > 0) completed++;
    stars += best;
  }
  return { completed, stars };
}

export function progressFraction(completed: number, total: number): number {
  if (total <= 0) return 0;
  return Math.max(0, Math.min(1, completed / total));
}

// ---------- Favorites ----------

export interface FavoriteRef {
  storyId: number;
  storySource: string;
}
export interface StorySummary {
  id: number;
  title: string | null;
  theme: string;
  coverImageUrl?: string | null;
}
export interface ResolvedStory {
  storyId: number;
  storySource: string;
  title: string;
  theme: string;
  coverImageUrl: string | null;
}

/** Favorites → display rows using the library (curated) and the parent's generated stories. */
export function resolveFavorites(favorites: FavoriteRef[], library: StorySummary[], mine: StorySummary[]): ResolvedStory[] {
  const lib = new Map(library.map((s) => [s.id, s]));
  const gen = new Map(mine.map((s) => [s.id, s]));
  return favorites.map((f) => {
    const src = f.storySource === "library" ? lib.get(f.storyId) ?? gen.get(f.storyId) : gen.get(f.storyId) ?? lib.get(f.storyId);
    const title = src?.title?.trim() || src?.theme?.trim() || `#${f.storyId}`;
    return { storyId: f.storyId, storySource: f.storySource, title, theme: src?.theme ?? "", coverImageUrl: src?.coverImageUrl ?? null };
  });
}
