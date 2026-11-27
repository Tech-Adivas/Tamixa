/**
 * Helpers shared by the story create page (stories/new) and edit page (stories/[id]/edit).
 * Pure functions only, so they can be unit-tested without React.
 */
import { getApiBaseUrl } from "@/lib/api";
import { INTERACTIVE_GRAPH_MASTER_LOCALE_KEY, DEFAULT_LIBRARY_SOURCE_LANGUAGE } from "@/lib/library-story-admin-constants";
import type { InteractiveSegmentDraft } from "@/lib/library-story-segment-studio";
import { SIMULATOR_THEME_PREFIX } from "@/lib/story-interactive-conventions";

/** "Learn · Simulator …" themes are interactive stories, which need an interactive graph. */
export function isSimulatorTheme(theme: string | null | undefined): boolean {
  return (theme?.trim() ?? "").startsWith(SIMULATOR_THEME_PREFIX);
}

/** Words in the story body (whitespace-separated, blanks ignored). */
export function countWords(content: string | null | undefined): number {
  return content ? content.split(/\s+/).filter((w) => w.trim()).length : 0;
}

/** A translation's interactive-graph overlay as editable JSON text ("" when there is none). */
export function stringifyInteractiveGraphOverlay(raw: unknown): string {
  if (raw == null) return "";
  if (typeof raw === "string") return raw;
  try {
    return JSON.stringify(raw, null, 2);
  } catch {
    return "";
  }
}

/** A cover image URL usable in <img src>: absolute as is; relative paths go through the API base URL. */
export function resolveCoverSrc(coverImageUrl: string | null | undefined): string | null {
  if (!coverImageUrl?.trim()) return null;
  const u = coverImageUrl.trim();
  if (u.startsWith("http://") || u.startsWith("https://")) return u;
  const base = getApiBaseUrl();
  if (base) return u.startsWith("/") ? `${base}${u}` : `${base}/${u}`;
  return u.startsWith("/") ? u : null; // SSR: relative path, same-origin
}

/** Language for segment TTS and script fill: the story's language for the master graph, else the overlay's locale. */
export function segmentStudioLanguageFor(graphEditLocale: string, storyLanguage: string | null | undefined): string {
  return graphEditLocale === INTERACTIVE_GRAPH_MASTER_LOCALE_KEY
    ? (storyLanguage ?? DEFAULT_LIBRARY_SOURCE_LANGUAGE).toLowerCase()
    : graphEditLocale.toLowerCase();
}

/** Error shown when a simulator theme is chosen but no interactive graph is filled in, else null. */
export function requiredGraphError(simulatorSelected: boolean, graph: string | null | undefined): string | null {
  if (!simulatorSelected) return null;
  return graph?.trim() ? null : 'Simulator stories require "Interactive graph (JSON)".';
}

/** Scenes that still have no narration audio. */
export function segmentsMissingAudio(segments: InteractiveSegmentDraft[]): InteractiveSegmentDraft[] {
  return segments.filter((s) => !s.audioUrl?.trim());
}

/**
 * The per-scene narration scripts after the scene list changed: one entry per scene, keeping what was typed for a
 * scene that still exists and otherwise starting from the scene's text.
 */
export function syncSegmentScripts(
  previous: Record<string, string>,
  segments: InteractiveSegmentDraft[],
): Record<string, string> {
  const next: Record<string, string> = {};
  for (const seg of segments) next[seg.id] = previous[seg.id]?.trim() ? previous[seg.id] : seg.text;
  return next;
}
