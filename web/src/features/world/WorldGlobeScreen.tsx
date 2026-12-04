/**
 * General Knowledge → World (mobile `WorldGlobeScreen`): a globe the child spins by dragging (with a little
 * momentum) and taps to pick a continent. The globe turns to the picked continent and a card offers its
 * question-and-answer cards. Turns slowly by itself when idle (not with reduced motion). Drawn on a canvas
 * from the bundled outlines; the rotation lives in refs, so spinning never re-renders React.
 * The continent buttons under the globe do the same as tapping, for keyboards and screen readers.
 */
import { useCallback, useEffect, useRef, useState, type KeyboardEvent, type PointerEvent } from "react";
import { useNavigate } from "react-router-dom";
import { BookOpen, CheckCircle2 } from "lucide-react";
import { Page, PrimaryButton, ScreenHeader } from "../../kid/ui";
import { KidPaths } from "../../kid/paths";
import { useStore } from "../../kid/storage";
import { useReducedMotion } from "../../kid/useReducedMotion";
import { contentLang, WorldStrings } from "./strings";
import {
  CONTINENTS,
  continentNearTap,
  loadQuestionCounts,
  loadShapes,
  lonDelta,
  projectGlobe,
  worldProgress,
  type Continent,
  type ContinentId,
  type ContinentShape,
  type WorldProgress,
} from "./world";
import "./world.css";

/** Starting view: India / Asia in front, tilted a little to show the north. */
const START_LON = 80;
const START_LAT = 18;
const MAX_TILT = 65;
const SPIN_DEG_PER_SECOND = 7;
const TURN_MS = 700;
const RAD_TO_DEG = 180 / Math.PI;

const OCEAN_DEEP = "#0d3b7a";
const GOLD = "#f5c518";

function mix(a: string, b: string, t: number): string {
  const pa = [1, 3, 5].map((i) => parseInt(a.slice(i, i + 2), 16));
  const pb = [1, 3, 5].map((i) => parseInt(b.slice(i, i + 2), 16));
  return `rgb(${pa.map((v, i) => Math.round(v + (pb[i] - v) * t)).join(",")})`;
}

interface DrawState {
  lon0: number;
  lat0: number;
  shapes: ContinentShape[];
  selected: Continent | null;
  counts: Partial<Record<ContinentId, number>>;
  progress: WorldProgress;
  lang: "ta" | "en";
}

