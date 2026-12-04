/**
 * Daily Discovery session state — web port of mobile `DailyDiscoverySettings` (Tamil / English switch and age band,
 * in memory for the session) plus an in-memory cache of today's package shared by Fun & Learn and Home.
 */
import { useSyncExternalStore } from "react";
import { getLanguage, useLanguage } from "../../kid/i18n";
import { logger } from "../../lib/logger";
import { fetchDailyPackage } from "./api";
import { defaultContentLanguage, withItemCompleted } from "./content";
import type { ContentLang, DailyAgeBand, DailyPackage } from "./types";

function createMemoryStore<T>(initial: T) {
  let value = initial;
  const listeners = new Set<() => void>();
  return {
    get: () => value,
    set(next: T) {
      value = next;
      listeners.forEach((l) => l());
    },
    subscribe(l: () => void) {
      listeners.add(l);
      return () => {
        listeners.delete(l);
      };
    },
  };
}

// ---------------------------------------------------------------- settings

interface DailySettings {
  language: ContentLang | null;
  ageBand: DailyAgeBand | null;
}

const settingsStore = createMemoryStore<DailySettings>({ language: null, ageBand: null });

export function setDailyLanguage(lang: string): void {
  settingsStore.set({ ...settingsStore.get(), language: lang === "ta" ? "ta" : "en" });
}

export function setDailyAgeBand(band: DailyAgeBand): void {
  settingsStore.set({ ...settingsStore.get(), ageBand: band });
}

/** Content language (chosen, else from the app language) and age band (chosen, else 4–7 like mobile's default). */
export function useDailySettings(): { lang: ContentLang; band: DailyAgeBand } {
  const appLang = useLanguage();
  const s = useSyncExternalStore(settingsStore.subscribe, settingsStore.get, settingsStore.get);
  return { lang: s.language ?? defaultContentLanguage(appLang), band: s.ageBand ?? "EARLY" };
}

/** Current content language outside React. */
export function getDailyLanguage(): ContentLang {
  return settingsStore.get().language ?? defaultContentLanguage(getLanguage());
}

// ---------------------------------------------------------------- today's package

export interface PackageState {
  pkg: DailyPackage | null;
  loading: boolean;
  failed: boolean;
  /** When [pkg] was fetched (ms). */
  loadedAt: number;
  /** True after a completion: the next reader refetches. */
  stale: boolean;
}

const packageStore = createMemoryStore<PackageState>({ pkg: null, loading: false, failed: false, loadedAt: 0, stale: false });
let inflight: Promise<DailyPackage | null> | null = null;

/** Cached package is reused for this long by non-forced readers (Home). */
const CACHE_TTL_MS = 10 * 60 * 1000;

export function usePackageState(): PackageState {
  return useSyncExternalStore(packageStore.subscribe, packageStore.get, packageStore.get);
}

export function needsPackageLoad(s: PackageState, now: number): boolean {
  if (s.loading) return false;
  if (s.stale) return true;
  // A failed first load waits for an explicit retry (no request loop).
  if (s.pkg == null) return !s.failed;
  return now - s.loadedAt > CACHE_TTL_MS;
}

/** Loads today's package. Concurrent callers share one request; `force` ignores the cache (Today tab opens). */
export function loadDailyPackage(force = false): Promise<DailyPackage | null> {
  if (inflight) return inflight;
  const cur = packageStore.get();
  if (!force && !needsPackageLoad(cur, Date.now())) return Promise.resolve(cur.pkg);
  packageStore.set({ ...cur, loading: true, failed: false });
  inflight = fetchDailyPackage()
    .then((pkg) => {
      packageStore.set({ pkg, loading: false, failed: false, loadedAt: Date.now(), stale: false });
      return pkg;
    })
    .catch((err: unknown) => {
      logger.warn("daily", "package load failed", { err: err instanceof Error ? err.name : String(err) });
      packageStore.set({ ...packageStore.get(), loading: false, failed: true, stale: false });
      return null;
    })
    .finally(() => {
      inflight = null;
    });
  return inflight;
}

/** After a completion: mark the item done at once (Home / Today progress), then refresh from the server. */
export function markDailyItemCompleted(itemId: number): void {
  const cur = packageStore.get();
  packageStore.set({ ...cur, pkg: cur.pkg ? withItemCompleted(cur.pkg, itemId) : null, stale: true });
}

/** Refetch on next read (e.g. the progress call failed, so the optimistic state may be wrong). */
export function invalidateDailyPackage(): void {
  packageStore.set({ ...packageStore.get(), stale: true });
}

/** Test hook. */
export function resetDailyStoreForTests(): void {
  inflight = null;
  packageStore.set({ pkg: null, loading: false, failed: false, loadedAt: 0, stale: false });
  settingsStore.set({ language: null, ageBand: null });
}
