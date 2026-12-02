/**
 * Animated, looping illustration of one tutorial step (mobile `CraftSceneView`): the paper moves/folds, a dotted fold
 * line, a drawn arrow, a guiding hand, a soft highlight and a sparkle when the result appears. Loops until the child
 * moves on; never advances anything itself. `replayToken` restarts from the beginning; `paused` freezes the frame.
 * With reduced motion, the finished state is shown still, with the guides.
 */
import { useEffect, useRef } from "react";
import { lerpP, motionOf, sceneProgress, smooth } from "./helpers";
import { argbToCss, type CraftScene, type GuideMark, type P, type SceneShape } from "./model";

/** Mobile `TamixaPastel.ink`. */
const INK = "30, 27, 75";

type At = (p: P) => { x: number; y: number };

function drawShape(ctx: CanvasRenderingContext2D, shape: SceneShape, m: number, t: number, at: At) {
  const alpha = shape.appears ? smooth((t - 0.6) / 0.15) : 1;
  if (alpha <= 0) return;
  const to = shape.to;
  const pts = to ? shape.points.map((a, i) => lerpP(a, to[i] ?? a, m)) : shape.points;
  if (pts.length === 0) return;
  ctx.fillStyle = argbToCss(shape.color, alpha);
  ctx.strokeStyle = `rgba(${INK}, ${0.28 * alpha})`;
  ctx.lineWidth = 1.5;
  ctx.beginPath();
  if (shape.oval) {
    const xs = pts.map((p) => p.x);
    const ys = pts.map((p) => p.y);
    const a = at({ x: Math.min(...xs), y: Math.min(...ys) });
    const b = at({ x: Math.max(...xs), y: Math.max(...ys) });
    const pop = shape.appears ? 0.7 + 0.3 * alpha : 1;
    ctx.ellipse((a.x + b.x) / 2, (a.y + b.y) / 2, Math.abs(((b.x - a.x) * pop) / 2), Math.abs(((b.y - a.y) * pop) / 2), 0, 0, Math.PI * 2);
  } else {
    pts.forEach((p, i) => {
      const o = at(p);
      if (i === 0) ctx.moveTo(o.x, o.y);
      else ctx.lineTo(o.x, o.y);
    });
    ctx.closePath();
  }
  ctx.fill();
  if (shape.outline) ctx.stroke();
}

function drawGuide(ctx: CanvasRenderingContext2D, guide: GuideMark, t: number, m: number, side: number, at: At, accent: string) {
  switch (guide.kind) {
    case "fold": {
      const alpha = smooth(t / 0.15) * (1 - 0.6 * smooth((t - 0.8) / 0.2));
      const a = at(guide.from);
      const b = at(guide.to);
      ctx.save();
      ctx.strokeStyle = `rgba(${INK}, ${0.7 * alpha})`;
      ctx.lineWidth = 2.5;
      ctx.lineCap = "round";
      ctx.setLineDash([10, 8]);
      ctx.lineDashOffset = -t * 60;
      ctx.beginPath();
      ctx.moveTo(a.x, a.y);
      ctx.lineTo(b.x, b.y);
      ctx.stroke();
      ctx.restore();
      return;
    }
    case "arrow": {
      const drawn = smooth((t - 0.1) / 0.45);
      if (drawn <= 0) return;
      const a = at(guide.from);
      const b = at(guide.to);
      const ctrl = { x: (a.x + b.x) / 2 - (b.y - a.y) * guide.bend, y: (a.y + b.y) / 2 + (b.x - a.x) * guide.bend };
      // Sample the curve so only the first `drawn` part of its length is stroked.
      const N = 40;
      const pts = Array.from({ length: N + 1 }, (_, i) => {
        const u = i / N;
        const v = 1 - u;
        return { x: v * v * a.x + 2 * v * u * ctrl.x + u * u * b.x, y: v * v * a.y + 2 * v * u * ctrl.y + u * u * b.y };
      });
      const lengths = [0];
      for (let i = 1; i <= N; i++) lengths.push(lengths[i - 1] + Math.hypot(pts[i].x - pts[i - 1].x, pts[i].y - pts[i - 1].y));
      const target = lengths[N] * drawn;
      ctx.save();
      ctx.strokeStyle = accent;
      ctx.lineWidth = 4;
      ctx.lineCap = "round";
      ctx.lineJoin = "round";
      ctx.globalAlpha = 0.85;
      ctx.beginPath();
      ctx.moveTo(pts[0].x, pts[0].y);
      for (let i = 1; i <= N; i++) {
        if (lengths[i] <= target) {
          ctx.lineTo(pts[i].x, pts[i].y);
        } else {
          const seg = lengths[i] - lengths[i - 1];
          const k = seg > 0 ? (target - lengths[i - 1]) / seg : 0;
          ctx.lineTo(pts[i - 1].x + (pts[i].x - pts[i - 1].x) * k, pts[i - 1].y + (pts[i].y - pts[i - 1].y) * k);
          break;
        }
      }
      ctx.stroke();
      if (drawn >= 0.98) {
        const dx = b.x - ctrl.x;
        const dy = b.y - ctrl.y;
        const len = Math.hypot(dx, dy) || 1;
        const tx = dx / len;
        const ty = dy / len;
        const head = 12;
        ctx.globalAlpha = 1;
        ctx.beginPath();
        ctx.moveTo(b.x - head * (tx * 0.8 - ty * 0.6), b.y - head * (ty * 0.8 + tx * 0.6));
        ctx.lineTo(b.x, b.y);
        ctx.lineTo(b.x - head * (tx * 0.8 + ty * 0.6), b.y - head * (ty * 0.8 - tx * 0.6));
        ctx.stroke();
      }
      ctx.restore();
      return;
    }
    case "highlight": {
      const pulse = 1 + 0.08 * Math.sin(t * 2 * Math.PI * 2);
      const c = at(guide.center);
      ctx.beginPath();
      ctx.arc(c.x, c.y, guide.radius * side * pulse, 0, Math.PI * 2);
      ctx.fillStyle = "rgba(255, 212, 59, 0.22)";
      ctx.fill();
      ctx.strokeStyle = "rgba(245, 180, 0, 0.55)";
      ctx.lineWidth = 2.5;
      ctx.stroke();
      return;
    }
    case "hand": {
      const visible = 1 - smooth((t - 0.85) / 0.1);
      if (visible <= 0) return;
      const p = at(lerpP(guide.from, guide.to, m));
      const pressing = m > 0 && m < 1;
      ctx.beginPath();
      ctx.arc(p.x, p.y, pressing ? 14 : 18, 0, Math.PI * 2);
      ctx.fillStyle = `rgba(${INK}, ${0.12 * visible})`;
      ctx.fill();
      ctx.save();
      ctx.globalAlpha = visible;
      ctx.font = '34px "Apple Color Emoji", "Segoe UI Emoji", "Noto Color Emoji", sans-serif';
      ctx.textBaseline = "top";
      ctx.fillStyle = "#000";
      // Fingertip of 👆 sits on the point.
      ctx.fillText("👆", p.x - 34 * 0.45, p.y - 34 * 0.14);
      ctx.restore();
      return;
    }
    case "sparkle": {
      const k = smooth((t - 0.72) / 0.12);
      if (k <= 0) return;
      const c = at(guide.at);
      const r = 14 * k;
      ctx.save();
      ctx.translate(c.x, c.y);
      ctx.rotate((45 * t * Math.PI) / 180);
      ctx.beginPath();
      for (let i = 0; i < 8; i++) {
        const ang = (i * Math.PI) / 4;
        const rad = i % 2 === 0 ? r : r * 0.35;
        if (i === 0) ctx.moveTo(rad * Math.cos(ang), rad * Math.sin(ang));
        else ctx.lineTo(rad * Math.cos(ang), rad * Math.sin(ang));
      }
      ctx.closePath();
      ctx.fillStyle = "#ffc107";
      ctx.fill();
      ctx.restore();
      return;
    }
  }
}

