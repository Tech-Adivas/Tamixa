/**
 * App wiring for "Do You Know?" — port of mobile `DiscoveryServices.kt`: bundled content source, account profile
 * provider, narration (browser speechSynthesis) and analytics (structured log; there is no backend analytics endpoint).
 */
import { getProfile } from "../../lib/api";
import { logger } from "../../lib/logger";
import { LIFE_SKILL_CHILD_STORAGE_KEY } from "../../lib/lifeSkillPreferences";
import { createStoredStore, readStored } from "../../kid/storage";
import { EMPTY_SAVE, ageGroupForAge, languageFor, resolve, sanitizeSave, type AgeGroup, type Discovery, type DiscoveryLibrary, type DiscoverySave, type Text } from "./model";
import { DEVICE_PROFILE, DoYouKnowRepository, type DiscoveryContentSource, type DiscoveryProfile, type DiscoveryProfileProvider } from "./repository";
import { LOCAL_ZONE, ageFrom } from "./rules";

const TAG = "DoYouKnow";
export const CONTENT_URL = "/app/content/discovery-volume1.json";

/**
 * Development content provider: the bundled, clearly marked development library. Returns only published entries.
 * TODO(backend): replace with an API source returning reviewed, published discoveries (same JSON shape).
 */
export const bundledContentSource: DiscoveryContentSource = {
  async publishedLibrary(): Promise<Discovery[]> {
    const res = await fetch(CONTENT_URL, { cache: "no-cache" });
    if (!res.ok) throw new Error(`content HTTP ${res.status}`);
    const library = (await res.json()) as DiscoveryLibrary;
    if (!library || !Array.isArray(library.discoveries)) throw new Error("content malformed");
    return library.discoveries.filter((d) => d.status === "published");
  },
};

/** Persisted state: one JSON value per device, like mobile `PreferencesPort.discoveryData`. */
export const discoveryStore = createStoredStore<DiscoverySave>("do_you_know_v1", EMPTY_SAVE);
// Repair anything malformed read from storage once at start-up.
discoveryStore.set(sanitizeSave(discoveryStore.get()));

/** Last known child id + age group, so offline reloads keep the same history (ids only, no personal data). */
const lastProfileStore = createStoredStore<DiscoveryProfile | null>("do_you_know_profile", null);

/**
 * The child on this device: the one the parent last picked (shared with the life-skills screen), else the first child on
 * the account. Age comes from the child's date of birth, else 7–10 (the web has no story age-band setting).
 */
export const accountProfileProvider: DiscoveryProfileProvider = {
  async current() {
    const profile = await getProfile();
    const children = profile?.children ?? [];
    const preferredId = Number(readStored<string | number | null>(LIFE_SKILL_CHILD_STORAGE_KEY, null));
    const child = children.find((c) => c.id === preferredId) ?? children[0] ?? null;
    const age = child?.dateOfBirth ? ageFrom(child.dateOfBirth, LOCAL_ZONE.dateOf(Date.now())) : null;
    const ageGroup: AgeGroup = age != null ? ageGroupForAge(age) : "age7to10";
    return { id: child ? `child-${child.id}` : DEVICE_PROFILE, ageGroup };
  },
  lastKnown: () => {
    const p = lastProfileStore.get();
    return p && typeof p.id === "string" && (p.ageGroup === "age4to6" || p.ageGroup === "age7to10") ? p : null;
  },
  remember: (p) => {
    const prev = lastProfileStore.get();
    if (prev?.id !== p.id || prev?.ageGroup !== p.ageGroup) lastProfileStore.set(p);
  },
};

export const discoveryRepository = new DoYouKnowRepository({
  store: discoveryStore,
  source: bundledContentSource,
  profiles: accountProfileProvider,
  analytics: (event, discoveryId, extra) => logger.info(TAG, event, { discoveryId, extra }),
});

// ---------- Narration ("Tell Me!") ----------

const VOICE_LANG: Record<string, string> = { en: "en-IN", ta: "ta-IN", hi: "hi-IN", te: "te-IN", kn: "kn-IN", ml: "ml-IN" };

export function narrationSupported(): boolean {
  return typeof window !== "undefined" && "speechSynthesis" in window && typeof window.SpeechSynthesisUtterance === "function";
}

/** Speaks [text] in the app language (English when the text has no translation). Prerecorded audio can replace it later. */
export function narrate(text: Text, lang: string): void {
  if (!narrationSupported()) return;
  try {
    const synth = window.speechSynthesis;
    synth.cancel();
    const code = languageFor(text, lang);
    const u = new SpeechSynthesisUtterance(resolve(text, lang));
    u.lang = VOICE_LANG[code] ?? "en-IN";
    const voice = synth.getVoices().find((v) => v.lang.toLowerCase().startsWith(code));
    if (voice) u.voice = voice;
    u.rate = 0.92;
    synth.speak(u);
  } catch (err) {
    logger.warn(TAG, "narration failed", { err: String(err) });
  }
}

export function stopNarration(): void {
  if (!narrationSupported()) return;
  try {
    window.speechSynthesis.cancel();
  } catch (err) {
    logger.warn(TAG, "narration stop failed", { err: String(err) });
  }
}
