/**
 * Small seeded PRNG (mulberry32) so a Rhymes Catcher session's blanks are reproducible from its seed — the role of
 * Kotlin's `Random(seed)` on mobile. (Exact sequences differ from mobile; only determinism per seed matters.)
 */
export type Rng = () => number;

export function seededRandom(seed: number): Rng {
  let a = seed >>> 0;
  return () => {
    a = (a + 0x6d2b79f5) >>> 0;
    let t = a;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

/** Fisher–Yates shuffle into a new array. */
export function shuffled<T>(items: readonly T[], rng: Rng = Math.random): T[] {
  const out = [...items];
  for (let i = out.length - 1; i > 0; i--) {
    const j = Math.floor(rng() * (i + 1));
    [out[i], out[j]] = [out[j], out[i]];
  }
  return out;
}

/** A fresh random 32-bit seed (mobile `Random.nextInt()`). */
export function newSeed(): number {
  return (Math.random() * 0x1_0000_0000) | 0;
}
