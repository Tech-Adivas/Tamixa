/**
 * Basic local photo checks before anything is saved (mobile `CraftPhotoQualityChecker`). Thresholds are deliberately
 * lenient ("when uncertain, accept"): only an obviously unusable photo is sent back.
 */

/** A small grayscale copy of a photo (0–255 per pixel, row-major). */
export interface LumaImage {
  width: number;
  height: number;
  pixels: ArrayLike<number>;
}

export type PhotoQuality = "Ok" | "Invalid" | "TooDark" | "Blurry" | "NothingVisible";

const MIN_SIDE = 48;
const DARK_MEAN = 35;
/** Nearly the same brightness everywhere: a blank wall, a covered lens. */
const FLAT_STD_DEV = 10;
/** Variance of the Laplacian; very low means no sharp edges anywhere. */
const BLUR_VARIANCE = 12;
/** Longest side of the luma copy (mobile decodes at 256). */
export const LUMA_MAX_SIDE = 256;

export function checkPhotoQuality(image: LumaImage | null): PhotoQuality {
  if (!image || image.width < MIN_SIDE || image.height < MIN_SIDE || image.pixels.length !== image.width * image.height) return "Invalid";
  const px = image.pixels;
  let sum = 0;
  for (let i = 0; i < px.length; i++) sum += px[i];
  const mean = sum / px.length;
  if (mean < DARK_MEAN) return "TooDark";
  let sq = 0;
  for (let i = 0; i < px.length; i++) sq += (px[i] - mean) * (px[i] - mean);
  if (Math.sqrt(sq / px.length) < FLAT_STD_DEV) return "NothingVisible";
  if (laplacianVariance(image) < BLUR_VARIANCE) return "Blurry";
  return "Ok";
}

export function laplacianVariance(image: LumaImage): number {
  const { width: w, height: h, pixels: p } = image;
  let sum = 0;
  let sumSq = 0;
  let n = 0;
  for (let y = 1; y < h - 1; y++) {
    for (let x = 1; x < w - 1; x++) {
      const v = p[y * w + x - 1] + p[y * w + x + 1] + p[(y - 1) * w + x] + p[(y + 1) * w + x] - 4 * p[y * w + x];
      sum += v;
      sumSq += v * v;
      n++;
    }
  }
  if (n === 0) return 0;
  const m = sum / n;
  return sumSq / n - m * m;
}

/** RGBA pixels → luma (BT.601), as the platform decoders do. */
export function rgbaToLuma(rgba: ArrayLike<number>, width: number, height: number): LumaImage {
  const pixels = new Uint8ClampedArray(width * height);
  for (let i = 0, j = 0; j < pixels.length; i += 4, j++) pixels[j] = Math.round(0.299 * rgba[i] + 0.587 * rgba[i + 1] + 0.114 * rgba[i + 2]);
  return { width, height, pixels };
}

/** Size that fits [w]×[h] inside [maxSide] (never upscales). */
export function fitWithin(w: number, h: number, maxSide: number): { width: number; height: number } {
  const longest = Math.max(w, h);
  if (longest <= maxSide || longest === 0) return { width: w, height: h };
  const k = maxSide / longest;
  return { width: Math.max(1, Math.round(w * k)), height: Math.max(1, Math.round(h * k)) };
}
