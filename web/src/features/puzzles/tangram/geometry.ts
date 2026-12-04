/**
 * Exact-enough polygon maths for Tangram — port of mobile `TangramGeometry.kt`. All pieces are convex, so overlap and
 * coverage use convex–convex clipping (Sutherland–Hodgman) and real areas, never bounding boxes.
 * Points are in puzzle units (small-triangle leg = 1, y up).
 */

export interface Vec2 {
  readonly x: number;
  readonly y: number;
}

export const vec = (x: number, y: number): Vec2 => ({ x, y });
export const add = (a: Vec2, b: Vec2): Vec2 => ({ x: a.x + b.x, y: a.y + b.y });
export const sub = (a: Vec2, b: Vec2): Vec2 => ({ x: a.x - b.x, y: a.y - b.y });
export const scale = (a: Vec2, s: number): Vec2 => ({ x: a.x * s, y: a.y * s });
export const length = (a: Vec2): number => Math.sqrt(a.x * a.x + a.y * a.y);

export const floorMod8 = (v: number): number => ((v % 8) + 8) % 8;

/** Rotated counter-clockwise by [steps] × 45° around the origin. */
export function rotated(v: Vec2, steps: number): Vec2 {
  const a = (floorMod8(steps) * Math.PI) / 4;
  const c = Math.cos(a);
  const s = Math.sin(a);
  return { x: v.x * c - v.y * s, y: v.x * s + v.y * c };
}

/** Areas below this are "touching only" (shared edge / corner), not overlapping. */
export const AREA_EPSILON = 1e-4;
const EDGE_EPSILON = 1e-9;

export function signedArea(poly: readonly Vec2[]): number {
  let s = 0;
  for (let i = 0; i < poly.length; i++) {
    const a = poly[i];
    const b = poly[(i + 1) % poly.length];
    s += a.x * b.y - b.x * a.y;
  }
  return s / 2;
}

export const area = (poly: readonly Vec2[]): number => Math.abs(signedArea(poly));

export function centroid(poly: readonly Vec2[]): Vec2 {
  const a = signedArea(poly);
  if (Math.abs(a) < EDGE_EPSILON) {
    return { x: poly.reduce((s, p) => s + p.x, 0) / poly.length, y: poly.reduce((s, p) => s + p.y, 0) / poly.length };
  }
  let cx = 0;
  let cy = 0;
  for (let i = 0; i < poly.length; i++) {
    const p = poly[i];
    const q = poly[(i + 1) % poly.length];
    const f = p.x * q.y - q.x * p.y;
    cx += (p.x + q.x) * f;
    cy += (p.y + q.y) * f;
  }
  return { x: cx / (6 * a), y: cy / (6 * a) };
}

export const counterClockwise = (poly: readonly Vec2[]): Vec2[] => (signedArea(poly) < 0 ? poly.slice().reverse() : poly.slice());

const side = (a: Vec2, b: Vec2, p: Vec2): number => (b.x - a.x) * (p.y - a.y) - (b.y - a.y) * (p.x - a.x);

function lineIntersection(p1: Vec2, p2: Vec2, a: Vec2, b: Vec2): Vec2 {
  const d1 = side(a, b, p1);
  const d2 = side(a, b, p2);
  const t = d1 / (d1 - d2);
  return { x: p1.x + (p2.x - p1.x) * t, y: p1.y + (p2.y - p1.y) * t };
}

/** Intersection polygon of two convex polygons (either winding). Empty when they do not overlap. */
export function clipConvex(subject: readonly Vec2[], clipper: readonly Vec2[]): Vec2[] {
  let output = counterClockwise(subject);
  const clip = counterClockwise(clipper);
  for (let i = 0; i < clip.length; i++) {
    if (output.length === 0) return output;
    const a = clip[i];
    const b = clip[(i + 1) % clip.length];
    const input = output;
    output = [];
    for (let j = 0; j < input.length; j++) {
      const cur = input[j];
      const prev = input[(j + input.length - 1) % input.length];
      const curIn = side(a, b, cur) >= -EDGE_EPSILON;
      const prevIn = side(a, b, prev) >= -EDGE_EPSILON;
      if (curIn) {
        if (!prevIn) output.push(lineIntersection(prev, cur, a, b));
        output.push(cur);
      } else if (prevIn) {
        output.push(lineIntersection(prev, cur, a, b));
      }
    }
  }
  return output;
}

export function convexIntersectionArea(a: readonly Vec2[], b: readonly Vec2[]): number {
  const clipped = clipConvex(a, b);
  return clipped.length < 3 ? 0 : area(clipped);
}

/** True when the two convex polygons share interior (touching edges or corners does not count). */
export const overlaps = (a: readonly Vec2[], b: readonly Vec2[]): boolean => convexIntersectionArea(a, b) > AREA_EPSILON;

export function pointInPolygon(p: Vec2, poly: readonly Vec2[]): boolean {
  let inside = false;
  let j = poly.length - 1;
  for (let i = 0; i < poly.length; i++) {
    const pi = poly[i];
    const pj = poly[j];
    if (pi.y > p.y !== pj.y > p.y) {
      const xCross = pj.x + ((p.y - pj.y) * (pi.x - pj.x)) / (pi.y - pj.y);
      if (p.x < xCross) inside = !inside;
    }
    j = i;
  }
  return inside;
}

/** Same vertices (any order) within [tolerance]. */
export function sameVertexSet(a: readonly Vec2[], b: readonly Vec2[], tolerance = 1e-6): boolean {
  if (a.length !== b.length) return false;
  return a.every((p) => b.some((q) => length(sub(q, p)) <= tolerance)) && b.every((p) => a.some((q) => length(sub(q, p)) <= tolerance));
}
