/**
 * General Knowledge → World (web port of mobile `com.tamixa.world`): the child spins a globe, taps a
 * continent and reads its question-and-answer cards. Outlines and questions are the mobile app's bundled
 * files (`data/*.json`, loaded on demand); how far the child has read stays on this device.
 */
import { createStoredStore } from "../../kid/storage";

export type ContinentId = "asia" | "africa" | "europe" | "north_america" | "south_america" | "australia" | "antarctica";

export interface Continent {
  id: ContinentId;
  ta: string;
  en: string;
  /** Where the globe turns to when the continent is picked (degrees). */
  focusLon: number;
  focusLat: number;
  color: string;
}

export const CONTINENTS: Continent[] = [
  { id: "asia", ta: "ஆசியா", en: "Asia", focusLon: 88, focusLat: 32, color: "#f4a261" },
  { id: "africa", ta: "ஆப்பிரிக்கா", en: "Africa", focusLon: 20, focusLat: 3, color: "#e9c46a" },
  { id: "europe", ta: "ஐரோப்பா", en: "Europe", focusLon: 18, focusLat: 52, color: "#b388eb" },
  { id: "north_america", ta: "வட அமெரிக்கா", en: "North America", focusLon: -100, focusLat: 45, color: "#4cc9a6" },
  { id: "south_america", ta: "தென் அமெரிக்கா", en: "South America", focusLon: -60, focusLat: -16, color: "#7bd389" },
  { id: "australia", ta: "ஆஸ்திரேலியா", en: "Australia", focusLon: 134, focusLat: -25, color: "#ff8c69" },
  { id: "antarctica", ta: "அண்டார்டிகா", en: "Antarctica", focusLon: 0, focusLat: -78, color: "#e3f2fd" },
];

export function continentById(id: string | null | undefined): Continent | undefined {
  return CONTINENTS.find((c) => c.id === id);
}

/** Tamil / English text; the other app languages fall back to English (as on mobile). */
export interface WorldText {
  ta: string;
  en: string;
}

export type ContentLang = "ta" | "en";

export function resolve(text: WorldText, lang: ContentLang): string {
  return lang === "ta" ? text.ta : text.en;
}

export interface WorldQuestion {
  id: string;
  q: WorldText;
  options: WorldText[];
  /** Index of the right answer in `options`. */
  answer: number;
  explain: WorldText;
}

/** One continent's land as rings of [lon0, lat0, lon1, lat1, …] in degrees. */
export interface ContinentShape {
  continent: Continent;
  rings: number[][];
}

/* ---------------- Bundled data (loaded on demand so the globe is not in the main bundle) ---------------- */

let shapesPromise: Promise<ContinentShape[]> | null = null;
let questionsPromise: Promise<Record<string, WorldQuestion[]>> | null = null;

export function loadShapes(): Promise<ContinentShape[]> {
  shapesPromise ??= import("./data/continents.json")
    .then((m) => {
      const file = m.default as { continents?: { id: string; rings: number[][] }[] };
      return (file.continents ?? []).flatMap((e) => {
        const c = continentById(e.id);
        return c ? [{ continent: c, rings: e.rings }] : [];
      });
    })
    .catch((err: unknown) => {
      console.warn("World: could not read globe outlines", err);
      shapesPromise = null;
      return [];
    });
  return shapesPromise;
}

function loadAllQuestions(): Promise<Record<string, WorldQuestion[]>> {
  questionsPromise ??= import("./data/questions.json")
    .then((m) => (m.default as { continents?: Record<string, WorldQuestion[]> }).continents ?? {})
    .catch((err: unknown) => {
      console.warn("World: could not read questions", err);
      questionsPromise = null;
      return {};
    });
  return questionsPromise;
}

/** A continent's cards, keeping only well-formed questions (as mobile does). */
export async function loadQuestions(id: ContinentId): Promise<WorldQuestion[]> {
  const all = await loadAllQuestions();
  return validQuestions(all[id] ?? []);
}

export function validQuestions(list: WorldQuestion[]): WorldQuestion[] {
  return list.filter((q) => Array.isArray(q.options) && q.options.length >= 2 && q.answer >= 0 && q.answer < q.options.length);
}

export async function loadQuestionCounts(): Promise<Record<ContinentId, number>> {
  const all = await loadAllQuestions();
  return Object.fromEntries(CONTINENTS.map((c) => [c.id, validQuestions(all[c.id] ?? []).length])) as Record<ContinentId, number>;
}

