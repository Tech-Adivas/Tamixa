/**
 * Family Circle page (/family-circle) — "Stories that Travel Across Generations", from the Family Circle
 * mockup: a family gathered round a grandmother and her photo album; four ways to take part on the right;
 * and the Golden Times collection.
 *
 * The four features and the Golden Times pictures are placeholders for now: they show a short "coming soon" note.
 * Pictures: ASSETS lists stand-ins from the project's artwork until the Family Circle artwork arrives.
 */
import { useEffect, useState } from "react";
import { motion, useReducedMotion } from "motion/react";
import { BookOpen, Film, Infinity as InfinityIcon, Mic, Play, Users, type LucideIcon } from "lucide-react";
import { MaruthamNav } from "./MaruthamNav";
import "./maruthamHome.css";
import "./familyCircle.css";

/** Stand-ins until the Family Circle artwork arrives (see the prompts). */
const ASSETS = {
  scene: "/family-circle/scene.webp", // the family gathered round the grandmother and her photo album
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
      {/* The family scene: the family gathered round the grandmother and her photo album. */}
      <div className="fc-stage" aria-hidden>
        <img className="fc-scene" src={ASSETS.scene} alt="" />
        <div className="fc-shade" />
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
          {/* The cards glide by in a loop: the set, then the same set again (hidden from screen readers and the
              keyboard), moved by one set's width. Pointing at or tabbing to a card pauses it. */}
          <div className="fc-golden-strip">
            <div className="fc-golden-track">
              {[false, true].map((copy) => (
                <ul key={String(copy)} className="fc-golden-list" aria-hidden={copy || undefined}>
                  {GOLDEN.map((label, i) => (
                    <li key={label}>
                      <button type="button" className="fc-golden-card" onClick={soon(label)} tabIndex={copy ? -1 : undefined}>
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
              ))}
            </div>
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
