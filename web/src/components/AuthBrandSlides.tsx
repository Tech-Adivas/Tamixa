import { useEffect, useState } from "react";
import { AnimatePresence, motion, useReducedMotion } from "framer-motion";

/**
 * Background of the sign-in pages' brand panel: the home page's jungle picture and feature-card
 * pictures slide past one after another (right to left, every few seconds). Decorative only.
 * With reduced motion the first picture stays still.
 */
export const AUTH_SLIDES = [
  { src: "/home-art/hero-backdrop.webp", position: "center top" },
  { src: "/home-art/voice-recording.webp", position: "center 40%" },
  { src: "/home-art/stories.webp", position: "center 40%" },
  { src: "/home-art/tamixa-game.webp", position: "center 45%" },
  { src: "/home-art/play-the-story.webp", position: "center 35%" },
  { src: "/home-art/rhymes-singing.webp", position: "center 35%" },
  { src: "/home-art/learn-with-tamixa.webp", position: "center 30%" },
  { src: "/home-art/storyteller.webp", position: "center 35%" },
  { src: "/home-art/point-of-view.webp", position: "center 40%" },
  { src: "/home-art/story-library.webp", position: "center 35%" },
  { src: "/home-art/your-voice.webp", position: "center 40%" },
] as const;

const SLIDE_EVERY_MS = 5000;
const EASE = [0.65, 0, 0.35, 1] as const;

export function AuthBrandSlides() {
  const reduced = useReducedMotion();
  const [index, setIndex] = useState(0);

  useEffect(() => {
    if (reduced) return;
    const id = window.setInterval(() => {
      // Wait while the tab is hidden so the slides do not race ahead.
      if (document.visibilityState === "visible") setIndex((i) => (i + 1) % AUTH_SLIDES.length);
    }, SLIDE_EVERY_MS);
    return () => window.clearInterval(id);
  }, [reduced]);

  // Warm the next picture so each slide arrives already loaded.
  useEffect(() => {
    const next = new Image();
    next.src = AUTH_SLIDES[(index + 1) % AUTH_SLIDES.length].src;
  }, [index]);

  const slide = AUTH_SLIDES[index];

  return (
    <div className="auth-brand-slides" aria-hidden>
      <AnimatePresence initial={false}>
        <motion.div
          key={slide.src}
          className="auth-brand-slide"
          style={{ backgroundImage: `url("${slide.src}")`, backgroundPosition: slide.position }}
          initial={{ x: "100%" }}
          animate={{ x: "0%" }}
          exit={{ x: "-100%" }}
          transition={{ duration: 0.9, ease: EASE }}
        />
      </AnimatePresence>
      <span className="auth-brand-slides-shade" />
    </div>
  );
}
