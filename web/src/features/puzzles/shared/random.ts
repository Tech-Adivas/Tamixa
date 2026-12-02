/**
 * Kotlin-compatible randomness for the puzzle games. Word Detective puzzles are deterministic per
 * (category, language, level, round) on mobile (`kotlin.random.Random(seed)` = XorWow), so this is an exact port of
 * Kotlin's `XorWowRandom`, `Random.nextInt(until)`, `MutableList.shuffle(random)` and Java's `String.hashCode()`:
 * the web builds the very same grids as the app.
 */

export interface Rng {
  /** Uniform in [0, until). `until` must be > 0. */
  nextInt(until: number): number;
}

/** Port of `kotlin.random.XorWowRandom` (32-bit integer arithmetic). */
export class XorWowRandom implements Rng {
  private x: number;
  private y: number;
  private z: number;
  private w: number;
  private v: number;
  private addend: number;

  constructor(seed1: number, seed2: number) {
    this.x = seed1 | 0;
    this.y = seed2 | 0;
    this.z = 0;
    this.w = 0;
    this.v = ~seed1 | 0;
    this.addend = ((seed1 << 10) ^ (seed2 >>> 4)) | 0;
    if ((this.x | this.y | this.z | this.w | this.v) === 0) throw new Error("Initial state must have at least one non-zero element.");
    // Kotlin discards the first 64 values (some trivial seeds start with zeroes in the upper bits).
    for (let i = 0; i < 64; i++) this.nextRawInt();
  }

  nextRawInt(): number {
    let t = this.x;
    t = t ^ (t >>> 2);
    this.x = this.y;
    this.y = this.z;
    this.z = this.w;
    const v0 = this.v;
    this.w = v0;
    t = (t ^ (t << 1)) ^ v0 ^ (v0 << 4);
    this.v = t | 0;
    this.addend = (this.addend + 362437) | 0;
    return (t + this.addend) | 0;
  }

  private nextBits(bitCount: number): number {
    // Int.takeUpperBits: ushr(32 - bitCount) and (-bitCount shr 31). JS shifts mask the count like the JVM does.
    return (this.nextRawInt() >>> (32 - bitCount)) & (-bitCount >> 31);
  }

  nextInt(until: number): number {
    const n = until | 0;
    if (n <= 0) throw new Error(`bound must be positive: ${until}`);
    if ((n & -n) === n) return this.nextBits(31 - Math.clz32(n));
    let bits: number;
    let v: number;
    do {
      bits = this.nextRawInt() >>> 1;
      v = bits % n;
    } while (((bits - v + (n - 1)) | 0) < 0);
    return v;
  }
}

/** `kotlin.random.Random(seed: Int)`. */
export function kotlinRandom(seed: number): XorWowRandom {
  const s = seed | 0;
  return new XorWowRandom(s, s >> 31);
}

/** Non-deterministic source (mobile `Random.Default`). */
export const defaultRandom: Rng = {
  nextInt(until: number) {
    if (until <= 0) throw new Error(`bound must be positive: ${until}`);
    return Math.floor(Math.random() * until);
  },
};

/** Kotlin `Iterable.shuffled(random)` (Fisher–Yates from the end, same call order as Kotlin). */
export function shuffled<T>(items: readonly T[], random: Rng): T[] {
  const out = items.slice();
  for (let i = out.length - 1; i >= 1; i--) {
    const j = random.nextInt(i + 1);
    const tmp = out[i];
    out[i] = out[j];
    out[j] = tmp;
  }
  return out;
}

/** Kotlin `List.randomOrNull(random)`. */
export function randomOrNull<T>(items: readonly T[], random: Rng): T | null {
  return items.length === 0 ? null : items[random.nextInt(items.length)];
}

/** Java / Kotlin `String.hashCode()` over UTF-16 code units. */
export function javaHashCode(s: string): number {
  let h = 0;
  for (let i = 0; i < s.length; i++) h = (Math.imul(h, 31) + s.charCodeAt(i)) | 0;
  return h;
}
