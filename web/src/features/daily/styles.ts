/** Daily Discovery colour presets (mobile hard-coded colours) and the glow → ink rule. */
import type { CSSProperties } from "react";
import { useTheme } from "../../kid/theme";

export type CssVars = CSSProperties & Record<`--${string}`, string>;

export interface ButtonStyle {
  face: [string, string, string];
  depth: string;
}

/** Button colours copied from mobile (`kuralButton`, `riddleButton`, …, `CatcherHeroStyle`). */
export const ButtonStyles = {
  hero: { face: ["#F0ABFC", "#D946EF", "#9333EA"], depth: "#6B21A8" },
  kural: { face: ["#FDE68A", "#F59E0B", "#B45309"], depth: "#78350F" },
  riddle: { face: ["#BFDBFE", "#3B82F6", "#1D4ED8"], depth: "#1E3A8A" },
  teaser: { face: ["#E9D5FF", "#A855F7", "#7E22CE"], depth: "#581C87" },
  twister: { face: ["#FBCFE8", "#EC4899", "#BE185D"], depth: "#831843" },
  proverb: { face: ["#A7F3D0", "#10B981", "#047857"], depth: "#064E3B" },
  abacus: { face: ["#A7F3B5", "#22C55E", "#15803D"], depth: "#14532D" },
  memory: { face: ["#6EF0E0", "#14C3D6", "#0B8FB0"], depth: "#075E78" },
  tangram: { face: ["#FFB86B", "#FF7A45", "#F0506E"], depth: "#A62D46" },
  detective: { face: ["#A5B4FC", "#6366F1", "#4338CA"], depth: "#312E81" },
} satisfies Record<string, ButtonStyle>;

/** Extra section glows used by the item screen (mobile hard-coded colours). */
export const Glows = {
  kural: "#FBBF24",
  proverb: "#34D399",
  riddle: "#60A5FA",
  teaser: "#C084FC",
  twister: "#F472B6",
  done: "#86EFAC",
  age: "#93C5FD",
  example: "#F9A8D4",
  literal: "#C4B5FD",
  culture: "#FDBA74",
};

const GLOW_INK: Record<string, string> = {
  "#FBBF24": "#B45309",
  "#34D399": "#047857",
  "#60A5FA": "#1D4ED8",
  "#93C5FD": "#1D4ED8",
  "#C084FC": "#7E22CE",
  "#F472B6": "#BE185D",
  "#F9A8D4": "#BE185D",
  "#C4B5FD": "#6D28D9",
  "#FDBA74": "#C2410C",
};

/** Readable ink for a glow on a light card: deeper shade (Modern) or the heritage highlight (Ancient). */
export function useGlowInk(): (glow: string) => string {
  const { isAncient } = useTheme();
  return (glow: string) => {
    if (glow === Glows.done) return "var(--k-success)";
    if (isAncient) return "var(--k-text-highlight)";
    return GLOW_INK[glow] ?? "var(--k-text-highlight)";
  };
}

