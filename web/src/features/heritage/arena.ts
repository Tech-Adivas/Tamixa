/**
 * Story Arena data: the Play the Story check (same rule as mobile) and the four
 * fixed poster cards shown until the library has Play the Story stories.
 */
import type { LibraryStory } from "../../lib/api";
import { LIBRARY_HUB_LEARN } from "../../lib/libraryHub";
import { KidPaths } from "../../kid/paths";

export const TALES = `${KidPaths.parent.stories}?tab=library`;

export const PLAY_THE_STORY_FORMAT = "play_the_story";

/** Mirrors mobile `isPlayTheStoryGraph`: the graph's `format` is "play_the_story". */
export function isPlayTheStory(story: LibraryStory): boolean {
  const graph = story.interactiveGraph;
  if (!graph || typeof graph !== "object") return false;
  const format = (graph as { format?: unknown }).format;
  return typeof format === "string" && format.trim() === PLAY_THE_STORY_FORMAT;
}

export interface Poster {
  id: string;
  image: string;
  ta: string;
  en: string;
  tagTa: string;
  tagEn: string;
  to: string;
}

export const ARENA_POSTERS: Poster[] = [
  {
    id: "chola-king",
    image: "/home-art/arena-chola-king.jpg",
    ta: "சோழ மன்னனின் பயணம்",
    en: "The Chola King's Journey",
    tagTa: "வரலாறு",
    tagEn: "History",
    to: TALES,
  },
  {
    id: "clever-elephant",
    image: "/home-art/arena-clever-elephant.jpg",
    ta: "புத்திசாலி யானை",
    en: "The Clever Elephant",
    tagTa: "இயற்கை",
    tagEn: "Nature",
    to: TALES,
  },
  {
    id: "solar-system",
    image: "/home-art/arena-solar-system.jpg",
    ta: "நம் சூரியக் குடும்பம்",
    en: "Our Solar System",
    tagTa: "அறிவியல்",
    tagEn: "Science",
    to: KidPaths.funAndLearn,
  },
  {
    id: "magic-book",
    image: "/home-art/arena-magic-book.jpg",
    ta: "மாயப் புத்தகம்",
    en: "The Magic Book",
    tagTa: "வாழ்க்கைத் திறன்கள்",
    tagEn: "Life Skills",
    to: `${TALES}&hub=${LIBRARY_HUB_LEARN}`,
  },
];

/** Library themes like "Learn · Simulator · Life Skills" shown as their last part ("Life Skills"). */
export function shortTheme(theme: string): string {
  const parts = theme.split("·").map((p) => p.trim()).filter(Boolean);
  return parts[parts.length - 1] ?? theme;
}
