import { useEffect, useRef, useState, type PointerEvent, type RefObject } from "react";
import { animate, motion, useInView, useMotionValue, useReducedMotion, useSpring, useTransform, type MotionValue, type Variants } from "framer-motion";
import { ArrowDown, ArrowRight, Sparkles } from "lucide-react";
import { Kolam } from "./Illustrations";
import { FACTS } from "./reference";

const EASE = [0.16, 1, 0.3, 1] as const;

const container: Variants = {
  hidden: {},
  show: { transition: { staggerChildren: 0.12, delayChildren: 0.15 } },
};

const rise: Variants = {
  hidden: { opacity: 0, y: 26, filter: "blur(8px)" },
  show: { opacity: 1, y: 0, filter: "blur(0px)", transition: { duration: 0.8, ease: EASE } },
};

const word: Variants = {
  hidden: { opacity: 0, y: "0.45em", rotateX: -60, filter: "blur(6px)" },
  show: { opacity: 1, y: 0, rotateX: 0, filter: "blur(0px)", transition: { duration: 0.75, ease: EASE } },
};

type FloaterSpec =
  | { kind: "orb"; x: string; y: string; size: number; depth: number; delay: number; hue: "violet" | "gold" }
  | { kind: "letter"; text: string; x: string; y: string; size: number; depth: number; delay: number };

/** Floating background pieces: glass orbs and Tamil letters, each with its own parallax depth. */
const FLOATERS: FloaterSpec[] = [
  { kind: "orb", x: "8%", y: "20%", size: 150, depth: 26, delay: 0, hue: "violet" },
  { kind: "orb", x: "82%", y: "14%", size: 110, depth: 18, delay: 1.2, hue: "gold" },
  { kind: "orb", x: "86%", y: "64%", size: 170, depth: 32, delay: 0.6, hue: "violet" },
  { kind: "orb", x: "4%", y: "70%", size: 90, depth: 14, delay: 1.8, hue: "gold" },
  { kind: "letter", text: "அ", x: "16%", y: "40%", size: 64, depth: 40, delay: 0.3 },
  { kind: "letter", text: "த", x: "78%", y: "38%", size: 56, depth: 34, delay: 0.9 },
  { kind: "letter", text: "மி", x: "70%", y: "82%", size: 48, depth: 22, delay: 1.5 },
  { kind: "letter", text: "ழ்", x: "24%", y: "84%", size: 52, depth: 28, delay: 2.1 },
];

function Floater({ f, px, py }: { f: FloaterSpec; px: MotionValue<number>; py: MotionValue<number> }) {
  const x = useTransform(px, (v) => v * f.depth);
  const y = useTransform(py, (v) => v * f.depth);
  const style = { left: f.x, top: f.y, x, y };
  if (f.kind === "orb") {
    return (
      <motion.span
        className={`tx-orb tx-orb--${f.hue}`}
        style={{ ...style, width: f.size, height: f.size }}
        initial={{ opacity: 0, scale: 0.6 }}
        animate={{ opacity: 1, scale: 1, translateY: [0, -14, 0] }}
        transition={{
          opacity: { duration: 1.2, delay: f.delay },
          scale: { duration: 1.2, delay: f.delay },
          translateY: { duration: 7 + f.delay, repeat: Infinity, ease: "easeInOut" },
        }}
      />
    );
  }
  return (
    <motion.span
      className="tx-float-glyph"
      lang="ta"
      style={{ ...style, fontSize: f.size }}
      initial={{ opacity: 0, rotate: -8 }}
      animate={{ opacity: 0.5, rotate: [-6, 6, -6], translateY: [0, -12, 0] }}
      transition={{
        opacity: { duration: 1.4, delay: f.delay },
        rotate: { duration: 9, repeat: Infinity, ease: "easeInOut" },
        translateY: { duration: 6 + f.delay, repeat: Infinity, ease: "easeInOut" },
      }}
    >
      {f.text}
    </motion.span>
  );
}

/** Counts up to the number in `value` (keeps "+" and thousands separators); years are shown as-is. */
function CountUp({ value }: { value: string }) {
  const ref = useRef<HTMLElement>(null);
  const inView = useInView(ref, { once: true, margin: "0px 0px -10% 0px" });
  const reduced = useReducedMotion();
  const target = Number(value.replace(/[^0-9]/g, ""));
  const isYear = /^(19|20)\d{2}$/.test(value);
  const suffix = value.replace(/[0-9,]/g, "");
  const [shown, setShown] = useState(isYear || reduced ? value : `0${suffix}`);

  useEffect(() => {
    if (!inView || isYear || reduced || !target) return;
    const controls = animate(0, target, {
      duration: 1.6,
      ease: EASE,
      onUpdate: (v) => setShown(`${Math.round(v).toLocaleString("en-IN")}${suffix}`),
    });
    return () => controls.stop();
  }, [inView, isYear, reduced, target, suffix]);

  return <dd ref={ref as RefObject<HTMLElement>}>{shown}</dd>;
}

