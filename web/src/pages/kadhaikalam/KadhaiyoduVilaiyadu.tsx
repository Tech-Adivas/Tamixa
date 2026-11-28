/**
 * Kadhaiyodu Vilaiyadu (கதையோடு விளையாடு, /kadhaikalam/kadhaiyodu-vilaiyadu): the hands-on stories, as in the
 * Android app's Kadhaikalam — after each scene Tamixa hands the listener a small real-life task (fill a bank form,
 * find a shelf on a map, sort the rubbish …). They are the "Learn with Tamixa" stories (playStories.ts), from the
 * live library or the backup, played in LearnStoryPlayer. Same look as Ethir Puthir and Solliyadi.
 */
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { motion, useReducedMotion } from "motion/react";
import { ArrowLeft, BookOpen, Hand } from "lucide-react";
import { MaruthamNav } from "../MaruthamNav";
import { KADHAIKALAM_PATH } from "../rashomon/paths";
import { PlayStoryCards } from "./PlayStoryCards";
import { isLearn, usePlayStories } from "./playStories";
import "../maruthamHome.css";
import "../rashomon/rashomon.css";
import "./playStory.css";

const EASE = [0.16, 1, 0.3, 1] as const;
const SECTION_ART = "/kadhaikalam/kadhaiyodu-vilaiyadu.webp";

export default function KadhaiyoduVilaiyadu() {
  const reduced = useReducedMotion();
  const state = usePlayStories();
  const [note, setNote] = useState<string | null>(null);
  const stories = state.status === "ready" ? state.stories.filter(isLearn) : [];

  useEffect(() => {
    if (!note) return;
    const t = window.setTimeout(() => setNote(null), 2600);
    return () => window.clearTimeout(t);
  }, [note]);

  useEffect(() => {
    const prev = document.title;
    document.title = "Tamixa — Kadhaiyodu Vilaiyadu";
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
        <section className="rs-hero" aria-labelledby="kv-title">
          <Link to={KADHAIKALAM_PATH} className="rs-back">
            <ArrowLeft size={18} aria-hidden /> <span lang="ta">கதைக்களம்</span>
          </Link>
          <motion.p className="rs-badge" {...rise(0)}>
            <Hand size={18} aria-hidden /> Learn by doing
          </motion.p>
          <motion.h1
            id="kv-title"
            className="rs-title"
            lang="ta"
            {...rise(0.05)}
          >
            கதையோடு விளையாடு
          </motion.h1>
          <motion.span className="dh-flourish" aria-hidden {...rise(0.12)} />
          <motion.p className="rs-lead" {...rise(0.2)}>
            Kadhaiyodu Vilaiyadu: play along with the story. After each scene,
            Tamixa gives you a small real-life task, like filling a bank form,
            finding a book in the library or sorting the rubbish. Get it right
            and the story goes on!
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
              section="கதையோடு விளையாடு"
              art={SECTION_ART}
              kind="learn"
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
