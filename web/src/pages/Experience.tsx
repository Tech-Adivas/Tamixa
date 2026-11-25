/**
 * Experience page (/experience) — "Marutham – Water for Every Field", from the Experience mockup.
 * The village scene fills the top with the girl looking in, clickable spots on the scene (Talk to Farmer,
 * Discover Activity, Inspect Canal), the Context Lens note and a mini map; then "Your Adventure Begins"
 * (three ways to play and a Gameplay Concept slider) and a closing bar with sign-in links.
 *
 * The spots, the map, the demo and the slider's pictures are placeholders until the game exists:
 * they show a short "coming soon" note. Sign In to Explore and Guardian Registration are real links.
 * Pictures: ASSETS lists stand-ins from the home page's artwork until the Experience artwork arrives.
 */
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { motion, useReducedMotion } from "motion/react";
import { ChevronLeft, ChevronRight, Compass, Flag, Gamepad2, MapPin, MessageSquareText, Minus, Play, Plus, Search, ShipWheel, Sprout, User, type LucideIcon } from "lucide-react";
import { MaruthamNav } from "./MaruthamNav";
import "./maruthamHome.css";
import "./experience.css";

/** Stand-ins until the Experience artwork arrives (see the prompts). */
const ASSETS = {
  scene: "/marutham/scene.webp", // → /experience/scene.webp (the living village: farmers, oxen, children, canal gate)
  girl: "/marutham/girl.webp",
  scroll: "/marutham/scroll.webp",
  map: "/marutham/card-lens.webp", // → /experience/map.webp (round top-down village map)
  concepts: ["/marutham/card-lens.webp", "/marutham/card-immersive.webp", "/marutham/card-family.webp"], // → canal-gate game shots
};

/** Spots on the scene (percent of the picture), from the mockup. */
const HOTSPOTS = [
  { label: "Talk to Farmer", x: 47, y: 25 },
  { label: "Discover Activity", x: 77, y: 25 },
  { label: "Inspect Canal", x: 79, y: 39 },
];

const FEATURES: { title: string; text: string; Icon: LucideIcon }[] = [
  { title: "Explore Freely", text: "Roam the village, fields, and canals. Discover people, places and things to learn from.", Icon: Compass },
  { title: "Meet the Villagers", text: "Talk to farmers, families and elders. Hear their needs and different perspectives.", Icon: MessageSquareText },
  { title: "Play Canal Challenge", text: "Try hands-on activities like adjusting the water gate to share water fairly.", Icon: ShipWheel },
];

const VERBS = ["Explore", "Interact", "Play", "Investigate", "Decide"];

const EASE = [0.16, 1, 0.3, 1] as const;

