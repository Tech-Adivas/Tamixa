/**
 * Pip, the little helper robot — SVG port of mobile `ui/components/PipRobot.kt` (dome head with a screen face,
 * glowing antenna, small arms, hover glow). Face, arms and extras change with the mood; motion only when [animate].
 */
import { useEffect, useId, useState, type ReactNode } from "react";

export type PipMood =
  | "idle"
  | "happy"
  | "curious"
  | "confused"
  | "thinking"
  | "excited"
  | "teaching"
  | "discovering"
  | "helping"
  | "celebrating"
  | "disappointed"
  | "sleeping";

const C = {
  cyan: "#22D3EE",
  violet: "#8B5CF6",
  leaf: "#4ADE80",
  gold: "#FFC857",
  orange: "#FDBA74",
  coral: "#FB7185",
  body: "#E0F2FE",
  shade: "#7DD3FC",
  screen: "#0F172A",
  eye: "#67E8F9",
};

const W = 100;
const H = 100;
const TAU = Math.PI * 2;
const rad = (deg: number) => (deg * Math.PI) / 180;

/** Compose `drawArc` (degrees, clockwise from 3 o'clock) as an SVG path. */
function arc(cx: number, cy: number, rx: number, ry: number, startDeg: number, sweepDeg: number, useCenter = false): string {
  const a0 = rad(startDeg);
  const a1 = rad(startDeg + sweepDeg);
  const x0 = cx + rx * Math.cos(a0);
  const y0 = cy + ry * Math.sin(a0);
  const x1 = cx + rx * Math.cos(a1);
  const y1 = cy + ry * Math.sin(a1);
  const large = Math.abs(sweepDeg) > 180 ? 1 : 0;
  const sweep = sweepDeg > 0 ? 1 : 0;
  const body = `M${x0} ${y0} A${rx} ${ry} 0 ${large} ${sweep} ${x1} ${y1}`;
  return useCenter ? `M${cx} ${cy} L${x0} ${y0} A${rx} ${ry} 0 ${large} ${sweep} ${x1} ${y1} Z` : body;
}

function sparkle(cx: number, cy: number, r: number, color: string, key?: string | number): ReactNode {
  const d = `M${cx} ${cy - r} Q${cx} ${cy} ${cx + r} ${cy} Q${cx} ${cy} ${cx} ${cy + r} Q${cx} ${cy} ${cx - r} ${cy} Q${cx} ${cy} ${cx} ${cy - r} Z`;
  return <path key={key} d={d} fill={color} />;
}

