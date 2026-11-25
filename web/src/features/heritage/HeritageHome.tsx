/**
 * Signed-in Home: a Tamil heritage library for learners of every age.
 * Hero, collections, search and filters, a reader with narration, bookmarks and progress.
 * Content comes from `content.ts`; bookmarks and progress are saved on the device per user (`progress.ts`).
 */
import { useEffect, useMemo, useRef, useState } from "react";
import { motion, useReducedMotion } from "framer-motion";
import {
  ArrowRight,
  Bookmark,
  BookmarkCheck,
  BookOpen,
  Check,
  CheckCircle2,
  Flower2,
  Globe,
  GraduationCap,
  Headphones,
  Info,
  Landmark,
  Music,
  Palette,
  Play,
  ScrollText,
  Search,
  Sparkles,
  Square,
  X,
  type LucideIcon,
} from "lucide-react";
import { Link } from "react-router-dom";
import { useAuth } from "../../contexts/AuthContext";
import { useSpeech, type SpeechSegment } from "../../pages/home/useSpeech";
import { displayNameOrFallback } from "../home/homeLogic";
import {
  HERITAGE_COLLECTIONS,
  HERITAGE_ITEMS,
  collectionById,
  readingMinutes,
  type CollectionId,
  type HeritageItem,
} from "./content";
import { useHeritageProgress } from "./progress";
import { HeritageBackdrop } from "./HeritageBackdrop";
import { UpcomingCards } from "./UpcomingCards";
import { StoryArena } from "./StoryArena";
import { MoralStories } from "./MoralStories";
import { GeneralKnowledgeCard } from "./GeneralKnowledgeCard";
import { useLibraryStories } from "./libraryStories";
import { T, type UiLang } from "./strings";
import "./heritage.css";

const ICONS: Record<CollectionId, LucideIcon> = {
  stories: BookOpen,
  songs: Music,
  history: ScrollText,
  traditions: Landmark,
  festivals: Sparkles,
  arts: Palette,
  practices: Flower2,
  study: GraduationCap,
};

type FormatFilter = "all" | "listen" | "study" | "read";
type LevelFilter = "all" | "intro" | "deeper";
type SortKey = "curated" | "shortest" | "az";

const EASE = [0.16, 1, 0.3, 1] as const;
/** Cards shown at first, and added with each "Show more". */
const PAGE = 15;

function matches(item: HeritageItem, q: string): boolean {
  if (!q) return true;
  const hay = [item.title, item.tamil, item.kicker, item.summary, ...item.points, item.verse?.ta ?? "", item.verse?.en ?? ""]
    .join(" ")
    .toLowerCase();
  return q
    .toLowerCase()
    .split(/\s+/)
    .filter(Boolean)
    .every((w) => hay.includes(w));
}

function segmentsFor(item: HeritageItem): SpeechSegment[] {
  const out: SpeechSegment[] = [
    { text: item.tamil, lang: "ta" },
    { text: `${item.title}. ${item.summary}`, lang: "en" },
  ];
  if (item.verse) {
    out.push({ text: item.verse.ta.replace(/\n/g, " "), lang: "ta" }, { text: item.verse.en, lang: "en" });
  }
  return out;
}

