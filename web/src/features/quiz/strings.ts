/** Story quiz text — the same wording as mobile `Strings.storyQuiz*`, in all six app languages. */
import { pick } from "../../kid/i18n";

export const QS = {
  title: () => pick("Story quiz", { ta: "கதை வினாடி வினா", hi: "कहानी क्विज़", te: "కథ క్విజ్", kn: "ಕಥೆಯ ರಸಪ್ರಶ್ನೆ", ml: "കഥ ക്വിസ്" }),
  needsChild: () =>
    pick("A child profile is needed for the quiz. This story is not linked to a child.", {
      ta: "வினாடி வினாவுக்கு குழந்தை சுயவிவரம் தேவை. இந்தக் கதையில் குழந்தை இணைக்கப்படவில்லை.",
      hi: "क्विज़ के लिए बच्चे की प्रोफ़ाइल चाहिए. इस कहानी में बच्चा लिंक नहीं है.",
      te: "క్విజ్ కోసం పిల్లల ప్రొఫైల్ అవసరం. ఈ కథ ఏ పిల్లలతోనూ అనుసంధానించబడలేదు.",
      kn: "ರಸಪ್ರಶ್ನೆಗೆ ಮಗುವಿನ ಪ್ರೊಫೈಲ್ ಬೇಕು. ಈ ಕಥೆ ಯಾವುದೇ ಮಗುವಿಗೆ ಜೋಡಿಸಲಾಗಿಲ್ಲ.",
      ml: "ക്വിസിന് ഒരു കുട്ടിയുടെ പ്രൊഫൈൽ ആവശ്യമാണ്. ഈ കഥ ഒരു കുട്ടിയുമായും ബന്ധിപ്പിച്ചിട്ടില്ല.",
    }),
  noQuiz: () =>
    pick("No quiz is available for this story yet.", {
      ta: "இந்தக் கதைக்கு இன்னும் வினாடி வினா இல்லை.",
      hi: "इस कहानी के लिए अभी कोई क्विज़ नहीं है.",
      te: "ఈ కథకు ఇంకా క్విజ్ అందుబాటులో లేదు.",
      kn: "ಈ ಕಥೆಗೆ ಇನ್ನೂ ರಸಪ್ರಶ್ನೆ ಇಲ್ಲ.",
      ml: "ഈ കഥയ്ക്ക് ഇതുവരെ ക്വിസ് ലഭ്യമല്ല.",
    }),
  submit: () => pick("Submit quiz", { ta: "சமர்ப்பி", hi: "सबमिट करें", te: "క్విజ్ సమర్పించు", kn: "ರಸಪ್ರಶ್ನೆ ಸಲ್ಲಿಸು", ml: "ക്വിസ് സമർപ്പിക്കൂ" }),
  answerPlaceholder: () => pick("Your answer", { ta: "உங்கள் பதில்", hi: "आपका उत्तर", te: "నీ జవాబు", kn: "ನಿನ್ನ ಉತ್ತರ", ml: "നിന്റെ ഉത്തരം" }),
  done: () => pick("Done", { ta: "முடிந்தது", hi: "हो गया", te: "పూర్తయింది", kn: "ಮುಗಿಯಿತು", ml: "കഴിഞ്ഞു" }),
  questionCount: (n: number) =>
    pick(n === 1 ? "1 question" : `${n} questions`, {
      ta: n === 1 ? "1 கேள்வி" : `${n} கேள்விகள்`,
      hi: n === 1 ? "1 प्रश्न" : `${n} प्रश्न`,
      te: n === 1 ? "1 ప్రశ్న" : `${n} ప్రశ్నలు`,
      kn: n === 1 ? "1 ಪ್ರಶ್ನೆ" : `${n} ಪ್ರಶ್ನೆಗಳು`,
      ml: n === 1 ? "1 ചോദ്യം" : `${n} ചോദ്യങ്ങൾ`,
    }),
  score: (score: number, max: number) =>
    pick(`${score} / ${max} correct`, {
      ta: `${score} / ${max} சரியானவை`,
      hi: `${score} / ${max} सही`,
      te: `${max} లో ${score} సరైనవి`,
      kn: `${score} / ${max} ಸರಿ`,
      ml: `${max} ൽ ${score} ശരി`,
    }),
};
