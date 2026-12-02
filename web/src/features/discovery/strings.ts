/**
 * "Do You Know?" labels (copied from mobile `DoYouKnowStrings.kt`); follow the app language.
 * Never judging words (no "wrong", "failed", scores). Non-English text needs native-speaker review before release.
 */
import { pick } from "../../kid/i18n";
import type { DiscoveryCategory } from "./model";

export const S = {
  // Home banner
  doYouKnow: () => pick("Do You Know?", { ta: "உங்களுக்குத் தெரியுமா?", hi: "क्या आप जानते हैं?", te: "మీకు తెలుసా?", kn: "ನಿಮಗೆ ಗೊತ್ತೇ?", ml: "നിങ്ങൾക്കറിയാമോ?" }),
  discover: () => pick("Discover", { ta: "கண்டுபிடி", hi: "खोजो", te: "కనుక్కో", kn: "ಕಂಡುಹಿಡಿ", ml: "കണ്ടെത്താം" }),
  seeAgain: () => pick("See Again", { ta: "மீண்டும் பார்", hi: "फिर से देखो", te: "మళ్ళీ చూడు", kn: "ಮತ್ತೆ ನೋಡು", ml: "വീണ്ടും കാണാം" }),
  volumeExplored: (v: number) =>
    pick(`Volume ${v} explored!`, { ta: `தொகுதி ${v} முழுவதும் பார்த்தாயிற்று!`, hi: `भाग ${v} पूरा देख लिया!`, te: `భాగం ${v} పూర్తిగా చూశావు!`, kn: `ಭಾಗ ${v} ಪೂರ್ತಿ ನೋಡಿದೆ!`, ml: `ഭാഗം ${v} മുഴുവൻ കണ്ടു!` }),
  volumeExploredBody: () =>
    pick("You've seen every discovery for now. New ones are on the way!", {
      ta: "இப்போதைக்கு எல்லாக் கண்டுபிடிப்புகளையும் பார்த்துவிட்டாய். புதியவை விரைவில் வரும்!",
      hi: "अभी के लिए तुमने सारी खोजें देख लीं। नई खोजें जल्द आ रही हैं!",
      te: "ఇప్పటికి అన్ని ఆవిష్కరణలూ చూశావు. కొత్తవి త్వరలో వస్తున్నాయి!",
      kn: "ಸದ್ಯಕ್ಕೆ ಎಲ್ಲಾ ಅನ್ವೇಷಣೆಗಳನ್ನೂ ನೋಡಿದೆ. ಹೊಸವು ಬೇಗ ಬರಲಿವೆ!",
      ml: "ഇപ്പോഴത്തേക്ക് എല്ലാ കണ്ടെത്തലുകളും കണ്ടു. പുതിയവ ഉടൻ വരുന്നു!",
    }),
  loadingDiscovery: () =>
    pick("Getting today's discovery…", { ta: "இன்றைய கண்டுபிடிப்பு வருகிறது…", hi: "आज की खोज आ रही है…", te: "ఈరోజు ఆవిష్కరణ వస్తోంది…", kn: "ಇಂದಿನ ಅನ್ವೇಷಣೆ ಬರುತ್ತಿದೆ…", ml: "ഇന്നത്തെ കണ്ടെത്തൽ വരുന്നു…" }),

  // Discovery screen
  tellMe: () => pick("Tell Me!", { ta: "சொல்லு!", hi: "मुझे बताओ!", te: "నాకు చెప్పు!", kn: "ನನಗೆ ಹೇಳು!", ml: "എന്നോട് പറയൂ!" }),
  whatDoYouThink: () => pick("What do you think?", { ta: "நீ என்ன நினைக்கிறாய்?", hi: "तुम्हें क्या लगता है?", te: "నువ్వు ఏమనుకుంటున్నావు?", kn: "ನಿನಗೆ ಏನು ಅನ್ನಿಸುತ್ತದೆ?", ml: "നിനക്ക് എന്ത് തോന്നുന്നു?" }),
  revealIt: () => pick("Show me!", { ta: "காட்டு!", hi: "दिखाओ!", te: "చూపించు!", kn: "ತೋರಿಸು!", ml: "കാണിക്കൂ!" }),
  next: () => pick("Next", { ta: "அடுத்து", hi: "आगे", te: "తర్వాత", kn: "ಮುಂದೆ", ml: "അടുത്തത്" }),
  yesItIs: (a: string) => pick(`Yes — ${a}!`, { ta: `ஆமாம் — ${a}!`, hi: `हाँ — ${a}!`, te: `అవును — ${a}!`, kn: `ಹೌದು — ${a}!`, ml: `അതെ — ${a}!` }),
  goodGuess: (a: string) =>
    pick(`Good guess! It's ${a}.`, { ta: `நல்ல யூகம்! அது ${a}.`, hi: `अच्छा अंदाज़ा! यह ${a} है।`, te: `మంచి ఊహ! అది ${a}.`, kn: `ಒಳ್ಳೆಯ ಊಹೆ! ಅದು ${a}.`, ml: `നല്ല ഊഹം! അത് ${a} ആണ്.` }),
  youFoundIt: () => pick("You found it!", { ta: "கண்டுபிடித்துவிட்டாய்!", hi: "तुमने ढूँढ लिया!", te: "కనిపెట్టేశావు!", kn: "ಕಂಡುಹಿಡಿದೆ!", ml: "നീ കണ്ടെത്തി!" }),
  lookHere: (a: string) =>
    pick(`Look — it's ${a}!`, { ta: `பார் — அது ${a}!`, hi: `देखो — यह ${a} है!`, te: `చూడు — అది ${a}!`, kn: `ನೋಡು — ಅದು ${a}!`, ml: `നോക്കൂ — അത് ${a} ആണ്!` }),
  whyTitle: () => pick("Why?", { ta: "ஏன்?", hi: "क्यों?", te: "ఎందుకు?", kn: "ಏಕೆ?", ml: "എന്തുകൊണ്ട്?" }),
  exploreMore: () => pick("Explore More", { ta: "மேலும் ஆராய்", hi: "और जानो", te: "ఇంకా తెలుసుకో", kn: "ಇನ್ನಷ್ಟು ತಿಳಿ", ml: "കൂടുതൽ അറിയാം" }),
  tryIt: () => pick("Try It", { ta: "செய்து பார்", hi: "करके देखो", te: "చేసి చూడు", kn: "ಮಾಡಿ ನೋಡು", ml: "ചെയ്തുനോക്കാം" }),
  savedToDiscoveries: () =>
    pick("Saved to My Discoveries", { ta: "என் கண்டுபிடிப்புகளில் சேமிக்கப்பட்டது", hi: "मेरी खोजें में सहेजा गया", te: "నా ఆవిష్కరణల్లో దాచబడింది", kn: "ನನ್ನ ಅನ್ವೇಷಣೆಗಳಲ್ಲಿ ಉಳಿಸಲಾಗಿದೆ", ml: "എന്റെ കണ്ടെത്തലുകളിൽ സൂക്ഷിച്ചു" }),
  done: () => pick("Done", { ta: "முடிந்தது", hi: "हो गया", te: "అయిపోయింది", kn: "ಮುಗಿಯಿತು", ml: "കഴിഞ്ഞു" }),
  scientistsThink: () =>
    pick("Scientists are still finding out", { ta: "விஞ்ஞானிகள் இன்னும் கண்டறிந்து வருகிறார்கள்", hi: "वैज्ञानिक अभी भी पता लगा रहे हैं", te: "శాస్త్రవేత్తలు ఇంకా కనుగొంటున్నారు", kn: "ವಿಜ್ಞಾನಿಗಳು ಇನ್ನೂ ಕಂಡುಹಿಡಿಯುತ್ತಿದ್ದಾರೆ", ml: "ശാസ്ത്രജ്ഞർ ഇപ്പോഴും കണ്ടെത്തിക്കൊണ്ടിരിക്കുന്നു" }),
  asOf: (d: string) =>
    pick(`Fact checked as of ${d}`, { ta: `${d} நிலவரப்படி சரிபார்க்கப்பட்டது`, hi: `${d} तक जाँचा गया तथ्य`, te: `${d} నాటికి తనిఖీ చేసిన విషయం`, kn: `${d} ರ ವರೆಗೆ ಪರಿಶೀಲಿಸಿದ ಸಂಗತಿ`, ml: `${d} വരെ പരിശോധിച്ച വിവരം` }),
  adultHelpNeeded: () =>
    pick("This activity needs a grown-up to help.", { ta: "இந்தச் செயலுக்கு ஒரு பெரியவரின் உதவி தேவை.", hi: "इस गतिविधि में किसी बड़े की मदद चाहिए।", te: "ఈ పనికి పెద్దవారి సహాయం కావాలి.", kn: "ಈ ಚಟುವಟಿಕೆಗೆ ದೊಡ್ಡವರ ಸಹಾಯ ಬೇಕು.", ml: "ഈ പ്രവർത്തനത്തിന് മുതിർന്നവരുടെ സഹായം വേണം." }),
  askGrownUpFirst: () =>
    pick("Ask a grown-up to join you!", { ta: "ஒரு பெரியவரை உன்னுடன் சேரச் சொல்!", hi: "किसी बड़े को साथ बुलाओ!", te: "పెద్దవారిని నీతో రమ్మని అడుగు!", kn: "ದೊಡ್ಡವರನ್ನು ಜೊತೆಗೆ ಕರೆ!", ml: "ഒരു മുതിർന്നയാളെ കൂടെ വിളിക്കൂ!" }),
  letsGo: () => pick("Let's Go", { ta: "போகலாம்", hi: "चलो चलें", te: "వెళ్దాం", kn: "ಹೋಗೋಣ", ml: "പോകാം" }),
  notNow: () => pick("Not now", { ta: "இப்போது வேண்டாம்", hi: "अभी नहीं", te: "ఇప్పుడు వద్దు", kn: "ಈಗ ಬೇಡ", ml: "ഇപ്പോൾ വേണ്ട" }),
  illustrationOf: (title: string) => pick(`Picture of ${title}`, { ta: `${title} படம்`, hi: `${title} का चित्र`, te: `${title} చిత్రం`, kn: `${title} ಚಿತ್ರ`, ml: `${title} ചിത്രം` }),

  // My Discoveries
  myDiscoveries: () => pick("My Discoveries", { ta: "என் கண்டுபிடிப்புகள்", hi: "मेरी खोजें", te: "నా ఆవిష్కరణలు", kn: "ನನ್ನ ಅನ್ವೇಷಣೆಗಳು", ml: "എന്റെ കണ്ടെത്തലുകൾ" }),
  myDiscoveriesSubtitle: () => pick("Things I've discovered", { ta: "நான் கண்டுபிடித்தவை", hi: "जो मैंने खोजा", te: "నేను కనుగొన్నవి", kn: "ನಾನು ಕಂಡುಹಿಡಿದವು", ml: "ഞാൻ കണ്ടെത്തിയവ" }),
  noDiscoveriesYet: () =>
    pick("Your discoveries will show up here. Open today's Do You Know? to start!", {
      ta: 'உன் கண்டுபிடிப்புகள் இங்கே தெரியும். தொடங்க இன்றைய "உங்களுக்குத் தெரியுமா?" திற!',
      hi: 'तुम्हारी खोजें यहाँ दिखेंगी। शुरू करने के लिए आज का "क्या आप जानते हैं?" खोलो!',
      te: 'నీ ఆవిష్కరణలు ఇక్కడ కనిపిస్తాయి. మొదలుపెట్టడానికి ఈరోజు "మీకు తెలుసా?" తెరువు!',
      kn: 'ನಿನ್ನ ಅನ್ವೇಷಣೆಗಳು ಇಲ್ಲಿ ಕಾಣುತ್ತವೆ. ಶುರು ಮಾಡಲು ಇಂದಿನ "ನಿಮಗೆ ಗೊತ್ತೇ?" ತೆರೆ!',
      ml: 'നിന്റെ കണ്ടെത്തലുകൾ ഇവിടെ കാണാം. തുടങ്ങാൻ ഇന്നത്തെ "നിങ്ങൾക്കറിയാമോ?" തുറക്കൂ!',
    }),
  seen: (d: string) => pick(`Seen ${d}`, { ta: `${d} அன்று பார்த்தது`, hi: `${d} को देखा`, te: `${d} న చూశావు`, kn: `${d} ರಂದು ನೋಡಿದ್ದು`, ml: `${d} ന് കണ്ടത്` }),

  today: () => pick("Today", { ta: "இன்று", hi: "आज", te: "ఈరోజు", kn: "ಇಂದು", ml: "ഇന്ന്" }),
  yesterday: () => pick("Yesterday", { ta: "நேற்று", hi: "कल", te: "నిన్న", kn: "ನಿನ್ನೆ", ml: "ഇന്നലെ" }),

  // Remember?
  remember: () => pick("Remember?", { ta: "நினைவிருக்கிறதா?", hi: "याद है?", te: "గుర్తుందా?", kn: "ನೆನಪಿದೆಯಾ?", ml: "ഓർമ്മയുണ്ടോ?" }),
  thatsIt: () => pick("That's it!", { ta: "அதேதான்!", hi: "बिल्कुल सही!", te: "అదే!", kn: "ಅದೇ!", ml: "അതുതന്നെ!" }),
  almost: (a: string) =>
    pick(`Almost! It's ${a}.`, { ta: `கிட்டத்தட்ட! அது ${a}.`, hi: `लगभग! यह ${a} है।`, te: `దాదాపు! అది ${a}.`, kn: `ಹೆಚ್ಚುಕಡಿಮೆ! ಅದು ${a}.`, ml: `ഏകദേശം! അത് ${a} ആണ്.` }),

  // Web-only: shown when a linked discovery is not on this device (mobile simply renders nothing).
  notFound: () =>
    pick("This discovery isn't here yet. Open today's Do You Know? from Home!", {
      ta: 'இந்தக் கண்டுபிடிப்பு இன்னும் இங்கே இல்லை. முகப்பில் இன்றைய "உங்களுக்குத் தெரியுமா?" திற!',
      hi: 'यह खोज अभी यहाँ नहीं है। होम से आज का "क्या आप जानते हैं?" खोलो!',
      te: 'ఈ ఆవిష్కరణ ఇంకా ఇక్కడ లేదు. హోమ్ నుండి ఈరోజు "మీకు తెలుసా?" తెరువు!',
      kn: 'ಈ ಅನ್ವೇಷಣೆ ಇನ್ನೂ ಇಲ್ಲಿ ಇಲ್ಲ. ಮುಖಪುಟದಿಂದ ಇಂದಿನ "ನಿಮಗೆ ಗೊತ್ತೇ?" ತೆರೆ!',
      ml: 'ഈ കണ്ടെത്തൽ ഇതുവരെ ഇവിടെ ഇല്ല. ഹോമിൽ നിന്ന് ഇന്നത്തെ "നിങ്ങൾക്കറിയാമോ?" തുറക്കൂ!',
    }),

  category: (c: DiscoveryCategory): string => {
    switch (c) {
      case "animals":
        return pick("Animals", { ta: "விலங்குகள்", hi: "जानवर", te: "జంతువులు", kn: "ಪ್ರಾಣಿಗಳು", ml: "മൃഗങ്ങൾ" });
      case "india":
        return pick("India", { ta: "இந்தியா", hi: "भारत", te: "భారతదేశం", kn: "ಭಾರತ", ml: "ഇന്ത്യ" });
      case "space":
        return pick("Space", { ta: "விண்வெளி", hi: "अंतरिक्ष", te: "అంతరిక్షం", kn: "ಬಾಹ್ಯಾಕಾಶ", ml: "ബഹിരാകാശം" });
      case "body":
        return pick("Human Body", { ta: "மனித உடல்", hi: "मानव शरीर", te: "మానవ శరీరం", kn: "ಮಾನವ ದೇಹ", ml: "മനുഷ്യശരീരം" });
      case "nature":
        return pick("Nature", { ta: "இயற்கை", hi: "प्रकृति", te: "ప్రకృతి", kn: "ಪ್ರಕೃತಿ", ml: "പ്രകൃതി" });
      case "science":
        return pick("Science", { ta: "அறிவியல்", hi: "विज्ञान", te: "విజ్ఞానం", kn: "ವಿಜ್ಞಾನ", ml: "ശാസ്ത്രം" });
      case "dinosaurs":
        return pick("Dinosaurs", { ta: "டைனோசர்கள்", hi: "डायनासोर", te: "డైనోసార్లు", kn: "ಡೈನೋಸಾರ್‌ಗಳು", ml: "ദിനോസറുകൾ" });
      case "inventions":
        return pick("Inventions", { ta: "கண்டுபிடிப்புகள்", hi: "आविष्कार", te: "ఆవిష్కరణలు", kn: "ಆವಿಷ್ಕಾರಗಳು", ml: "കണ്ടുപിടിത്തങ്ങൾ" });
      case "art":
        return pick("Art", { ta: "கலை", hi: "कला", te: "కళ", kn: "ಕಲೆ", ml: "കല" });
      case "earth":
        return pick("Earth", { ta: "பூமி", hi: "पृथ्वी", te: "భూమి", kn: "ಭೂಮಿ", ml: "ഭൂമി" });
      default:
        return c;
    }
  },
};
