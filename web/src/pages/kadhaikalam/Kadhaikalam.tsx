/**
 * Kadhaikalam (கதைக்களம், /kadhaikalam): the story ground, like the app's screen. Four sections (two by two), each a
 * picture standing on a glowing gold ring with its Tamil name below:
 * - எதிர் புதிர் (Ethir Puthir): one event, many eyes — the Rashomon stories (/kadhaikalam/ethir-puthir);
 * - சொல்லியடி (Solliyadi): the decision stories, you choose what happens (/kadhaikalam/solliyadi);
 * - கதையோடு விளையாடு (Kadhaiyodu Vilaiyadu): hands-on stories, a task after each scene (/kadhaikalam/kadhaiyodu-vilaiyadu);
 * - எதிர்நீச்சல் (Ethirneechal): true stories of inspiring people who swam against the current (/kadhaikalam/ethirneechal).
 * Uses the home page's look (maruthamHome.css) and top bar. Pictures: public/kadhaikalam (cut-outs).
 */
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { motion, useReducedMotion } from "motion/react";
import { MaruthamNav } from "../MaruthamNav";
import { EthirPuthirArt } from "./EthirPuthirArt";
import { KadhaiyoduArt, SolliyadiArt } from "./SectionArts";
import {
  ETHIR_PUTHIR_PATH,
  ETHIRNEECHAL_PATH,
  KADHAIYODU_VILAIYADU_PATH,
  SOLLIYADI_PATH,
} from "../rashomon/paths";
import "../maruthamHome.css";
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
    image: "/kadhaikalam/ethir-puthir.webp",
    to: ETHIR_PUTHIR_PATH,
  },
  {
    id: "kadhaiyodu-vilaiyadu",
    name: "கதையோடு விளையாடு",
    hint: "Learn by doing",
    image: "/kadhaikalam/kadhaiyodu-vilaiyadu.webp",
    to: KADHAIYODU_VILAIYADU_PATH,
  },
  {
    id: "solliyadi",
    name: "சொல்லியடி",
    hint: "You decide the story",
    image: "/kadhaikalam/solliyadi.webp",
    to: SOLLIYADI_PATH,
  },
  {
    id: "ethirneechal",
    name: "எதிர்நீச்சல்",
    hint: "Lives that swam against the tide",
    image: "/kadhaikalam/ethirneechal.webp",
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
    document.title = "Tamixa — Kadhaikalam";
    return () => {
      document.title = prev;
    };
  }, []);

  const soon = (what: string) => () => setNote(`${what} is coming soon.`);

  return (
    <div className="dh kk">
      <MaruthamNav onSoon={soon} />
      <main id="main" className="dh-main kk-main">
        <motion.h1
          className="kk-title"
          lang="ta"
          {...(reduced
            ? {}
            : {
                initial: { opacity: 0, y: 20 },
                animate: { opacity: 1, y: 0 },
                transition: { duration: 0.8, ease: EASE },
              })}
        >
          கதைக்களம்
        </motion.h1>
        <p className="kk-sub">Kadhaikalam · the story ground</p>

        <ul className="kk-grid" aria-label="Kadhaikalam sections">
          {SECTIONS.map((s, i) => {
            const body = (
              <>
                <span className="kk-stage" aria-hidden>
                  {s.id === "ethir-puthir" ? (
                    <EthirPuthirArt />
                  ) : s.id === "kadhaiyodu-vilaiyadu" ? (
                    <KadhaiyoduArt />
                  ) : s.id === "solliyadi" ? (
                    <SolliyadiArt />
                  ) : (
                    <img className="kk-art" src={s.image} alt="" />
                  )}
                  <span className="kk-ring" />
                </span>
                <span className="kk-name" lang="ta">
                  {s.name}
                </span>
                <span className="kk-hint">{s.hint}</span>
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
                  <Link to={s.to} className="kk-section">
                    {body}
                  </Link>
                ) : (
                  <button
                    type="button"
                    className="kk-section is-soon"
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
