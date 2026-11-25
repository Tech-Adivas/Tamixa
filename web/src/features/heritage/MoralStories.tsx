/**
 * Moral Stories (நீதிக் கதைகள்) — the mobile Home lantern row: the published plain (non-interactive)
 * library stories, newest first, hang from a golden rope as festival lanterns and sway. The chosen
 * lantern sits in the middle, larger and glowing; its title bounces in letter by letter with a
 * Listen button. Moves on by itself every few seconds unless the pointer or focus is on the row.
 * Before any story is published, unlit lanterns and a short note show instead. Still under reduced motion.
 */
import { useEffect, useMemo, useRef, useState, type CSSProperties } from "react";
import { motion, useReducedMotion } from "framer-motion";
import { ChevronLeft, ChevronRight, Headphones } from "lucide-react";
import { Link } from "react-router-dom";
import { resolveCoverUrl, type LibraryStory } from "../../lib/api";
import { KidPaths } from "../../kid/paths";
import { moralStories, titleWords } from "./libraryStories";
import { CoverImage } from "../../components/CoverImage";
import type { UiLang } from "./strings";

const AUTO_ADVANCE_MS = 4500;
const MAX_LANTERNS = 12;
const PLACEHOLDERS = 5;

const COPY = {
  en: {
    title: "Neethi Kadhaikal",
    sub: "Classic tales with a lesson, narrated for bedtime.",
    listen: "Listen",
    prev: "Previous story",
    next: "Next story",
    empty: "The lanterns light up as soon as moral stories are published in the library.",
    open: "Open the library",
    untitled: "A moral story",
    choose: (title: string) => `Choose ${title}`,
  },
  ta: {
    title: "Neethi Kadhaikal",
    sub: "படுக்கை நேரத்துக்கு, பாடம் சொல்லும் பழைய கதைகள்.",
    listen: "கேள்",
    prev: "முந்தைய கதை",
    next: "அடுத்த கதை",
    empty: "நூலகத்தில் நீதிக் கதைகள் வெளியானதும் விளக்குகள் ஒளிரும்.",
    open: "நூலகத்தைத் திற",
    untitled: "ஒரு நீதிக் கதை",
    choose: (title: string) => `${title} தேர்ந்தெடு`,
  },
} as const;

