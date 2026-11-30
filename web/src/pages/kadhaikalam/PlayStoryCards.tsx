/**
 * Kadhaikalam stories as cards (the same cards as Ethir Puthir's), for use inside a `ul.rs-list`. A card opens
 * the story in PlayStoryPlayer (Learn with Tamixa stories: LearnStoryPlayer); closing it puts focus back on the card. A story without its own picture shows the
 * section's Kadhaikalam artwork. In எதிர் புதிர், கதையோடு விளையாடு and கதை கேளு (kinds "rashomon", "learn", "kathai-kelu") the cards are posters: just the title over the picture.
 */
import { useCallback, useRef, useState } from "react";
import { motion, useReducedMotion } from "motion/react";
import { GitBranch, Hand, Play, Users } from "lucide-react";
import { LearnStoryPlayer } from "./LearnStoryPlayer";
import { PlayStoryPlayer } from "./PlayStoryPlayer";
import { PosterTitle } from "../rashomon/PosterTitle";
import { type PlayStory } from "./playStories";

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
  // எதிர் புதிர் and கதையோடு விளையாடு cards look like a film's cover: the picture with only the title written over it.
  const poster =
    kind === "rashomon" || kind === "learn" || kind === "kathai-kelu";
  const [open, setOpen] = useState<PlayStory | null>(null);
  const lastCard = useRef<HTMLButtonElement | null>(null);
  const close = useCallback(() => {
    setOpen(null);
    lastCard.current?.focus();
  }, []);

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
            className={`rs-card${poster ? " rs-card--poster" : ""}`}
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
            {poster ? (
              <PosterTitle id={s.id} title={s.title} lang={s.lang} />
            ) : (
              <span className="rs-card-text">
                <span className="rs-card-title" lang={s.lang}>
                  {s.title}
                </span>
                {!poster && (
                  <span className="rs-card-summary" lang={s.lang}>
                    {s.summary}
                  </span>
                )}
                {!poster && (
                  <span className="rs-card-voices">
                    {kind === "decision" ? (
                      <>
                        <GitBranch size={16} aria-hidden /> You decide what
                        happens
                      </>
                    ) : kind === "learn" ? (
                      <>
                        <Hand size={16} aria-hidden /> Learn by doing
                      </>
                    ) : (
                      <>
                        <Users size={16} aria-hidden /> Many sides, one story
                      </>
                    )}
                  </span>
                )}
              </span>
            )}
          </button>
        </motion.li>
      ))}
      {open && kind === "learn" ? (
        <LearnStoryPlayer story={open} section={section} onClose={close} />
      ) : open ? (
        <PlayStoryPlayer story={open} section={section} onClose={close} />
      ) : null}
    </>
  );
}