function Face({ mood, cx, cy, sw, sh, t }: { mood: PipMood; cx: number; cy: number; sw: number; sh: number; t: number }) {
  const ex = sw * 0.22;
  const ey = cy - sh * 0.06;
  const r = sh * 0.14;
  const sWidth = sh * 0.07;
  const blink = (t * 7) % 7 > 6.6;
  const els: ReactNode[] = [];
  let k = 0;
  const roundEye = (x: number, scale = 1) => {
    if (blink && mood === "idle") {
      els.push(<line key={k++} x1={x - r} y1={ey} x2={x + r} y2={ey} stroke={C.eye} strokeWidth={sh * 0.06} strokeLinecap="round" />);
    } else {
      els.push(<circle key={k++} cx={x} cy={ey} r={r * scale} fill={C.eye} />);
      els.push(<circle key={k++} cx={x + r * 0.3} cy={ey - r * 0.3} r={r * 0.35 * scale} fill="#fff" />);
    }
  };
  const strokeArc = (d: string, color = C.eye) => els.push(<path key={k++} d={d} fill="none" stroke={color} strokeWidth={sWidth} strokeLinecap="round" />);
  const happyEye = (x: number) => strokeArc(arc(x, ey + r * 0.4, r, r, 200, 140));
  const sadEye = (x: number) => strokeArc(arc(x, ey - r * 0.6, r, r, 20, 140));
  const flatEye = (x: number, w: number) => els.push(<line key={k++} x1={x - r} y1={ey} x2={x + r} y2={ey} stroke={C.eye} strokeWidth={w} strokeLinecap="round" />);
  switch (mood) {
    case "happy":
    case "helping":
    case "celebrating":
      happyEye(cx - ex);
      happyEye(cx + ex);
      break;
    case "excited":
    case "discovering":
      els.push(sparkle(cx - ex, ey, r * 1.3, C.gold, k++));
      els.push(sparkle(cx + ex, ey, r * 1.3, C.gold, k++));
      break;
    case "curious":
      roundEye(cx - ex, 0.8);
      roundEye(cx + ex, 1.25);
      break;
    case "confused":
      roundEye(cx - ex, 1.1);
      roundEye(cx + ex, 0.7);
      break;
    case "thinking":
      els.push(<circle key={k++} cx={cx - ex + r * 0.4} cy={ey - r * 0.5} r={r * 0.9} fill={C.eye} />);
      els.push(<circle key={k++} cx={cx + ex + r * 0.4} cy={ey - r * 0.5} r={r * 0.9} fill={C.eye} />);
      break;
    case "teaching":
      roundEye(cx - ex);
      roundEye(cx + ex);
      els.push(<line key={k++} x1={cx - ex - r * 1.2} y1={ey - r * 1.5} x2={cx - ex + r} y2={ey - r * 1.8} stroke={C.eye} strokeWidth={sh * 0.04} />);
      break;
    case "disappointed":
      sadEye(cx - ex);
      sadEye(cx + ex);
      break;
    case "sleeping":
      flatEye(cx - ex, sh * 0.05);
      flatEye(cx + ex, sh * 0.05);
      break;
    case "idle":
      roundEye(cx - ex);
      roundEye(cx + ex);
      break;
  }
  // Mouth
  const my = cy + sh * 0.24;
  const mw = sw * 0.16;
  switch (mood) {
    case "happy":
    case "celebrating":
    case "excited":
    case "helping":
    case "discovering":
      els.push(<path key={k++} d={arc(cx, my - mw * 0.1, mw, mw * 0.6, 10, 160, true)} fill={C.eye} />);
      break;
    case "disappointed":
      strokeArc(arc(cx, my + mw * 0.4, mw * 0.7, mw * 0.5, 200, 140));
      break;
    case "confused":
    case "thinking":
      els.push(<line key={k++} x1={cx - mw * 0.6} y1={my} x2={cx + mw * 0.5} y2={my - mw * 0.2} stroke={C.eye} strokeWidth={sh * 0.06} strokeLinecap="round" />);
      break;
    case "curious":
      els.push(<circle key={k++} cx={cx} cy={my} r={mw * 0.3} fill={C.eye} />);
      break;
    case "sleeping":
      els.push(<circle key={k++} cx={cx} cy={my} r={mw * 0.2} fill={C.eye} opacity={0.6} />);
      break;
    default:
      strokeArc(arc(cx, my - mw * 0.1, mw * 0.8, mw * 0.5, 20, 140));
  }
  return <>{els}</>;
}

