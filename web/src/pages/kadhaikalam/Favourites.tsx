/**
 * My favourites (/favourites, the ♥ in the top bar), for signed-in users (signed out: the sign-in page). The account's
 * favourite stories as the same poster cards: the library stories hearted here or in the app, then the site's own
 * stories. A card opens its story in its own section (?open=<key>); the ♥ takes it out.
 */
import { useEffect, useMemo, useState } from "react";
import { Link, Navigate, useLocation } from "react-router-dom";
import { motion, useReducedMotion } from "motion/react";
import { Heart, Play } from "lucide-react";
import { MaruthamNav } from "../MaruthamNav";
import { PosterTitle } from "../rashomon/PosterTitle";
import {
  ETHIR_PUTHIR_PATH,
  KADHAIKALAM_PATH,
  KADHAIYODU_VILAIYADU_PATH,
  KATHAI_KELU_PATH,
  SOLLIYADI_PATH,
} from "../rashomon/paths";
import { useOptionalAuth } from "../../contexts/AuthContext";
import { KidPaths } from "../../kid/paths";
import { FavouriteHeart } from "./FavouriteHeart";
import { useFavourites, type FavouriteStory } from "./favouritesStore";
import {
  isDecision,
  isKathaiKelu,
  isLearn,
  isRashomon,
  loadPlayStories,
  type PlayStory,
} from "./playStories";
import "../maruthamHome.css";
import "../rashomon/rashomon.css";
import "./favourites.css";

/** A library story's section (name and page), as on the Stories pages. */
function sectionOf(s: PlayStory): { section: string; to: string } | null {
  if (isRashomon(s)) return { section: "எதிர் புதிர்", to: ETHIR_PUTHIR_PATH };
  if (isKathaiKelu(s)) return { section: "கதை கேளு", to: KATHAI_KELU_PATH };
  if (isLearn(s))
    return { section: "கதையோடு விளையாடு", to: KADHAIYODU_VILAIYADU_PATH };
  if (isDecision(s)) return { section: "சொல்லியடி", to: SOLLIYADI_PATH };
  return null;
}

const EASE = [0.16, 1, 0.3, 1] as const;

export default function Favourites() {
  const reduced = useReducedMotion();
  const auth = useOptionalAuth();
  const location = useLocation();
  const { libraryIds, site, loaded } = useFavourites();
  const [note, setNote] = useState<string | null>(null);
  const [stories, setStories] = useState<PlayStory[] | null>(null);

  useEffect(() => {
    let alive = true;
    loadPlayStories()
      .then((r) => alive && setStories(r.stories))
      .catch(() => alive && setStories([]));
    return () => {
      alive = false;
    };
  }, []);

  // The account's library favourites that are on the Stories pages, then the site's own stories.
  const list = useMemo<FavouriteStory[]>(() => {
    const fromLibrary = (stories ?? []).flatMap((s) => {
      const where = libraryIds.has(s.id) ? sectionOf(s) : null;
      return where
        ? [
            {
              key: `play:${s.id}`,
              title: s.title,
              lang: s.lang,
              cover: s.cover ?? "",
              ...where,
            },
          ]
        : [];
    });
    return [...fromLibrary, ...site];
  }, [stories, libraryIds, site]);
  // Hearted in the app on stories that are not on these pages (they live in My stories).
  const elsewhere = stories
    ? [...libraryIds].filter((id) => !list.some((f) => f.key === `play:${id}`))
        .length
    : 0;

  useEffect(() => {
    const prev = document.title;
    document.title = "Tamixa — My favourites";
    return () => {
      document.title = prev;
    };
  }, []);

  useEffect(() => {
    if (!note) return;
    const t = window.setTimeout(() => setNote(null), 2600);
    return () => window.clearTimeout(t);
  }, [note]);

  if (auth && !auth.loading && !auth.user)
    return <Navigate to="/login" state={{ from: location.pathname }} replace />;

  const rise = (delay: number) =>
    reduced
      ? {}
      : {
          initial: { opacity: 0, y: 20 },
          animate: { opacity: 1, y: 0 },
          transition: { duration: 0.8, delay, ease: EASE },
        };

  return (
    <div className="dh rs">
      <MaruthamNav
        onSoon={(what) => () => setNote(`${what} is coming soon.`)}
      />
      <main id="main" className="dh-main rs-main">
        <section className="rs-hero" aria-labelledby="fav-title">
          <motion.p className="rs-badge" {...rise(0)}>
            <Heart size={18} aria-hidden /> Your account
          </motion.p>
          <motion.h1 id="fav-title" className="rs-title" {...rise(0.05)}>
            My favourites
          </motion.h1>
          <motion.span className="dh-flourish" aria-hidden {...rise(0.12)} />
          <motion.p className="rs-lead" {...rise(0.2)}>
            The stories you have hearted, ready to play again. Tap the ♥ on any
            story to add it here.
          </motion.p>
        </section>

        {!loaded || stories === null ? (
          <p className="fav-empty" role="status">
            Loading your favourites…
          </p>
        ) : list.length === 0 ? (
          <p className="fav-empty">
            No favourites yet. Open <Link to={KADHAIKALAM_PATH}>Stories</Link>{" "}
            and tap the ♥ on a story you love.
          </p>
        ) : (
          <ul className="rs-list" aria-label="Favourite stories">
            {list.map((f, i) => (
              <motion.li
                key={f.key}
                {...(reduced
                  ? {}
                  : {
                      initial: { opacity: 0, y: 30 },
                      animate: { opacity: 1, y: 0 },
                      transition: {
                        duration: 0.7,
                        delay: 0.2 + i * 0.06,
                        ease: EASE,
                      },
                    })}
              >
                <Link
                  to={`${f.to}?open=${encodeURIComponent(f.key)}`}
                  className="rs-card rs-card--poster"
                >
                  <span
                    className="rs-card-art"
                    style={{ backgroundImage: `url(${f.cover})` }}
                    aria-hidden
                  >
                    <span className="rs-card-play">
                      <Play size={26} fill="currentColor" />
                    </span>
                  </span>
                  <PosterTitle id={f.key} title={f.title} lang={f.lang} />
                </Link>
                <span className="fav-section" lang="ta">
                  {f.section}
                </span>
                <FavouriteHeart story={f} />
              </motion.li>
            ))}
          </ul>
        )}
        {loaded && elsewhere > 0 ? (
          <p className="fav-empty">
            {elsewhere} more favourite{" "}
            {elsewhere === 1 ? "story is" : "stories are"} in{" "}
            <Link to={`${KidPaths.parent.stories}?tab=favorites`}>
              My stories
            </Link>
            .
          </p>
        ) : null}
      </main>
      {note ? (
        <p className="dh-note" role="status">
          {note}
        </p>
      ) : null}
    </div>
  );
}
