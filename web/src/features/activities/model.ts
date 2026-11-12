/**
 * Explore → Activities: data-driven craft projects (web port of mobile `com.tamixa.activities.ActivityModels` /
 * `CreationModels`). Every activity runs through the same screens (details, materials, tutorial, completion, photo,
 * noticing), so a new craft is a new [CraftActivity] entry in the catalog — never a new screen.
 */
import { getLanguage, type Lang } from "../../kid/i18n";

/** Text in several app languages. English is required and is the fallback. */
export type LText = { en: string } & Partial<Record<Exclude<Lang, "en">, string>>;

/** Text for the current app language (or [lang]), English fallback — mobile `LocalizedText.resolve`. */
export function resolveL(text: LText, lang: Lang = getLanguage()): string {
  return text[lang] ?? text.en;
}

/** The language [resolveL] actually returns (so narration speaks it in the right voice). */
export function languageFor(text: LText, lang: Lang = getLanguage()): Lang {
  return text[lang] != null ? lang : "en";
}

export const ActivityCategory = {
  ArtsAndCrafts: "arts",
  PaperCrafts: "paper",
  CutAndCreate: "cut",
  MakeAndPlay: "play",
  NatureCrafts: "nature",
  RecycleAndCreate: "recycle",
  StemCrafts: "stem",
  FestivalCrafts: "festival",
} as const;
export type ActivityCategory = (typeof ActivityCategory)[keyof typeof ActivityCategory];

/** Category order and emoji, as mobile `ActivityCategory.entries`. */
export const CATEGORY_ENTRIES: ReadonlyArray<{ key: ActivityCategory; emoji: string }> = [
  { key: "arts", emoji: "🎨" },
  { key: "paper", emoji: "📄" },
  { key: "cut", emoji: "✂️" },
  { key: "play", emoji: "🧩" },
  { key: "nature", emoji: "🌿" },
  { key: "recycle", emoji: "♻️" },
  { key: "stem", emoji: "🧪" },
  { key: "festival", emoji: "🪔" },
];

export function categoryFromKey(key: string | null | undefined): ActivityCategory | null {
  return CATEGORY_ENTRIES.find((c) => c.key === key)?.key ?? null;
}

export function categoryEmoji(key: ActivityCategory): string {
  return CATEGORY_ENTRIES.find((c) => c.key === key)?.emoji ?? "🎨";
}

export const ActivityDifficulty = { Easy: "Easy", Medium: "Medium", Tricky: "Tricky" } as const;
export type ActivityDifficulty = (typeof ActivityDifficulty)[keyof typeof ActivityDifficulty];

export const AdultHelp = { None: "None", Recommended: "Recommended", Required: "Required" } as const;
export type AdultHelp = (typeof AdultHelp)[keyof typeof AdultHelp];

export interface AgeBand {
  min: number;
  max: number;
}

export interface ActivitySafety {
  scissors: boolean;
  glue: boolean;
  adultHelp: AdultHelp;
}

export interface CraftMaterial {
  id: string;
  item: LText;
  /** Emoji shown on the large picture card (until per-material art exists). */
  pictureIcon: string;
  optional: boolean;
  /** What the child can use instead; shown when they say they don't have it. */
  substitutes: LText[];
}

/** A point in the square tutorial canvas: (0,0) top-left, (1,1) bottom-right. */
export interface P {
  x: number;
  y: number;
}

/** A shape in a scene. With [to], it moves/morphs from [points] to [to] while the guide hand acts. */
export interface SceneShape {
  points: P[];
  /** ARGB colour, as on mobile (0xAARRGGBB). */
  color: number;
  to?: P[] | null;
  /** Draw as an ellipse fitted to the points' bounding box. */
  oval?: boolean;
  /** Show only once the motion is done. */
  appears?: boolean;
  outline?: boolean;
}

/** Animated guide marks drawn over the tutorial media. */
export type GuideMark =
  | { kind: "fold"; from: P; to: P }
  | { kind: "arrow"; from: P; to: P; bend: number }
  | { kind: "highlight"; center: P; radius: number }
  | { kind: "hand"; from: P; to: P }
  | { kind: "sparkle"; at: P };

export interface CraftScene {
  shapes: SceneShape[];
  guides: GuideMark[];
}

export interface TutorialStep {
  id: string;
  clip: string;
  voiceLine: LText;
  textInstruction: LText;
  scene: CraftScene;
  /** How long one loop of the animation lasts. Never used to advance the tutorial. */
  optionalDurationMs: number;
}

export interface ActivityBadge {
  id: string;
  title: LText;
  icon: string;
}

export interface CraftActivity {
  id: string;
  title: LText;
  icon: string;
  category: ActivityCategory;
  ageBand: AgeBand;
  durationMin: number;
  difficulty: ActivityDifficulty;
  thumbnail: string;
  heroImage: string;
  tagline: LText;
  skills: LText[];
  safety: ActivitySafety;
  materials: CraftMaterial[];
  steps: TutorialStep[];
  /** Context for the noticing service only — never a checklist. */
  expectedFeatures: string[];
  bonusIdeas: LText[];
  /** Technique tips for older makers (one per creation, only when Maker Tips is on). */
  makerTips: LText[];
  badge: ActivityBadge;
  /** Two soft ARGB colours for the activity's cards. */
  tint: [number, number];
  easyPick: boolean;
}

// ---------- Creations / saved state (CreationModels.kt) ----------

export type AiStatus = "NotRequested" | "Processing" | "Completed" | "Failed" | "Skipped";
export type ModerationStatus = "NotChecked" | "Safe" | "Flagged" | "Unknown" | "Failed";

/** One visible detail the noticing service reported, e.g. "two big green back legs". */
export interface CraftObservation {
  feature: string;
  confidence: number;
}

/** A finished craft in My Creations. It exists as soon as the last step is done — photo or not. */
export interface Creation {
  id: string;
  activityId: string;
  completedAt: number;
  /** Reference of the saved photo in the device photo store (see photoStorage.ts), or null. */
  photoUri: string | null;
  badgeAwarded: string | null;
  observations: CraftObservation[];
  makerTipShown: number | null;
  bonusIdeaShown: number | null;
  aiStatus: AiStatus;
  moderationStatus: ModerationStatus;
  photoLooksUnrelated: boolean;
}

export interface TutorialProgress {
  activityId: string;
  /** 0-based index of the step on screen. */
  currentStep: number;
  startedAt: number;
  lastOpenedAt: number;
  completed: boolean;
}

export type UploadPermission = "Never" | "AskEveryTime" | "Always";
export const UPLOAD_PERMISSIONS: readonly UploadPermission[] = ["Never", "AskEveryTime", "Always"];

export interface ActivitiesSettings {
  /** Default: a grown-up confirms each upload. */
  uploadPermission: UploadPermission;
  makerTipsEnabled: boolean;
}

/** Everything Activities keeps on the device. */
export interface ActivitiesSave {
  version: number;
  progress: Record<string, TutorialProgress>;
  /** Newest first. */
  creations: Creation[];
  badges: string[];
  settings: ActivitiesSettings;
  /** Rotates bonus ideas so a child making the same craft again sees a new one. */
  bonusRotation: Record<string, number>;
}

/** Hex/rgba CSS colour from a mobile ARGB long. */
export function argbToCss(argb: number, alphaMul = 1): string {
  const a = ((argb >>> 24) & 0xff) / 255;
  const r = (argb >> 16) & 0xff;
  const g = (argb >> 8) & 0xff;
  const b = argb & 0xff;
  return `rgba(${r}, ${g}, ${b}, ${Math.round(a * alphaMul * 1000) / 1000})`;
}