function PipDrawing({ mood, t, uid }: { mood: PipMood; t: number; uid: string }) {
  const cx = W / 2;
  const wave = Math.sin(t * TAU);
  const armUp =
    mood === "celebrating" || mood === "excited" ? 1 : mood === "teaching" ? 0.6 : mood === "helping" || mood === "discovering" ? 0.3 : mood === "disappointed" || mood === "sleeping" ? -0.3 : 0;
  const swing = mood === "celebrating" || mood === "happy" ? wave * 0.25 : 0;
  const arm = (side: number, raise: number, key: string) => {
    const sx = cx + side * W * 0.2;
    const sy = H * 0.6;
    const angle = Math.PI / 2 + side * (0.5 - raise * 1.6);
    const hx = sx + side * Math.abs(Math.cos(angle)) * W * 0.16;
    const hy = sy + Math.sin(angle) * H * 0.16 * (raise > 0.4 ? -1 : 1);
    return (
      <g key={key}>
        <line x1={sx} y1={sy} x2={hx} y2={hy} stroke={C.shade} strokeWidth={W * 0.055} strokeLinecap="round" />
        <circle cx={hx} cy={hy} r={W * 0.045} fill={C.body} />
      </g>
    );
  };
  const bodyTop = H * 0.52;
  const heartGlow = mood === "sleeping" ? 0.35 : 0.75 + 0.25 * wave;
  const headCy = H * 0.36;
  const headR = W * 0.25;
  const tipX = cx + W * 0.02 * wave;
  const tipY = headCy - headR - H * 0.1;
  const bulb =
    mood === "excited" || mood === "celebrating" || mood === "discovering"
      ? C.gold
      : mood === "confused" || mood === "disappointed"
        ? C.orange
        : mood === "thinking" || mood === "teaching"
          ? C.violet
          : C.cyan;
  const sw = headR * 1.5;
  const sh = headR;
  const sx = cx - sw / 2;
  const sy = headCy - sh * 0.45;

  const extras: ReactNode[] = [];
  switch (mood) {
    case "thinking":
      for (let i = 0; i < 3; i++) extras.push(<circle key={i} cx={cx + W * (0.3 + i * 0.06)} cy={H * (0.2 - i * 0.04)} r={W * 0.02} fill="#fff" opacity={0.5 + 0.5 * ((t * 3 + i) % 1)} />);
      break;
    case "sleeping":
      for (let i = 0; i < 3; i++) {
        const zx = cx + W * (0.28 + i * 0.07);
        const zy = H * (0.22 - i * 0.06) - ((t + i * 0.3) % 1) * H * 0.03;
        const zs = W * (0.035 + i * 0.01);
        extras.push(<path key={i} d={`M${zx} ${zy} L${zx + zs} ${zy} L${zx} ${zy + zs} L${zx + zs} ${zy + zs}`} fill="none" stroke="#fff" strokeOpacity={0.8} strokeWidth={W * 0.012} />);
      }
      break;
    case "celebrating":
    case "excited":
      for (let i = 0; i < 6; i++) {
        const a = (i / 6 + t * 0.3) * TAU;
        const r = W * (0.42 + 0.03 * Math.sin(t * 6 + i));
        extras.push(sparkle(cx + Math.cos(a) * r, H * 0.42 + Math.sin(a) * r * 0.7, W * 0.03, i % 2 === 0 ? C.gold : C.cyan, i));
      }
      break;
    case "confused": {
      const qx = cx + W * 0.33;
      const qy = H * 0.14;
      extras.push(<path key="q" d={arc(qx, qy, W * 0.04, W * 0.04, -180, 270)} fill="none" stroke="#fff" strokeWidth={W * 0.016} strokeLinecap="round" />);
      extras.push(<circle key="d" cx={qx} cy={qy + W * 0.09} r={W * 0.012} fill="#fff" />);
      break;
    }
    case "discovering":
    case "curious": {
      const mx = cx + W * 0.34;
      const my = H * 0.5;
      extras.push(<circle key="g" cx={mx} cy={my} r={W * 0.07} fill="#fff" fillOpacity={0.25} />);
      extras.push(<circle key="r" cx={mx} cy={my} r={W * 0.07} fill="none" stroke={C.gold} strokeWidth={W * 0.016} />);
      extras.push(<line key="h" x1={mx + W * 0.05} y1={my + W * 0.05} x2={mx + W * 0.11} y2={my + W * 0.11} stroke={C.gold} strokeWidth={W * 0.022} strokeLinecap="round" />);
      break;
    }
    case "teaching":
      extras.push(<line key="p" x1={cx - W * 0.36} y1={H * 0.36} x2={cx - W * 0.44} y2={H * 0.18} stroke={C.gold} strokeWidth={W * 0.014} strokeLinecap="round" />);
      break;
    case "helping":
      extras.push(<circle key="l" cx={cx + W * 0.36} cy={H * 0.62} r={W * 0.035} fill={C.leaf} opacity={0.6 + 0.4 * wave} />);
      break;
    default:
      break;
  }

  return (
    <>
      <defs>
        <radialGradient id={`${uid}-glow`} cx={cx} cy={H * 0.93} r={W * 0.32} gradientUnits="userSpaceOnUse">
          <stop offset="0" stopColor={C.cyan} stopOpacity={0.45} />
          <stop offset="1" stopColor={C.cyan} stopOpacity={0} />
        </radialGradient>
        <linearGradient id={`${uid}-body`} x1="0" y1={bodyTop} x2="0" y2={H * 0.86} gradientUnits="userSpaceOnUse">
          <stop offset="0" stopColor={C.body} />
          <stop offset="1" stopColor={C.shade} />
        </linearGradient>
        <radialGradient id={`${uid}-head`} cx={cx - headR * 0.3} cy={headCy - headR * 0.4} r={headR * 1.5} gradientUnits="userSpaceOnUse">
          <stop offset="0" stopColor="#fff" />
          <stop offset="0.5" stopColor={C.body} />
          <stop offset="1" stopColor={C.shade} />
        </radialGradient>
      </defs>
      <ellipse cx={cx} cy={H * 0.93} rx={W * 0.3} ry={H * 0.05} fill={`url(#${uid}-glow)`} />
      {arm(-1, (mood === "teaching" ? 0 : armUp) + swing, "l")}
      {arm(1, armUp - swing, "r")}
      <rect x={cx - W * 0.22} y={bodyTop} width={W * 0.44} height={H * 0.34} rx={W * 0.14} fill={`url(#${uid}-body)`} />
      <rect x={cx - W * 0.16} y={bodyTop + H * 0.03} width={W * 0.18} height={H * 0.05} rx={W * 0.05} fill="#fff" fillOpacity={0.6} />
      <circle cx={cx} cy={H * 0.72} r={W * 0.04} fill={C.coral} opacity={heartGlow} />
      <circle cx={cx} cy={headCy} r={headR} fill={`url(#${uid}-head)`} />
      <line x1={cx} y1={headCy - headR} x2={tipX} y2={tipY} stroke={C.shade} strokeWidth={W * 0.025} strokeLinecap="round" />
      <circle cx={tipX} cy={tipY} r={W * 0.07} fill={bulb} fillOpacity={0.35} />
      <circle cx={tipX} cy={tipY} r={W * 0.035} fill={bulb} />
      <rect x={sx} y={sy} width={sw} height={sh} rx={sh * 0.45} fill={C.screen} />
      <Face mood={mood} cx={cx} cy={sy + sh * 0.48} sw={sw} sh={sh} t={t} />
      {extras}
    </>
  );
}

