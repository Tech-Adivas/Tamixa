/** Tangram palette — mobile `TangramArt.kt` piece colours and `TangramDifficulty.gradient()`. */
import { CONFETTI_COLORS } from "../shared/PuzzleUi";
import type { Vec2 } from "./geometry";
import type { TangramDifficulty, TangramLevel } from "./model";

/** Bright piece colours, one per piece id (sky, orange, pink, navy, yellow, mint, coral). */
export const TANGRAM_PIECE_COLORS: readonly string[] = CONFETTI_COLORS;

export const DIFFICULTY_GRADIENT: Record<TangramDifficulty, readonly [string, string]> = {
  Easy: ["#2D5A5A", "#7ED9C4"],
  Beginner: ["#3B82F6", "#2D5A5A"],
  Intermediate: ["#7C3AED", "#3B82F6"],
  Advanced: ["#FF8A3D", "#C4625A"],
  Master: ["#7C3AED", "#C4625A"],
};

/** `Color.lighten` / `Color.darken` for a #RRGGBB colour. */
export function shade(hex: string, f: number): string {
  const n = Number.parseInt(hex.slice(1), 16);
  const ch = (shift: number) => {
    const c = (n >> shift) & 0xff;
    return Math.round(f >= 0 ? c + (255 - c) * f : c * (1 + f));
  };
  return `rgb(${ch(16)}, ${ch(8)}, ${ch(0)})`;
}

/** SVG "points" attribute. */
export const pointsAttr = (pts: readonly Vec2[]): string => pts.map((p) => `${p.x.toFixed(2)},${p.y.toFixed(2)}`).join(" ");

/** Level polygons in a viewBox of level width × height with y flipped (puzzle units are y-up). */
export function thumbnailPolygons(level: TangramLevel): string[] {
  return level.slots.map((s) => pointsAttr(s.polygon.map((v) => ({ x: v.x, y: level.height - v.y }))));
}
