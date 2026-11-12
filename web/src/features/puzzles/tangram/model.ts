/** Tangram pieces, poses and levels — port of mobile `TangramModel.kt`. */
import { add, area, centroid, counterClockwise, length, rotated, sameVertexSet, sub, type Vec2 } from "./geometry";
import { TANGRAM_LEVEL_SPECS, type TangramLevelSpec } from "./levelData";

/** Stage of the level ladder, in order; also sets how many hint steps the child may use. */
export type TangramDifficulty = "Easy" | "Beginner" | "Intermediate" | "Advanced" | "Master";
export const TANGRAM_DIFFICULTIES: readonly TangramDifficulty[] = ["Easy", "Beginner", "Intermediate", "Advanced", "Master"];
export const MAX_HINT_STEPS: Record<TangramDifficulty, number> = { Easy: 12, Beginner: 10, Intermediate: 8, Advanced: 6, Master: 4 };

export type PieceCode = "L" | "M" | "S" | "Q" | "P";

export interface TangramPieceType {
  readonly code: PieceCode;
  readonly name: string;
  /** Vertices relative to the piece centroid (rotation / flip happen around the centroid). */
  readonly centeredVertices: readonly Vec2[];
  readonly area: number;
  /** Distance from the centroid to the farthest vertex. */
  readonly radius: number;
}

/** Rotation in 45° steps (0..7), mirror flag, and centroid position. */
export interface TangramPose {
  readonly rotation: number;
  readonly flipped: boolean;
  readonly center: Vec2;
}

function pieceType(code: PieceCode, name: string, base: Vec2[]): TangramPieceType {
  const c = centroid(base);
  const centeredVertices = base.map((v) => sub(v, c));
  return { code, name, centeredVertices, area: area(base), radius: Math.max(...centeredVertices.map(length)) };
}

/** The traditional pieces cut from one square of side 2√2 (total area 8); counter-clockwise, small-triangle leg = 1. */
export const PieceTypes = {
  LargeTriangle: pieceType("L", "LargeTriangle", [{ x: 0, y: 0 }, { x: 2, y: 0 }, { x: 0, y: 2 }]),
  MediumTriangle: pieceType("M", "MediumTriangle", [{ x: 0, y: 0 }, { x: 2, y: 0 }, { x: 1, y: 1 }]),
  SmallTriangle: pieceType("S", "SmallTriangle", [{ x: 0, y: 0 }, { x: 1, y: 0 }, { x: 0, y: 1 }]),
  Square: pieceType("Q", "Square", [{ x: 0, y: 0 }, { x: 1, y: 0 }, { x: 1, y: 1 }, { x: 0, y: 1 }]),
  Parallelogram: pieceType("P", "Parallelogram", [{ x: 0, y: 0 }, { x: 1, y: 0 }, { x: 2, y: 1 }, { x: 1, y: 1 }]),
} as const;

const BY_CODE: Record<PieceCode, TangramPieceType> = {
  L: PieceTypes.LargeTriangle,
  M: PieceTypes.MediumTriangle,
  S: PieceTypes.SmallTriangle,
  Q: PieceTypes.Square,
  P: PieceTypes.Parallelogram,
};

export function pieceFromCode(code: string): TangramPieceType {
  const t = BY_CODE[code as PieceCode];
  if (!t) throw new Error(`Unknown tangram piece '${code}'`);
  return t;
}

/** The seven pieces, in tray order. Piece ids are indices into this list. */
export const PIECE_SET: readonly TangramPieceType[] = [
  PieceTypes.LargeTriangle,
  PieceTypes.LargeTriangle,
  PieceTypes.MediumTriangle,
  PieceTypes.SmallTriangle,
  PieceTypes.SmallTriangle,
  PieceTypes.Square,
  PieceTypes.Parallelogram,
];

/** Total area of the seven pieces (= area of every target silhouette). */
export const TOTAL_AREA = 8;

/** World polygon (counter-clockwise) for a pose. */
export function piecePolygon(type: TangramPieceType, pose: TangramPose): Vec2[] {
  const pts = type.centeredVertices.map((v) => add(rotated(pose.flipped ? { x: -v.x, y: v.y } : v, pose.rotation), pose.center));
  return pose.flipped ? pts.reverse() : pts;
}

