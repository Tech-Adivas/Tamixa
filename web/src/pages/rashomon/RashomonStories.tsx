/**
 * Ethir Puthir (எதிர் புதிர்), the one-event-many-eyes stories inside Kadhaikalam: /kadhaikalam/ethir-puthir
 * shows the stories as cards; a card opens a pop-up that introduces the characters, then plays the whole
 * story once (StoryPopup). /kadhaikalam/ethir-puthir/:storyId shows the same as a page: the characters, the
 * story told once, and a question about what really happened. The stories come from storyData.ts, followed by
 * the library's Rashomon-style "Play the Story" stories (kadhaikalam/playStories.ts: live, or the backup), which
 * open in the Play the Story player; until there are any, the list says they are on their way. A section of its own, separate from the Marutham game; it only
 * borrows the home page's look (maruthamHome.css) and top bar.
 */
import { useCallback, useEffect, useRef, useState } from "react";
import { Link, useLocation, useParams } from "react-router-dom";
import { motion, useReducedMotion } from "motion/react";
import {
  ArrowLeft,
  BookOpen,
  Eye,
  MessageCircleQuestion,
  Play,
} from "lucide-react";
import { MaruthamNav } from "../MaruthamNav";
import { CastList, StoryPopup, StoryTelling } from "./StoryPopup";
import { PosterTitle } from "./PosterTitle";
import { KADHAIKALAM_PATH, ETHIR_PUTHIR_PATH } from "./paths";
import { RASHOMON_STORIES, type RashomonStory } from "./storyData";
import { PlayStoryCards } from "../kadhaikalam/PlayStoryCards";
import { FavouriteHeart } from "../kadhaikalam/FavouriteHeart";
import { storyToOpen } from "../kadhaikalam/favouritesStore";
import { isRashomon, usePlayStories } from "../kadhaikalam/playStories";
import "../kadhaikalam/playStory.css";
import "../maruthamHome.css";
import "./rashomon.css";

const FALLBACK_IMAGE = "/app/img/ancient_category_pov.webp";
const DEFAULT_QUESTION =
  "Everyone saw the same thing. Who do you believe, and why?";
const EASE = [0.16, 1, 0.3, 1] as const;

function useTitle(title: string) {
  useEffect(() => {
    const prev = document.title;
    document.title = title;
    return () => {
      document.title = prev;
    };
  }, [title]);
}

function useNote() {
  const [note, setNote] = useState<string | null>(null);
  useEffect(() => {
    if (!note) return;
    const t = window.setTimeout(() => setNote(null), 2600);
    return () => window.clearTimeout(t);
  }, [note]);
  return {
    note,
    soon: (what: string) => () => setNote(`${what} is coming soon.`),
  };
}

