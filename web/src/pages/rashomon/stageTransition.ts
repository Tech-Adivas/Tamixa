/**
 * How a story's picture changes on the stage, shared by every story player (rashomon.css, "st-"): each story keeps
 * one transition all the way through — a soft sweep, a magic circle or a fade out & in — and each change comes from
 * the next side in turn: left, right, top, bottom. The picture before stays underneath (for the fade it first fades
 * away towards that side) until the new one is in.
 */
import { useState } from "react";

export const STAGE_TRANSITIONS = ["sweep", "circle", "fade"] as const;
export type StageTransition = (typeof STAGE_TRANSITIONS)[number];
const SIDES = ["left", "right", "top", "bottom"] as const;

/** A story's one transition, from its id (the same story always gets the same one). */
export function transitionFor(key: string | number): StageTransition {
  let n = 0;
  for (const ch of String(key)) n = (n * 31 + ch.charCodeAt(0)) >>> 0;
  return STAGE_TRANSITIONS[n % STAGE_TRANSITIONS.length];
}

/**
 * Follows the picture being shown. `classFor` gives each stage picture its classes: the picture shown (coming in
 * with the story's transition from the next side), the one before it (underneath), or none (hidden); the first
 * picture simply shows. `before` is the picture before (for a stage that only draws the two).
 */
export function useStageTransition(
  shown: string | null | undefined,
  transition: StageTransition,
) {
  const now = shown ?? null;
  const [change, setChange] = useState<{
    now: string | null;
    before: string | null;
    count: number;
  }>({ now, before: null, count: 0 });
  if (change.now !== now)
    setChange({ now, before: change.now, count: change.count + 1 });
  const side = SIDES[(change.count - 1 + SIDES.length) % SIDES.length];
  const how = `st-${transition} st-from-${side}`;
  const classFor = (src: string | null | undefined): string | undefined => {
    if (!src) return undefined;
    if (src === now) return change.count > 0 ? `is-on st-in ${how}` : "is-on";
    if (src === change.before) return `is-on st-before ${how}`;
    return undefined;
  };
  return { classFor, before: change.before };
}
