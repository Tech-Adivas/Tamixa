#!/usr/bin/env python3
"""
Tamixa Tangram level generator / verifier.

Every level is a silhouette tiled by exactly the seven traditional Tangram pieces
(2 large triangles, 1 medium triangle, 2 small triangles, 1 square, 1 parallelogram;
small-triangle legs = 1 unit, total area = 8).

Geometry is exact: all solutions live on the "quarter-cell" lattice — every unit grid
cell is split by its two diagonals into 4 triangles ("atoms", area 1/4). In the
orientations used here every piece is an exact union of atoms, so overlap, coverage and
silhouette equality are exact set operations (no floating point).

  * Named levels: silhouettes designed by hand (list of outline parts below). The exact-cover
    solver must find a tiling with the seven pieces, otherwise the script fails.
  * Generated levels: random edge-connected assemblies of the seven pieces, kept only when
    they have no holes, fit the board and are not a duplicate of any earlier silhouette.

Duplicates are detected on the canonical form of the atom set under translation, the four
rotations and mirroring, so a rotated/mirrored copy of an earlier shape is never a new level.

Usage:
  python scripts/tangram/generate_tangram_levels.py            # writes the Kotlin level file
  python scripts/tangram/generate_tangram_levels.py --preview out.png   # contact sheet (needs Pillow)
"""
from __future__ import annotations

import argparse
import math
import random
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
KOTLIN_OUT = REPO / "mobile/composeApp/src/commonMain/kotlin/com/tamixa/game/tangram/TangramLevelData.kt"

# ---------------------------------------------------------------------------------------------
# Pieces (integer-lattice orientations)
# ---------------------------------------------------------------------------------------------
BASE = {
    "L": [(0, 0), (2, 0), (0, 2)],          # large triangle, legs 2
    "M": [(0, 0), (2, 0), (1, 1)],          # medium triangle, hypotenuse 2
    "S": [(0, 0), (1, 0), (0, 1)],          # small triangle, legs 1
    "Q": [(0, 0), (1, 0), (1, 1), (0, 1)],  # square, side 1
    "P": [(0, 0), (1, 0), (2, 1), (1, 1)],  # parallelogram, sides 1 and sqrt(2)
}
COUNTS = {"L": 2, "M": 1, "S": 2, "Q": 1, "P": 1}
AREA = {"L": 2.0, "M": 1.0, "S": 0.5, "Q": 1.0, "P": 1.0}
SYMS = [
    lambda x, y: (x, y), lambda x, y: (-y, x), lambda x, y: (-x, -y), lambda x, y: (y, -x),
    lambda x, y: (-x, y), lambda x, y: (y, x), lambda x, y: (x, -y), lambda x, y: (-y, -x),
]


def poly_area(poly):
    s = 0.0
    for i in range(len(poly)):
        x1, y1 = poly[i]
        x2, y2 = poly[(i + 1) % len(poly)]
        s += x1 * y2 - x2 * y1
    return s / 2.0


def point_in_poly(px, py, poly):
    inside = False
    n = len(poly)
    for i in range(n):
        x1, y1 = poly[i]
        x2, y2 = poly[(i + 1) % n]
        if (y1 > py) != (y2 > py):
            xi = x1 + (py - y1) * (x2 - x1) / (y2 - y1)
            if px < xi:
                inside = not inside
    return inside


# Atom = (cx, cy, q); q: 0 bottom, 1 right, 2 top, 3 left quarter of cell [cx,cx+1]x[cy,cy+1].
ATOM_CENTROID = {0: (0.5, 1 / 6), 1: (5 / 6, 0.5), 2: (0.5, 5 / 6), 3: (1 / 6, 0.5)}


def atoms_of(poly):
    xs = [p[0] for p in poly]
    ys = [p[1] for p in poly]
    out = set()
    for cx in range(math.floor(min(xs)), math.ceil(max(xs))):
        for cy in range(math.floor(min(ys)), math.ceil(max(ys))):
            for q, (ox, oy) in ATOM_CENTROID.items():
                if point_in_poly(cx + ox, cy + oy, poly):
                    out.add((cx, cy, q))
    return frozenset(out)


def atom_key6(a):
    cx, cy, q = a
    ox, oy = {0: (3, 1), 1: (5, 3), 2: (3, 5), 3: (1, 3)}[q]
    return (6 * cx + ox, 6 * cy + oy)


