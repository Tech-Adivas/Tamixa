/** Word Detective art — port of mobile `WordDetectiveArt.kt`: the detective mascot and the Mystery Picture silhouette. */
import type { CSSProperties } from "react";
import { useReducedMotion } from "../../../kid/useReducedMotion";
import { Mascot } from "../shared/PuzzleUi";

/** One mascot for the whole game; its face changes with what it is doing. */
export type MascotState = "IDLE" | "THINKING" | "TALKING" | "GIVING_HINT" | "CELEBRATING" | "DISCOVERING";

const FACES: Record<MascotState, string> = {
  IDLE: "🧸",
  TALKING: "🧸",
  THINKING: "🤔",
  GIVING_HINT: "🤔",
  CELEBRATING: "🥳",
  DISCOVERING: "🤩",
};

/** Tamixa mascot with a detective magnifying glass. */
export function DetectiveMascot({ size, state = "IDLE", className = "" }: { size: number; state?: MascotState; className?: string }) {
  const reduced = useReducedMotion();
  const motion = reduced ? "" : state === "CELEBRATING" ? "wd-mascot--celebrate" : state === "TALKING" ? "wd-mascot--talk" : "wd-mascot--float";
  return (
    <span className={`wd-mascot ${motion} ${className}`} style={{ width: size, height: size } as CSSProperties} aria-hidden>
      <Mascot size={size * 0.86} emoji={FACES[state]} />
      <span className="wd-mascot-glass" style={{ fontSize: size * 0.34 }}>
        🔍
      </span>
    </span>
  );
}

/** A picture as a solid shadow (Mystery Picture mode): the shape shows but not the picture. */
export function Silhouette({ emoji, size }: { emoji: string; size: number }) {
  return (
    <span className="wd-silhouette" style={{ width: size, height: size, fontSize: size * 0.78 }} aria-hidden>
      {emoji}
    </span>
  );
}
