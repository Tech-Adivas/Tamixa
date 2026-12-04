/*
 * "Do You Know?" — one surprising, human-reviewed discovery a day on Home, with Remember? reviews on day 2 and day 7.
 * Port of mobile `com.tamixa.discovery.DiscoveryModels` / `DiscoveryState`. (Separate from the backend Daily Discovery
 * in Fun & Learn → Today.)
 * Content is data: every discovery carries both age versions, its animation template, review question and editorial
 * metadata. Only `status === "published"` content ever reaches a child.
 */

/** Local calendar date, ISO `YYYY-MM-DD` (compares correctly as a string). */
export type LocalDate = string;

/** Text per app language ("en" required, the fallback). */
export type Text = Partial<Record<string, string>>;

export function resolve(text: Text | null | undefined, lang: string): string {
  if (!text) return "";
  return text[lang] ?? text.en ?? "";
}

/** Language the text actually has for [lang] (English when missing) — used to pick the narration voice. */
export function languageFor(text: Text, lang: string): string {
  return text[lang] != null ? lang : "en";
}

export type DiscoveryCategory = "animals" | "india" | "space" | "body" | "nature" | "science" | "dinosaurs" | "inventions" | "art" | "earth";

export const CATEGORY_EMOJI: Record<DiscoveryCategory, string> = {
  animals: "🐾",
  india: "🇮🇳",
  space: "🪐",
  body: "🫀",
  nature: "🌿",
  science: "🔬",
  dinosaurs: "🦕",
  inventions: "💡",
  art: "🎨",
  earth: "🌍",
};

/** Editorial pipeline. Only "published" reaches children; AI may draft, never publish. */
export type ContentStatus = "draft" | "review" | "approved" | "published" | "expired" | "archived";

/** established = stable fact; scientistsThink = keep the uncertainty; countOrRecord = needs asOf + reviewAgainBy. */
export type ClaimType = "established" | "scientistsThink" | "countOrRecord";

export type InteractionType = "fact" | "guess" | "spotIt" | "trueOrSurprising" | "listen" | "experiment";

/** Interaction types the V1 UI supports. Others stay behind this flag until reviewed. */
export const ENABLED_INTERACTIONS: ReadonlySet<InteractionType> = new Set<InteractionType>(["fact", "guess", "spotIt"]);

export type AnimationTemplate = "animal" | "space" | "body" | "nature" | "number" | "india";

export type Sensitivity = "none" | "reviewed" | "needsReview";

export type AgeGroup = "age4to6" | "age7to10";

export function ageGroupForAge(age: number): AgeGroup {
  return age <= 6 ? "age4to6" : "age7to10";
}

export interface PictureChoice {
  emoji: string;
  label: Text;
}

export interface ChoicePrompt {
  prompt: Text;
  choices: PictureChoice[];
  correctIndex: number;
}

export interface AgeVersion {
  teaser: Text;
  short: Text;
  detail: Text;
  /** What "Tell Me!" reads; may differ from the on-screen text. */
  voice: Text;
  /** Picture question (spotIt for ages 4–6, or "What do you think it is?" for guess). */
  question?: ChoicePrompt | null;
}

export interface Illustration {
  /** Emoji art used until illustrated assets exist. */
  emoji: string;
  asset?: string | null;
  /** Symbol revealed around the subject ("❤️" ×3 around the octopus). */
  revealSymbol?: string | null;
  revealCount?: number;
}

export interface Discovery {
  id: string;
  category: DiscoveryCategory;
  status: ContentStatus;
  contentVersion?: number;
  volume?: number;
  interactionType: InteractionType;
  age4to6: AgeVersion;
  age7to10: AgeVersion;
  /** Short card title for My Discoveries ("Three Hearts!"). */
  title: Text;
  claimType?: ClaimType;
  asOf?: LocalDate | null;
  reviewAgainBy?: LocalDate | null;
  sensitivity?: Sensitivity;
  animationTemplate: AnimationTemplate;
  illustration: Illustration;
  seasonalTags?: string[];
  /** Existing Explore destination key (see ExploreLink). */
  relatedExploreId?: string | null;
  /** Activity id in Explore → Activities. */
  relatedActivityId?: string | null;
  reviewQuestion: ChoicePrompt;
  devSample?: boolean;
}

export interface DiscoveryLibrary {
  volume: number;
  discoveries: Discovery[];
}

export function version(d: Discovery, age: AgeGroup): AgeVersion {
  return age === "age4to6" ? d.age4to6 : d.age7to10;
}

