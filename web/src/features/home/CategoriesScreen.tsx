/**
 * Categories tab. Modern look: a wide, evenly aligned row of glass category cards ("kinetic" style), each
 * picture in a glowing ring of its own colour (the dots round the pointer are site-wide: CursorDots). The page title is for screen readers only; a back button sits above the cards. Ancient look: port of mobile
 * `HeritageCategoryCards` (picture cards with a wide last card). Tales and Learn with Tamixa open the parent
 * Stories library; Rhymes opens the rhymes feature; the rest say "Coming soon".
 */
import type { CSSProperties } from "react";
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

/** `glow` is the category's own colour for the ring round its picture (as the kinetic cards' neon icons). */
/** `scene`: a round picture that fills the whole circle (instead of a small icon inside it). */
const STYLE: Record<StoryCategory, { title: () => string; art: string; tint: string; glow: string; scene?: string }> = {
  tales: { title: S.categoryTales, art: img("az_tales.png"), tint: Tints.pink, glow: "244, 114, 182", scene: img("kadhaikalam_circle.webp") },
  pov: { title: S.categoryPovStories, art: img("az_pov.png"), tint: Tints.mint, glow: "52, 211, 153", scene: img("kadhaiyodu_vilayaadu_circle.webp") },
  series: { title: S.categorySeriesStories, art: img("az_series.png"), tint: Tints.yellow, glow: "251, 191, 36", scene: img("neethi_kadhaikal_circle.webp") },
  learnWithTamixa: { title: S.categoryLearnWithTamixa, art: img("az_learn_tamixa.png"), tint: Tints.lavender, glow: "167, 139, 250", scene: img("learn_with_tamixa_circle.webp") },
  rhymes: { title: S.categoryRhymes, art: img("az_rhymes.png"), tint: Tints.sky, glow: "96, 165, 250", scene: img("rhymes_circle.webp") },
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

  if (!isAncient) {
    return (
      <Page className="hm-kin-page">
        <section className="hm-kin" aria-labelledby="hm-kin-title">
          <div className="hm-kin-grid">
            <div className="hm-kin-intro">
              <button type="button" className="k-iconbtn hm-kin-back" aria-label={Common.back()} onClick={() => navigate(KidPaths.home)}>
                <Icons.Back />
              </button>
              <h1 id="hm-kin-title" className="visually-hidden">
                {S.categoriesTab()}
              </h1>
            </div>
            {cards.map((c, i) => (
              <button
                key={c.category}
                type="button"
                className={`k-card hm-kin-card hm-kin-card--${i + 1}${c.locked ? " is-locked" : ""}`}
                style={{ "--kin": STYLE[c.category].glow } as CSSProperties}
                onClick={() => openCategory(c.category)}
                aria-label={c.label}
              >
                <span className={`hm-kin-icon${STYLE[c.category].scene ? " hm-kin-icon--scene" : ""}`}>
                  <img src={STYLE[c.category].scene ?? STYLE[c.category].art} alt="" />
                </span>
                <span className="hm-kin-name">{c.title}</span>
                {c.badgeLabel ? <span className="hm-kin-badge">{c.badgeLabel}</span> : null}
              </button>
            ))}
          </div>
        </section>
      </Page>
    );
  }

  return (
    <Page>
      <ScreenHeader title={S.categoriesTab()} subtitle={S.libraryCategoriesPrompt()} onBack={() => navigate(KidPaths.home)} />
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
    </Page>
  );
}
