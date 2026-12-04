/**
 * Family Circle page (/family-circle) — "Stories that Travel Across Generations", from the Family Circle
 * mockup: a family gathered round a grandmother telling a story, her memories floating up as glowing
 * picture cards; four ways to take part on the right; the Golden Times collection; and a closing bar with
 * the preview, guardian registration and sign-in.
 *
 * The four features, the memory cards, the Golden Times pictures and the preview are placeholders for now:
 * they show a short "coming soon" note. Create Guardian Account and Sign In are real links.
 * Pictures: ASSETS lists stand-ins from the project's artwork until the Family Circle artwork arrives.
 */
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { motion, useReducedMotion } from "motion/react";
import { BookOpen, Film, Infinity as InfinityIcon, Leaf, Mic, Play, User, UserPlus, Users, type LucideIcon } from "lucide-react";
import { MaruthamNav } from "./MaruthamNav";
import "./maruthamHome.css";
import "./familyCircle.css";

/** Stand-ins until the Family Circle artwork arrives (see the prompts). */
const ASSETS = {
  scene: "/marutham/card-family.webp", // → /family-circle/scene.webp (grandmother telling a story to the family)
  memories: ["/marutham/card-immersive.webp", "/marutham/card-lens.webp", "/home-art/arena-chola-king.jpg", "/marutham/card-stories.webp"], // → memory-1..4.webp
  golden: [
    "/marutham/card-immersive.webp", // → golden-village.webp
    "/home-art/arena-chola-king.jpg", // → golden-heritage.webp
    "/home-art/tamixa-game.webp", // → golden-skills.webp
    "/marutham/card-lens.webp", // → golden-nature.webp
    "/marutham/card-family.webp", // → golden-lessons.webp
  ],
};

const FEATURES: { title: string; text: string; Icon: LucideIcon }[] = [
  { title: "Tell Your Story", text: "Record voice, video or create with an avatar.", Icon: Mic },
  { title: "Golden Times", text: "Relive classic stories, local history and cultural treasures.", Icon: BookOpen },
  { title: "Together Learn", text: "Discuss, explore and discover new insights as a family.", Icon: Users },
  { title: "Preserve & Pass On", text: "Keep your family stories safe for future generations.", Icon: InfinityIcon },
];

const GOLDEN = ["Village Life Stories", "Our Heritage", "Traditional Skills", "People & Nature", "Life Lessons"];

/** Where each memory card floats over the scene (percent of the scene) and its tilt. */
const MEMORY_SPOTS = [
  { x: 27, y: 18, w: 9, tilt: -8 },
  { x: 37.5, y: 12, w: 15, tilt: -3 },
  { x: 54, y: 11, w: 9.5, tilt: 6 },
  { x: 55, y: 25, w: 9, tilt: 3 },
];

const EASE = [0.16, 1, 0.3, 1] as const;