def atom_from_key6(x, y):
    cx, rx = divmod(x, 6)
    cy, ry = divmod(y, 6)
    q = {(3, 1): 0, (5, 3): 1, (3, 5): 2, (1, 3): 3}[(rx, ry)]
    return (cx, cy, q)


def canonical(atoms):
    best = None
    pts = [atom_key6(a) for a in atoms]
    for f in SYMS:
        t = [f(x, y) for x, y in pts]
        # Symmetries map cell centres (6k+3) to cell centres, so shift by whole cells (multiples of 6).
        mx = min(x for x, _ in t)
        my = min(y for _, y in t)
        sx = mx - (mx % 6)
        sy = my - (my % 6)
        key = tuple(sorted((x - sx, y - sy) for x, y in t))
        if best is None or key < best:
            best = key
    return best


def neighbours(a):
    cx, cy, q = a
    within = [((cx, cy, (q + 1) % 4)), ((cx, cy, (q + 3) % 4))]
    across = {0: (cx, cy - 1, 2), 1: (cx + 1, cy, 3), 2: (cx, cy + 1, 0), 3: (cx - 1, cy, 1)}[q]
    return within + [across]


def perimeter(atoms):
    p = 0.0
    for a in atoms:
        cx, cy, q = a
        n = neighbours(a)
        if n[0] not in atoms:
            p += math.sqrt(2) / 2
        if n[1] not in atoms:
            p += math.sqrt(2) / 2
        if n[2] not in atoms:
            p += 1.0
    return p


def has_hole(atoms):
    xs = [a[0] for a in atoms]
    ys = [a[1] for a in atoms]
    x0, x1, y0, y1 = min(xs) - 1, max(xs) + 1, min(ys) - 1, max(ys) + 1
    universe = {(cx, cy, q) for cx in range(x0, x1 + 1) for cy in range(y0, y1 + 1) for q in range(4)}
    empty = universe - set(atoms)
    start = (x0, y0, 0)
    seen = {start}
    stack = [start]
    while stack:
        a = stack.pop()
        for b in neighbours(a):
            if b in empty and b not in seen:
                seen.add(b)
                stack.append(b)
    return len(seen) != len(empty)


def orientations():
    """type -> list of (vertex list, atom set) normalised so min cell is (0,0)."""
    res = {}
    for t, base in BASE.items():
        seen = set()
        lst = []
        for f in SYMS:
            vs = [f(x, y) for x, y in base]
            mx = min(x for x, _ in vs)
            my = min(y for _, y in vs)
            vs = [(x - mx, y - my) for x, y in vs]
            at = atoms_of(vs)
            if at in seen:
                continue
            seen.add(at)
            lst.append((vs, at))
        res[t] = lst
    return res


ORIENT = orientations()


def placements_for(target):
    """All (type, vertices, atoms) placements fully inside the target atom set."""
    cells = {(a[0], a[1]) for a in target}
    xs = [c[0] for c in cells]
    ys = [c[1] for c in cells]
    out = []
    for t, lst in ORIENT.items():
        for vs, at in lst:
            for dx in range(min(xs) - 2, max(xs) + 1):
                for dy in range(min(ys) - 2, max(ys) + 1):
                    moved = frozenset((cx + dx, cy + dy, q) for cx, cy, q in at)
                    if moved <= target:
                        out.append((t, [(x + dx, y + dy) for x, y in vs], moved))
    return out


def solve(target, limit=1):
    """Exact cover of the target by the seven pieces. Returns (solutions, count) with count capped at limit."""
    if len(target) != 32:
        return [], 0
    pls = placements_for(target)
    by_atom = {a: [] for a in target}
    for i, (_, _, at) in enumerate(pls):
        for a in at:
            by_atom[a].append(i)
    remaining = dict(COUNTS)
    covered = set()
    chosen = []
    sols = []
    count = [0]

    def rec():
        if count[0] >= limit:
            return
        if len(covered) == len(target):
            count[0] += 1
            if len(sols) < 1:
                sols.append([(pls[i][0], pls[i][1]) for i in chosen])
            return
        # most constrained uncovered atom
        best_a, best_opts = None, None
        for a in target:
            if a in covered:
                continue
            opts = [i for i in by_atom[a] if remaining[pls[i][0]] > 0 and not (pls[i][2] & covered)]
            if best_opts is None or len(opts) < len(best_opts):
                best_a, best_opts = a, opts
                if not opts:
                    return
        for i in best_opts:
            t, _, at = pls[i]
            remaining[t] -= 1
            covered.update(at)
            chosen.append(i)
            rec()
            chosen.pop()
            covered.difference_update(at)
            remaining[t] += 1
            if count[0] >= limit:
                return

    rec()
    return sols, count[0]