export default function HeritageHome() {
  const { user } = useAuth();
  const userKey = String((user as { id?: string | number } | null)?.id ?? user?.email ?? "guest");
  const { state, toggleBookmark, setCompleted, opened, setLang } = useHeritageProgress(userKey);
  const lang: UiLang = state.lang;
  const t = T(lang);
  const libraryStories = useLibraryStories();
  const reduced = useReducedMotion();
  const name = displayNameOrFallback(user, lang === "ta" ? "நண்பரே" : "friend");

  const [query, setQuery] = useState("");
  const [collection, setCollection] = useState<CollectionId | "all">("all");
  const [format, setFormat] = useState<FormatFilter>("all");
  const [level, setLevel] = useState<LevelFilter>("all");
  const [sort, setSort] = useState<SortKey>("curated");
  const [bookmarkedOnly, setBookmarkedOnly] = useState(false);
  const [openId, setOpenId] = useState<string | null>(null);
  const [shown, setShown] = useState(PAGE);
  const [speaking, setSpeaking] = useState<string | null>(null);
  const discoverRef = useRef<HTMLElement>(null);
  const searchRef = useRef<HTMLInputElement>(null);

  const speech = useSpeech(() => setSpeaking(null));
  const say = (key: string, segments: SpeechSegment[]) => {
    if (speaking === key) {
      speech.stop();
      setSpeaking(null);
      return;
    }
    setSpeaking(key);
    if (!speech.play(segments, 0, { rate: 0.9, onEnd: () => setSpeaking(null) })) setSpeaking(null);
  };

  const counts = useMemo(() => {
    const m = new Map<CollectionId, number>();
    HERITAGE_ITEMS.forEach((i) => m.set(i.collection, (m.get(i.collection) ?? 0) + 1));
    return m;
  }, []);

  const results = useMemo(() => {
    const list = HERITAGE_ITEMS.filter(
      (i) =>
        (collection === "all" || i.collection === collection) &&
        (format === "all" || i.format === format) &&
        (level === "all" || i.level === level) &&
        (!bookmarkedOnly || state.bookmarks.includes(i.id)) &&
        matches(i, query.trim()),
    );
    const sorted = [...list];
    if (sort === "curated") sorted.sort((a, b) => a.order - b.order);
    if (sort === "shortest") sorted.sort((a, b) => readingMinutes(a) - readingMinutes(b) || a.order - b.order);
    if (sort === "az") sorted.sort((a, b) => a.title.localeCompare(b.title));
    return sorted;
  }, [collection, format, level, bookmarkedOnly, state.bookmarks, query, sort]);

  // A new search or filter starts again from the first page of results.
  useEffect(() => setShown(PAGE), [collection, format, level, bookmarkedOnly, query, sort]);

  const filtersActive = query !== "" || collection !== "all" || format !== "all" || level !== "all" || bookmarkedOnly;
  const clearFilters = () => {
    setQuery("");
    setCollection("all");
    setFormat("all");
    setLevel("all");
    setBookmarkedOnly(false);
  };

  const goDiscover = (focusSearch = false) => {
    discoverRef.current?.scrollIntoView({ behavior: reduced ? "auto" : "smooth", block: "start" });
    if (focusSearch) window.setTimeout(() => searchRef.current?.focus({ preventScroll: true }), reduced ? 0 : 450);
  };
  const pickCollection = (id: CollectionId) => {
    setCollection(id);
    setBookmarkedOnly(false);
    goDiscover();
  };

  const total = HERITAGE_ITEMS.length;
  const done = state.completed.filter((id) => HERITAGE_ITEMS.some((i) => i.id === id)).length;
  const last = HERITAGE_ITEMS.find((i) => i.id === state.lastOpened) ?? null;
  const openItem = HERITAGE_ITEMS.find((i) => i.id === openId) ?? null;

  const openReader = (id: string) => {
    setOpenId(id);
    opened(id);
  };

  const fade = (delay = 0) =>
    reduced ? {} : { initial: { opacity: 0, y: 18 }, whileInView: { opacity: 1, y: 0 }, viewport: { once: true, margin: "0px 0px -8% 0px" }, transition: { duration: 0.55, delay, ease: EASE } };

  return (
    <div className="hh" lang={lang === "ta" ? "ta" : "en"}>
      <header className="hh-top">
        <div className="hh-top-greet">
          <span>
            <span lang="ta">வணக்கம்</span>, {name}
          </span>
          <span className="hh-top-sub">{t.libraryLabel}</span>
        </div>
        <div className="hh-top-actions">
          <Link to="/" className="hh-site-link">
            <Globe size={16} aria-hidden /> {t.website}
          </Link>
          <button type="button" className="hh-icon-btn" onClick={() => goDiscover(true)} aria-label={t.searchLabel}>
            <Search size={18} aria-hidden />
          </button>
          <div className="hh-lang" role="group" aria-label={t.languageLabel}>
            <button type="button" aria-pressed={lang === "ta"} onClick={() => setLang("ta")} lang="ta">
              தமிழ்
            </button>
            <button type="button" aria-pressed={lang === "en"} onClick={() => setLang("en")}>
              English
            </button>
          </div>
        </div>
      </header>

      {/* Hero */}
      <section className="hh-hero" aria-labelledby="hh-hero-title">
        <HeritageBackdrop />
        <motion.div className="hh-hero-copy" {...(reduced ? {} : { initial: { opacity: 0, y: 22 }, animate: { opacity: 1, y: 0 }, transition: { duration: 0.7, ease: EASE } })}>
          <p className="hh-kicker">{t.heroKicker}</p>
          <h1 id="hh-hero-title" className="hh-hero-title">
            {t.heroTitle}
          </h1>
          <p className="hh-hero-text">{t.heroText}</p>
          <div className="hh-hero-actions">
            <button type="button" className="hh-btn hh-btn--gold" onClick={() => goDiscover()}>
              {t.start} <ArrowRight size={18} aria-hidden />
            </button>
            <button
              type="button"
              className="hh-btn hh-btn--ghost"
              aria-pressed={speaking === "intro"}
              onClick={() =>
                say("intro", [
                  { text: "வணக்கம். தமிழ் மரபு நூலகத்திற்கு வரவேற்கிறோம்.", lang: "ta" },
                  { text: t.introNarration, lang: "en" },
                ])
              }
            >
              {speaking === "intro" ? <Square size={16} aria-hidden /> : <Play size={16} aria-hidden />}
              {speaking === "intro" ? t.stop : t.listenIntro}
            </button>
          </div>
        </motion.div>
        <ul className="hh-hero-facts">
          <li>
            <strong>{HERITAGE_COLLECTIONS.length}</strong> {t.factCollections}
          </li>
          <li>
            <strong>{total}</strong> {t.factItems}
          </li>
          <li>
            <strong>2</strong> {t.factLanguages}
          </li>
        </ul>
      </section>

      {speaking && speech.voicesLoaded && !speech.hasTamilVoice && (
        <p className="hh-note" role="note">
          <Info size={16} aria-hidden /> {t.noTamilVoice}
        </p>
      )}

      {/* Progress and bookmarks */}
      <motion.section className="hh-journey" aria-label={t.journeyTitle} {...fade()}>
        <div className="hh-card hh-progress">
          <p className="hh-card-kicker">{t.journeyTitle}</p>
          <p className="hh-progress-num">
            {t.progressText(done, total)}
          </p>
          <div className="hh-bar" role="progressbar" aria-valuemin={0} aria-valuemax={total} aria-valuenow={done} aria-label={t.journeyTitle}>
            <span style={{ width: `${total ? (done / total) * 100 : 0}%` }} />
          </div>
        </div>
        <div className="hh-card hh-continue">
          <p className="hh-card-kicker">{t.continueTitle}</p>
          {last ? (
            <button type="button" className="hh-continue-btn" onClick={() => openReader(last.id)}>
              <span lang="ta" className="hh-ta">
                {last.tamil}
              </span>
              <span className="hh-continue-title">{last.title}</span>
              <ArrowRight size={18} aria-hidden />
            </button>
          ) : (
            <p className="hh-muted">{t.continueEmpty}</p>
          )}
        </div>
        <div className="hh-card hh-bookmarks">
          <p className="hh-card-kicker">{t.bookmarksTitle}</p>
          <p className="hh-progress-num">{t.bookmarksCount(state.bookmarks.length)}</p>
          <button
            type="button"
            className="hh-link-btn"
            disabled={state.bookmarks.length === 0}
            onClick={() => {
              clearFilters();
              setBookmarkedOnly(true);
              goDiscover();
            }}
          >
            {t.viewBookmarks} <ArrowRight size={16} aria-hidden />
          </button>
        </div>
      </motion.section>

      {/* More to explore: Family, Context Lens and Game (content to come) */}
      <UpcomingCards lang={lang} />

      {/* Story Arena (கதைக்களம்), as on the mobile Home */}
      <StoryArena lang={lang} stories={libraryStories} />

      {/* Moral Stories (நீதிக் கதைகள்): the mobile Home lantern row */}
      <MoralStories lang={lang} stories={libraryStories} />

      {/* General Knowledge (பொது அறிவு): the World globe */}
      <GeneralKnowledgeCard lang={lang} />

      {/* Collections */}
      <section className="hh-section" aria-labelledby="hh-col-title">
        <motion.div className="hh-head" {...fade()}>
          <h2 id="hh-col-title">
            <span lang="ta" className="hh-ta">
              தொகுப்புகள்
            </span>
            {t.collectionsTitle}
          </h2>
          <p>{t.collectionsSub}</p>
        </motion.div>
        <ul className="hh-collections">
          {HERITAGE_COLLECTIONS.map((c, i) => {
            const Icon = ICONS[c.id];
            return (
              <motion.li key={c.id} {...fade(i * 0.04)}>
                <button type="button" className={`hh-collection hh-tone-${c.id}`} onClick={() => pickCollection(c.id)} aria-pressed={collection === c.id}>
                  <span className="hh-collection-icon">
                    <Icon size={22} aria-hidden />
                  </span>
                  <span lang="ta" className="hh-ta">
                    {c.tamil}
                  </span>
                  <span className="hh-collection-title">{c.title}</span>
                  <span className="hh-collection-count">{t.toExplore(counts.get(c.id) ?? 0)}</span>
                </button>
              </motion.li>
            );
          })}
        </ul>
      </section>

      {/* Discover */}
      <section className="hh-section" aria-labelledby="hh-disc-title" ref={discoverRef}>
        <div className="hh-head">
          <h2 id="hh-disc-title">
            <span lang="ta" className="hh-ta">
              கண்டறியுங்கள்
            </span>
            {t.discoverTitle}
          </h2>
          <p>{t.discoverSub}</p>
        </div>

        <div className="hh-tools">
          <label className="hh-search">
            <Search size={18} aria-hidden />
            <span className="hh-visually-hidden">{t.searchLabel}</span>
            <input ref={searchRef} type="search" value={query} onChange={(e) => setQuery(e.target.value)} placeholder={t.searchPlaceholder} />
            {query && (
              <button type="button" className="hh-search-clear" onClick={() => setQuery("")} aria-label={t.clearSearch}>
                <X size={16} aria-hidden />
              </button>
            )}
          </label>
          <label className="hh-select">
            <span className="hh-visually-hidden">{t.formatLabel}</span>
            <select value={format} onChange={(e) => setFormat(e.target.value as FormatFilter)}>
              <option value="all">{t.allFormats}</option>
              <option value="listen">{t.withAudio}</option>
              <option value="study">{t.studyGuides}</option>
              <option value="read">{t.readingOnly}</option>
            </select>
          </label>
          <label className="hh-select">
            <span className="hh-visually-hidden">{t.levelLabel}</span>
            <select value={level} onChange={(e) => setLevel(e.target.value as LevelFilter)}>
              <option value="all">{t.allLevels}</option>
              <option value="intro">{t.intro}</option>
              <option value="deeper">{t.deeper}</option>
            </select>
          </label>
          <label className="hh-select">
            <span className="hh-visually-hidden">{t.sortLabel}</span>
            <select value={sort} onChange={(e) => setSort(e.target.value as SortKey)}>
              <option value="curated">{t.sortCurated}</option>
              <option value="shortest">{t.sortShortest}</option>
              <option value="az">{t.sortAz}</option>
            </select>
          </label>
        </div>

        <div className="hh-chips" role="group" aria-label={t.collectionsTitle}>
          <button type="button" className="hh-chip" aria-pressed={collection === "all"} onClick={() => setCollection("all")}>
            {t.allCollections}
          </button>
          {HERITAGE_COLLECTIONS.map((c) => (
            <button key={c.id} type="button" className="hh-chip" aria-pressed={collection === c.id} onClick={() => setCollection(c.id)}>
              {lang === "ta" ? c.tamil : c.title}
            </button>
          ))}
          <button type="button" className="hh-chip hh-chip--mark" aria-pressed={bookmarkedOnly} onClick={() => setBookmarkedOnly((v) => !v)}>
            <Bookmark size={14} aria-hidden /> {t.bookmarkedOnly}
          </button>
        </div>

        <div className="hh-results-bar">
          <p aria-live="polite">{t.results(results.length)}</p>
          {filtersActive && (
            <button type="button" className="hh-link-btn" onClick={clearFilters}>
              {t.clearFilters}
            </button>
          )}
        </div>

        {results.length === 0 ? (
          <p className="hh-empty">{t.noResults}</p>
        ) : (
          <ul className="hh-grid">
            {results.slice(0, shown).map((item, i) => {
              const Icon = ICONS[item.collection];
              const isMarked = state.bookmarks.includes(item.id);
              const isDone = state.completed.includes(item.id);
              const col = collectionById(item.collection);
              return (
                <motion.li key={item.id} className={`hh-item hh-tone-${item.collection}`} {...(reduced ? {} : { initial: { opacity: 0, y: 14 }, animate: { opacity: 1, y: 0 }, transition: { duration: 0.35, delay: Math.min(i, 8) * 0.03, ease: EASE } })}>
                  <div className="hh-item-art" aria-hidden>
                    <Icon size={34} />
                    <span className="hh-item-badge">{item.format === "listen" ? t.badgeListen : item.format === "study" ? t.badgeStudy : t.badgeRead}</span>
                  </div>
                  <button
                    type="button"
                    className="hh-item-mark"
                    aria-pressed={isMarked}
                    aria-label={`${isMarked ? t.removeBookmark : t.addBookmark}: ${item.title}`}
                    onClick={() => toggleBookmark(item.id)}
                  >
                    {isMarked ? <BookmarkCheck size={18} aria-hidden /> : <Bookmark size={18} aria-hidden />}
                  </button>
                  <div className="hh-item-body">
                    <p className="hh-item-kicker">
                      {lang === "ta" ? col.tamil : col.title} · {item.kicker}
                    </p>
                    <h3 className="hh-item-title">
                      <span lang="ta" className="hh-ta">
                        {item.tamil}
                      </span>
                      {item.title}
                    </h3>
                    <p className="hh-item-summary">{item.summary}</p>
                  </div>
                  <div className="hh-item-foot">
                    <span className="hh-item-meta">
                      {t.minutes(readingMinutes(item))}
                      {item.verse && <Headphones size={14} aria-label={t.withAudio} />}
                      {isDone && (
                        <span className="hh-done-tag">
                          <Check size={14} aria-hidden /> {t.completed}
                        </span>
                      )}
                    </span>
                    <button type="button" className="hh-open" onClick={() => openReader(item.id)}>
                      {t.open} <ArrowRight size={16} aria-hidden />
                    </button>
                  </div>
                </motion.li>
              );
            })}
          </ul>
        )}
        {results.length > shown && (
          <div className="hh-more">
            <button type="button" className="hh-btn hh-btn--soft" onClick={() => setShown((s) => s + PAGE)}>
              {t.showMore(Math.min(PAGE, results.length - shown))}
            </button>
            <p className="hh-muted">{t.showing(shown, results.length)}</p>
          </div>
        )}
      </section>

      {openItem && (
        <Reader
          item={openItem}
          lang={lang}
          isMarked={state.bookmarks.includes(openItem.id)}
          isDone={state.completed.includes(openItem.id)}
          speaking={speaking === openItem.id}
          onListen={() => say(openItem.id, segmentsFor(openItem))}
          onBookmark={() => toggleBookmark(openItem.id)}
          onDone={(v) => setCompleted(openItem.id, v)}
          onClose={() => {
            if (speaking === openItem.id) {
              speech.stop();
              setSpeaking(null);
            }
            setOpenId(null);
          }}
        />
      )}
    </div>
  );
}

