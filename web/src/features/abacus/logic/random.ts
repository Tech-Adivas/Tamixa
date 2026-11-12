/**
 * Bit-exact port of Kotlin's `kotlin.random.Random(seed)` (the XorWow generator) and the helpers the abacus game
 * uses (`nextInt(from, until)`, `shuffled`). Using the same generator means a seeded question list (the Daily
 * Abacus Challenge, Time Attack / Endless runs) is the same on the web as in the mobile app.
 */
export class KotlinRandom {
  private x: number;
  private y: number;
  private z: number;
  private w: number;
  private v: number;
  private addend: number;

  /** Kotlin `XorWowRandom(seed1, seed2)`. */
  constructor(seed1: number, seed2: number) {
    this.x = seed1 | 0;
    this.y = seed2 | 0;
    this.z = 0;
    this.w = 0;
    this.v = ~seed1;
    this.addend = ((seed1 << 10) ^ (seed2 >>> 4)) | 0;
    if ((this.x | this.y | this.z | this.w | this.v) === 0) throw new Error("Initial state must have at least one non-zero element.");
    for (let i = 0; i < 64; i++) this.nextInt();
  }

  /** Kotlin `Random(seed: Int)`. */
  static ofInt(seed: number): KotlinRandom {
    const s = seed | 0;
    return new KotlinRandom(s, s >> 31);
  }

  /** Kotlin `Random(seed: Long)`. */
  static ofLong(seed: bigint): KotlinRandom {
    const s = BigInt.asIntN(64, seed);
    return new KotlinRandom(Number(BigInt.asIntN(32, s)), Number(BigInt.asIntN(32, s >> 32n)));
  }

  /** A generator with a random seed (Kotlin `Random.Default` for unseeded runs). */
  static unseeded(): KotlinRandom {
    return KotlinRandom.ofLong(BigInt(randomSeed()));
  }

  nextInt(): number {
    let t = this.x;
    t = t ^ (t >>> 2);
    this.x = this.y;
    this.y = this.z;
    this.z = this.w;
    const v0 = this.v;
    this.w = v0;
    t = t ^ (t << 1) ^ v0 ^ (v0 << 4);
    this.v = t | 0;
    this.addend = (this.addend + 362437) | 0;
    return (t + this.addend) | 0;
  }

  nextBits(bitCount: number): number {
    return (this.nextInt() >>> (32 - bitCount)) & (-bitCount >> 31);
  }

  /** Kotlin `nextInt(from, until)`: from ≤ result < until. */
  nextIntRange(from: number, until: number): number {
    if (!(until > from)) throw new Error(`Random range is empty: [${from}, ${until}).`);
    const n = (until - from) | 0;
    if (n > 0 || n === -2147483648) {
      let rnd: number;
      if ((n & -n) === n) {
        rnd = this.nextBits(31 - Math.clz32(n));
      } else {
        let bits: number;
        let v: number;
        do {
          bits = this.nextInt() >>> 1;
          v = bits % n;
        } while (((bits - v + (n - 1)) | 0) < 0);
        rnd = v;
      }
      return (from + rnd) | 0;
    }
    for (;;) {
      const rnd = this.nextInt();
      if (rnd >= from && rnd < until) return rnd;
    }
  }

  /** Kotlin `nextInt(until)`. */
  nextIntUntil(until: number): number {
    return this.nextIntRange(0, until);
  }
}

/** Kotlin `List.shuffled(random)` (Fisher–Yates from the end, same draws as `MutableList.shuffle`). */
export function shuffled<T>(list: readonly T[], random: KotlinRandom): T[] {
  const out = [...list];
  for (let i = out.length - 1; i >= 1; i--) {
    const j = random.nextIntUntil(i + 1);
    const tmp = out[i];
    out[i] = out[j];
    out[j] = tmp;
  }
  return out;
}

/** A random non-negative safe integer seed for open-ended runs. */
export function randomSeed(): number {
  return Math.floor(Math.random() * Number.MAX_SAFE_INTEGER);
}

/** Kotlin `Int.mod(n)`: always non-negative. */
export function mod(a: number, n: number): number {
  return ((a % n) + n) % n;
}
