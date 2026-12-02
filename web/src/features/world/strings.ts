/** General Knowledge → World labels (mobile `WorldStrings`): Tamil first; other languages fall back to English. */
import { getLanguage, pick } from "../../kid/i18n";
import type { ContentLang } from "./world";

const t = (ta: string, en: string) => pick(en, { ta });

/** Language for the bundled questions: Tamil, else English. */
export function contentLang(): ContentLang {
  return getLanguage() === "ta" ? "ta" : "en";
}

export const WorldStrings = {
  gk: () => pick("General Knowledge", { ta: "பொது அறிவு", hi: "सामान्य ज्ञान", te: "సాధారణ జ్ఞానం", kn: "ಸಾಮಾನ್ಯ ಜ್ಞಾನ", ml: "പൊതുവിജ്ഞാനം" }),
  title: () => t("உலகம்", "The World"),
  hint: () => t("உலக உருண்டையைச் சுற்றி, ஒரு கண்டத்தைத் தொடு!", "Spin the globe and tap a continent!"),
  keyboardHint: () => t("அம்புக் குறி விசைகளால் சுற்றலாம்.", "Arrow keys turn the globe."),
  globeLabel: () => t("உலக உருண்டை. இழுத்துச் சுற்றலாம்.", "Globe of the world. Drag to spin it."),
  continentsLabel: () => t("கண்டங்கள்", "Continents"),
  back: () => t("பின் செல்", "Back"),
  cardsCount: (n: number) => t(`${n} கேள்வி-பதில்கள்`, `${n} questions and answers`),
  startReading: () => t("படிக்கத் தொடங்கு", "Start reading"),
  continueReading: () => t("தொடர்ந்து படி", "Continue reading"),
  readAgain: () => t("மீண்டும் படி", "Read again"),
  comingSoon: () => t("கேள்விகள் விரைவில் வரும்!", "Questions coming soon!"),
  readSoFar: (read: number, total: number) => t(`படித்தவை: ${read} / ${total}`, `Read: ${read} of ${total}`),
  allRead: () => t("எல்லாம் படித்துவிட்டாய்! அருமை!", "You've read them all! Well done!"),
  cardOf: (i: number, n: number) => t(`${i} / ${n}`, `${i} of ${n}`),
  questionLabel: () => t("கேள்வி", "Question"),
  answerLabel: () => t("விடை", "Answer"),
  previous: () => t("முந்தையது", "Previous"),
  next: () => t("அடுத்தது", "Next"),
  done: () => t("முடிந்தது", "Done"),
  readAloud: () => t("படித்துக் காட்டு", "Read aloud"),
  stopReading: () => t("நிறுத்து", "Stop"),
  loading: () => t("ஏற்றுகிறது…", "Loading…"),
  cardTeaser: () => t("உலக உருண்டையைச் சுற்றி, கண்டங்களைப் பற்றிப் படி.", "Spin the globe and read about the continents."),
  open: () => t("உலகத்தைத் திற", "Open the globe"),
};
