/** Word Detective URLs (under KidPaths.wordDetective). The home keeps its step in the query so Back / "choose another world" restore it. */
import { KidPaths } from "../../../kid/paths";
import type { DetectiveLanguage, DetectiveMode } from "./model";

export type HomeStep = "home" | "language" | "mode" | "world" | "levels" | "album" | "progress";

export const WD_GAME_ROUTE = `${KidPaths.wordDetective}/play/:lang/:mode/:category/:level`;

export function detectiveHomeUrl(state: { step?: HomeStep; lang?: DetectiveLanguage | null; mode?: DetectiveMode; category?: string | null } = {}): string {
  const q = new URLSearchParams();
  if (state.step && state.step !== "home") q.set("step", state.step);
  if (state.lang) q.set("lang", state.lang);
  if (state.mode) q.set("mode", state.mode);
  if (state.category) q.set("category", state.category);
  const s = q.toString();
  return s ? `${KidPaths.wordDetective}?${s}` : KidPaths.wordDetective;
}

export const detectiveGameUrl = (lang: DetectiveLanguage, mode: DetectiveMode, categoryId: string, level: number): string =>
  `${KidPaths.wordDetective}/play/${lang}/${mode}/${encodeURIComponent(categoryId)}/${level}`;
