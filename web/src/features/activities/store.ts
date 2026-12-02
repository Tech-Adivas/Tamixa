/**
 * On-device repository for Activities (mobile `ActivitiesStore` + `ActivitiesSave`): tutorial progress, creations,
 * badges and the grown-up settings, kept as one JSON value in localStorage. Photos are NOT in this value — they live
 * in the photo store (photoStorage.ts) and creations keep only a reference.
 *
 * The pure `ActivitiesSaves` functions hold the rules (unit-tested); [activitiesStore] applies them reactively.
 */
import { createStoredStore, useStore, type StoredStore } from "../../kid/storage";
import { findActivity } from "./catalog";
import type { ActivitiesSave, ActivitiesSettings, CraftActivity, Creation, TutorialProgress, UploadPermission } from "./model";
import { UPLOAD_PERMISSIONS } from "./model";

export const MAX_CREATIONS = 500;
const STORAGE_KEY = "activities_save_v1";

export const EMPTY_SAVE: ActivitiesSave = {
  version: 1,
  progress: {},
  creations: [],
  badges: [],
  settings: { uploadPermission: "AskEveryTime", makerTipsEnabled: false },
  bonusRotation: {},
};

type Catalog = (id: string) => CraftActivity | null;

const isObj = (v: unknown): v is Record<string, unknown> => typeof v === "object" && v !== null && !Array.isArray(v);
const num = (v: unknown, d: number) => (typeof v === "number" && Number.isFinite(v) ? v : d);
const intOrNull = (v: unknown) => (typeof v === "number" && Number.isInteger(v) ? v : null);

function decodeCreation(v: unknown): Creation | null {
  if (!isObj(v) || typeof v.id !== "string" || typeof v.activityId !== "string") return null;
  const ai = ["NotRequested", "Processing", "Completed", "Failed", "Skipped"].includes(v.aiStatus as string) ? (v.aiStatus as Creation["aiStatus"]) : "NotRequested";
  const mod = ["NotChecked", "Safe", "Flagged", "Unknown", "Failed"].includes(v.moderationStatus as string) ? (v.moderationStatus as Creation["moderationStatus"]) : "NotChecked";
  return {
    id: v.id,
    activityId: v.activityId,
    completedAt: num(v.completedAt, 0),
    photoUri: typeof v.photoUri === "string" ? v.photoUri : null,
    badgeAwarded: typeof v.badgeAwarded === "string" ? v.badgeAwarded : null,
    observations: Array.isArray(v.observations)
      ? v.observations.filter((o): o is { feature: string; confidence: number } => isObj(o) && typeof o.feature === "string" && typeof o.confidence === "number")
      : [],
    makerTipShown: intOrNull(v.makerTipShown),
    bonusIdeaShown: intOrNull(v.bonusIdeaShown),
    // A run cut short by the page closing is not still "looking".
    aiStatus: ai === "Processing" ? "Failed" : ai,
    moderationStatus: mod,
    photoLooksUnrelated: v.photoLooksUnrelated === true,
  };
}

