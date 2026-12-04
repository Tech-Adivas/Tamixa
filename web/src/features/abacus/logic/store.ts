/**
 * The device save of Abacus Speed Maths (web counterpart of mobile `AbacusProgressStore`): a localStorage-backed
 * reactive store plus the server's confirmed level stars (shared rewards) merged in once per session.
 */
import { createStoredStore, useStore } from "../../../kid/storage";
import { getLevelResults, TamixaGames } from "../../../kid/rewards";
import { logger } from "../../../lib/logger";
import {
  decodeSave,
  emptySave,
  mergeServerResults,
  newPlayerId,
  recordRun,
  withDailyStage,
  type AbacusOutcome,
  type AbacusSave,
  type AbacusSettings,
} from "./progress";
import type { AbacusRun } from "./run";

const store = createStoredStore<AbacusSave>("abacus.save", emptySave());

// Load: sanitise whatever is on disk and make sure the player has an id (seeds the daily challenge).
{
  let loaded = decodeSave(store.get() as unknown);
  if (!loaded.playerId) loaded = { ...loaded, playerId: newPlayerId() };
  store.set(loaded);
}

function update(change: (s: AbacusSave) => AbacusSave): AbacusSave {
  store.set((s) => change(s));
  return store.get();
}

export const abacusStore = {
  get: store.get,
  subscribe: store.subscribe,

  markTutorialSeen(id: string) {
    update((s) => (s.tutorialsSeen.includes(id) ? s : { ...s, tutorialsSeen: [...s.tutorialsSeen, id] }));
  },
  setSettings(settings: AbacusSettings) {
    update((s) => ({ ...s, settings }));
  },
  suspendRun(run: AbacusRun) {
    if (run.kind !== "level" || run.end !== "none") return;
    update((s) => ({ ...s, suspended: run }));
  },
  clearSuspended() {
    update((s) => (s.suspended == null ? s : { ...s, suspended: null }));
  },
  /** Fixes today's difficulty the first time the day's challenge opens and returns it. */
  dailyStage(dateIso: string): number {
    return update((s) => withDailyStage(s, dateIso)).dailyStage;
  },
  record(run: AbacusRun, dateIso: string): AbacusOutcome {
    const result = recordRun(store.get(), run, dateIso);
    store.set(result.save);
    logger.info("abacus", "run recorded", { kind: run.kind, level: run.level, end: run.end });
    return result.outcome;
  },
};

export function useAbacusSave(): AbacusSave {
  return useStore(store);
}

let serverSync: Promise<void> | null = null;

/** Merges the server's best level stars into the device save (once per session; failures keep local progress). */
export function syncServerLevelResults(): Promise<void> {
  if (!serverSync) {
    serverSync = getLevelResults(TamixaGames.ABACUS_SPEED_MATHS).then((results) => {
      if (results.length) update((s) => mergeServerResults(s, results));
    });
  }
  return serverSync;
}
