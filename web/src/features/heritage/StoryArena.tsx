/**
 * Story Arena (கதைக்களம்) — same section as the mobile Home: library stories whose
 * interactive graph format is "play_the_story". Until the library has any, four fixed
 * poster cards (as on mobile) link to Tales, Fun & Learn and Learn with Tamixa.
 * The library list is loaded once by the page (`useLibraryStories`) and passed in.
 */
import { ArrowRight, Gamepad2 } from "lucide-react";
import { Link } from "react-router-dom";
import { resolveCoverUrl, type LibraryStory } from "../../lib/api";
import { ARENA_POSTERS, TALES, isPlayTheStory, shortTheme } from "./arena";
import { CoverImage } from "../../components/CoverImage";
import type { UiLang } from "./strings";

const COPY = {
  en: { title: "Kadhaikalam", sub: "Stories where your child chooses what happens next.", seeAll: "See all", play: "Play" },
  ta: { title: "Kadhaikalam", sub: "அடுத்து என்ன நடக்கும் என்பதைக் குழந்தையே தேர்ந்தெடுக்கும் கதைகள்.", seeAll: "அனைத்தும்", play: "விளையாடு" },
} as const;

export function StoryArena({ lang, stories: all }: { lang: UiLang; stories: LibraryStory[] | null }) {
  const t = COPY[lang];
  const stories = (all ?? []).filter(isPlayTheStory).slice(0, 8);

  return (
    <section className="hh-section hh-arena" aria-labelledby="hh-arena-title">
      <div className="hh-head hh-arena-head">
        <div>
          <h2 id="hh-arena-title">
            <span lang="ta" className="hh-ta">
              கதைக்களம்
            </span>
            {t.title}
          </h2>
          <p>{t.sub}</p>
        </div>
        <Link className="hh-link-btn" to={TALES}>
          {t.seeAll} <ArrowRight size={16} aria-hidden />
        </Link>
      </div>
      <ul className="hh-arena-row">
        {stories.length > 0
          ? stories.map((s) => (
              <li key={s.id}>
                <Link className="hh-arena-card" to={TALES} state={{ playStoryId: s.id, playStorySource: "library" }}>
                  <span className="hh-arena-art">
                    <CoverImage src={resolveCoverUrl(s.coverImageUrl)} fallback={<Gamepad2 size={34} aria-hidden />} />
                    <span className="hh-arena-tag">{shortTheme(s.theme)}</span>
                  </span>
                  <span className="hh-arena-text">
                    <span className="hh-arena-name">{s.title ?? t.title}</span>
                    <span className="hh-arena-play">
                      {t.play} <ArrowRight size={14} aria-hidden />
                    </span>
                  </span>
                </Link>
              </li>
            ))
          : ARENA_POSTERS.map((p) => (
              <li key={p.id}>
                <Link className="hh-arena-card" to={p.to}>
                  <span className="hh-arena-art">
                    <img src={p.image} alt="" loading="lazy" />
                    <span className="hh-arena-tag">{lang === "ta" ? p.tagTa : p.tagEn}</span>
                  </span>
                  <span className="hh-arena-text">
                    <span lang="ta" className="hh-ta hh-arena-ta">
                      {p.ta}
                    </span>
                    <span className="hh-arena-name">{p.en}</span>
                  </span>
                </Link>
              </li>
            ))}
      </ul>
    </section>
  );
}
