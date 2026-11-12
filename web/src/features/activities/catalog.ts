/**
 * The launch activities — web port of mobile `ActivityCatalog.kt` (same ids, text, scenes and order).
 * Generated mechanically from the Kotlin source, then reviewed; keep both in sync. To add an activity, append it to
 * [ALL] (any category) with a scene per step. All text is an [LText] in every app language; English is the fallback.
 */
import {
  ActivityCategory,
  ActivityDifficulty,
  AdultHelp,
  type ActivityBadge,
  type ActivitySafety,
  type AgeBand,
  type CraftActivity,
  type CraftMaterial,
  type CraftScene,
  type GuideMark,
  type LText,
  type P,
  type SceneShape,
  type TutorialStep,
} from "./model";

// ---------- Media registry (mobile ActivityMediaRegistry) ----------

/**
 * Central map from activity data to bundled media. No clips or art are bundled yet (same as mobile): tutorials use the
 * animated scenes and cards show the activity emoji on its tint.
 */
export const ActivityMediaRegistry = {
  clipName: (activityId: string, stepNumber: number) => `activity_${activityId.replace(/-/g, "_")}_step_${String(stepNumber).padStart(2, "0")}`,
  thumbnailKey: (activityId: string) => `activity_${activityId.replace(/-/g, "_")}_thumb`,
  heroKey: (activityId: string) => `activity_${activityId.replace(/-/g, "_")}_hero`,
  /** URL of the step's video, or null to use the animated scene. */
  videoPath: (clip: string): string | null => (BUNDLED_CLIPS.has(clip) ? `/app/activities/${clip}.mp4` : null),
  /** URL of bundled art for an image key, or null. */
  image: (key: string): string | null => IMAGES[key] ?? null,
};
const BUNDLED_CLIPS = new Set<string>();
const IMAGES: Record<string, string> = {};

// ---------- Authoring helpers ----------

const GREEN = 0xff6cc56b;
const GREEN_DARK = 0xff3e9a47;
const ORANGE = 0xffff9f43;
const RED = 0xffff6b6b;
const YELLOW = 0xffffd43b;
const BLUE = 0xff4dabf7;
const PURPLE = 0xff9775fa;
const PURPLE_DARK = 0xff5f3dc4;
const PINK = 0xfff783ac;
const WHITE = 0xffffffff;
const INK = 0xff1e1b4b;
const GREY = 0xffadb5bd;
const CARDBOARD = 0xffd4a373;
const CARDBOARD_DARK = 0xffb07d4f;

type Tr = Omit<LText, "en">;

/** `t(en, ta?, {hi, te, kn, ml})` or `t(en, {ta, hi, ...})` — mirrors the Kotlin helper's positional/named args. */
function t(en: string, a?: string | Tr, b?: Tr): LText {
  const rest: Tr = typeof a === "string" ? { ta: a, ...b } : { ...a };
  return { en, ...rest };
}

function age(min: number, max: number): AgeBand {
  return { min, max };
}

function safety(o: Partial<ActivitySafety> = {}): ActivitySafety {
  return { scissors: false, glue: false, adultHelp: AdultHelp.None, ...o };
}

function material(id: string, item: LText, pictureIcon: string, o: { optional?: boolean; substitutes?: LText[] } = {}): CraftMaterial {
  return { id, item, pictureIcon, optional: o.optional ?? false, substitutes: o.substitutes ?? [] };
}

function badge(id: string, title: LText, icon: string): ActivityBadge {
  return { id, title, icon };
}

function activity(a: Omit<CraftActivity, "easyPick"> & { easyPick?: boolean }): CraftActivity {
  return { ...a, easyPick: a.easyPick ?? a.difficulty === ActivityDifficulty.Easy };
}

function step(activityId: string, number: number, voice: LText, text: LText, scene: CraftScene): TutorialStep {
  return {
    id: `${activityId}-${number}`,
    clip: ActivityMediaRegistry.clipName(activityId, number),
    voiceLine: voice,
    textInstruction: text,
    scene,
    optionalDurationMs: 4_800,
  };
}

type ScenePart = SceneShape | GuideMark | ScenePart[];

/** Shapes and guide marks in any order; nested lists are flattened (Kotlin's `list + list` / `scene(shapes, guides)`). */
function scene(...parts: ScenePart[]): CraftScene {
  const flat: (SceneShape | GuideMark)[] = [];
  const add = (p: ScenePart) => (Array.isArray(p) ? p.forEach(add) : flat.push(p));
  parts.forEach(add);
  return {
    shapes: flat.filter((p): p is SceneShape => !("kind" in p)),
    guides: flat.filter((p): p is GuideMark => "kind" in p),
  };
}

function pts(...v: number[]): P[] {
  const out: P[] = [];
  for (let i = 0; i + 1 < v.length; i += 2) out.push({ x: v[i], y: v[i + 1] });
  return out;
}
const rect = (x1: number, y1: number, x2: number, y2: number) => pts(x1, y1, x2, y1, x2, y2, x1, y2);
const shift = (points: P[], dx: number, dy: number) => points.map((p) => ({ x: p.x + dx, y: p.y + dy }));

function shape(color: number, points: P[], o: { to?: P[]; appears?: boolean } = {}): SceneShape {
  return { points, color, to: o.to ?? null, oval: false, appears: o.appears ?? false, outline: true };
}

function oval(color: number, x1: number, y1: number, x2: number, y2: number, o: { to?: P[]; appears?: boolean } = {}): SceneShape {
  return { points: pts(x1, y1, x2, y2), color, to: o.to ?? null, oval: true, appears: o.appears ?? false, outline: true };
}

/** Kotlin `shape.copy(...)`. */
const cp = (s: SceneShape, changes: Partial<SceneShape>): SceneShape => ({ ...s, ...changes });

/** Upper half-ring (a rainbow band) centred on (cx, cy). */
function arcBand(cx: number, cy: number, outer: number, inner: number, color: number, appears = false): SceneShape {
  const segments = 18;
  const outerPts: P[] = [];
  const innerPts: P[] = [];
  for (let i = 0; i <= segments; i++) {
    const a = Math.PI + (Math.PI * i) / segments;
    outerPts.push({ x: cx + outer * Math.cos(a), y: cy + outer * Math.sin(a) });
  }
  for (let i = segments; i >= 0; i--) {
    const a = Math.PI + (Math.PI * i) / segments;
    innerPts.push({ x: cx + inner * Math.cos(a), y: cy + inner * Math.sin(a) });
  }
  return { points: [...outerPts, ...innerPts], color, to: null, oval: false, appears, outline: true };
}

const fold = (x1: number, y1: number, x2: number, y2: number): GuideMark => ({ kind: "fold", from: { x: x1, y: y1 }, to: { x: x2, y: y2 } });
const arrow = (x1: number, y1: number, x2: number, y2: number, bend = 0.25): GuideMark => ({ kind: "arrow", from: { x: x1, y: y1 }, to: { x: x2, y: y2 }, bend });
const hand = (x1: number, y1: number, x2: number, y2: number): GuideMark => ({ kind: "hand", from: { x: x1, y: y1 }, to: { x: x2, y: y2 } });
const glow = (x: number, y: number, r: number): GuideMark => ({ kind: "highlight", center: { x, y }, radius: r });
const sparkle = (x: number, y: number): GuideMark => ({ kind: "sparkle", at: { x, y } });

// ---------- Jumping Paper Frog ----------

