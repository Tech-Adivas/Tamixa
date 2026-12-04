/** Rhymes / Rhymes Catcher colours — mobile `rhymeTheme` and the `HubCardStyle`s of `CatcherArt.kt`. */
import type { CSSProperties } from "react";

// ------------------------------------------------------------------------------------------ colours

const C = { purple: "#7C3AED", blue: "#3B82F6", deepTeal: "#2D5A5A", mint: "#7ED9C4", orange: "#FF8A3D", terracotta: "#C4625A" };

/** Same gradient pairs as the Categories tiles (mobile `rhymeTheme`). */
export function rhymeTheme(category: string): { colors: [string, string]; icon: string } {
  switch (category) {
    case "bedtime":
      return { colors: [C.purple, C.blue], icon: "🌙" };
    case "animals":
      return { colors: [C.deepTeal, C.mint], icon: "🐾" };
    case "counting":
      return { colors: [C.orange, C.terracotta], icon: "🔢" };
    case "play":
      return { colors: [C.terracotta, C.purple], icon: "🎉" };
    case "food":
      return { colors: [C.orange, C.mint], icon: "🎂" };
    case "classic":
      return { colors: [C.blue, C.deepTeal], icon: "📖" };
    default:
      return { colors: [C.purple, C.terracotta], icon: "🎵" };
  }
}

/** Game card style (mobile `HubCardStyle`, the parts the web uses). */
export interface HubStyle {
  glow: string;
  button: [string, string, string];
  depth: string;
  platform: string;
  progress: [string, string];
}

export const CatcherHeroStyle: HubStyle = {
  glow: "#E879F9",
  button: ["#F0ABFC", "#D946EF", "#9333EA"],
  depth: "#6B21A8",
  platform: "#E879F9",
  progress: ["#F9A8D4", "#D946EF"],
};

/** Cards in the rhyme collection alternate between these. */
export const CatcherCardStyles: HubStyle[] = [
  { glow: "#22D3EE", button: ["#6EF0E0", "#14C3D6", "#0B8FB0"], depth: "#075E78", platform: "#22D3EE", progress: ["#7DF9FF", "#14B8D6"] },
  { glow: "#FF8A5B", button: ["#FFB86B", "#FF7A45", "#F0506E"], depth: "#A62D46", platform: "#FF9A3C", progress: ["#FFC16B", "#FF5E7E"] },
  { glow: "#4ADE80", button: ["#86EFAC", "#22C55E", "#15803D"], depth: "#14532D", platform: "#4ADE80", progress: ["#A7F3D0", "#22C55E"] },
  CatcherHeroStyle,
];

export const SecondaryStyle: HubStyle = {
  glow: "#93C5FD",
  button: ["#93C5FD", "#3B82F6", "#1D4ED8"],
  depth: "#1E3A8A",
  platform: "#3B82F6",
  progress: ["#93C5FD", "#3B82F6"],
};

export const styleVars = (s: HubStyle): CSSProperties =>
  ({
    "--rh-glow": s.glow,
    "--rh-b1": s.button[0],
    "--rh-b2": s.button[1],
    "--rh-b3": s.button[2],
    "--rh-depth": s.depth,
    "--rh-platform": s.platform,
    "--rh-p1": s.progress[0],
    "--rh-p2": s.progress[1],
  }) as CSSProperties;
