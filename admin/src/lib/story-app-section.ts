/**
 * Which section of the app lists a library story. Mirrors the mobile app's rules
 * (StoryListenerUi.kt / InteractiveStoryGraph.kt), read straight from the story's interactive graph:
 * - no scenes                                  → a regular (narrated) story
 * - format "play_the_story", storyStyle "rashomon"     → எதிர் புதிர்
 * - format "play_the_story", storyStyle "thiraiyattam" → திரையாட்டம்
 * - format "play_the_story", any other style           → சொல்லியடி (decision stories)
 * - format "learn_with_tamixa"                 → Tamixa உடன் கற்போம் (கதையோடு விளையாடு)
 * - any other interactive story                → பார்வைக் கதைகள் (point of view)
 */
export const APP_SECTIONS = [
  "regular",
  "ethir_puthir",
  "solliyadi",
  "thiraiyattam",
  "learn_with_tamixa",
  "pov",
] as const;

export type AppSection = (typeof APP_SECTIONS)[number];

export const APP_SECTION_LABELS: Record<AppSection, { ta: string; en: string }> = {
  regular: { ta: "கதை", en: "Regular story" },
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
    if (style === "rashomon") return "ethir_puthir";
    if (style === "thiraiyattam") return "thiraiyattam";
    return "solliyadi";
  }
  if (format === "learn_with_tamixa") return "learn_with_tamixa";
  return "pov";
}