function jumpingFrog(): CraftActivity {
  const id = "jumping-frog";
  let n = 0;
  const s = (voice: LText, text: LText, sc: CraftScene) => step(id, ++n, voice, text, sc);
  return activity(
    {
      id: id,
      title: t("Jumping Paper Frog", "தாவும் காகிதத் தவளை", { hi: "कूदने वाला कागज़ का मेंढक", te: "దూకే కాగితపు కప్ప", kn: "ನೆಗೆಯುವ ಕಾಗದದ ಕಪ್ಪೆ", ml: "ചാടുന്ന കടലാസ് തവള" }),
      icon: "🐸",
      category: ActivityCategory.PaperCrafts,
      ageBand: age(6, 10),
      durationMin: 15,
      difficulty: ActivityDifficulty.Easy,
      thumbnail: ActivityMediaRegistry.thumbnailKey(id),
      heroImage: ActivityMediaRegistry.heroKey(id),
      tagline: t("Fold a frog that really jumps!", "உண்மையாகவே தாவும் தவளையை மடி!", { hi: "ऐसा मेंढक मोड़ो जो सच में कूदे!", te: "నిజంగా దూకే కప్పను మడతపెట్టు!", kn: "ನಿಜವಾಗಿ ನೆಗೆಯುವ ಕಪ್ಪೆಯನ್ನು ಮಡಚು!", ml: "ശരിക്കും ചാടുന്ന ഒരു തവളയെ മടക്കിയുണ്ടാക്കൂ!" }),
      skills: [t("Folding", "மடித்தல்", { hi: "मोड़ना", te: "మడతపెట్టడం", kn: "ಮಡಚುವುದು", ml: "മടക്കൽ" }), t("Fine motor", "விரல் திறன்", { hi: "उंगलियों का कौशल", te: "వేళ్ళ నైపుణ్యం", kn: "ಕೈಬೆರಳ ಚಲನೆ", ml: "വിരൽ വഴക്കം" }), t("Following steps", "படிகளைப் பின்பற்றுதல்", { hi: "कदमों का पालन करना", te: "అడుగులు పాటించడం", kn: "ಹಂತಗಳನ್ನು ಅನುಸರಿಸುವುದು", ml: "പടികൾ പിന്തുടരൽ" })],
      safety: safety({ adultHelp: AdultHelp.Recommended }),
      materials: [
        material("green-paper", t("Green paper", "பச்சைக் காகிதம்", { hi: "हरा कागज़", te: "ఆకుపచ్చ కాగితం", kn: "ಹಸಿರು ಕಾಗದ", ml: "പച്ച കടലാസ്" }), "📄", { substitutes: [t("White paper", { ta: "வெள்ளைக் காகிதம்", hi: "सफ़ेद कागज़", te: "తెల్ల కాగితం", kn: "ಬಿಳಿ ಕಾಗದ", ml: "വെള്ള കടലാസ്" }), t("Newspaper", { ta: "செய்தித்தாள்", hi: "अख़बार", te: "వార్తాపత్రిక", kn: "ದಿನಪತ್ರಿಕೆ", ml: "പത്രക്കടലാസ്" }), t("Any coloured paper", { ta: "ஏதாவது வண்ணக் காகிதம்", hi: "कोई भी रंगीन कागज़", te: "ఏదైనా రంగు కాగితం", kn: "ಯಾವುದೇ ಬಣ್ಣದ ಕಾಗದ", ml: "ഏതെങ്കിലും നിറമുള്ള കടലാസ്" })] }),
        material("marker", t("Marker", "மார்க்கர்", { hi: "मार्कर", te: "మార్కర్", kn: "ಮಾರ್ಕರ್", ml: "മാർക്കർ" }), "🖍️", { substitutes: [t("Crayon", { ta: "கிரேயான்", hi: "क्रेयॉन", te: "క్రేయాన్", kn: "ಬಳಪ", ml: "ക്രയോൺ" }), t("Sketch pen", { ta: "ஸ்கெட்ச் பேனா", hi: "स्केच पेन", te: "స్కెచ్ పెన్", kn: "ಸ್ಕೆಚ್ ಪೆನ್", ml: "സ്കെച്ച് പേന" })] }),
        material("googly-eyes", t("Googly eyes", "அசையும் கண்கள்", { hi: "गुगली आँखें", te: "కదిలే బొమ్మ కళ్ళు", kn: "ಗೂಗ್ಲಿ ಕಣ್ಣುಗಳು", ml: "ഇളകുന്ന കണ്ണുകൾ" }), "👀", { optional: true, substitutes: [t("Draw the eyes", { ta: "கண்களை வரையுங்கள்", hi: "आँखें बनाओ", te: "కళ్ళు గీయి", kn: "ಕಣ್ಣುಗಳನ್ನು ಬರೆ", ml: "കണ്ണുകൾ വരയ്ക്കൂ" }), t("Paper circles", { ta: "காகித வட்டங்கள்", hi: "कागज़ के गोले", te: "కాగితపు వృత్తాలు", kn: "ಕಾಗದದ ವೃತ್ತಗಳು", ml: "കടലാസ് വട്ടങ്ങൾ" })] }),
      ],
      steps: [
        s(
          t("Get a square piece of green paper.", { ta: "ஒரு சதுரமான பச்சைக் காகிதத்தை எடுங்கள்.", hi: "हरे कागज़ का एक चौकोर टुकड़ा लो।", te: "ఆకుపచ్చ కాగితం చతురస్ర ముక్క తీసుకో.", kn: "ಹಸಿರು ಕಾಗದದ ಒಂದು ಚೌಕ ತುಂಡು ತೆಗೆದುಕೋ.", ml: "ഒരു ചതുരത്തിലുള്ള പച്ച കടലാസ് എടുക്കൂ." }),
          t("Start with a square of paper.", { ta: "ஒரு சதுரக் காகிதத்துடன் தொடங்குங்கள்.", hi: "कागज़ के एक चौकोर टुकड़े से शुरू करो।", te: "చతురస్ర కాగితంతో మొదలుపెట్టు.", kn: "ಒಂದು ಚೌಕ ಕಾಗದದಿಂದ ಶುರುಮಾಡು.", ml: "ഒരു ചതുരക്കടലാസിൽ നിന്ന് തുടങ്ങൂ." }),
          scene(shape(GREEN, rect(0.35, 0.35, 0.65, 0.65), { to: rect(0.2, 0.2, 0.8, 0.8) }), glow(0.5, 0.5, 0.38)),
        ),
        s(
          t("Fold the paper corner to corner.", { ta: "காகிதத்தை ஒரு மூலையிலிருந்து எதிர் மூலைக்கு மடியுங்கள்.", hi: "कागज़ को एक कोने से दूसरे कोने तक मोड़ो।", te: "కాగితాన్ని ఒక మూల నుండి ఎదురు మూలకు మడతపెట్టు.", kn: "ಕಾಗದವನ್ನು ಮೂಲೆಯಿಂದ ಮೂಲೆಗೆ ಮಡಚು.", ml: "കടലാസ് ഒരു മൂലയിൽ നിന്ന് എതിർമൂലയിലേക്ക് മടക്കൂ." }),
          t("Match the corners and make a triangle.", { ta: "மூலைகளைச் சேர்த்து ஒரு முக்கோணம் செய்யுங்கள்.", hi: "कोनों को मिलाओ और एक त्रिकोण बनाओ।", te: "మూలలను కలిపి త్రిభుజం చెయ్యి.", kn: "ಮೂಲೆಗಳನ್ನು ಸೇರಿಸಿ ತ್ರಿಕೋನ ಮಾಡು.", ml: "മൂലകൾ ചേർത്തുവെച്ച് ഒരു ത്രികോണം ഉണ്ടാക്കൂ." }),
          scene(
            shape(GREEN, pts(0.8, 0.2, 0.8, 0.8, 0.2, 0.8)),
            shape(GREEN_DARK, pts(0.2, 0.2, 0.8, 0.2, 0.2, 0.8), { to: pts(0.8, 0.8, 0.8, 0.2, 0.2, 0.8) }),
            fold(0.8, 0.2, 0.2, 0.8),
            arrow(0.3, 0.3, 0.68, 0.68),
            hand(0.25, 0.25, 0.72, 0.72),
          ),
        ),
        s(
          t("Fold both side corners down to the bottom point.", { ta: "இரண்டு பக்க மூலைகளையும் கீழ் முனை வரை மடியுங்கள்.", hi: "दोनों किनारे के कोनों को नीचे की नोक तक मोड़ो।", te: "రెండు పక్క మూలలనూ కింది కొనకు మడతపెట్టు.", kn: "ಎರಡೂ ಪಕ್ಕದ ಮೂಲೆಗಳನ್ನು ಕೆಳಗಿನ ತುದಿಗೆ ಮಡಚು.", ml: "രണ്ട് വശത്തെ മൂലകളും താഴത്തെ മുനയിലേക്ക് മടക്കൂ." }),
          t("Bring each side corner down to the tip.", { ta: "ஒவ்வொரு பக்க மூலையையும் கீழே முனைக்குக் கொண்டு வாருங்கள்.", hi: "हर किनारे के कोने को नीचे नोक तक लाओ।", te: "ప్రతి పక్క మూలనూ కొన దాకా కిందకు తీసుకురా.", kn: "ಪ್ರತಿ ಪಕ್ಕದ ಮೂಲೆಯನ್ನು ತುದಿಗೆ ತಂದು ಮಡಚು.", ml: "ഓരോ വശത്തെ മൂലയും മുനയിലേക്ക് കൊണ്ടുവരൂ." }),
          scene(
            shape(GREEN, pts(0.15, 0.3, 0.85, 0.3, 0.5, 0.65)),
            shape(GREEN_DARK, pts(0.15, 0.3, 0.5, 0.3, 0.33, 0.48), { to: pts(0.5, 0.65, 0.5, 0.3, 0.33, 0.48) }),
            shape(GREEN_DARK, pts(0.85, 0.3, 0.5, 0.3, 0.67, 0.48), { to: pts(0.5, 0.65, 0.5, 0.3, 0.67, 0.48) }),
            fold(0.5, 0.3, 0.33, 0.48),
            fold(0.5, 0.3, 0.67, 0.48),
            arrow(0.18, 0.33, 0.46, 0.62, -0.3),
            arrow(0.82, 0.33, 0.54, 0.62, 0.3),
            hand(0.15, 0.3, 0.48, 0.64),
          ),
        ),
        s(
          t("Fold the bottom half up to make the body.", { ta: "உடல் செய்ய கீழ்ப் பாதியை மேலே மடியுங்கள்.", hi: "शरीर बनाने के लिए नीचे का आधा हिस्सा ऊपर मोड़ो।", te: "శరీరం కోసం కింది సగాన్ని పైకి మడతపెట్టు.", kn: "ದೇಹ ಮಾಡಲು ಕೆಳಗಿನ ಅರ್ಧವನ್ನು ಮೇಲಕ್ಕೆ ಮಡಚು.", ml: "ശരീരം ഉണ്ടാക്കാൻ താഴത്തെ പകുതി മുകളിലേക്ക് മടക്കൂ." }),
          t("Fold the bottom point up to the top.", { ta: "கீழ் முனையை மேலே வரை மடியுங்கள்.", hi: "नीचे की नोक को ऊपर तक मोड़ो।", te: "కింది కొనను పైదాకా మడతపెట్టు.", kn: "ಕೆಳಗಿನ ತುದಿಯನ್ನು ಮೇಲಕ್ಕೆ ಮಡಚು.", ml: "താഴത്തെ മുന മുകളിലേക്ക് മടക്കൂ." }),
          scene(
            shape(GREEN, pts(0.3, 0.5, 0.5, 0.25, 0.7, 0.5)),
            shape(GREEN_DARK, pts(0.3, 0.5, 0.7, 0.5, 0.5, 0.75), { to: pts(0.3, 0.5, 0.7, 0.5, 0.5, 0.27) }),
            fold(0.24, 0.5, 0.76, 0.5),
            arrow(0.5, 0.72, 0.5, 0.32, 0.35),
            hand(0.5, 0.76, 0.5, 0.3),
          ),
        ),
        s(
          t("Fold the bottom corners outward.", { ta: "கீழ் மூலைகளை வெளிப்புறமாக மடியுங்கள்.", hi: "नीचे के कोनों को बाहर की ओर मोड़ो।", te: "కింది మూలలను బయటకు మడతపెట్టు.", kn: "ಕೆಳಗಿನ ಮೂಲೆಗಳನ್ನು ಹೊರಕ್ಕೆ ಮಡಚು.", ml: "താഴത്തെ മൂലകൾ പുറത്തേക്ക് മടക്കൂ." }),
          t("Fold both corners out to make the frog's back legs.", { ta: "தவளையின் பின்னங்கால்களுக்காக இரண்டு மூலைகளையும் வெளியே மடியுங்கள்.", hi: "मेंढक के पिछले पैर बनाने के लिए दोनों कोनों को बाहर मोड़ो।", te: "కప్ప వెనక కాళ్ళ కోసం రెండు మూలలనూ బయటకు మడతపెట్టు.", kn: "ಕಪ್ಪೆಯ ಹಿಂಗಾಲುಗಳಿಗಾಗಿ ಎರಡೂ ಮೂಲೆಗಳನ್ನು ಹೊರಕ್ಕೆ ಮಡಚು.", ml: "തവളയുടെ പിൻകാലുകൾ ഉണ്ടാക്കാൻ രണ്ട് മൂലകളും പുറത്തേക്ക് മടക്കൂ." }),
          scene(
            shape(GREEN, pts(0.3, 0.5, 0.7, 0.5, 0.5, 0.27)),
            shape(GREEN_DARK, pts(0.3, 0.5, 0.42, 0.5, 0.36, 0.42), { to: pts(0.3, 0.5, 0.42, 0.5, 0.16, 0.72) }),
            shape(GREEN_DARK, pts(0.7, 0.5, 0.58, 0.5, 0.64, 0.42), { to: pts(0.7, 0.5, 0.58, 0.5, 0.84, 0.72) }),
            arrow(0.36, 0.5, 0.2, 0.68, -0.3),
            arrow(0.64, 0.5, 0.8, 0.68, 0.3),
            hand(0.4, 0.48, 0.18, 0.7),
            glow(0.5, 0.6, 0.36),
          ),
        ),
        s(
          t("Draw a happy face and some spots.", { ta: "ஒரு சிரிக்கும் முகமும் சில புள்ளிகளும் வரையுங்கள்.", hi: "एक खुश चेहरा और कुछ धब्बे बनाओ।", te: "నవ్వుతున్న ముఖం, కొన్ని మచ్చలు గీయి.", kn: "ಒಂದು ಖುಷಿಯ ಮುಖ ಮತ್ತು ಕೆಲವು ಚುಕ್ಕೆಗಳನ್ನು ಬರೆ.", ml: "ഒരു സന്തോഷമുള്ള മുഖവും കുറച്ച് പുള്ളികളും വരയ്ക്കൂ." }),
          t("Give your frog eyes and spots!", { ta: "உங்கள் தவளைக்குக் கண்களும் புள்ளிகளும் கொடுங்கள்!", hi: "अपने मेंढक को आँखें और धब्बे दो!", te: "నీ కప్పకు కళ్ళు, మచ్చలు పెట్టు!", kn: "ನಿನ್ನ ಕಪ್ಪೆಗೆ ಕಣ್ಣು ಮತ್ತು ಚುಕ್ಕೆಗಳನ್ನು ಕೊಡು!", ml: "നിന്റെ തവളയ്ക്ക് കണ്ണുകളും പുള്ളികളും കൊടുക്കൂ!" }),
          scene(
            frogBody(),
            oval(WHITE, 0.4, 0.28, 0.48, 0.36, { appears: true }),
            oval(WHITE, 0.52, 0.28, 0.6, 0.36, { appears: true }),
            oval(INK, 0.425, 0.3, 0.455, 0.34, { appears: true }),
            oval(INK, 0.545, 0.3, 0.575, 0.34, { appears: true }),
            oval(ORANGE, 0.44, 0.44, 0.48, 0.48, { appears: true }),
            oval(ORANGE, 0.54, 0.42, 0.58, 0.46, { appears: true }),
            hand(0.62, 0.25, 0.5, 0.45),
            sparkle(0.6, 0.26),
          ),
        ),
        s(
          t("Press its back and let go to make it jump!", { ta: "அதன் முதுகை அழுத்தி விடுங்கள், அது தாவும்!", hi: "इसकी पीठ दबाओ और छोड़ दो, यह कूदेगा!", te: "దాని వీపు మీద నొక్కి వదిలేయి, అది దూకుతుంది!", kn: "ಅದರ ಬೆನ್ನನ್ನು ಒತ್ತಿ ಬಿಡು, ಅದು ನೆಗೆಯುತ್ತದೆ!", ml: "അതിന്റെ പുറത്ത് അമർത്തി വിട്ടാൽ അത് ചാടും!" }),
          t("Push down on the back and slide your finger off.", { ta: "முதுகில் கீழே அழுத்தி, விரலை நழுவ விடுங்கள்.", hi: "पीठ पर नीचे दबाओ और उंगली फिसलाकर हटा लो।", te: "వీపు మీద కిందకు నొక్కి, వేలిని జారవిడువు.", kn: "ಬೆನ್ನನ್ನು ಕೆಳಗೆ ಒತ್ತಿ ಬೆರಳನ್ನು ಜಾರಿಸಿ ತೆಗೆ.", ml: "പുറകിൽ താഴേക്ക് അമർത്തി വിരൽ വഴുതിച്ച് മാറ്റൂ." }),
          scene(
            shape(GREEN, pts(0.15, 0.82, 0.35, 0.62, 0.55, 0.82), { to: pts(0.45, 0.52, 0.65, 0.32, 0.85, 0.52) }),
            oval(WHITE, 0.3, 0.66, 0.35, 0.71, { to: pts(0.6, 0.36, 0.65, 0.41) }),
            arrow(0.32, 0.88, 0.75, 0.5, 0.4),
            glow(0.3, 0.8, 0.1),
            hand(0.3, 0.92, 0.3, 0.84),
            sparkle(0.8, 0.3),
          ),
        ),
      ],
      expectedFeatures: ["folded paper object", "frog-like body", "visible back legs"],
      bonusIdeas: [t("Add big googly eyes", { ta: "பெரிய உருளும் கண்களை ஒட்டுங்கள்", hi: "बड़ी गुगली आँखें लगाओ", te: "పెద్ద కదిలే బొమ్మ కళ్ళు అతికించు", kn: "ದೊಡ್ಡ ಗೂಗ್ಲಿ ಕಣ್ಣುಗಳನ್ನು ಸೇರಿಸು", ml: "വലിയ ഇളകുന്ന കണ്ണുകൾ ചേർക്കൂ" }), t("Make a tiny frog friend", { ta: "ஒரு குட்டித் தவளை நண்பனைச் செய்யுங்கள்", hi: "एक छोटा मेंढक दोस्त बनाओ", te: "ఒక చిన్న కప్ప స్నేహితుడిని తయారు చెయ్యి", kn: "ಒಂದು ಪುಟಾಣಿ ಕಪ್ಪೆ ಗೆಳೆಯನನ್ನು ಮಾಡು", ml: "ഒരു കുഞ്ഞു തവള കൂട്ടുകാരനെ ഉണ്ടാക്കൂ" }), t("Make a lily pad for it to land on", { ta: "அது குதித்து அமர ஒரு அல்லி இலை செய்யுங்கள்", hi: "इसके उतरने के लिए कमल का पत्ता बनाओ", te: "అది దిగడానికి ఒక తామర ఆకు తయారు చెయ్యి", kn: "ಅದು ಇಳಿಯಲು ಒಂದು ತಾವರೆ ಎಲೆ ಮಾಡು", ml: "അതിന് വന്നിരിക്കാൻ ഒരു ആമ്പലിലയും ഉണ്ടാക്കൂ" }), t("Make three frogs and race them", { ta: "மூன்று தவளைகள் செய்து ஓட்டப் பந்தயம் வையுங்கள்", hi: "तीन मेंढक बनाओ और उनकी दौड़ कराओ", te: "మూడు కప్పలు తయారు చేసి పందెం పెట్టు", kn: "ಮೂರು ಕಪ್ಪೆಗಳನ್ನು ಮಾಡಿ ಓಟದ ಸ್ಪರ್ಧೆ ಮಾಡು", ml: "മൂന്ന് തവളകളെ ഉണ്ടാക്കി ഓട്ടമത്സരം നടത്തൂ" })],
      makerTips: [t("Match the corners before you fold.", { ta: "மடிப்பதற்கு முன் மூலைகளைச் சரியாகச் சேருங்கள்.", hi: "मोड़ने से पहले कोनों को मिलाओ।", te: "మడతపెట్టే ముందు మూలలను సరిగ్గా కలుపు.", kn: "ಮಡಚುವ ಮೊದಲು ಮೂಲೆಗಳನ್ನು ಸರಿಯಾಗಿ ಸೇರಿಸು.", ml: "മടക്കുന്നതിന് മുമ്പ് മൂലകൾ ചേർത്തുവെക്കൂ." }), t("Press each fold flat with your fingernail.", { ta: "ஒவ்வொரு மடிப்பையும் நகத்தால் அழுத்தித் தட்டையாக்குங்கள்.", hi: "हर मोड़ को अपने नाखून से दबाकर चपटा करो।", te: "ప్రతి మడతను గోరుతో చదునుగా నొక్కు.", kn: "ಪ್ರತಿ ಮಡಿಕೆಯನ್ನು ಉಗುರಿನಿಂದ ಚಪ್ಪಟೆಯಾಗಿ ಒತ್ತು.", ml: "ഓരോ മടക്കും നഖം കൊണ്ട് അമർത്തി പരത്തൂ." }), t("Fold on a hard, flat table.", { ta: "கெட்டியான, சமமான மேசையில் வைத்து மடியுங்கள்.", hi: "सख़्त, सपाट मेज़ पर मोड़ो।", te: "గట్టిగా, చదునుగా ఉన్న బల్ల మీద మడతపెట్టు.", kn: "ಗಟ್ಟಿಯಾದ, ಸಮತಟ್ಟಾದ ಮೇಜಿನ ಮೇಲೆ ಮಡಚು.", ml: "ഉറപ്പുള്ള, നിരപ്പായ മേശയിൽ വെച്ച് മടക്കൂ." })],
      badge: badge("badge-frog-maker", t("Frog Maker", "தவளை சிற்பி", { hi: "मेंढक मेकर", te: "కప్పల తయారీదారు", kn: "ಕಪ್ಪೆ ತಯಾರಕ", ml: "തവള നിർമ്മാതാവ്" }), "🐸"),
      tint: [0xFFE3F8EF, 0xFFCDEFE1],
    },
  );
}

function frogBody(): SceneShape {
  return shape(GREEN, pts(0.3, 0.6, 0.36, 0.3, 0.64, 0.3, 0.7, 0.6, 0.82, 0.74, 0.5, 0.62, 0.18, 0.74));
}

// ---------- Paper Butterfly ----------

