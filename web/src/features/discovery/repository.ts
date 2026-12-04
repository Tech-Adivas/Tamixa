/**
 * "Do You Know?" repository — port of mobile `DoYouKnowRepository`: daily assignment, the ~7-item offline queue,
 * per-profile history, My Discoveries and Remember? reviews. Persisted as one JSON value through a [SavePort]
 * (localStorage in the app, memory in tests).
 */
import { logger } from "../../lib/logger";
import {
  EMPTY_SAVE,
  isAssignable,
  myDiscoveryHistory,
  profileOf,
  type AgeGroup,
  type Discovery,
  type DiscoveryHistory,
  type DiscoverySave,
  type ProfileDiscoveryState,
} from "./model";
import { LOCAL_ZONE, ReviewScheduler, selectDaily, type DueReview, type Zone } from "./rules";

/** Where published discoveries come from. Rejects when unreachable (the device then works from its cached queue). */
export interface DiscoveryContentSource {
  /** Published discoveries in editorial order. */
  publishedLibrary(): Promise<Discovery[]>;
}

/** The child the discoveries are for. Siblings get separate ids, so separate histories. */
export interface DiscoveryProfile {
  id: string;
  ageGroup: AgeGroup;
}

export interface DiscoveryProfileProvider {
  /** Null when unknown right now (offline / signed out); the last known profile is used instead. */
  current(): Promise<DiscoveryProfile | null>;
  /** Last profile remembered across page loads (optional). */
  lastKnown?(): DiscoveryProfile | null;
  remember?(profile: DiscoveryProfile): void;
}

/** Ids only — never content, answer text or anything that could profile the child's interests. */
export type DiscoveryAnalytics = (event: string, discoveryId: string | null, extra: string | null) => void;

export interface SavePort {
  get(): DiscoverySave;
  set(save: DiscoverySave): void;
}

/** What the Home banner shows. */
export type TodayState =
  | { kind: "loading" }
  | { kind: "ready"; discovery: Discovery; opened: boolean; ageGroup: AgeGroup }
  /** Every published discovery in the volume has been shown: no random repeats as "new". */
  | { kind: "volumeExplored"; volume: number }
  /** Nothing cached and nothing reachable (first launch offline). */
  | { kind: "unavailable" };

export const QUEUE_SIZE = 7;
export const DEVICE_PROFILE = "device";
const REFILL_INTERVAL_MS = 60 * 60 * 1000;
const TAG = "DoYouKnow";

export interface RepositoryDeps {
  store: SavePort;
  source: DiscoveryContentSource;
  profiles: DiscoveryProfileProvider;
  analytics?: DiscoveryAnalytics;
  now?: () => number;
  zone?: () => Zone;
}

export class DoYouKnowRepository {
  private readonly store: SavePort;
  private readonly source: DiscoveryContentSource;
  private readonly profiles: DiscoveryProfileProvider;
  private readonly analytics: DiscoveryAnalytics;
  private readonly now: () => number;
  private readonly zone: () => Zone;
  private lastProfile: DiscoveryProfile | null = null;
  private lastRefillAt = Number.MIN_SAFE_INTEGER;
  /** Serialises today() so two callers (Home + StrictMode re-run) never assign twice. */
  private chain: Promise<unknown> = Promise.resolve();

  constructor(deps: RepositoryDeps) {
    this.store = deps.store;
    this.source = deps.source;
    this.profiles = deps.profiles;
    this.analytics = deps.analytics ?? (() => {});
    this.now = deps.now ?? (() => Date.now());
    this.zone = deps.zone ?? (() => LOCAL_ZONE);
  }

  get save(): DiscoverySave {
    return this.store.get() ?? EMPTY_SAVE;
  }

  private localToday() {
    return this.zone().dateOf(this.now());
  }

  private update(change: (s: DiscoverySave) => DiscoverySave): DiscoverySave {
    const next = change(this.save);
    this.store.set(next);
    return next;
  }

  private updateProfile(profileId: string, change: (p: ProfileDiscoveryState) => ProfileDiscoveryState) {
    this.update((s) => ({ ...s, profiles: { ...s.profiles, [profileId]: change(profileOf(s, profileId)) } }));
  }

