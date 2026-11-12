/**
 * The few Explore → Activities entries a discovery can link to: icon, title and adult-help level, copied from mobile
 * `ActivityCatalog.kt`. Features must not import each other, so this is a small read-only mirror; the activity's own
 * details page (KidPaths.activityDetails) shows its full safety panel before starting.
 */
import type { Text } from "./model";

export type AdultHelp = "none" | "recommended" | "required";

export interface RelatedActivity {
  id: string;
  icon: string;
  title: Text;
  adultHelp: AdultHelp;
}

const ACTIVITIES: RelatedActivity[] = [
  {
    id: "jumping-frog",
    icon: "🐸",
    title: { en: "Jumping Paper Frog", ta: "தாவும் காகிதத் தவளை", hi: "कूदने वाला कागज़ का मेंढक", te: "దూకే కాగితపు కప్ప", kn: "ನೆಗೆಯುವ ಕಾಗದದ ಕಪ್ಪೆ", ml: "ചാടുന്ന കടലാസ് തവള" },
    adultHelp: "recommended",
  },
  {
    id: "paper-butterfly",
    icon: "🦋",
    title: { en: "Paper Butterfly", ta: "காகித வண்ணத்துப்பூச்சி", hi: "कागज़ की तितली", te: "కాగితపు సీతాకోకచిలుక", kn: "ಕಾಗದದ ಚಿಟ್ಟೆ", ml: "കടലാസ് ചിത്രശലഭം" },
    adultHelp: "none",
  },
  {
    id: "paper-rocket",
    icon: "🚀",
    title: { en: "Paper Rocket", ta: "காகித ராக்கெட்", hi: "कागज़ का रॉकेट", te: "కాగితపు రాకెట్", kn: "ಕಾಗದದ ರಾಕೆಟ್", ml: "കടലാസ് റോക്കറ്റ്" },
    adultHelp: "recommended",
  },
  {
    id: "torn-paper-rainbow",
    icon: "🌈",
    title: { en: "Torn Paper Rainbow", ta: "கிழித்த காகித வானவில்", hi: "फटे कागज़ का इंद्रधनुष", te: "చింపిన కాగితపు ఇంద్రధనుస్సు", kn: "ಹರಿದ ಕಾಗದದ ಕಾಮನಬಿಲ್ಲು", ml: "കീറിയ കടലാസ് മഴവില്ല്" },
    adultHelp: "none",
  },
  {
    id: "cardboard-robot",
    icon: "🤖",
    title: { en: "Cardboard Robot", ta: "அட்டை ரோபோ", hi: "गत्ते का रोबोट", te: "అట్టపెట్టె రోబో", kn: "ರಟ್ಟಿನ ರೋಬೋಟ್", ml: "കാർഡ്ബോർഡ് റോബോട്ട്" },
    adultHelp: "required",
  },
];

export function findRelatedActivity(id: string | null | undefined): RelatedActivity | null {
  return ACTIVITIES.find((a) => a.id === id) ?? null;
}
