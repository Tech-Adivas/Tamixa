/**
 * Stories (/kadhaikalam; once called Kadhaikalam, கதைக்களம்): the story ground. Five sections (one row on wide screens, three then two
 * across on smaller ones), each a painted poster card like the story covers, its Tamil name on it in a storybook hand, coloured
 * from its picture, with a short line below:
 * - எதிர் புதிர் (Ethir Puthir): one event, many eyes — the Rashomon stories (/kadhaikalam/ethir-puthir);
 * - கதை கேளு (Kathai Kelu): imaginative tales told scene after scene (/kadhaikalam/kathai-kelu);
 * - சொல்லியடி (Solliyadi): the decision stories, you choose what happens (/kadhaikalam/solliyadi);
 * - கதையோடு விளையாடு (Kadhaiyodu Vilaiyadu): hands-on stories, a task after each scene (/kadhaikalam/kadhaiyodu-vilaiyadu);
 * - எதிர்நீச்சல் (Ethirneechal): true stories of inspiring people who swam against the current (/kadhaikalam/ethirneechal).
 * Uses the home page's look (maruthamHome.css) and top bar. Pictures: public/kadhaikalam/posters/<id>.webp
 * (portrait 2:3, no text on them).
 */
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { motion, useReducedMotion } from "motion/react";
import { BookOpen } from "lucide-react";
import { MaruthamNav } from "../MaruthamNav";
import {
  ETHIR_PUTHIR_PATH,
  ETHIRNEECHAL_PATH,
  KADHAIYODU_VILAIYADU_PATH,
  KATHAI_KELU_PATH,
  SOLLIYADI_PATH,
} from "../rashomon/paths";
import "../maruthamHome.css";
import "../rashomon/rashomon.css";
import "./kadhaikalam.css";

type Section = {
  id: string;
  name: string;
  hint: string;
  image: string;
  to?: string;
};

const SECTIONS: Section[] = [
  {
    id: "ethir-puthir",
    name: "எதிர் புதிர்",
    hint: "One story, many sides",
    image: "/kadhaikalam/posters/ethir-puthir.webp",
    to: ETHIR_PUTHIR_PATH,
  },
  {
    id: "kathai-kelu",
    name: "கதை கேளு",
    hint: "Sit back and listen",
    image: "/kadhaikalam/posters/kathai-kelu.webp",
    to: KATHAI_KELU_PATH,
  },
  {
    id: "kadhaiyodu-vilaiyadu",
    name: "கதையோடு விளையாடு",
    hint: "Learn by doing",
    image: "/kadhaikalam/posters/kadhaiyodu-vilaiyadu.webp",
    to: KADHAIYODU_VILAIYADU_PATH,
  },
  {
    id: "solliyadi",
    name: "சொல்லியடி",
    hint: "You decide the story",
    image: "/kadhaikalam/posters/solliyadi.webp",
    to: SOLLIYADI_PATH,
  },
  {
    id: "ethirneechal",
    name: "எதிர்நீச்சல்",
    hint: "Lives that swam against the tide",
    image: "/kadhaikalam/posters/ethirneechal.webp",
    to: ETHIRNEECHAL_PATH,
  },
];

const EASE = [0.16, 1, 0.3, 1] as const;

export default function Kadhaikalam() {
  const reduced = useReducedMotion();
  const [note, setNote] = useState<string | null>(null);

  useEffect(() => {
    if (!note) return;
    const t = window.setTimeout(() => setNote(null), 2600);
    return () => window.clearTimeout(t);
  }, [note]);

  useEffect(() => {
    const prev = document.title;
    document.title = "Tamixa — Stories";
    return () => {
      document.title = prev;
    };
  }, []);

  const soon = (what: string) => () => setNote(`${what} is coming soon.`);

  const rise = (delay: number) =>
    reduced
      ? {}
      : {
          initial: { opacity: 0, y: 20 },
          animate: { opacity: 1, y: 0 },
          transition: { duration: 0.8, delay, ease: EASE },
        };

  return (
    <div className="dh kk">
      <MaruthamNav onSoon={soon} />
      <main id="main" className="dh-main kk-main">
        {/* The same header as each story section's page (and Family Circle's): a label, the heading, the gold line
            and a short lead. */}
        <section className="rs-hero kk-hero" aria-labelledby="kk-title">
          <motion.p className="rs-badge" {...rise(0)}>
            <BookOpen size={18} aria-hidden /> The story ground
          </motion.p>
          <motion.h1 id="kk-title" className="rs-title" {...rise(0.05)}>
            Stories
          </motion.h1>
          <motion.span className="dh-flourish" aria-hidden {...rise(0.12)} />
          <motion.p className="rs-lead" {...rise(0.2)}>
            Five ways into a story: hear one event from many sides, sit back and
            listen, play along, decide what happens next, or meet real people
            who swam against the tide.
          </motion.p>
        </section>

        <ul className="kk-grid" aria-label="Story sections">
          {SECTIONS.map((s, i) => {
            const body = (
              <>
                <span
                  className="rs-card-art"
                  style={{ backgroundImage: `url(${s.image})` }}
                  aria-hidden
                />
                {/* The name and a short line, coloured from the picture (kadhaikalam.css .kk-card-title--<id>). */}
                <span className="rs-card-text kk-card-text">
                  <span
                    className={`kk-card-title kk-card-title--${s.id}`}
                    lang="ta"
                  >
                    {s.name}
                  </span>
                  <span className="kk-tagline">{s.hint}</span>
                </span>
              </>
            );
            return (
              <motion.li
                key={s.id}
                className={`kk-item kk-item--${s.id}`}
                {...(reduced
                  ? {}
                  : {
                      initial: { opacity: 0, y: 30 },
                      animate: { opacity: 1, y: 0 },
                      transition: {
                        duration: 0.8,
                        delay: 0.15 + i * 0.12,
                        ease: EASE,
                      },
                    })}
              >
                {s.to ? (
                  <Link to={s.to} className="rs-card rs-card--poster kk-card">
                    {body}
                  </Link>
                ) : (
                  <button
                    type="button"
                    className="rs-card rs-card--poster kk-card is-soon"
                    onClick={soon(s.name)}
                  >
                    {body}
                  </button>
                )}
              </motion.li>
            );
          })}
        </ul>
      </main>
      {note ? (
        <p className="dh-note" role="status" lang="ta">
          {note}
        </p>
      ) : null}
    </div>
  );
}
