/**
 * Maps puzzle units to the play area and lays out the tray — port of mobile `TangramBoardLayout` / `pieceScreenPolygon`
 * / `hitTest`. Screen coordinates are CSS pixels with y down; puzzle units have y up.
 */
import { pointInPolygon, type Vec2 } from "./geometry";
import type { TangramPieceState } from "./engine";
import type { TangramLevel, TangramPieceType } from "./model";

export const LIFT_SCALE = 1.06;

export interface BoardLayout {
  readonly widthPx: number;
  readonly heightPx: number;
  readonly trayTop: number;
  readonly unit: number;
  readonly originX: number;
  readonly originY: number;
  readonly levelHeight: number;
  readonly trayRect: { left: number; top: number; right: number; bottom: number };
}

export function createBoardLayout(level: TangramLevel, widthPx: number, heightPx: number, paddingPx: number, maxUnitPx: number): BoardLayout {
  const trayTop = heightPx * 0.6;
  const unit = Math.max(1, Math.min(maxUnitPx, Math.min((widthPx - 2 * paddingPx) / level.width, (trayTop - 2 * paddingPx) / level.height)));
  return {
    widthPx,
    heightPx,
    trayTop,
    unit,
    originX: (widthPx - level.width * unit) / 2,
    originY: (trayTop - level.height * unit) / 2,
    levelHeight: level.height,
    trayRect: { left: 0, top: trayTop + paddingPx / 2, right: widthPx, bottom: heightPx },
  };
}

export const toScreen = (l: BoardLayout, v: Vec2): Vec2 => ({ x: l.originX + v.x * l.unit, y: l.originY + (l.levelHeight - v.y) * l.unit });
export const toModel = (l: BoardLayout, o: Vec2): Vec2 => ({ x: (o.x - l.originX) / l.unit, y: l.levelHeight - (o.y - l.originY) / l.unit });

/** Tray cells for [count] waiting pieces: one centred row up to 4, otherwise two rows. */
const columns = (count: number) => (count <= 4 ? Math.max(count, 1) : Math.floor((count + 1) / 2));
const rows = (count: number) => (count <= 4 ? 1 : 2);
const cellW = (l: BoardLayout, count: number) => l.widthPx / Math.max(columns(count), 3);
const cellH = (l: BoardLayout, count: number) => (l.trayRect.bottom - l.trayRect.top) / rows(count);

/** Tray pieces are shrunk only as much as needed to fit their cell; they grow to full size when picked up. */
export function trayScale(l: BoardLayout, type: TangramPieceType, count: number): number {
  return Math.min(1, (0.44 * Math.min(cellW(l, count), cellH(l, count))) / (type.radius * l.unit));
}

/** Centre of the [index]-th waiting piece when [count] pieces are in the tray (re-centres as pieces leave). */
export function trayCenter(l: BoardLayout, index: number, count: number): Vec2 {
  const cols = columns(count);
  const row = Math.floor(index / cols);
  const inRow = row === rows(count) - 1 ? count - row * cols : cols;
  const col = index - row * cols;
  const cw = cellW(l, count);
  const rowStart = (l.widthPx - inRow * cw) / 2;
  return { x: rowStart + cw * (col + 0.5), y: l.trayRect.top + cellH(l, count) * (row + 0.5) };
}

/**
 * Screen polygon of a piece. [angleDeg] is counter-clockwise in puzzle space (y up), [flipX] -1..1,
 * [unitPx] = pixels per puzzle unit (already multiplied by any tray / lift scale).
 */
export function pieceScreenPolygon(type: TangramPieceType, center: Vec2, angleDeg: number, flipX: number, unitPx: number): Vec2[] {
  const a = (angleDeg * Math.PI) / 180;
  const c = Math.cos(a);
  const s = Math.sin(a);
  return type.centeredVertices.map((v) => {
    const x = v.x * flipX;
    const y = v.y;
    return { x: center.x + (x * c - y * s) * unitPx, y: center.y - (x * s + y * c) * unitPx };
  });
}

/** Where and how a piece is drawn this frame. */
export interface PieceDisplay {
  readonly piece: TangramPieceState;
  readonly center: Vec2;
  readonly unitPx: number;
  readonly angleDeg: number;
  readonly flipX: number;
  readonly lifted: boolean;
  readonly polygon: Vec2[];
}

/** Display of every piece: dragged piece follows [dragPos] (screen px), board pieces sit on the board, others in the tray. */
export function computeDisplays(l: BoardLayout, pieces: readonly TangramPieceState[], dragId: number | null, dragPos: Vec2 | null): PieceDisplay[] {
  const trayIds = pieces.filter((p) => p.center === null).map((p) => p.id);
  return pieces.map((p) => {
    const dragging = dragId === p.id && dragPos !== null;
    const center = dragging ? dragPos : p.center ? toScreen(l, p.center) : trayCenter(l, trayIds.indexOf(p.id), trayIds.length);
    const sc = dragging ? LIFT_SCALE : p.center ? 1 : trayScale(l, p.type, trayIds.length);
    const unitPx = l.unit * sc;
    const angleDeg = p.spin * 45;
    const flipX = p.flipped ? -1 : 1;
    return { piece: p, center, unitPx, angleDeg, flipX, lifted: dragging, polygon: pieceScreenPolygon(p.type, center, angleDeg, flipX, unitPx) };
  });
}

/** Topmost unlocked piece under [p]; small fingers on small pieces get a near-miss allowance. */
export function hitTest(displays: readonly PieceDisplay[], p: Vec2, unit: number): number | null {
  // Tray pieces are drawn above board pieces (stable sort keeps id order otherwise).
  const order = displays.filter((d) => !d.piece.locked).sort((a, b) => (b.piece.center ? 0 : 1) - (a.piece.center ? 0 : 1));
  const inside = order.find((d) => pointInPolygon(p, d.polygon));
  if (inside) return inside.piece.id;
  let best: PieceDisplay | null = null;
  let bestD = Infinity;
  for (const d of order) {
    const dist = Math.hypot(d.center.x - p.x, d.center.y - p.y);
    if (dist < bestD) {
      bestD = dist;
      best = d;
    }
  }
  return best && bestD < unit * 0.55 ? best.piece.id : null;
}