/** Draws the globe into a square canvas of CSS size `size` (port of the mobile Canvas drawing). */
function drawGlobe(ctx: CanvasRenderingContext2D, size: number, s: DrawState) {
  const r = size / 2;
  const toScreen = (x: number, y: number): [number, number] => [r + x * r, r - y * r];
  ctx.clearRect(0, 0, size, size);

  // Ocean.
  ctx.beginPath();
  ctx.arc(r, r, r, 0, Math.PI * 2);
  ctx.fillStyle = OCEAN_DEEP;
  ctx.fill();

  // Faint latitude / longitude grid.
  ctx.strokeStyle = "rgba(255,255,255,0.09)";
  ctx.lineWidth = 1;
  const gridLine = (pts: [number, number][]) => {
    ctx.beginPath();
    let pen = false;
    for (const [lo, la] of pts) {
      const p = projectGlobe(lo, la, s.lon0, s.lat0);
      if (p.z > 0) {
        const [x, y] = toScreen(p.x, p.y);
        if (pen) ctx.lineTo(x, y);
        else ctx.moveTo(x, y);
        pen = true;
      } else pen = false;
    }
    ctx.stroke();
  };
  for (let m = -180; m < 180; m += 30) gridLine(Array.from({ length: 31 }, (_, i) => [m, -90 + i * 6] as [number, number]));
  for (let pa = -60; pa <= 60; pa += 30) gridLine(Array.from({ length: 61 }, (_, i) => [-180 + i * 6, pa] as [number, number]));

  // Land. Points on the far side are pulled onto the rim so half-visible land still closes nicely.
  for (const shape of s.shapes) {
    const path = new Path2D();
    for (const ring of shape.rings) {
      const n = ring.length / 2;
      let anyVisible = false;
      for (let i = 0; i < n; i++) {
        if (projectGlobe(ring[2 * i], ring[2 * i + 1], s.lon0, s.lat0).z > 0) {
          anyVisible = true;
          break;
        }
      }
      if (!anyVisible) continue;
      for (let i = 0; i < n; i++) {
        const p = projectGlobe(ring[2 * i], ring[2 * i + 1], s.lon0, s.lat0);
        let { x, y } = p;
        if (p.z < 0) {
          const len = Math.max(1e-4, Math.sqrt(x * x + y * y));
          x /= len;
          y /= len;
        }
        const [sx, sy] = toScreen(x, y);
        if (i === 0) path.moveTo(sx, sy);
        else path.lineTo(sx, sy);
      }
      path.closePath();
    }
    const c = shape.continent;
    const total = s.counts[c.id] ?? 0;
    const done = total > 0 && (s.progress[c.id] ?? 0) >= total;
    ctx.fillStyle = s.selected?.id === c.id ? mix(c.color, "#ffffff", 0.25) : s.selected ? mix(c.color, OCEAN_DEEP, 0.35) : c.color;
    ctx.fill(path);
    if (s.selected?.id === c.id) {
      ctx.strokeStyle = "#ffffff";
      ctx.lineWidth = 2.2;
    } else if (done) {
      ctx.strokeStyle = GOLD;
      ctx.lineWidth = 1.6;
    } else {
      ctx.strokeStyle = "rgba(0,0,0,0.18)";
      ctx.lineWidth = 0.6;
    }
    ctx.stroke(path);
  }

  // A flat rim so the disc still reads as a globe (solid colours only, no shading gradients).
  ctx.beginPath();
  ctx.arc(r, r, r - 1, 0, Math.PI * 2);
  ctx.lineWidth = 2;
  ctx.strokeStyle = "rgba(0,0,0,0.35)";
  ctx.stroke();

  // Continent names on the front of the globe.
  ctx.textAlign = "center";
  ctx.textBaseline = "middle";
  ctx.font = `800 ${Math.max(11, size * 0.034)}px "Nunito", "Noto Serif Tamil", "Nirmala UI", sans-serif`;
  for (const c of CONTINENTS) {
    const p = projectGlobe(c.focusLon, c.focusLat, s.lon0, s.lat0);
    if (p.z < 0.3) continue;
    const [x, y] = toScreen(p.x, p.y);
    ctx.globalAlpha = Math.min(1, Math.max(0, (p.z - 0.3) / 0.4));
    const label = s.lang === "ta" ? c.ta : c.en;
    ctx.lineWidth = 3;
    ctx.strokeStyle = "rgba(0,0,0,0.55)";
    ctx.strokeText(label, x, y);
    ctx.fillStyle = "#ffffff";
    ctx.fillText(label, x, y);
  }
  ctx.globalAlpha = 1;
}

