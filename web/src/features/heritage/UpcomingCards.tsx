/**
 * "More to explore" section on the library home: three glassy circles (Family, Context Lens and Game),
 * two on top and one centred below, evenly spaced. The pictures are stand-ins until the real artwork and content
 * arrive; replace `image` for each entry when they do. A circle with `to` opens that page (Family opens Categories).
 *
 * Motion: the circles rise in one after another, float gently, and tilt toward the pointer. All of it is off when the device asks for reduced motion.
 */
import { motion, useMotionValue, useReducedMotion, useSpring, useTransform } from "framer-motion";
import type { PointerEvent } from "react";
import { Link } from "react-router-dom";
import { KidPaths } from "../../kid/paths";
import type { UiLang } from "./strings";

const COPY = {
  en: { title: "More to explore", sub: "Family time, a closer look at every story, and games to play." },
  ta: { title: "More to explore", sub: "குடும்ப நேரம், ஒவ்வொரு கதையையும் கூர்ந்து பார்க்க, விளையாட விளையாட்டுகள்." },
} as const;

type Orb = { id: string; title: string; image: string; to?: string; hint?: string };

const ORBS: Orb[] = [
  { id: "family", title: "Family", image: "/home-art/children.webp", to: KidPaths.categories, hint: "Family: open Categories" },
  { id: "context-lens", title: "Context Lens", image: "/home-art/learn-with-tamixa.webp" },
  { id: "game", title: "Game", image: "/home-art/tamixa-game.webp" },
];

const EASE = [0.16, 1, 0.3, 1] as const;

function OrbCard({ orb, index, reduced }: { orb: Orb; index: number; reduced: boolean }) {
  // Pointer position over the circle, -0.5..0.5 on each axis, eased by a spring.
  const px = useMotionValue(0);
  const py = useMotionValue(0);
  const sx = useSpring(px, { stiffness: 180, damping: 18 });
  const sy = useSpring(py, { stiffness: 180, damping: 18 });
  const rotateX = useTransform(sy, [-0.5, 0.5], [10, -10]);
  const rotateY = useTransform(sx, [-0.5, 0.5], [-10, 10]);

  const onMove = (e: PointerEvent<HTMLDivElement>) => {
    if (reduced) return;
    const r = e.currentTarget.getBoundingClientRect();
    px.set((e.clientX - r.left) / r.width - 0.5);
    py.set((e.clientY - r.top) / r.height - 0.5);
  };
  const onLeave = () => {
    px.set(0);
    py.set(0);
  };

  return (
    <motion.li
      className={`hh-orb hh-orb--${orb.id}`}
      initial={reduced ? false : { opacity: 0, y: 30, scale: 0.85 }}
      whileInView={{ opacity: 1, y: 0, scale: 1 }}
      viewport={{ once: true, amount: 0.4 }}
      transition={{ duration: 0.8, delay: index * 0.15, ease: EASE }}
    >
      {/* Gentle float, each circle on its own rhythm. */}
      <motion.div
        className="hh-orb-float"
        animate={reduced ? undefined : { y: [0, -10, 0] }}
        transition={reduced ? undefined : { duration: 5 + index, repeat: Infinity, ease: "easeInOut", delay: index * 0.6 }}
      >
        <motion.div
          className={`hh-orb-disc${orb.to ? " hh-orb-disc--link" : ""}`}
          style={reduced ? undefined : { rotateX, rotateY }}
          onPointerMove={onMove}
          onPointerLeave={onLeave}
          whileHover={reduced ? undefined : { scale: 1.05 }}
          transition={{ type: "spring", stiffness: 260, damping: 20 }}
        >
          <img className="hh-orb-img" src={orb.image} alt="" loading="lazy" decoding="async" />
          <span className="hh-orb-tint" aria-hidden />
          <span className="hh-orb-label">{orb.title}</span>
          {/* The whole circle is the link (stretched over it), so the tilt stays on the disc. */}
          {orb.to && <Link className="hh-orb-link" to={orb.to} aria-label={orb.hint ?? orb.title} />}
        </motion.div>
      </motion.div>
    </motion.li>
  );
}

export function UpcomingCards({ lang }: { lang: UiLang }) {
  const reduced = useReducedMotion() ?? false;
  const t = COPY[lang];
  return (
    <section className="hh-section hh-explore" aria-labelledby="hh-explore-title">
      <div className="hh-head">
        <h2 id="hh-explore-title">
          <span lang="ta" className="hh-ta">
            மேலும் ஆராயுங்கள்
          </span>
          {t.title}
        </h2>
        <p>{t.sub}</p>
      </div>
      <ul className="hh-orbs">
        {ORBS.map((orb, i) => (
          <OrbCard key={orb.id} orb={orb} index={i} reduced={reduced} />
        ))}
      </ul>
    </section>
  );
}