/** The pose that reproduces [polygon] exactly, or null if the polygon is not this piece. */
export function poseOf(type: TangramPieceType, polygon: readonly Vec2[], tolerance = 1e-6): TangramPose | null {
  if (polygon.length !== type.centeredVertices.length) return null;
  const center = centroid(polygon);
  for (const flipped of [false, true]) {
    for (let rotation = 0; rotation < 8; rotation++) {
      const pose = { rotation, flipped, center };
      if (sameVertexSet(piecePolygon(type, pose), polygon, tolerance)) return pose;
    }
  }
  return null;
}

/** One piece of a level's reference solution. */
export interface TangramSlot {
  readonly type: TangramPieceType;
  readonly pose: TangramPose;
  readonly polygon: readonly Vec2[];
}

export const MYSTERY_KEY = "mystery";

export interface TangramLevel {
  readonly number: number;
  readonly id: string;
  readonly shapeKey: string;
  readonly difficulty: TangramDifficulty;
  /** Reference solution; the target silhouette is exactly the union of these seven polygons. */
  readonly slots: readonly TangramSlot[];
  /** Slot indices that start already placed (beginner help). */
  readonly prePlacedSlots: readonly number[];
  readonly solutionCount: number;
  readonly width: number;
  readonly height: number;
  readonly targetVertices: readonly Vec2[];
  readonly isNamedShape: boolean;
}

const roundKey = (v: Vec2) => `${Math.trunc(v.x * 1e6)}:${Math.trunc(v.y * 1e6)}`;

export function parseLevel(spec: TangramLevelSpec): TangramLevel {
  const raw = spec.solution.split(";").map((part) => {
    const type = pieceFromCode(part[0]);
    const nums = part
      .substring(2)
      .split(",")
      .map((n) => Number(n.trim()));
    if (nums.length % 2 !== 0) throw new Error(`Level ${spec.number}: odd coordinate list`);
    const pts: Vec2[] = [];
    for (let i = 0; i < nums.length; i += 2) pts.push(rotated({ x: nums[i], y: nums[i + 1] }, spec.displayRotation));
    return { type, pts };
  });
  let minX = Number.MAX_VALUE;
  let minY = Number.MAX_VALUE;
  raw.forEach(({ pts }) =>
    pts.forEach((p) => {
      minX = Math.min(minX, p.x);
      minY = Math.min(minY, p.y);
    }),
  );
  const origin = { x: minX, y: minY };
  const slots: TangramSlot[] = raw.map(({ type, pts }) => {
    const poly = counterClockwise(pts.map((p) => sub(p, origin)));
    const pose = poseOf(type, poly);
    if (!pose) throw new Error(`Level ${spec.number}: polygon is not a ${type.name}`);
    return { type, pose, polygon: piecePolygon(type, pose) };
  });
  const pre = spec.prePlaced
    .split(",")
    .filter((s) => s.trim() !== "")
    .map((s) => Number.parseInt(s.trim(), 10));
  const all = slots.flatMap((s) => s.polygon);
  const seen = new Set<string>();
  const targetVertices = all.filter((v) => {
    const k = roundKey(v);
    if (seen.has(k)) return false;
    seen.add(k);
    return true;
  });
  return {
    number: spec.number,
    id: "tangram_level_" + String(spec.number).padStart(3, "0"),
    shapeKey: spec.shapeKey,
    difficulty: spec.difficulty,
    slots,
    prePlacedSlots: pre,
    solutionCount: Math.max(spec.solutionCount, 1),
    width: Math.max(...all.map((v) => v.x)),
    height: Math.max(...all.map((v) => v.y)),
    targetVertices,
    isNamedShape: spec.shapeKey !== MYSTERY_KEY,
  };
}

let parsed: TangramLevel[] | null = null;

/** All levels, parsed once. */
export const TangramLevels = {
  get all(): TangramLevel[] {
    if (!parsed) parsed = TANGRAM_LEVEL_SPECS.map(parseLevel);
    return parsed;
  },
  get count(): number {
    return TANGRAM_LEVEL_SPECS.length;
  },
  byNumber(n: number): TangramLevel | undefined {
    return this.all[n - 1];
  },
};
