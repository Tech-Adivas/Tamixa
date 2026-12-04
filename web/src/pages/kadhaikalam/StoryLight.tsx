/**
 * The light over a told story's picture, as in the Android app's story player (AmbientStoryLight): a soft dark
 * vignette, and 14 small warm specks of light rising slowly through the picture, swaying and twinkling, on one 30-second
 * cycle. Drawn on a canvas over the pictures; with reduced motion only the vignette shows.
 */
import { useEffect, useRef } from "react";

const SPECKS = 14;
const CYCLE_MS = 30_000;
const frac = (v: number) => v - Math.floor(v);

export function StoryLight() {
  const ref = useRef<HTMLCanvasElement>(null);

  useEffect(() => {
    const canvas = ref.current;
    const ctx = canvas?.getContext("2d");
    if (!canvas || !ctx) return;
    if (window.matchMedia?.("(prefers-reduced-motion: reduce)").matches) return;
    let frame = 0;
    const draw = (now: number) => {
      const dpr = window.devicePixelRatio || 1;
      const w = canvas.clientWidth;
      const h = canvas.clientHeight;
      if (canvas.width !== Math.round(w * dpr)) {
        canvas.width = Math.round(w * dpr);
        canvas.height = Math.round(h * dpr);
      }
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      ctx.clearRect(0, 0, w, h);
      const phase = (now % CYCLE_MS) / CYCLE_MS;
      const minDim = Math.min(w, h);
      for (let i = 0; i < SPECKS; i++) {
        const seedX = frac(i * 0.6180339 + 0.13);
        const seedY = frac(i * 0.7548776 + 0.41);
        const speed = 0.6 + frac(i * 0.5698403) * 0.8;
        const y = frac(seedY - phase * speed);
        const sway =
          Math.sin(2 * Math.PI * (phase * speed * 2 + seedX)) * 0.025;
        const twinkle =
          0.55 + 0.45 * Math.sin(2 * Math.PI * (phase * 3 * speed + seedY));
        const edge = Math.min(Math.max(Math.min(y, 1 - y) * 6, 0), 1);
        const r = minDim * (0.004 + 0.006 * frac(i * 0.381966 + 0.7));
        const x = (seedX + sway) * w;
        const alpha = (0.1 + 0.22 * twinkle) * edge;
        // A soft glow around a brighter centre.
        const g = ctx.createRadialGradient(x, y * h, 0, x, y * h, r * 3);
        g.addColorStop(0, `rgba(255, 241, 204, ${alpha * 1.6})`);
        g.addColorStop(0.35, `rgba(255, 241, 204, ${alpha})`);
        g.addColorStop(1, "rgba(255, 241, 204, 0)");
        ctx.fillStyle = g;
        ctx.beginPath();
        ctx.arc(x, y * h, r * 3, 0, Math.PI * 2);
        ctx.fill();
      }
      frame = requestAnimationFrame(draw);
    };
    frame = requestAnimationFrame(draw);
    return () => cancelAnimationFrame(frame);
  }, []);

  return (
    <>
      <span className="cp-vignette" aria-hidden />
      <canvas ref={ref} className="cp-light" aria-hidden />
    </>
  );
}
