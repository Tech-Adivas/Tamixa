import type { GameLevelResult } from "../../kid/rewards";

export interface LevelSummary {
  completed: number;
  stars: number;
}

/** Levels completed (at least one completion) and total best stars of one game. */
export function summarizeLevels(results: readonly GameLevelResult[]): LevelSummary {
  return results.reduce<LevelSummary>(
    (acc, r) => ({
      completed: acc.completed + (r.completions > 0 || r.bestStars > 0 ? 1 : 0),
      stars: acc.stars + Math.max(0, r.bestStars),
    }),
    { completed: 0, stars: 0 },
  );
}
