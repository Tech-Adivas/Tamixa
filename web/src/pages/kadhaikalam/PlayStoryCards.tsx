/**
 * Kadhaikalam stories as cards (the same cards as Ethir Puthir's), for use inside a `ul.rs-list`. A card opens
 * the story in PlayStoryPlayer (Learn with Tamixa stories: LearnStoryPlayer; கதை கேளு and எதிர் புதிர்: ContinuousStoryPlayer, one continuous recording, எதிர் புதிர் with its title and summary first, like the site's own stories); closing it puts focus back on the card. A story without its own picture shows the
 * section's Kadhaikalam artwork. Every section's cards are posters, like a film's cover: just the title over the picture.
 */
import { useCallback, useEffect, useRef, useState } from "react";
import { useLocation } from "react-router-dom";
import { motion, useReducedMotion } from "motion/react";
import { Play } from "lucide-react";
import { ContinuousStoryPlayer } from "./ContinuousStoryPlayer";
import { LearnStoryPlayer } from "./LearnStoryPlayer";
import { PlayStoryPlayer } from "./PlayStoryPlayer";
import { PosterTitle } from "../rashomon/PosterTitle";
import { type PlayStory } from "./playStories";
import { FavouriteHeart } from "./FavouriteHeart";
import { storyToOpen } from "./favouritesStore";
import {
  ETHIR_PUTHIR_PATH,
  KADHAIYODU_VILAIYADU_PATH,
  KATHAI_KELU_PATH,
  SOLLIYADI_PATH,
} from "../rashomon/paths";

/** Each kind's section page (where a favourite opens). */
const SECTION_PATH = {
  rashomon: ETHIR_PUTHIR_PATH,
  decision: SOLLIYADI_PATH,
  learn: KADHAIYODU_VILAIYADU_PATH,
  "kathai-kelu": KATHAI_KELU_PATH,
} as const;

const EASE = [0.16, 1, 0.3, 1] as const;

export function PlayStoryCards({
  stories,
  section,
  art,
  kind,
  delay = 0.25,
}: {
  stories: PlayStory[];
  /** The section's Tamil name (shown in the player). */
  section: string;
  /** The section's artwork, for stories without a picture. */
  art: string;
  kind: "rashomon" | "decision" | "learn" | "kathai-kelu";
  /** When the cards start rising in (seconds). */
  delay?: number;
}) {
  const reduced = useReducedMotion();
  const [open, setOpen] = useState<PlayStory | null>(null);
  const lastCard = useRef<HTMLButtonElement | null>(null);
  const close = useCallback(() => {
    setOpen(null);
    lastCard.current?.focus();
  }, []);

  // Arriving from "My favourites" (?open=play:<id>): open that story once the cards are here.
  const { search } = useLocation();
  const wanted = storyToOpen(search);
  useEffect(() => {
    if (!wanted?.startsWith("play:")) return;
    const s = stories.find((x) => `play:${x.id}` === wanted);
    if (s) setOpen(s);
  }, [wanted, stories]);

  return (
    <>
      {stories.map((s, i) => (
        <motion.li
          key={s.id}
          {...(reduced
            ? {}
            : {
                initial: { opacity: 0, y: 30 },
                animate: { opacity: 1, y: 0 },
                transition: {
                  duration: 0.7,
                  delay: delay + i * 0.08,
                  ease: EASE,
                },
              })}
        >
          <button
            type="button"
            className="rs-card rs-card--poster"
            onClick={(e) => {
              lastCard.current = e.currentTarget;
              setOpen(s);
            }}
          >
            <span
              className={`rs-card-art${s.cover ? "" : " ps-card-art--section"}`}
              style={{ backgroundImage: `url(${s.cover ?? art})` }}
              aria-hidden
            >
              <span className="rs-card-play">
                <Play size={26} fill="currentColor" />
              </span>
            </span>
            <PosterTitle id={s.id} title={s.title} lang={s.lang} />
          </button>
          <FavouriteHeart
            story={{
              key: `play:${s.id}`,
              title: s.title,
              lang: s.lang,
              cover: s.cover ?? art,
              section,
              to: SECTION_PATH[kind],
            }}
          />
        </motion.li>
      ))}
      {open && kind === "learn" ? (
        <LearnStoryPlayer story={open} section={section} onClose={close} />
      ) : open && (kind === "kathai-kelu" || kind === "rashomon") ? (
        <ContinuousStoryPlayer
          // A story without its own picture plays over the section's artwork (as on its card).
          story={open.cover ? open : { ...open, cover: art }}
          section={section}
          onClose={close}
          summaryStep={kind === "rashomon"}
        />
      ) : open ? (
        <PlayStoryPlayer
          // A story without its own picture plays over the section's artwork (as on its card).
          story={open.cover ? open : { ...open, cover: art }}
          section={section}
          onClose={close}
        />
      ) : null}
    </>
  );
}