export default function Experience() {
  const reduced = useReducedMotion();
  const [note, setNote] = useState<string | null>(null);
  const [shot, setShot] = useState(0);

  useEffect(() => {
    if (!note) return;
    const t = window.setTimeout(() => setNote(null), 2600);
    return () => window.clearTimeout(t);
  }, [note]);

  useEffect(() => {
    const prev = document.title;
    document.title = "Tamixa — Marutham Experience";
    return () => {
      document.title = prev;
    };
  }, []);

  const soon = (what: string) => () => setNote(`${what} is coming soon.`);
  const rise = (delay: number) =>
    reduced ? {} : { initial: { opacity: 0, y: 24 }, animate: { opacity: 1, y: 0 }, transition: { duration: 0.8, delay, ease: EASE } };
  const shots = ASSETS.concepts.length;

  return (
    <div className="dh xp">
      {/* The scene, with the girl, the spots, the Context Lens note and the map pinned to places on it. */}
      <div className="dh-stage xp-stage">
        <div className="dh-stage-box">
          <img className="dh-scene-img" src={ASSETS.scene} alt="" aria-hidden />
          <div className="dh-shade" aria-hidden />
          <motion.div
            className="dh-girl xp-girl"
            aria-hidden
            {...(reduced ? {} : { initial: { opacity: 0, x: -70, y: 30, scale: 0.94 }, animate: { opacity: 1, x: 0, y: 0, scale: 1 }, transition: { duration: 1.3, delay: 0.4, ease: EASE } })}
          >
            <span className="dh-girl-glow" />
            <img className="dh-girl-img" src={ASSETS.girl} alt="" />
          </motion.div>

          {HOTSPOTS.map((h, i) => (
            <motion.button
              key={h.label}
              type="button"
              className="xp-spot"
              style={{ left: `${h.x}%`, top: `${h.y}%` }}
              onClick={soon(h.label)}
              {...(reduced ? {} : { initial: { opacity: 0, y: -10 }, animate: { opacity: 1, y: 0 }, transition: { duration: 0.6, delay: 1.1 + i * 0.15, ease: EASE } })}
            >
              <MapPin size={18} aria-hidden /> {h.label}
            </motion.button>
          ))}

          <motion.button type="button" className="xp-lens" onClick={soon("Context Lens")} {...rise(1.5)}>
            <span className="xp-lens-icon" aria-hidden>
              <Search size={18} />
            </span>
            <span className="xp-lens-text">
              <strong>Context Lens</strong>
              <span>Tap a place, object or situation to see explanations and evidence.</span>
            </span>
          </motion.button>

        </div>
        <div className="xp-map">
          <button type="button" className="xp-map-disc" aria-label="Village map" onClick={soon("The village map")} style={{ backgroundImage: `url(${ASSETS.map})` }}>
            <span className="xp-map-n" aria-hidden>
              N
            </span>
            <span className="xp-map-you" aria-hidden />
          </button>
          <button type="button" className="xp-map-zoom" aria-label="Zoom in" onClick={soon("Map zoom")}>
            <Plus size={14} aria-hidden />
          </button>
          <button type="button" className="xp-map-zoom" aria-label="Zoom out" onClick={soon("Map zoom")}>
            <Minus size={14} aria-hidden />
          </button>
        </div>
      </div>

      <MaruthamNav active="Experience" right="signin" onSoon={soon} />

      <main id="main" className="dh-main xp-main">
        <section className="xp-hero" aria-labelledby="xp-title">
          <motion.p className="xp-badge" {...rise(0)}>
            <Gamepad2 size={18} aria-hidden /> MVP in development
          </motion.p>
          <motion.h1 id="xp-title" className="dh-title xp-title" {...rise(0.05)}>
            <span className="dh-title-1">Marutham –</span>
            <span className="dh-title-2">Water for Every Field</span>
          </motion.h1>
          <motion.span className="dh-flourish" aria-hidden {...rise(0.12)} />
          <motion.p className="xp-lead" {...rise(0.2)}>
            Explore a living village. Meet its people. Discover the water challenge through play.
          </motion.p>
          <motion.button type="button" className="xp-quest" style={{ backgroundImage: `url(${ASSETS.scroll})` }} onClick={soon("The quest preview")} {...rise(0.3)}>
            <span className="xp-quest-kicker">
              <Flag size={16} aria-hidden /> Quest Preview
            </span>
            <span className="xp-quest-name">Water for Every Field</span>
          </motion.button>
        </section>

        <section className="xp-adventure" aria-labelledby="xp-adventure-title">
          <div className="xp-adventure-main">
            <h2 id="xp-adventure-title" className="xp-adventure-title">
              <Sprout size={28} aria-hidden /> Your Adventure Begins
            </h2>
            <ul className="xp-features">
              {FEATURES.map((f) => (
                <li key={f.title} className="xp-feature">
                  <span className="xp-feature-icon" aria-hidden>
                    <f.Icon size={28} />
                  </span>
                  <span>
                    <strong className="xp-feature-title">{f.title}</strong>
                    <span className="xp-feature-text">{f.text}</span>
                  </span>
                </li>
              ))}
            </ul>
          </div>
          <figure className="xp-concept">
            <img src={ASSETS.concepts[shot]} alt={`Gameplay concept ${shot + 1} of ${shots}`} />
            <figcaption className="xp-concept-tag">
              <Gamepad2 size={16} aria-hidden /> Gameplay Concept
            </figcaption>
            <div className="xp-concept-controls">
              <button type="button" aria-label="Previous concept" onClick={() => setShot((shot + shots - 1) % shots)}>
                <ChevronLeft size={18} aria-hidden />
              </button>
              <span className="xp-concept-track" aria-hidden>
                <span style={{ left: `${(shot / Math.max(1, shots - 1)) * 100}%` }} />
              </span>
              <button type="button" aria-label="Next concept" onClick={() => setShot((shot + 1) % shots)}>
                <ChevronRight size={18} aria-hidden />
              </button>
            </div>
          </figure>
        </section>

        <section className="xp-bar" aria-label="Get started">
          <p className="xp-verbs">
            <Gamepad2 size={26} aria-hidden />
            {VERBS.map((v, i) => (
              <span key={v}>
                {i > 0 ? <span className="xp-dot" aria-hidden>•</span> : null}
                {v}
              </span>
            ))}
          </p>
          <div className="xp-actions">
            <button type="button" className="xp-demo" onClick={soon("The demo preview")}>
              <Play size={18} fill="currentColor" aria-hidden /> Watch Demo Preview <em>(Concept)</em>
            </button>
            <Link to="/login" className="xp-signin">
              <User size={18} aria-hidden /> Sign In to Explore
            </Link>
            <Link to="/register" className="xp-guardian">
              Guardian Registration
            </Link>
          </div>
        </section>
      </main>

      {note ? (
        <p className="dh-note" role="status">
          {note}
        </p>
      ) : null}
    </div>
  );
}
