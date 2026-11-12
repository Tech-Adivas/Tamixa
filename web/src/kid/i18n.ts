/**
 * App language for the kid experience — mirrors mobile `Strings.pick`: every string has English plus
 * ta / hi / te / kn / ml, English is the fallback. Changing the language re-renders the whole kid app.
 */
import { useSyncExternalStore } from "react";
import { readStored, writeStored } from "./storage";

export const SUPPORTED_LANGUAGES = ["en", "ta", "hi", "te", "kn", "ml"] as const;
export type Lang = (typeof SUPPORTED_LANGUAGES)[number];

/** Native names shown in the language picker. */
export const LANGUAGE_NAMES: Record<Lang, string> = {
  en: "English",
  ta: "தமிழ்",
  hi: "हिन्दी",
  te: "తెలుగు",
  kn: "ಕನ್ನಡ",
  ml: "മലയാളം",
};

const STORAGE_KEY = "tamixa_kid_language";

function normalize(code: string | null | undefined): Lang {
  const c = (code ?? "").toLowerCase();
  const fixed = c === "ka" ? "kn" : c; // older builds used "ka" for Kannada
  return (SUPPORTED_LANGUAGES as readonly string[]).includes(fixed) ? (fixed as Lang) : "en";
}

let current: Lang = normalize(readStored<string>(STORAGE_KEY, "en"));
const listeners = new Set<() => void>();

export function getLanguage(): Lang {
  return current;
}

export function setLanguage(code: string): void {
  const next = normalize(code);
  if (next === current) return;
  current = next;
  writeStored(STORAGE_KEY, next);
  document.documentElement.lang = next;
  listeners.forEach((l) => l());
}

function subscribe(l: () => void) {
  listeners.add(l);
  return () => listeners.delete(l);
}

/** Re-renders the caller when the language changes. Use once near the root (KidShell does). */
export function useLanguage(): Lang {
  return useSyncExternalStore(subscribe, getLanguage, getLanguage);
}

export type Translations = Partial<Record<Exclude<Lang, "en">, string>>;

/** Text in the current language; English when a translation is missing. Same contract as mobile `Strings.pick`. */
export function pick(en: string, tr: Translations = {}): string {
  return current === "en" ? en : (tr[current as Exclude<Lang, "en">] ?? en);
}

/** Localized content map from the content JSON (`{ en, ta, ... }`) → current language, English fallback. */
export function resolveText(map: Partial<Record<Lang, string>> | null | undefined): string {
  if (!map) return "";
  return map[current] ?? map.en ?? Object.values(map)[0] ?? "";
}

/** Shared labels used across features. */
export const Common = {
  back: () => pick("Back", { ta: "பின்செல்", hi: "वापस", te: "వెనక్కి", kn: "ಹಿಂದೆ", ml: "തിരികെ" }),
  close: () => pick("Close", { ta: "மூடு", hi: "बंद करो", te: "మూసివేయి", kn: "ಮುಚ್ಚು", ml: "അടയ്ക്കൂ" }),
  seeAll: () => pick("See all", { ta: "அனைத்தும்", hi: "सब देखो", te: "అన్నీ చూడు", kn: "ಎಲ್ಲಾ ನೋಡು", ml: "എല്ലാം കാണൂ" }),
  play: () => pick("Play", { ta: "விளையாடு", hi: "खेलो", te: "ఆడు", kn: "ಆಡು", ml: "കളിക്കൂ" }),
  start: () => pick("Start", { ta: "தொடங்கு", hi: "शुरू करो", te: "మొదలుపెట్టు", kn: "ಪ್ರಾರಂಭಿಸು", ml: "തുടങ്ങൂ" }),
  next: () => pick("Next", { ta: "அடுத்து", hi: "आगे", te: "తర్వాత", kn: "ಮುಂದೆ", ml: "അടുത്തത്" }),
  retry: () => pick("Try again", { ta: "மீண்டும் முயற்சி", hi: "फिर से कोशिश करो", te: "మళ్ళీ ప్రయత్నించు", kn: "ಮತ್ತೆ ಪ್ರಯತ್ನಿಸು", ml: "വീണ്ടും ശ്രമിക്കൂ" }),
  loading: () => pick("Loading…", { ta: "ஏற்றுகிறது…", hi: "लोड हो रहा है…", te: "లోడ్ అవుతోంది…", kn: "ತೆರೆಯುತ್ತಿದೆ…", ml: "ലോഡ് ചെയ്യുന്നു…" }),
  couldNotLoad: () =>
    pick("Couldn't load this. Please try again.", {
      ta: "இதை ஏற்ற முடியவில்லை. மீண்டும் முயற்சி செய்யவும்.",
      hi: "यह लोड नहीं हो सका। कृपया फिर से कोशिश करो।",
      te: "ఇది లోడ్ కాలేదు. దయచేసి మళ్ళీ ప్రయత్నించండి.",
      kn: "ಇದನ್ನು ತೆರೆಯಲು ಆಗಲಿಲ್ಲ. ದಯವಿಟ್ಟು ಮತ್ತೆ ಪ್ರಯತ್ನಿಸು.",
      ml: "ഇത് ലോഡ് ചെയ്യാനായില്ല. ദയവായി വീണ്ടും ശ്രമിക്കൂ.",
    }),
  comingSoon: () => pick("Coming soon!", { ta: "விரைவில் வருகிறது!", hi: "जल्द आ रहा है!", te: "త్వరలో వస్తోంది!", kn: "ಶೀಘ್ರದಲ್ಲೇ ಬರುತ್ತಿದೆ!", ml: "ഉടൻ വരുന്നു!" }),
  stars: () => pick("Stars", { ta: "நட்சத்திரங்கள்", hi: "सितारे", te: "నక్షత్రాలు", kn: "ನಕ್ಷತ್ರಗಳು", ml: "നക്ഷത്രങ്ങൾ" }),
  home: () => pick("Home", { ta: "முகப்பு", hi: "होम", te: "హోమ్", kn: "ಮುಖಪುಟ", ml: "ഹോം" }),
  categories: () => pick("Categories", { ta: "வகைகள்", hi: "श्रेणियाँ", te: "వర్గాలు", kn: "ವರ್ಗಗಳು", ml: "വിഭാഗങ്ങൾ" }),
  funAndLearn: () => pick("Fun & Learn", { ta: "விளையாடிக் கற்போம்", hi: "मज़ा और सीख", te: "ఆట & నేర్పు", kn: "ಆಟ ಮತ್ತು ಕಲಿಕೆ", ml: "കളിയും പഠനവും" }),
  profile: () => pick("Profile", { ta: "சுயவிவரம்", hi: "प्रोफ़ाइल", te: "ప్రొఫైల్", kn: "ಪ್ರೊಫೈಲ್", ml: "പ്രൊഫൈൽ" }),
};
