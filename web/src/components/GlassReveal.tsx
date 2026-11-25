/**
 * Gives the glass boxes on every page the sign-in card's motion (AuthGlassCard):
 * - each box rises and fades in as it scrolls into view, boxes found together one after another,
 *   and its contents follow in a short stagger;
 * - with a mouse, the box under the pointer tilts toward it under a soft light that follows the pointer
 *   (big boxes tilt less);
 * - the shimmering edge and the rest of the look are CSS (index.css, "Glass boxes move in").
 * It watches the page for boxes, including ones that appear later (after loading or navigating).
 * Does nothing when the device asks for reduced motion or the browser cannot watch scrolling,
 * so boxes are simply shown and stay still.
 */
import { useEffect } from "react";

/** The glass boxes (the same list as the glass style in index.css, plus the library home's boxes). */
const GLASS_BOXES = [
  ".k-card", ".d-panel", ".rh-panel", ".rh-card", ".hm-psection", ".pz-hubcard", ".ab-card",
  ".page-section-card", ".section-card-tamixa", ".app-section-card", ".dash-hero", ".dash-stat-card",
  ".dash-section--stories", ".stories-generate-card", ".stories-onboarding-hint", ".subscription-plan-card",
  ".subscription-referral-panel", ".story-card", ".story-audio-player",
  ".life-readiness-page__badge-card", ".life-readiness-page__next-card", ".life-readiness-page__empty",
  ".auth-card", ".nf-card",
  ".tx-browse", ".tx-card", ".tx-new-section-body", ".tx-join-card", ".tx-action",
  ".hh-hero", ".hh-card", ".hh-arena-card", ".hh-lanterns", ".hh-gk-card", ".hh-collection",
  ".tx-nav",
].join(", ");

/** Boxes that tilt toward the pointer (the sign-in card has its own tilt; the story player is pinned). */
const TILT_BOXES = GLASS_BOXES.split(", ")
  .filter((sel) => sel !== ".auth-card" && sel !== ".story-audio-player")
  .join(", ");

// Boxes found together come in one after another, this far apart, up to a short limit.
const STAGGER_MAX = 6;
const EASE = "cubic-bezier(0.16, 1, 0.3, 1)";

/** The box's contents follow it in, a little after it and one after another (like the sign-in card). */
function staggerContents(box: HTMLElement, boxIndex: number) {
  if (typeof box.animate !== "function") return;
  Array.from(box.children)
    .slice(0, 10)
    .forEach((child, j) => {
      const c = child as HTMLElement;
      const cs = getComputedStyle(c);
      // Leave pinned decorations and anything with its own transform alone (it would jump at the end).
      if (cs.position === "absolute" || cs.position === "fixed" || cs.transform !== "none" || cs.display === "none") return;
      c.animate([{ opacity: 0, transform: "translateY(14px)" }, { opacity: 1, transform: "translateY(0)" }], {
        duration: 500,
        delay: 180 + boxIndex * 80 + j * 60,
        easing: EASE,
        fill: "backwards",
      });
    });
}

export function GlassReveal() {
  useEffect(() => {
    const reduced = window.matchMedia?.("(prefers-reduced-motion: reduce)").matches;
    if (reduced || typeof IntersectionObserver === "undefined" || typeof MutationObserver === "undefined") return;

    const seen = new WeakSet<Element>();
    const observer = new IntersectionObserver(
      (entries) => {
        let n = 0;
        for (const entry of entries) {
          if (!entry.isIntersecting) continue;
          const el = entry.target as HTMLElement;
          const i = Math.min(n++, STAGGER_MAX);
          el.style.setProperty("--glass-i", String(i));
          el.classList.add("glass-in");
          staggerContents(el, i);
          observer.unobserve(el);
        }
      },
      { rootMargin: "0px 0px -6% 0px", threshold: 0.06 },
    );

    const scan = () => {
      document.querySelectorAll(GLASS_BOXES).forEach((el) => {
        if (seen.has(el)) return;
        seen.add(el);
        el.classList.add("glass-reveal");
        observer.observe(el);
      });
    };

    scan();
    let queued = false;
    const mutations = new MutationObserver(() => {
      if (queued) return;
      queued = true;
      requestAnimationFrame(() => {
        queued = false;
        scan();
      });
    });
    mutations.observe(document.body, { childList: true, subtree: true });

    // Tilt toward the mouse, with the light following it (CSS reads --gx, --gy and the strength --gs).
    let current: HTMLElement | null = null;
    const release = () => {
      if (!current) return;
      current.classList.remove("glass-tilt");
      current.style.removeProperty("--gx");
      current.style.removeProperty("--gy");
      current = null;
    };
    const onMove = (e: PointerEvent) => {
      if (e.pointerType !== "mouse") return;
      const box = (e.target instanceof Element ? e.target.closest(TILT_BOXES) : null) as HTMLElement | null;
      if (box !== current) {
        release();
        if (!box) return;
        current = box;
        const r0 = box.getBoundingClientRect();
        box.style.setProperty("--gs", Math.min(1, 380 / Math.max(r0.width, r0.height, 1)).toFixed(3));
        box.classList.add("glass-tilt");
      }
      if (!box) return;
      const r = box.getBoundingClientRect();
      box.style.setProperty("--gx", ((e.clientX - r.left) / r.width).toFixed(3));
      box.style.setProperty("--gy", ((e.clientY - r.top) / r.height).toFixed(3));
    };
    document.addEventListener("pointermove", onMove, { passive: true });
    document.documentElement.addEventListener("pointerleave", release);

    return () => {
      observer.disconnect();
      mutations.disconnect();
      document.removeEventListener("pointermove", onMove);
      document.documentElement.removeEventListener("pointerleave", release);
      release();
    };
  }, []);

  return null;
}
