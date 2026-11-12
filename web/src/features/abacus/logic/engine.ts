/**
 * A Japanese Soroban — 1:1 port of mobile `game/abacus/AbacusEngine.kt`.
 *
 * Each rod has one heaven bead (worth 5) above the beam and four earth beads (worth 1 each) below it. A bead counts
 * only when it touches the beam. Rod 0 is the ones rod (rightmost). Earth beads move as a block, so `earth[rod]` is
 * how many of them touch the beam (0–4). Every function returns a new state; an impossible move leaves it unchanged.
 */
import { AbacusStrings as S } from "../strings";
import type { AbacusOp } from "./questions";

export interface Soroban {
  readonly heaven: readonly boolean[];
  readonly earth: readonly number[];
}

export const DEFAULT_RODS = 5;

const inRod = (s: Soroban, rod: number) => Number.isInteger(rod) && rod >= 0 && rod < s.heaven.length;

export const Sorobans = {
  empty(rods: number = DEFAULT_RODS): Soroban {
    return { heaven: Array.from({ length: rods }, () => false), earth: Array.from({ length: rods }, () => 0) };
  },

  capacity(rods: number = DEFAULT_RODS): number {
    return 10 ** rods - 1;
  },

  /** The beads set to show [value]. */
  of(value: number, rods: number = DEFAULT_RODS): Soroban {
    if (!(value >= 0 && value <= Sorobans.capacity(rods))) throw new Error(`${value} does not fit on ${rods} rods`);
    let s = Sorobans.empty(rods);
    let rest = value;
    for (let rod = 0; rod < rods; rod++) {
      s = Sorobans.withDigit(s, rod, rest % 10);
      rest = Math.trunc(rest / 10);
    }
    return s;
  },

  rods: (s: Soroban) => s.heaven.length,

  /** The digit shown on one rod (0–9); 0 for a rod that does not exist. */
  digit(s: Soroban, rod: number): number {
    return inRod(s, rod) ? (s.heaven[rod] ? 5 : 0) + s.earth[rod] : 0;
  },

  /** The number the beads show, read only from the bead positions. */
  value(s: Soroban): number {
    let acc = 0;
    for (let rod = s.heaven.length - 1; rod >= 0; rod--) acc = acc * 10 + Sorobans.digit(s, rod);
    return acc;
  },

  earthActive(s: Soroban, rod: number, bead: number): boolean {
    return inRod(s, rod) && bead >= 0 && bead <= 3 && bead < s.earth[rod];
  },

  /** Tapping the heaven bead moves it to the beam, or away if it is already there. */
  tapHeaven(s: Soroban, rod: number): Soroban {
    return inRod(s, rod) ? Sorobans.withHeaven(s, rod, !s.heaven[rod]) : s;
  },

  /** Tapping an earth bead away from the beam pushes it (and those between) up; one at the beam pulls it (and those below) down. */
  tapEarth(s: Soroban, rod: number, bead: number): Soroban {
    if (!inRod(s, rod) || bead < 0 || bead > 3) return s;
    return Sorobans.withEarth(s, rod, bead < s.earth[rod] ? bead : bead + 1);
  },

  dragHeaven(s: Soroban, rod: number, towardBeam: boolean): Soroban {
    return inRod(s, rod) ? Sorobans.withHeaven(s, rod, towardBeam) : s;
  },

  dragEarth(s: Soroban, rod: number, bead: number, towardBeam: boolean): Soroban {
    if (!inRod(s, rod) || bead < 0 || bead > 3) return s;
    const count = s.earth[rod];
    return Sorobans.withEarth(s, rod, towardBeam ? Math.max(count, bead + 1) : Math.min(count, bead));
  },

  withHeaven(s: Soroban, rod: number, active: boolean): Soroban {
    if (!inRod(s, rod) || s.heaven[rod] === active) return s;
    const heaven = [...s.heaven];
    heaven[rod] = active;
    return { heaven, earth: s.earth };
  },

  withEarth(s: Soroban, rod: number, count: number): Soroban {
    if (!inRod(s, rod) || !Number.isInteger(count) || count < 0 || count > 4) return s;
    if (s.earth[rod] === count) return s;
    const earth = [...s.earth];
    earth[rod] = count;
    return { heaven: s.heaven, earth };
  },

  withDigit(s: Soroban, rod: number, digit: number): Soroban {
    if (!inRod(s, rod) || !Number.isInteger(digit) || digit < 0 || digit > 9) return s;
    return Sorobans.withEarth(Sorobans.withHeaven(s, rod, digit >= 5), rod, digit % 5);
  },

  /** Every bead away from the beam (the abacus shows 0). */
  cleared(s: Soroban): Soroban {
    return Sorobans.empty(s.heaven.length);
  },

  equals(a: Soroban, b: Soroban): boolean {
    if (a === b) return true;
    if (a.heaven.length !== b.heaven.length) return false;
    for (let i = 0; i < a.heaven.length; i++) if (a.heaven[i] !== b.heaven[i] || a.earth[i] !== b.earth[i]) return false;
    return true;
  },

  /** Place name of a rod in the app language ("ones", "tens", ...). */
  placeName(rod: number): string {
    switch (rod) {
      case 0:
        return S.placeOnes();
      case 1:
        return S.placeTens();
      case 2:
        return S.placeHundreds();
      case 3:
        return S.placeThousands();
      case 4:
        return S.placeTenThousands();
      default:
        return S.placeRod(rod + 1);
    }
  },

  /** Short rod label in the app language ("O", "T", "H", ...). */
  placeShort(rod: number): string {
    switch (rod) {
      case 0:
        return S.placeShortOnes();
      case 1:
        return S.placeShortTens();
      case 2:
        return S.placeShortHundreds();
      case 3:
        return S.placeShortThousands();
      case 4:
        return S.placeShortTenThousands();
      default:
        return `${rod + 1}`;
    }
  },
};

