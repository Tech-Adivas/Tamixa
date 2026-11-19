/**
 * Bookmarks, completed items and the last item opened on the heritage Home, saved on this device per user.
 * Built on the kid storage helpers, so blocked or missing storage never breaks the page.
 */
import { useMemo } from "react";
import { createStoredStore, useStore, type StoredStore } from "../../kid/storage";

export type HeritageProgress = {
  bookmarks: string[];
  completed: string[];
  lastOpened: string | null;
  lang: "en" | "ta";
};

const EMPTY: HeritageProgress = { bookmarks: [], completed: [], lastOpened: null, lang: "en" };

const stores = new Map<string, StoredStore<HeritageProgress>>();

function storeFor(userKey: string): StoredStore<HeritageProgress> {
  let store = stores.get(userKey);
  if (!store) {
    store = createStoredStore<HeritageProgress>(`heritage-home:${userKey}`, EMPTY);
    stores.set(userKey, store);
  }
  return store;
}

const toggle = (list: string[], id: string) => (list.includes(id) ? list.filter((x) => x !== id) : [...list, id]);

export function useHeritageProgress(userKey: string) {
  const store = storeFor(userKey);
  const raw = useStore(store);
  const state: HeritageProgress = { ...EMPTY, ...raw };
  const actions = useMemo(
    () => ({
      toggleBookmark: (id: string) => store.set((p) => ({ ...EMPTY, ...p, bookmarks: toggle({ ...EMPTY, ...p }.bookmarks, id) })),
      setCompleted: (id: string, done: boolean) =>
        store.set((p) => {
          const cur = { ...EMPTY, ...p };
          const has = cur.completed.includes(id);
          if (done === has) return cur;
          return { ...cur, completed: done ? [...cur.completed, id] : cur.completed.filter((x) => x !== id) };
        }),
      opened: (id: string) => store.set((p) => ({ ...EMPTY, ...p, lastOpened: id })),
      setLang: (lang: "en" | "ta") => store.set((p) => ({ ...EMPTY, ...p, lang })),
    }),
    [store],
  );
  return { state, ...actions };
}
