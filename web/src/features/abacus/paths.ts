/**
 * Abacus Speed Maths paths — web counterparts of mobile `Screen.Abacus*` routes, all under `KidPaths.abacus`.
 * Kept free of game logic so the route table can import it without loading the game.
 */
import { KidPaths } from "../../kid/paths";

const base = KidPaths.abacus;

export const AbacusPaths = {
  home: base,
  howTo: `${base}/how-to-play`,
  learn: `${base}/learn`,
  /** `next` = the level to open after the lesson (mobile `tutorial/{topic}/{next}`). */
  tutorial: (topic: string, next = 0) => `${base}/tutorial/${encodeURIComponent(topic)}${next > 0 ? `?next=${next}` : ""}`,
  levels: `${base}/levels`,
  modes: `${base}/modes`,
  daily: `${base}/daily`,
  progress: `${base}/progress`,
  settings: `${base}/settings`,
  play: (mode: string, arg: string) => `${base}/play/${encodeURIComponent(mode)}/${encodeURIComponent(arg)}`,
  /** Route patterns for react-router. */
  patterns: {
    tutorial: `${base}/tutorial/:topic`,
    play: `${base}/play/:mode/:arg`,
  },
} as const;
