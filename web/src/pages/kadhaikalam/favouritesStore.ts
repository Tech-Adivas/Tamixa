/**
 * The signed-in family's favourite stories on the website (the ♥ on a story card; the ♥ in the top bar opens the
 * list at /favourites). Only for signed-in users: signed out, there are no hearts.
 * - Library stories ("play:<id>") are the account's favourites on the server — the same list the kids' app and the
 *   mobile app use (getFavorites / addFavorite / removeFavorite, storySource "library").
 * - The site's own stories (Ethir Puthir's "ep:<id>", Ethirneechal's "en:<id>") are not in the library, so they are
 *   kept for that account in this browser.
 * One shared store keeps every heart and the favourites page in step.
 */
import { useCallback, useEffect, useSyncExternalStore } from "react";
import { addFavorite, getFavorites, removeFavorite } from "../../lib/api";
import { useOptionalAuth } from "../../contexts/AuthContext";

export type FavouriteStory = {
  /** Unique across sections: "play:<library id>", "ep:<site story id>" or "en:<Ethirneechal id>". */
  key: string;
  title: string;
  lang: string;
  /** The card picture. */
  cover: string;
  /** The section's name, shown on the favourites page. */
  section: string;
  /** The section's page; the story opens there (?open=<key>). */
  to: string;
};

export const FAVOURITES_PATH = "/favourites";

type State = {
  /** Whose favourites these are (the account's email), or null when signed out. */
  owner: string | null;
  /** Library story ids hearted on the account. */
  library: Set<number>;
  /** The site's own stories hearted by this account, newest first. */
  site: FavouriteStory[];
  loaded: boolean;
};

let state: State = { owner: null, library: new Set(), site: [], loaded: false };
const listeners = new Set<() => void>();
const emit = () => listeners.forEach((l) => l());
const set = (next: Partial<State>) => {
  state = { ...state, ...next };
  emit();
};

const siteKey = (owner: string) => `tamixa.favouriteStories.${owner}`;

function readSite(owner: string): FavouriteStory[] {
  try {
    const list = JSON.parse(localStorage.getItem(siteKey(owner)) ?? "[]");
    return Array.isArray(list)
      ? list.filter((f) => f && typeof f.key === "string")
      : [];
  } catch {
    return [];
  }
}

function writeSite(owner: string, list: FavouriteStory[]) {
  try {
    localStorage.setItem(siteKey(owner), JSON.stringify(list));
  } catch {
    // Storage blocked: the heart still works until the page closes.
  }
}

/** Loads the account's favourites once per sign-in (and clears them on sign-out). */
let loadingFor: string | null = null;
function load(owner: string | null) {
  if (!owner) {
    loadingFor = null;
    if (state.owner)
      set({ owner: null, library: new Set(), site: [], loaded: false });
    return;
  }
  // Already loaded or loading for this account: every heart on the page shares the one request.
  if (state.owner === owner && (state.loaded || loadingFor === owner)) return;
  loadingFor = owner;
  set({ owner, library: new Set(), site: readSite(owner), loaded: false });
  getFavorites()
    .then((rows) => {
      if (state.owner !== owner) return;
      set({ library: new Set(rows.map((r) => r.storyId)), loaded: true });
    })
    .catch(() => {
      if (state.owner === owner) set({ loaded: true });
    })
    .finally(() => {
      if (loadingFor === owner) loadingFor = null;
    });
}

const libraryId = (key: string) =>
  key.startsWith("play:") ? Number(key.slice(5)) : NaN;

/** Adds the story if it is not a favourite yet, removes it if it is (signed in only). */
export async function toggleFavourite(story: FavouriteStory) {
  const owner = state.owner;
  if (!owner) return;
  const id = libraryId(story.key);
  if (Number.isFinite(id)) {
    const had = state.library.has(id);
    const next = new Set(state.library);
    if (had) next.delete(id);
    else next.add(id);
    set({ library: next }); // at once; undone below if the server says no
    try {
      if (had) await removeFavorite(id);
      else await addFavorite(id, "library");
    } catch {
      const back = new Set(state.library);
      if (had) back.add(id);
      else back.delete(id);
      set({ library: back });
    }
    return;
  }
  const had = state.site.some((f) => f.key === story.key);
  const site = had
    ? state.site.filter((f) => f.key !== story.key)
    : [story, ...state.site];
  writeSite(owner, site);
  set({ site });
}

const subscribe = (l: () => void) => {
  listeners.add(l);
  return () => listeners.delete(l);
};
const snapshot = () => state;

/** The signed-in account's favourites (signedIn false: none, and no hearts to show). */
export function useFavourites() {
  const user = useOptionalAuth()?.user ?? null;
  const owner = user?.email ?? null;
  useEffect(() => load(owner), [owner]);
  const s = useSyncExternalStore(subscribe, snapshot, snapshot);
  const mine = s.owner === owner && owner !== null;
  const isFavourite = useCallback(
    (key: string) => {
      if (!mine) return false;
      const id = libraryId(key);
      return Number.isFinite(id)
        ? s.library.has(id)
        : s.site.some((f) => f.key === key);
    },
    [mine, s],
  );
  return {
    signedIn: owner !== null,
    loaded: mine && s.loaded,
    libraryIds: mine ? s.library : new Set<number>(),
    site: mine ? s.site : [],
    isFavourite,
    toggle: toggleFavourite,
  };
}

/** The story a section page should open on arrival (from a favourite: ?open=<key>), or null. */
export function storyToOpen(search: string): string | null {
  return new URLSearchParams(search).get("open");
}