  private locked<T>(fn: () => Promise<T>): Promise<T> {
    const run = this.chain.then(fn, fn);
    this.chain = run.catch(() => undefined);
    return run;
  }

  /** The active child, or the last known one when offline. */
  async profile(): Promise<DiscoveryProfile> {
    let resolved: DiscoveryProfile | null = null;
    try {
      resolved = await this.profiles.current();
    } catch (err) {
      logger.warn(TAG, "profile unavailable; using last known", { err: String(err) });
    }
    if (resolved) {
      this.lastProfile = resolved;
      this.profiles.remember?.(resolved);
    }
    return resolved ?? this.lastProfile ?? this.profiles.lastKnown?.() ?? { id: DEVICE_PROFILE, ageGroup: "age7to10" };
  }

  discovery(id: string): Discovery | null {
    return this.save.cachedContent[id] ?? null;
  }

  // ---------- Queue ----------

  /**
   * Tops the profile's queue up to [QUEUE_SIZE] published, unseen, assignable items and caches their content.
   * Returns false when the source could not be reached (the existing queue keeps working offline).
   */
  async refillQueue(profileId: string): Promise<boolean> {
    let library: Discovery[];
    try {
      library = (await this.source.publishedLibrary()).filter((d) => d.status === "published");
    } catch (err) {
      logger.warn(TAG, "content source unavailable; using cached queue", { err: String(err) });
      return false;
    }
    this.lastRefillAt = this.now();
    const today = this.localToday();
    const at = this.now();
    this.update((s) => {
      const p = profileOf(s, profileId);
      const shown = new Set(Object.values(p.history).filter((h) => h.firstAssignedDate != null).map((h) => h.discoveryId));
      const fresh = library.filter((d) => isAssignable(d, today) && !shown.has(d.id));
      const freshIds = new Set(fresh.map((d) => d.id));
      const kept = p.queue.filter((q) => freshIds.has(q.discoveryId));
      const keptIds = new Set(kept.map((q) => q.discoveryId));
      const added = fresh.filter((f) => !keptIds.has(f.id)).slice(0, Math.max(0, QUEUE_SIZE - kept.length));
      const ids = [...kept.map((q) => q.discoveryId), ...added.map((d) => d.id)];
      const queue = ids.map((id, i) => {
        const d = library.find((x) => x.id === id)!;
        return { discoveryId: id, queuePosition: i, downloadedAt: kept.find((q) => q.discoveryId === id)?.downloadedAt ?? at, contentVersion: d.contentVersion ?? 1 };
      });
      // Cache queued content; refresh cached copies of anything already viewed.
      const queued = new Set(ids);
      const cachedContent = { ...s.cachedContent };
      for (const d of library) if (queued.has(d.id) || d.id in s.cachedContent) cachedContent[d.id] = d;
      const exhaustedVolumes = { ...s.exhaustedVolumes };
      if (fresh.length === 0) exhaustedVolumes[profileId] = library.reduce((m, d) => Math.max(m, d.volume ?? 1), 1);
      else delete exhaustedVolumes[profileId];
      return { ...s, profiles: { ...s.profiles, [profileId]: { ...p, queue } }, cachedContent, exhaustedVolumes };
    });
    return true;
  }

  // ---------- Today ----------

  /**
   * Today's discovery for the profile, assigning one on the first open of a new local day. Reopening, switching tabs or
   * reloading returns the same one. Missed days consume nothing; a clock moved backwards keeps the current assignment.
   */
  today(profile: DiscoveryProfile): Promise<TodayState> {
    return this.locked(() => this.todayUnlocked(profile));
  }

