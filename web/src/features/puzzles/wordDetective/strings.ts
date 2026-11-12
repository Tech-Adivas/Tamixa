/**
 * Word Detective copy in the two session languages — port of mobile `WordDetectiveStrings.kt`. Every screen of a session
 * passes the session language, so a Tamil session is entirely Tamil and an English one entirely English (never the app
 * language, never mixed).
 */
import type { DetectiveLanguage, DetectiveMode } from "./model";

export type DetectiveStrings = ReturnType<typeof detectiveStrings>;

export function detectiveStrings(language: DetectiveLanguage) {
  const t = (en: string, ta: string) => (language === "ta" ? ta : en);
  return {
    language,
    // ---------- home
    title: () => t("Word Detective", "சொல் வேட்டை"),
    tagline: () => t("Find it. Reveal it. Learn it!", "கண்டுபிடி. திறந்து பார். கற்றுக்கொள்!"),
    description: () =>
      t(
        "Become a little word detective! Discover hidden words, unlock magical pictures, hear their names and explore a world of new words.",
        "குட்டி சொல் துப்பறிவாளர் ஆகு! மறைந்திருக்கும் சொற்களைக் கண்டுபிடி, மாயப் படங்களைத் திறந்து பார், அவற்றின் பெயர்களைக் கேட்டு, புதிய சொற்களின் உலகைச் சுற்றிப் பார்!",
      ),
    play: () => t("Play Word Detective", "சொல் வேட்டை விளையாடு"),
    album: () => t("My Discovery Album", "என் கண்டுபிடிப்பு ஆல்பம்"),
    progress: () => t("My Progress", "என் முன்னேற்றம்"),
    back: () => t("Back", "பின்செல்"),
    welcome: () =>
      t(
        "Hello, detective! Slide your finger across the letters to find hidden words.",
        "வணக்கம், துப்பறிவாளரே! எழுத்துகளின் மேல் விரலை இழுத்து மறைந்த சொற்களைக் கண்டுபிடி.",
      ),
    // ---------- choices
    chooseLanguage: () => t("Choose your language", "உன் மொழியைத் தேர்ந்தெடு"),
    chooseMode: () => t("How do you want to play?", "எப்படி விளையாட விரும்புகிறாய்?"),
    chooseWorld: () => t("Pick a world to explore", "ஆராய ஒரு உலகத்தைத் தேர்ந்தெடு"),
    chooseLevel: () => t("Pick a level", "ஒரு நிலையைத் தேர்ந்தெடு"),
    modeName: (m: DetectiveMode) => {
      switch (m) {
        case "WordHunter":
          return t("Word Hunter", "சொல் வேட்டைக்காரன்");
        case "MysteryPicture":
          return t("Mystery Picture", "மர்மப் படம்");
        case "PictureQuest":
          return t("Picture Quest", "படத் தேடல்");
        case "AiDetective":
          return t("Detective Challenge", "துப்பறியும் சவால்");
      }
    },
    modeDescription: (m: DetectiveMode) => {
      switch (m) {
        case "WordHunter":
          return t("Find all the words in the list.", "பட்டியலில் உள்ள எல்லாச் சொற்களையும் கண்டுபிடி.");
        case "MysteryPicture":
          return t("Guess the shadow from a riddle.", "புதிரைக் கேட்டு நிழலை ஊகி.");
        case "PictureQuest":
          return t("Find the names of the pictures.", "படங்களின் பெயர்களைக் கண்டுபிடி.");
        case "AiDetective":
          return t("Listen to my clues and find the word.", "என் துப்புகளைக் கேட்டுச் சொல்லைக் கண்டுபிடி.");
      }
    },
    levelsCount: (n: number) => t(`${n} levels`, `${n} நிலைகள்`),
    levelsDone: (done: number, total: number) => t(`${done} of ${total} done`, `${total} இல் ${done} முடிந்தது`),
    locked: () => t("Locked", "பூட்டப்பட்டது"),
    level: (n: number) => t(`Level ${n}`, `நிலை ${n}`),
    unlockHint: () => t("Finish 2 levels of the world before to open it", "இதைத் திறக்க முந்தைய உலகில் 2 நிலைகளை முடி"),
    // ---------- play
    findWords: () => t("Find the hidden words!", "மறைந்திருக்கும் சொற்களைக் கண்டுபிடி!"),
    findPictures: () => t("Find the names of these pictures!", "இந்தப் படங்களின் பெயர்களைக் கண்டுபிடி!"),
    mysteryPrompt: () => t("Who is hiding in the shadow? Find the word!", "நிழலில் ஒளிந்திருப்பது யார்? சொல்லைக் கண்டுபிடி!"),
    listenClue: () => t("Listen to my clue!", "என் துப்பைக் கேள்!"),
    hint: () => t("Hint", "உதவி"),
    pause: () => t("Pause", "இடைநிறுத்து"),
    paused: () => t("Taking a break", "ஓய்வு நேரம்"),
    resume: () => t("Resume", "தொடர்"),
    restart: () => t("Start again", "மீண்டும் தொடங்கு"),
    backToLevels: () => t("Back to levels", "நிலைகளுக்குத் திரும்பு"),
    wordsFound: (found: number, total: number) => t(`${found} of ${total} words`, `${total} இல் ${found} சொற்கள்`),
    praise: (seed: number) => {
      switch (((seed % 4) + 4) % 4) {
        case 0:
          return t("Amazing! You found it!", "அருமை! சரியாகக் கண்டுபிடித்துவிட்டாய்!");
        case 1:
          return t("Super detective!", "சூப்பர் துப்பறிவாளர்!");
        case 2:
          return t("Wonderful eyes!", "அற்புதமான கண்கள்!");
        default:
          return t("You cracked it!", "கண்டுபிடித்துவிட்டாய்!");
      }
    },
    gentleMiss: (seed: number) => {
      switch (((seed % 3) + 3) % 3) {
        case 0:
          return t("That's okay! Try again!", "பரவாயில்லை! மீண்டும் முயற்சி செய்!");
        case 1:
          return t("Look carefully!", "கவனமாகப் பார்!");
        default:
          return t("Almost! Try another line.", "கிட்டத்தட்ட! வேறு வரிசையை முயற்சி செய்.");
      }
    },
    alreadyFound: () => t("You already found that one!", "அதை ஏற்கனவே கண்டுபிடித்துவிட்டாய்!"),
    hintGiven: () => t("Look at the glowing tile — the word starts there!", "ஒளிரும் கட்டத்தைப் பார் — சொல் அங்கே தொடங்குகிறது!"),
    noHints: () => t("No hints left — you can do it!", "உதவிகள் தீர்ந்தன — உன்னால் முடியும்!"),
    // ---------- discovery
    hear: () => t("Hear it", "கேள்"),
    didYouKnow: () => t("Did you know?", "உனக்குத் தெரியுமா?"),
    continueButton: () => t("Continue", "தொடர்"),
    soundUnavailable: () => t("The voice is resting — read the word aloud!", "குரல் ஓய்வெடுக்கிறது — சொல்லை நீயே சத்தமாகப் படி!"),
    // ---------- completion
    caseSolved: () => t("Case solved!", "வழக்கு தீர்ந்தது!"),
    allFound: (n: number) => t(`You found all ${n} words!`, `நீ ${n} சொற்களையும் கண்டுபிடித்தாய்!`),
    playAgain: () => t("Play again", "மீண்டும் விளையாடு"),
    nextLevel: () => t("Next level", "அடுத்த நிலை"),
    chooseCategory: () => t("Choose another world", "வேறு உலகம்"),
    backToGames: () => t("Back to games", "விளையாட்டுகளுக்குத் திரும்பு"),
    // ---------- album / progress
    albumEmpty: () => t("Your album is empty. Find words to fill it!", "உன் ஆல்பம் காலியாக உள்ளது. சொற்களைக் கண்டுபிடித்து நிரப்பு!"),
    foundTimes: (n: number) => t(`Found ${n}×`, `${n} முறை கண்டுபிடித்தாய்`),
    discoveredOn: (date: string) => t(`Found on ${date}`, `${date} அன்று கண்டுபிடித்தாய்`),
    wordsInAlbum: (n: number) => t(`${n} words discovered`, `${n} சொற்கள் கண்டுபிடிக்கப்பட்டன`),
    achievements: () => t("Achievements", "சாதனைகள்"),
    loadFailed: () => t("Something went wrong. Let's try again.", "ஏதோ தவறு நடந்தது. மீண்டும் முயற்சிப்போம்."),
    retry: () => t("Try again", "மீண்டும் முயற்சி"),
    /** Arrow-key help for keyboard players (web only). */
    keyboardHelp: () =>
      t(
        "Keyboard: move with the arrow keys, press Enter on the first and last letter of a word.",
        "விசைப்பலகை: அம்புக் குறி விசைகளால் நகர்ந்து, சொல்லின் முதல் மற்றும் கடைசி எழுத்தில் Enter அழுத்து.",
      ),
  };
}

/** Labels of the language cards are always shown in their own language. */
export const LanguageCards = {
  ENGLISH: "ENGLISH",
  ENGLISH_SUB: "Let's discover words!",
  TAMIL: "தமிழ்",
  TAMIL_SUB: "சொற்களைக் கண்டுபிடிப்போம்!",
} as const;

/** dd/MM/yyyy like mobile `formatDate`. */
export function formatAlbumDate(epochMs: number): string {
  const d = new Date(epochMs);
  if (Number.isNaN(d.getTime())) return "";
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${pad(d.getDate())}/${pad(d.getMonth() + 1)}/${d.getFullYear()}`;
}
