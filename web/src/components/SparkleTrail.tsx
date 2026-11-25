/**
 * A sparkle trail behind the star cursor, on every page: as the mouse moves, small rose-gold and gold
 * four-point sparkles appear along its path, twinkle, drift down a little and fade out in about half a
 * second. Drawn on one see-through canvas over the page that clicks pass straight through; it only
 * draws while sparkles are alive, so a still mouse costs nothing. Mouse only (not touch or pen), and
 * off when the device asks for reduced motion.
 */
import { useEffect, useRef } from "react";

type Spark = { x: number; y: number; vx: number; vy: number; size: number; born: number; life: number; spin: number; color: string };

const COLORS = ["#e3b39d", "#f2c36b", "#ffe7b0", "#ffffff", "#c98e73"];
const MAX_SPARKS = 90;
// One sparkle for about every this many pixels the mouse travels.
const SPACING = 9;

function drawSparkle(ctx: CanvasRenderingContext2D, s: Spark, t: number) {
  const age = (t - s.born) / s.life;
  // Grow in quickly, then shrink and fade.
  const scale = age < 0.2 ? age / 0.2 : 1 - (age - 0.2) / 0.8;
  const r = s.size * Math.max(0, scale);
  if (r <= 0.2) return;
  ctx.save();
  ctx.translate(s.x, s.y);
  ctx.rotate(s.spin * age);
  ctx.globalAlpha = Math.max(0, 1 - age * age);
  ctx.fillStyle = s.color;
  ctx.shadowColor = s.color;
  ctx.shadowBlur = r * 2.2;
  // A four-point star: long points, a narrow waist.
  const w = r * 0.28;
  ctx.beginPath();
  ctx.moveTo(0, -r);
  ctx.quadraticCurveTo(w, -w, r, 0);
  ctx.quadraticCurveTo(w, w, 0, r);
  ctx.quadraticCurveTo(-w, w, -r, 0);
  ctx.quadraticCurveTo(-w, -w, 0, -r);
  ctx.fill();
  ctx.restore();
}

export function SparkleTrail() {
  const canvasRef = useRef<HTMLCanvasElement>(null);

  useEffect(() => {
    const canvas = canvasRef.current;
    const ctx = canvas?.getContext?.("2d");
    const reduced = window.matchMedia?.("(prefers-reduced-motion: reduce)").matches;
    if (!canvas || !ctx || reduced) return;

    const sparks: Spark[] = [];
    let frame = 0;
    let last: { x: number; y: number } | null = null;
    let carry = 0;

    const resize = () => {
      const dpr = Math.min(window.devicePixelRatio || 1, 2);
      canvas.width = Math.round(window.innerWidth * dpr);
      canvas.height = Math.round(window.innerHeight * dpr);
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    };
    resize();

    const spawn = (x: number, y: number, t: number) => {
      if (sparks.length >= MAX_SPARKS) sparks.shift();
      sparks.push({
        x: x + (Math.random() - 0.5) * 10,
        y: y + (Math.random() - 0.5) * 10,
        vx: (Math.random() - 0.5) * 0.05,
        vy: 0.02 + Math.random() * 0.05,
        size: 3 + Math.random() * 4.5,
        born: t,
        life: 450 + Math.random() * 350,
        spin: (Math.random() - 0.5) * 3,
        color: COLORS[Math.floor(Math.random() * COLORS.length)],
      });
    };

    const tick = (t: number) => {
      ctx.clearRect(0, 0, window.innerWidth, window.innerHeight);
      for (let i = sparks.length - 1; i >= 0; i--) {
        const s = sparks[i];
        const dt = t - s.born;
        if (dt >= s.life) {
          sparks.splice(i, 1);
          continue;
        }
        s.x += s.vx * 16;
        s.y += s.vy * 16;
        drawSparkle(ctx, s, t);
      }
      frame = sparks.length ? requestAnimationFrame(tick) : 0;
    };

    const onMove = (e: PointerEvent) => {
      if (e.pointerType !== "mouse") return;
      const t = performance.now();
      const p = { x: e.clientX, y: e.clientY };
      if (last) {
        // Space the sparkles evenly along the path, however fast the mouse moves.
        const dx = p.x - last.x;
        const dy = p.y - last.y;
        const dist = Math.hypot(dx, dy);
        carry += dist;
        const steps = Math.min(8, Math.floor(carry / SPACING));
        for (let k = 1; k <= steps; k++) spawn(last.x + (dx * k) / steps, last.y + (dy * k) / steps, t);
        carry -= steps * SPACING;
      }
      last = p;
      if (!frame && sparks.length) frame = requestAnimationFrame(tick);
    };
    const onLeave = () => {
      last = null;
      carry = 0;
    };

    window.addEventListener("pointermove", onMove, { passive: true });
    document.documentElement.addEventListener("pointerleave", onLeave);
    window.addEventListener("resize", resize);
    return () => {
      window.removeEventListener("pointermove", onMove);
      document.documentElement.removeEventListener("pointerleave", onLeave);
      window.removeEventListener("resize", resize);
      if (frame) cancelAnimationFrame(frame);
    };
  }, []);

  return <canvas ref={canvasRef} className="sparkle-trail" aria-hidden />;
}