  private async todayUnlocked(profile: DiscoveryProfile): Promise<TodayState> {
    const today = this.localToday();
    const state = profileOf(this.save, profile.id);
    const current = state.assignment ?? null;
    const stays = current != null && (current.localDate === today || (state.lastAssignedDate != null && today < state.lastAssignedDate));
    if (stays && current) {
      // Keep the queue topped up for offline days ahead, without changing today's card.
      if (this.now() - this.lastRefillAt > REFILL_INTERVAL_MS) await this.refillQueue(profile.id);
      return this.readyOrFallback(profile, current.discoveryId);
    }

    await this.refillQueue(profile.id);
    const s = this.save;
    const p = profileOf(s, profile.id);
    const candidates = [...p.queue]
      .sort((a, b) => a.queuePosition - b.queuePosition)
      .map((q) => s.cachedContent[q.discoveryId])
      .filter((d): d is Discovery => d != null);
    const chosen = selectDaily(candidates, p, today, (id) => s.cachedContent[id]?.category);
    if (!chosen) {
      const exhausted = s.exhaustedVolumes[profile.id];
      if (exhausted != null) return { kind: "volumeExplored", volume: exhausted };
      // Offline with nothing new cached: show the last valid discovery rather than an empty banner.
      return current ? this.readyOrFallback(profile, current.discoveryId) : { kind: "unavailable" };
    }
    const at = this.now();
    this.updateProfile(profile.id, (ps) => {
      const h: DiscoveryHistory = ps.history[chosen.id] ?? { discoveryId: chosen.id };
      return {
        ...ps,
        assignment: { localDate: today, discoveryId: chosen.id, assignedAt: at },
        lastAssignedDate: today,
        history: { ...ps.history, [chosen.id]: { ...h, firstAssignedDate: today } },
        queue: ps.queue.filter((q) => q.discoveryId !== chosen.id).map((q, i) => ({ ...q, queuePosition: i })),
      };
    });
    this.analytics("daily_discovery_assigned", chosen.id, null);
    return { kind: "ready", discovery: chosen, opened: false, ageGroup: profile.ageGroup };
  }

  private readyOrFallback(profile: DiscoveryProfile, id: string): TodayState {
    const d = this.save.cachedContent[id];
    if (!d) return { kind: "unavailable" };
    const opened = profileOf(this.save, profile.id).history[id]?.firstViewedAt != null;
    return { kind: "ready", discovery: d, opened, ageGroup: profile.ageGroup };
  }

  /** The child opened a discovery: saved to My Discoveries; on the first view, reviews are scheduled for day 2 and 7. */
  markViewed(profileId: string, discoveryId: string): void {
    const at = this.now();
    const date = this.localToday();
    const z = this.zone();
    const firstTime = profileOf(this.save, profileId).history[discoveryId]?.firstViewedAt == null;
    this.updateProfile(profileId, (ps) => {
      const h: DiscoveryHistory = ps.history[discoveryId] ?? { discoveryId };
      return { ...ps, history: { ...ps.history, [discoveryId]: ReviewScheduler.schedule(h, at, date, z) } };
    });
    this.analytics(firstTime ? "daily_discovery_opened" : "daily_discovery_reopened", discoveryId, null);
  }

  myDiscoveries(profileId: string): { history: DiscoveryHistory; discovery: Discovery }[] {
    const s = this.save;
    return myDiscoveryHistory(profileOf(s, profileId)).flatMap((h) => {
      const d = s.cachedContent[h.discoveryId];
      return d ? [{ history: h, discovery: d }] : [];
    });
  }

  // ---------- Remember? ----------

  dueReview(profileId: string): { review: DueReview; discovery: Discovery } | null {
    const review = ReviewScheduler.due(profileOf(this.save, profileId), this.now(), this.localToday());
    if (!review) return null;
    const d = this.save.cachedContent[review.discoveryId];
    return d ? { review, discovery: d } : null;
  }

  completeReview(profileId: string, review: DueReview, correct: boolean): void {
    const at = this.now();
    const date = this.localToday();
    this.updateProfile(profileId, (ps) => {
      const h = ps.history[review.discoveryId];
      if (!h) return ps;
      return { ...ps, history: { ...ps.history, [review.discoveryId]: ReviewScheduler.complete(h, review.kind, correct, at) }, lastReviewDate: date };
    });
    this.analytics("remember_review_answered", review.discoveryId, review.kind);
    if (correct) this.analytics("remember_review_correct", review.discoveryId, review.kind);
    this.analytics("remember_completed", review.discoveryId, review.kind);
  }

  trackReviewShown(review: DueReview): void {
    this.analytics("remember_review_shown", review.discoveryId, review.kind);
  }

  track(event: string, discoveryId: string | null): void {
    this.analytics(event, discoveryId, null);
  }
}
