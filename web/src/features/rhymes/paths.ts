/** Sub-paths of the rhymes feature (bases come from `KidPaths`). */
import { KidPaths } from "../../kid/paths";

export const rhymePaths = {
  /** Plain listening: the rhyme player. */
  player: (id: number | string) => `${KidPaths.rhymes}/play/${id}`,
  /** One Rhymes Catcher session for an existing rhyme id. */
  session: (id: number | string) => `${KidPaths.rhymeCatcher}/${id}`,
};

/** Positive integer rhyme id from a route param, or null. */
export function parseRhymeId(raw: string | undefined): number | null {
  if (!raw || !/^\d+$/.test(raw)) return null;
  const id = Number(raw);
  return Number.isSafeInteger(id) && id > 0 ? id : null;
}
