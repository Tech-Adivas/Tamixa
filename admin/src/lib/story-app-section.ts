/**
 * Which section of the app lists a library story. Mirrors the mobile app's rules
 * (StoryListenerUi.kt / InteractiveStoryGraph.kt), read straight from the story's interactive graph:
 * - no scenes                                  → a regular (narrated) story
 * - format "play_the_story", storyStyle "kathai_kelu"  → கதை கேளு (narrated storyteller stories)
 * - format "play_the_story", storyStyle "rashomon"     → எதிர் புதிர்
 * - format "play_the_story", storyStyle "thiraiyattam" → திரையாட்டம்
 * - format "play_the_story", any other style           → சொல்லியடி (decision stories)
 * - format "learn_with_tamixa"                 → Tamixa உடன் கற்போம் (கதையோடு விளையாடு)
 * - any other interactive story                → பார்வைக் கதைகள் (point of view)
 */
export const APP_SECTIONS = [
  "regular",
  "kathai_kelu",
  "ethir_puthir",
  "solliyadi",
  "thiraiyattam",
  "learn_with_tamixa",
  "pov",
] as const;

export type AppSection = (typeof APP_SECTIONS)[number];

export const APP_SECTION_LABELS: Record<AppSection, { ta: string; en: string }> = {
  regular: { ta: "கதை", en: "Regular story" },
  kathai_kelu: { ta: "கதை கேளு", en: "Storyteller" },
  ethir_puthir: { ta: "எதிர் புதிர்", en: "Rashomon" },
  solliyadi: { ta: "சொல்லியடி", en: "Decision story" },
  thiraiyattam: { ta: "திரையாட்டம்", en: "Screenplay" },
  learn_with_tamixa: { ta: "கதையோடு விளையாடு", en: "Learn with Tamixa" },
  pov: { ta: "பார்வைக் கதைகள்", en: "Point of view" },
};

type GraphObject = Record<string, unknown>;

/** The graph as an object: the API sends a JSON object, edit forms keep a JSON string. */
function asGraph(interactiveGraph: unknown): GraphObject | null {
  let g = interactiveGraph;
  if (typeof g === "string") {
    if (!g.trim()) return null;
    try {
      g = JSON.parse(g);
    } catch {
      return null;
    }
  }
  return g !== null && typeof g === "object" && !Array.isArray(g) ? (g as GraphObject) : null;
}

function text(v: unknown): string {
  return typeof v === "string" ? v.trim() : "";
}

export function appSectionOf(interactiveGraph: unknown): AppSection {
  const g = asGraph(interactiveGraph);
  const segments = g?.segments;
  const hasScenes =
    segments !== null && typeof segments === "object" && !Array.isArray(segments) && Object.keys(segments).length > 0;
  if (!g || !hasScenes) return "regular";
  const format = text(g.format);
  if (format === "play_the_story") {
    const style = text(g.storyStyle);
    if (style === "kathai_kelu") return "kathai_kelu";
    if (style === "rashomon") return "ethir_puthir";
    if (style === "thiraiyattam") return "thiraiyattam";
    return "solliyadi";
  }
  if (format === "learn_with_tamixa") return "learn_with_tamixa";
  return "pov";
}

/**
 * The two groups the admin keeps apart (user, 2026-12-01):
 * - narrated: plays scene after scene with no choices (கதை, கதை கேளு, எதிர் புதிர், திரையாட்டம்)
 * - decision: the child chooses (சொல்லியடி, கதையோடு விளையாடு, பார்வைக் கதைகள்)
 */
export const STORY_GROUPS = ["narrated", "decision"] as const;
export type StoryGroup = (typeof STORY_GROUPS)[number];

export const STORY_GROUP_LABELS: Record<StoryGroup, { ta: string; en: string; hint: string }> = {
  narrated: { ta: "கதை சொல்லும் கதைகள்", en: "Narrated stories", hint: "Plays scene after scene, no choices" },
  decision: { ta: "முடிவெடுக்கும் கதைகள்", en: "Decision stories", hint: "The child chooses; many endings" },
};

export const SECTIONS_BY_GROUP: Record<StoryGroup, AppSection[]> = {
  narrated: ["regular", "kathai_kelu", "ethir_puthir", "thiraiyattam"],
  decision: ["solliyadi", "learn_with_tamixa", "pov"],
};

export function storyGroupOf(section: AppSection): StoryGroup {
  return SECTIONS_BY_GROUP.narrated.includes(section) ? "narrated" : "decision";
}

/**
 * Story list tabs in the admin, one per app category (user, 2026-12-01): கதை கேளு, எதிர் புதிர் (கதைக்களம்),
 * சொல்லியடி (decision making), கதையோடு விளையாடு, and the rest together under மற்றவை.
 */
export const LIBRARY_CATEGORY_TABS = [
  { key: "kathai_kelu", emoji: "🎧", ta: "கதை கேளு", en: "Storyteller", hint: "Told scene after scene", sections: ["kathai_kelu"] },
  { key: "ethir_puthir", emoji: "🎭", ta: "எதிர் புதிர்", en: "கதைக்களம் · Rashomon", hint: "One event, many sides", sections: ["ethir_puthir"] },
  { key: "solliyadi", emoji: "🔀", ta: "சொல்லியடி", en: "Decision making", hint: "The child decides; 8 endings", sections: ["solliyadi"] },
  { key: "learn_with_tamixa", emoji: "🧩", ta: "கதையோடு விளையாடு", en: "Play the story", hint: "Hands-on learning with Tamixa", sections: ["learn_with_tamixa"] },
  { key: "other", emoji: "📚", ta: "மற்றவை", en: "Other", hint: "Moral stories, point of view, screenplay", sections: ["regular", "pov", "thiraiyattam"] },
] as const satisfies ReadonlyArray<{ key: string; emoji: string; ta: string; en: string; hint: string; sections: readonly AppSection[] }>;

export type LibraryCategoryKey = (typeof LIBRARY_CATEGORY_TABS)[number]["key"];
