/**
 * The public home page at / — "Enter a World, Live the Experience" (the Marutham mockup).
 * The previous home page is at /old-home.
 *
 * Follows the mockup: deep green and amber gold, a glowing stone arch opening onto Marutham, a girl looking
 * in, the "Marutham · Water for Every Field" sign with Enter World, four feature cards and the five-step
 * Marutham Journey. Enter World, the cards, the journey steps and the top-bar links are placeholders for
 * now: they show a short "coming soon" note.
 *
 * Pictures: ASSETS lists the artwork (public/marutham): the arch scene, the girl and the four card pictures.
 */
import { useEffect, useState } from "react";
import { motion, useReducedMotion } from "motion/react";
import {
  BookOpen,
  ChevronRight,
  Glasses,
  Home as HomeIcon,
  Layers,
  Play,
  Scale,
  Search,
  Sprout,
  Users,
  type LucideIcon,
} from "lucide-react";
import { MaruthamNav } from "./MaruthamNav";
import "./maruthamHome.css";

/** Stand-in pictures; replace with the generated artwork (see the prompts) when it arrives. */
const ASSETS = {
  scene: "/marutham/scene-3.webp", // the stone arch with its opening cut out (see-through), for the video
  scroll: "/marutham/scroll.webp", // the parchment banner behind "Marutham" (your artwork)
  girl: "/marutham/girl.webp", // the girl looking in (your artwork)
  cards: {
    immersive: "/marutham/card-immersive.webp", // paddy fields by the stream (your artwork)
    stories: "/marutham/card-stories.webp", // the village house veranda (your artwork)
    lens: "/marutham/card-lens.webp", // the water steps and canal (your artwork)
    family: "/marutham/card-family.webp", // the banyan tree and stone platform (your artwork)
  },
};


const CARDS: { id: keyof typeof ASSETS.cards; title: string; text: string; Icon: LucideIcon; tone: "green" | "amber" }[] = [
  { id: "immersive", title: "Immersive Experience", text: "Step inside Marutham through rich, interactive experiences.", Icon: Glasses, tone: "green" },
  { id: "stories", title: "Stories & Perspectives", text: "Hear real voices, diverse viewpoints, and lived experiences from the people of Marutham.", Icon: BookOpen, tone: "amber" },
  { id: "lens", title: "Context Lens", text: "Dig deeper into the “why” — explore data, history, systems, and real-world context.", Icon: Search, tone: "green" },
  { id: "family", title: "Family Circle", text: "Explore, discuss, and learn together across generations.", Icon: Users, tone: "amber" },
];

const JOURNEY: { a: string; b: string; Icon: LucideIcon }[] = [
  { a: "Explore", b: "the Village", Icon: HomeIcon },
  { a: "Hear", b: "Perspectives", Icon: Users },
  { a: "Investigate", b: "the Evidence", Icon: Layers },
  { a: "Make", b: "a Decision", Icon: Scale },
  { a: "See", b: "the Impact", Icon: Sprout },
];

const EASE = [0.16, 1, 0.3, 1] as const;

/** The video for the arch's opening: free Pixabay clip 367457 (see public/marutham/arch-video-SOURCE.txt). */
const ARCH_VIDEO = {
  webm: "/marutham/arch-video.webm",
  mp4: "/marutham/arch-video.mp4",
  poster: "/marutham/arch-video-poster.webp",
};

function MaruthamSign({ className, onEnter }: { className: string; onEnter: () => void }) {
  return (
    <div className={`dh-sign ${className}`} style={{ backgroundImage: `url(${ASSETS.scroll})` }}>
      <p className="dh-sign-name">Marutham</p>
      <p className="dh-sign-sub">Water for Every Field</p>
      <button type="button" className="dh-enter" onClick={onEnter}>
        <Play size={18} fill="currentColor" aria-hidden /> Enter World
      </button>
    </div>
  );
}

/**
 * The home page. By default: the stone arch with the village video playing in its opening, no girl and no
 * Marutham scroll. `withGirl` / `withSign` / `scene` / `archVideo` switch those parts for other layouts.
 */
