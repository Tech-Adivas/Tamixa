/** Clock / duration text and the play-route setup — ports of mobile `formatClock`, `formatDuration` and `AbacusSetup`. */
import { AbacusStrings as S } from "./strings";
import { AbacusLevels, AccuracyInfo, type AccuracyDifficulty } from "./logic/questions";
import { RUN_KINDS, type AbacusRunKind } from "./logic/run";

/** mm:ss, rounded up to the next second (so the clock shows 00:01 until the time is really up). */
export function formatClock(ms: number): string {
  const total = Math.max(0, Math.floor((ms + 999) / 1000));
  const m = Math.floor(total / 60);
  const s = total % 60;
  return `${m < 10 ? "0" : ""}${m}:${s < 10 ? "0" : ""}${s}`;
}

export function formatDuration(ms: number): string {
  const total = Math.floor(ms / 1000);
  const h = Math.floor(total / 3600);
  const m = Math.floor((total % 3600) / 60);
  const s = total % 60;
  if (h > 0) return S.durationHoursMinutes(h, m);
  if (m > 0) return S.durationMinutesSeconds(m, s);
  return S.durationSeconds(s);
}

/** What to play. Parsed from the route: `level/<n>`, `time-attack/0`, `accuracy/<easy|medium|hard>-<0|1>`, `endless/0`, `daily/<official|practice>`. */
export type AbacusSetup =
  | { kind: "level"; level: number }
  | { kind: "time-attack" }
  | { kind: "accuracy"; difficulty: AccuracyDifficulty; timed: boolean }
  | { kind: "endless" }
  | { kind: "daily"; practice: boolean };

export function parseSetup(mode: string, arg: string): AbacusSetup {
  const kind = (RUN_KINDS as readonly string[]).includes(mode) ? (mode as AbacusRunKind) : null;
  switch (kind) {
    case "level": {
      const n = /^-?\d+$/.test(arg) ? Number(arg) : 1;
      return { kind: "level", level: Math.min(AbacusLevels.COUNT, Math.max(1, n)) };
    }
    case "accuracy":
      return { kind: "accuracy", difficulty: AccuracyInfo.byKey(arg.split("-")[0]), timed: arg.endsWith("-1") };
    case "endless":
      return { kind: "endless" };
    case "daily":
      return { kind: "daily", practice: arg === "practice" };
    default:
      return { kind: "time-attack" };
  }
}

export function setupRoute(setup: AbacusSetup): [string, string] {
  switch (setup.kind) {
    case "level":
      return ["level", `${setup.level}`];
    case "time-attack":
      return ["time-attack", "0"];
    case "accuracy":
      return ["accuracy", `${setup.difficulty}-${setup.timed ? 1 : 0}`];
    case "endless":
      return ["endless", "0"];
    case "daily":
      return ["daily", setup.practice ? "practice" : "official"];
  }
}
