/** Pure Tangram rules — port of mobile `TangramEngine.kt`. Every function returns a new state. */
import { AREA_EPSILON, add, area, convexIntersectionArea, floorMod8, length, overlaps, sameVertexSet, sub, type Vec2 } from "./geometry";
import { MAX_HINT_STEPS, PIECE_SET, TOTAL_AREA, piecePolygon, type TangramLevel, type TangramPieceType, type TangramPose, type TangramSlot } from "./model";

/** One of the seven pieces during play. [center] null = waiting in the tray. */
export interface TangramPieceState {
  readonly id: number;
  readonly type: TangramPieceType;
  /** Total 45° turns (unbounded so the UI can animate forwards); geometry uses rotationOf(). */
  readonly spin: number;
  readonly flipped: boolean;
  readonly center: Vec2 | null;
  /** Pre-placed helper piece: already correct, cannot be moved. */
  readonly locked: boolean;
}

export const rotationOf = (p: TangramPieceState): number => floorMod8(p.spin);
export const poseAt = (p: TangramPieceState, at: Vec2): TangramPose => ({ rotation: rotationOf(p), flipped: p.flipped, center: at });
export const piecePolygonOf = (p: TangramPieceState): Vec2[] | null => (p.center ? piecePolygon(p.type, poseAt(p, p.center)) : null);

/**
 * Hint ladder for one piece: 1 = highlight the piece, 2 = highlight where it can go, 3 = show the direction, 4 = place
 * it. [slotIndex] null means "this piece is in the way" — step 2 then lifts it back to the tray.
 */
export interface TangramHint {
  readonly step: number;
  readonly pieceId: number;
  readonly slotIndex: number | null;
}

export type TangramEvent =
  /** [exact] = landed exactly on a piece of the reference solution (UI shows a sparkle). */
  | { readonly kind: "placed"; readonly pieceId: number; readonly exact: boolean }
  /** The drop would overlap or leave the outline; the piece went back to where it was. */
  | { readonly kind: "bounced"; readonly pieceId: number }
  | { readonly kind: "returned"; readonly pieceId: number };

export interface TangramGameState {
  readonly level: TangramLevel;
  readonly pieces: readonly TangramPieceState[];
  readonly selectedId: number | null;
  readonly moves: number;
  readonly hintStepsUsed: number;
  readonly hint: TangramHint | null;
  readonly solved: boolean;
  readonly lastEvent: TangramEvent | null;
  /** Increments on every event so the UI can react to repeated identical events. */
  readonly eventSerial: number;
}

export const placedCount = (s: TangramGameState): number => s.pieces.filter((p) => p.center !== null).length;
export const hintStepsLeft = (s: TangramGameState): number => Math.max(MAX_HINT_STEPS[s.level.difficulty] - s.hintStepsUsed, 0);

/** A dropped piece jumps to a matching solution spot within this distance (units) of its centre. */
export const SLOT_SNAP_DISTANCE = 0.8;
/** A dropped piece's corner jumps onto a nearby outline / piece corner within this distance. */
export const VERTEX_SNAP_DISTANCE = 0.45;

export function newGame(level: TangramLevel): TangramGameState {
  const pieces: TangramPieceState[] = PIECE_SET.map((type, id) => ({ id, type, spin: 0, flipped: false, center: null, locked: false }));
  for (const slotIndex of level.prePlacedSlots) {
    const slot = level.slots[slotIndex];
    const free = pieces.find((p) => p.type === slot.type && p.center === null);
    if (!free) continue;
    pieces[free.id] = { ...free, spin: slot.pose.rotation, flipped: slot.pose.flipped, center: slot.pose.center, locked: true };
  }
  return { level, pieces, selectedId: null, moves: 0, hintStepsUsed: 0, hint: null, solved: false, lastEvent: null, eventSerial: 0 };
}

/** Start over; hint steps already used still count for the stars (fair and simple). */
export const reset = (state: TangramGameState): TangramGameState => ({ ...newGame(state.level), hintStepsUsed: state.hintStepsUsed, moves: state.moves });

export function select(state: TangramGameState, id: number | null): TangramGameState {
  if (id !== null && state.pieces[id].locked) return state;
  return { ...state, selectedId: id };
}

export function rotate(state: TangramGameState, id: number, clockwise = true): TangramGameState {
  const p = state.pieces[id];
  if (p.locked || state.solved) return state;
  return retransform(state, { ...p, spin: p.spin + (clockwise ? -1 : 1) });
}

export function flip(state: TangramGameState, id: number): TangramGameState {
  const p = state.pieces[id];
  if (p.locked || state.solved) return state;
  return retransform(state, { ...p, flipped: !p.flipped });
}

