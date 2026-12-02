/** Tangram copy — 1:1 from mobile `TangramStrings.kt` (same language switch as the rest of the kid app). */
import { pick } from "../../../kid/i18n";
import type { TangramDifficulty } from "./model";

export const TangramStrings = {
  title: () => pick("Tangram", { ta: "டேங்க்ராம்", kn: "ಟ್ಯಾಂಗ್ರಾಮ್", ml: "ടാൻഗ്രാം", te: "టాంగ్రామ్", hi: "टैनग्राम" }),
  levelsIntro: () =>
    pick("Fill the shape with all 7 pieces!", {
      ta: "7 துண்டுகளால் வடிவத்தை நிரப்பு!",
      kn: "7 ತುಂಡುಗಳಿಂದ ಆಕಾರವನ್ನು ತುಂಬು!",
      ml: "7 കഷണങ്ങൾ കൊണ്ട് രൂപം നിറയ്ക്കൂ!",
      te: "7 ముక్కలతో ఆకారాన్ని నింపు!",
      hi: "7 टुकड़ों से आकृति भरो!",
    }),
  gameInstruction: () =>
    pick("Drag a piece into the shape", {
      ta: "துண்டை இழுத்து வடிவத்தில் வை",
      kn: "ತುಂಡನ್ನು ಎಳೆದು ಆಕಾರದಲ್ಲಿ ಇಡು",
      ml: "കഷണം വലിച്ച് രൂപത്തിൽ വയ്ക്കൂ",
      te: "ముక్కను లాగి ఆకారంలో పెట్టు",
      hi: "टुकड़ा खींचकर आकृति में रखो",
    }),
  level: (n: number) => pick(`Level ${n}`, { ta: `நிலை ${n}`, kn: `ಹಂತ ${n}`, ml: `ലെവൽ ${n}`, te: `స్థాయి ${n}`, hi: `स्तर ${n}` }),
  difficulty(d: TangramDifficulty): string {
    switch (d) {
      case "Easy":
        return pick("Easy", { ta: "எளிது", kn: "ಸುಲಭ", ml: "എളുപ്പം", te: "సులభం", hi: "आसान" });
      case "Beginner":
        return pick("Beginner", { ta: "தொடக்கம்", kn: "ಆರಂಭ", ml: "തുടക്കം", te: "ప్రారంభం", hi: "शुरुआती" });
      case "Intermediate":
        return pick("Intermediate", { ta: "நடுத்தரம்", kn: "ಮಧ್ಯಮ", ml: "ഇടത്തരം", te: "మధ్యస్థం", hi: "मध्यम" });
      case "Advanced":
        return pick("Advanced", { ta: "கடினம்", kn: "ಕಠಿಣ", ml: "പ്രയാസം", te: "కష్టం", hi: "कठिन" });
      case "Master":
        return pick("Master", { ta: "மாஸ்டர்", kn: "ಮಾಸ್ಟರ್", ml: "മാസ്റ്റർ", te: "మాస్టర్", hi: "मास्टर" });
    }
  },
  thinkCreatively: () =>
    pick("Think creatively!", { ta: "புதுமையாக யோசி!", kn: "ಸೃಜನಶೀಲವಾಗಿ ಯೋಚಿಸು!", ml: "പുതുമയോടെ ചിന്തിക്കൂ!", te: "సృజనాత్మకంగా ఆలోచించు!", hi: "रचनात्मक सोचो!" }),
  rotate: () => pick("Rotate", { ta: "சுழற்று", kn: "ತಿರುಗಿಸು", ml: "തിരിക്കൂ", te: "తిప్పు", hi: "घुमाओ" }),
  flip: () => pick("Flip", { ta: "புரட்டு", kn: "ಮಗುಚು", ml: "മറിക്കൂ", te: "తిరగేయి", hi: "पलटो" }),
  hint: () => pick("Hint", { ta: "உதவி", kn: "ಸುಳಿವು", ml: "സൂചന", te: "సూచన", hi: "संकेत" }),
  reset: () => pick("Reset", { ta: "மீண்டும்", kn: "ಮರುಹೊಂದಿಸು", ml: "പുനഃക്രമീകരിക്കൂ", te: "రీసెట్", hi: "फिर से" }),
  nextLevel: () => pick("Next level", { ta: "அடுத்த நிலை", kn: "ಮುಂದಿನ ಹಂತ", ml: "അടുത്ത ലെവൽ", te: "తదుపరి స్థాయి", hi: "अगला स्तर" }),
  replay: () => pick("Replay", { ta: "மீண்டும் விளையாடு", kn: "ಮತ್ತೆ ಆಡು", ml: "വീണ്ടും കളിക്കൂ", te: "మళ్లీ ఆడు", hi: "फिर खेलो" }),
  allLevels: () => pick("All levels", { ta: "எல்லா நிலைகள்", kn: "ಎಲ್ಲಾ ಹಂತಗಳು", ml: "എല്ലാ ലെവലുകളും", te: "అన్ని స్థాయిలు", hi: "सभी स्तर" }),
  locked: () => pick("Locked", { ta: "பூட்டப்பட்டது", kn: "ಲಾಕ್ ಆಗಿದೆ", ml: "ലോക്ക് ചെയ്തു", te: "లాక్ అయింది", hi: "बंद है" }),
  piecesPlaced: (placed: number, total: number) =>
    pick(`${placed}/${total} pieces`, {
      ta: `${placed}/${total} துண்டுகள்`,
      kn: `${placed}/${total} ತುಂಡುಗಳು`,
      ml: `${placed}/${total} കഷണങ്ങൾ`,
      te: `${placed}/${total} ముక్కలు`,
      hi: `${placed}/${total} टुकड़े`,
    }),
  starsSummary: (stars: number, completed: number, total: number) =>
    pick(`⭐ ${stars} · ${completed}/${total} done`, {
      ta: `⭐ ${stars} · ${completed}/${total} முடிந்தது`,
      kn: `⭐ ${stars} · ${completed}/${total} ಮುಗಿದಿದೆ`,
      ml: `⭐ ${stars} · ${completed}/${total} പൂർത്തിയായി`,
      te: `⭐ ${stars} · ${completed}/${total} పూర్తయింది`,
      hi: `⭐ ${stars} · ${completed}/${total} पूरे`,
    }),
  tryAnotherSpot: () =>
    pick("Try another spot 🙂", {
      ta: "வேறு இடத்தில் முயற்சி செய் 🙂",
      kn: "ಬೇರೆ ಜಾಗದಲ್ಲಿ ಪ್ರಯತ್ನಿಸು 🙂",
      ml: "മറ്റൊരിടത്ത് ശ്രമിക്കൂ 🙂",
      te: "వేరే చోట ప్రయత్నించు 🙂",
      hi: "दूसरी जगह आज़माओ 🙂",
    }),
  hintPiece: () => pick("Try this piece!", { ta: "இந்தத் துண்டை முயற்சி செய்!", kn: "ಈ ತುಂಡನ್ನು ಪ್ರಯತ್ನಿಸು!", ml: "ഈ കഷണം നോക്കൂ!", te: "ఈ ముక్కను ప్రయత్నించు!", hi: "यह टुकड़ा आज़माओ!" }),
  hintSpot: () => pick("It fits here!", { ta: "இது இங்கே பொருந்தும்!", kn: "ಇದು ಇಲ್ಲಿ ಹೊಂದುತ್ತದೆ!", ml: "ഇത് ഇവിടെ ചേരും!", te: "ఇది ఇక్కడ సరిపోతుంది!", hi: "यह यहाँ फिट होगा!" }),
  hintDirection: () =>
    pick("Turn it like this and slide it here", {
      ta: "இப்படித் திருப்பி இங்கே வை",
      kn: "ಹೀಗೆ ತಿರುಗಿಸಿ ಇಲ್ಲಿ ಇಡು",
      ml: "ഇങ്ങനെ തിരിച്ച് ഇവിടെ വയ്ക്കൂ",
      te: "ఇలా తిప్పి ఇక్కడ పెట్టు",
      hi: "ऐसे घुमाकर यहाँ रखो",
    }),
  hintBlocker: () =>
    pick("Try moving this piece", { ta: "இந்தத் துண்டை நகர்த்திப் பார்", kn: "ಈ ತುಂಡನ್ನು ಸರಿಸಿ ನೋಡು", ml: "ഈ കഷണം മാറ്റി നോക്കൂ", te: "ఈ ముక్కను జరిపి చూడు", hi: "यह टुकड़ा हटाकर देखो" }),
  noHintsLeft: () => pick("You can do it! 💪", { ta: "நீயே முடியும்! 💪", kn: "ನೀನೇ ಮಾಡಬಲ್ಲೆ! 💪", ml: "നിനക്ക് കഴിയും! 💪", te: "నువ్వే చేయగలవు! 💪", hi: "तुम कर सकते हो! 💪" }),
  /** Celebration lines, picked by level so replays feel fresh. */
  celebration(seed: number): string {
    switch (((seed % 4) + 4) % 4) {
      case 0:
        return pick("Wonderful thinking!", { ta: "அற்புதமான யோசனை!", kn: "ಅದ್ಭುತ ಯೋಚನೆ!", ml: "അതിശയകരമായ ചിന്ത!", te: "అద్భుతమైన ఆలోచన!", hi: "शानदार सोच!" });
      case 1:
        return pick("You did it!", { ta: "நீ செய்துவிட்டாய்!", kn: "ನೀನು ಮಾಡಿದೆ!", ml: "നീ ചെയ്തു!", te: "నువ్వు చేశావు!", hi: "तुमने कर दिखाया!" });
      case 2:
        return pick("Your imagination is amazing!", { ta: "உன் கற்பனை அருமை!", kn: "ನಿನ್ನ ಕಲ್ಪನೆ ಅದ್ಭುತ!", ml: "നിന്റെ ഭാവന ഗംഭീരം!", te: "నీ ఊహ అద్భుతం!", hi: "तुम्हारी कल्पना कमाल है!" });
      default:
        return pick("Great job, little explorer!", {
          ta: "சூப்பர், குட்டி ஆய்வாளரே!",
          kn: "ಭೇಷ್, ಪುಟ್ಟ ಅನ್ವೇಷಕ!",
          ml: "മിടുക്കൻ, കുഞ്ഞു പര്യവേക്ഷകാ!",
          te: "భేష్, చిన్ని అన్వేషకా!",
          hi: "बहुत बढ़िया, नन्हे खोजी!",
        });
    }
  },
  /** Display name of a level's silhouette. */
  shapeName(key: string, levelNumber: number): string {
    switch (key) {
      case "house":
        return pick("House", { ta: "வீடு", kn: "ಮನೆ", ml: "വീട്", te: "ఇల్లు", hi: "घर" });
      case "fish":
        return pick("Fish", { ta: "மீன்", kn: "ಮೀನು", ml: "മീൻ", te: "చేప", hi: "मछली" });
      case "sailboat":
        return pick("Sailboat", { ta: "பாய்மரப் படகு", kn: "ಹಾಯಿದೋಣಿ", ml: "പായ്വഞ്ചി", te: "తెరచాప పడవ", hi: "पाल वाली नाव" });
      case "tree":
        return pick("Tree", { ta: "மரம்", kn: "ಮರ", ml: "മരം", te: "చెట్టు", hi: "पेड़" });
      case "cat":
        return pick("Cat", { ta: "பூனை", kn: "ಬೆಕ್ಕು", ml: "പൂച്ച", te: "పిల్లి", hi: "बिल्ली" });
      case "duck":
        return pick("Duck", { ta: "வாத்து", kn: "ಬಾತುಕೋಳಿ", ml: "താറാവ്", te: "బాతు", hi: "बत्तख" });
      case "car":
        return pick("Car", { ta: "கார்", kn: "ಕಾರು", ml: "കാർ", te: "కారు", hi: "कार" });
      case "giraffe":
        return pick("Giraffe", { ta: "ஒட்டகச்சிவிங்கி", kn: "ಜಿರಾಫೆ", ml: "ജിറാഫ്", te: "జిరాఫీ", hi: "जिराफ़" });
      case "bird":
        return pick("Bird", { ta: "பறவை", kn: "ಹಕ್ಕಿ", ml: "പക്ഷി", te: "పక్షి", hi: "चिड़िया" });
      case "rabbit":
        return pick("Rabbit", { ta: "முயல்", kn: "ಮೊಲ", ml: "മുയൽ", te: "కుందేలు", hi: "खरगोश" });
      case "mushroom":
        return pick("Mushroom", { ta: "காளான்", kn: "ಅಣಬೆ", ml: "കൂൺ", te: "పుట్టగొడుగు", hi: "मशरूम" });
      case "airplane":
        return pick("Airplane", { ta: "விமானம்", kn: "ವಿಮಾನ", ml: "വിമാനം", te: "విమానం", hi: "हवाई जहाज़" });
      case "teacup":
        return pick("Teacup", { ta: "தேநீர்க் கோப்பை", kn: "ಟೀ ಕಪ್", ml: "ചായക്കപ്പ്", te: "టీ కప్పు", hi: "चाय का कप" });
      case "square":
        return pick("Big square", { ta: "பெரிய சதுரம்", kn: "ದೊಡ್ಡ ಚೌಕ", ml: "വലിയ ചതുരം", te: "పెద్ద చతురస్రం", hi: "बड़ा वर्ग" });
      case "heart":
        return pick("Heart", { ta: "இதயம்", kn: "ಹೃದಯ", ml: "ഹൃദയം", te: "హృదయం", hi: "दिल" });
      case "dog":
        return pick("Dog", { ta: "நாய்", kn: "ನಾಯಿ", ml: "നായ", te: "కుక్క", hi: "कुत्ता" });
      default:
        return pick(`Mystery shape ${levelNumber}`, {
          ta: `மர்ம வடிவம் ${levelNumber}`,
          kn: `ರಹಸ್ಯ ಆಕಾರ ${levelNumber}`,
          ml: `രഹസ്യ രൂപം ${levelNumber}`,
          te: `రహస్య ఆకారం ${levelNumber}`,
          hi: `रहस्य आकृति ${levelNumber}`,
        });
    }
  },
  /** Web-only: keyboard help for the board (screen readers / keyboard users). */
  keyboardHelp: () =>
    pick("Keys: 1–7 pick a piece, arrows move it, Enter drops it, Delete sends it back, R rotates, F flips, H hint.", {
      ta: "விசைகள்: 1–7 துண்டைத் தேர்வு, அம்புகள் நகர்த்தும், Enter வைக்கும், Delete திருப்பி அனுப்பும், R சுழற்று, F புரட்டு, H உதவி.",
      kn: "ಕೀಲಿಗಳು: 1–7 ತುಂಡು ಆರಿಸು, ಬಾಣಗಳು ಸರಿಸುತ್ತವೆ, Enter ಇಡುತ್ತದೆ, Delete ಹಿಂದೆ ಕಳುಹಿಸುತ್ತದೆ, R ತಿರುಗಿಸು, F ಮಗುಚು, H ಸುಳಿವು.",
      ml: "കീകൾ: 1–7 കഷണം തിരഞ്ഞെടുക്കൂ, അമ്പുകൾ നീക്കും, Enter വയ്ക്കും, Delete തിരികെ അയയ്ക്കും, R തിരിക്കൂ, F മറിക്കൂ, H സൂചന.",
      te: "కీలు: 1–7 ముక్క ఎంచుకో, బాణాలు జరుపుతాయి, Enter పెడుతుంది, Delete వెనక్కి పంపుతుంది, R తిప్పు, F తిరగేయి, H సూచన.",
      hi: "कुंजियाँ: 1–7 टुकड़ा चुनो, तीर खिसकाते हैं, Enter रखता है, Delete वापस भेजता है, R घुमाओ, F पलटो, H संकेत.",
    }),
};