export default function WorldGlobeScreen() {
  const navigate = useNavigate();
  const reduced = useReducedMotion();
  const lang = contentLang();
  const progress = useStore(worldProgress);
  const [shapes, setShapes] = useState<ContinentShape[]>([]);
  const [counts, setCounts] = useState<Partial<Record<ContinentId, number>>>({});
  const [selected, setSelected] = useState<Continent | null>(null);

  const canvasRef = useRef<HTMLCanvasElement>(null);
  const wrapRef = useRef<HTMLDivElement>(null);
  const view = useRef({ lon: START_LON, lat: START_LAT, vLon: 0, vLat: 0 });
  const drag = useRef<{ id: number; x: number; y: number; startX: number; startY: number; t: number; moved: boolean } | null>(null);
  const turn = useRef<{ fromLon: number; fromLat: number; dLon: number; toLat: number; start: number } | null>(null);
  const sizeRef = useRef(0);
  const drawRef = useRef<() => void>(() => {});

  useEffect(() => {
    let alive = true;
    void Promise.all([loadShapes(), loadQuestionCounts()]).then(([s, c]) => {
      if (!alive) return;
      setShapes(s);
      setCounts(c);
    });
    return () => {
      alive = false;
    };
  }, []);

  // Redraw with the latest React state (selection, progress, shapes).
  drawRef.current = () => {
    const canvas = canvasRef.current;
    const ctx = canvas?.getContext("2d");
    if (!canvas || !ctx || sizeRef.current === 0) return;
    const dpr = window.devicePixelRatio || 1;
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    drawGlobe(ctx, sizeRef.current, { lon0: view.current.lon, lat0: view.current.lat, shapes, selected, counts, progress, lang });
  };

  // Canvas size follows its box, sharp on high-density screens.
  useEffect(() => {
    const wrap = wrapRef.current;
    const canvas = canvasRef.current;
    if (!wrap || !canvas) return;
    const fit = () => {
      const size = Math.floor(wrap.clientWidth);
      const dpr = window.devicePixelRatio || 1;
      sizeRef.current = size;
      canvas.width = size * dpr;
      canvas.height = size * dpr;
      canvas.style.width = `${size}px`;
      canvas.style.height = `${size}px`;
      drawRef.current();
    };
    fit();
    const ro = new ResizeObserver(fit);
    ro.observe(wrap);
    return () => ro.disconnect();
  }, []);

  useEffect(() => {
    drawRef.current();
  }, [shapes, selected, counts, progress, lang]);

  // One animation loop: the turn to a picked continent, momentum after a drag, and the idle spin.
  useEffect(() => {
    let raf = 0;
    let last = performance.now();
    const tick = (now: number) => {
      const dt = Math.min(0.05, (now - last) / 1000);
      last = now;
      const v = view.current;
      let changed = false;
      const tw = turn.current;
      if (tw) {
        const k = Math.min(1, (now - tw.start) / TURN_MS);
        const e = k < 0.5 ? 2 * k * k : 1 - Math.pow(-2 * k + 2, 2) / 2;
        v.lon = tw.fromLon + tw.dLon * e;
        v.lat = tw.fromLat + (tw.toLat - tw.fromLat) * e;
        if (k >= 1) turn.current = null;
        changed = true;
      } else if (!drag.current) {
        if (Math.abs(v.vLon) > 0.5 || Math.abs(v.vLat) > 0.5) {
          v.lon += v.vLon * dt;
          v.lat = Math.max(-MAX_TILT, Math.min(MAX_TILT, v.lat + v.vLat * dt));
          const decay = Math.pow(0.04, dt);
          v.vLon *= decay;
          v.vLat *= decay;
          changed = true;
        } else if (!reduced && !selected && document.visibilityState === "visible") {
          v.lon -= SPIN_DEG_PER_SECOND * dt;
          changed = true;
        }
      }
      if (changed) drawRef.current();
      raf = requestAnimationFrame(tick);
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [reduced, selected]);

  const pick = useCallback(
    (c: Continent) => {
      setSelected(c);
      const v = view.current;
      v.vLon = 0;
      v.vLat = 0;
      const toLat = Math.max(-55, Math.min(55, c.focusLat));
      if (reduced) {
        v.lon = c.focusLon;
        v.lat = toLat;
        turn.current = null;
      } else {
        turn.current = { fromLon: v.lon, fromLat: v.lat, dLon: lonDelta(v.lon, c.focusLon), toLat, start: performance.now() };
      }
    },
    [reduced],
  );

  const onPointerDown = (e: PointerEvent<HTMLCanvasElement>) => {
    e.currentTarget.setPointerCapture(e.pointerId);
    turn.current = null;
    view.current.vLon = 0;
    view.current.vLat = 0;
    drag.current = { id: e.pointerId, x: e.clientX, y: e.clientY, startX: e.clientX, startY: e.clientY, t: performance.now(), moved: false };
  };

  const onPointerMove = (e: PointerEvent<HTMLCanvasElement>) => {
    const d = drag.current;
    if (!d || d.id !== e.pointerId) return;
    const r = sizeRef.current / 2 || 1;
    const dx = e.clientX - d.x;
    const dy = e.clientY - d.y;
    if (Math.hypot(e.clientX - d.startX, e.clientY - d.startY) > 6) d.moved = true;
    const now = performance.now();
    const dt = Math.max(0.008, (now - d.t) / 1000);
    const v = view.current;
    const dLon = -(dx / r) * RAD_TO_DEG;
    const dLat = (dy / r) * RAD_TO_DEG;
    v.lon += dLon;
    v.lat = Math.max(-MAX_TILT, Math.min(MAX_TILT, v.lat + dLat));
    v.vLon = dLon / dt;
    v.vLat = dLat / dt;
    d.x = e.clientX;
    d.y = e.clientY;
    d.t = now;
    drawRef.current();
  };

  const onPointerUp = (e: PointerEvent<HTMLCanvasElement>) => {
    const d = drag.current;
    if (!d || d.id !== e.pointerId) return;
    drag.current = null;
    const v = view.current;
    if (!d.moved) {
      v.vLon = 0;
      v.vLat = 0;
      const rect = e.currentTarget.getBoundingClientRect();
      const r = rect.width / 2;
      const x = (e.clientX - rect.left - r) / r;
      const y = -(e.clientY - rect.top - r) / r;
      const hit = continentNearTap(shapes, x, y, v.lon, v.lat);
      if (hit) pick(hit);
      else setSelected(null);
      return;
    }
    if (reduced || performance.now() - d.t > 120) {
      v.vLon = 0;
      v.vLat = 0;
    } else {
      // Keep a little momentum, capped so a flick never spins wildly.
      v.vLon = Math.max(-240, Math.min(240, v.vLon));
      v.vLat = Math.max(-120, Math.min(120, v.vLat));
    }
  };

  const onKeyDown = (e: KeyboardEvent<HTMLCanvasElement>) => {
    const v = view.current;
    const step = 12;
    if (e.key === "ArrowLeft") v.lon += step;
    else if (e.key === "ArrowRight") v.lon -= step;
    else if (e.key === "ArrowUp") v.lat = Math.min(MAX_TILT, v.lat + step);
    else if (e.key === "ArrowDown") v.lat = Math.max(-MAX_TILT, v.lat - step);
    else return;
    e.preventDefault();
    turn.current = null;
    drawRef.current();
  };

  const total = selected ? counts[selected.id] ?? 0 : 0;
  const read = selected ? Math.min(progress[selected.id] ?? 0, total) : 0;
  const startLabel = read === 0 ? WorldStrings.startReading() : read >= total ? WorldStrings.readAgain() : WorldStrings.continueReading();

  return (
    <Page className="wg">
      <ScreenHeader title={WorldStrings.title()} subtitle={WorldStrings.gk()} onBack={() => navigate(-1)} />
      <p className="wg-hint">{WorldStrings.hint()}</p>

      <div className="wg-space">
        <div className="wg-globe" ref={wrapRef}>
          <canvas
            ref={canvasRef}
            className="wg-canvas"
            role="img"
            tabIndex={0}
            aria-label={`${WorldStrings.globeLabel()} ${WorldStrings.keyboardHint()}`}
            onPointerDown={onPointerDown}
            onPointerMove={onPointerMove}
            onPointerUp={onPointerUp}
            onPointerCancel={() => {
              drag.current = null;
            }}
            onKeyDown={onKeyDown}
          />
        </div>

        {selected && (
          <section className="wg-card" aria-live="polite" aria-labelledby="wg-card-title">
            <span className="wg-swatch" style={{ background: selected.color }} aria-hidden />
            <div className="wg-card-text">
              <h2 id="wg-card-title" lang={lang}>
                {lang === "ta" ? selected.ta : selected.en}
              </h2>
              {total > 0 ? (
                <>
                  <p>{WorldStrings.cardsCount(total)}</p>
                  <p className="wg-read">
                    {read >= total ? (
                      <>
                        <CheckCircle2 size={16} aria-hidden /> {WorldStrings.allRead()}
                      </>
                    ) : (
                      WorldStrings.readSoFar(read, total)
                    )}
                  </p>
                </>
              ) : (
                <p>{WorldStrings.comingSoon()}</p>
              )}
            </div>
            {total > 0 && (
              <PrimaryButton variant="gold" onClick={() => navigate(KidPaths.worldContinent(selected.id))}>
                <BookOpen size={18} aria-hidden /> {startLabel}
              </PrimaryButton>
            )}
          </section>
        )}
      </div>

      <ul className="wg-list" aria-label={WorldStrings.continentsLabel()}>
        {CONTINENTS.map((c) => {
          const n = counts[c.id] ?? 0;
          const done = n > 0 && (progress[c.id] ?? 0) >= n;
          return (
            <li key={c.id}>
              <button type="button" className="wg-chip" aria-pressed={selected?.id === c.id} onClick={() => pick(c)}>
                <span className="wg-dot" style={{ background: c.color }} aria-hidden />
                <span lang={lang}>{lang === "ta" ? c.ta : c.en}</span>
                {done && <CheckCircle2 size={14} aria-hidden />}
              </button>
            </li>
          );
        })}
      </ul>
    </Page>
  );
}
