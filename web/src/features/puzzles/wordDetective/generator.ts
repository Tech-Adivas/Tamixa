/**
 * Word-search grid builder — port of mobile `PuzzleGenerator.kt`. Same algorithm and the same random call order as
 * Kotlin, so with the ported `kotlin.random.Random` the web builds the very same grids as the app.
 *
 * Every grid is validated before it is returned: each target appears exactly once (in any of the 8 directions,
 * forwards or backwards). Invalid grids are regenerated; if a word list can't be placed at all, null is returned.
 */
import type { Rng } from "../shared/random";
import { shuffled } from "../shared/random";
import { DIRECTION_ENTRIES, cellKey, type Cell, type DetectiveWord, type Direction, type PlacedWord, type Puzzle, tileAt } from "./model";

export type TokenisedWord = readonly [DetectiveWord, readonly string[]];

/** Placement steps per attempt before starting over with a fresh random order. */
const STEP_BUDGET = 4_000;

/** Every spot where [tokens] fits: cells empty or already holding the same tile (words may cross on a shared tile). */
function options(grid: (string | null)[][], tokens: readonly string[], directions: readonly Direction[]): [Direction, Cell[]][] {
  const size = grid.length;
  const out: [Direction, Cell[]][] = [];
  for (const d of directions)
    for (let r = 0; r < size; r++)
      for (let c = 0; c < size; c++) {
        const endR = r + d.dr * (tokens.length - 1);
        const endC = c + d.dc * (tokens.length - 1);
        if (endR < 0 || endR >= size || endC < 0 || endC >= size) continue;
        const cells = tokens.map((_, i) => ({ row: r + d.dr * i, col: c + d.dc * i }));
        if (cells.every((cell, i) => { const t = grid[cell.row][cell.col]; return t === null || t === tokens[i]; })) out.push([d, cells]);
      }
  return out;
}

const setKey = (cells: readonly Cell[]): string => cells.map(cellKey).sort().join("|");

/** Distinct cell sets (as sorted keys) where [tokens] can be read in a straight line. */
export function occurrences(puzzle: Puzzle, tokens: readonly string[]): Set<string> {
  const n = puzzle.size;
  const found = new Set<string>();
  for (const d of DIRECTION_ENTRIES)
    for (let r = 0; r < n; r++)
      for (let c = 0; c < n; c++) {
        const cells = tokens.map((_, i) => ({ row: r + d.dr * i, col: c + d.dc * i }));
        if (cells.every((x) => x.row >= 0 && x.row < n && x.col >= 0 && x.col < n) && cells.every((x, i) => tileAt(puzzle, x) === tokens[i])) {
          found.add(setKey(cells));
        }
      }
  return found;
}

/** Each target occurs exactly once in the grid (counting a line and its reverse as one occurrence). */
export function isValidPuzzle(puzzle: Puzzle): boolean {
  return puzzle.placed.every((p) => {
    const occ = occurrences(puzzle, p.tokens);
    return occ.size === 1 && occ.has(setKey(p.cells));
  });
}

export function generatePuzzle(
  words: readonly TokenisedWord[],
  size: number,
  directions: readonly Direction[],
  fillers: readonly string[],
  random: Rng,
  attempts = 40,
): Puzzle | null {
  if (size < 3 || size > 10) throw new Error(`size must be in 3..10: ${size}`);
  if (words.length === 0 || words.some(([, t]) => t.length === 0 || t.length > size)) return null;
  // Longest first places most reliably (stable sort, like Kotlin sortedByDescending).
  const ordered = words.slice().sort((a, b) => b[1].length - a[1].length);
  for (let attempt = 0; attempt < attempts; attempt++) {
    const grid: (string | null)[][] = Array.from({ length: size }, () => Array<string | null>(size).fill(null));
    const placed: PlacedWord[] = [];
    let budget = STEP_BUDGET;
    // Backtracking: try each word's spots in random order; undo and try the next spot when a later word is stuck.
    const placeFrom = (index: number): boolean => {
      if (index === ordered.length) return true;
      const [word, tokens] = ordered[index];
      for (const [d, cells] of shuffled(options(grid, tokens, directions), random)) {
        if (--budget < 0) return false;
        const before = cells.map((c) => grid[c.row][c.col]);
        cells.forEach((c, i) => (grid[c.row][c.col] = tokens[i]));
        placed.push({ word, tokens, cells, direction: d });
        if (placeFrom(index + 1)) return true;
        placed.pop();
        cells.forEach((c, i) => (grid[c.row][c.col] = before[i]));
      }
      return false;
    };
    if (!placeFrom(0)) continue;
    const filled = grid.map((row) => row.map((t) => t ?? fillers[random.nextInt(fillers.length)]));
    const order = (p: PlacedWord) => words.findIndex(([w]) => w.id === p.word.id);
    const puzzle: Puzzle = { size, grid: filled, placed: placed.slice().sort((a, b) => order(a) - order(b)) };
    if (isValidPuzzle(puzzle)) return puzzle;
  }
  return null;
}

const sign = (v: number) => (v > 0 ? 1 : v < 0 ? -1 : 0);

/**
 * The straight line of cells from [start] towards [end], snapped to the nearest of the 8 directions (so a slightly
 * wobbly finger still selects a clean line). Ends at the grid edge.
 */
export function selectionLine(start: Cell, end: Cell, size: number): Cell[] {
  const dr = end.row - start.row;
  const dc = end.col - start.col;
  if (dr === 0 && dc === 0) return [start];
  const len = Math.max(Math.abs(dr), Math.abs(dc));
  let sr: number;
  let sc: number;
  if (Math.abs(dr) * 2 < Math.abs(dc)) [sr, sc] = [0, sign(dc)];
  else if (Math.abs(dc) * 2 < Math.abs(dr)) [sr, sc] = [sign(dr), 0];
  else [sr, sc] = [sign(dr), sign(dc)];
  const out: Cell[] = [];
  for (let i = 0; i <= len; i++) {
    const c = { row: start.row + sr * i, col: start.col + sc * i };
    if (c.row < 0 || c.row >= size || c.col < 0 || c.col >= size) break;
    out.push(c);
  }
  return out;
}