# ---------------------------------------------------------------------------------------------
# Hand-designed silhouettes (outline parts; union must have area 8). Order ~ intended difficulty.
# ---------------------------------------------------------------------------------------------
NAMED = [
    ("house", [[(0, 2), (4, 2), (2, 4)], [(1, 0), (3, 0), (3, 2), (1, 2)]]),
    ("fish", [[(0, 2), (1, 1), (1, 3)], [(1, 1), (3, 1), (3, 3), (1, 3)], [(3, 1), (4, 0), (4, 4), (3, 3)]]),
    ("sailboat", [[(1, 0), (4, 0), (5, 1), (0, 1)], [(0, 1), (4, 1), (2, 3)]]),
    ("tree", [[(2, 0), (3, 1), (1, 1)], [(0, 1), (4, 1), (3, 2), (1, 2)], [(0, 2), (4, 2), (2, 4)]]),
    ("cat", [[(0, 0), (2, 0), (2, 2), (0, 2)], [(0, 2), (2, 2), (2, 3), (0, 3)], [(0, 3), (1, 3), (0, 4)],
             [(1, 3), (2, 3), (2, 4)], [(2, 0), (3, 1), (3, 2), (2, 1)]]),
    ("duck", [[(1, 0), (3, 0), (3, 2), (1, 2)], [(0, 1), (1, 0), (1, 2)], [(0, 1), (1, 2), (0, 2)],
              [(2, 2), (3, 2), (3, 4), (2, 4)], [(3, 3), (4, 4), (3, 4)]]),
    ("car", [[(0, 1), (4, 1), (4, 2), (0, 2)], [(1, 2), (3, 2), (3, 3), (1, 3)], [(0, 1), (1, 1), (1, 0)],
             [(3, 1), (4, 1), (4, 0)], [(3, 2), (4, 2), (3, 3)], [(0, 2), (1, 2), (1, 3)]]),
    ("giraffe", [[(0, 0), (2, 0), (2, 2), (0, 2)], [(1, 2), (2, 2), (2, 4), (1, 4)], [(1, 4), (3, 4), (3, 5), (1, 5)]]),
    ("bird", [[(0, 0), (2, 0), (2, 2), (0, 2)], [(2, 2), (2, 0), (4, 2)], [(0, 2), (1, 2), (1, 3), (0, 3)],
              [(1, 3), (1, 2), (2, 2)], [(-1, 2), (0, 2), (0, 3)]]),
    ("rabbit", [[(0, 0), (2, 0), (2, 2), (0, 2)], [(0, 2), (2, 2), (2, 3), (0, 3)], [(0, 3), (1, 3), (1, 5), (0, 4)],
                [(2, 0), (3, 0), (2, 1)]]),
    ("mushroom", [[(1, 0), (3, 0), (3, 1), (1, 1)], [(-1, 1), (5, 1), (4, 2), (0, 2)], [(1, 2), (3, 2), (2, 3)]]),
    ("airplane", [[(0, 1), (4, 1), (4, 2), (0, 2)], [(2, 2), (4, 2), (2, 4)], [(2, 1), (4, 1), (2, -1)]]),
    ("teacup", [[(0, 1), (2, 1), (2, 3), (0, 3)], [(2, 1), (2, 2), (3, 3), (3, 2)],
                [(-1, 1), (3, 1), (2, 0), (0, 0)]]),
    # The classic tangram square; drawn turned 45 degrees so it shows upright.
    ("square", [[(2, 0), (4, 2), (2, 4), (0, 2)]], 1),
    ("heart", [[(2, 0), (4, 2), (4, 4), (2, 2), (0, 4), (0, 2)]]),
    ("dog", [[(0, 1), (4, 1), (4, 2), (0, 2)], [(3, 2), (4, 2), (4, 3), (3, 3)], [(4, 2), (5, 2), (4, 3)],
             [(3, 3), (4, 3), (3, 4)], [(3, 1), (3, 0), (4, 1)], [(0, 1), (1, 1), (1, 0)],
             [(0, 1), (0, 2), (-1, 3), (-1, 2)]]),
]