/* ---------------- Progress: the furthest card read per continent ---------------- */

export type WorldProgress = Partial<Record<ContinentId, number>>;

export const worldProgress = createStoredStore<WorldProgress>("tamixa_world_progress", {});

/** Records that the child reached card `count` (1-based); going back never lowers it. */
export function saveRead(id: ContinentId, count: number): void {
  worldProgress.set((prev) => ((prev[id] ?? 0) >= count ? prev : { ...prev, [id]: count }));
}

/* ---------------- Globe maths (orthographic; port of mobile GlobeMath.kt) ---------------- */

const DEG = Math.PI / 180;

export interface GlobePoint {
  /** Unit-disc coordinates: x right, y up, both -1..1 inside the globe. */
  x: number;
  y: number;
  /** > 0 on the visible side. */
  z: number;
}

export function projectGlobe(lon: number, lat: number, lon0: number, lat0: number): GlobePoint {
  const la = lat * DEG;
  const dl = (lon - lon0) * DEG;
  const la0 = lat0 * DEG;
  const cl = Math.cos(la);
  return {
    x: cl * Math.sin(dl),
    y: Math.cos(la0) * Math.sin(la) - Math.sin(la0) * cl * Math.cos(dl),
    z: Math.sin(la0) * Math.sin(la) + Math.cos(la0) * cl * Math.cos(dl),
  };
}

/** The [lon, lat] under unit-disc point (x, y), or null outside the globe. Longitude in -180..180. */
export function unprojectGlobe(x: number, y: number, lon0: number, lat0: number): [number, number] | null {
  const rho = Math.sqrt(x * x + y * y);
  if (rho > 1) return null;
  if (rho < 1e-6) return [wrapLon(lon0), lat0];
  const c = Math.asin(Math.min(1, rho));
  const la0 = lat0 * DEG;
  const lat = Math.asin(Math.max(-1, Math.min(1, Math.cos(c) * Math.sin(la0) + (y * Math.sin(c) * Math.cos(la0)) / rho)));
  const lon = lon0 * DEG + Math.atan2(x * Math.sin(c), rho * Math.cos(c) * Math.cos(la0) - y * Math.sin(c) * Math.sin(la0));
  return [wrapLon(lon / DEG), lat / DEG];
}

/** Longitude folded into -180..180. */
export function wrapLon(lon: number): number {
  let v = ((lon + 180) % 360 + 360) % 360 - 180;
  if (v === -180) v = 180;
  return v;
}

/** Shortest signed turn (degrees, -180..180) from longitude `from` to `to`. */
export function lonDelta(from: number, to: number): number {
  return wrapLon(to - from);
}

/** Even-odd point-in-polygon for a ring of (lon, lat) pairs. */
export function ringContains(ring: number[], lon: number, lat: number): boolean {
  const n = ring.length / 2;
  let inside = false;
  for (let i = 0, j = n - 1; i < n; j = i++) {
    const xi = ring[2 * i];
    const yi = ring[2 * i + 1];
    const xj = ring[2 * j];
    const yj = ring[2 * j + 1];
    if (yi > lat !== yj > lat && lon < ((xj - xi) * (lat - yi)) / (yj - yi) + xi) inside = !inside;
  }
  return inside;
}

export function continentAt(shapes: ContinentShape[], lon: number, lat: number): Continent | null {
  return shapes.find((s) => s.rings.some((r) => ringContains(r, lon, lat)))?.continent ?? null;
}

/** The continent under a tap, forgiving for small fingers: if the spot is sea, the nearest land within `reach`. */
export function continentNearTap(shapes: ContinentShape[], x: number, y: number, lon0: number, lat0: number, reach = 0.1): Continent | null {
  const at = (px: number, py: number) => {
    const ll = unprojectGlobe(px, py, lon0, lat0);
    return ll ? continentAt(shapes, ll[0], ll[1]) : null;
  };
  const exact = at(x, y);
  if (exact) return exact;
  for (let step = 1; step <= 3; step++) {
    const d = (reach * step) / 3;
    for (let k = 0; k < 8; k++) {
      const a = (k * Math.PI) / 4;
      const hit = at(x + d * Math.cos(a), y + d * Math.sin(a));
      if (hit) return hit;
    }
  }
  return null;
}
