/** Seeded 2D simplex noise (after Stefan Gustavson's public-domain reference) plus fractal helpers. */

const GRAD = [
  [1, 1], [-1, 1], [1, -1], [-1, -1],
  [1, 0], [-1, 0], [0, 1], [0, -1],
];

export function createNoise2D(seed = 1) {
  const perm = new Uint8Array(512);
  const p = new Uint8Array(256);
  for (let i = 0; i < 256; i++) p[i] = i;
  let s = seed >>> 0 || 1;
  for (let i = 255; i > 0; i--) {
    s = (s * 1664525 + 1013904223) >>> 0;
    const j = s % (i + 1);
    [p[i], p[j]] = [p[j], p[i]];
  }
  for (let i = 0; i < 512; i++) perm[i] = p[i & 255];

  const F2 = 0.5 * (Math.sqrt(3) - 1);
  const G2 = (3 - Math.sqrt(3)) / 6;

  return (xin: number, yin: number): number => {
    const sk = (xin + yin) * F2;
    const i = Math.floor(xin + sk);
    const j = Math.floor(yin + sk);
    const t = (i + j) * G2;
    const x0 = xin - (i - t);
    const y0 = yin - (j - t);
    const i1 = x0 > y0 ? 1 : 0;
    const j1 = x0 > y0 ? 0 : 1;
    const x1 = x0 - i1 + G2;
    const y1 = y0 - j1 + G2;
    const x2 = x0 - 1 + 2 * G2;
    const y2 = y0 - 1 + 2 * G2;
    const ii = i & 255;
    const jj = j & 255;
    let n = 0;
    for (const [dx, dy, gi] of [
      [x0, y0, perm[ii + perm[jj]] % 8],
      [x1, y1, perm[ii + i1 + perm[jj + j1]] % 8],
      [x2, y2, perm[ii + 1 + perm[jj + 1]] % 8],
    ] as const) {
      const tt = 0.5 - dx * dx - dy * dy;
      if (tt > 0) {
        const g = GRAD[gi];
        n += tt * tt * tt * tt * (g[0] * dx + g[1] * dy);
      }
    }
    return 70 * n; // roughly -1..1
  };
}

/** Fractal Brownian motion: smooth rolling detail. */
export function fbm(noise: (x: number, y: number) => number, x: number, y: number, octaves = 5) {
  let sum = 0;
  let amp = 0.5;
  let freq = 1;
  for (let o = 0; o < octaves; o++) {
    sum += amp * noise(x * freq, y * freq);
    amp *= 0.5;
    freq *= 2;
  }
  return sum;
}

/** Ridged multifractal: sharp crests and gullies for rocky mountains. */
export function ridged(noise: (x: number, y: number) => number, x: number, y: number, octaves = 5) {
  let sum = 0;
  let amp = 0.5;
  let freq = 1;
  let weight = 1;
  for (let o = 0; o < octaves; o++) {
    let n = 1 - Math.abs(noise(x * freq, y * freq));
    n *= n * weight;
    weight = Math.min(1, n * 2);
    sum += n * amp;
    amp *= 0.5;
    freq *= 2;
  }
  return sum;
}