function Reader({
  item,
  lang,
  isMarked,
  isDone,
  speaking,
  onListen,
  onBookmark,
  onDone,
  onClose,
}: {
  item: HeritageItem;
  lang: UiLang;
  isMarked: boolean;
  isDone: boolean;
  speaking: boolean;
  onListen: () => void;
  onBookmark: () => void;
  onDone: (done: boolean) => void;
  onClose: () => void;
}) {
  const t = T(lang);
  const closeRef = useRef<HTMLButtonElement>(null);
  const reduced = useReducedMotion();
  const col = collectionById(item.collection);

  useEffect(() => {
    const prev = document.activeElement as HTMLElement | null;
    closeRef.current?.focus();
    const onKey = (e: KeyboardEvent) => e.key === "Escape" && onClose();
    window.addEventListener("keydown", onKey);
    const overflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    return () => {
      window.removeEventListener("keydown", onKey);
      document.body.style.overflow = overflow;
      prev?.focus?.();
    };
  }, [onClose]);

  return (
    <div className="hh-reader-backdrop" onClick={(e) => e.target === e.currentTarget && onClose()}>
      <motion.article
        className={`hh-reader hh-tone-${item.collection}`}
        role="dialog"
        aria-modal="true"
        aria-labelledby="hh-reader-title"
        {...(reduced ? {} : { initial: { opacity: 0, y: 24, scale: 0.98 }, animate: { opacity: 1, y: 0, scale: 1 }, transition: { duration: 0.35, ease: EASE } })}
      >
        <header className="hh-reader-head">
          <p className="hh-item-kicker">
            {lang === "ta" ? col.tamil : col.title} · {item.kicker}
          </p>
          <h2 id="hh-reader-title" className="hh-reader-title">
            <span lang="ta" className="hh-ta">
              {item.tamil}
            </span>
            {item.title}
          </h2>
          <button ref={closeRef} type="button" className="hh-icon-btn hh-reader-close" onClick={onClose} aria-label={t.close}>
            <X size={20} aria-hidden />
          </button>
        </header>

        <div className="hh-reader-body">
          <p className="hh-reader-summary">{item.summary}</p>

          {item.verse && (
            <figure className="hh-verse">
              <blockquote>
                <p lang="ta" className="hh-verse-ta">
                  {item.verse.ta.split("\n").map((line) => (
                    <span key={line}>{line}</span>
                  ))}
                </p>
                <p className="hh-verse-tr">{item.verse.tr}</p>
                <p className="hh-verse-en">“{item.verse.en}”</p>
              </blockquote>
              <figcaption>{item.verse.source}</figcaption>
            </figure>
          )}

          {item.points.length > 0 && (
            <>
              <h3 className="hh-reader-sub">{t.keyPoints}</h3>
              <ul className="hh-points">
                {item.points.map((p) => (
                  <li key={p}>{p}</li>
                ))}
              </ul>
            </>
          )}
        </div>

        <footer className="hh-reader-foot">
          <button type="button" className="hh-btn hh-btn--soft" aria-pressed={speaking} onClick={onListen}>
            {speaking ? <Square size={16} aria-hidden /> : <Headphones size={16} aria-hidden />}
            {speaking ? t.stop : t.listen}
          </button>
          <button type="button" className="hh-btn hh-btn--soft" aria-pressed={isMarked} onClick={onBookmark}>
            {isMarked ? <BookmarkCheck size={16} aria-hidden /> : <Bookmark size={16} aria-hidden />}
            {isMarked ? t.bookmarked : t.bookmark}
          </button>
          <button type="button" className={`hh-btn ${isDone ? "hh-btn--done" : "hh-btn--gold"}`} aria-pressed={isDone} onClick={() => onDone(!isDone)}>
            <CheckCircle2 size={16} aria-hidden />
            {isDone ? t.completed : t.markDone}
          </button>
        </footer>
      </motion.article>
    </div>
  );
}
