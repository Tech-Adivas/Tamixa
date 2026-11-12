/**
 * The interactive Soroban — SVG port of mobile `ui/screen/abacus/AbacusSoroban.kt`. Players tap a bead to move it
 * (with the beads it pushes), or drag it towards or away from the beam. The number shown is always read from the
 * bead positions (`Sorobans.value`).
 *
 * `onChange` null makes a display-only board (tutorial demos, decoration). `highlightRods` and `highlightPart`
 * point at beads in tutorials.
 *
 * Web addition: every rod is also a keyboard "spin button" (Tab to a rod, ↑ / ↓ add or take 1, digits 0–9 set the
 * rod, Backspace clears it, ← / → move between rods), so the game is playable without a pointer.
 */
import { memo, useEffect, useId, useRef, useState, type KeyboardEvent as ReactKeyboardEvent, type PointerEvent as ReactPointerEvent } from "react";
import { AbacusStrings as S } from "../strings";
import { Sorobans, type BeadPart, type Soroban } from "../logic/engine";
import { BOARD_FRAME, boardGeometry } from "./geometry";

const DRAG_SLOP = 10;
const EMPTY: readonly number[] = [];

interface Gesture {
  pointerId: number;
  rod: number;
  heaven: boolean;
  bead: number;
  lastY: number;
  travel: number;
  moved: boolean;
}

export interface SorobanBoardProps {
  state: Soroban;
  onChange: ((next: Soroban) => void) | null;
  animate: boolean;
  height?: number;
  highlightRods?: readonly number[];
  highlightPart?: BeadPart;
  showLabels?: boolean;
  showDigits?: boolean;
  enabled?: boolean;
}

/** Width of an element in CSS px (so the SVG is drawn 1:1 and beads keep their shape at every screen size). */
function useWidth(initial: number): [React.RefObject<HTMLDivElement>, number] {
  const ref = useRef<HTMLDivElement>(null);
  const [width, setWidth] = useState(initial);
  useEffect(() => {
    const el = ref.current;
    if (!el) return;
    const measure = () => {
      const w = el.getBoundingClientRect().width;
      if (w > 0) setWidth(Math.round(w));
    };
    measure();
    if (typeof ResizeObserver === "undefined") return;
    const ro = new ResizeObserver(measure);
    ro.observe(el);
    return () => ro.disconnect();
  }, []);
  return [ref, width];
}