function paperButterfly(): CraftActivity {
  const id = "paper-butterfly";
  let n = 0;
  const s = (voice: LText, text: LText, sc: CraftScene) => step(id, ++n, voice, text, sc);
  const wingsFlat = pts(0.2, 0.3, 0.5, 0.3, 0.8, 0.3, 0.8, 0.7, 0.5, 0.7, 0.2, 0.7);
  const wingsPinched = pts(0.2, 0.28, 0.5, 0.46, 0.8, 0.28, 0.8, 0.72, 0.5, 0.54, 0.2, 0.72);
  return activity(
    {
      id: id,
      title: t("Paper Butterfly", "காகித வண்ணத்துப்பூச்சி", { hi: "कागज़ की तितली", te: "కాగితపు సీతాకోకచిలుక", kn: "ಕಾಗದದ ಚಿಟ್ಟೆ", ml: "കടലാസ് ചിത്രശലഭം" }),
      icon: "🦋",
      category: ActivityCategory.PaperCrafts,
      ageBand: age(4, 8),
      durationMin: 10,
      difficulty: ActivityDifficulty.Easy,
      thumbnail: ActivityMediaRegistry.thumbnailKey(id),
      heroImage: ActivityMediaRegistry.heroKey(id),
      tagline: t("Fan-fold wings that flutter!", "படபடக்கும் சிறகுகளை மடி!", { hi: "पंखे जैसे मोड़कर फड़फड़ाते पंख बनाओ!", te: "రెపరెపలాడే విసనకర్ర మడత రెక్కలు!", kn: "ಬೀಸುವ ರೆಕ್ಕೆಗಳನ್ನು ಬೀಸಣಿಗೆಯಂತೆ ಮಡಚು!", ml: "പറക്കുന്ന ചിറകുകൾക്ക് വിശറി മടക്ക്!" }),
      skills: [t("Fan folding", "விசிறி மடிப்பு", { hi: "पंखे जैसा मोड़ना", te: "విసనకర్ర మడత", kn: "ಬೀಸಣಿಗೆ ಮಡಿಕೆ", ml: "വിശറി മടക്കൽ" }), t("Colours", "வண்ணங்கள்", { hi: "रंग", te: "రంగులు", kn: "ಬಣ್ಣಗಳು", ml: "നിറങ്ങൾ" }), t("Fine motor", "விரல் திறன்", { hi: "उंगलियों का कौशल", te: "వేళ్ళ నైపుణ్యం", kn: "ಕೈಬೆರಳ ಚಲನೆ", ml: "വിരൽ വഴക്കം" })],
      safety: safety(),
      materials: [
        material("coloured-paper", t("Coloured paper", "வண்ணக் காகிதம்", { hi: "रंगीन कागज़", te: "రంగు కాగితం", kn: "ಬಣ್ಣದ ಕಾಗದ", ml: "നിറമുള്ള കടലാസ്" }), "📄", { substitutes: [t("Old magazine page", { ta: "பழைய பத்திரிகைப் பக்கம்", hi: "पुरानी पत्रिका का पन्ना", te: "పాత పత్రిక పేజీ", kn: "ಹಳೆಯ ಪತ್ರಿಕೆಯ ಪುಟ", ml: "പഴയ മാസികയുടെ പേജ്" }), t("Gift wrap", { ta: "பரிசுப் பொதி காகிதம்", hi: "गिफ़्ट रैप", te: "బహుమతి చుట్టే కాగితం", kn: "ಉಡುಗೊರೆ ಸುತ್ತುವ ಕಾಗದ", ml: "സമ്മാനപ്പൊതി കടലാസ്" })] }),
        material("pipe-cleaner", t("Pipe cleaner", "பைப் கிளீனர்", { hi: "पाइप क्लीनर", te: "పైప్ క్లీనర్", kn: "ಪೈಪ್ ಕ್ಲೀನರ್", ml: "പൈപ്പ് ക്ലീനർ" }), "🪱", { substitutes: [t("A twist tie", { ta: "ஒரு முறுக்குக் கம்பி", hi: "एक ट्विस्ट टाई", te: "ఒక ట్విస్ట్ టై", kn: "ಒಂದು ತಿರುಚುವ ತಂತಿ", ml: "ഒരു ട്വിസ്റ്റ് ടൈ" }), t("A paper strip", { ta: "ஒரு காகிதப் பட்டை", hi: "कागज़ की एक पट्टी", te: "ఒక కాగితపు పట్టీ", kn: "ಒಂದು ಕಾಗದದ ಪಟ್ಟಿ", ml: "ഒരു കടലാസ് നാട" })] }),
        material("crayons", t("Crayons", "கிரேயான்கள்", { hi: "क्रेयॉन", te: "క్రేయాన్‌లు", kn: "ಬಳಪಗಳು", ml: "ക്രയോണുകൾ" }), "🖍️", { optional: true, substitutes: [t("Markers", { ta: "மார்க்கர்கள்", hi: "मार्कर", te: "మార్కర్‌లు", kn: "ಮಾರ್ಕರ್‌ಗಳು", ml: "മാർക്കറുകൾ" }), t("Stickers", { ta: "ஸ்டிக்கர்கள்", hi: "स्टिकर", te: "స్టిక్కర్‌లు", kn: "ಸ್ಟಿಕರ್‌ಗಳು", ml: "സ്റ്റിക്കറുകൾ" })] }),
      ],
      steps: [
        s(
          t("Pick a bright piece of paper.", { ta: "ஒரு பளிச்சென்ற வண்ணக் காகிதத்தை எடுங்கள்.", hi: "कागज़ का एक चमकीला टुकड़ा चुनो।", te: "ప్రకాశవంతమైన రంగు కాగితం ఎంచుకో.", kn: "ಒಂದು ಹೊಳೆಯುವ ಬಣ್ಣದ ಕಾಗದ ಆರಿಸು.", ml: "തിളക്കമുള്ള നിറത്തിലുള്ള ഒരു കടലാസ് എടുക്കൂ." }),
          t("Choose your favourite colour.", { ta: "உங்களுக்குப் பிடித்த வண்ணத்தைத் தேர்ந்தெடுங்கள்.", hi: "अपना पसंदीदा रंग चुनो।", te: "నీకు ఇష్టమైన రంగు ఎంచుకో.", kn: "ನಿನ್ನ ಮೆಚ್ಚಿನ ಬಣ್ಣ ಆರಿಸು.", ml: "നിനക്ക് ഇഷ്ടമുള്ള നിറം തിരഞ്ഞെടുക്കൂ." }),
          scene(shape(PINK, rect(0.35, 0.35, 0.65, 0.65), { to: rect(0.2, 0.3, 0.8, 0.7) }), glow(0.5, 0.5, 0.36)),
        ),
        s(
          t("Fold the paper back and forth like a fan.", { ta: "காகிதத்தை விசிறி போல முன்னும் பின்னும் மடியுங்கள்.", hi: "कागज़ को पंखे की तरह आगे-पीछे मोड़ो।", te: "కాగితాన్ని విసనకర్రలా ముందుకూ వెనక్కూ మడతపెట్టు.", kn: "ಕಾಗದವನ್ನು ಬೀಸಣಿಗೆಯಂತೆ ಮುಂದೆ-ಹಿಂದೆ ಮಡಚು.", ml: "കടലാസ് ഒരു വിശറി പോലെ മുന്നോട്ടും പിന്നോട്ടും മടക്കൂ." }),
          t("Fold one way, then the other way, again and again.", { ta: "ஒரு பக்கம் மடியுங்கள், பிறகு மறு பக்கம், திரும்பத் திரும்ப.", hi: "एक तरफ़ मोड़ो, फिर दूसरी तरफ़, बार-बार।", te: "ఒక వైపు, తర్వాత ఇంకో వైపు, మళ్ళీ మళ్ళీ మడతపెట్టు.", kn: "ಒಮ್ಮೆ ಒಂದು ಕಡೆ, ನಂತರ ಇನ್ನೊಂದು ಕಡೆ, ಮತ್ತೆ ಮತ್ತೆ ಮಡಚು.", ml: "ഒരു വശത്തേക്ക്, പിന്നെ മറുവശത്തേക്ക്, വീണ്ടും വീണ്ടും മടക്കൂ." }),
          scene(
            shape(PINK, rect(0.15, 0.3, 0.85, 0.7), { to: rect(0.42, 0.3, 0.58, 0.7) }),
            fold(0.3, 0.3, 0.3, 0.7),
            fold(0.42, 0.3, 0.42, 0.7),
            fold(0.58, 0.3, 0.58, 0.7),
            fold(0.7, 0.3, 0.7, 0.7),
            arrow(0.15, 0.8, 0.4, 0.8, 0.2),
            arrow(0.85, 0.8, 0.6, 0.8, -0.2),
            hand(0.16, 0.5, 0.42, 0.5),
          ),
        ),
        s(
          t("Pinch the fan in the middle.", { ta: "விசிறியை நடுவில் கிள்ளிப் பிடியுங்கள்.", hi: "पंखे को बीच से दबाओ।", te: "విసనకర్రను మధ్యలో నొక్కి పట్టుకో.", kn: "ಬೀಸಣಿಗೆಯನ್ನು ಮಧ್ಯದಲ್ಲಿ ಚಿವುಟಿ ಹಿಡಿ.", ml: "വിശറിയുടെ നടുവിൽ പിടിച്ച് ഞെക്കൂ." }),
          t("Squeeze the middle so both ends open up.", { ta: "நடுவில் அழுத்துங்கள், இரண்டு முனைகளும் விரியும்.", hi: "बीच को दबाओ ताकि दोनों सिरे खुल जाएँ।", te: "రెండు చివరలూ విచ్చుకునేలా మధ్యలో నొక్కు.", kn: "ಎರಡೂ ತುದಿಗಳು ತೆರೆದುಕೊಳ್ಳುವಂತೆ ಮಧ್ಯವನ್ನು ಒತ್ತು.", ml: "നടുവിൽ ഞെക്കിയാൽ രണ്ട് അറ്റവും വിടരും." }),
          scene(shape(PINK, wingsFlat, { to: wingsPinched }), glow(0.5, 0.5, 0.1), hand(0.5, 0.2, 0.5, 0.45)),
        ),
        s(
          t("Twist the pipe cleaner around the middle.", { ta: "பைப் கிளீனரை நடுவில் சுற்றி முறுக்குங்கள்.", hi: "पाइप क्लीनर को बीच में लपेटकर मरोड़ो।", te: "పైప్ క్లీనర్‌ను మధ్యలో చుట్టూ తిప్పు.", kn: "ಪೈಪ್ ಕ್ಲೀನರ್ ಅನ್ನು ಮಧ್ಯದ ಸುತ್ತ ತಿರುಚು.", ml: "പൈപ്പ് ക്ലീനർ നടുവിൽ ചുറ്റിപ്പിരിക്കൂ." }),
          t("Wrap it round the middle to make the body.", { ta: "உடல் செய்ய அதை நடுவில் சுற்றுங்கள்.", hi: "शरीर बनाने के लिए इसे बीच में लपेटो।", te: "శరీరం కోసం దాన్ని మధ్యలో చుట్టు.", kn: "ದೇಹ ಮಾಡಲು ಅದನ್ನು ಮಧ್ಯದ ಸುತ್ತ ಸುತ್ತು.", ml: "ശരീരം ഉണ്ടാക്കാൻ അത് നടുവിൽ ചുറ്റൂ." }),
          scene(
            shape(PINK, wingsPinched),
            oval(PURPLE_DARK, 0.46, 0.3, 0.54, 0.7, { appears: true }),
            arrow(0.38, 0.5, 0.62, 0.5, 0.5),
            hand(0.62, 0.4, 0.52, 0.55),
          ),
        ),
        s(
          t("Bend the ends up to make antennae.", { ta: "உணர்கொம்புகள் செய்ய முனைகளை மேலே வளையுங்கள்.", hi: "एंटीना बनाने के लिए सिरों को ऊपर मोड़ो।", te: "మీసాల కోసం చివరలను పైకి వంచు.", kn: "ಮೀಸೆಕೊಂಬುಗಳಿಗಾಗಿ ತುದಿಗಳನ್ನು ಮೇಲಕ್ಕೆ ಬಾಗಿಸು.", ml: "സ്പർശിനികൾ ഉണ്ടാക്കാൻ അറ്റങ്ങൾ മുകളിലേക്ക് വളയ്ക്കൂ." }),
          t("Curl the two ends at the top.", { ta: "மேலே உள்ள இரண்டு முனைகளையும் சுருட்டுங்கள்.", hi: "ऊपर के दोनों सिरों को घुमावदार बनाओ।", te: "పైన ఉన్న రెండు చివరలను ముడుచు.", kn: "ಮೇಲಿನ ಎರಡು ತುದಿಗಳನ್ನು ಸುರುಳಿ ಮಾಡು.", ml: "മുകളിലെ രണ്ട് അറ്റങ്ങളും ചുരുട്ടൂ." }),
          scene(
            shape(PINK, wingsPinched),
            oval(PURPLE_DARK, 0.46, 0.3, 0.54, 0.7),
            shape(PURPLE_DARK, pts(0.49, 0.32, 0.5, 0.31, 0.42, 0.16, 0.41, 0.17), { appears: true }),
            shape(PURPLE_DARK, pts(0.51, 0.31, 0.52, 0.32, 0.59, 0.17, 0.58, 0.16), { appears: true }),
            oval(PURPLE_DARK, 0.39, 0.13, 0.43, 0.17, { appears: true }),
            oval(PURPLE_DARK, 0.57, 0.13, 0.61, 0.17, { appears: true }),
            hand(0.5, 0.32, 0.42, 0.16),
          ),
        ),
        s(
          t("Decorate the wings with dots and stripes.", { ta: "இறக்கைகளைப் புள்ளிகளாலும் கோடுகளாலும் அலங்கரியுங்கள்.", hi: "पंखों को बिंदुओं और धारियों से सजाओ।", te: "రెక్కలను చుక్కలు, గీతలతో అలంకరించు.", kn: "ರೆಕ್ಕೆಗಳನ್ನು ಚುಕ್ಕೆ ಮತ್ತು ಗೆರೆಗಳಿಂದ ಅಲಂಕರಿಸು.", ml: "ചിറകുകൾ കുത്തുകളും വരകളും കൊണ്ട് അലങ്കരിക്കൂ." }),
          t("Add your own patterns!", { ta: "உங்கள் சொந்த வடிவங்களைச் சேருங்கள்!", hi: "अपने खुद के डिज़ाइन बनाओ!", te: "నీ సొంత డిజైన్లు వేయి!", kn: "ನಿನ್ನದೇ ವಿನ್ಯಾಸಗಳನ್ನು ಸೇರಿಸು!", ml: "നിന്റെ സ്വന്തം ഡിസൈനുകൾ ചേർക്കൂ!" }),
          scene(
            shape(PINK, wingsPinched),
            oval(PURPLE_DARK, 0.46, 0.3, 0.54, 0.7),
            oval(YELLOW, 0.27, 0.36, 0.35, 0.44, { appears: true }),
            oval(BLUE, 0.65, 0.36, 0.73, 0.44, { appears: true }),
            oval(YELLOW, 0.66, 0.56, 0.72, 0.62, { appears: true }),
            oval(BLUE, 0.28, 0.56, 0.34, 0.62, { appears: true }),
            hand(0.25, 0.5, 0.7, 0.4),
            sparkle(0.8, 0.24),
          ),
        ),
      ],
      expectedFeatures: ["paper butterfly form", "two visible wings", "central body"],
      bonusIdeas: [t("Add dots to the wings", { ta: "இறக்கைகளில் புள்ளிகள் வையுங்கள்", hi: "पंखों पर बिंदु बनाओ", te: "రెక్కలకు చుక్కలు పెట్టు", kn: "ರೆಕ್ಕೆಗಳಿಗೆ ಚುಕ್ಕೆಗಳನ್ನು ಸೇರಿಸು", ml: "ചിറകുകളിൽ കുത്തുകൾ ചേർക്കൂ" }), t("Make a smaller baby butterfly", { ta: "ஒரு குட்டிப் பட்டாம்பூச்சி செய்யுங்கள்", hi: "एक छोटी बेबी तितली बनाओ", te: "ఒక చిన్న పాప సీతాకోకచిలుక తయారు చెయ్యి", kn: "ಒಂದು ಪುಟ್ಟ ಮರಿ ಚಿಟ್ಟೆ ಮಾಡು", ml: "ഒരു കുഞ്ഞു ചിത്രശലഭത്തെ ഉണ്ടാക്കൂ" }), t("Make curly antennae", { ta: "சுருள் உணர்கொம்புகள் செய்யுங்கள்", hi: "घुमावदार एंटीना बनाओ", te: "ముడుచుకున్న మీసాలు తయారు చెయ్యి", kn: "ಸುರುಳಿ ಮೀಸೆಕೊಂಬುಗಳನ್ನು ಮಾಡು", ml: "ചുരുണ്ട സ്പർശിനികൾ ഉണ്ടാക്കൂ" }), t("Make a flower for it to sit on", { ta: "அது அமர ஒரு பூ செய்யுங்கள்", hi: "इसके बैठने के लिए एक फूल बनाओ", te: "అది కూర్చోవడానికి ఒక పువ్వు తయారు చెయ్యి", kn: "ಅದು ಕೂರಲು ಒಂದು ಹೂವು ಮಾಡು", ml: "അതിന് ഇരിക്കാൻ ഒരു പൂവ് ഉണ്ടാക്കൂ" })],
      makerTips: [t("Keep your fan folds the same width.", { ta: "விசிறி மடிப்புகள் எல்லாம் ஒரே அகலத்தில் இருக்கட்டும்.", hi: "पंखे जैसे सभी मोड़ एक जितने चौड़े रखो।", te: "విసనకర్ర మడతలన్నీ ఒకే వెడల్పుగా ఉంచు.", kn: "ಬೀಸಣಿಗೆ ಮಡಿಕೆಗಳನ್ನು ಒಂದೇ ಅಗಲದಲ್ಲಿ ಇಡು.", ml: "വിശറി മടക്കുകൾ എല്ലാം ഒരേ വീതിയിൽ ആക്കൂ." }), t("Crease each fold firmly before turning the paper.", { ta: "காகிதத்தைத் திருப்பும் முன் ஒவ்வொரு மடிப்பையும் நன்றாக அழுத்துங்கள்.", hi: "कागज़ पलटने से पहले हर मोड़ को अच्छे से दबाओ।", te: "కాగితాన్ని తిప్పే ముందు ప్రతి మడతనూ గట్టిగా నొక్కు.", kn: "ಕಾಗದ ತಿರುಗಿಸುವ ಮೊದಲು ಪ್ರತಿ ಮಡಿಕೆಯನ್ನು ಗಟ್ಟಿಯಾಗಿ ಒತ್ತು.", ml: "കടലാസ് തിരിക്കുന്നതിന് മുമ്പ് ഓരോ മടക്കും ഉറപ്പിച്ച് അമർത്തൂ." }), t("Twist the middle tightly so the wings stay open.", { ta: "இறக்கைகள் விரிந்தே இருக்க நடுவை இறுக்கமாக முறுக்குங்கள்.", hi: "बीच को कसकर मरोड़ो ताकि पंख खुले रहें।", te: "రెక్కలు తెరిచే ఉండేలా మధ్యను గట్టిగా తిప్పు.", kn: "ರೆಕ್ಕೆಗಳು ತೆರೆದಿರಲು ಮಧ್ಯವನ್ನು ಬಿಗಿಯಾಗಿ ತಿರುಚು.", ml: "ചിറകുകൾ വിടർന്നു നിൽക്കാൻ നടുവ് മുറുക്കി ചുറ്റൂ." })],
      badge: badge("badge-butterfly-maker", t("Butterfly Maker", "வண்ணத்துப்பூச்சி சிற்பி", { hi: "तितली मेकर", te: "సీతాకోకచిలుకల తయారీదారు", kn: "ಚಿಟ್ಟೆ ತಯಾರಕ", ml: "ചിത്രശലഭ നിർമ്മാതാവ്" }), "🦋"),
      tint: [0xFFFFE6F0, 0xFFFFD6E6],
    },
  );
}

// ---------- Paper Rocket ----------

