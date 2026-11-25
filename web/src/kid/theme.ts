/**
 * Modern (Pastel Sky) / Ancient (Tamil heritage) theme — mirrors mobile `TamixaThemeSystem`.
 * Colours are CSS variables in `kid.css` keyed on `[data-kid-theme]`; components read roles, never a theme.
 * Theme-dependent artwork is in [assets].
 */
import { useSyncExternalStore } from "react";
import { readStored, writeStored } from "./storage";

export type ThemeMode = "modern" | "ancient";
const STORAGE_KEY = "tamixa_kid_theme";

let mode: ThemeMode = readStored<string>(STORAGE_KEY, "modern") === "ancient" ? "ancient" : "modern";
const listeners = new Set<() => void>();

export function getThemeMode(): ThemeMode {
  return mode;
}

export function setThemeMode(next: ThemeMode): void {
  if (next === mode) return;
  mode = next;
  writeStored(STORAGE_KEY, next);
  listeners.forEach((l) => l());
}

export function useThemeMode(): ThemeMode {
  return useSyncExternalStore(
    (l) => {
      listeners.add(l);
      return () => listeners.delete(l);
    },
    getThemeMode,
    getThemeMode,
  );
}

/** URL of an image copied from mobile `composeResources/drawable` (see `public/app/img`). */
export const img = (name: string) => `/app/img/${name}`;

export interface ThemeAssets {
  logo: string;
  homeHero: string;
  avatarDefault: string;
  giftBox: string;
  kuralArt: string;
  kuralArtIsScene: boolean;
  exploreTales: string;
  exploreRhymes: string;
  exploreSeries: string;
  explorePov: string;
  exploreLearn: string;
  exploreActivities: string;
  categoryTalesScene: string | null;
  categoryPovScene: string | null;
  categorySeriesScene: string | null;
  categoryLearnScene: string | null;
  categoryRhymesScene: string | null;
  actionVoice: string | null;
  actionFavorites: string | null;
  actionHistory: string | null;
  scrollIcon: string | null;
  kuralTemple: string | null;
}

const MODERN: ThemeAssets = {
  logo: img("home_logo_tamixa.png"),
  homeHero: img("home_mascot_pointing.png"),
  avatarDefault: img("home_avatar_default.png"),
  giftBox: img("home_gift_box.png"),
  kuralArt: img("cat_thirukkural.png"),
  kuralArtIsScene: false,
  exploreTales: img("az_tales.png"),
  exploreRhymes: img("az_rhymes.png"),
  exploreSeries: img("az_series.png"),
  explorePov: img("az_pov.png"),
  exploreLearn: img("az_learn_tamixa.png"),
  exploreActivities: img("az_activities.png"),
  categoryTalesScene: null,
  categoryPovScene: null,
  categorySeriesScene: null,
  categoryLearnScene: null,
  categoryRhymesScene: null,
  actionVoice: null,
  actionFavorites: null,
  actionHistory: null,
  scrollIcon: null,
  kuralTemple: null,
};

const ANCIENT: ThemeAssets = {
  logo: img("ancient_logo_tamixa.webp"),
  homeHero: img("ancient_home_children.webp"),
  avatarDefault: img("ancient_avatar_boy.webp"),
  giftBox: img("home_gift_box.png"),
  kuralArt: img("ancient_kural_pavilion.webp"),
  kuralArtIsScene: true,
  exploreTales: img("ancient_explore_tales.webp"),
  exploreRhymes: img("az_rhymes.png"),
  exploreSeries: img("ancient_explore_series.webp"),
  explorePov: img("az_pov.png"),
  exploreLearn: img("az_learn_tamixa.png"),
  exploreActivities: img("az_activities.png"),
  categoryTalesScene: img("ancient_category_tales.webp"),
  categoryPovScene: img("ancient_category_pov.webp"),
  categorySeriesScene: img("ancient_category_series.webp"),
  categoryLearnScene: img("ancient_category_learn.webp"),
  categoryRhymesScene: img("ancient_category_rhymes.webp"),
  actionVoice: img("ancient_action_voice.webp"),
  actionFavorites: img("ancient_action_favorites.webp"),
  actionHistory: img("ancient_action_history.webp"),
  scrollIcon: img("ancient_scroll.webp"),
  kuralTemple: img("ancient_gopuram.webp"),
};

export function useTheme(): { mode: ThemeMode; isAncient: boolean; assets: ThemeAssets } {
  const m = useThemeMode();
  return { mode: m, isAncient: m === "ancient", assets: m === "ancient" ? ANCIENT : MODERN };
}

/* ---------------- Light / Dark appearance (the website home page's look) ---------------- */

export type Appearance = "dark" | "light";
const APPEARANCE_KEY = "tamixa_kid_appearance";
let appearance: Appearance = readStored<string>(APPEARANCE_KEY, "dark") === "light" ? "light" : "dark";
const appearanceListeners = new Set<() => void>();

/** Parent pages, the splash and public pages read the choice from `<html data-appearance>` (index.css). */
function markDocumentAppearance(value: Appearance): void {
  if (typeof document !== "undefined") document.documentElement.dataset.appearance = value;
}
markDocumentAppearance(appearance);

export function getAppearance(): Appearance {
  return appearance;
}

export function setAppearance(next: Appearance): void {
  if (next === appearance) return;
  appearance = next;
  writeStored(APPEARANCE_KEY, next);
  markDocumentAppearance(next);
  appearanceListeners.forEach((l) => l());
}

/** Light or dark colours for every page (CSS: `.kid-app[data-appearance]` in `kid.css`, `html[data-appearance]` in `index.css`). */
export function useAppearance(): Appearance {
  return useSyncExternalStore(
    (l) => {
      appearanceListeners.add(l);
      return () => appearanceListeners.delete(l);
    },
    getAppearance,
    getAppearance,
  );
}
