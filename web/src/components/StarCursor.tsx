/**
 * The mouse pointer as an animated 3D star, on every page.
 * A browser cursor can only be a still, flat picture, so this draws its own star that follows the mouse
 * (and hides the normal cursor while it is active):
 * - the 3D star picture: gold in Dark (public/cursor-star.png), amethyst violet in Light
 *   (cursor-star-light.png), switching as soon as the appearance changes, with a soft shadow and a pulsing glow; it spins in
 *   3D only while the mouse is moving, and when the mouse stops it eases round to face you and rests;
 * - bigger and brighter gold over anything clickable, a quick squish on click;
 * - hidden over text boxes, where the normal text cursor shows.
 * Only with a mouse (a fine pointer that can hover); on touch screens, or when the device asks for
 * reduced motion, nothing is drawn and the still star cursor from index.css is used instead.
 */
import { useEffect, useRef } from "react";
import { useLocation } from "react-router-dom";
import { useAppearance } from "../kid/theme";

const CLICKABLE = 'a[href], button:not(:disabled), [role="button"], [role="tab"], [role="radio"], [role="link"], label[for], select, summary, input[type="checkbox"], input[type="radio"], input[type="range"], .hm-orb-disc--link';
const TEXT = 'input:not([type="checkbox"]):not([type="radio"]):not([type="range"]):not([type="button"]):not([type="submit"]), textarea, [contenteditable="true"]';

export function StarCursor() {
  const appearance = useAppearance();
  // The Marutham pages (home and Experience) have their own warm amber star to match their gold-and-green look.
  const path = useLocation().pathname;
  const amber = path === "/" || path.startsWith("/experience");
  const starSrc = amber ? "/cursor-star-amber.png" : appearance === "light" ? "/cursor-star-light.png" : "/cursor-star.png";
  const ref = useRef<HTMLDivElement>(null);
  const spinRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const el = ref.current;
    const spinEl = spinRef.current;
    const fine = window.matchMedia?.("(hover: hover) and (pointer: fine)").matches;
    const reduced = window.matchMedia?.("(prefers-reduced-motion: reduce)").matches;
    if (!el || !spinEl || !fine || reduced) return;

    const root = document.documentElement;
    root.classList.add("has-star-cursor");
    let frame = 0;
    let x = -100;
    let y = -100;
    const place = () => {
      frame = 0;
      el.style.transform = `translate3d(${x}px, ${y}px, 0)`;
    };
    // Spin while the mouse moves; once it stops, turn on to the next front-facing angle and rest.
    const SPIN_PER_MS = 360 / 2600;
    const IDLE_MS = 140;
    let angle = 0;
    let lastMove = 0;
    let lastTick = 0;
    let spinFrame = 0;
    const spin = (t: number) => {
      const dt = lastTick ? Math.min(t - lastTick, 50) : 16;
      lastTick = t;
      if (t - lastMove < IDLE_MS) {
        angle += dt * SPIN_PER_MS * (el.classList.contains("is-link") ? 2 : 1);
      } else {
        const rest = Math.ceil(angle / 360) * 360;
        const gap = rest - angle;
        if (gap < 0.5) {
          angle = rest % 360;
          spinEl.style.transform = `rotateX(14deg) rotateY(${angle}deg)`;
          spinFrame = 0;
          lastTick = 0;
          return;
        }
        angle += Math.max(gap * 0.12, 0.6);
      }
      spinEl.style.transform = `rotateX(14deg) rotateY(${angle}deg)`;
      spinFrame = requestAnimationFrame(spin);
    };

    const onMove = (e: PointerEvent) => {
      if (e.pointerType !== "mouse") return;
      lastMove = performance.now();
      if (!spinFrame) spinFrame = requestAnimationFrame(spin);
      x = e.clientX;
      y = e.clientY;
      const target = e.target instanceof Element ? e.target : null;
      el.classList.add("is-on");
      el.classList.toggle("is-text", !!target?.closest(TEXT));
      el.classList.toggle("is-link", !!target?.closest(CLICKABLE));
      if (!frame) frame = requestAnimationFrame(place);
    };
    const onDown = () => el.classList.add("is-down");
    const onUp = () => el.classList.remove("is-down");
    const onLeave = () => el.classList.remove("is-on");

    window.addEventListener("pointermove", onMove, { passive: true });
    window.addEventListener("pointerdown", onDown);
    window.addEventListener("pointerup", onUp);
    root.addEventListener("pointerleave", onLeave);
    window.addEventListener("blur", onLeave);
    return () => {
      root.classList.remove("has-star-cursor");
      window.removeEventListener("pointermove", onMove);
      window.removeEventListener("pointerdown", onDown);
      window.removeEventListener("pointerup", onUp);
      root.removeEventListener("pointerleave", onLeave);
      window.removeEventListener("blur", onLeave);
      if (frame) cancelAnimationFrame(frame);
      if (spinFrame) cancelAnimationFrame(spinFrame);
    };
  }, []);

  return (
    <div ref={ref} className={`star-cursor${amber ? " star-cursor--amber" : ""}`} aria-hidden>
      <div className="star-cursor-tilt">
        <div ref={spinRef} className="star-cursor-spin">
          <img className="star-cursor-img" src={starSrc} alt="" width={32} height={32} draggable={false} />
        </div>
      </div>
    </div>
  );
}