function paperRocket(): CraftActivity {
  const id = "paper-rocket";
  let n = 0;
  const s = (voice: LText, text: LText, sc: CraftScene) => step(id, ++n, voice, text, sc);
  const tube = rect(0.42, 0.36, 0.58, 0.8);
  const cone = pts(0.4, 0.36, 0.5, 0.16, 0.6, 0.36);
  const finL = pts(0.42, 0.66, 0.42, 0.8, 0.32, 0.86);
  const finR = pts(0.58, 0.66, 0.58, 0.8, 0.68, 0.86);
  const finM = pts(0.48, 0.7, 0.52, 0.7, 0.5, 0.9);
  return activity(
    {
      id: id,
      title: t("Paper Rocket", "காகித ராக்கெட்", { hi: "कागज़ का रॉकेट", te: "కాగితపు రాకెట్", kn: "ಕಾಗದದ ರಾಕೆಟ್", ml: "കടലാസ് റോക്കറ്റ്" }),
      icon: "🚀",
      category: ActivityCategory.StemCrafts,
      ageBand: age(6, 11),
      durationMin: 20,
      difficulty: ActivityDifficulty.Medium,
      thumbnail: ActivityMediaRegistry.thumbnailKey(id),
      heroImage: ActivityMediaRegistry.heroKey(id),
      tagline: t("Build a rocket ready for space!", "விண்வெளிக்குத் தயாரான ராக்கெட்டை உருவாக்கு!", { hi: "अंतरिक्ष जाने को तैयार रॉकेट बनाओ!", te: "అంతరిక్షానికి సిద్ధమైన రాకెట్ తయారు చెయ్యి!", kn: "ಅಂತರಿಕ್ಷಕ್ಕೆ ಹೊರಡಲು ರಾಕೆಟ್ ಕಟ್ಟು!", ml: "ബഹിരാകാശത്തേക്ക് പോകാൻ തയ്യാറായ ഒരു റോക്കറ്റ് ഉണ്ടാക്കൂ!" }),
      skills: [t("Shapes", "வடிவங்கள்", { hi: "आकार", te: "ఆకారాలు", kn: "ಆಕಾರಗಳು", ml: "രൂപങ്ങൾ" }), t("Cutting", "வெட்டுதல்", { hi: "काटना", te: "కత్తిరించడం", kn: "ಕತ್ತರಿಸುವುದು", ml: "മുറിക്കൽ" }), t("Building", "கட்டுதல்", { hi: "बनाना", te: "నిర్మించడం", kn: "ಕಟ್ಟುವುದು", ml: "നിർമ്മാണം" })],
      safety: safety({ scissors: true, glue: true, adultHelp: AdultHelp.Recommended }),
      materials: [
        material("paper", t("Paper", "காகிதம்", { hi: "कागज़", te: "కాగితం", kn: "ಕಾಗದ", ml: "കടലാസ്" }), "📄", { substitutes: [t("A paper towel tube", { ta: "ஒரு பேப்பர் டவல் குழாய்", hi: "पेपर टॉवल की नली", te: "ఒక పేపర్ టవల్ గొట్టం", kn: "ಕಾಗದದ ಟವೆಲ್ ಕೊಳವೆ", ml: "ഒരു പേപ്പർ ടവൽ കുഴൽ" }), t("Thin card", { ta: "மெல்லிய அட்டை", hi: "पतला कार्ड", te: "పలుచని అట్ట", kn: "ತೆಳುವಾದ ಕಾರ್ಡ್", ml: "നേർത്ത കാർഡ്" })] }),
        material("tape", t("Tape", "டேப்", { hi: "टेप", te: "టేప్", kn: "ಟೇಪ್", ml: "ടേപ്പ്" }), "🩹", { substitutes: [t("Glue stick", { ta: "பசைக் குச்சி", hi: "ग्लू स्टिक", te: "గ్లూ స్టిక్", kn: "ಅಂಟು ಕಡ್ಡಿ", ml: "പശ സ്റ്റിക്ക്" })] }),
        material("scissors", t("Child scissors", "குழந்தைக் கத்தரிக்கோல்", { hi: "बच्चों की कैंची", te: "పిల్లల కత్తెర", kn: "ಮಕ್ಕಳ ಕತ್ತರಿ", ml: "കുട്ടികളുടെ കത്രിക" }), "✂️", { substitutes: [t("Ask a grown-up to cut", { ta: "வெட்ட ஒரு பெரியவரிடம் கேளுங்கள்", hi: "किसी बड़े से काटने को कहो", te: "కత్తిరించమని పెద్దవాళ్ళను అడుగు", kn: "ಕತ್ತರಿಸಲು ಹಿರಿಯರನ್ನು ಕೇಳು", ml: "മുറിക്കാൻ ഒരു മുതിർന്നയാളോട് പറയൂ" })] }),
        material("markers", t("Markers", "மார்க்கர்கள்", { hi: "मार्कर", te: "మార్కర్‌లు", kn: "ಮಾರ್ಕರ್‌ಗಳು", ml: "മാർക്കറുകൾ" }), "🖍️", { optional: true, substitutes: [t("Crayons", { ta: "கிரேயான்கள்", hi: "क्रेयॉन", te: "క్రేయాన్‌లు", kn: "ಬಳಪಗಳು", ml: "ക്രയോണുകൾ" }), t("Stickers", { ta: "ஸ்டிக்கர்கள்", hi: "स्टिकर", te: "స్టిక్కర్‌లు", kn: "ಸ್ಟಿಕರ್‌ಗಳು", ml: "സ്റ്റിക്കറുകൾ" })] }),
      ],
      steps: [
        s(
          t("Roll the paper into a long tube.", { ta: "காகிதத்தை ஒரு நீண்ட குழாயாகச் சுருட்டுங்கள்.", hi: "कागज़ को लपेटकर एक लंबी नली बनाओ।", te: "కాగితాన్ని పొడవైన గొట్టంలా చుట్టు.", kn: "ಕಾಗದವನ್ನು ಉದ್ದದ ಕೊಳವೆಯಾಗಿ ಸುತ್ತು.", ml: "കടലാസ് ചുരുട്ടി ഒരു നീണ്ട കുഴൽ ഉണ്ടാക്കൂ." }),
          t("Roll it up tight, like a telescope.", { ta: "தொலைநோக்கி போல இறுக்கமாகச் சுருட்டுங்கள்.", hi: "इसे दूरबीन की तरह कसकर लपेटो।", te: "టెలిస్కోప్‌లా గట్టిగా చుట్టు.", kn: "ದೂರದರ್ಶಕದಂತೆ ಬಿಗಿಯಾಗಿ ಸುತ್ತು.", ml: "ഒരു ദൂരദർശിനി പോലെ മുറുക്കി ചുരുട്ടൂ." }),
          scene(shape(BLUE, rect(0.2, 0.35, 0.8, 0.65), { to: rect(0.42, 0.2, 0.58, 0.8) }), arrow(0.25, 0.7, 0.42, 0.7, 0.5), hand(0.2, 0.5, 0.42, 0.5)),
        ),
        s(
          t("Tape the tube so it stays rolled.", { ta: "குழாய் விரியாமல் இருக்க டேப் ஒட்டுங்கள்.", hi: "नली पर टेप लगाओ ताकि वह लिपटी रहे।", te: "గొట్టం విడిపోకుండా టేప్ వేయి.", kn: "ಕೊಳವೆ ಬಿಚ್ಚಿಕೊಳ್ಳದಂತೆ ಟೇಪ್ ಹಚ್ಚು.", ml: "ചുരുൾ അഴിയാതിരിക്കാൻ ടേപ്പ് ഒട്ടിക്കൂ." }),
          t("Stick a piece of tape along the edge.", { ta: "ஓரத்தில் ஒரு துண்டு டேப் ஒட்டுங்கள்.", hi: "किनारे पर टेप का एक टुकड़ा चिपकाओ।", te: "అంచు వెంబడి ఒక టేప్ ముక్క అతికించు.", kn: "ಅಂಚಿನ ಉದ್ದಕ್ಕೂ ಒಂದು ತುಂಡು ಟೇಪ್ ಅಂಟಿಸು.", ml: "അരികിലൂടെ ഒരു കഷണം ടേപ്പ് ഒട്ടിക്കൂ." }),
          scene(shape(BLUE, rect(0.42, 0.2, 0.58, 0.8)), shape(YELLOW, rect(0.38, 0.47, 0.62, 0.53), { appears: true }), hand(0.7, 0.5, 0.6, 0.5), glow(0.5, 0.5, 0.12)),
        ),
        s(
          t("Curl a circle of paper into a cone.", { ta: "ஒரு காகித வட்டத்தைச் சுருட்டி கூம்பு செய்யுங்கள்.", hi: "कागज़ के गोले को मोड़कर एक कोन बनाओ।", te: "కాగితపు వృత్తాన్ని శంకువులా ముడుచు.", kn: "ಒಂದು ಕಾಗದದ ವೃತ್ತವನ್ನು ಶಂಕುವಿನಂತೆ ಸುತ್ತು.", ml: "ഒരു വട്ടക്കടലാസ് ചുരുട്ടി കോൺ ആക്കൂ." }),
          t("Bend the circle round until it makes a point.", { ta: "முனை வரும் வரை வட்டத்தைச் சுற்றி வளையுங்கள்.", hi: "गोले को घुमाते रहो जब तक नुकीली नोक न बन जाए।", te: "కొన వచ్చేదాకా వృత్తాన్ని చుట్టూ వంచు.", kn: "ತುದಿ ಚೂಪಾಗುವವರೆಗೆ ವೃತ್ತವನ್ನು ಸುತ್ತಿ ಬಾಗಿಸು.", ml: "വട്ടം മുന വരുന്നതുവരെ വളച്ചു ചുരുട്ടൂ." }),
          scene(
            shape(RED, pts(0.25, 0.6, 0.3, 0.4, 0.5, 0.32, 0.7, 0.4, 0.75, 0.6), { to: pts(0.4, 0.6, 0.45, 0.45, 0.5, 0.28, 0.55, 0.45, 0.6, 0.6) }),
            arrow(0.25, 0.66, 0.42, 0.62, 0.3),
            arrow(0.75, 0.66, 0.58, 0.62, -0.3),
            hand(0.75, 0.6, 0.6, 0.58),
          ),
        ),
        s(
          t("Stick the cone on top of the tube.", { ta: "கூம்பைக் குழாயின் மேலே ஒட்டுங்கள்.", hi: "कोन को नली के ऊपर चिपकाओ।", te: "శంకువును గొట్టం పైన అతికించు.", kn: "ಶಂಕುವನ್ನು ಕೊಳವೆಯ ಮೇಲೆ ಅಂಟಿಸು.", ml: "കോൺ കുഴലിന്റെ മുകളിൽ ഒട്ടിക്കൂ." }),
          t("Put the pointy hat on your rocket.", { ta: "உங்கள் ராக்கெட்டுக்குக் கூர்மையான தொப்பி போடுங்கள்.", hi: "अपने रॉकेट पर नुकीली टोपी लगाओ।", te: "నీ రాకెట్‌కు మొనదేలిన టోపీ పెట్టు.", kn: "ನಿನ್ನ ರಾಕೆಟ್‌ಗೆ ಚೂಪಾದ ಟೋಪಿ ಹಾಕು.", ml: "നിന്റെ റോക്കറ്റിന് മുനയുള്ള തൊപ്പി വെക്കൂ." }),
          scene(shape(BLUE, tube), shape(RED, shift(cone, 0.25, -0.12), { to: cone }), arrow(0.78, 0.14, 0.56, 0.24, 0.3), hand(0.78, 0.16, 0.55, 0.27)),
        ),
        s(
          t("Cut three triangles for the fins.", { ta: "இறக்கைத் துடுப்புகளுக்கு மூன்று முக்கோணங்கள் வெட்டுங்கள்.", hi: "पंखों के लिए तीन त्रिकोण काटो।", te: "రెక్కల కోసం మూడు త్రిభుజాలు కత్తిరించు.", kn: "ರೆಕ್ಕೆಗಳಿಗಾಗಿ ಮೂರು ತ್ರಿಕೋನಗಳನ್ನು ಕತ್ತರಿಸು.", ml: "ചിറകുകൾക്കായി മൂന്ന് ത്രികോണങ്ങൾ മുറിക്കൂ." }),
          t("Ask a grown-up if cutting is tricky.", { ta: "வெட்டுவது கடினமாக இருந்தால் ஒரு பெரியவரிடம் கேளுங்கள்.", hi: "काटना मुश्किल लगे तो किसी बड़े से पूछो।", te: "కత్తిరించడం కష్టంగా ఉంటే పెద్దవాళ్ళను అడుగు.", kn: "ಕತ್ತರಿಸುವುದು ಕಷ್ಟವಾದರೆ ಹಿರಿಯರನ್ನು ಕೇಳು.", ml: "മുറിക്കാൻ പ്രയാസമാണെങ്കിൽ ഒരു മുതിർന്നയാളോട് ചോദിക്കൂ." }),
          scene(
            shape(WHITE, rect(0.15, 0.35, 0.85, 0.65)),
            shape(ORANGE, pts(0.2, 0.62, 0.36, 0.62, 0.28, 0.4), { to: pts(0.12, 0.75, 0.28, 0.75, 0.2, 0.53) }),
            shape(ORANGE, pts(0.42, 0.62, 0.58, 0.62, 0.5, 0.4), { to: pts(0.42, 0.82, 0.58, 0.82, 0.5, 0.6) }),
            shape(ORANGE, pts(0.64, 0.62, 0.8, 0.62, 0.72, 0.4), { to: pts(0.72, 0.75, 0.88, 0.75, 0.8, 0.53) }),
            fold(0.28, 0.4, 0.2, 0.62),
            fold(0.5, 0.4, 0.42, 0.62),
            fold(0.72, 0.4, 0.64, 0.62),
            hand(0.28, 0.4, 0.22, 0.6),
          ),
        ),
        s(
          t("Glue the fins around the bottom.", { ta: "துடுப்புகளை அடிப்பகுதியைச் சுற்றி ஒட்டுங்கள்.", hi: "पंखों को नीचे चारों ओर चिपकाओ।", te: "రెక్కలను కింది భాగం చుట్టూ అతికించు.", kn: "ರೆಕ್ಕೆಗಳನ್ನು ಕೆಳಭಾಗದ ಸುತ್ತ ಅಂಟಿಸು.", ml: "ചിറകുകൾ താഴെ ചുറ്റും ഒട്ടിക്കൂ." }),
          t("Stick the fins near the bottom of the tube.", { ta: "துடுப்புகளைக் குழாயின் அடிப்பகுதி அருகே ஒட்டுங்கள்.", hi: "पंखों को नली के नीचे की ओर चिपकाओ।", te: "రెక్కలను గొట్టం కింది భాగం దగ్గర అతికించు.", kn: "ರೆಕ್ಕೆಗಳನ್ನು ಕೊಳವೆಯ ಕೆಳಭಾಗದ ಹತ್ತಿರ ಅಂಟಿಸು.", ml: "ചിറകുകൾ കുഴലിന്റെ താഴെ ഭാഗത്ത് ഒട്ടിക്കൂ." }),
          scene(
            shape(BLUE, tube),
            shape(RED, cone),
            shape(ORANGE, shift(finL, -0.15, 0.05), { to: finL }),
            shape(ORANGE, shift(finR, 0.15, 0.05), { to: finR }),
            shape(ORANGE, shift(finM, 0, 0.08), { to: finM }),
            hand(0.2, 0.85, 0.36, 0.78),
            glow(0.5, 0.8, 0.2),
          ),
        ),
        s(
          t("Decorate it, then lift off!", { ta: "அலங்கரியுங்கள், பிறகு பறக்கட்டும்!", hi: "इसे सजाओ, फिर उड़ान भरो!", te: "అలంకరించి, ఎగరవేయి!", kn: "ಅಲಂಕರಿಸು, ನಂತರ ಹಾರಿಸು!", ml: "അലങ്കരിക്കൂ, എന്നിട്ട് പറന്നുയരൂ!" }),
          t("Add windows and stripes. 3, 2, 1… blast off!", { ta: "ஜன்னல்களும் கோடுகளும் வரையுங்கள். 3, 2, 1… கிளம்பு!", hi: "खिड़कियाँ और धारियाँ बनाओ। 3, 2, 1… उड़ चला!", te: "కిటికీలు, గీతలు వేయి. 3, 2, 1… ఎగిరిపో!", kn: "ಕಿಟಕಿ ಮತ್ತು ಗೆರೆಗಳನ್ನು ಸೇರಿಸು. 3, 2, 1… ಹಾರು!", ml: "ജനലുകളും വരകളും ചേർക്കൂ. 3, 2, 1… പറന്നുയരൂ!" }),
          scene(
            shape(BLUE, tube, { to: shift(tube, 0, -0.12) }),
            shape(RED, cone, { to: shift(cone, 0, -0.12) }),
            shape(ORANGE, finL, { to: shift(finL, 0, -0.12) }),
            shape(ORANGE, finR, { to: shift(finR, 0, -0.12) }),
            shape(ORANGE, finM, { to: shift(finM, 0, -0.12) }),
            oval(WHITE, 0.46, 0.42, 0.54, 0.5, { appears: true, to: pts(0.46, 0.3, 0.54, 0.38) }),
            shape(YELLOW, pts(0.45, 0.8, 0.55, 0.8, 0.5, 0.96), { appears: true, to: pts(0.45, 0.68, 0.55, 0.68, 0.5, 0.88) }),
            sparkle(0.3, 0.2),
            sparkle(0.72, 0.3),
          ),
        ),
      ],
      expectedFeatures: ["rocket-like form", "pointed top", "main body", "fins"],
      bonusIdeas: [t("Draw an astronaut in the window", { ta: "ஜன்னலில் ஒரு விண்வெளி வீரரை வரையுங்கள்", hi: "खिड़की में एक अंतरिक्ष यात्री बनाओ", te: "కిటికీలో ఒక వ్యోమగామిని గీయి", kn: "ಕಿಟಕಿಯಲ್ಲಿ ಒಬ್ಬ ಗಗನಯಾತ್ರಿಯನ್ನು ಬರೆ", ml: "ജനലിൽ ഒരു ബഹിരാകാശ സഞ്ചാരിയെ വരയ്ക്കൂ" }), t("Make a launch pad from a box lid", { ta: "பெட்டி மூடியில் ஒரு ஏவுதளம் செய்யுங்கள்", hi: "डिब्बे के ढक्कन से लॉन्च पैड बनाओ", te: "పెట్టె మూతతో లాంచ్ ప్యాడ్ తయారు చెయ్యి", kn: "ಪೆಟ್ಟಿಗೆಯ ಮುಚ್ಚಳದಿಂದ ಉಡಾವಣಾ ವೇದಿಕೆ ಮಾಡು", ml: "ഒരു പെട്ടിയുടെ മൂടി കൊണ്ട് വിക്ഷേപണത്തറ ഉണ്ടാക്കൂ" }), t("Build a planet to fly to", { ta: "பறந்து செல்ல ஒரு கிரகம் செய்யுங்கள்", hi: "उड़कर जाने के लिए एक ग्रह बनाओ", te: "ఎగిరి వెళ్ళడానికి ఒక గ్రహం తయారు చెయ్యి", kn: "ಹಾರಿ ಹೋಗಲು ಒಂದು ಗ್ರಹ ಮಾಡು", ml: "പറന്നു ചെല്ലാൻ ഒരു ഗ്രഹം ഉണ്ടാക്കൂ" }), t("Add flames from tissue paper", { ta: "டிஷ்யூ காகிதத்தில் தீச்சுடர்கள் சேருங்கள்", hi: "टिशू पेपर से लपटें लगाओ", te: "టిష్యూ కాగితంతో మంటలు జోడించు", kn: "ಟಿಶ್ಯೂ ಕಾಗದದಿಂದ ಜ್ವಾಲೆಗಳನ್ನು ಸೇರಿಸು", ml: "ടിഷ്യൂ പേപ്പർ കൊണ്ട് തീജ്വാലകൾ ചേർക്കൂ" })],
      makerTips: [t("Roll the tube around a pencil to keep it straight.", { ta: "குழாய் நேராக இருக்க ஒரு பென்சிலைச் சுற்றிச் சுருட்டுங்கள்.", hi: "नली को सीधा रखने के लिए उसे पेंसिल के चारों ओर लपेटो।", te: "గొట్టం నిటారుగా ఉండేలా పెన్సిల్ చుట్టూ చుట్టు.", kn: "ಕೊಳವೆ ನೇರವಾಗಿರಲು ಅದನ್ನು ಪೆನ್ಸಿಲ್ ಸುತ್ತ ಸುತ್ತು.", ml: "കുഴൽ നേരെ നിൽക്കാൻ ഒരു പെൻസിലിൽ ചുറ്റി ചുരുട്ടൂ." }), t("Cut fins the same size so it stands up.", { ta: "ராக்கெட் நிமிர்ந்து நிற்க துடுப்புகளை ஒரே அளவில் வெட்டுங்கள்.", hi: "पंख एक ही आकार के काटो ताकि रॉकेट खड़ा रहे।", te: "రాకెట్ నిలబడేలా రెక్కలన్నీ ఒకే సైజులో కత్తిరించు.", kn: "ರಾಕೆಟ್ ನಿಲ್ಲಲು ರೆಕ್ಕೆಗಳನ್ನು ಒಂದೇ ಗಾತ್ರದಲ್ಲಿ ಕತ್ತರಿಸು.", ml: "റോക്കറ്റ് നിവർന്നു നിൽക്കാൻ ചിറകുകൾ ഒരേ വലുപ്പത്തിൽ മുറിക്കൂ." }), t("Tape on the inside so it looks neat from outside.", { ta: "வெளியே அழகாகத் தெரிய உள்பக்கம் டேப் ஒட்டுங்கள்.", hi: "टेप अंदर की ओर लगाओ ताकि बाहर से साफ़-सुथरा दिखे।", te: "బయట నుండి చక్కగా కనిపించేలా లోపలి వైపు టేప్ వేయి.", kn: "ಹೊರಗಿನಿಂದ ಅಚ್ಚುಕಟ್ಟಾಗಿ ಕಾಣಲು ಒಳಗಿನಿಂದ ಟೇಪ್ ಹಚ್ಚು.", ml: "പുറത്തുനിന്ന് വൃത്തിയായി കാണാൻ ഉള്ളിൽ ടേപ്പ് ഒട്ടിക്കൂ." })],
      badge: badge("badge-rocket-builder", t("Rocket Builder", "ராக்கெட் கட்டுநர்", { hi: "रॉकेट बिल्डर", te: "రాకెట్ నిర్మాత", kn: "ರಾಕೆಟ್ ತಯಾರಕ", ml: "റോക്കറ്റ് നിർമ്മാതാവ്" }), "🚀"),
      tint: [0xFFE5F1FF, 0xFFD3E6FF],
    },
  );
}