/** After a rotate/flip on the board, keep the piece if it still fits (with snapping), else send it to the tray. */
function retransform(state: TangramGameState, changed: TangramPieceState): TangramGameState {
  const base: TangramGameState = { ...state, selectedId: changed.id, moves: state.moves + 1 };
  const center = changed.center;
  if (!center) return finish(replace(base, changed), null);
  const fit = findPlacement(base, changed, center);
  return fit
    ? finish(replace(base, { ...changed, center: fit }), { kind: "placed", pieceId: changed.id, exact: isExactSlot(base.level, changed, fit) })
    : finish(replace(base, { ...changed, center: null }), { kind: "returned", pieceId: changed.id });
}

/** Drop a dragged piece at [proposed] (board units), or null when released over the tray. */
export function drop(state: TangramGameState, id: number, proposed: Vec2 | null): TangramGameState {
  const p = state.pieces[id];
  if (p.locked || state.solved) return state;
  if (!proposed) {
    const moved = p.center !== null;
    return finish({ ...replace(state, { ...p, center: null }), selectedId: id, moves: state.moves + (moved ? 1 : 0) }, { kind: "returned", pieceId: id });
  }
  const fit = findPlacement(state, p, proposed);
  if (!fit) return finish({ ...state, selectedId: id }, { kind: "bounced", pieceId: id });
  return finish({ ...replace(state, { ...p, center: fit }), selectedId: id, moves: state.moves + 1 }, { kind: "placed", pieceId: id, exact: isExactSlot(state.level, p, fit) });
}

function sameOrientation(slot: TangramSlot, raw: readonly Vec2[], rawCenter: Vec2): boolean {
  const a = slot.polygon.map((v) => sub(v, slot.pose.center));
  const b = raw.map((v) => sub(v, rawCenter));
  return sameVertexSet(a, b, 1e-4);
}

/**
 * Best valid centre near [proposed]: a matching solution spot first, then corner-to-corner snaps (outline corners and
 * other pieces' corners), then the raw position. Null when nothing fits.
 */
export function findPlacement(state: TangramGameState, piece: TangramPieceState, proposed: Vec2): Vec2 | null {
  const raw = piecePolygon(piece.type, poseAt(piece, proposed));
  const candidates: { d: number; c: Vec2 }[] = [];
  for (const slot of state.level.slots) {
    if (slot.type === piece.type && sameOrientation(slot, raw, proposed)) {
      const d = length(sub(slot.pose.center, proposed));
      if (d <= SLOT_SNAP_DISTANCE) candidates.push({ d: d - 100, c: slot.pose.center });
    }
  }
  const anchors = [...state.level.targetVertices, ...state.pieces.filter((o) => o.id !== piece.id).flatMap((o) => piecePolygonOf(o) ?? [])];
  for (const v of raw) {
    for (const a of anchors) {
      const delta = sub(a, v);
      const d = length(delta);
      if (d <= VERTEX_SNAP_DISTANCE) candidates.push({ d, c: add(proposed, delta) });
    }
  }
  candidates.push({ d: VERTEX_SNAP_DISTANCE + 1, c: proposed });
  candidates.sort((a, b) => a.d - b.d);
  const tried: Vec2[] = [];
  for (const { c } of candidates) {
    if (tried.some((t) => length(sub(t, c)) < 1e-7)) continue;
    tried.push(c);
    if (isValidPlacement(state, piece.id, piecePolygon(piece.type, poseAt(piece, c)))) return c;
  }
  return null;
}

/** Fully inside the silhouette and not overlapping any other board piece. */
export function isValidPlacement(state: TangramGameState, pieceId: number, polygon: readonly Vec2[]): boolean {
  if (!isInsideTarget(state.level, polygon)) return false;
  return !state.pieces.some((other) => {
    if (other.id === pieceId) return false;
    const poly = piecePolygonOf(other);
    return poly !== null && overlaps(poly, polygon);
  });
}

/** Area of the piece inside the silhouette = area of the piece (silhouette = union of non-overlapping slots). */
export function isInsideTarget(level: TangramLevel, polygon: readonly Vec2[]): boolean {
  const inside = level.slots.reduce((s, slot) => s + convexIntersectionArea(polygon, slot.polygon), 0);
  return inside >= area(polygon) - AREA_EPSILON;
}

/**
 * Complete = all seven pieces used, each inside the silhouette, no two overlapping, and the covered area equals the
 * silhouette area (no gap). Accepts any valid tiling, not just the reference.
 */