export default function RashomonStories() {
  const { storyId } = useParams();
  const { note, soon } = useNote();
  const story = storyId
    ? RASHOMON_STORIES.find((s) => s.id === storyId)
    : undefined;

  return (
    <div className="dh rs">
      <MaruthamNav onSoon={soon} />
      <main id="main" className="dh-main rs-main">
        {storyId ? (
          story ? (
            <StoryView story={story} />
          ) : (
            <MissingStory />
          )
        ) : (
          <StoryList />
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

/** Titles of the site's own stories (to leave out the same story coming from the library). */
const SITE_TITLES = new Set(RASHOMON_STORIES.map((s) => s.title));

function StoryList() {
  useTitle("Tamixa — Ethir Puthir");
  const reduced = useReducedMotion();
  const [listening, setListening] = useState<RashomonStory | null>(null);
  // Arriving from "My favourites" (?open=ep:<id>): open that story.
  const wantedStory = storyToOpen(useLocation().search);
  useEffect(() => {
    const s = RASHOMON_STORIES.find((x) => `ep:${x.id}` === wantedStory);
    if (s) setListening(s);
  }, [wantedStory]);
  // The library's Rashomon-style "Play the Story" stories (live, or the backup), after the site's own. A library
  // story the site also has as its own (same title) is shown once, as the site's own.
  const play = usePlayStories();
  const libraryStories =
    play.status === "ready"
      ? play.stories.filter((s) => isRashomon(s) && !SITE_TITLES.has(s.title))
      : [];
  const lastCard = useRef<HTMLButtonElement | null>(null);
  const closePopup = useCallback(() => {
    setListening(null);
    lastCard.current?.focus();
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
    <>
      <section className="rs-hero" aria-labelledby="rs-title">
        <Link to={KADHAIKALAM_PATH} className="rs-back">
          <ArrowLeft size={18} aria-hidden /> <span>Stories</span>
        </Link>
        <motion.p className="rs-badge" {...rise(0)}>
          <Eye size={18} aria-hidden /> One event, many eyes
        </motion.p>
        <motion.h1 id="rs-title" className="rs-title" lang="ta" {...rise(0.05)}>
          எதிர் புதிர்
        </motion.h1>
        <motion.span className="dh-flourish" aria-hidden {...rise(0.12)} />
        <motion.p className="rs-lead" {...rise(0.2)}>
          Ethir Puthir: the same moment, told by the different people who lived
          it. Each one remembers it their own way. Listen to every side, then
          decide for yourself what really happened.
        </motion.p>
      </section>

      {RASHOMON_STORIES.length === 0 && libraryStories.length === 0 ? (
        <section className="rs-empty" aria-label="Stories">
          <BookOpen size={34} aria-hidden />
          <h2 className="rs-empty-title">The first stories are on their way</h2>
          <p>
            The storytellers are getting ready to tell their sides. Come back
            soon.
          </p>
        </section>
      ) : (
        <ul className="rs-list" aria-label="Stories">
          {RASHOMON_STORIES.map((s, i) => (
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
                  setListening(s);
                }}
              >
                <span
                  className="rs-card-art"
                  style={{
                    backgroundImage: `url(${s.poster ?? s.image ?? FALLBACK_IMAGE})`,
                  }}
                  aria-hidden
                >
                  <span className="rs-card-play">
                    <Play size={26} fill="currentColor" />
                  </span>
                </span>
                {/* Like a film's cover: only the title, at the bottom of the picture (or already painted on the cover). */}
                <PosterTitle
                  id={s.id}
                  title={s.title}
                  lang={s.lang}
                  painted={Boolean(s.poster) && !s.posterTitle}
                />
              </button>
              <FavouriteHeart
                story={{
                  key: `ep:${s.id}`,
                  title: s.title,
                  lang: s.lang ?? "ta",
                  cover: s.poster ?? s.image ?? FALLBACK_IMAGE,
                  section: "எதிர் புதிர்",
                  to: ETHIR_PUTHIR_PATH,
                }}
              />
            </motion.li>
          ))}
          <PlayStoryCards
            stories={libraryStories}
            section="எதிர் புதிர்"
            art="/kadhaikalam/ethir-puthir.webp"
            kind="rashomon"
            delay={0.25 + RASHOMON_STORIES.length * 0.08}
          />
        </ul>
      )}

      {listening ? (
        <StoryPopup
          story={listening}
          image={listening.image ?? FALLBACK_IMAGE}
          onClose={closePopup}
        />
      ) : null}
    </>
  );
}

function StoryView({ story }: { story: RashomonStory }) {
  useTitle(`Tamixa — ${story.title}`);
  const image = story.image ?? FALLBACK_IMAGE;

  return (
    <article className="rs-story" aria-labelledby="rs-story-title">
      <Link to={ETHIR_PUTHIR_PATH} className="rs-back">
        <ArrowLeft size={18} aria-hidden /> All stories
      </Link>
      <div className="rs-story-head">
        <img className="rs-story-art" src={image} alt="" />
        <div>
          <h1
            id="rs-story-title"
            className="rs-title rs-title--story"
            lang={story.lang}
          >
            {story.title}
          </h1>
          <span className="dh-flourish" aria-hidden />
          <p className="rs-lead" lang={story.lang}>
            {story.summary}
          </p>
        </div>
      </div>

      <h2 className="rs-section-title">The characters in this story</h2>
      <CastList story={story} />

      <h2 className="rs-section-title">Listen to the story</h2>
      <div className="rs-telling-page">
        <StoryTelling story={story} image={image} showText />
      </div>

      <aside className="rs-question">
        <MessageCircleQuestion size={26} aria-hidden />
        <p lang={story.question ? story.lang : undefined}>
          {story.question ?? DEFAULT_QUESTION}
        </p>
      </aside>
    </article>
  );
}

function MissingStory() {
  useTitle("Tamixa — Story not found");
  return (
    <section className="rs-empty">
      <h1 className="rs-empty-title">We couldn't find that story</h1>
      <p>It may have moved, or the link may be wrong.</p>
      <Link to={ETHIR_PUTHIR_PATH} className="rs-back">
        <ArrowLeft size={18} aria-hidden /> All stories
      </Link>
    </section>
  );
}
