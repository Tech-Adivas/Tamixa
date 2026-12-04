/** Memory Match palette — mobile `MemoryColors`. */
import { MEMORY_THEME_LIST, type MemoryStageName, type MemoryTheme } from "./levels";

/** Soft face tints, one per theme, so each level has its own look (mobile `MemoryColors.faceTint`). */
const FACE_TINTS = ["#FFE3EC", "#FFF0D6", "#E3F4FF", "#E6F8E0", "#F1E6FF", "#FFE8DC", "#E0F7F4", "#FFF7CF"];

export function faceTint(theme: MemoryTheme): string {
  const ordinal = Math.max(0, MEMORY_THEME_LIST.findIndex((t) => t.name === theme.name));
  return FACE_TINTS[ordinal % FACE_TINTS.length];
}

/** `Color.darken(f)` for a #RRGGBB colour. */
export function darken(hex: string, f: number): string {
  const n = Number.parseInt(hex.slice(1), 16);
  const ch = (shift: number) => Math.round(((n >> shift) & 0xff) * (1 - f));
  return `rgb(${ch(16)}, ${ch(8)}, ${ch(0)})`;
}

/** Stage colours of the level grid (same pairs as the Categories tiles; mobile `MemoryColors.stageGradient`). */
export const STAGE_GRADIENT: Record<MemoryStageName, readonly [string, string]> = {
  Starter: ["#2D5A5A", "#7ED9C4"],
  Explorer: ["#3B82F6", "#2D5A5A"],
  Champion: ["#7C3AED", "#3B82F6"],
  Master: ["#C4625A", "#FF8A3D"],
};
