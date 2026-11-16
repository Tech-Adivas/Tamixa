/**
 * CONTRACT used by Home (features/home): the "Do You Know?" page of the Today's Discovery carousel and the
 * 🧠 Remember? card shown under it when a review is due. Keep exported names/types stable; the discovery
 * feature owns the implementation (mirrors mobile `rememberDoYouKnowHome` in `DoYouKnowHome.kt`).
 */
import { useEffect, useState, type ReactNode } from "react";
import { useNavigate } from "react-router-dom";
import { getLanguage } from "../../kid/i18n";
import { KidPaths } from "../../kid/paths";
import { useReducedMotion } from "../../kid/useReducedMotion";
import { logger } from "../../lib/logger";
import { resolve, version, type Discovery } from "./model";
import type { DiscoveryProfile, TodayState } from "./repository";
import type { DueReview } from "./rules";
import { discoveryRepository } from "./services";
import { DiscoveryReveal } from "./DiscoveryReveal";
import { RememberCard } from "./PictureChoices";
import { S } from "./strings";

export interface DoYouKnowHomeSlide {
  chipLabel: string;
  title: string;
  body: string;
  button: string;
  onOpen: () => void;
  myDiscoveriesLabel: string;
  /** null when the 📚 My Discoveries button should be hidden. */
  onMyDiscoveries: (() => void) | null;
  /** Illustration drawn on the right of the slide (fills its box). */
  art: ReactNode;
}

export interface DoYouKnowHome {
  /** null while loading / unavailable → Home hides the slide. */
  slide: DoYouKnowHomeSlide | null;
  /** Remember? card, or null when no review is due. */
  review: ReactNode | null;
}

/** Selection, scheduling and persistence live in the repository; this only maps its state to the home UI. */
export function useDoYouKnowHome(): DoYouKnowHome {
  const navigate = useNavigate();
  const reduced = useReducedMotion();
  const [profile, setProfile] = useState<DiscoveryProfile | null>(null);
  const [today, setToday] = useState<TodayState>({ kind: "loading" });
  const [review, setReview] = useState<{ review: DueReview; discovery: Discovery } | null>(null);

  useEffect(() => {
    let active = true;
    (async () => {
      const p = await discoveryRepository.profile();
      const t = await discoveryRepository.today(p);
      if (!active) return;
      setProfile(p);
      setToday(t);
      const due = discoveryRepository.dueReview(p.id);
      if (due) discoveryRepository.trackReviewShown(due.review);
      setReview(due);
    })().catch((err: unknown) => {
      logger.error("DoYouKnow", "home load failed", { err: String(err) });
      if (active) setToday({ kind: "unavailable" });
    });
    return () => {
      active = false;
    };
  }, []);

  const lang = getLanguage();
  const onOpen = (id: string) => navigate(KidPaths.doYouKnow(id));
  const onMyDiscoveries = () => navigate(KidPaths.myDiscoveries);

  let slide: DoYouKnowHomeSlide | null = null;
  if (today.kind === "ready") {
    const d = today.discovery;
    const v = version(d, today.ageGroup);
    // Before opening: a teaser only, so the fact is still a surprise. After: the title + the short fact.
    const title = today.opened ? resolve(d.title, lang) : S.doYouKnow();
    slide = {
      chipLabel: S.doYouKnow(),
      title,
      body: today.opened ? resolve(v.short, lang) : resolve(v.teaser, lang),
      button: today.opened ? S.seeAgain() : S.discover(),
      onOpen: () => onOpen(d.id),
      myDiscoveriesLabel: S.myDiscoveries(),
      onMyDiscoveries,
      art: (
        <DiscoveryReveal
          illustration={d.illustration}
          template={d.animationTemplate}
          revealed={today.opened}
          reducedMotion={reduced}
          description={S.illustrationOf(title)}
          subjectSize={96}
        />
      ),
    };
  } else if (today.kind === "volumeExplored") {
    slide = {
      chipLabel: S.doYouKnow(),
      title: S.volumeExplored(today.volume),
      body: S.volumeExploredBody(),
      button: S.myDiscoveries(),
      onOpen: onMyDiscoveries,
      myDiscoveriesLabel: S.myDiscoveries(),
      onMyDiscoveries: null,
      art: (
        <div style={{ width: "100%", height: "100%", display: "grid", placeItems: "center", fontSize: 64 }} aria-hidden>
          🎉
        </div>
      ),
    };
  }

  const reviewCard =
    review && profile ? (
      // No extra side padding: Home's k-page already provides the 16px gutter mobile adds here.
      <RememberCard
        key={`${review.review.discoveryId}-${review.review.kind}`}
        discovery={review.discovery}
        review={review.review}
        ageGroup={profile.ageGroup}
        onAnswered={(correct) => discoveryRepository.completeReview(profile.id, review.review, correct)}
      />
    ) : null;

  return { slide, review: reviewCard };
}
