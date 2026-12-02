/**
 * Photo noticing rules and outcome (mobile `CraftNoticing.kt` + `NoticingOutcome` / `UploadPermissionPolicy` /
 * `MockCraftObservationService` from `CraftPhotoPipeline.kt`). AI is an optional extra: nothing here blocks completion.
 */
import type { Lang } from "../../kid/i18n";
import type { CraftActivity, CraftObservation, Creation, LText, UploadPermission } from "./model";
import { resolveL } from "./model";

/** What the noticing model may return: how likely the photo shows this craft, and visible details only. */
export interface CraftObservationResult {
  relatedConfidence: number;
  observations: CraftObservation[];
}

export type PhotoRelation = "Related" | "Unsure" | "PossiblyUnrelated";

export const CraftNoticingRules = {
  RELATED_AT: 0.7,
  UNRELATED_BELOW: 0.25,
  MAX_OBSERVATIONS: 2,
  /** Observations below this are not trustworthy enough to say to a child. */
  MIN_OBSERVATION_CONFIDENCE: 0.6,

  relation(confidence: number): PhotoRelation {
    if (confidence >= CraftNoticingRules.RELATED_AT) return "Related";
    if (confidence >= CraftNoticingRules.UNRELATED_BELOW) return "Unsure";
    return "PossiblyUnrelated";
  },

  /** When uncertain, accept: only a clearly low confidence asks the child for another photo. */
  acceptAsCraft: (confidence: number) => CraftNoticingRules.relation(confidence) !== "PossiblyUnrelated",

  /** At most two trustworthy, visible-only observations, most confident first. Empty means "What a creation!". */
  safeObservations(observations: CraftObservation[]): CraftObservation[] {
    const seen = new Set<string>();
    return observations
      .map((o) => ({ ...o, feature: o.feature.trim().replace(/[.!]+$/, "") }))
      .filter((o) => o.confidence >= CraftNoticingRules.MIN_OBSERVATION_CONFIDENCE && o.feature.length >= 3 && o.feature.length <= 80)
      .filter((o) => {
        const f = o.feature.toLowerCase();
        return !BLOCKED.some((b) => f.includes(b));
      })
      .filter((o) => {
        const k = o.feature.toLowerCase();
        if (seen.has(k)) return false;
        seen.add(k);
        return true;
      })
      .sort((a, b) => b.confidence - a.confidence)
      .slice(0, CraftNoticingRules.MAX_OBSERVATIONS);
  },
};

/**
 * Judging, comparing or person-describing language. An observation containing any of these is dropped, so even a
 * misbehaving model cannot grade the child or describe them instead of their craft.
 */
const BLOCKED = [
  "score", "grade", "accura", "percent", "%", "wrong", "bad", "fail", "poor", "incorrect", "mistake",
  "better", "worse", "perfect", "best", "worst", "messy", "ugly", "sloppy", "neat",
  "hard work", "worked", "effort", "talent", "skill", "clever", "smart", "proud", "happy", "sad",
  "face", "person", "child", "kid", "boy", "girl", "hand", "finger", "skin", "selfie", "people",
];

/** What the child sees after showing a photo. Derived from the saved creation, so it survives a reload. */
export type NoticingOutcome =
  | { kind: "Noticed"; observations: CraftObservation[] }
  | { kind: "LooksUnrelated" }
  | { kind: "SavedWithoutLooking" }
  | { kind: "ThanksForSharing" }
  | { kind: "CouldNotLook" }
  | { kind: "Looking" };

export function noticingOutcomeFrom(c: Creation): NoticingOutcome {
  if (c.moderationStatus === "Flagged") return { kind: "ThanksForSharing" };
  if (c.aiStatus === "Processing") return { kind: "Looking" };
  if (c.aiStatus === "Failed") return { kind: "CouldNotLook" };
  if (c.aiStatus === "Skipped" || c.aiStatus === "NotRequested") return { kind: "SavedWithoutLooking" };
  if (c.moderationStatus !== "Safe") return { kind: "ThanksForSharing" };
  if (c.photoLooksUnrelated) return { kind: "LooksUnrelated" };
  return { kind: "Noticed", observations: c.observations };
}

export type UploadDecision = "Upload" | "AskParent" | "NotAllowed";

/**
 * Today: the grown-up's Activities setting decides.
 * TODO(consent): when account-level verifiable parental consent exists, require it here as well (same as mobile).
 */
export function decideUpload(permission: UploadPermission): UploadDecision {
  switch (permission) {
    case "Never":
      return "NotAllowed";
    case "AskEveryTime":
      return "AskParent";
    case "Always":
      return "Upload";
  }
}

// ---------- Development noticing (same as mobile MockCraftObservationService) ----------

const tx = (en: string, o: Omit<LText, "en">): LText => ({ en, ...o });