MAX_W = 6  # board fits silhouettes up to 6 x 6 units
MAX_H = 6


def union_atoms(parts):
    out = set()
    for p in parts:
        a = atoms_of(p)
        if a & out:
            raise ValueError("parts overlap")
        out |= a
    return frozenset(out)


def bbox(atoms):
    xs = [a[0] for a in atoms]
    ys = [a[1] for a in atoms]
    return max(xs) - min(xs) + 1, max(ys) - min(ys) + 1


def random_assembly(rng):
    types = [t for t, c in COUNTS.items() for _ in range(c)]
    rng.shuffle(types)
    t0 = types[0]
    vs, at = rng.choice(ORIENT[t0])
    union = set(at)
    pieces = [(t0, vs)]
    for t in types[1:]:
        cand = []
        cells = {(a[0], a[1]) for a in union}
        xs = [c[0] for c in cells]
        ys = [c[1] for c in cells]
        for ovs, oat in ORIENT[t]:
            for dx in range(min(xs) - 3, max(xs) + 2):
                for dy in range(min(ys) - 3, max(ys) + 2):
                    moved = {(cx + dx, cy + dy, q) for cx, cy, q in oat}
                    if moved & union:
                        continue
                    contact = sum(1 for a in moved for b in neighbours(a) if b in union)
                    if contact == 0:
                        continue
                    w, h = bbox(union | moved)
                    if w > MAX_W or h > MAX_H:
                        continue
                    cand.append((contact, [(x + dx, y + dy) for x, y in ovs], moved))
        if not cand:
            return None
        # Prefer a few touching edges (compact) but keep variety.
        weights = [min(c, 3) ** 1.5 for c, _, _ in cand]
        _, pvs, moved = rng.choices(cand, weights=weights, k=1)[0]
        union |= moved
        pieces.append((t, pvs))
    return frozenset(union), pieces


def difficulty_score(atoms, solution_count):
    w, h = bbox(atoms)
    return perimeter(atoms) + 0.6 * abs(w - h) - 1.5 * math.log(max(solution_count, 1))


def build_levels(target_total, seed):
    seen = {}
    named = []
    for entry in NAMED:
        name, parts = entry[0], entry[1]
        rotation = entry[2] if len(entry) > 2 else 0
        atoms = union_atoms(parts)
        if len(atoms) != 32:
            raise SystemExit(f"{name}: area {len(atoms) / 4} != 8")
        if has_hole(atoms):
            raise SystemExit(f"{name}: silhouette has a hole")
        sols, cnt = solve(atoms, limit=200)
        if not sols:
            raise SystemExit(f"{name}: no tiling with the seven tangram pieces")
        key = canonical(atoms)
        if key in seen:
            raise SystemExit(f"{name}: duplicate silhouette of {seen[key]}")
        seen[key] = name
        named.append({"name": name, "atoms": atoms, "solution": sols[0], "solutions": cnt, "rotation": rotation})

    rng = random.Random(seed)
    generated = []
    attempts = 0
    while len(named) + len(generated) < target_total and attempts < 200000:
        attempts += 1
        res = random_assembly(rng)
        if res is None:
            continue
        atoms, pieces = res
        if len(atoms) != 32 or has_hole(atoms):
            continue
        key = canonical(atoms)
        if key in seen:
            continue
        sols, cnt = solve(atoms, limit=200)
        if not sols:
            continue
        seen[key] = "generated"
        generated.append({"name": "mystery", "atoms": atoms, "solution": sols[0], "solutions": cnt, "rotation": 0})
    generated.sort(key=lambda lv: difficulty_score(lv["atoms"], lv["solutions"]))
    return named + generated


def stage_for(n):
    if n <= 10:
        return "Easy"
    if n <= 20:
        return "Beginner"
    if n <= 35:
        return "Intermediate"
    if n <= 50:
        return "Advanced"
    return "Master"


def preplaced_count(n):
    if n <= 2:
        return 5
    if n <= 6:
        return 4
    if n <= 13:
        return 3
    if n <= 17:
        return 2
    if n <= 20:
        return 1
    return 0