function roundRect(ctx: CanvasRenderingContext2D, w: number, h: number, r: number) {
  const rr = Math.min(r, w / 2, h / 2);
  ctx.beginPath();
  ctx.moveTo(rr, 0);
  ctx.arcTo(w, 0, w, h, rr);
  ctx.arcTo(w, h, 0, h, rr);
  ctx.arcTo(0, h, 0, 0, rr);
  ctx.arcTo(0, 0, w, 0, rr);
  ctx.closePath();
}

function paint(canvas: HTMLCanvasElement, scene: CraftScene, t: number) {
  const w = canvas.clientWidth;
  const h = canvas.clientHeight;
  if (w === 0 || h === 0) return;
  const dpr = Math.min(window.devicePixelRatio || 1, 3);
  if (canvas.width !== Math.round(w * dpr) || canvas.height !== Math.round(h * dpr)) {
    canvas.width = Math.round(w * dpr);
    canvas.height = Math.round(h * dpr);
  }
  const ctx = canvas.getContext("2d");
  if (!ctx) return;
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  ctx.clearRect(0, 0, w, h);
  const m = motionOf(t);
  const min = Math.min(w, h);
  const pad = min * 0.04;
  const side = min - pad * 2;
  const ox = (w - side) / 2;
  const oy = (h - side) / 2;
  const at: At = (p) => ({ x: ox + p.x * side, y: oy + p.y * side });
  const accent = getComputedStyle(canvas).getPropertyValue("--k-link").trim() || "#7c3aed";
  // Table surface
  roundRect(ctx, w, h, 24);
  ctx.fillStyle = "#fff8ec";
  ctx.fill();
  scene.shapes.forEach((shape) => drawShape(ctx, shape, m, t, at));
  scene.guides.forEach((guide) => drawGuide(ctx, guide, t, m, side, at, accent));
}

export function CraftSceneView({ scene, replayToken, paused, durationMs, reducedMotion }: { scene: CraftScene; replayToken: number; paused: boolean; durationMs: number; reducedMotion: boolean }) {
  const canvasRef = useRef<HTMLCanvasElement>(null);
  /** Un-paused time played in the current run, and which run (scene + replay) it belongs to. */
  const run = useRef<{ scene: CraftScene | null; replayToken: number; elapsed: number }>({ scene: null, replayToken: -1, elapsed: 0 });

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    if (run.current.scene !== scene || run.current.replayToken !== replayToken) run.current = { scene, replayToken, elapsed: 0 };
    const draw = () => paint(canvas, scene, reducedMotion ? 1 : sceneProgress(run.current.elapsed, durationMs));
    draw();
    const observer = typeof ResizeObserver !== "undefined" ? new ResizeObserver(draw) : null;
    observer?.observe(canvas);
    let frame = 0;
    if (!paused && !reducedMotion) {
      let last = performance.now();
      const tick = (now: number) => {
        run.current.elapsed += Math.min(now - last, 100); // a hidden tab must not jump the loop
        last = now;
        draw();
        frame = requestAnimationFrame(tick);
      };
      frame = requestAnimationFrame(tick);
    }
    return () => {
      cancelAnimationFrame(frame);
      observer?.disconnect();
    };
  }, [scene, replayToken, paused, durationMs, reducedMotion]);

  return <canvas ref={canvasRef} aria-hidden />;
}