/** Which beads a tutorial step points at. */
export type BeadPart = "none" | "heaven" | "earth" | "both";

/** One step of a worked calculation: the abacus after the step and the rod that changed (or -1). */
export interface AbacusStep {
  soroban: Soroban;
  caption: string;
  rod: number;
  part: BeadPart;
  /** Quotient counted so far in a division (null otherwise). */
  tally: number | null;
}

const pow10 = (n: number) => 10 ** n;

/** Digits of [n], ones first. */
function digitsOf(n: number): number[] {
  if (n === 0) return [0];
  const out: number[] = [];
  for (let x = n; x > 0; x = Math.trunc(x / 10)) out.push(x % 10);
  return out;
}

class Builder {
  state: Soroban;
  readonly steps: AbacusStep[] = [];

  constructor(rods: number) {
    this.state = Sorobans.empty(rods);
  }

  private lastTally(): number | null {
    return this.steps.length ? this.steps[this.steps.length - 1].tally : null;
  }

  set(value: number, caption: string, tally: number | null = null) {
    this.state = Sorobans.of(value, Sorobans.rods(this.state));
    this.steps.push({ soroban: this.state, caption, rod: -1, part: "none", tally });
  }

  note(caption: string, tally: number | null = null) {
    this.steps.push({ soroban: this.state, caption, rod: -1, part: "none", tally: tally ?? this.lastTally() });
  }

  private move(next: Soroban, rod: number, part: BeadPart, caption: string) {
    this.state = next;
    this.steps.push({ soroban: next, caption, rod, part, tally: this.lastTally() });
  }

  private beads(n: number) {
    return n === 1 ? S.oneEarthBead() : S.earthBeads(n);
  }

  /** Adds n × 10^shift, the biggest place first. */
  addNumber(n: number, shift: number) {
    const d = digitsOf(n);
    for (let i = d.length - 1; i >= 0; i--) this.addDigit(i + shift, d[i]);
  }

