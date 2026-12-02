/**
 * Kathai Kelu (கதை கேளு, /kadhaikalam/kathai-kelu): imaginative tales, as in the Android app's கதை கேளு section —
 * one continuous story told scene after scene by the narrator, with no choices. The stories are the "Play the
 * Story" ones with storyStyle "kathai_kelu" (playStories.ts), from the live library or the backup, shown as poster
 * cards and played in PlayStoryPlayer. Same look as Ethir Puthir (rashomon.css) and the site's top bar.
 */
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { motion, useReducedMotion } from "motion/react";
import { ArrowLeft, BookOpen, Headphones } from "lucide-react";
import { MaruthamNav } from "../MaruthamNav";
import { KADHAIKALAM_PATH } from "../rashomon/paths";
import { PlayStoryCards } from "./PlayStoryCards";
import { isKathaiKelu, usePlayStories } from "./playStories";
import "../maruthamHome.css";
import "../rashomon/rashomon.css";
import "./playStory.css";

const EASE = [0.16, 1, 0.3, 1] as const;
const KATHAI_KELU_ART = "/kadhaikalam/posters/kathai-kelu.webp";

export default function KathaiKelu() {
  const reduced = useReducedMotion();
  const state = usePlayStories();
  const [note, setNote] = useState<string | null>(null);
  const stories =
    state.status === "ready" ? state.stories.filter(isKathaiKelu) : [];

  useEffect(() => {
    if (!note) return;
    const t = window.setTimeout(() => setNote(null), 2600);
    return () => window.clearTimeout(t);
  }, [note]);

  useEffect(() => {
    const prev = document.title;
    document.title = "Tamixa — Kathai Kelu";
    return () => {
      document.title = prev;
    };
  }, []);

  const rise = (delay: number) =>
    reduced
      ? {}
      : {
          initial: { opacity: 0, y: 24 },
          animate: { opacity: 1, y: 0 },
          transition: { duration: 0.8, delay, ease: EASE },
        };

  return (
    <div className="dh rs">
      <MaruthamNav
        onSoon={(what) => () => setNote(`${what} is coming soon.`)}
      />
      <main id="main" className="dh-main rs-main">
        <section className="rs-hero" aria-labelledby="kk-title">
          <Link to={KADHAIKALAM_PATH} className="rs-back">
            <ArrowLeft size={18} aria-hidden /> <span lang="ta">கதைக்களம்</span>
          </Link>
          <motion.p className="rs-badge" {...rise(0)}>
            <Headphones size={18} aria-hidden /> Sit back and listen
          </motion.p>
          <motion.h1
            id="kk-title"
            className="rs-title"
            lang="ta"
            {...rise(0.05)}
          >
            கதை கேளு
          </motion.h1>
          <motion.span className="dh-flourish" aria-hidden {...rise(0.12)} />
          <motion.p className="rs-lead" {...rise(0.2)}>
            Kathai Kelu: sit back and listen. Magical tales of talking radios,
            flying houses and a horse made of clouds, told scene after scene,
            each with a few real facts hidden inside.
          </motion.p>
        </section>

        {state.status === "loading" ? (
          <p className="rs-empty" role="status">
            Getting the stories…
          </p>
        ) : stories.length === 0 ? (
          <section className="rs-empty" aria-label="Stories">
            <BookOpen size={34} aria-hidden />
            <h2 className="rs-empty-title">
              The first stories are on their way
            </h2>
            <p>Come back soon.</p>
          </section>
        ) : (
          <ul className="rs-list" aria-label="Stories">
            <PlayStoryCards
              stories={stories}
              section="கதை கேளு"
              art={KATHAI_KELU_ART}
              kind="kathai-kelu"
            />
          </ul>
        )}
      </main>
      {note ? (
        <p className="dh-note" role="status">
          {note}
        </p>
      ) : null}
    </div>
  );
}