/** Expired for new assignment once its re-check date has passed. */
export function isExpired(d: Discovery, today: LocalDate): boolean {
  return d.reviewAgainBy != null && today > d.reviewAgainBy;
}

/** May this be assigned as a new Daily Discovery today? */
export function isAssignable(d: Discovery, today: LocalDate): boolean {
  return (
    d.status === "published" &&
    d.sensitivity !== "needsReview" &&
    ENABLED_INTERACTIONS.has(d.interactionType) &&
    !isExpired(d, today) &&
    ((d.claimType ?? "established") !== "countOrRecord" || (d.asOf != null && d.reviewAgainBy != null))
  );
}

// ---------- Per-profile state (mobile DiscoveryState.kt) ----------

/** One spaced review of a discovery (day 2 or day 7 after it was first viewed). */
export interface ReviewSlot {
  dueAt: number;
  completedAt?: number | null;
  correct?: boolean | null;
}

export const isDone = (slot: ReviewSlot): boolean => slot.completedAt != null;

/** What one profile did with one discovery. Deliberately minimal: no dwell time, open counts or category tallies. */
export interface DiscoveryHistory {
  discoveryId: string;
  firstAssignedDate?: LocalDate | null;
  firstViewedAt?: number | null;
  lastViewedAt?: number | null;
  review2Day?: ReviewSlot | null;
  review7Day?: ReviewSlot | null;
  savedToDiscoveries?: boolean;
}

export interface DailyAssignment {
  localDate: LocalDate;
  discoveryId: string;
  assignedAt: number;
}

export interface DiscoveryQueueItem {
  discoveryId: string;
  queuePosition: number;
  downloadedAt: number;
  contentVersion: number;
}

export interface ProfileDiscoveryState {
  profileId: string;
  assignment?: DailyAssignment | null;
  /** Last local date anything was assigned; a clock moved backwards never assigns twice. */
  lastAssignedDate?: LocalDate | null;
  history: Record<string, DiscoveryHistory>;
  queue: DiscoveryQueueItem[];
  /** Local date of the last completed Remember? (only one review per day). */
  lastReviewDate?: LocalDate | null;
}

export function emptyProfile(profileId: string): ProfileDiscoveryState {
  return { profileId, history: {}, queue: [] };
}

/** Past Daily Discoveries, most recent first (for variety only — never for interest inference). */
export function recentDailyIds(p: ProfileDiscoveryState): string[] {
  return Object.values(p.history)
    .filter((h) => h.firstAssignedDate != null)
    .sort((a, b) => (b.firstAssignedDate! > a.firstAssignedDate! ? 1 : b.firstAssignedDate! < a.firstAssignedDate! ? -1 : 0))
    .map((h) => h.discoveryId);
}

export function myDiscoveryHistory(p: ProfileDiscoveryState): DiscoveryHistory[] {
  return Object.values(p.history)
    .filter((h) => h.savedToDiscoveries)
    .sort((a, b) => (b.firstViewedAt ?? 0) - (a.firstViewedAt ?? 0));
}

/** Everything "Do You Know?" keeps on the device: per-profile state plus cached content for offline use. */
export interface DiscoverySave {
  version: number;
  profiles: Record<string, ProfileDiscoveryState>;
  cachedContent: Record<string, Discovery>;
  /** Profile id → volume whose published discoveries have all been shown to that profile. */
  exhaustedVolumes: Record<string, number>;
}

export const EMPTY_SAVE: DiscoverySave = { version: 1, profiles: {}, cachedContent: {}, exhaustedVolumes: {} };

export function profileOf(save: DiscoverySave, id: string): ProfileDiscoveryState {
  return save.profiles[id] ?? emptyProfile(id);
}

/** Accepts anything read from storage; returns an empty save when it is not a v1 save (mobile `DiscoverySave.decode`). */
export function sanitizeSave(raw: unknown): DiscoverySave {
  if (!raw || typeof raw !== "object") return EMPTY_SAVE;
  const r = raw as Partial<DiscoverySave>;
  const obj = (v: unknown) => (v && typeof v === "object" && !Array.isArray(v) ? v : {});
  return {
    version: 1,
    profiles: obj(r.profiles) as DiscoverySave["profiles"],
    cachedContent: obj(r.cachedContent) as DiscoverySave["cachedContent"],
    exhaustedVolumes: obj(r.exhaustedVolumes) as DiscoverySave["exhaustedVolumes"],
  };
}