export const ActivitiesSaves = {
  /** Reads a save; anything broken is dropped instead of crashing, unknown activities are ignored. */
  decode(raw: unknown, catalog: Catalog = findActivity): ActivitiesSave {
    if (!isObj(raw)) return EMPTY_SAVE;
    const progress: Record<string, TutorialProgress> = {};
    if (isObj(raw.progress)) {
      for (const [id, p] of Object.entries(raw.progress)) {
        const steps = catalog(id)?.steps.length;
        if (!steps || !isObj(p)) continue;
        progress[id] = {
          activityId: id,
          currentStep: Math.min(Math.max(Math.trunc(num(p.currentStep, 0)), 0), Math.max(steps - 1, 0)),
          startedAt: num(p.startedAt, 0),
          lastOpenedAt: num(p.lastOpenedAt, 0),
          completed: p.completed === true,
        };
      }
    }
    const seen = new Set<string>();
    const creations = (Array.isArray(raw.creations) ? raw.creations : [])
      .map(decodeCreation)
      .filter((c): c is Creation => c !== null && !seen.has(c.id) && (seen.add(c.id), true))
      .slice(0, MAX_CREATIONS);
    const s = isObj(raw.settings) ? raw.settings : {};
    const settings: ActivitiesSettings = {
      uploadPermission: UPLOAD_PERMISSIONS.includes(s.uploadPermission as UploadPermission) ? (s.uploadPermission as UploadPermission) : "AskEveryTime",
      makerTipsEnabled: s.makerTipsEnabled === true,
    };
    const bonusRotation: Record<string, number> = {};
    if (isObj(raw.bonusRotation)) for (const [k, v] of Object.entries(raw.bonusRotation)) if (typeof v === "number") bonusRotation[k] = v;
    return {
      version: 1,
      progress,
      creations,
      badges: Array.isArray(raw.badges) ? [...new Set(raw.badges.filter((b): b is string => typeof b === "string"))] : [],
      settings,
      bonusRotation,
    };
  },

  /** The most recently opened unfinished craft, for "Continue Creating". */
  inProgress(save: ActivitiesSave): TutorialProgress | null {
    let best: TutorialProgress | null = null;
    for (const p of Object.values(save.progress)) if (!p.completed && (!best || p.lastOpenedAt > best.lastOpenedAt)) best = p;
    return best;
  },

  creation: (save: ActivitiesSave, id: string) => save.creations.find((c) => c.id === id) ?? null,

  /** Opens the tutorial: resumes an unfinished run at its exact step, otherwise starts at step 1. */
  startOrResume(save: ActivitiesSave, activityId: string, now: number): ActivitiesSave {
    const existing = save.progress[activityId];
    const progress: TutorialProgress =
      existing && !existing.completed ? { ...existing, lastOpenedAt: now } : { activityId, currentStep: 0, startedAt: now, lastOpenedAt: now, completed: false };
    return { ...save, progress: { ...save.progress, [activityId]: progress } };
  },

  /** Records the step on screen, so leaving the page resumes exactly here. */
  setStep(save: ActivitiesSave, activityId: string, step: number, now: number, catalog: Catalog = findActivity): ActivitiesSave {
    const count = catalog(activityId)?.steps.length;
    const p = save.progress[activityId];
    if (!count || !p) return save;
    return { ...save, progress: { ...save.progress, [activityId]: { ...p, currentStep: Math.min(Math.max(step, 0), count - 1), lastOpenedAt: now } } };
  },

  /** The child finished the last step: the craft is saved to My Creations right away, with its badge. */
  complete(save: ActivitiesSave, activityId: string, now: number, newId: string, catalog: Catalog = findActivity): { save: ActivitiesSave; creation: Creation | null } {
    const activity = catalog(activityId);
    if (!activity) return { save, creation: null };
    const made = save.creations.filter((c) => c.activityId === activityId).length;
    const rotation = save.bonusRotation[activityId] ?? 0;
    const creation: Creation = {
      id: newId,
      activityId,
      completedAt: now,
      photoUri: null,
      badgeAwarded: activity.badge.id,
      observations: [],
      bonusIdeaShown: activity.bonusIdeas.length > 0 ? rotation % activity.bonusIdeas.length : null,
      makerTipShown: save.settings.makerTipsEnabled && activity.makerTips.length > 0 ? made % activity.makerTips.length : null,
      aiStatus: "NotRequested",
      moderationStatus: "NotChecked",
      photoLooksUnrelated: false,
    };
    const prev = save.progress[activityId];
    const progress: TutorialProgress = prev
      ? { ...prev, completed: true, lastOpenedAt: now }
      : { activityId, currentStep: activity.steps.length - 1, startedAt: now, lastOpenedAt: now, completed: true };
    return {
      creation,
      save: {
        ...save,
        progress: { ...save.progress, [activityId]: progress },
        creations: [creation, ...save.creations].slice(0, MAX_CREATIONS),
        badges: save.badges.includes(activity.badge.id) ? save.badges : [...save.badges, activity.badge.id],
        bonusRotation: { ...save.bonusRotation, [activityId]: rotation + 1 },
      },
    };
  },

  updateCreation(save: ActivitiesSave, id: string, change: (c: Creation) => Creation): ActivitiesSave {
    return { ...save, creations: save.creations.map((c) => (c.id === id ? change(c) : c)) };
  },

  deleteCreation: (save: ActivitiesSave, id: string): ActivitiesSave => ({ ...save, creations: save.creations.filter((c) => c.id !== id) }),

  /** Grown-up control: forget every photo (creations and badges stay). */
  clearAllPhotos: (save: ActivitiesSave): ActivitiesSave => ({
    ...save,
    creations: save.creations.map((c) => ({ ...c, photoUri: null, observations: [], aiStatus: "NotRequested", moderationStatus: "NotChecked", photoLooksUnrelated: false })),
  }),

  setUploadPermission: (save: ActivitiesSave, permission: UploadPermission): ActivitiesSave => ({ ...save, settings: { ...save.settings, uploadPermission: permission } }),
  setMakerTipsEnabled: (save: ActivitiesSave, enabled: boolean): ActivitiesSave => ({ ...save, settings: { ...save.settings, makerTipsEnabled: enabled } }),
};

// ---------- Reactive store ----------

let store: StoredStore<ActivitiesSave> | null = null;

/** The device's Activities save (created and sanitised on first use). */
export function activitiesStore(): StoredStore<ActivitiesSave> {
  if (!store) {
    store = createStoredStore<ActivitiesSave>(STORAGE_KEY, EMPTY_SAVE);
    store.set((raw) => ActivitiesSaves.decode(raw));
  }
  return store;
}

export function useActivitiesSave(): ActivitiesSave {
  return useStore(activitiesStore());
}

export function updateSave(change: (s: ActivitiesSave) => ActivitiesSave): ActivitiesSave {
  activitiesStore().set(change);
  return activitiesStore().get();
}

/** Random 16-char id, like mobile. */
export function newCreationId(): string {
  const chars = "abcdefghijklmnopqrstuvwxyz0123456789";
  const bytes = new Uint8Array(16);
  if (typeof crypto !== "undefined" && crypto.getRandomValues) crypto.getRandomValues(bytes);
  else for (let i = 0; i < 16; i++) bytes[i] = Math.floor(Math.random() * 256);
  return Array.from(bytes, (b) => chars[b % 36]).join("");
}