// ---------- Torn Paper Rainbow ----------

function tornPaperRainbow(): CraftActivity {
  const id = "torn-paper-rainbow";
  let n = 0;
  const s = (voice: LText, text: LText, sc: CraftScene) => step(id, ++n, voice, text, sc);
  const colours = [RED, ORANGE, YELLOW, GREEN, BLUE, PURPLE];
  const band = (i: number, opts: { appears?: boolean } = {}) => arcBand(0.5, 0.75, 0.42 - i * 0.05, 0.37 - i * 0.05, colours[i], opts.appears ?? false);
  const paper = shape(WHITE, rect(0.05, 0.2, 0.95, 0.85));
  return activity(
    {
      id: id,
      title: t("Torn Paper Rainbow", "கிழித்த காகித வானவில்", { hi: "फटे कागज़ का इंद्रधनुष", te: "చింపిన కాగితపు ఇంద్రధనుస్సు", kn: "ಹರಿದ ಕಾಗದದ ಕಾಮನಬಿಲ್ಲು", ml: "കീറിയ കടലാസ് മഴവില്ല്" }),
      icon: "🌈",
      category: ActivityCategory.ArtsAndCrafts,
      ageBand: age(3, 7),
      durationMin: 20,
      difficulty: ActivityDifficulty.Easy,
      thumbnail: ActivityMediaRegistry.thumbnailKey(id),
      heroImage: ActivityMediaRegistry.heroKey(id),
      tagline: t("Tear, stick and make it shine!", "கிழி, ஒட்டு, ஒளிரச் செய்!", { hi: "फाड़ो, चिपकाओ और चमकाओ!", te: "చింపు, అతికించు, మెరిపించు!", kn: "ಹರಿದು, ಅಂಟಿಸಿ, ಹೊಳೆಯುವಂತೆ ಮಾಡು!", ml: "കീറൂ, ഒട്ടിക്കൂ, തിളങ്ങട്ടെ!" }),
      skills: [t("Tearing", "கிழித்தல்", { hi: "फाड़ना", te: "చింపడం", kn: "ಹರಿಯುವುದು", ml: "കീറൽ" }), t("Colour order", "வண்ண வரிசை", { hi: "रंगों का क्रम", te: "రంగుల వరుస", kn: "ಬಣ್ಣಗಳ ಕ್ರಮ", ml: "നിറങ്ങളുടെ ക്രമം" }), t("Gluing", "ஒட்டுதல்", { hi: "चिपकाना", te: "అతికించడం", kn: "ಅಂಟಿಸುವುದು", ml: "ഒട്ടിക്കൽ" })],
      safety: safety({ glue: true }),
      materials: [
        material("white-paper", t("White paper", "வெள்ளைக் காகிதம்", { hi: "सफ़ेद कागज़", te: "తెల్ల కాగితం", kn: "ಬಿಳಿ ಕಾಗದ", ml: "വെള്ള കടലാസ്" }), "📄", { substitutes: [t("Card", { ta: "அட்டை", hi: "कार्ड", te: "అట్ట", kn: "ಕಾರ್ಡ್", ml: "കാർഡ്" }), t("A paper plate", { ta: "ஒரு காகிதத் தட்டு", hi: "एक कागज़ की प्लेट", te: "ఒక కాగితపు ప్లేట్", kn: "ಒಂದು ಕಾಗದದ ತಟ್ಟೆ", ml: "ഒരു പേപ്പർ പ്ലേറ്റ്" })] }),
        material("coloured-scraps", t("Coloured paper scraps", "வண்ணக் காகிதத் துண்டுகள்", { hi: "रंगीन कागज़ के टुकड़े", te: "రంగు కాగితపు ముక్కలు", kn: "ಬಣ್ಣದ ಕಾಗದದ ಚೂರುಗಳು", ml: "നിറമുള്ള കടലാസ് കഷണങ്ങൾ" }), "🟥", { substitutes: [t("Magazine pages", { ta: "பத்திரிகைப் பக்கங்கள்", hi: "पत्रिका के पन्ने", te: "పత్రిక పేజీలు", kn: "ಪತ್ರಿಕೆಯ ಪುಟಗಳು", ml: "മാസികയുടെ പേജുകൾ" }), t("Colour white paper with crayons first", { ta: "முதலில் வெள்ளைக் காகிதத்தில் கிரேயானால் வண்ணம் தீட்டுங்கள்", hi: "पहले सफ़ेद कागज़ को क्रेयॉन से रंग लो", te: "ముందుగా తెల్ల కాగితానికి క్రేయాన్‌లతో రంగు వేయి", kn: "ಮೊದಲು ಬಿಳಿ ಕಾಗದಕ್ಕೆ ಬಳಪದಿಂದ ಬಣ್ಣ ಹಚ್ಚು", ml: "ആദ്യം വെള്ള കടലാസിൽ ക്രയോൺ കൊണ്ട് നിറം കൊടുക്കൂ" })] }),
        material("glue", t("Glue stick", "பசை", { hi: "ग्लू स्टिक", te: "గ్లూ స్టిక్", kn: "ಅಂಟು ಕಡ್ಡಿ", ml: "പശ സ്റ്റിക്ക്" }), "🧴", { substitutes: [t("Tape", { ta: "டேப்", hi: "टेप", te: "టేప్", kn: "ಟೇಪ್", ml: "ടേപ്പ്" })] }),
        material("cotton", t("Cotton wool", "பஞ்சு", { hi: "रुई", te: "దూది", kn: "ಹತ್ತಿ", ml: "പഞ്ഞി" }), "☁️", { optional: true, substitutes: [t("White paper clouds", { ta: "வெள்ளைக் காகித மேகங்கள்", hi: "सफ़ेद कागज़ के बादल", te: "తెల్ల కాగితపు మేఘాలు", kn: "ಬಿಳಿ ಕಾಗದದ ಮೋಡಗಳು", ml: "വെള്ള കടലാസ് മേഘങ്ങൾ" })] }),
      ],
      steps: [
        s(
          t("Draw a big rainbow arch on your paper.", { ta: "உங்கள் காகிதத்தில் ஒரு பெரிய வானவில் வளைவு வரையுங்கள்.", hi: "अपने कागज़ पर एक बड़ा इंद्रधनुषी मेहराब बनाओ।", te: "నీ కాగితం మీద పెద్ద ఇంద్రధనుస్సు వంపు గీయి.", kn: "ನಿನ್ನ ಕಾಗದದ ಮೇಲೆ ದೊಡ್ಡ ಕಾಮನಬಿಲ್ಲಿನ ಕಮಾನು ಬರೆ.", ml: "നിന്റെ കടലാസിൽ ഒരു വലിയ മഴവില്ല് വളവ് വരയ്ക്കൂ." }),
          t("Draw one big curve, like a bridge.", { ta: "பாலம் போல ஒரு பெரிய வளைவு வரையுங்கள்.", hi: "पुल जैसा एक बड़ा घुमाव बनाओ।", te: "వంతెనలా ఒక పెద్ద వంపు గీయి.", kn: "ಸೇತುವೆಯಂತೆ ಒಂದು ದೊಡ್ಡ ವಕ್ರರೇಖೆ ಬರೆ.", ml: "ഒരു പാലം പോലെ ഒരു വലിയ വളവ് വരയ്ക്കൂ." }),
          scene(paper, arcBand(0.5, 0.75, 0.42, 0.41, INK, true), arcBand(0.5, 0.75, 0.13, 0.12, INK, true), hand(0.1, 0.74, 0.5, 0.32)),
        ),
        s(
          t("Tear coloured paper into small pieces.", { ta: "வண்ணக் காகிதத்தைச் சின்னச் சின்னத் துண்டுகளாகக் கிழியுங்கள்.", hi: "रंगीन कागज़ को छोटे टुकड़ों में फाड़ो।", te: "రంగు కాగితాన్ని చిన్న ముక్కలుగా చింపు.", kn: "ಬಣ್ಣದ ಕಾಗದವನ್ನು ಸಣ್ಣ ಚೂರುಗಳಾಗಿ ಹರಿ.", ml: "നിറമുള്ള കടലാസ് ചെറിയ കഷണങ്ങളായി കീറൂ." }),
          t("Little pieces are perfect. Any shape is fine!", { ta: "சின்னத் துண்டுகள் சூப்பர். எந்த வடிவமும் பரவாயில்லை!", hi: "छोटे टुकड़े एकदम सही हैं। कोई भी आकार चलेगा!", te: "చిన్న ముక్కలు చాలా బాగుంటాయి. ఏ ఆకారమైనా పర్వాలేదు!", kn: "ಸಣ್ಣ ಚೂರುಗಳು ಸರಿಯಾಗಿವೆ. ಯಾವ ಆಕಾರವಾದರೂ ಪರವಾಗಿಲ್ಲ!", ml: "ചെറിയ കഷണങ്ങൾ മതി. ഏത് ആകൃതിയും കുഴപ്പമില്ല!" }),
          scene(
            shape(RED, rect(0.3, 0.35, 0.7, 0.65)),
            shape(RED, rect(0.3, 0.35, 0.4, 0.45), { to: rect(0.12, 0.25, 0.22, 0.35) }),
            shape(RED, rect(0.6, 0.35, 0.7, 0.45), { to: rect(0.78, 0.22, 0.88, 0.32) }),
            shape(RED, rect(0.3, 0.55, 0.4, 0.65), { to: rect(0.14, 0.7, 0.24, 0.8) }),
            shape(RED, rect(0.6, 0.55, 0.7, 0.65), { to: rect(0.76, 0.72, 0.86, 0.82) }),
            hand(0.4, 0.5, 0.6, 0.5),
            arrow(0.45, 0.3, 0.2, 0.24, 0.3),
          ),
        ),
        s(
          t("Glue red pieces along the top of the arch.", { ta: "சிவப்புத் துண்டுகளை வளைவின் மேல் ஓரமாக ஒட்டுங்கள்.", hi: "मेहराब के ऊपर लाल टुकड़े चिपकाओ।", te: "వంపు పైభాగం వెంబడి ఎరుపు ముక్కలు అతికించు.", kn: "ಕಮಾನಿನ ಮೇಲ್ಭಾಗದ ಉದ್ದಕ್ಕೂ ಕೆಂಪು ಚೂರುಗಳನ್ನು ಅಂಟಿಸು.", ml: "വളവിന്റെ മുകളിലൂടെ ചുവന്ന കഷണങ്ങൾ ഒട്ടിക്കൂ." }),
          t("Red goes on the outside.", { ta: "சிவப்பு வெளிப்பக்கம் வரும்.", hi: "लाल रंग सबसे बाहर आता है।", te: "ఎరుపు బయటి వైపు వస్తుంది.", kn: "ಕೆಂಪು ಹೊರಭಾಗದಲ್ಲಿ ಬರುತ್ತದೆ.", ml: "ചുവപ്പ് ഏറ്റവും പുറത്ത് വരും." }),
          scene(paper, band(0, { appears: true }), hand(0.12, 0.72, 0.88, 0.72), glow(0.5, 0.38, 0.2)),
        ),
        s(
          t("Now add orange and yellow.", { ta: "இப்போது ஆரஞ்சும் மஞ்சளும் சேருங்கள்.", hi: "अब नारंगी और पीला लगाओ।", te: "ఇప్పుడు నారింజ, పసుపు జోడించు.", kn: "ಈಗ ಕಿತ್ತಳೆ ಮತ್ತು ಹಳದಿ ಸೇರಿಸು.", ml: "ഇനി ഓറഞ്ചും മഞ്ഞയും ചേർക്കൂ." }),
          t("Stick each colour just inside the last one.", { ta: "ஒவ்வொரு வண்ணத்தையும் முந்தையதற்குச் சற்று உள்ளே ஒட்டுங்கள்.", hi: "हर रंग को पिछले रंग के ठीक अंदर चिपकाओ।", te: "ప్రతి రంగునూ ముందు రంగుకు కొంచెం లోపల అతికించు.", kn: "ಪ್ರತಿ ಬಣ್ಣವನ್ನು ಹಿಂದಿನದರ ಸ್ವಲ್ಪ ಒಳಗೆ ಅಂಟಿಸು.", ml: "ഓരോ നിറവും മുമ്പത്തേതിന്റെ തൊട്ടുള്ളിൽ ഒട്ടിക്കൂ." }),
          scene(paper, band(0), band(1, { appears: true }), band(2, { appears: true }), hand(0.18, 0.74, 0.8, 0.72)),
        ),
        s(
          t("Add green, blue and purple.", { ta: "பச்சை, நீலம், ஊதா சேருங்கள்.", hi: "हरा, नीला और बैंगनी लगाओ।", te: "ఆకుపచ్చ, నీలం, ఊదా జోడించు.", kn: "ಹಸಿರು, ನೀಲಿ ಮತ್ತು ನೇರಳೆ ಸೇರಿಸು.", ml: "പച്ച, നീല, പർപ്പിൾ എന്നിവ ചേർക്കൂ." }),
          t("Keep going, colour by colour!", { ta: "தொடருங்கள், ஒவ்வொரு வண்ணமாக!", hi: "करते रहो, एक-एक रंग करके!", te: "ఇలాగే కొనసాగించు, రంగు తర్వాత రంగు!", kn: "ಮುಂದುವರಿಸು, ಒಂದೊಂದೇ ಬಣ್ಣ!", ml: "തുടരൂ, ഓരോ നിറമായി!" }),
          scene(paper, band(0), band(1), band(2), band(3, { appears: true }), band(4, { appears: true }), band(5, { appears: true }), hand(0.25, 0.74, 0.74, 0.72)),
        ),
        s(
          t("Add fluffy clouds at both ends.", { ta: "இரண்டு முனைகளிலும் பஞ்சு போன்ற மேகங்கள் சேருங்கள்.", hi: "दोनों सिरों पर रुई जैसे बादल लगाओ।", te: "రెండు చివరల్లో మెత్తని మేఘాలు పెట్టు.", kn: "ಎರಡೂ ತುದಿಗಳಲ್ಲಿ ಮೆತ್ತನೆಯ ಮೋಡಗಳನ್ನು ಸೇರಿಸು.", ml: "രണ്ട് അറ്റത്തും പഞ്ഞി പോലുള്ള മേഘങ്ങൾ ചേർക്കൂ." }),
          t("Stick clouds where the rainbow touches down.", { ta: "வானவில் தரையைத் தொடும் இடத்தில் மேகங்களை ஒட்டுங்கள்.", hi: "जहाँ इंद्रधनुष नीचे छूता है, वहाँ बादल चिपकाओ।", te: "ఇంద్రధనుస్సు కిందకు తాకే చోట మేఘాలు అతికించు.", kn: "ಕಾಮನಬಿಲ್ಲು ನೆಲ ಮುಟ್ಟುವಲ್ಲಿ ಮೋಡಗಳನ್ನು ಅಂಟಿಸು.", ml: "മഴവില്ല് താഴെ തൊടുന്നിടത്ത് മേഘങ്ങൾ ഒട്ടിക്കൂ." }),
          scene(
            paper,
            band(0),
            band(1),
            band(2),
            band(3),
            band(4),
            band(5),
            oval(WHITE, 0.03, 0.68, 0.25, 0.82, { appears: true }),
            oval(WHITE, 0.75, 0.68, 0.97, 0.82, { appears: true }),
            sparkle(0.5, 0.24),
            sparkle(0.2, 0.4),
          ),
        ),
      ],
      expectedFeatures: ["curved colour bands", "torn pieces of paper", "rainbow-like composition"],
      bonusIdeas: [t("Add a smiling sun", { ta: "சிரிக்கும் சூரியனைச் சேருங்கள்", hi: "एक मुस्कुराता सूरज बनाओ", te: "నవ్వుతున్న సూర్యుడిని జోడించు", kn: "ನಗುವ ಸೂರ್ಯನನ್ನು ಸೇರಿಸು", ml: "ചിരിക്കുന്ന ഒരു സൂര്യനെ ചേർക്കൂ" }), t("Make raindrops from blue paper", { ta: "நீலக் காகிதத்தில் மழைத்துளிகள் செய்யுங்கள்", hi: "नीले कागज़ से बारिश की बूँदें बनाओ", te: "నీలం కాగితంతో వాన చినుకులు తయారు చెయ్యి", kn: "ನೀಲಿ ಕಾಗದದಿಂದ ಮಳೆಹನಿಗಳನ್ನು ಮಾಡು", ml: "നീല കടലാസ് കൊണ്ട് മഴത്തുള്ളികൾ ഉണ്ടാക്കൂ" }), t("Make a tiny rainbow too", { ta: "ஒரு குட்டி வானவில்லும் செய்யுங்கள்", hi: "एक छोटा इंद्रधनुष भी बनाओ", te: "ఒక చిన్న ఇంద్రధనుస్సు కూడా తయారు చెయ్యి", kn: "ಒಂದು ಪುಟ್ಟ ಕಾಮನಬಿಲ್ಲನ್ನೂ ಮಾಡು", ml: "ഒരു കുഞ്ഞു മഴവില്ലും ഉണ്ടാക്കൂ" }), t("Give it a pot of gold", { ta: "அதற்கு ஒரு தங்கப் பானை கொடுங்கள்", hi: "इसके पास सोने का घड़ा रखो", te: "దానికి ఒక బంగారు కుండ పెట్టు", kn: "ಅದಕ್ಕೆ ಒಂದು ಚಿನ್ನದ ಮಡಕೆ ಕೊಡು", ml: "അതിന് ഒരു പാത്രം സ്വർണ്ണം കൊടുക്കൂ" })],
      makerTips: [t("Tear slowly, pinching close to your fingers.", { ta: "விரல்களுக்கு அருகில் பிடித்து மெதுவாகக் கிழியுங்கள்.", hi: "धीरे-धीरे फाड़ो, उंगलियों के पास से पकड़कर।", te: "వేళ్ళకు దగ్గరగా పట్టుకుని నెమ్మదిగా చింపు.", kn: "ಬೆರಳುಗಳ ಹತ್ತಿರ ಹಿಡಿದು ನಿಧಾನವಾಗಿ ಹರಿ.", ml: "വിരലുകൾക്ക് അടുത്ത് പിടിച്ച് പതുക്കെ കീറൂ." }), t("Overlap the pieces so no paper shows through.", { ta: "அடியில் காகிதம் தெரியாதபடி துண்டுகளை ஒன்றன்மேல் ஒன்றாக வையுங்கள்.", hi: "टुकड़ों को एक-दूसरे पर थोड़ा चढ़ाओ ताकि बीच में कागज़ न दिखे।", te: "కింద కాగితం కనిపించకుండా ముక్కలను ఒకదానిపై ఒకటి పెట్టు.", kn: "ಕಾಗದ ಕಾಣದಂತೆ ಚೂರುಗಳನ್ನು ಒಂದರ ಮೇಲೊಂದು ಇಡು.", ml: "അടിയിലെ കടലാസ് കാണാതിരിക്കാൻ കഷണങ്ങൾ ഒന്നിനുമേൽ ഒന്നായി വെക്കൂ." }), t("Put glue on the paper, not on the tiny pieces.", { ta: "சின்னத் துண்டுகளில் அல்ல, காகிதத்தில் பசை தடவுங்கள்.", hi: "गोंद कागज़ पर लगाओ, छोटे टुकड़ों पर नहीं।", te: "చిన్న ముక్కల మీద కాదు, కాగితం మీద జిగురు రాయి.", kn: "ಅಂಟನ್ನು ಸಣ್ಣ ಚೂರುಗಳಿಗೆ ಅಲ್ಲ, ಕಾಗದಕ್ಕೆ ಹಚ್ಚು.", ml: "പശ ചെറിയ കഷണങ്ങളിലല്ല, കടലാസിൽ തേക്കൂ." })],
      badge: badge("badge-rainbow-maker", t("Rainbow Maker", "வானவில் சிற்பி", { hi: "इंद्रधनुष मेकर", te: "ఇంద్రధనుస్సు తయారీదారు", kn: "ಕಾಮನಬಿಲ್ಲು ತಯಾರಕ", ml: "മഴവില്ല് നിർമ്മാതാവ്" }), "🌈"),
      tint: [0xFFFFF4D6, 0xFFFFE9B8],
    },
  );
}