export default function FamilyCircle() {
  const reduced = useReducedMotion();
  const [note, setNote] = useState<string | null>(null);

  useEffect(() => {
    if (!note) return;
    const t = window.setTimeout(() => setNote(null), 2600);
    return () => window.clearTimeout(t);
  }, [note]);

  useEffect(() => {
    const prev = document.title;
    document.title = "Tamixa — Family Circle";
    return () => {
      document.title = prev;
    };
  }, []);

  const soon = (what: string) => () => setNote(`${what} is coming soon.`);
  const rise = (delay: number) =>
    reduced ? {} : { initial: { opacity: 0, y: 24 }, animate: { opacity: 1, y: 0 }, transition: { duration: 0.8, delay, ease: EASE } };

  return (
    <div className="dh fc">
      {/* The family scene, with the grandmother's memories floating above it. */}
      <div className="fc-stage" aria-hidden>
        <img className="fc-scene" src={ASSETS.scene} alt="" />
        <div className="fc-shade" />
        {MEMORY_SPOTS.map((m, i) => (
          <motion.span
            key={i}
            className="fc-memory"
            style={{ left: `${m.x}%`, top: `${m.y}%`, width: `${m.w}%`, rotate: m.tilt }}
            {...(reduced
              ? {}
              : {
                  initial: { opacity: 0, y: 40, scale: 0.6 },
                  animate: { opacity: 1, y: [0, -8, 0], scale: 1 },
                  transition: {
                    opacity: { duration: 0.9, delay: 0.6 + i * 0.2 },
                    scale: { duration: 0.9, delay: 0.6 + i * 0.2, ease: EASE },
                    y: { duration: 5 + i, delay: 1.6 + i * 0.3, repeat: Infinity, ease: "easeInOut" },
                  },
                })}
          >
            <img src={ASSETS.memories[i]} alt="" />
          </motion.span>
        ))}
      </div>

      <MaruthamNav onSoon={soon} />

      <main id="main" className="dh-main fc-main">
        <div className="fc-top">
          <section className="fc-hero" aria-labelledby="fc-title">
            <motion.p className="fc-badge" {...rise(0)}>
              <Users size={18} aria-hidden /> Family Circle
            </motion.p>
            <motion.h1 id="fc-title" className="fc-title" {...rise(0.05)}>
              <span className="fc-title-1">Stories that Travel Across</span>
              <span className="fc-title-2">Generations</span>
            </motion.h1>
            <motion.span className="dh-flourish" aria-hidden {...rise(0.12)} />
            <motion.p className="fc-lead" {...rise(0.2)}>
              A shared space for families to narrate, preserve and explore stories, experiences and wisdom together.
            </motion.p>
          </section>

          <ul className="fc-features" aria-label="What families can do">
            {FEATURES.map((f, i) => (
              <motion.li
                key={f.title}
                {...(reduced ? {} : { initial: { opacity: 0, x: 30 }, animate: { opacity: 1, x: 0 }, transition: { duration: 0.7, delay: 0.3 + i * 0.12, ease: EASE } })}
              >
                <button type="button" className="fc-feature" onClick={soon(f.title)}>
                  <span className="fc-feature-icon" aria-hidden>
                    <f.Icon size={26} />
                  </span>
                  <span>
                    <strong className="fc-feature-title">{f.title}</strong>
                    <span className="fc-feature-text">{f.text}</span>
                  </span>
                </button>
              </motion.li>
            ))}
          </ul>
        </div>

        <section className="fc-golden" aria-labelledby="fc-golden-title">
          <div className="fc-golden-head">
            <span className="fc-golden-icon" aria-hidden>
              <Film size={34} />
            </span>
            <div>
              <h2 id="fc-golden-title" className="fc-golden-title">
                Golden Times
              </h2>
              <p className="fc-golden-sub">A growing collection of rooted stories, experiences and life lessons.</p>
            </div>
          </div>
          <ul className="fc-golden-list">
            {GOLDEN.map((label, i) => (
              <li key={label}>
                <button type="button" className="fc-golden-card" onClick={soon(label)}>
                  <img src={ASSETS.golden[i]} alt="" />
                  <span className="fc-golden-label">
                    <span className="fc-play" aria-hidden>
                      <Play size={14} fill="currentColor" />
                    </span>
                    {label}
                  </span>
                </button>
              </li>
            ))}
          </ul>
        </section>

        <section className="fc-bar" aria-label="Get started">
          <div className="fc-bar-text">
            <span className="fc-bar-icon" aria-hidden>
              <Leaf size={24} />
            </span>
            <div>
              <p className="fc-bar-title">Create, Share, Learn Together</p>
              <p className="fc-bar-sub">Turn your family’s experiences into a lasting learning journey.</p>
            </div>
          </div>
          <div className="fc-actions">
            <button type="button" className="fc-preview" onClick={soon("The Family Circle preview")}>
              <Play size={16} fill="currentColor" aria-hidden /> Watch Family Circle Preview <em>(2:18)</em>
            </button>
            <Link to="/register" className="fc-guardian">
              <UserPlus size={20} aria-hidden /> Create Guardian Account
            </Link>
            <Link to="/login" className="fc-signin">
              <User size={18} aria-hidden /> Sign In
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
