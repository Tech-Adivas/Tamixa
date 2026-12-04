/**
 * The dot pattern that lights up round the mouse pointer, on every page (as on Categories).
 * Tracks the mouse on the whole window and hands its position to CSS (`--cx`, `--cy` on <html>);
 * the dots themselves are drawn by index.css ("Cursor dots"), behind the cards and text but above
 * the page backgrounds. Mouse only: touch and pen never show it. Turned off when the pointer
 * leaves the window.
 */
import { useEffect } from "react";

export function CursorDots() {
  useEffect(() => {
    const root = document.documentElement;
    let frame = 0;
    let x = 0;
    let y = 0;
    const paint = () => {
      frame = 0;
      root.style.setProperty("--cx", `${x}px`);
      root.style.setProperty("--cy", `${y}px`);
    };
    const onMove = (e: PointerEvent) => {
      if (e.pointerType !== "mouse") return;
      x = e.clientX;
      y = e.clientY;
      root.classList.add("cursor-dots-on");
      if (!frame) frame = requestAnimationFrame(paint);
    };
    const off = () => root.classList.remove("cursor-dots-on");
    window.addEventListener("pointermove", onMove, { passive: true });
    root.addEventListener("pointerleave", off);
    window.addEventListener("blur", off);
    return () => {
      window.removeEventListener("pointermove", onMove);
      root.removeEventListener("pointerleave", off);
      window.removeEventListener("blur", off);
      if (frame) cancelAnimationFrame(frame);
      off();
    };
  }, []);
  return null;
}