export const SorobanBoard = memo(function SorobanBoard({
  state,
  onChange,
  animate,
  height = 250,
  highlightRods = EMPTY,
  highlightPart = "none",
  showLabels = true,
  showDigits = false,
  enabled = true,
}: SorobanBoardProps) {
  const uid = useId().replace(/:/g, "");
  const rods = Sorobans.rods(state);
  const [boxRef, width] = useWidth(328);
  const g = boardGeometry(width, height, rods, BOARD_FRAME);
  const interactive = onChange != null && enabled;

  const latest = useRef(state);
  latest.current = state;
  const change = useRef(onChange);
  change.current = onChange;
  const isEnabled = useRef(enabled);
  isEnabled.current = enabled;
  const gesture = useRef<Gesture | null>(null);
  const rodRefs = useRef<(HTMLDivElement | null)[]>([]);

  const emit = (next: Soroban) => {
    if (!Sorobans.equals(next, latest.current)) {
      latest.current = next;
      change.current?.(next);
    }
  };

  const onPointerDown = (e: ReactPointerEvent<SVGSVGElement>) => {
    if (!change.current || !isEnabled.current || gesture.current) return;
    if (e.pointerType === "mouse" && e.button !== 0) return;
    const rect = e.currentTarget.getBoundingClientRect();
    if (rect.width === 0 || rect.height === 0) return;
    const x = ((e.clientX - rect.left) * width) / rect.width;
    const y = ((e.clientY - rect.top) * height) / rect.height;
    const rod = g.rodAt(x);
    if (rod == null) return;
    const heaven = y < g.beamTop;
    if (!heaven && y < g.beamBottom) return;
    const bead = heaven ? 0 : g.earthBeadAt(y, latest.current.earth[rod]);
    gesture.current = { pointerId: e.pointerId, rod, heaven, bead, lastY: e.clientY, travel: 0, moved: false };
    e.currentTarget.setPointerCapture?.(e.pointerId);
    e.preventDefault();
  };

  const onPointerMove = (e: ReactPointerEvent<SVGSVGElement>) => {
    const gs = gesture.current;
    if (!gs || gs.pointerId !== e.pointerId) return;
    gs.travel += e.clientY - gs.lastY;
    gs.lastY = e.clientY;
    if (Math.abs(gs.travel) > DRAG_SLOP) {
      // Heaven: down is towards the beam. Earth: up is towards the beam.
      const toward = gs.heaven ? gs.travel > 0 : gs.travel < 0;
      emit(gs.heaven ? Sorobans.dragHeaven(latest.current, gs.rod, toward) : Sorobans.dragEarth(latest.current, gs.rod, gs.bead, toward));
      gs.moved = true;
      gs.travel = 0;
    }
  };

  const endGesture = (e: ReactPointerEvent<SVGSVGElement>, tap: boolean) => {
    const gs = gesture.current;
    if (!gs || gs.pointerId !== e.pointerId) return;
    gesture.current = null;
    if (tap && !gs.moved && change.current && isEnabled.current) {
      emit(gs.heaven ? Sorobans.tapHeaven(latest.current, gs.rod) : Sorobans.tapEarth(latest.current, gs.rod, gs.bead));
    }
  };

  const onRodKey = (rod: number) => (e: ReactKeyboardEvent<HTMLDivElement>) => {
    if (!change.current || !isEnabled.current || e.altKey || e.ctrlKey || e.metaKey) return;
    const digit = Sorobans.digit(latest.current, rod);
    let next: number | null = null;
    if (e.key === "ArrowUp" || e.key === "+") next = Math.min(9, digit + 1);
    else if (e.key === "ArrowDown" || e.key === "-") next = Math.max(0, digit - 1);
    else if (e.key === "Backspace" || e.key === "Delete" || e.key === "Home") next = 0;
    else if (e.key === "End") next = 9;
    else if (/^[0-9]$/.test(e.key)) next = Number(e.key);
    else if (e.key === "ArrowLeft") rodRefs.current[Math.min(rods - 1, rod + 1)]?.focus();
    else if (e.key === "ArrowRight") rodRefs.current[Math.max(0, rod - 1)]?.focus();
    else return;
    e.preventDefault();
    if (next != null) emit(Sorobans.withDigit(latest.current, rod, next));
  };

  const beadW = g.beadW;
  const beadH = g.bead * 0.92;
  const beadPoints = [
    [-beadW / 2, 0],
    [-beadW * 0.22, -beadH / 2],
    [beadW * 0.22, -beadH / 2],
    [beadW / 2, 0],
    [beadW * 0.22, beadH / 2],
    [-beadW * 0.22, beadH / 2],
  ]
    .map(([x, y]) => `${x.toFixed(2)},${y.toFixed(2)}`)
    .join(" ");
  const beamH = g.beamBottom - g.beamTop;
  const rodList = Array.from({ length: rods }, (_, rod) => rod);
  const glows = (rod: number) => highlightRods.includes(rod);
  const pulseClass = animate ? " ab-pulse" : "";

  const bead = (rod: number, key: string, y: number, heaven: boolean, active: boolean, ring: boolean) => (
    <g key={key} className={animate ? "ab-bead ab-bead--anim" : "ab-bead"} style={{ transform: `translate(${g.centerX(rod).toFixed(2)}px, ${y.toFixed(2)}px)` }}>
      <polygon points={beadPoints} fill={`url(#${uid}-${heaven ? "h" : "e"}${active ? "1" : "0"})`} />
      <line x1={-beadW * 0.18} y1={-beadH * 0.3} x2={beadW * 0.14} y2={-beadH * 0.3} stroke="#fff" strokeOpacity={active ? 0.55 : 0.35} strokeWidth={beadH * 0.09} />
      <polygon points={beadPoints} fill="none" stroke="#000" strokeOpacity={0.12} strokeWidth={1} />
      {ring ? <polygon points={beadPoints} fill="none" stroke="#7B61FF" strokeWidth={3} strokeLinejoin="round" className={`ab-ring${pulseClass}`} /> : null}
    </g>
  );

  const label = S.abacusShowing(Sorobans.value(state));
  return (
    <div className="ab-soroban">
      <div
        ref={boxRef}
        className="ab-soroban-box"
        style={{ height }}
        role={interactive ? "group" : "img"}
        aria-label={label}
      >
        <svg
          width={width}
          height={height}
          viewBox={`0 0 ${width} ${height}`}
          className={`ab-soroban-svg${interactive ? " ab-soroban-svg--live" : ""}`}
          aria-hidden
          focusable="false"
          onPointerDown={onPointerDown}
          onPointerMove={onPointerMove}
          onPointerUp={(e) => endGesture(e, true)}
          onPointerCancel={(e) => endGesture(e, false)}
        >
          <defs>
            <linearGradient id={`${uid}-frame`} x1="0" y1="0" x2="0" y2="1">
              <stop offset="0" stopColor="#4B3A8C" />
              <stop offset="1" stopColor="#2E2463" />
            </linearGradient>
            <linearGradient id={`${uid}-inner`} x1="0" y1="0" x2="0" y2="1">
              <stop offset="0" stopColor="#FFFBF2" />
              <stop offset="1" stopColor="#FFF1D6" />
            </linearGradient>
            <linearGradient id={`${uid}-h1`} x1="0" y1="0" x2="0" y2="1">
              <stop offset="0" stopColor="#FFC15E" />
              <stop offset="0.5" stopColor="#FF9F1C" />
              <stop offset="1" stopColor="#E2711D" />
            </linearGradient>
            <linearGradient id={`${uid}-h0`} x1="0" y1="0" x2="0" y2="1">
              <stop offset="0" stopColor="#FFE2B0" />
              <stop offset="0.5" stopColor="#F5C27A" />
              <stop offset="1" stopColor="#D9A35C" />
            </linearGradient>
            <linearGradient id={`${uid}-e1`} x1="0" y1="0" x2="0" y2="1">
              <stop offset="0" stopColor="#7BE3D9" />
              <stop offset="0.5" stopColor="#2EC4B6" />
              <stop offset="1" stopColor="#138A80" />
            </linearGradient>
            <linearGradient id={`${uid}-e0`} x1="0" y1="0" x2="0" y2="1">
              <stop offset="0" stopColor="#CDEFEA" />
              <stop offset="0.5" stopColor="#9FD6CF" />
              <stop offset="1" stopColor="#7DBDB5" />
            </linearGradient>
          </defs>
          <rect width={width} height={height} rx={14} fill={`url(#${uid}-frame)`} />
          <rect x={g.left} y={g.top} width={g.innerW} height={g.innerH} rx={8} fill={`url(#${uid}-inner)`} />
          {rodList.map((rod) => {
            const x = g.centerX(rod);
            return (
              <g key={rod}>
                {glows(rod) ? (
                  <rect x={x - g.colW / 2 + 2} y={g.top + 1} width={g.colW - 4} height={g.innerH - 2} rx={7} fill="#FFD166" className={`ab-rod-glow${pulseClass}`} />
                ) : null}
                <line x1={x} y1={g.top + 2} x2={x} y2={g.top + g.innerH - 2} stroke="#B89B6A" strokeWidth={g.bead * 0.14} />
              </g>
            );
          })}
          <rect x={g.left - 1} y={g.beamTop} width={g.innerW + 2} height={beamH} rx={3} fill={`url(#${uid}-frame)`} />
          {/* Unit dots on the ones and thousands rods, like a real Soroban. */}
          {[0, 3].filter((rod) => rod < rods).map((rod) => (
            <circle key={rod} cx={g.centerX(rod)} cy={(g.beamTop + g.beamBottom) / 2} r={beamH * 0.22} fill="#fff" fillOpacity={0.9} />
          ))}
          {rodList.map((rod) => {
            const glow = glows(rod);
            const heavenRing = glow && (highlightPart === "heaven" || highlightPart === "both");
            const earthRing = glow && (highlightPart === "earth" || highlightPart === "both");
            return (
              <g key={rod}>
                {bead(rod, "h", g.heavenY(state.heaven[rod] ? 1 : 0), true, state.heaven[rod], heavenRing)}
                {[0, 1, 2, 3].map((i) => {
                  const active = i < state.earth[rod];
                  return bead(rod, `e${i}`, g.earthY(i, active ? 1 : 0), false, active, earthRing);
                })}
              </g>
            );
          })}
        </svg>
        {interactive
          ? rodList.map((rod) => (
              <div
                key={rod}
                ref={(el) => {
                  rodRefs.current[rod] = el;
                }}
                className="ab-rod-key"
                style={{ left: g.centerX(rod) - g.colW / 2, top: g.top, width: g.colW, height: g.innerH }}
                role="spinbutton"
                tabIndex={0}
                aria-label={Sorobans.placeName(rod)}
                aria-valuemin={0}
                aria-valuemax={9}
                aria-valuenow={Sorobans.digit(state, rod)}
                onKeyDown={onRodKey(rod)}
              />
            ))
          : null}
      </div>
      {showLabels ? (
        <div className="ab-soroban-labels" aria-hidden>
          {[...rodList].reverse().map((rod) => (
            <span key={rod} className={glows(rod) ? "ab-rod-label ab-rod-label--hot" : "ab-rod-label"}>
              {showDigits ? <b>{Sorobans.digit(state, rod)}</b> : null}
              <small>{Sorobans.placeShort(rod)}</small>
            </span>
          ))}
        </div>
      ) : null}
    </div>
  );
});