export function isSolved(level: TangramLevel, polygons: readonly (readonly Vec2[])[]): boolean {
  if (polygons.length !== PIECE_SET.length) return false;
  if (polygons.some((p) => !isInsideTarget(level, p))) return false;
  for (let i = 0; i < polygons.length; i++) {
    for (let j = i + 1; j < polygons.length; j++) if (overlaps(polygons[i], polygons[j])) return false;
  }
  const covered = polygons.reduce((s, p) => s + level.slots.reduce((t, slot) => t + convexIntersectionArea(p, slot.polygon), 0), 0);
  return Math.abs(covered - TOTAL_AREA) < AREA_EPSILON * 10;
}

export function isExactSlot(level: TangramLevel, piece: TangramPieceState, at: Vec2): boolean {
  const poly = piecePolygon(piece.type, poseAt(piece, at));
  return level.slots.some((s) => s.type === piece.type && sameVertexSet(s.polygon, poly, 1e-4));
}

/** Next hint step (see [TangramHint]). Does nothing when solved or out of hint steps. */
export function hint(state: TangramGameState): TangramGameState {
  if (state.solved || hintStepsLeft(state) <= 0) return state;
  const current = state.hint && isHintStillUseful(state, state.hint) ? state.hint : null;
  if (!current) {
    const next = chooseHintTarget(state);
    if (!next) return state;
    return { ...state, hint: next, selectedId: next.pieceId, hintStepsUsed: state.hintStepsUsed + 1 };
  }
  const used: TangramGameState = { ...state, hintStepsUsed: state.hintStepsUsed + 1 };
  if (current.slotIndex === null) {
    // Piece in the way: step 2 gently lifts it back to the tray.
    const p = state.pieces[current.pieceId];
    return finish({ ...replace(used, { ...p, center: null }), hint: null }, { kind: "returned", pieceId: p.id });
  }
  if (current.step < 3) return { ...used, hint: { ...current, step: current.step + 1 } };
  // Step 4: reveal this one piece.
  const slot = state.level.slots[current.slotIndex];
  const p = state.pieces[current.pieceId];
  const placed = { ...p, spin: nearestSpin(p.spin, slot.pose.rotation), flipped: slot.pose.flipped, center: slot.pose.center };
  return finish({ ...replace(used, placed), hint: null, selectedId: p.id, moves: state.moves + 1 }, { kind: "placed", pieceId: p.id, exact: true });
}

/** 3 stars with up to 2 hint steps, 2 stars up to 6, otherwise 1 — never 0, never time-based. */
export function stars(hintStepsUsed: number): number {
  if (hintStepsUsed <= 2) return 3;
  if (hintStepsUsed <= 6) return 2;
  return 1;
}

function chooseHintTarget(state: TangramGameState): TangramHint | null {
  const free = freeSlots(state);
  // Bigger pieces first — they decide the most (stable sort keeps tray order for equal areas).
  const order = state.pieces.filter((p) => p.center === null && !p.locked).sort((a, b) => b.type.area - a.type.area);
  for (const p of order) {
    const slot = free.find((i) => state.level.slots[i].type === p.type);
    if (slot !== undefined) return { step: 1, pieceId: p.id, slotIndex: slot };
  }
  const blocker = state.pieces.find((p) => p.center !== null && !p.locked && !isExactSlot(state.level, p, p.center));
  return blocker ? { step: 1, pieceId: blocker.id, slotIndex: null } : null;
}

function isHintStillUseful(state: TangramGameState, h: TangramHint): boolean {
  const p = state.pieces[h.pieceId];
  if (h.slotIndex === null) return p.center !== null;
  return p.center === null && freeSlots(state).includes(h.slotIndex);
}

/** Solution slots that no board piece covers at all. */
export function freeSlots(state: TangramGameState): number[] {
  const board = state.pieces.map(piecePolygonOf).filter((p): p is Vec2[] => p !== null);
  return state.level.slots.map((_, i) => i).filter((i) => !board.some((b) => overlaps(b, state.level.slots[i].polygon)));
}

function nearestSpin(current: number, rotation: number): number {
  const base = current - floorMod8(current);
  const options = [base + rotation - 8, base + rotation, base + rotation + 8];
  return options.reduce((best, o) => (Math.abs(o - current) < Math.abs(best - current) ? o : best));
}

function replace(state: TangramGameState, p: TangramPieceState): TangramGameState {
  return { ...state, pieces: state.pieces.map((it) => (it.id === p.id ? p : it)) };
}

function finish(state: TangramGameState, event: TangramEvent | null): TangramGameState {
  const polys = state.pieces.map(piecePolygonOf).filter((p): p is Vec2[] => p !== null);
  const done = polys.length === state.pieces.length && isSolved(state.level, polys);
  return {
    ...state,
    solved: done,
    hint: done ? null : state.hint && isHintStillUseful(state, state.hint) ? state.hint : null,
    lastEvent: event ?? state.lastEvent,
    eventSerial: event ? state.eventSerial + 1 : state.eventSerial,
    selectedId: done ? null : state.selectedId,
  };
}