/** Two authored sample details per craft. TODO(backend): replace with the vision model call (same TODO as mobile). */
const SAMPLES: Record<string, Array<[LText, number]>> = {
  "jumping-frog": [
    [tx("two big green back legs", { ta: "இரண்டு பெரிய பச்சைப் பின்னங்கால்கள்", hi: "दो बड़े हरे पिछले पैर", te: "రెండు పెద్ద ఆకుపచ్చ వెనక కాళ్ళు", kn: "ಎರಡು ದೊಡ್ಡ ಹಸಿರು ಹಿಂಗಾಲುಗಳು", ml: "രണ്ട് വലിയ പച്ച പിൻകാലുകൾ" }), 0.95],
    [tx("orange spots on the body", { ta: "உடலில் ஆரஞ்சுப் புள்ளிகள்", hi: "शरीर पर नारंगी धब्बे", te: "శరీరం మీద నారింజ మచ్చలు", kn: "ದೇಹದ ಮೇಲೆ ಕಿತ್ತಳೆ ಚುಕ್ಕೆಗಳು", ml: "ശരീരത്തിൽ ഓറഞ്ച് പുള്ളികൾ" }), 0.91],
  ],
  "paper-butterfly": [
    [tx("two wide colourful wings", { ta: "இரண்டு அகலமான வண்ண இறக்கைகள்", hi: "दो चौड़े रंगीन पंख", te: "రెండు వెడల్పైన రంగురంగుల రెక్కలు", kn: "ಎರಡು ಅಗಲವಾದ ಬಣ್ಣಬಣ್ಣದ ರೆಕ್ಕೆಗಳು", ml: "രണ്ട് വീതിയുള്ള വർണ്ണച്ചിറകുകൾ" }), 0.93],
    [tx("a body down the middle", { ta: "நடுவில் ஒரு உடல்", hi: "बीच में एक शरीर", te: "మధ్యలో ఒక శరీరం", kn: "ಮಧ್ಯದಲ್ಲಿ ಒಂದು ದೇಹ", ml: "നടുവിലൂടെ ഒരു ശരീരം" }), 0.88],
  ],
  "paper-rocket": [
    [tx("a pointed top", { ta: "கூர்மையான மேல் முனை", hi: "एक नुकीला सिरा", te: "మొనదేలిన పైభాగం", kn: "ಒಂದು ಚೂಪಾದ ತುದಿ", ml: "ഒരു കൂർത്ത മുകൾഭാഗം" }), 0.94],
    [tx("three fins at the bottom", { ta: "அடியில் மூன்று துடுப்புகள்", hi: "नीचे तीन पंख", te: "కింద మూడు రెక్కలు", kn: "ಕೆಳಗೆ ಮೂರು ರೆಕ್ಕೆಗಳು", ml: "താഴെ മൂന്ന് ചിറകുകൾ" }), 0.9],
  ],
  "torn-paper-rainbow": [
    [tx("curvy bands of colour", { ta: "வளைந்த வண்ணப் பட்டைகள்", hi: "रंगों की घुमावदार पट्टियाँ", te: "వంపులు తిరిగిన రంగుల పట్టీలు", kn: "ಬಾಗಿದ ಬಣ್ಣದ ಪಟ್ಟೆಗಳು", ml: "വളഞ്ഞ നിറപ്പട്ടകൾ" }), 0.92],
    [tx("lots of torn paper pieces", { ta: "நிறைய கிழித்த காகிதத் துண்டுகள்", hi: "फटे कागज़ के ढेर सारे टुकड़े", te: "చాలా చింపిన కాగితపు ముక్కలు", kn: "ಹರಿದ ಕಾಗದದ ತುಂಬಾ ಚೂರುಗಳು", ml: "ഒരുപാട് കീറിയ കടലാസ് കഷണങ്ങൾ" }), 0.9],
  ],
  "woven-sea-turtle": [
    [tx("woven strips on the shell", { ta: "ஓட்டில் பின்னிய பட்டைகள்", hi: "खोल पर बुनी हुई पट्टियाँ", te: "చిప్ప మీద అల్లిన పట్టీలు", kn: "ಚಿಪ್ಪಿನ ಮೇಲೆ ನೇಯ್ದ ಪಟ್ಟಿಗಳು", ml: "തോടിൽ നെയ്ത നാടകൾ" }), 0.93],
    [tx("four little flippers", { ta: "நான்கு சின்னத் துடுப்புக் கால்கள்", hi: "चार छोटे फ़्लिपर", te: "నాలుగు చిన్న ఈత కాళ్ళు", kn: "ನಾಲ್ಕು ಪುಟ್ಟ ಈಜುರೆಕ್ಕೆಗಳು", ml: "നാല് കുഞ്ഞു തുഴക്കാലുകൾ" }), 0.87],
  ],
  "cardboard-robot": [
    [tx("a big box body", { ta: "ஒரு பெரிய பெட்டி உடல்", hi: "एक बड़ा डिब्बे जैसा शरीर", te: "ఒక పెద్ద పెట్టె శరీరం", kn: "ದೊಡ್ಡ ಪೆಟ್ಟಿಗೆಯ ದೇಹ", ml: "ഒരു വലിയ പെട്ടി ശരീരം" }), 0.92],
    [tx("round button eyes", { ta: "வட்டமான பொத்தான் கண்கள்", hi: "गोल बटन जैसी आँखें", te: "గుండ్రని బొత్తం కళ్ళు", kn: "ದುಂಡಗಿನ ಗುಂಡಿ ಕಣ್ಣುಗಳು", ml: "ഉരുണ്ട ബട്ടൺ കണ്ണുകൾ" }), 0.86],
  ],
};

/** Mock observation service: a short pause and the authored samples in the app language. */
export async function mockAnalyzeCreation(activity: CraftActivity, lang: Lang, thinkingMs = 1_200): Promise<CraftObservationResult> {
  await new Promise((r) => setTimeout(r, thinkingMs));
  const samples = SAMPLES[activity.id] ?? [];
  return { relatedConfidence: 0.88, observations: samples.map(([f, c]) => ({ feature: resolveL(f, lang), confidence: c })) };
}