export default function MaruthamHome({
  withGirl = false,
  withSign = false,
  scene = ASSETS.scene,
  archVideo = true,
}: {
  withGirl?: boolean;
  withSign?: boolean;
  scene?: string;
  /** Play the village video behind the picture, showing through its see-through arch opening. */
  archVideo?: boolean;
}) {
  const reduced = useReducedMotion();
  const [note, setNote] = useState<string | null>(null);

  // The placeholder note fades after a moment.
  useEffect(() => {
    if (!note) return;
    const t = window.setTimeout(() => setNote(null), 2600);
    return () => window.clearTimeout(t);
  }, [note]);

  const soon = (what: string) => () => setNote(`${what} is coming soon.`);
  const rise = (delay: number) =>
    reduced ? {} : { initial: { opacity: 0, y: 24 }, animate: { opacity: 1, y: 0 }, transition: { duration: 0.8, delay, ease: EASE } };

  useEffect(() => {
    const prev = document.title;
    document.title = "Tamixa — Enter a World";
    return () => {
      document.title = prev;
    };
  }, []);

  return (
    <div className="dh">
      {/* The picture, sized like "cover", with the girl and the sign pinned to spots in it (so they stay on the
          arch at every screen size). */}
      <div className="dh-stage">
        <div className="dh-stage-box">
          {/* A farmer ploughing the paddy with two oxen, behind the picture: it shows through the arch's see-through
              opening, so the stone frames it exactly (still under reduced motion). */}
          {archVideo ? (
            <div className="dh-arch-video" aria-hidden>
              {reduced ? (
                <img src={ARCH_VIDEO.poster} alt="" />
              ) : (
                <video autoPlay muted loop playsInline preload="auto" poster={ARCH_VIDEO.poster}>
                  <source src={ARCH_VIDEO.webm} type="video/webm" />
                  <source src={ARCH_VIDEO.mp4} type="video/mp4" />
                </video>
              )}
            </div>
          ) : null}
          <img className="dh-scene-img" src={scene} alt="" aria-hidden />
          <div className="dh-shade" aria-hidden />
          {/* The girl walks in from the left and fades up, then breathes gently while she looks into Marutham. */}
          {withGirl && ASSETS.girl ? (
            <motion.div
              className="dh-girl"
              aria-hidden
              {...(reduced
                ? {}
                : {
                    initial: { opacity: 0, x: -70, y: 30, scale: 0.94 },
                    animate: { opacity: 1, x: 0, y: 0, scale: 1 },
                    transition: { duration: 1.3, delay: 0.45, ease: EASE },
                  })}
            >
              <span className="dh-girl-glow" />
              <img className="dh-girl-img" src={ASSETS.girl} alt="" />
            </motion.div>
          ) : null}
          {/* The scroll unrolls open after she arrives, then floats. */}
          {withSign ? (
            <div className="dh-sign-spot">
              <motion.div
                {...(reduced
                  ? {}
                  : {
                      initial: { opacity: 0, scaleX: 0.25, y: 14 },
                      animate: { opacity: 1, scaleX: 1, y: 0 },
                      transition: { duration: 0.9, delay: 1.2, ease: EASE },
                    })}
              >
                <MaruthamSign className="dh-sign--on-scene" onEnter={soon("The Marutham world")} />
              </motion.div>
            </div>
          ) : null}
        </div>
      </div>

      <MaruthamNav active="Home" right="account" onSoon={soon} />

      <main id="main" className="dh-main">
        <section className="dh-hero" aria-labelledby="dh-title">
          <div className="dh-copy">
            <motion.h1 id="dh-title" className="dh-title" {...rise(0.05)}>
              <span className="dh-title-1">Enter a World,</span>
              <span className="dh-title-2">Live the Experience</span>
            </motion.h1>
            <motion.span className="dh-flourish" aria-hidden {...rise(0.15)} />
            <motion.p className="dh-lead" {...rise(0.22)}>
              Step into Marutham, meet its people, explore real challenges, and make meaningful decisions.
            </motion.p>
          </div>


          {withSign ? <MaruthamSign className="dh-sign--in-flow" onEnter={soon("The Marutham world")} /> : null}
        </section>

        <section className="dh-cards" aria-label="What you can do">
          {CARDS.map((c, i) => (
            <motion.button
              key={c.id}
              type="button"
              className={`dh-card dh-card--${c.tone}`}
              onClick={soon(c.title)}
              {...(reduced ? {} : { initial: { opacity: 0, y: 30 }, whileInView: { opacity: 1, y: 0 }, viewport: { once: true, amount: 0.1 }, transition: { duration: 0.7, delay: i * 0.1, ease: EASE } })}
            >
              <span className="dh-card-art" style={{ backgroundImage: `url(${ASSETS.cards[c.id]})` }} aria-hidden />
              <span className="dh-card-icon" aria-hidden>
                <c.Icon size={30} />
              </span>
              <span className="dh-card-text">
                <span className="dh-card-title">{c.title}</span>
                <span className="dh-card-body">{c.text}</span>
              </span>
            </motion.button>
          ))}
        </section>

        <section className="dh-journey" aria-labelledby="dh-journey-title">
          <div className="dh-journey-head">
            <Sprout size={30} className="dh-journey-sprout" aria-hidden />
            <div>
              <h2 id="dh-journey-title" className="dh-journey-title">
                The Marutham Journey
              </h2>
              <p className="dh-journey-sub">A guided experience from exploration to real impact</p>
            </div>
          </div>
          <ol className="dh-steps">
            {JOURNEY.map((s, i) => (
              <li key={s.a + s.b} className="dh-step-item">
                <button type="button" className="dh-step" onClick={soon(`${s.a} ${s.b}`)}>
                  <span className="dh-step-icon" aria-hidden>
                    <s.Icon size={24} />
                  </span>
                  <span className="dh-step-label">
                    {s.a}
                    <br />
                    {s.b}
                  </span>
                </button>
                {i < JOURNEY.length - 1 ? <ChevronRight className="dh-step-arrow" size={22} aria-hidden /> : null}
              </li>
            ))}
          </ol>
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