  /** Takes away n × 10^shift, the biggest place first. */
  subNumber(n: number, shift: number) {
    const d = digitsOf(n);
    for (let i = d.length - 1; i >= 0; i--) this.subDigit(i + shift, d[i]);
  }

  addDigit(rod: number, d: number) {
    if (d === 0) return;
    if (!(rod < Sorobans.rods(this.state))) throw new Error("the answer does not fit on the abacus");
    const c = Sorobans.digit(this.state, rod);
    if (c + d <= 9) {
      this.addDirect(rod, d);
    } else {
      const k = 10 - d;
      this.note(S.methodCarry(Sorobans.placeName(rod), c, d, c + d, k, Sorobans.placeName(rod + 1)));
      this.subDirect(rod, k);
      this.addDigit(rod + 1, 1);
    }
  }

  subDigit(rod: number, d: number) {
    if (d === 0) return;
    const c = Sorobans.digit(this.state, rod);
    if (c >= d) {
      this.subDirect(rod, d);
    } else {
      if (!(rod + 1 < Sorobans.rods(this.state))) throw new Error("the result would be negative");
      this.note(S.methodBorrow(Sorobans.placeName(rod), c, d, Sorobans.placeName(rod + 1), 10 - d));
      this.subDigit(rod + 1, 1);
      this.addDirect(rod, 10 - d);
    }
  }

  /** Adds d to one rod when it fits (c + d ≤ 9), using 5's friend when the earth beads run out. */
  private addDirect(rod: number, d: number) {
    const place = Sorobans.placeName(rod);
    const l = this.state.earth[rod];
    if (d < 5) {
      if (l + d <= 4) {
        this.move(Sorobans.withEarth(this.state, rod, l + d), rod, "earth", S.methodAddDirect(d, place, this.beads(d)));
      } else {
        const f = 5 - d;
        this.move(Sorobans.withHeaven(this.state, rod, true), rod, "heaven", S.methodAddFive(d, place, f));
        this.move(Sorobans.withEarth(this.state, rod, l - f), rod, "earth", S.methodAddFiveThen(this.beads(f), f));
      }
    } else {
      this.move(Sorobans.withHeaven(this.state, rod, true), rod, "heaven", S.methodAddHeaven(d === 5 ? "5" : `${d} = 5 + ${d - 5}`, place));
      if (d > 5) this.move(Sorobans.withEarth(this.state, rod, l + d - 5), rod, "earth", S.methodPushUp(this.beads(d - 5), d - 5));
    }
  }

  /** Takes d from one rod when it has enough (c ≥ d), using 5's friend when there are not enough earth beads. */
  private subDirect(rod: number, d: number) {
    const place = Sorobans.placeName(rod);
    const l = this.state.earth[rod];
    if (d < 5) {
      if (l >= d) {
        this.move(Sorobans.withEarth(this.state, rod, l - d), rod, "earth", S.methodSubDirect(d, place, this.beads(d)));
      } else {
        const f = 5 - d;
        this.move(Sorobans.withEarth(this.state, rod, l + f), rod, "earth", S.methodSubFive(d, place, f, this.beads(f)));
        this.move(Sorobans.withHeaven(this.state, rod, false), rod, "heaven", S.methodSubFiveThen());
      }
    } else {
      this.move(Sorobans.withHeaven(this.state, rod, false), rod, "heaven", S.methodSubHeaven(d === 5 ? "5" : `${d} = 5 + ${d - 5}`, place));
      if (d > 5) this.move(Sorobans.withEarth(this.state, rod, l - (d - 5)), rod, "earth", S.methodPushDown(this.beads(d - 5), d - 5));
    }
  }
}

/**
 * The real Soroban methods, bead move by bead move: direct moves, 5's friends, 10's friends with carrying,
 * borrowing, partial products and place-value repeated subtraction. Every step is an actual bead move.
 */