export function MoralStories({ lang, stories: all }: { lang: UiLang; stories: LibraryStory[] | null }) {
  const t = COPY[lang];
  const reduced = useReducedMotion();
  const stories = useMemo(() => moralStories(all ?? []).slice(0, MAX_LANTERNS), [all]);
  const n = stories.length;
  const [active, setActive] = useState(0);
  const [held, setHeld] = useState(false);

  useEffect(() => {
    if (active >= n && n > 0) setActive(0);
  }, [active, n]);

  useEffect(() => {
    if (reduced || held || n < 2) return;
    const id = window.setInterval(() => {
      if (document.visibilityState === "visible") setActive((i) => (i + 1) % n);
    }, AUTO_ADVANCE_MS);
    return () => window.clearInterval(id);
  }, [reduced, held, n]);

  const step = (d: number) => setActive((i) => (i + d + n) % n);
  const current = n > 0 ? stories[Math.min(active, n - 1)] : null;
  const title = current?.title?.trim() || t.untitled;
  const playState = current ? { playStoryId: current.id, playStorySource: "library" } : undefined;
  const count = n > 0 ? n : PLACEHOLDERS;
  const centre = n > 0 ? Math.min(active, n - 1) : Math.floor(PLACEHOLDERS / 2);

  // Endless string, as on mobile: lanterns sit on both sides of the chosen one, wrapping round.
  const half = Math.floor(count / 2);
  const offsetOf = (i: number, c: number) => ((i - c + count + half) % count) - half;
  const prevCentre = useRef(centre);
  useEffect(() => {
    prevCentre.current = centre;
  }, [centre]);

  return (
    <section className="hh-section hh-moral" aria-labelledby="hh-moral-title">
      <div className="hh-head">
        <h2 id="hh-moral-title">
          <span lang="ta" className="hh-ta">
            நீதிக் கதைகள்
          </span>
          {t.title}
        </h2>
        <p>{t.sub}</p>
      </div>

      <div
        className={`hh-lanterns${n === 0 ? " is-empty" : ""}${reduced ? " is-still" : ""}`}
        onPointerEnter={() => setHeld(true)}
        onPointerLeave={() => setHeld(false)}
        onFocus={() => setHeld(true)}
        onBlur={() => setHeld(false)}
      >
        <svg className="hh-rope" viewBox="0 0 100 10" preserveAspectRatio="none" aria-hidden>
          <path d="M0 1 Q50 9 100 1" />
        </svg>
        <ul className="hh-lantern-track">
          {Array.from({ length: count }, (_, i) => {
            const s = n > 0 ? stories[i] : null;
            const cover = s ? resolveCoverUrl(s.coverImageUrl) : null;
            const isActive = i === centre;
            const offset = offsetOf(i, centre);
            // A lantern that wraps round to the other end jumps there instead of sliding across.
            const jumps = Math.abs(offset - offsetOf(i, prevCentre.current)) > 1;
            return (
              <li
                key={s ? s.id : `empty-${i}`}
                className={`hh-lantern${isActive ? " is-active" : ""}${jumps ? " is-jumping" : ""}`}
                style={{ "--sway-delay": `${(i % 4) * -0.7}s`, "--lantern-offset": offset } as CSSProperties}
              >
                <span className="hh-lantern-string" aria-hidden />
                {s ? (
                  isActive ? (
                    <Link className="hh-lantern-body" to={KidPaths.parent.stories + "?tab=library"} state={playState} aria-label={`${t.listen}: ${title}`}>
                      <CoverImage src={cover} fallback={<span className="hh-lantern-glyph" lang="ta">கதை</span>} />
                    </Link>
                  ) : (
                    <button type="button" className="hh-lantern-body" onClick={() => setActive(i)} aria-label={t.choose(s.title?.trim() || t.untitled)}>
                      <CoverImage src={cover} fallback={<span className="hh-lantern-glyph" lang="ta">கதை</span>} />
                    </button>
                  )
                ) : (
                  <span className="hh-lantern-body" aria-hidden>
                    <span className="hh-lantern-glyph" lang="ta">
                      {["அ", "க", "நீ", "தி", "ம"][i % 5]}
                    </span>
                  </span>
                )}
                <span className="hh-lantern-tassel" aria-hidden />
              </li>
            );
          })}
        </ul>

        {n > 1 && (
          <>
            <button type="button" className="hh-lantern-nav hh-lantern-nav--prev" onClick={() => step(-1)} aria-label={t.prev}>
              <ChevronLeft size={20} aria-hidden />
            </button>
            <button type="button" className="hh-lantern-nav hh-lantern-nav--next" onClick={() => step(1)} aria-label={t.next}>
              <ChevronRight size={20} aria-hidden />
            </button>
          </>
        )}
      </div>

      {current ? (
        <div className="hh-lantern-caption" aria-live="polite">
          <p className="hh-lantern-title" key={current.id} lang={current.language === "en" ? "en" : "ta"}>
            <span className="hh-visually-hidden">{title}</span>
            {titleWords(title).map((letters, w) => (
              <span className="hh-lantern-word" key={w} aria-hidden>
                {letters.map((ch, j) => (
                  <motion.span
                    key={j}
                    className="hh-lantern-letter"
                    initial={reduced ? false : { y: 18, opacity: 0 }}
                    animate={{ y: 0, opacity: 1 }}
                    transition={{ type: "spring", stiffness: 420, damping: 16, delay: reduced ? 0 : (w * 4 + j) * 0.035 }}
                  >
                    {ch}
                  </motion.span>
                ))}
              </span>
            ))}
          </p>
          <Link className="hh-btn hh-btn--gold hh-lantern-listen" to={KidPaths.parent.stories + "?tab=library"} state={playState}>
            <Headphones size={18} aria-hidden /> {t.listen}
          </Link>
        </div>
      ) : (
        <div className="hh-lantern-caption">
          <p className="hh-muted">{all === null ? " " : t.empty}</p>
          {all !== null && (
            <Link className="hh-link-btn" to={KidPaths.parent.stories + "?tab=library"}>
              {t.open}
            </Link>
          )}
        </div>
      )}
    </section>
  );
}
