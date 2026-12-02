/**
 * The celebration when a Learn with Tamixa task is solved, as in the Android app's activities: ConfettiBurst (46
 * pieces falling over 2.2 s with a ring of light opening) and StarAward (a gold star spinning in with a pulsing halo).
 * With reduced motion the star appears still and no confetti falls.
 */
import { useEffect, useRef } from "react";
import { Star } from "lucide-react";

const CONFETTI = 46;
const CONFETTI_MS = 2200;
const COLOURS = ["#FFD54F", "#E57373", "#81C784", "#64B5F6", "#BA68C8"];

/** Confetti falling once over the picture, with a ring of light opening at the start. */
export function ConfettiBurst() {
  const ref = useRef<HTMLCanvasElement>(null);

  useEffect(() => {
    const canvas = ref.current;
    const ctx = canvas?.getContext("2d");
    if (!canvas || !ctx) return;
    if (window.matchMedia?.("(prefers-reduced-motion: reduce)").matches) return;
    // The same pieces every time (seeded), like the app.
    let seed = 7;
    const rnd = () => {
      seed = (seed * 16807) % 2147483647;
      return seed / 2147483647;
    };
    const pieces = Array.from({ length: CONFETTI }, (_, i) => ({
      x: rnd(),
      speed: 0.4 + rnd() * 0.6,
      spin: rnd() * Math.PI * 2,
      colour: COLOURS[i % COLOURS.length],
    }));
    const t0 = performance.now();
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
      const p = Math.min((now - t0) / CONFETTI_MS, 1);
      if (p < 0.4) {
        ctx.strokeStyle = `rgba(255, 243, 196, ${0.35 * (1 - p / 0.4)})`;
        ctx.lineWidth = 6;
        ctx.beginPath();
        ctx.arc(w / 2, h / 2, Math.min(w, h) * (0.2 + p), 0, Math.PI * 2);
        ctx.stroke();
      }
      pieces.forEach((c, i) => {
        const y = (-0.05 + p * c.speed * 1.2) * h;
        const x = (c.x + 0.03 * Math.sin(2 * Math.PI * (3 * p + 0.1 * i))) * w;
        ctx.save();
        ctx.globalAlpha = 1 - p;
        ctx.translate(x, y);
        ctx.rotate(c.spin + p * 8);
        ctx.fillStyle = c.colour;
        ctx.fillRect(-5, -3, 10, 6);
        ctx.restore();
      });
      if (p < 1) frame = requestAnimationFrame(draw);
    };
    frame = requestAnimationFrame(draw);
    return () => cancelAnimationFrame(frame);
  }, []);

  return <canvas ref={ref} className="tb-confetti" aria-hidden />;
}

/** The star for a solved task: gold when it was right the first time. */
export function StarAward({ earned }: { earned: boolean }) {
  return (
    <div className="tb-award" role="status">
      <span className="tb-award-halo" aria-hidden />
      <Star
        className={`tb-award-star${earned ? " is-earned" : ""}`}
        size={104}
        fill="currentColor"
        strokeWidth={1.2}
        aria-hidden
      />
      <span className="tb-award-pill">
        {earned ? "Star earned!" : "Solved!"}
      </span>
    </div>
  );
}
