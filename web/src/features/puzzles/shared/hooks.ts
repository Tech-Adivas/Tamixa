/** Navigation and server-progress hooks shared by the puzzle games. */
import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { getLevelResults } from "../../../kid/rewards";

/**
 * Back like mobile `popBackStack()`: one step back in the history when the screen was opened from inside the app,
 * otherwise (deep link / refresh) to [fallback].
 */
export function useGoBack(fallback: string): () => void {
  const navigate = useNavigate();
  return useCallback(() => {
    const idx = (window.history.state as { idx?: number } | null)?.idx ?? 0;
    if (idx > 0) navigate(-1);
    else navigate(fallback, { replace: true });
  }, [navigate, fallback]);
}

/**
 * Best stars per level key the shared reward service knows for [game] (results of the family's other devices).
 * Empty until loaded or when offline — the local progress is always shown.
 */
export function useServerLevelStars(game: string): ReadonlyMap<string, number> {
  const [map, setMap] = useState<ReadonlyMap<string, number>>(() => new Map());
  useEffect(() => {
    let alive = true;
    void getLevelResults(game).then((list) => {
      if (!alive) return;
      setMap(new Map(list.map((r) => [r.levelKey, r.bestStars])));
    });
    return () => {
      alive = false;
    };
  }, [game]);
  return map;
}

/** "level-<n>" keys (Tangram, Memory Match) → level number → best stars. */
export function levelNumberStars(map: ReadonlyMap<string, number>): Map<number, number> {
  const out = new Map<number, number>();
  for (const [key, stars] of map) {
    const m = /^level-(\d+)$/.exec(key);
    if (m) out.set(Number(m[1]), stars);
  }
  return out;
}
