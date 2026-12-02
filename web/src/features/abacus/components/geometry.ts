/** Bead geometry of the board, shared by drawing and pointer handling — port of mobile `BoardGeometry`. */
export const BOARD_FRAME = 14;

export interface BoardGeometry {
  rods: number;
  left: number;
  top: number;
  innerW: number;
  innerH: number;
  colW: number;
  /** Bead height: the heaven zone holds 1 bead + 1 space, the beam 0.5, the earth zone 4 beads + 1 space. */
  bead: number;
  beamTop: number;
  beamBottom: number;
  beadW: number;
  centerX(rod: number): number;
  rodAt(x: number): number | null;
  /** Centre of the heaven bead, p = 0 away from the beam, 1 touching it. */
  heavenY(p: number): number;
  /** Centre of earth bead i (0 nearest the beam). */
  earthY(i: number, p: number): number;
  /** The earth bead nearest to y, given how many earth beads touch the beam. */
  earthBeadAt(y: number, earthCount: number): number;
}

export function boardGeometry(width: number, height: number, rods: number, frame: number = BOARD_FRAME): BoardGeometry {
  const left = frame;
  const top = frame;
  const innerW = width - 2 * frame;
  const innerH = height - 2 * frame;
  const colW = innerW / rods;
  const bead = innerH / 7.5;
  const beamTop = top + 2 * bead;
  const beamBottom = beamTop + 0.5 * bead;
  const earthY = (i: number, p: number) => beamBottom + bead * (i + 1.5 - p);
  return {
    rods,
    left,
    top,
    innerW,
    innerH,
    colW,
    bead,
    beamTop,
    beamBottom,
    beadW: Math.min(colW * 0.86, bead * 2.3),
    centerX: (rod) => left + colW * (rods - 1 - rod + 0.5),
    rodAt(x) {
      const col = Math.trunc((x - left) / colW);
      return x < left || col < 0 || col >= rods ? null : rods - 1 - col;
    },
    heavenY: (p) => top + bead * (0.5 + p),
    earthY,
    earthBeadAt(y, earthCount) {
      let best = 0;
      let bestD = Infinity;
      for (let i = 0; i <= 3; i++) {
        const d = Math.abs(earthY(i, i < earthCount ? 1 : 0) - y);
        if (d < bestD) {
          bestD = d;
          best = i;
        }
      }
      return best;
    },
  };
}
