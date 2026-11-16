/**
 * Today's Discovery carousel (mobile DashboardScreen `DiscoveryCarousel` / `DiscoveryCard`).
 * Native horizontal scroll with snap → swipe on touch; arrow buttons + dots for mouse / keyboard.
 */
import { useCallback, useEffect, useRef, useState, type ReactNode } from "react";
import { useTheme, img } from "../../kid/theme";
import { Icons } from "../../kid/icons";
import { useReducedMotion } from "../../kid/useReducedMotion";
import { Common } from "../../kid/i18n";
import type { HomeKural } from "../daily/todayKural";
import type { DoYouKnowHomeSlide } from "../discovery/home";
import { HomeStrings } from "./strings";
import { discoverySlideOrder, pageForScroll, clampPage, type SlideKey } from "./homeLogic";
import { ChevronLeftIcon, ChevronRightIcon } from "./common";

interface Slide {
  key: SlideKey;
  title: string;
  body: string;
  button: string;
  background: string;
  onClick: () => void;
  chipEmoji: string;
  chipLabel: string;
  isKural?: boolean;
  /** Image on the right (octopus / temple / pavilion). */
  art?: string;
  customArt?: ReactNode;
  secondaryLabel?: string;
  onSecondary?: () => void;
}

export function DiscoveryCarousel({
  kural,
  onOpenKural,
  doYouKnow,
  onExplore,
  onCreateStory,
}: {
  kural: HomeKural | null;
  onOpenKural: (itemId: number) => void;
  doYouKnow: DoYouKnowHomeSlide | null;
  onExplore: () => void;
  onCreateStory: () => void;
}) {
  const { isAncient, assets } = useTheme();
  const reduced = useReducedMotion();
  const trackRef = useRef<HTMLDivElement>(null);
  const [page, setPage] = useState(0);

  const byKey: Record<SlideKey, () => Slide> = {
    kural: () => ({
      key: "kural",
      title: kural ? `${HomeStrings.kuralNumber(kural.number)} · ${kural.chapter}` : "",
      body: kural ? `${kural.line1}\n${kural.line2}` : "",
      button: kural?.completed ? HomeStrings.kuralDone() : HomeStrings.read(),
      background: "linear-gradient(135deg, #FFF7E0, #FFE2A0)",
      onClick: () => kural && onOpenKural(kural.itemId),
      chipEmoji: "📜",
      chipLabel: HomeStrings.kuralOfTheDay(),
      art: assets.kuralArt,
      isKural: true,
    }),
    doYouKnow: () => ({
      key: "doYouKnow",
      title: doYouKnow?.title ?? "",
      body: doYouKnow?.body ?? "",
      button: doYouKnow?.button ?? "",
      background: "linear-gradient(135deg, #EFE7FF, #D9ECFF)",
      onClick: () => doYouKnow?.onOpen(),
      chipEmoji: "✨",
      chipLabel: doYouKnow?.chipLabel ?? "",
      customArt: doYouKnow?.art,
      secondaryLabel: doYouKnow?.onMyDiscoveries ? doYouKnow.myDiscoveriesLabel : undefined,
      onSecondary: doYouKnow?.onMyDiscoveries ?? undefined,
    }),
    createStory: () => ({
      key: "createStory",
      title: HomeStrings.createStoryTitle(),
      body: HomeStrings.createStoryBody(),
      button: HomeStrings.create(),
      background: "linear-gradient(135deg, #F3EAFF, #DCC8FF)",
      onClick: onCreateStory,
      chipEmoji: "❓",
      chipLabel: HomeStrings.todaysDiscovery(),
      art: img("discovery_octopus.png"),
    }),
    riddle: () => ({
      key: "riddle",
      title: HomeStrings.riddleSlideTitle(),
      body: HomeStrings.riddleSlideBody(),
      button: HomeStrings.play(),
      background: "linear-gradient(135deg, #FFF4DA, #FFDFA8)",
      onClick: onExplore,
      chipEmoji: "❓",
      chipLabel: HomeStrings.todaysDiscovery(),
      art: img("discovery_octopus.png"),
    }),
  };
  const slides = discoverySlideOrder(kural != null, doYouKnow != null).map((k) => byKey[k]());
  const count = slides.length;

  const syncPage = useCallback(() => {
    const track = trackRef.current;
    const first = track?.firstElementChild as HTMLElement | null;
    if (!track || !first) return;
    const gap = parseFloat(getComputedStyle(track).columnGap || "0") || 0;
    // Last page when scrolled to the end (several slides may be visible on wide screens).
    const atEnd = track.scrollLeft + track.clientWidth >= track.scrollWidth - 2;
    setPage(atEnd ? count - 1 : pageForScroll(track.scrollLeft, first.offsetWidth, gap, count));
  }, [count]);

  useEffect(() => {
    const track = trackRef.current;
    if (!track) return;
    track.addEventListener("scroll", syncPage, { passive: true });
    window.addEventListener("resize", syncPage);
    return () => {
      track.removeEventListener("scroll", syncPage);
      window.removeEventListener("resize", syncPage);
    };
  }, [syncPage]);

  // Slides can be added after load (kural / Do You Know?): keep the indicator in range.
  useEffect(() => {
    setPage((p) => clampPage(p, 0, count));
  }, [count]);

  const goTo = (index: number) => {
    const track = trackRef.current;
    const target = track?.children[index] as HTMLElement | undefined;
    if (!track || !target) return;
    const first = track.firstElementChild as HTMLElement;
    track.scrollTo({ left: target.offsetLeft - first.offsetLeft, behavior: reduced ? "auto" : "smooth" });
    setPage(index);
  };

  return (
    <section className="hm-carousel" aria-roledescription="carousel" aria-label={HomeStrings.todaysDiscovery()}>
      <div className="hm-carousel-viewport">
        <div className="hm-carousel-track" ref={trackRef}>
          {slides.map((s, i) => (
            <DiscoveryCard key={s.key} slide={s} ancient={isAncient} kuralArtIsScene={assets.kuralArtIsScene} index={i} count={count} />
          ))}
        </div>
        {count > 1 ? (
          <>
            <button type="button" className="hm-carousel-arrow hm-carousel-arrow--prev" aria-label={Common.back()} onClick={() => goTo(clampPage(page, -1, count))} disabled={page === 0}>
              <ChevronLeftIcon />
            </button>
            <button type="button" className="hm-carousel-arrow hm-carousel-arrow--next" aria-label={Common.next()} onClick={() => goTo(clampPage(page, 1, count))} disabled={page >= count - 1}>
              <ChevronRightIcon />
            </button>
          </>
        ) : null}
      </div>
      <div className="hm-dots" role="group" aria-label={HomeStrings.todaysDiscovery()}>
        {slides.map((s, i) => (
          <button key={s.key} type="button" className={`hm-dot ${i === page ? "hm-dot--active" : ""}`} aria-label={`${i + 1} / ${count}: ${s.title}`} aria-current={i === page ? "true" : undefined} onClick={() => goTo(i)} />
        ))}
      </div>
    </section>
  );
}

