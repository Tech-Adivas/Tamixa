import { useEffect, type PointerEvent, type ReactNode } from "react";
import { motion, stagger, useAnimate, useMotionTemplate, useMotionValue, useReducedMotion, useSpring, useTransform } from "framer-motion";

const EASE = [0.16, 1, 0.3, 1] as const;

/**
 * Tamil letters that rise from the bottom of the panel to the top behind the card.
 * x: across the panel (%), size (rem), dur: seconds per rise, delay: start offset (s).
 */
const RISING = [
  { ch: "அ", x: 4, size: 3.0, dur: 13, delay: 0 },
  { ch: "க", x: 14, size: 2.2, dur: 10, delay: 2.2 },
  { ch: "ழ", x: 24, size: 3.6, dur: 16, delay: 1 },
  { ch: "த", x: 35, size: 2.4, dur: 11, delay: 4.5 },
  { ch: "ம", x: 46, size: 3.2, dur: 14, delay: 1.8 },
  { ch: "ஆ", x: 57, size: 2.6, dur: 12, delay: 5.5 },
  { ch: "ஞ", x: 68, size: 3.4, dur: 15, delay: 3 },
  { ch: "ண", x: 79, size: 2.3, dur: 10.5, delay: 6.5 },
  { ch: "இ", x: 88, size: 2.8, dur: 12.5, delay: 0.6 },
  { ch: "ற", x: 9, size: 2.1, dur: 9.5, delay: 7.5 },
  { ch: "ஃ", x: 30, size: 2.8, dur: 13.5, delay: 8.5 },
  { ch: "ஔ", x: 51, size: 2.4, dur: 11.5, delay: 9.5 },
  { ch: "ங", x: 73, size: 2.6, dur: 12, delay: 10.5 },
  { ch: "ஊ", x: 92, size: 2.2, dur: 10, delay: 11.5 },
  { ch: "ச", x: 40, size: 3.0, dur: 14.5, delay: 12.5 },
  { ch: "ள", x: 62, size: 2.2, dur: 9, delay: 13.5 },
] as const;

/**
 * Frosted-glass card for the sign-in pages: it rises in, its content follows in a short stagger,
 * and with a mouse it tilts toward the pointer under a soft moving highlight. Tamil letters rise
 * behind it so the glass has something to blur. Everything rests under reduced motion.
 */
export function AuthGlassCard({ className, children }: { className: string; children: ReactNode }) {
  const reduced = useReducedMotion();
  const [scope, animate] = useAnimate<HTMLDivElement>();

  // Pointer position over the card, 0..1 on each axis (0.5 = centre, the resting state).
  const px = useMotionValue(0.5);
  const py = useMotionValue(0.5);
  const sx = useSpring(px, { stiffness: 160, damping: 20 });
  const sy = useSpring(py, { stiffness: 160, damping: 20 });
  const rotateY = useTransform(sx, [0, 1], [-6, 6]);
  const rotateX = useTransform(sy, [0, 1], [5, -5]);
  const glareX = useTransform(sx, (v) => `${v * 100}%`);
  const glareY = useTransform(sy, (v) => `${v * 100}%`);
  const glare = useMotionTemplate`radial-gradient(340px circle at ${glareX} ${glareY}, rgba(255, 255, 255, 0.6), transparent 62%)`;

  useEffect(() => {
    if (reduced || !scope.current) return;
    void animate(
      ".auth-glass-content > *",
      { opacity: [0, 1], y: [14, 0] },
      { duration: 0.5, ease: EASE, delay: stagger(0.06, { startDelay: 0.18 }) },
    );
  }, [reduced, animate, scope]);

  const onPointerMove = (e: PointerEvent<HTMLDivElement>) => {
    if (reduced || e.pointerType !== "mouse") return;
    const r = e.currentTarget.getBoundingClientRect();
    px.set((e.clientX - r.left) / r.width);
    py.set((e.clientY - r.top) / r.height);
  };
  const onPointerLeave = () => {
    px.set(0.5);
    py.set(0.5);
  };

  return (
    <div className="auth-glass-stage">
      <div className="auth-glass-letters" aria-hidden>
        {RISING.map((l, i) => (
          <motion.span
            key={l.ch}
            lang="ta"
            className="auth-glass-letter"
            style={{ left: `${l.x}%`, fontSize: `${l.size}rem`, top: reduced ? `${12 + ((i * 37) % 76)}%` : undefined }}
            initial={reduced ? false : { y: 0, opacity: 0 }}
            animate={reduced ? undefined : { y: "-135vh", opacity: [0, 0.85, 0.85, 0], rotate: [-8, 8] }}
            transition={
              reduced
                ? undefined
                : {
                    y: { duration: l.dur, delay: l.delay, repeat: Infinity, ease: "linear" },
                    opacity: { duration: l.dur, delay: l.delay, repeat: Infinity, times: [0, 0.12, 0.82, 1], ease: "linear" },
                    rotate: { duration: l.dur / 2, delay: l.delay, repeat: Infinity, repeatType: "mirror", ease: "easeInOut" },
                  }
            }
          >
            {l.ch}
          </motion.span>
        ))}
      </div>

      <motion.div
        ref={scope}
        className={`${className} auth-glass`}
        initial={reduced ? false : { opacity: 0, y: 28, scale: 0.97 }}
        animate={{ opacity: 1, y: 0, scale: 1 }}
        transition={{ duration: 0.7, ease: EASE }}
        whileHover={reduced ? undefined : { y: -4 }}
        style={reduced ? undefined : { rotateX, rotateY, transformPerspective: 1100 }}
        onPointerMove={onPointerMove}
        onPointerLeave={onPointerLeave}
      >
        <span className="auth-glass-border" aria-hidden />
        {!reduced && <motion.span className="auth-glass-glare" aria-hidden style={{ background: glare }} />}
        <div className="auth-glass-content">{children}</div>
      </motion.div>
    </div>
  );
}