export function WelcomeSection() {
  const reduced = useReducedMotion();
  const mx = useMotionValue(0);
  const my = useMotionValue(0);
  const px = useSpring(mx, { stiffness: 60, damping: 18 });
  const py = useSpring(my, { stiffness: 60, damping: 18 });
  const tiltX = useTransform(py, (v) => v * -4);
  const tiltY = useTransform(px, (v) => v * 4);

  const onPointerMove = (e: PointerEvent<HTMLElement>) => {
    if (reduced || e.pointerType !== "mouse") return;
    const r = e.currentTarget.getBoundingClientRect();
    mx.set((e.clientX - r.left) / r.width - 0.5);
    my.set((e.clientY - r.top) / r.height - 0.5);
  };
  const onPointerLeave = () => {
    mx.set(0);
    my.set(0);
  };

  return (
    <section id="top" className="tx-welcome" aria-labelledby="tx-welcome-title" onPointerMove={onPointerMove} onPointerLeave={onPointerLeave}>
      <span className="tx-welcome-glow" aria-hidden />
      <span className="tx-stars-field" aria-hidden />
      <Kolam className="tx-welcome-kolam tx-welcome-kolam--left" />
      <Kolam className="tx-welcome-kolam tx-welcome-kolam--right" />
      <div className="tx-floaters" aria-hidden>
        {FLOATERS.map((f, i) => (
          <Floater key={i} f={f} px={px} py={py} />
        ))}
      </div>

      <motion.div className="tx-welcome-glass" style={{ rotateX: tiltX, rotateY: tiltY }} variants={container} initial="hidden" animate="show">
        <motion.p className="tx-chip" variants={rise}>
          <Sparkles size={16} aria-hidden /> <span lang="ta">வணக்கம்</span> · Welcome
        </motion.p>
        <h1 id="tx-welcome-title" className="tx-welcome-title">
          <motion.span className="tx-welcome-ta" lang="ta" variants={rise}>
            தமிக்ஸாவிற்கு வரவேற்கிறோம்
          </motion.span>
          <span className="tx-visually-hidden">Welcome to Tamixa</span>
          <motion.span className="tx-welcome-en" variants={container} aria-hidden>
            {["Welcome", "to", "Tamixa"].map((w) => (
              <motion.span key={w} className="tx-word" variants={word}>
                {w}
              </motion.span>
            ))}
          </motion.span>
        </h1>
        <motion.p className="tx-welcome-lead" variants={rise}>
          Your home for Tamil literature and culture: more than two thousand years of poems, epics and wisdom, the poets
          who wrote them and the world they describe, made clear and easy to explore.
        </motion.p>
        <motion.div className="tx-welcome-ctas" variants={rise}>
          <motion.a href="#app" className="tx-btn tx-btn--primary tx-btn--lg" whileHover={{ y: -3, scale: 1.03 }} whileTap={{ scale: 0.97 }}>
            Explore the app <ArrowRight size={18} aria-hidden />
          </motion.a>
          <motion.a href="#landscapes" className="tx-btn tx-btn--glass tx-btn--lg" whileHover={{ y: -3, scale: 1.03 }} whileTap={{ scale: 0.97 }}>
            See the five landscapes
          </motion.a>
        </motion.div>
      </motion.div>

      <motion.dl
        className="tx-facts"
        initial="hidden"
        whileInView="show"
        viewport={{ once: true, margin: "0px 0px -5% 0px" }}
        variants={{ hidden: {}, show: { transition: { staggerChildren: 0.1, delayChildren: 0.6 } } }}
      >
        {FACTS.map((f) => (
          <motion.div key={f.label} className="tx-fact" variants={rise} whileHover={{ y: -6, scale: 1.03 }}>
            <dt>{f.label}</dt>
            <CountUp value={f.value} />
          </motion.div>
        ))}
      </motion.dl>

      <motion.a
        href="#landscapes"
        className="tx-welcome-cue"
        aria-label="Scroll to the five landscapes"
        initial={{ opacity: 0 }}
        animate={{ opacity: 1, y: [0, 8, 0] }}
        transition={{ opacity: { delay: 1.6, duration: 0.6 }, y: { duration: 2.2, repeat: Infinity, ease: "easeInOut" } }}
      >
        <ArrowDown size={20} aria-hidden />
      </motion.a>
    </section>
  );
}