// ---------- Woven Sea Turtle ----------

function wovenSeaTurtle(): CraftActivity {
  const id = "woven-sea-turtle";
  let n = 0;
  const s = (voice: LText, text: LText, sc: CraftScene) => step(id, ++n, voice, text, sc);
  const shell = oval(GREEN, 0.22, 0.28, 0.72, 0.72);
  /** A woven strip across the shell; [slide] animates it sliding in from the left. */
  const strip = (y: number, color: number, opts: { slide?: boolean } = {}) =>
  opts.slide ? shape(color, rect(-0.45, y, 0.05, y + 0.06), { to: rect(0.22, y, 0.72, y + 0.06) }) : shape(color, rect(0.22, y, 0.72, y + 0.06));
  const flippers = [
    oval(GREEN_DARK, 0.2, 0.2, 0.32, 0.32),
    oval(GREEN_DARK, 0.6, 0.2, 0.72, 0.32),
    oval(GREEN_DARK, 0.2, 0.68, 0.32, 0.8),
    oval(GREEN_DARK, 0.6, 0.68, 0.72, 0.8),
  ]
  const head = oval(GREEN_DARK, 0.7, 0.42, 0.86, 0.58);
  return activity(
    {
      id: id,
      title: t("Woven Sea Turtle", "பின்னிய கடல் ஆமை", { hi: "बुना हुआ समुद्री कछुआ", te: "అల్లిన సముద్ర తాబేలు", kn: "ನೇಯ್ದ ಕಡಲಾಮೆ", ml: "നെയ്ത കടലാമ" }),
      icon: "🐢",
      category: ActivityCategory.CutAndCreate,
      ageBand: age(6, 10),
      durationMin: 25,
      difficulty: ActivityDifficulty.Medium,
      thumbnail: ActivityMediaRegistry.thumbnailKey(id),
      heroImage: ActivityMediaRegistry.heroKey(id),
      tagline: t("Weave a shell full of colour!", "வண்ண ஓட்டைப் பின்னு!", { hi: "रंगों से भरा खोल बुनो!", te: "రంగులతో నిండిన చిప్ప అల్లు!", kn: "ಬಣ್ಣ ತುಂಬಿದ ಚಿಪ್ಪನ್ನು ನೇಯು!", ml: "നിറങ്ങൾ നിറഞ്ഞ ഒരു തോട് നെയ്യൂ!" }),
      skills: [t("Weaving", "பின்னுதல்", { hi: "बुनाई", te: "అల్లడం", kn: "ನೇಯ್ಗೆ", ml: "നെയ്ത്ത്" }), t("Patterns", "வடிவ அமைப்பு", { hi: "पैटर्न", te: "నమూనాలు", kn: "ವಿನ್ಯಾಸಗಳು", ml: "ഡിസൈനുകൾ" }), t("Cutting", "வெட்டுதல்", { hi: "काटना", te: "కత్తిరించడం", kn: "ಕತ್ತರಿಸುವುದು", ml: "മുറിക്കൽ" })],
      safety: safety({ scissors: true, glue: true, adultHelp: AdultHelp.Recommended }),
      materials: [
        material("green-card", t("Green card", "பச்சை அட்டை", { hi: "हरा कार्ड", te: "ఆకుపచ్చ అట్ట", kn: "ಹಸಿರು ಕಾರ್ಡ್", ml: "പച്ച കാർഡ്" }), "🟩", { substitutes: [t("A paper plate", { ta: "ஒரு காகிதத் தட்டு", hi: "एक कागज़ की प्लेट", te: "ఒక కాగితపు ప్లేట్", kn: "ಒಂದು ಕಾಗದದ ತಟ್ಟೆ", ml: "ഒരു പേപ്പർ പ്ലേറ്റ്" }), t("Thick paper", { ta: "தடிமனான காகிதம்", hi: "मोटा कागज़", te: "మందపాటి కాగితం", kn: "ದಪ್ಪ ಕಾಗದ", ml: "കട്ടിയുള്ള കടലാസ്" })] }),
        material("paper-strips", t("Paper strips", "காகிதப் பட்டைகள்", { hi: "कागज़ की पट्टियाँ", te: "కాగితపు పట్టీలు", kn: "ಕಾಗದದ ಪಟ್ಟಿಗಳು", ml: "കടലാസ് നാടകൾ" }), "🎏", { substitutes: [t("Ribbon", { ta: "ரிப்பன்", hi: "रिबन", te: "రిబ్బన్", kn: "ರಿಬ್ಬನ್", ml: "റിബൺ" }), t("Wool", { ta: "கம்பளி நூல்", hi: "ऊन", te: "ఉన్ని దారం", kn: "ಉಣ್ಣೆ", ml: "കമ്പിളിനൂൽ" })] }),
        material("scissors", t("Child scissors", "குழந்தைக் கத்தரிக்கோல்", { hi: "बच्चों की कैंची", te: "పిల్లల కత్తెర", kn: "ಮಕ್ಕಳ ಕತ್ತರಿ", ml: "കുട്ടികളുടെ കത്രിക" }), "✂️", { substitutes: [t("Ask a grown-up to cut", { ta: "வெட்ட ஒரு பெரியவரிடம் கேளுங்கள்", hi: "किसी बड़े से काटने को कहो", te: "కత్తిరించమని పెద్దవాళ్ళను అడుగు", kn: "ಕತ್ತರಿಸಲು ಹಿರಿಯರನ್ನು ಕೇಳು", ml: "മുറിക്കാൻ ഒരു മുതിർന്നയാളോട് പറയൂ" })] }),
        material("glue", t("Glue stick", "பசை", { hi: "ग्लू स्टिक", te: "గ్లూ స్టిక్", kn: "ಅಂಟು ಕಡ್ಡಿ", ml: "പശ സ്റ്റിക്ക്" }), "🧴", { substitutes: [t("Tape", { ta: "டேப்", hi: "टेप", te: "టేప్", kn: "ಟೇಪ್", ml: "ടേപ്പ്" })] }),
      ],
      steps: [
        s(
          t("Draw a big oval shell and cut it out.", { ta: "ஒரு பெரிய முட்டை வடிவ ஓடு வரைந்து வெட்டி எடுங்கள்.", hi: "एक बड़ा अंडाकार खोल बनाओ और उसे काट लो।", te: "పెద్ద అండాకార చిప్ప గీసి, కత్తిరించు.", kn: "ದೊಡ್ಡ ಅಂಡಾಕಾರದ ಚಿಪ್ಪು ಬರೆದು ಕತ್ತರಿಸು.", ml: "ഒരു വലിയ ഓവൽ തോട് വരച്ച് മുറിച്ചെടുക്കൂ." }),
          t("Ask a grown-up to help with cutting.", { ta: "வெட்டுவதற்கு ஒரு பெரியவரின் உதவியைக் கேளுங்கள்.", hi: "काटने में किसी बड़े की मदद लो।", te: "కత్తిరించడానికి పెద్దవాళ్ళ సహాయం అడుగు.", kn: "ಕತ್ತರಿಸಲು ಹಿರಿಯರ ಸಹಾಯ ಕೇಳು.", ml: "മുറിക്കാൻ ഒരു മുതിർന്നയാളുടെ സഹായം ചോദിക്കൂ." }),
          scene(shape(WHITE, rect(0.15, 0.2, 0.8, 0.8)), oval(GREEN, 0.22, 0.28, 0.72, 0.72, { appears: true }), hand(0.22, 0.5, 0.47, 0.28), glow(0.47, 0.5, 0.3)),
        ),
        s(
          t("Cut slits across the shell.", { ta: "ஓட்டின் குறுக்கே கீறல்கள் வெட்டுங்கள்.", hi: "खोल पर आर-पार चीरे काटो।", te: "చిప్పకు అడ్డంగా చీలికలు కత్తిరించు.", kn: "ಚಿಪ್ಪಿನ ಅಡ್ಡಲಾಗಿ ಸೀಳುಗಳನ್ನು ಕತ್ತರಿಸು.", ml: "തോടിന് കുറുകെ വിടവുകൾ മുറിക്കൂ." }),
          t("Make three cuts that don't reach the edges.", { ta: "ஓரங்களைத் தொடாதபடி மூன்று கீறல்கள் செய்யுங்கள்.", hi: "तीन चीरे काटो जो किनारों तक न पहुँचें।", te: "అంచుల దాకా వెళ్ళని మూడు చీలికలు చెయ్యి.", kn: "ಅಂಚುಗಳನ್ನು ಮುಟ್ಟದ ಮೂರು ಸೀಳುಗಳನ್ನು ಮಾಡು.", ml: "അരികുകൾ വരെ എത്താത്ത മൂന്ന് മുറിവുകൾ ഉണ്ടാക്കൂ." }),
          scene(shell, fold(0.3, 0.4, 0.64, 0.4), fold(0.27, 0.5, 0.67, 0.5), fold(0.3, 0.6, 0.64, 0.6), hand(0.3, 0.4, 0.64, 0.4)),
        ),
        s(
          t("Weave the first strip over and under.", { ta: "முதல் பட்டையை மேலும் கீழுமாகப் பின்னுங்கள்.", hi: "पहली पट्टी को ऊपर-नीचे करके बुनो।", te: "మొదటి పట్టీని పైనుండి, కిందనుండి అల్లు.", kn: "ಮೊದಲ ಪಟ್ಟಿಯನ್ನು ಮೇಲೆ-ಕೆಳಗೆ ನೇಯು.", ml: "ആദ്യത്തെ നാട മുകളിലൂടെയും താഴെയൂടെയും നെയ്യൂ." }),
          t("Over, under, over, under!", { ta: "மேலே, கீழே, மேலே, கீழே!", hi: "ऊपर, नीचे, ऊपर, नीचे!", te: "పైన, కింద, పైన, కింద!", kn: "ಮೇಲೆ, ಕೆಳಗೆ, ಮೇಲೆ, ಕೆಳಗೆ!", ml: "മുകളിൽ, താഴെ, മുകളിൽ, താഴെ!" }),
          scene(shell, strip(0.37, YELLOW, { slide: true }), arrow(0.05, 0.33, 0.4, 0.33, 0.2), hand(0.02, 0.4, 0.38, 0.4)),
        ),
        s(
          t("Weave more strips in other colours.", { ta: "வேறு வண்ணப் பட்டைகளையும் பின்னுங்கள்.", hi: "दूसरे रंगों की और पट्टियाँ बुनो।", te: "వేరే రంగుల పట్టీలు ఇంకా అల్లు.", kn: "ಬೇರೆ ಬಣ್ಣಗಳ ಇನ್ನಷ್ಟು ಪಟ್ಟಿಗಳನ್ನು ನೇಯು.", ml: "മറ്റ് നിറങ്ങളിലുള്ള നാടകളും നെയ്യൂ." }),
          t("Try a different colour each time.", { ta: "ஒவ்வொரு முறையும் வேறு வண்ணம் முயற்சி செய்யுங்கள்.", hi: "हर बार अलग रंग आज़माओ।", te: "ప్రతిసారీ వేరే రంగు ప్రయత్నించు.", kn: "ಪ್ರತಿ ಸಲ ಬೇರೆ ಬಣ್ಣ ಪ್ರಯತ್ನಿಸು.", ml: "ഓരോ തവണയും വേറൊരു നിറം പരീക്ഷിക്കൂ." }),
          scene(shell, strip(0.37, YELLOW), strip(0.47, ORANGE, { slide: true }), strip(0.57, BLUE, { slide: true }), hand(0.02, 0.52, 0.38, 0.55)),
        ),
        s(
          t("Glue on a head and four flippers.", { ta: "ஒரு தலையும் நான்கு துடுப்புக் கால்களும் ஒட்டுங்கள்.", hi: "एक सिर और चार फ़्लिपर चिपकाओ।", te: "ఒక తల, నాలుగు ఈత కాళ్ళు అతికించు.", kn: "ಒಂದು ತಲೆ ಮತ್ತು ನಾಲ್ಕು ಈಜುರೆಕ್ಕೆಗಳನ್ನು ಅಂಟಿಸು.", ml: "ഒരു തലയും നാല് തുഴക്കാലുകളും ഒട്ടിക്കൂ." }),
          t("Stick them around the shell.", { ta: "அவற்றை ஓட்டைச் சுற்றி ஒட்டுங்கள்.", hi: "इन्हें खोल के चारों ओर चिपकाओ।", te: "వాటిని చిప్ప చుట్టూ అతికించు.", kn: "ಅವುಗಳನ್ನು ಚಿಪ್ಪಿನ ಸುತ್ತ ಅಂಟಿಸು.", ml: "അവ തോടിന് ചുറ്റും ഒട്ടിക്കൂ." }),
          scene(
            [shell, strip(0.37, YELLOW), strip(0.47, ORANGE), strip(0.57, BLUE)], flippers.map((it) => cp(it, { appears: true })), cp(head, { appears: true }),
            [hand(0.9, 0.5, 0.8, 0.5), glow(0.78, 0.5, 0.12)],
          ),
        ),
        s(
          t("Draw two eyes on the head.", { ta: "தலையில் இரண்டு கண்கள் வரையுங்கள்.", hi: "सिर पर दो आँखें बनाओ।", te: "తల మీద రెండు కళ్ళు గీయి.", kn: "ತಲೆಯ ಮೇಲೆ ಎರಡು ಕಣ್ಣುಗಳನ್ನು ಬರೆ.", ml: "തലയിൽ രണ്ട് കണ്ണുകൾ വരയ്ക്കൂ." }),
          t("Your turtle can see now!", { ta: "இப்போது உங்கள் ஆமைக்குக் கண் தெரியும்!", hi: "अब तुम्हारा कछुआ देख सकता है!", te: "ఇప్పుడు నీ తాబేలు చూడగలదు!", kn: "ಈಗ ನಿನ್ನ ಆಮೆಗೆ ಕಣ್ಣು ಕಾಣುತ್ತದೆ!", ml: "ഇപ്പോൾ നിന്റെ ആമയ്ക്ക് കാണാം!" }),
          scene(
            [shell, strip(0.37, YELLOW), strip(0.47, ORANGE), strip(0.57, BLUE)], flippers, head,
            [oval(INK, 0.79, 0.45, 0.82, 0.48, { appears: true }), oval(INK, 0.79, 0.52, 0.82, 0.55, { appears: true })],
            [hand(0.9, 0.4, 0.81, 0.47)],
          ),
        ),
        s(
          t("Trim any long strip ends. Swim, turtle, swim!", { ta: "நீண்ட பட்டை முனைகளை வெட்டி விடுங்கள். நீந்து, ஆமையே, நீந்து!", hi: "पट्टियों के लंबे सिरे काट दो। तैरो, कछुए, तैरो!", te: "పొడవుగా ఉన్న పట్టీ చివరలను కత్తిరించు. ఈదు, తాబేలూ, ఈదు!", kn: "ಉದ್ದವಾದ ಪಟ್ಟಿಯ ತುದಿಗಳನ್ನು ಕತ್ತರಿಸು. ಈಜು, ಆಮೆ, ಈಜು!", ml: "നീണ്ടുനിൽക്കുന്ന നാടയറ്റങ്ങൾ വെട്ടിയൊതുക്കൂ. നീന്തൂ, ആമേ, നീന്തൂ!" }),
          t("Tidy the edges and show your turtle.", { ta: "ஓரங்களைச் சீராக்கி உங்கள் ஆமையைக் காட்டுங்கள்.", hi: "किनारों को साफ़ करो और अपना कछुआ दिखाओ।", te: "అంచులను చక్కగా సరిచేసి, నీ తాబేలును చూపించు.", kn: "ಅಂಚುಗಳನ್ನು ಅಚ್ಚುಕಟ್ಟು ಮಾಡಿ ನಿನ್ನ ಆಮೆಯನ್ನು ತೋರಿಸು.", ml: "അരികുകൾ വൃത്തിയാക്കി നിന്റെ ആമയെ കാണിക്കൂ." }),
          scene(
            [shell, strip(0.37, YELLOW), strip(0.47, ORANGE), strip(0.57, BLUE), ...flippers, head].map((it) => cp(it, { to: shift(it.points, 0.06, 0) })),
            [sparkle(0.25, 0.2), sparkle(0.85, 0.3), arrow(0.3, 0.86, 0.7, 0.86, 0.2)],
          ),
        ),
      ],
      expectedFeatures: ["turtle-like body", "shell area", "visible woven strips"],
      bonusIdeas: [t("Make a baby turtle", { ta: "ஒரு குட்டி ஆமை செய்யுங்கள்", hi: "एक बेबी कछुआ बनाओ", te: "ఒక పిల్ల తాబేలు తయారు చెయ్యి", kn: "ಒಂದು ಮರಿ ಆಮೆ ಮಾಡು", ml: "ഒരു കുഞ്ഞു ആമയെ ഉണ്ടാക്കൂ" }), t("Draw an ocean for it", { ta: "அதற்கு ஒரு கடல் வரையுங்கள்", hi: "इसके लिए एक समुद्र बनाओ", te: "దాని కోసం ఒక సముద్రం గీయి", kn: "ಅದಕ್ಕಾಗಿ ಒಂದು ಸಮುದ್ರ ಬರೆ", ml: "അതിനായി ഒരു കടൽ വരയ്ക്കൂ" }), t("Weave a pattern: two colours taking turns", { ta: "ஒரு வடிவம் பின்னுங்கள்: இரண்டு வண்ணங்கள் மாறி மாறி", hi: "एक पैटर्न बुनो: दो रंग बारी-बारी से", te: "ఒక నమూనా అల్లు: రెండు రంగులు వంతులవారీగా", kn: "ಒಂದು ವಿನ್ಯಾಸ ನೇಯು: ಎರಡು ಬಣ್ಣಗಳು ಸರದಿಯಲ್ಲಿ", ml: "ഒരു ഡിസൈൻ നെയ്യൂ: രണ്ട് നിറങ്ങൾ മാറിമാറി" }), t("Make a fish friend", { ta: "ஒரு மீன் நண்பனைச் செய்யுங்கள்", hi: "एक मछली दोस्त बनाओ", te: "ఒక చేప స్నేహితుడిని తయారు చెయ్యి", kn: "ಒಂದು ಮೀನು ಗೆಳೆಯನನ್ನು ಮಾಡು", ml: "ഒരു മീൻ കൂട്ടുകാരനെ ഉണ്ടാക്കൂ" })],
      makerTips: [t("Push each strip close to the one before it.", { ta: "ஒவ்வொரு பட்டையையும் முந்தையதன் அருகே நெருக்கித் தள்ளுங்கள்.", hi: "हर पट्टी को पिछली पट्टी के पास सरकाओ।", te: "ప్రతి పట్టీని ముందు పట్టీకి దగ్గరగా నెట్టు.", kn: "ಪ್ರತಿ ಪಟ್ಟಿಯನ್ನು ಹಿಂದಿನದರ ಹತ್ತಿರಕ್ಕೆ ತಳ್ಳು.", ml: "ഓരോ നാടയും മുമ്പത്തേതിനോട് ചേർത്ത് തള്ളിവെക്കൂ." }), t("Start the next strip the opposite way: under first.", { ta: "அடுத்த பட்டையை எதிர் வழியில் தொடங்குங்கள்: முதலில் கீழே.", hi: "अगली पट्टी उल्टी तरह से शुरू करो: पहले नीचे।", te: "తర్వాతి పట్టీని వ్యతిరేకంగా మొదలుపెట్టు: ముందు కింద నుండి.", kn: "ಮುಂದಿನ ಪಟ್ಟಿಯನ್ನು ವಿರುದ್ಧವಾಗಿ ಶುರುಮಾಡು: ಮೊದಲು ಕೆಳಗೆ.", ml: "അടുത്ത നാട എതിർ രീതിയിൽ തുടങ്ങൂ: ആദ്യം താഴെ." }), t("Leave a border when cutting slits so the shell stays strong.", { ta: "ஓடு உறுதியாக இருக்க, கீறல் வெட்டும்போது ஓரத்தில் இடம் விடுங்கள்.", hi: "चीरे काटते समय किनारा छोड़ो ताकि खोल मज़बूत रहे।", te: "చిప్ప గట్టిగా ఉండేలా, చీలికలు కత్తిరించేటప్పుడు అంచు వదులు.", kn: "ಚಿಪ್ಪು ಗಟ್ಟಿಯಾಗಿರಲು ಸೀಳು ಕತ್ತರಿಸುವಾಗ ಅಂಚು ಬಿಡು.", ml: "തോട് ഉറപ്പോടെ നിൽക്കാൻ വിടവുകൾ മുറിക്കുമ്പോൾ ഒരു അരിക് വിടൂ." })],
      badge: badge("badge-turtle-weaver", t("Turtle Weaver", "ஆமை நெசவாளர்", { hi: "कछुआ बुनकर", te: "తాబేలు అల్లికదారు", kn: "ಆಮೆ ನೇಕಾರ", ml: "ആമ നെയ്ത്തുകാരൻ" }), "🐢"),
      tint: [0xFFE3F8EF, 0xFFD3E6FF],
    },
  );
}