export const AbacusMethod = {
  steps(op: AbacusOp, a: number, b: number, rods: number = DEFAULT_RODS): AbacusStep[] {
    switch (op) {
      case "add":
        return AbacusMethod.addition(a, b, rods);
      case "sub":
        return AbacusMethod.subtraction(a, b, rods);
      case "mul":
        return AbacusMethod.multiplication(a, b, rods);
      case "div":
        return AbacusMethod.division(a, b, rods);
    }
  },

  addition(a: number, b: number, rods: number = DEFAULT_RODS): AbacusStep[] {
    const x = new Builder(rods);
    x.set(a, S.methodSetFirst(a));
    x.note(S.methodNowAdd(b));
    x.addNumber(b, 0);
    x.note(S.methodAddResult(Sorobans.value(x.state), a, b));
    return x.steps;
  },

  subtraction(a: number, b: number, rods: number = DEFAULT_RODS): AbacusStep[] {
    const x = new Builder(rods);
    x.set(a, S.methodSetStarting(a));
    x.note(S.methodNowTakeAway(b));
    x.subNumber(b, 0);
    x.note(S.methodSubResult(Sorobans.value(x.state), a, b));
    return x.steps;
  },

  multiplication(a: number, b: number, rods: number = DEFAULT_RODS): AbacusStep[] {
    const x = new Builder(rods);
    x.note(S.methodMulStart());
    const da = digitsOf(a);
    const db = digitsOf(b);
    for (let i = da.length - 1; i >= 0; i--) {
      for (let j = db.length - 1; j >= 0; j--) {
        const xa = da[i] * pow10(i);
        const yb = db[j] * pow10(j);
        const p = da[i] * db[j];
        if (p === 0) {
          x.note(S.methodMulZero(da[i], db[j]));
          continue;
        }
        const shift = i + j;
        x.note(S.methodMulPartial(xa, yb, da[i], db[j], p, p * pow10(shift), Sorobans.placeName(shift + (p >= 10 ? 1 : 0))));
        x.addNumber(p, shift);
      }
    }
    x.note(S.methodMulResult(Sorobans.value(x.state), a, b));
    return x.steps;
  },

  /** Multiplication as repeated addition: add [a] to a clear abacus [times] times (the first lesson). */
  repeatedAddition(a: number, times: number, rods: number = DEFAULT_RODS): AbacusStep[] {
    const x = new Builder(rods);
    x.note(S.methodRepeatedStart(a, times));
    for (let n = 1; n <= times; n++) {
      x.note(S.methodRepeatedGroup(a, n, times));
      x.addNumber(a, 0);
    }
    x.note(S.methodRepeatedResult(times, Sorobans.value(x.state), a));
    return x.steps;
  },

  division(a: number, b: number, rods: number = DEFAULT_RODS): AbacusStep[] {
    if (!(b > 0)) throw new Error("cannot divide by zero");
    const x = new Builder(rods);
    x.set(a, S.methodDivSet(a));
    x.note(S.methodDivIntro(a, b));
    let quotient = 0;
    for (let k = digitsOf(a).length - 1; k >= 0; k--) {
      const chunk = b * pow10(k);
      if (chunk > Sorobans.value(x.state)) {
        if (chunk <= a) x.note(S.methodDivNoMoreGroups(chunk, Sorobans.value(x.state), pow10(k)));
        continue;
      }
      while (chunk <= Sorobans.value(x.state)) {
        const group = pow10(k);
        const v = Sorobans.value(x.state);
        x.note(group === 1 ? S.methodDivAtLeastOneGroup(v, chunk, b) : S.methodDivAtLeastGroups(v, chunk, group, b), quotient);
        x.subNumber(chunk, 0);
        quotient += group;
        x.note(quotient === 1 ? S.methodDivTakenOneGroup(b) : S.methodDivTakenGroups(quotient, b), quotient);
      }
    }
    const left = Sorobans.value(x.state);
    x.note(left === 0 ? S.methodDivExact(a, b, quotient) : S.methodDivRemainder(left, a, b, quotient), quotient);
    x.set(quotient, S.methodDivAnswer(quotient), quotient);
    return x.steps;
  },
};