PREPLACE_ORDER = ["L", "P", "L", "M", "Q", "S", "S"]


def preplaced_indices(solution, count):
    used = set()
    out = []
    for t in PREPLACE_ORDER:
        if len(out) >= count:
            break
        for i, (pt, _) in enumerate(solution):
            if pt == t and i not in used:
                used.add(i)
                out.append(i)
                break
    return sorted(out)


def normalise(solution):
    xs = [x for _, vs in solution for x, _ in vs]
    ys = [y for _, vs in solution for _, y in vs]
    mx, my = min(xs), min(ys)
    return [(t, [(x - mx, y - my) for x, y in vs]) for t, vs in solution]


def write_kotlin(levels):
    lines = []
    for i, lv in enumerate(levels, start=1):
        sol = normalise(lv["solution"])
        enc = ";".join(t + ":" + ",".join(f"{x},{y}" for x, y in vs) for t, vs in sol)
        pre = ",".join(str(j) for j in preplaced_indices(sol, preplaced_count(i)))
        lines.append(
            f'        TangramLevelSpec({i}, "{lv["name"]}", TangramDifficulty.{stage_for(i)}, '
            f'"{enc}", "{pre}", {lv["solutions"]}, {lv["rotation"]}),'
        )
    body = "\n".join(lines)
    src = f'''package com.tamixa.game.tangram

// GENERATED by scripts/tangram/generate_tangram_levels.py — do not edit by hand.
// Every solution was found by an exact-cover solver: the seven tangram pieces tile the silhouette
// with no gaps or overlaps, and no silhouette repeats an earlier one (rotation / mirror included).

/**
 * Raw level row. [solution] = "T:x,y,x,y,...;..." (T = L large, M medium, S small, Q square,
 * P parallelogram; integer lattice, small-triangle leg = 1). [prePlaced] = solution indices placed
 * for the child at the start. [solutionCount] = tilings found by the generator (capped at 200).
 */
internal data class TangramLevelSpec(
    val number: Int,
    val shapeKey: String,
    val difficulty: TangramDifficulty,
    val solution: String,
    val prePlaced: String,
    val solutionCount: Int,
    /** Whole level turned by this many 45-degree steps when shown (e.g. the classic square). */
    val displayRotation: Int = 0,
)

internal object TangramLevelData {{
    val specs: List<TangramLevelSpec> = listOf(
{body}
    )
}}
'''
    KOTLIN_OUT.parent.mkdir(parents=True, exist_ok=True)
    KOTLIN_OUT.write_text(src, encoding="utf-8", newline="\n")


COLORS = {"L": (255, 138, 61), "M": (110, 195, 255), "S": (157, 140, 255), "Q": (126, 217, 196), "P": (255, 77, 141)}


def preview(levels, out):
    from PIL import Image, ImageDraw
    cols = 8
    cell = 150
    scale = 20
    rows = (len(levels) + cols - 1) // cols
    img = Image.new("RGB", (cols * cell, rows * cell), "white")
    d = ImageDraw.Draw(img)
    for i, lv in enumerate(levels):
        ox = (i % cols) * cell + 10
        oy = (i // cols) * cell + 20
        sol = normalise(lv["solution"])
        hy = max(y for _, vs in sol for _, y in vs)
        for t, vs in sol:
            d.polygon([(ox + x * scale, oy + (hy - y) * scale) for x, y in vs], fill=COLORS[t], outline="black")
        d.text(((i % cols) * cell + 4, (i // cols) * cell + 2), f"{i + 1} {lv['name']} ({lv['solutions']})", fill="black")
    img.save(out)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--count", type=int, default=60)
    ap.add_argument("--seed", type=int, default=2026)
    ap.add_argument("--preview")
    ap.add_argument("--no-write", action="store_true")
    args = ap.parse_args()
    levels = build_levels(args.count, args.seed)
    print(f"{len(levels)} levels ({sum(1 for l in levels if l['name'] != 'mystery')} named)")
    if args.preview:
        preview(levels, args.preview)
    if not args.no_write:
        write_kotlin(levels)
        print(f"wrote {KOTLIN_OUT.relative_to(REPO)}")


if __name__ == "__main__":
    sys.exit(main())
