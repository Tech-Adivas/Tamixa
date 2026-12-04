/**
 * Abacus Speed Maths paths (web counterparts of mobile `Screen.Abacus*` routes) and navigation helpers, including
 * mobile's `openAbacusLevel`: a level first shows any lesson the player has not seen yet.
 */
import { useCallback } from "react";
import { useNavigate } from "react-router-dom";
import { AbacusPaths } from "./paths";
import { AbacusTutorials } from "./logic/progress";
import { abacusStore } from "./logic/store";
import { setupRoute, type AbacusSetup } from "./format";

export { AbacusPaths };

/** The play route of a setup. */
export function playPath(setup: AbacusSetup): string {
  const [m, a] = setupRoute(setup);
  return AbacusPaths.play(m, a);
}

/** True when the browser history has an in-app entry to go back to (react-router keeps an index in history.state). */
function canGoBack(): boolean {
  const idx = (window.history.state as { idx?: number } | null)?.idx;
  return typeof idx === "number" && idx > 0;
}

/** Back like mobile `popBackStack`; on a deep link (no in-app history) goes to [fallback] instead of leaving the app. */
export function useBack(fallback: string): () => void {
  const navigate = useNavigate();
  return useCallback(() => {
    if (canGoBack()) navigate(-1);
    else navigate(fallback, { replace: true });
  }, [navigate, fallback]);
}

/** Opens a level, first showing any lesson the player has not seen yet (basics, then the operation's). */
export function useOpenLevel(): (level: number, replaceCurrent?: boolean) => void {
  const navigate = useNavigate();
  return useCallback(
    (level: number, replaceCurrent = false) => {
      const tutorial = AbacusTutorials.requiredBefore(level, abacusStore.get().tutorialsSeen);
      const route = tutorial != null ? AbacusPaths.tutorial(tutorial, level) : AbacusPaths.play("level", `${level}`);
      navigate(route, { replace: replaceCurrent });
    },
    [navigate],
  );
}
