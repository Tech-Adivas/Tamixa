/**
 * எதிர்நீச்சல் (Ethirneechal, /kadhaikalam/ethirneechal): true stories of inspiring people who swam against the
 * current — each met a hard wall in life and did not give up. The stories are cards like a film's poster (picture
 * and title). A story read aloud (`audio`) opens like an Ethir Puthir story: the Tamixa opening, then the picture
 * with the recording and subtitles (StoryPopup). Otherwise a pop-up shows the picture beside the story, then what we
 * learn and a question to think about. Stories: ethirneechalStories.ts. Same look as Ethir Puthir (rashomon.css).
 */
import { useCallback, useEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { Link, useLocation } from "react-router-dom";
import { FavouriteHeart } from "./FavouriteHeart";
import { storyToOpen } from "./favouritesStore";
import { motion, useReducedMotion } from "motion/react";
import {
  ArrowLeft,
  BookOpen,
  Lightbulb,
  MessageCircleQuestion,
  Waves,
  X,
} from "lucide-react";
import { MaruthamNav } from "../MaruthamNav";
import { ETHIRNEECHAL_PATH, KADHAIKALAM_PATH } from "../rashomon/paths";
import { PosterTitle } from "../rashomon/PosterTitle";
import { StoryPopup } from "../rashomon/StoryPopup";
import type { RashomonStory } from "../rashomon/storyData";
import { paragraphs } from "../rashomon/storyText";
import {
  ETHIRNEECHAL_STORIES,
  ethirneechalPicture,
  type EthirneechalStory,
} from "./ethirneechalStories";
import "../maruthamHome.css";
import "../rashomon/rashomon.css";
import "./ethirneechal.css";

const EASE = [0.16, 1, 0.3, 1] as const;

export default function Ethirneechal() {
  const reduced = useReducedMotion();
  const [note, setNote] = useState<string | null>(null);
  const [open, setOpen] = useState<EthirneechalStory | null>(null);
  // Arriving from "My favourites" (?open=en:<id>): open that story.
  const wantedStory = storyToOpen(useLocation().search);
  useEffect(() => {
    const s = ETHIRNEECHAL_STORIES.find((x) => `en:${x.id}` === wantedStory);
    if (s) setOpen(s);
  }, [wantedStory]);
  const lastCard = useRef<HTMLButtonElement | null>(null);
  const close = useCallback(() => {
    setOpen(null);
    lastCard.current?.focus();
  }, []);

  useEffect(() => {
    if (!note) return;
    const t = window.setTimeout(() => setNote(null), 2600);
    return () => window.clearTimeout(t);
  }, [note]);

  useEffect(() => {
    const prev = document.title;
    document.title = "Tamixa — Ethirneechal";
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
        <section className="rs-hero" aria-labelledby="en-title">
          <Link to={KADHAIKALAM_PATH} className="rs-back">
            <ArrowLeft size={18} aria-hidden /> <span>Stories</span>
          </Link>
          <motion.p className="rs-badge" {...rise(0)}>
            <Waves size={18} aria-hidden /> Lives that swam against the tide
          </motion.p>
          <motion.h1
            id="en-title"
            className="rs-title"
            lang="ta"
            {...rise(0.05)}
          >
            எதிர்நீச்சல்
          </motion.h1>
          <motion.span className="dh-flourish" aria-hidden {...rise(0.12)} />
          <motion.p className="rs-lead" {...rise(0.2)}>
            Ethirneechal: true stories of people from around the world who met a
            wall in life and did not give up. They swam against the current, and
            changed the world on the way.
          </motion.p>
        </section>

        {ETHIRNEECHAL_STORIES.length === 0 ? (
          <section className="rs-empty" aria-label="Stories">
            <BookOpen size={34} aria-hidden />
            <h2 className="rs-empty-title">
              The first stories are on their way
            </h2>
            <p>Come back soon.</p>
          </section>
        ) : (
          <ul className="rs-list" aria-label="Stories">
            {ETHIRNEECHAL_STORIES.map((s, i) => (
              <motion.li
                key={s.id}
                {...(reduced
                  ? {}
                  : {
                      initial: { opacity: 0, y: 30 },
                      animate: { opacity: 1, y: 0 },
                      transition: {
                        duration: 0.7,
                        delay: 0.25 + i * 0.08,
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
                    className="rs-card-art"
                    style={{
                      backgroundImage: `url(${ethirneechalPicture(s.id)})`,
                    }}
                    aria-hidden
                  />
                  <PosterTitle id={s.id} title={s.title} lang="ta" />
                  <span className="en-card-name" lang="ta">
                    {s.name}
                  </span>
                </button>
                <FavouriteHeart
                  story={{
                    key: `en:${s.id}`,
                    title: s.title,
                    lang: "ta",
                    cover: ethirneechalPicture(s.id),
                    section: "எதிர்நீச்சல்",
                    to: ETHIRNEECHAL_PATH,
                  }}
                />
              </motion.li>
            ))}
          </ul>
        )}
      </main>
      {open?.audio ? (
        <StoryPopup
          story={asToldStory(open)}
          image={ethirneechalPicture(open.id)}
          onClose={close}
        />
      ) : open ? (
        <StoryReader story={open} onClose={close} />
      ) : null}
      {note ? (
        <p className="dh-note" role="status">
          {note}
        </p>
      ) : null}
    </div>
  );
}

/** A story read aloud, in the form Ethir Puthir's pop-up plays: one narrator, no characters. */
function asToldStory(s: EthirneechalStory): RashomonStory {
  return {
    id: s.id,
    lang: "ta",
    title: s.title,
    summary: s.summary ?? s.about,
    image: ethirneechalPicture(s.id),
    audio: s.audio,
    opening: s.text,
    timeline: s.timeline,
    characters: [],
    question: s.question,
  };
}

/** A scene's title in a story written in scenes: a short line on its own that does not end a sentence. */
function isSceneTitle(p: string) {
  return p.length <= 40 && !/[.!?…"”']$/.test(p.trim());
}

/** The pop-up: the picture beside the story (above it on a phone), then the lesson and a question. */
function StoryReader({
  story,
  onClose,
}: {
  story: EthirneechalStory;
  onClose: () => void;
}) {
  const reduced = useReducedMotion();
  const closeRef = useRef<HTMLButtonElement>(null);

  // Escape closes; the page behind stays still; focus starts on the close button.
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") onClose();
    };
    window.addEventListener("keydown", onKey);
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    closeRef.current?.focus();
    return () => {
      window.removeEventListener("keydown", onKey);
      document.body.style.overflow = prevOverflow;
    };
  }, [onClose]);

  return createPortal(
    <div className="dh rs-popup-backdrop" onClick={onClose}>
      <motion.div
        className="rs-popup en-reader"
        role="dialog"
        aria-modal="true"
        aria-labelledby="en-reader-title"
        onClick={(e) => e.stopPropagation()}
        {...(reduced
          ? {}
          : {
              initial: { opacity: 0, y: 30, scale: 0.96 },
              animate: { opacity: 1, y: 0, scale: 1 },
              transition: { duration: 0.35, ease: EASE },
            })}
      >
        <button
          ref={closeRef}
          type="button"
          className="rs-popup-close"
          onClick={onClose}
          aria-label="Close"
        >
          <X size={22} aria-hidden />
        </button>
        <div
          className="en-reader-art"
          style={{ backgroundImage: `url(${ethirneechalPicture(story.id)})` }}
          aria-hidden
        />
        <article className="en-reader-body" lang="ta">
          <p className="rs-popup-kicker">
            <Waves size={16} aria-hidden /> எதிர்நீச்சல்
          </p>
          <h2 id="en-reader-title" className="rs-popup-title">
            {story.title}
          </h2>
          <p className="en-reader-who">
            <strong>{story.name}</strong> · {story.years}
            <br />
            {story.about}
          </p>
          {paragraphs(story.text).map((p, i) =>
            isSceneTitle(p) ? (
              <h3 key={i} className="en-reader-scene">
                {p}
              </h3>
            ) : (
              <p key={i} className="en-reader-para">
                {p}
              </p>
            ),
          )}
          <aside className="en-reader-box">
            <h3>
              <Lightbulb size={18} aria-hidden /> நாம் கற்றுக்கொள்வது
            </h3>
            <p>{story.lesson}</p>
          </aside>
          <aside className="en-reader-box en-reader-box--ask">
            <h3>
              <MessageCircleQuestion size={18} aria-hidden /> யோசித்துப் பார்
            </h3>
            <p>{story.question}</p>
          </aside>
        </article>
      </motion.div>
    </div>,
    document.body,
  );
}