/** 0..1 loop (1.2 s) driven by requestAnimationFrame while [active]. */
function useLoop(active: boolean, durationMs: number): number {
  const [t, setT] = useState(0);
  useEffect(() => {
    if (!active) return;
    let raf = 0;
    let last = 0;
    const start = performance.now();
    const step = (now: number) => {
      if (now - last > 40) {
        last = now;
        setT(((now - start) % durationMs) / durationMs);
      }
      raf = requestAnimationFrame(step);
    };
    raf = requestAnimationFrame(step);
    return () => cancelAnimationFrame(raf);
  }, [active, durationMs]);
  return active ? t : 0;
}

export function Pip({ mood, size, animate, label = "Pip the robot" }: { mood: PipMood; size: number; animate: boolean; label?: string }) {
  const uid = useId().replace(/:/g, "");
  const t = useLoop(animate, 1200);
  const jump = mood === "celebrating" || mood === "excited" ? 0.16 : 0.08;
  const rotate = mood === "confused" || mood === "curious" ? -6 : mood === "disappointed" ? 3 : 0;
  const hops = animate && mood !== "idle" && mood !== "sleeping";
  return (
    <span
      className={`ab-pip ${animate && mood !== "sleeping" ? "ab-pip--bob" : ""}`}
      style={{ width: size, height: size, ["--ab-pip-bob" as string]: `${-0.04 * size}px` }}
      role="img"
      aria-label={label}
    >
      <span key={mood} className={hops ? "ab-pip-hop" : undefined} style={{ ["--ab-pip-jump" as string]: `${-jump * size}px` }}>
        <svg viewBox={`0 0 ${W} ${H}`} width={size} height={size} style={{ overflow: "visible", transform: `rotate(${rotate}deg)` }} aria-hidden>
          <PipDrawing mood={mood} t={t} uid={uid} />
        </svg>
      </span>
    </span>
  );
}
