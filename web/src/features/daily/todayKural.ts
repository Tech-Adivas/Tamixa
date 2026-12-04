/**
 * CONTRACT used by Home (features/home): today's Thirukkural for the Today's Discovery carousel.
 * Keep the exported names and types stable; the daily feature owns the implementation.
 *
 * Mirrors mobile `homeKural` in `TamixaNavHost`: the THIRUKKURAL item of today's Daily Discovery package, with the
 * chapter name in the Today tab's Tamil / English choice. The package is cached in memory (see store.ts) and
 * refreshed after an item is completed, so `completed` follows the child's progress.
 */
import { useEffect, useMemo } from "react";
import { isCompleted } from "./content";
import { loadDailyPackage, needsPackageLoad, useDailySettings, usePackageState } from "./store";
import { DailyCategories, type ContentLang, type DailyPackage } from "./types";

export interface HomeKural {
  /** Daily item id → KidPaths.dailyItem(itemId). */
  itemId: number;
  /** Kural number (1..1330). */
  number: number;
  chapter: string;
  line1: string;
  line2: string;
  completed: boolean;
}

/** Pure mapping (tested): today's kural item → banner data, or null when the package has no verified kural. */
export function toHomeKural(pkg: DailyPackage | null, lang: ContentLang): HomeKural | null {
  const item = pkg?.items.find((i) => i.category === DailyCategories.THIRUKKURAL);
  const k = item?.kural;
  if (!item || !k) return null;
  return {
    itemId: item.id,
    number: k.number,
    chapter: lang === "ta" ? k.chapterNameTa : k.chapterNameEn,
    line1: k.line1,
    line2: k.line2,
    completed: isCompleted(item),
  };
}

/** Today's kural, or null while loading / unavailable (Home then hides the slide). */
export function useTodayKural(): HomeKural | null {
  const state = usePackageState();
  const { lang } = useDailySettings();

  useEffect(() => {
    if (needsPackageLoad(state, Date.now())) void loadDailyPackage();
  }, [state]);

  return useMemo(() => toHomeKural(state.pkg, lang), [state.pkg, lang]);
}
