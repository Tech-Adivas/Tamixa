/** Abacus Speed Maths palette, motion and sound helpers (mobile `AbacusColors`, `abacusAnimate`, `abacusSfx`). */
import { useEffect, useState } from "react";
import { useReducedMotion } from "../../../kid/useReducedMotion";
import type { AbacusOp } from "../logic/questions";
import type { AbacusSettings } from "../logic/progress";
import { playTone, type AbacusTone } from "../sound";

/** The bright palette of Abacus Speed Maths (mobile `AbacusColors`). */
export const AbacusColors = {
  turquoise: "#2EC4B6",
  turquoiseDeep: "#16A394",
  sky: "#4CC9F0",
  skyDeep: "#2A9DCC",
  purple: "#7B61FF",
  purpleDeep: "#5B45D6",
  yellow: "#FFD166",
  orange: "#FF9F1C",
  orangeDeep: "#E2711D",
  green: "#0E9F6E",
  red: "#E5484D",
  locked: "#B7C0D1",
} as const;

export function opColor(op: AbacusOp): string {
  switch (op) {
    case "add":
      return AbacusColors.turquoise;
    case "sub":
      return AbacusColors.sky;
    case "mul":
      return AbacusColors.purple;
    case "div":
      return AbacusColors.orange;
  }
}

/** Bead and Pip motion: off when the player chose "Off" or the device asks for reduced motion. */
export function useAbacusAnimate(settings: AbacusSettings): boolean {
  const reduced = useReducedMotion();
  return settings.motion !== "off" && !reduced;
}

/** Big celebrations only in Full motion; Gentle keeps bead movement but calms the effects. */
export function useAbacusCelebrate(settings: AbacusSettings): boolean {
  const reduced = useReducedMotion();
  return settings.motion === "full" && !reduced;
}

export function abacusSfx(settings: AbacusSettings, tone: AbacusTone): void {
  if (settings.soundEffects) playTone(tone);
}

export const TURQUOISE_BUTTON = [AbacusColors.turquoise, AbacusColors.turquoiseDeep] as const;
export const PURPLE_BUTTON = [AbacusColors.purple, AbacusColors.purpleDeep] as const;
export const SKY_BUTTON = [AbacusColors.sky, AbacusColors.skyDeep] as const;

/** Ticks every [ms] while [active] (the Home hero's number demo). */
export function useCycle<T>(values: readonly T[], ms: number, active: boolean, still: T): T {
  const [i, setI] = useState(0);
  useEffect(() => {
    if (!active) return;
    setI(0);
    const id = window.setInterval(() => setI((x) => x + 1), ms);
    return () => window.clearInterval(id);
  }, [active, ms]);
  return active ? values[i % values.length] : still;
}