function DiscoveryCard({ slide, ancient, kuralArtIsScene, index, count }: { slide: Slide; ancient: boolean; kuralArtIsScene: boolean; index: number; count: number }) {
  const cls = ["hm-dcard", ancient ? "k-card hm-dcard--ancient" : "", slide.isKural ? "hm-dcard--kural" : ""].join(" ");
  return (
    <div
      className={cls}
      style={ancient ? undefined : { background: slide.background }}
      role="group"
      aria-roledescription="slide"
      aria-label={`${index + 1} / ${count}`}
      // Whole card is a tap target like on mobile; keyboard users get the real button below.
      onClick={slide.onClick}
    >
      {slide.isKural && ancient ? (
        <img className={`hm-dcard-pavilion ${kuralArtIsScene ? "hm-dcard-pavilion--scene" : ""}`} src={slide.art} alt="" />
      ) : slide.isKural ? (
        <>
          <span className="hm-dcard-glow" aria-hidden />
          <img className="hm-dcard-temple" src={slide.art} alt="" />
        </>
      ) : slide.customArt ? (
        <div className="hm-dcard-custom">{slide.customArt}</div>
      ) : (
        <img className="hm-dcard-art" src={slide.art} alt="" />
      )}
      <div className={`hm-dcard-text ${slide.isKural ? "hm-dcard-text--kural" : ""}`}>
        <span className="hm-dchip">
          <span aria-hidden>{slide.chipEmoji}</span>
          {slide.chipLabel}
        </span>
        {slide.isKural ? (
          <>
            <h3 className="hm-dcard-ktitle">{slide.title}</h3>
            <p className="hm-dcard-verse">{slide.body}</p>
          </>
        ) : (
          <>
            <h3 className="hm-dcard-title">{slide.title}</h3>
            <p className="hm-dcard-body">{slide.body}</p>
          </>
        )}
        <div className="hm-dcard-actions">
          <button
            type="button"
            className={ancient ? "k-btn hm-dbtn--ancient" : `hm-dbtn ${slide.isKural ? "hm-dbtn--gold" : ""}`}
            onClick={(e) => {
              e.stopPropagation();
              slide.onClick();
            }}
          >
            {slide.button}
            <Icons.Forward size={16} />
          </button>
          {slide.onSecondary ? (
            <button
              type="button"
              className="hm-dbtn-round"
              aria-label={slide.secondaryLabel}
              title={slide.secondaryLabel}
              onClick={(e) => {
                e.stopPropagation();
                slide.onSecondary?.();
              }}
            >
              <span aria-hidden>📚</span>
            </button>
          ) : null}
        </div>
      </div>
    </div>
  );
}
