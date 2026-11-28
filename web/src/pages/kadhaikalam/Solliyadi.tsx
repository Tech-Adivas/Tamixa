/**
 * Solliyadi (சொல்லியடி, /kadhaikalam/solliyadi): the decision stories, as in the Android app's Kadhaikalam — the
 * listener becomes the story's hero and decides what happens; different choices lead to different endings. The
 * stories are the "Play the Story" ones that aren't told Rashomon-style (playStories.ts), from the live library or
 * the backup. Same look as Ethir Puthir (rashomon.css) and the site's top bar.
 */
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { motion, useReducedMotion } from "motion/react";
import { ArrowLeft, BookOpen, GitBranch } from "lucide-react";
import { MaruthamNav } from "../MaruthamNav";
import { KADHAIKALAM_PATH } from "../rashomon/paths";
import { PlayStoryCards } from "./PlayStoryCards";
import { isDecision, usePlayStories } from "./playStories";
import "../maruthamHome.css";
import "../rashomon/rashomon.css";
import "./playStory.css";

const EASE = [0.16, 1, 0.3, 1] as const;
const SOLLIYADI_ART = "/kadhaikalam/solliyadi.webp";

export default function Solliyadi() {
  const reduced = useReducedMotion();
  const state = usePlayStories();
  const [note, setNote] = useState<string | null>(null);
  const stories =
    state.status === "ready" ? state.stories.filter(isDecision) : [];

  useEffect(() => {
    if (!note) return;
    const t = window.setTimeout(() => setNote(null), 2600);
    return () => window.clearTimeout(t);
  }, [note]);

  useEffect(() => {
    const prev = document.title;
    document.title = "Tamixa — Solliyadi";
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
        <section className="rs-hero" aria-labelledby="sl-title">
          <Link to={KADHAIKALAM_PATH} className="rs-back">
            <ArrowLeft size={18} aria-hidden /> <span lang="ta">கதைக்களம்</span>
          </Link>
          <motion.p className="rs-badge" {...rise(0)}>
            <GitBranch size={18} aria-hidden /> You decide what happens
          </motion.p>
          <motion.h1
            id="sl-title"
            className="rs-title"
            lang="ta"
            {...rise(0.05)}
          >
            சொல்லியடி
          </motion.h1>
          <motion.span className="dh-flourish" aria-hidden {...rise(0.12)} />
          <motion.p className="rs-lead" {...rise(0.2)}>
            Solliyadi: become the hero of the story. At every turn, you choose
            what happens next, and each choice leads somewhere different. Play
            again and choose differently to find every ending.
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
              section="சொல்லியடி"
              art={SOLLIYADI_ART}
              kind="decision"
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
