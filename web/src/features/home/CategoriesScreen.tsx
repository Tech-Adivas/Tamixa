/**
 * Categories tab — port of mobile `LibraryCategoriesScreen` (Pastel Sky 2-column pastel tiles) and
 * `HeritageCategoryCards` (Ancient picture cards with a wide last card). Tales and Learn with Tamixa open the
 * parent Stories library; Rhymes opens the rhymes feature; the rest say "Coming soon".
 */
import { useNavigate } from "react-router-dom";
import { getLibraryStories } from "../../lib/api";
import { Common, getLanguage } from "../../kid/i18n";
import { KidPaths } from "../../kid/paths";
import { img, useTheme, type ThemeAssets } from "../../kid/theme";
import { Page, ScreenHeader } from "../../kid/ui";
import { Icons } from "../../kid/icons";
import { showToast } from "../../kid/toast";
import { ChevronRightIcon, Tints } from "./common";
import {
  categoryCardState,
  countLibraryCategories,
  resolveCategory,
  STORY_CATEGORIES,
  type CategoryBadge,
  type CategoryCounts,
  type StoryCategory,
} from "./homeLogic";
import { S } from "./strings";
import { useAsync } from "./useAsync";
import "./home.css";

/** Library page size used only to count stories per category (mobile counts the loaded library list). */
const COUNT_PAGE_SIZE = 200;

const STYLE: Record<StoryCategory, { title: () => string; art: string; tint: string }> = {
  tales: { title: S.categoryTales, art: img("az_tales.png"), tint: Tints.pink },
  pov: { title: S.categoryPovStories, art: img("az_pov.png"), tint: Tints.mint },
  series: { title: S.categorySeriesStories, art: img("az_series.png"), tint: Tints.yellow },
  learnWithTamixa: { title: S.categoryLearnWithTamixa, art: img("az_learn_tamixa.png"), tint: Tints.lavender },
  rhymes: { title: S.categoryRhymes, art: img("az_rhymes.png"), tint: Tints.sky },
};

function sceneFor(category: StoryCategory, assets: ThemeAssets): string | null {
  switch (category) {
    case "tales":
      return assets.categoryTalesScene;
    case "pov":
      return assets.categoryPovScene;
    case "series":
      return assets.categorySeriesScene;
    case "learnWithTamixa":
      return assets.categoryLearnScene;
    case "rhymes":
      return assets.categoryRhymesScene;
  }
}

function badgeText(badge: CategoryBadge): string | null {
  if (!badge) return null;
  return badge.kind === "count" ? S.libraryCategoryStoryCount(badge.count) : S.libraryCategoryComingSoon();
}

export default function CategoriesScreen() {
  const navigate = useNavigate();
  const { isAncient, assets } = useTheme();
  const lang = getLanguage();
  // Counts are a nice-to-have: while loading or on failure the cards still work, just without the count badge.
  const counts = useAsync<CategoryCounts>(async () => countLibraryCategories(await getLibraryStories(lang, 0, COUNT_PAGE_SIZE)), `library-counts-${lang}`);
  const known = counts.loading ? null : counts.data;

  const openCategory = (category: StoryCategory) => {
    const target = resolveCategory(category, known);
    if (target.kind === "path") navigate(target.to);
    else showToast(Common.comingSoon());
  };

  const cards = STORY_CATEGORIES.map((category) => {
    const { badge, locked } = categoryCardState(category, known);
    const title = STYLE[category].title();
    const badgeLabel = badgeText(badge);
    return { category, title, badgeLabel, locked, label: [title, badgeLabel].filter(Boolean).join(". ") };
  });

  return (
    <Page>
      <ScreenHeader title={S.categoriesTab()} subtitle={S.libraryCategoriesPrompt()} onBack={() => navigate(KidPaths.home)} />
      {isAncient ? (
        <div className="hm-hcats">
          {cards.map((c, i) => {
            const wide = i === cards.length - 1;
            const scene = sceneFor(c.category, assets);
            return (
              <button key={c.category} type="button" className={`k-card hm-hcat ${wide ? "hm-hcat--wide" : ""}`} onClick={() => openCategory(c.category)} aria-label={c.label}>
                <span className="hm-hcat-scene">
                  {scene ? (
                    <img src={scene} alt="" />
                  ) : (
                    <span className="hm-hcat-placeholder">
                      <img src={STYLE[c.category].art} alt="" />
                    </span>
                  )}
                  {c.locked && !wide ? (
                    <span className="hm-hcat-lock" aria-hidden>
                      <Icons.Lock size={20} />
                    </span>
                  ) : null}
                </span>
                <span className="hm-hcat-caption">
                  <span className={`hm-hcat-title ${!wide && c.title.length > 14 ? "hm-hcat-title--long" : ""}`}>{c.title}</span>
                  {!wide && c.badgeLabel ? <span className={`k-chip hm-cat-badge ${c.locked ? "hm-cat-badge--muted" : ""}`}>{c.badgeLabel}</span> : null}
                  {wide ? (
                    <span className="hm-hcat-go" aria-hidden>
                      <ChevronRightIcon size={28} />
                    </span>
                  ) : null}
                </span>
              </button>
            );
          })}
        </div>
      ) : (
        <div className="hm-cats">
          {cards.map((c) => (
            <button key={c.category} type="button" className="hm-cat" style={{ background: STYLE[c.category].tint }} onClick={() => openCategory(c.category)} aria-label={c.label}>
              <span className="hm-cat-art">
                <img src={STYLE[c.category].art} alt="" />
              </span>
              <span className="hm-cat-title">{c.title}</span>
              {c.badgeLabel ? <span className="k-chip hm-cat-badge">{c.badgeLabel}</span> : null}
            </button>
          ))}
        </div>
      )}
    </Page>
  );
}
