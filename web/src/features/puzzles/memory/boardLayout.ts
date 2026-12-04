/**
 * Picks how many columns the Memory board uses on the current screen — port of mobile `MemoryBoardLayout.kt`.
 * The level's logical grid (or its transpose) is used when it gives cards nearly as big as the best possible fit;
 * otherwise the cards reflow. If even the best fit would make cards smaller than `minCard`, the board keeps
 * comfortable cards and scrolls. All sizes are CSS pixels.
 */
export interface MemoryFit {
  readonly columns: number;
  readonly rows: number;
  readonly cardSize: number;
  readonly scrolls: boolean;
}

/** Prefer the level's own grid if its cards are at least this share of the best card size. */
const LOGICAL_GRID_TOLERANCE = 0.85;

export function fitMemoryBoard(
  cardCount: number,
  logicalRows: number,
  logicalColumns: number,
  width: number,
  height: number,
  gap: number,
  minCard: number,
  maxCard: number,
): MemoryFit {
  if (cardCount <= 0) throw new Error("cardCount must be positive");
  const sizeFor = (columns: number): number => {
    const rows = Math.ceil(cardCount / columns);
    const w = (width - gap * (columns - 1)) / columns;
    const h = (height - gap * (rows - 1)) / rows;
    return Math.min(Math.min(w, h), maxCard);
  };
  const fitFor = (columns: number, size: number, scrolls = false): MemoryFit => ({ columns, rows: Math.ceil(cardCount / columns), cardSize: size, scrolls });
  const emptySlots = (c: number) => (c - (cardCount % c)) % c;

  // Best size; ties go to the board with fewer empty slots in the last row (a full tie keeps the later one, like Kotlin maxWith).
  let best = { columns: 1, size: sizeFor(1) };
  for (let c = 2; c <= cardCount; c++) {
    const size = sizeFor(c);
    if (size > best.size || (size === best.size && emptySlots(c) <= emptySlots(best.columns))) best = { columns: c, size };
  }
  let logical: { columns: number; size: number } | null = null;
  for (const c of [...new Set([logicalColumns, logicalRows])]) {
    if (c < 1 || c > cardCount) continue;
    const size = sizeFor(c);
    if (!logical || size > logical.size) logical = { columns: c, size };
  }
  if (logical && logical.size >= minCard && logical.size >= best.size * LOGICAL_GRID_TOLERANCE) return fitFor(logical.columns, logical.size);
  if (best.size >= minCard) return fitFor(best.columns, best.size);

  // Too many cards for one screen: keep cards tappable and scroll vertically.
  const columns = Math.max(1, Math.min(cardCount, Math.floor((width + gap) / (minCard + gap))));
  const size = Math.min((width - gap * (columns - 1)) / columns, maxCard);
  return fitFor(columns, size, true);
}
