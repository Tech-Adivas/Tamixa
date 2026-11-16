/** Shared timing for the hero storybook: intro (cover opening) then a seamless page-turn loop. */

export const PAGES = 6;
export const INTERVAL = 2.4;
export const FLIP = 1.5;
export const PERIOD = PAGES * INTERVAL;
export const HALF = PERIOD / 2;
export const INTRO_START = 0.4;
export const INTRO_LEN = 2.2;
export const LOOP_START = INTRO_START + INTRO_LEN + 0.3;
/** Frozen moment used when motion is paused: book open, one page mid-turn. */
export const STILL_TIME = LOOP_START + 0.8;

export const ease = (x: number) => (x < 0.5 ? 4 * x * x * x : 1 - Math.pow(-2 * x + 2, 3) / 2);
const clamp01 = (x: number) => Math.min(1, Math.max(0, x));

export function introProgress(t: number) {
  return ease(clamp01((t - INTRO_START) / INTRO_LEN));
}

/** Where page i sits at loop time t: angle (0 = right, PI = left) and height above the stack. */
export function pageState(i: number, t: number) {
  const phase = (((t + i * INTERVAL) % PERIOD) + PERIOD) % PERIOD;
  if (phase < FLIP) return { theta: Math.PI * ease(phase / FLIP), lift: 0.026 };
  if (phase < HALF) return { theta: Math.PI, lift: 0.003 + 0.02 * (1 - (phase - FLIP) / (HALF - FLIP)) };
  return { theta: 0, lift: 0.003 + 0.02 * ((phase - HALF) / HALF) };
}