// ---------- Cardboard Robot ----------

function cardboardRobot(): CraftActivity {
  const id = "cardboard-robot";
  let n = 0;
  const s = (voice: LText, text: LText, sc: CraftScene) => step(id, ++n, voice, text, sc);
  const body = shape(CARDBOARD, rect(0.32, 0.38, 0.68, 0.72));
  const head = shape(CARDBOARD_DARK, rect(0.4, 0.16, 0.6, 0.36));
  const armL = shape(GREY, rect(0.18, 0.42, 0.32, 0.48));
  const armR = shape(GREY, rect(0.68, 0.42, 0.82, 0.48));
  const legL = shape(GREY, rect(0.38, 0.72, 0.46, 0.88));
  const legR = shape(GREY, rect(0.54, 0.72, 0.62, 0.88));
  const eyes = [oval(WHITE, 0.43, 0.21, 0.48, 0.26), oval(WHITE, 0.52, 0.21, 0.57, 0.26)];
  const buttons = [oval(RED, 0.4, 0.46, 0.46, 0.52), oval(YELLOW, 0.54, 0.46, 0.6, 0.52), oval(BLUE, 0.47, 0.58, 0.53, 0.64)];
  return activity(
    {
      id: id,
      title: t("Cardboard Robot", "அட்டை ரோபோ", { hi: "गत्ते का रोबोट", te: "అట్టపెట్టె రోబో", kn: "ರಟ್ಟಿನ ರೋಬೋಟ್", ml: "കാർഡ്ബോർഡ് റോബോട്ട്" }),
      icon: "🤖",
      category: ActivityCategory.RecycleAndCreate,
      ageBand: age(5, 11),
      durationMin: 30,
      difficulty: ActivityDifficulty.Medium,
      thumbnail: ActivityMediaRegistry.thumbnailKey(id),
      heroImage: ActivityMediaRegistry.heroKey(id),
      tagline: t("Turn old boxes into a robot friend!", "பழைய பெட்டிகளை ரோபோ நண்பனாக்கு!", { hi: "पुराने डिब्बों को रोबोट दोस्त में बदलो!", te: "పాత పెట్టెలను రోబో స్నేహితుడిగా మార్చు!", kn: "ಹಳೆಯ ಪೆಟ್ಟಿಗೆಗಳನ್ನು ರೋಬೋಟ್ ಗೆಳೆಯನನ್ನಾಗಿ ಮಾಡು!", ml: "പഴയ പെട്ടികളെ ഒരു റോബോട്ട് കൂട്ടുകാരനാക്കൂ!" }),
      skills: [t("Recycling", "மறுபயன்பாடு", { hi: "रीसाइक्लिंग", te: "రీసైక్లింగ్", kn: "ಮರುಬಳಕೆ", ml: "പുനരുപയോഗം" }), t("Building", "கட்டுதல்", { hi: "बनाना", te: "నిర్మించడం", kn: "ಕಟ್ಟುವುದು", ml: "നിർമ്മാണം" }), t("Imagination", "கற்பனை", { hi: "कल्पना", te: "ఊహాశక్తి", kn: "ಕಲ್ಪನೆ", ml: "ഭാവന" })],
      safety: safety({ scissors: true, glue: true, adultHelp: AdultHelp.Required }),
      materials: [
        material("big-box", t("A box for the body", "உடலுக்கு ஒரு பெட்டி", { hi: "शरीर के लिए एक डिब्बा", te: "శరీరం కోసం ఒక పెట్టె", kn: "ದೇಹಕ್ಕಾಗಿ ಒಂದು ಪೆಟ್ಟಿಗೆ", ml: "ശരീരത്തിന് ഒരു പെട്ടി" }), "📦", { substitutes: [t("A cereal box", { ta: "ஒரு சீரியல் பெட்டி", hi: "सीरियल का डिब्बा", te: "ఒక సీరియల్ పెట్టె", kn: "ಒಂದು ಸೀರಿಯಲ್ ಪೆಟ್ಟಿಗೆ", ml: "ഒരു സീരിയൽ പെട്ടി" }), t("A tissue box", { ta: "ஒரு டிஷ்யூ பெட்டி", hi: "टिशू का डिब्बा", te: "ఒక టిష్యూ పెట్టె", kn: "ಒಂದು ಟಿಶ್ಯೂ ಪೆಟ್ಟಿಗೆ", ml: "ഒരു ടിഷ്യൂ പെട്ടി" })] }),
        material("small-box", t("A small box for the head", "தலைக்கு சிறிய பெட்டி", { hi: "सिर के लिए एक छोटा डिब्बा", te: "తల కోసం ఒక చిన్న పెట్టె", kn: "ತಲೆಗಾಗಿ ಒಂದು ಸಣ್ಣ ಪೆಟ್ಟಿಗೆ", ml: "തലയ്ക്ക് ഒരു ചെറിയ പെട്ടി" }), "🧃", { substitutes: [t("A juice carton", { ta: "ஒரு ஜூஸ் அட்டைப்பெட்டி", hi: "जूस का डिब्बा", te: "ఒక జ్యూస్ డబ్బా", kn: "ಒಂದು ಜ್ಯೂಸ್ ಪೊಟ್ಟಣ", ml: "ഒരു ജ്യൂസ് കാർട്ടൺ" }), t("A paper cup", { ta: "ஒரு காகிதக் கோப்பை", hi: "कागज़ का कप", te: "ఒక కాగితపు కప్పు", kn: "ಒಂದು ಕಾಗದದ ಲೋಟ", ml: "ഒരു പേപ്പർ കപ്പ്" })] }),
        material("tubes", t("Paper tubes", "காகிதக் குழாய்கள்", { hi: "कागज़ की नलियाँ", te: "కాగితపు గొట్టాలు", kn: "ಕಾಗದದ ಕೊಳವೆಗಳು", ml: "കടലാസ് കുഴലുകൾ" }), "🧻", { substitutes: [t("Rolled-up paper", { ta: "சுருட்டிய காகிதம்", hi: "लपेटा हुआ कागज़", te: "చుట్టిన కాగితం", kn: "ಸುತ್ತಿದ ಕಾಗದ", ml: "ചുരുട്ടിയ കടലാസ്" }), t("Card strips", { ta: "அட்டைப் பட்டைகள்", hi: "कार्ड की पट्टियाँ", te: "అట్ట పట్టీలు", kn: "ಕಾರ್ಡ್ ಪಟ್ಟಿಗಳು", ml: "കാർഡ് നാടകൾ" })] }),
        material("caps", t("Bottle caps", "பாட்டில் மூடிகள்", { hi: "बोतल के ढक्कन", te: "సీసా మూతలు", kn: "ಬಾಟಲಿ ಮುಚ್ಚಳಗಳು", ml: "കുപ്പി അടപ്പുകൾ" }), "🔘", { optional: true, substitutes: [t("Paper circles", { ta: "காகித வட்டங்கள்", hi: "कागज़ के गोले", te: "కాగితపు వృత్తాలు", kn: "ಕಾಗದದ ವೃತ್ತಗಳು", ml: "കടലാസ് വട്ടങ്ങൾ" }), t("Buttons", { ta: "பொத்தான்கள்", hi: "बटन", te: "బొత్తాలు", kn: "ಗುಂಡಿಗಳು", ml: "ബട്ടണുകൾ" })] }),
        material("tape", t("Tape or glue", "டேப் அல்லது பசை", { hi: "टेप या गोंद", te: "టేప్ లేదా జిగురు", kn: "ಟೇಪ್ ಅಥವಾ ಅಂಟು", ml: "ടേപ്പ് അല്ലെങ്കിൽ പശ" }), "🩹"),
      ],
      steps: [
        s(
          t("Find a box for the robot's body.", { ta: "ரோபோவின் உடலுக்கு ஒரு பெட்டியைத் தேடுங்கள்.", hi: "रोबोट के शरीर के लिए एक डिब्बा ढूँढो।", te: "రోబో శరీరం కోసం ఒక పెట్టె వెతుకు.", kn: "ರೋಬೋಟ್‌ನ ದೇಹಕ್ಕಾಗಿ ಒಂದು ಪೆಟ್ಟಿಗೆ ಹುಡುಕು.", ml: "റോബോട്ടിന്റെ ശരീരത്തിന് ഒരു പെട്ടി കണ്ടെത്തൂ." }),
          t("Any box will do!", { ta: "எந்தப் பெட்டியும் போதும்!", hi: "कोई भी डिब्बा चलेगा!", te: "ఏ పెట్టె అయినా సరిపోతుంది!", kn: "ಯಾವ ಪೆಟ್ಟಿಗೆಯಾದರೂ ಸರಿ!", ml: "ഏത് പെട്ടിയും മതി!" }),
          scene(shape(CARDBOARD, rect(0.42, 0.48, 0.58, 0.62), { to: rect(0.32, 0.38, 0.68, 0.72) }), glow(0.5, 0.55, 0.28)),
        ),
        s(
          t("Stick a smaller box on top for the head.", { ta: "தலைக்காக மேலே ஒரு சின்னப் பெட்டியை ஒட்டுங்கள்.", hi: "सिर के लिए ऊपर एक छोटा डिब्बा चिपकाओ।", te: "తల కోసం పైన ఒక చిన్న పెట్టె అతికించు.", kn: "ತಲೆಗಾಗಿ ಮೇಲೆ ಒಂದು ಸಣ್ಣ ಪೆಟ್ಟಿಗೆ ಅಂಟಿಸು.", ml: "തലയ്ക്കായി മുകളിൽ ഒരു ചെറിയ പെട്ടി ഒട്ടിക്കൂ." }),
          t("Tape it on firmly.", { ta: "அதை நன்றாக டேப் போட்டு ஒட்டுங்கள்.", hi: "इसे मज़बूती से टेप करो।", te: "గట్టిగా టేప్ వేయి.", kn: "ಅದನ್ನು ಗಟ್ಟಿಯಾಗಿ ಟೇಪ್ ಹಚ್ಚಿ ಅಂಟಿಸು.", ml: "അത് ഉറപ്പിച്ച് ടേപ്പ് ഒട്ടിക്കൂ." }),
          scene(body, shape(CARDBOARD_DARK, rect(0.7, 0.04, 0.9, 0.24), { to: rect(0.4, 0.16, 0.6, 0.36) }), arrow(0.82, 0.28, 0.6, 0.3, 0.3), hand(0.9, 0.16, 0.6, 0.26)),
        ),
        s(
          t("Add tubes for arms.", { ta: "கைகளுக்குக் குழாய்களைச் சேருங்கள்.", hi: "बाहों के लिए नलियाँ लगाओ।", te: "చేతుల కోసం గొట్టాలు జోడించు.", kn: "ಕೈಗಳಿಗಾಗಿ ಕೊಳವೆಗಳನ್ನು ಸೇರಿಸು.", ml: "കൈകൾക്കായി കുഴലുകൾ ചേർക്കൂ." }),
          t("One on each side.", { ta: "ஒவ்வொரு பக்கமும் ஒன்று.", hi: "हर तरफ़ एक।", te: "ప్రతి వైపు ఒకటి.", kn: "ಪ್ರತಿ ಬದಿಗೆ ಒಂದೊಂದು.", ml: "ഓരോ വശത്തും ഒന്ന്." }),
          scene(body, head, shape(GREY, rect(0.4, 0.8, 0.54, 0.86), { to: rect(0.18, 0.42, 0.32, 0.48) }), shape(GREY, rect(0.46, 0.88, 0.6, 0.94), { to: rect(0.68, 0.42, 0.82, 0.48) }), hand(0.5, 0.9, 0.76, 0.46)),
        ),
        s(
          t("Add two legs at the bottom.", { ta: "கீழே இரண்டு கால்கள் சேருங்கள்.", hi: "नीचे दो पैर लगाओ।", te: "కింద రెండు కాళ్ళు జోడించు.", kn: "ಕೆಳಗೆ ಎರಡು ಕಾಲುಗಳನ್ನು ಸೇರಿಸು.", ml: "താഴെ രണ്ട് കാലുകൾ ചേർക്കൂ." }),
          t("Now it can stand!", { ta: "இப்போது அது நிற்கும்!", hi: "अब यह खड़ा हो सकता है!", te: "ఇప్పుడు అది నిలబడగలదు!", kn: "ಈಗ ಅದು ನಿಲ್ಲಬಲ್ಲದು!", ml: "ഇപ്പോൾ അതിന് നിൽക്കാം!" }),
          scene(body, head, armL, armR, cp(legL, { appears: true }), cp(legR, { appears: true }), hand(0.7, 0.9, 0.6, 0.82), glow(0.5, 0.8, 0.14)),
        ),
        s(
          t("Give your robot eyes.", { ta: "உங்கள் ரோபோவுக்குக் கண்கள் கொடுங்கள்.", hi: "अपने रोबोट को आँखें दो।", te: "నీ రోబోకు కళ్ళు పెట్టు.", kn: "ನಿನ್ನ ರೋಬೋಟ್‌ಗೆ ಕಣ್ಣುಗಳನ್ನು ಕೊಡು.", ml: "നിന്റെ റോബോട്ടിന് കണ്ണുകൾ കൊടുക്കൂ." }),
          t("Bottle caps or paper circles work great.", { ta: "பாட்டில் மூடிகள் அல்லது காகித வட்டங்கள் அருமையாக இருக்கும்.", hi: "बोतल के ढक्कन या कागज़ के गोले बढ़िया रहेंगे।", te: "సీసా మూతలు లేదా కాగితపు వృత్తాలు బాగా పనిచేస్తాయి.", kn: "ಬಾಟಲಿ ಮುಚ್ಚಳ ಅಥವಾ ಕಾಗದದ ವೃತ್ತಗಳು ಚೆನ್ನಾಗಿರುತ್ತವೆ.", ml: "കുപ്പി അടപ്പുകളോ കടലാസ് വട്ടങ്ങളോ നന്നായിരിക്കും." }),
          scene([body, head, armL, armR, legL, legR], eyes.map((it) => cp(it, { appears: true })), [hand(0.75, 0.12, 0.55, 0.23)]),
        ),
        s(
          t("Add buttons and dials.", { ta: "பொத்தான்களும் சுழல் குமிழ்களும் சேருங்கள்.", hi: "बटन और डायल लगाओ।", te: "బటన్లు, డయల్స్ జోడించు.", kn: "ಗುಂಡಿಗಳು ಮತ್ತು ಡಯಲ್‌ಗಳನ್ನು ಸೇರಿಸು.", ml: "ബട്ടണുകളും ഡയലുകളും ചേർക്കൂ." }),
          t("Robots love buttons!", { ta: "ரோபோக்களுக்குப் பொத்தான்கள் ரொம்பப் பிடிக்கும்!", hi: "रोबोट को बटन बहुत पसंद हैं!", te: "రోబోలకు బటన్లు అంటే చాలా ఇష్టం!", kn: "ರೋಬೋಟ್‌ಗಳಿಗೆ ಗುಂಡಿಗಳು ತುಂಬಾ ಇಷ್ಟ!", ml: "റോബോട്ടുകൾക്ക് ബട്ടണുകൾ വളരെ ഇഷ്ടമാണ്!" }),
          scene([body, head, armL, armR, legL, legR], eyes, buttons.map((it) => cp(it, { appears: true })), [hand(0.8, 0.6, 0.52, 0.6)]),
        ),
        s(
          t("Give your robot a name and say hello!", { ta: "உங்கள் ரோபோவுக்கு ஒரு பெயர் வைத்து வணக்கம் சொல்லுங்கள்!", hi: "अपने रोबोट को एक नाम दो और नमस्ते कहो!", te: "నీ రోబోకు ఒక పేరు పెట్టి, హలో చెప్పు!", kn: "ನಿನ್ನ ರೋಬೋಟ್‌ಗೆ ಹೆಸರಿಟ್ಟು ನಮಸ್ಕಾರ ಹೇಳು!", ml: "നിന്റെ റോബോട്ടിന് ഒരു പേരിട്ട് ഹലോ പറയൂ!" }),
          t("Wave its arm. Beep boop!", { ta: "அதன் கையை அசையுங்கள். பீப் பூப்!", hi: "इसका हाथ हिलाओ। बीप बूप!", te: "దాని చేయి ఊపు. బీప్ బూప్!", kn: "ಅದರ ಕೈ ಬೀಸು. ಬೀಪ್ ಬೂಪ್!", ml: "അതിന്റെ കൈ വീശൂ. ബീപ് ബൂപ്!" }),
          scene(
            [body, head, armL, cp(armR, { to: rect(0.68, 0.26, 0.74, 0.42) }), legL, legR], eyes, buttons,
            [sparkle(0.82, 0.22), sparkle(0.2, 0.3), arrow(0.8, 0.46, 0.76, 0.28, -0.4)],
          ),
        ),
      ],
      expectedFeatures: ["constructed cardboard form", "robot-like body", "optional arms, eyes or buttons"],
      bonusIdeas: [t("Make a robot pet", { ta: "ஒரு ரோபோ செல்லப்பிராணி செய்யுங்கள்", hi: "एक रोबोट पालतू बनाओ", te: "ఒక రోబో పెంపుడు జంతువు తయారు చెయ్యి", kn: "ಒಂದು ರೋಬೋಟ್ ಸಾಕುಪ್ರಾಣಿ ಮಾಡು", ml: "ഒരു റോബോട്ട് വളർത്തുമൃഗത്തെ ഉണ്ടാക്കൂ" }), t("Add a foil antenna", { ta: "ஃபாயில் காகிதத்தில் ஒரு ஆன்டெனா சேருங்கள்", hi: "फ़ॉइल का एंटीना लगाओ", te: "ఫాయిల్ యాంటెన్నా జోడించు", kn: "ಫಾಯಿಲ್‌ನ ಆಂಟೆನಾ ಸೇರಿಸು", ml: "ഫോയിൽ കൊണ്ട് ഒരു ആന്റിന ചേർക്കൂ" }), t("Give it a control panel on the back", { ta: "பின்பக்கம் ஒரு கட்டுப்பாட்டுப் பலகை கொடுங்கள்", hi: "इसकी पीठ पर कंट्रोल पैनल लगाओ", te: "దాని వీపు మీద ఒక కంట్రోల్ ప్యానెల్ పెట్టు", kn: "ಅದರ ಬೆನ್ನಿಗೆ ಒಂದು ನಿಯಂತ್ರಣ ಫಲಕ ಕೊಡು", ml: "അതിന്റെ പുറകിൽ ഒരു നിയന്ത്രണ പാനൽ കൊടുക്കൂ" }), t("Build a tiny robot friend", { ta: "ஒரு குட்டி ரோபோ நண்பனைச் செய்யுங்கள்", hi: "एक छोटा रोबोट दोस्त बनाओ", te: "ఒక చిన్న రోబో స్నేహితుడిని తయారు చెయ్యి", kn: "ಒಂದು ಪುಟಾಣಿ ರೋಬೋಟ್ ಗೆಳೆಯನನ್ನು ಕಟ್ಟು", ml: "ഒരു കുഞ്ഞു റോബോട്ട് കൂട്ടുകാരനെ ഉണ്ടാക്കൂ" })],
      makerTips: [t("Tape on the inside of joints so they hold better.", { ta: "இணைப்புகள் நன்றாகப் பிடிக்க உள்பக்கம் டேப் ஒட்டுங்கள்.", hi: "जोड़ों के अंदर की ओर टेप लगाओ ताकि वे अच्छे से टिके रहें।", te: "కీళ్ళు బాగా పట్టుకునేలా లోపలి వైపు టేప్ వేయి.", kn: "ಜೋಡಣೆಗಳು ಚೆನ್ನಾಗಿ ಹಿಡಿಯಲು ಒಳಗಿನಿಂದ ಟೇಪ್ ಹಚ್ಚು.", ml: "നന്നായി ഉറച്ചുനിൽക്കാൻ ചേരുന്ന ഭാഗങ്ങളുടെ ഉള്ളിൽ ടേപ്പ് ഒട്ടിക്കൂ." }), t("Plan where each part goes before you stick it.", { ta: "ஒட்டுவதற்கு முன் ஒவ்வொரு பகுதியும் எங்கே போகும் என்று யோசியுங்கள்.", hi: "चिपकाने से पहले सोच लो कि हर हिस्सा कहाँ जाएगा।", te: "అతికించే ముందు ప్రతి భాగం ఎక్కడ వస్తుందో ఆలోచించు.", kn: "ಅಂಟಿಸುವ ಮೊದಲು ಪ್ರತಿ ಭಾಗ ಎಲ್ಲಿ ಬರುತ್ತದೆ ಎಂದು ಯೋಜಿಸು.", ml: "ഒട്ടിക്കുന്നതിന് മുമ്പ് ഓരോ ഭാഗവും എവിടെ വരണമെന്ന് തീരുമാനിക്കൂ." }), t("Use a pencil to poke holes, with a grown-up.", { ta: "ஒரு பெரியவருடன் சேர்ந்து, பென்சிலால் ஓட்டைகள் போடுங்கள்.", hi: "किसी बड़े के साथ मिलकर पेंसिल से छेद करो।", te: "పెద్దవాళ్ళతో కలిసి, పెన్సిల్‌తో రంధ్రాలు చెయ్యి.", kn: "ಹಿರಿಯರ ಜೊತೆ, ಪೆನ್ಸಿಲ್‌ನಿಂದ ತೂತು ಮಾಡು.", ml: "ഒരു മുതിർന്നയാളോടൊപ്പം പെൻസിൽ കൊണ്ട് ദ്വാരങ്ങൾ ഇടൂ." })],
      badge: badge("badge-robot-inventor", t("Robot Inventor", "ரோபோ கண்டுபிடிப்பாளர்", { hi: "रोबोट आविष्कारक", te: "రోబో ఆవిష్కర్త", kn: "ರೋಬೋಟ್ ಸಂಶೋಧಕ", ml: "റോബോട്ട് കണ്ടുപിടുത്തക്കാരൻ" }), "🤖"),
      tint: [0xFFFFEEE3, 0xFFFFE0CC],
    },
  );
}
// ---------- Catalog ----------

let all: CraftActivity[] | null = null;

/** Every activity, in mobile order (built lazily on first use). */
export function allActivities(): CraftActivity[] {
  if (!all) all = [jumpingFrog(), paperButterfly(), paperRocket(), tornPaperRainbow(), wovenSeaTurtle(), cardboardRobot()];
  return all;
}

export function findActivity(id: string | null | undefined): CraftActivity | null {
  return allActivities().find((a) => a.id === id) ?? null;
}

export function activitiesInCategory(category: ActivityCategory): CraftActivity[] {
  return allActivities().filter((a) => a.category === category);
}

export function easyPicks(): CraftActivity[] {
  return allActivities().filter((a) => a.easyPick);
}
