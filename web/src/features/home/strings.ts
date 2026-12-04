/**
 * Home / Categories / Profile / small kid screens copy — copied from mobile `HomeStrings`, `Strings`,
 * `AppearanceStrings`, `PuzzleStrings`, `MemoryMatchStrings`, `TangramStrings`, `RhymeCatcherStrings`,
 * `UiStrings`, `ActivitiesStrings` and `DoYouKnowStrings` (same translations, English fallback).
 */
import { getLanguage, pick } from "../../kid/i18n";

/** mobile `HomeStrings` */
export const HomeStrings = {
  readyForAdventure: () => pick("Ready for today's adventure?", { ta: "இன்றைய சாகசத்துக்கு தயாரா?", hi: "आज के रोमांच के लिए तैयार हो?", te: "ఈరోజు సాహసానికి సిద్ధమా?", kn: "ಇಂದಿನ ಸಾಹಸಕ್ಕೆ ತಯಾರಾ?", ml: "ഇന്നത്തെ സാഹസികയാത്രയ്ക്ക് തയ്യാറാണോ?" }),
  dayStreak: () => pick("Day Streak", { ta: "நாள் தொடர்", hi: "दिनों की लड़ी", te: "రోజుల వరుస", kn: "ದಿನಗಳ ಸರಣಿ", ml: "ദിവസ തുടർച്ച" }),
  stars: () => pick("Stars", { ta: "நட்சத்திரங்கள்", hi: "सितारे", te: "నక్షత్రాలు", kn: "ನಕ್ಷತ್ರಗಳು", ml: "നക്ഷത്രങ്ങൾ" }),
  thisWeek: () => pick("This Week", { ta: "இந்த வாரம்", hi: "इस हफ़्ते", te: "ఈ వారం", kn: "ಈ ವಾರ", ml: "ഈ ആഴ്ച" }),
  keepLearning: () => pick("Keep learning every day!", { ta: "தினமும் கற்றுக்கொள்!", hi: "हर दिन सीखते रहो!", te: "రోజూ నేర్చుకుంటూ ఉండు!", kn: "ಪ್ರತಿದಿನ ಕಲಿಯುತ್ತಾ ಇರು!", ml: "എല്ലാ ദിവസവും പഠിച്ചുകൊണ്ടിരിക്കൂ!" }),
  notifications: () => pick("Notifications", { ta: "அறிவிப்புகள்", hi: "सूचनाएँ", te: "నోటిఫికేషన్‌లు", kn: "ಅಧಿಸೂಚನೆಗಳು", ml: "അറിയിപ്പുകൾ" }),
  openProfile: () => pick("My profile", { ta: "என் சுயவிவரம்", hi: "मेरी प्रोफ़ाइल", te: "నా ప్రొఫైల్", kn: "ನನ್ನ ಪ್ರೊಫೈಲ್", ml: "എന്റെ പ്രൊഫൈൽ" }),

  todaysDiscovery: () => pick("Today's Discovery", { ta: "இன்றைய கண்டுபிடிப்பு", hi: "आज की खोज", te: "ఈరోజు ఆవిష్కరణ", kn: "ಇಂದಿನ ಅನ್ವೇಷಣೆ", ml: "ഇന്നത്തെ കണ്ടെത്തൽ" }),
  createStoryTitle: () => pick("Make your own story", { ta: "உன் கதையை உருவாக்கு", hi: "अपनी कहानी बनाओ", te: "నీ సొంత కథ తయారు చెయ్యి", kn: "ನಿನ್ನದೇ ಕಥೆ ಮಾಡು", ml: "നിന്റെ സ്വന്തം കഥ ഉണ്ടാക്കൂ" }),
  createStoryBody: () => pick("Tamixa will tell a story made just for you!", { ta: "உனக்கே உனக்கான ஒரு கதையை Tamixa சொல்லும்!", hi: "Tamixa तुम्हारे लिए खास कहानी सुनाएगा!", te: "Tamixa నీ కోసమే తయారైన కథ చెబుతుంది!", kn: "Tamixa ನಿನಗಾಗಿಯೇ ಮಾಡಿದ ಕಥೆ ಹೇಳುತ್ತದೆ!", ml: "Tamixa നിനക്കായി മാത്രം ഉണ്ടാക്കിയ ഒരു കഥ പറയും!" }),
  create: () => pick("Create", { ta: "உருவாக்கு", hi: "बनाओ", te: "తయారు చెయ్యి", kn: "ರಚಿಸು", ml: "ഉണ്ടാക്കൂ" }),
  riddleSlideTitle: () => pick("Riddle of the Day", { ta: "இன்றைய விடுகதை", hi: "आज की पहेली", te: "ఈరోజు పొడుపు కథ", kn: "ಇಂದಿನ ಒಗಟು", ml: "ഇന്നത്തെ കടങ്കഥ" }),
  riddleSlideBody: () => pick("Can you crack today's riddle?", { ta: "இன்றைய விடுகதையை உன்னால் கண்டுபிடிக்க முடியுமா?", hi: "क्या तुम आज की पहेली सुलझा सकते हो?", te: "ఈరోజు పొడుపు కథను విప్పగలవా?", kn: "ಇಂದಿನ ಒಗಟನ್ನು ಬಿಡಿಸಬಲ್ಲೆಯಾ?", ml: "ഇന്നത്തെ കടങ്കഥയുടെ ഉത്തരം കണ്ടെത്താമോ?" }),
  play: () => pick("Play", { ta: "விளையாடு", hi: "खेलो", te: "ఆడు", kn: "ಆಡು", ml: "കളിക്കൂ" }),

  kuralOfTheDay: () => pick("Thirukkural of the Day", { ta: "இன்றைய திருக்குறள்", hi: "आज का थिरुक्कुरल", te: "ఈరోజు తిరుక్కురళ్", kn: "ಇಂದಿನ ತಿರುಕ್ಕುರಳ್", ml: "ഇന്നത്തെ തിരുക്കുറൾ" }),
  kuralNumber: (n: number) => pick(`Kural ${n}`, { ta: `குறள் ${n}`, hi: `कुरल ${n}`, te: `కురళ్ ${n}`, kn: `ಕುರಳ್ ${n}`, ml: `കുറൾ ${n}` }),
  read: () => pick("Read", { ta: "படி", hi: "पढ़ो", te: "చదువు", kn: "ಓದು", ml: "വായിക്കൂ" }),
  kuralDone: () => pick("Done ✓", { ta: "படித்தாயிற்று ✓", hi: "हो गया ✓", te: "పూర్తయింది ✓", kn: "ಮುಗಿಯಿತು ✓", ml: "കഴിഞ്ഞു ✓" }),

  curiosityCorner: () => pick("Curiosity Corner", { ta: "ஆர்வ மூலை", hi: "जिज्ञासा कोना", te: "కుతూహల మూల", kn: "ಕುತೂಹಲದ ಮೂಲೆ", ml: "ജിജ്ഞാസ കോർണർ" }),
  seeAll: () => pick("See all", { ta: "அனைத்தும்", hi: "सब देखो", te: "అన్నీ చూడు", kn: "ಎಲ್ಲಾ ನೋಡು", ml: "എല്ലാം കാണൂ" }),
  exploreSection: () => pick("Explore", { ta: "ஆராய்வோம்", hi: "खोजो", te: "అన్వేషించు", kn: "ಅನ್ವೇಷಿಸು", ml: "കണ്ടെത്തൂ" }),
  continueYourStory: () => pick("Continue Your Story", { ta: "கதையைத் தொடரு", hi: "अपनी कहानी जारी रखो", te: "నీ కథ కొనసాగించు", kn: "ನಿನ್ನ ಕಥೆ ಮುಂದುವರಿಸು", ml: "നിന്റെ കഥ തുടരൂ" }),
  viewAll: () => pick("View all", { ta: "அனைத்தும்", hi: "सब देखो", te: "అన్నీ చూడు", kn: "ಎಲ್ಲಾ ನೋಡು", ml: "എല്ലാം കാണൂ" }),
  percentCompleted: (p: number) => pick(`${p}% completed`, { ta: `${p}% முடிந்தது`, hi: `${p}% पूरा हुआ`, te: `${p}% పూర్తయింది`, kn: `${p}% ಮುಗಿದಿದೆ`, ml: `${p}% പൂർത്തിയായി` }),
  skillQuest: () => pick("Skill Quest", { ta: "திறன் தேடல்", hi: "कौशल खोज", te: "నైపుణ్య యాత్ర", kn: "ಕೌಶಲ ಸಾಹಸ", ml: "കഴിവ് യാത്ര" }),
  allGames: () => pick("All Games", { ta: "எல்லா விளையாட்டுகளும்", hi: "सभी खेल", te: "అన్ని ఆటలు", kn: "ಎಲ್ಲಾ ಆಟಗಳು", ml: "എല്ലാ കളികളും" }),

  riddles: () => pick("Riddles", { ta: "விடுகதைகள்", hi: "पहेलियाँ", te: "పొడుపు కథలు", kn: "ಒಗಟುಗಳು", ml: "കടങ്കഥകൾ" }),
  tongueTwisters: () => pick("Tongue Twisters", { ta: "நா நெகிழ்", hi: "टंग ट्विस्टर", te: "నాలుక మెలికలు", kn: "ನಾಲಿಗೆ ತಿರುಗಿಸುವ ಪದಗಳು", ml: "നാക്കുളുക്കികൾ" }),
  didYouKnow: () => pick("Did You Know?", { ta: "தெரியுமா?", hi: "क्या तुम जानते हो?", te: "నీకు తెలుసా?", kn: "ನಿನಗೆ ಗೊತ್ತೇ?", ml: "നിനക്കറിയാമോ?" }),
  brainTeasers: () => pick("Brain Teasers", { ta: "மூளைக்கு வேலை", hi: "दिमागी पहेलियाँ", te: "మెదడుకు మేత", kn: "ಬುದ್ಧಿ ಕಸರತ್ತು", ml: "ബുദ്ധിക്കളികൾ" }),
  proverbs: () => pick("Proverbs", { ta: "பழமொழிகள்", hi: "कहावतें", te: "సామెతలు", kn: "ಗಾದೆಗಳು", ml: "പഴഞ്ചൊല്ലുകൾ" }),
  thirukkural: () => pick("Thirukkural", { ta: "திருக்குறள்", hi: "थिरुक्कुरल", te: "తిరుక్కురళ్", kn: "ತಿರುಕ್ಕುರಳ್", ml: "തിരുക്കുറൾ" }),

  series: () => pick("Series", { ta: "தொடர்கள்", hi: "सीरीज़", te: "సిరీస్", kn: "ಸರಣಿ", ml: "പരമ്പര" }),
  pov: () => pick("POV", { ta: "பார்வை", hi: "POV", te: "POV", kn: "ದೃಷ್ಟಿಕೋನ", ml: "POV" }),
  activities: () => pick("Activities", { ta: "செயல்பாடுகள்", hi: "गतिविधियाँ", te: "కార్యకలాపాలు", kn: "ಚಟುವಟಿಕೆಗಳು", ml: "പ്രവർത്തനങ്ങൾ" }),

  tangram: () => pick("Tangram", { ta: "டேன்கிராம்", hi: "टैनग्राम", te: "టాంగ్రామ్", kn: "ಟ್ಯಾಂಗ್ರಾಮ್", ml: "ടാൻഗ്രാം" }),
  abacusSpeedMaths: () => pick("Abacus Speed Maths", { ta: "அபாகஸ் கணிதம்", hi: "अबेकस स्पीड मैथ्स", te: "అబాకస్ స్పీడ్ మ్యాథ్స్", kn: "ಅಬ್ಯಾಕಸ್ ವೇಗದ ಗಣಿತ", ml: "അബാക്കസ് സ്പീഡ് കണക്ക്" }),

  dailyChallenge: () => pick("Daily Challenge", { ta: "தினசரி சவால்", hi: "आज की चुनौती", te: "రోజువారీ సవాలు", kn: "ದಿನದ ಸವಾಲು", ml: "ദിവസ വെല്ലുവിളി" }),
  dailyChallengeHint: () => pick("Can you solve today's brain puzzle?", { ta: "இன்றைய மூளைப் புதிரைத் தீர்க்க முடியுமா?", hi: "क्या तुम आज की दिमागी पहेली सुलझा सकते हो?", te: "ఈరోజు మెదడు పజిల్‌ను పరిష్కరించగలవా?", kn: "ಇಂದಿನ ಬುದ್ಧಿ ಒಗಟನ್ನು ಬಿಡಿಸಬಲ್ಲೆಯಾ?", ml: "ഇന്നത്തെ ബുദ്ധിപ്രശ്നം പരിഹരിക്കാമോ?" }),
  starsReward: (n: number) => pick(`${n} Stars`, { ta: `${n} நட்சத்திரங்கள்`, hi: `${n} सितारे`, te: `${n} నక్షత్రాలు`, kn: `${n} ನಕ್ಷತ್ರಗಳು`, ml: `${n} നക്ഷത്രങ്ങൾ` }),
  startChallenge: () => pick("Start Challenge", { ta: "தொடங்கு", hi: "चुनौती शुरू करो", te: "సవాలు ప్రారంభించు", kn: "ಸವಾಲು ಶುರುಮಾಡು", ml: "വെല്ലുവിളി തുടങ്ങൂ" }),
};

/** mobile `Strings` (subset used here) */
export const S = {
  goodMorning: () => pick("Good morning", { ta: "காலை வணக்கம்", hi: "शुभ प्रभात", te: "శుభోదయం", kn: "ಶುಭೋದಯ", ml: "സുപ്രഭാതം" }),
  goodAfternoon: () => pick("Good afternoon", { ta: "மதிய வணக்கம்", hi: "शुभ दोपहर", te: "శుభ మధ్యాహ్నం", kn: "ಶುಭ ಮಧ್ಯಾಹ್ನ", ml: "ശുഭ ഉച്ചയ്ക്ക്" }),
  goodEvening: () => pick("Good evening", { ta: "மாலை வணக்கம்", hi: "शुभ संध्या", te: "శుభ సాయంత్రం", kn: "ಶುಭ ಸಂಜೆ", ml: "ശുഭ സന്ധ്യ" }),

  search: () => pick("Search", { ta: "தேடு", hi: "खोजें", te: "వెతకండి", kn: "ಹುಡುಕಿ", ml: "തിരയുക" }),
  searchStories: () => pick("Search stories", { ta: "கதைகளைத் தேடு", hi: "कहानियाँ खोजें", te: "కథలు వెతకండి", kn: "ಕಥೆಗಳನ್ನು ಹುಡುಕಿ", ml: "കഥകൾ തിരയുക" }),
  searchingStories: () => pick("Searching stories...", { ta: "கதைகளைத் தேடுகிறது...", hi: "कहानियाँ खोज रहे हैं...", te: "కథలు వెతుకుతోంది...", kn: "ಕಥೆಗಳನ್ನು ಹುಡುಕಲಾಗುತ್ತಿದೆ...", ml: "കഥകൾ തിരയുന്നു..." }),
  noSearchResults: () => pick("No results found", { ta: "முடிவுகள் இல்லை", hi: "कोई परिणाम नहीं", te: "ఫలితాలు ఏవీ దొరకలేదు", kn: "ಯಾವುದೇ ಫಲಿತಾಂಶ ಸಿಗಲಿಲ್ಲ", ml: "ഫലങ്ങളൊന്നും കണ്ടെത്തിയില്ല" }),
  noSearchResultsHint: () => pick("Try different keywords", { ta: "வேறு சொற்களை முயற்சிக்கவும்", hi: "दूसरे शब्द आज़माएं", te: "వేరే పదాలు ప్రయత్నించండి", kn: "ಬೇರೆ ಪದಗಳನ್ನು ಪ್ರಯತ್ನಿಸಿ", ml: "മറ്റ് വാക്കുകൾ ശ്രമിക്കൂ" }),
  discoverStories: () => pick("Discover stories", { ta: "கதைகளைக் கண்டறியுங்கள்", hi: "कहानियाँ खोजें", te: "కథలను కనుగొనండి", kn: "ಕಥೆಗಳನ್ನು ಅನ್ವೇಷಿಸಿ", ml: "കഥകൾ കണ്ടെത്തൂ" }),
  searchWhatYouCanFindHint: () => pick("You can search by title, theme, or keyword", { ta: "தலைப்பு, தீம் அல்லது விசைச்சொல்லாக தேடலாம்", hi: "नाम, थीम या कीवर्ड से खोजें", te: "పేరు, థీమ్ లేదా కీవర్డ్‌తో వెతకవచ్చు", kn: "ಶೀರ್ಷಿಕೆ, ವಿಷಯ ಅಥವಾ ಕೀವರ್ಡ್ ಮೂಲಕ ಹುಡುಕಬಹುದು", ml: "പേര്, വിഷയം, അല്ലെങ്കിൽ വാക്ക് കൊണ്ട് തിരയാം" }),
  searchMinCharactersHint: () => pick("Type at least 2 characters to search stories", { ta: "கதைகளைத் தேட இரண்டு எழுத்துகள் அல்லது அதற்கு மேல் தட்டச்சு செய்யவும்", hi: "कहानियाँ खोजने के लिए कम से दो अक्षर टाइप करें", te: "కథలు వెతకడానికి కనీసం 2 అక్షరాలు టైప్ చేయండి", kn: "ಕಥೆಗಳನ್ನು ಹುಡುಕಲು ಕನಿಷ್ಠ 2 ಅಕ್ಷರಗಳನ್ನು ಟೈಪ್ ಮಾಡಿ", ml: "കഥകൾ തിരയാൻ കുറഞ്ഞത് 2 അക്ഷരങ്ങൾ ടൈപ്പ് ചെയ്യുക" }),
  storyFound: () => pick("story found", { ta: "கதை கிடைத்தது", hi: "कहानी मिली", te: "కథ దొరికింది", kn: "ಕಥೆ ಸಿಕ್ಕಿದೆ", ml: "കഥ കണ്ടെത്തി" }),
  storiesFound: () => pick("stories found", { ta: "கதைகள் கிடைத்தன", hi: "कहानियाँ मिलीं", te: "కథలు దొరికాయి", kn: "ಕಥೆಗಳು ಸಿಕ್ಕಿವೆ", ml: "കഥകൾ കണ്ടെത്തി" }),

  favorites: () => pick("Favorites", { ta: "பிடித்தவை", hi: "पसंदीदा", te: "ఇష్టమైనవి", kn: "ಮೆಚ್ಚಿನವು", ml: "പ്രിയപ്പെട്ടവ" }),
  noFavoritesYet: () => pick("No favorites yet", { ta: "விருப்பங்கள் இல்லை", hi: "अभी कोई पसंदीदा नहीं", te: "ఇంకా ఇష్టమైనవి లేవు", kn: "ಇನ್ನೂ ಮೆಚ್ಚಿನವುಗಳಿಲ್ಲ", ml: "ഇതുവരെ പ്രിയപ്പെട്ടവയില്ല" }),
  noFavoritesHint: () => pick("Tap the heart on stories to add them here", { ta: "கதைகளில் இதயத்தை தட்டுங்கள்", hi: "कहानियों पर दिल दबाएं", te: "ఇక్కడ చేర్చడానికి కథలపై హార్ట్ నొక్కండి", kn: "ಇಲ್ಲಿ ಸೇರಿಸಲು ಕಥೆಗಳಲ್ಲಿನ ಹೃದಯವನ್ನು ಟ್ಯಾಪ್ ಮಾಡಿ", ml: "കഥകൾ ഇവിടെ ചേർക്കാൻ ഹൃദയം തൊടൂ" }),
  tapToAddFavorites: () => pick("Play stories and tap the heart to add to favorites", { ta: "கதைகளை இயக்கி இதயத்தில் தட்டுங்கள்", hi: "कहानियाँ सुनकर दिल पर टैप करें", te: "కథలు ప్లే చేసి, ఇష్టమైనవాటిలో చేర్చడానికి హార్ట్ నొక్కండి", kn: "ಕಥೆಗಳನ್ನು ಪ್ಲೇ ಮಾಡಿ ಮತ್ತು ಮೆಚ್ಚಿನವುಗಳಿಗೆ ಸೇರಿಸಲು ಹೃದಯ ಟ್ಯಾಪ್ ಮಾಡಿ", ml: "കഥകൾ പ്ലേ ചെയ്ത് പ്രിയപ്പെട്ടവയിൽ ചേർക്കാൻ ഹൃദയം തൊടൂ" }),
  removeFromFavorites: () => pick("Remove from favorites", { ta: "பிடித்தவைகளிலிருந்து நீக்கு", hi: "पसंदीदा से हटाएं", te: "ఇష్టమైనవాటి నుండి తీసివేయండి", kn: "ಮೆಚ್ಚಿನವುಗಳಿಂದ ತೆಗೆದುಹಾಕಿ", ml: "പ്രിയപ്പെട്ടവയിൽ നിന്ന് നീക്കുക" }),

  listeningHistory: () => pick("Listening History", { ta: "நீங்கள் கேட்டக் கதைகள்", hi: "सुनने का इतिहास", te: "వినిన చరిత్ర", kn: "ಕೇಳಿದ ಇತಿಹಾಸ", ml: "കേൾവി ചരിത്രം" }),
  noListeningHistoryYet: () => pick("No listening history yet", { ta: "இன்னும் 'நீங்கள் கேட்ட கதைகள்' இல்லை", hi: "अभी सुनने का इतिहास नहीं", te: "ఇంకా వినిన చరిత్ర లేదు", kn: "ಇನ್ನೂ ಕೇಳಿದ ಇತಿಹಾಸವಿಲ್ಲ", ml: "ഇതുവരെ കേൾവി ചരിത്രമില്ല" }),
  noListeningHistoryHint: () => pick("Play stories and your progress will show here", { ta: "கதைகளை இயக்கவும், உங்கள் முன்னேற்றம் இங்கே காண்பிக்கப்படும்", hi: "कहानियाँ बजाएं, आपकी प्रगति यहाँ दिखेगी", te: "కథలు ప్లే చేయండి, మీ పురోగతి ఇక్కడ కనిపిస్తుంది", kn: "ಕಥೆಗಳನ್ನು ಪ್ಲೇ ಮಾಡಿ, ನಿಮ್ಮ ಪ್ರಗತಿ ಇಲ್ಲಿ ಕಾಣಿಸುತ್ತದೆ", ml: "കഥകൾ പ്ലേ ചെയ്യൂ, നിങ്ങളുടെ പുരോഗതി ഇവിടെ കാണാം" }),
  continueFrom: (min: number, sec: number) =>
    pick(`Continue from ${min}m ${sec}s`, { ta: `தொடர் ${min}நிமி ${sec}வி`, hi: `जारी रखें ${min}मि ${sec}से`, te: `${min}ని ${sec}సె నుండి కొనసాగించండి`, kn: `${min}ನಿ ${sec}ಸೆ ಇಂದ ಮುಂದುವರಿಸಿ`, ml: `${min}m ${sec}s മുതൽ തുടരുക` }),
  play: () => pick("Play", { ta: "இயக்கு", hi: "चलाएं", te: "ప్లే", kn: "ಆಡು", ml: "പ്ലേ" }),

  achievements: () => pick("Goals", { ta: "லட்சியங்கள்", hi: "उपलब्धियाँ", te: "లక్ష్యాలు", kn: "ಗುರಿಗಳು", ml: "ലക്ഷ്യങ്ങൾ" }),
  achievementsSubtitle: () => pick("Listen to stories to earn badges", { ta: "கதைகளைக் கேட்டு பதக்கங்களைப் பெறுங்கள்", hi: "कहानियाँ सुनकर बैज कमाएँ", te: "బ్యాడ్జ్‌లు పొందడానికి కథలు వినండి", kn: "ಬ್ಯಾಡ್ಜ್‌ಗಳನ್ನು ಗಳಿಸಲು ಕಥೆಗಳನ್ನು ಕೇಳಿ", ml: "ബാഡ്ജുകൾ നേടാൻ കഥകൾ കേൾക്കൂ" }),

  readingStreakTitle: () => pick("Reading streak", { ta: "படிப்புத் தொடர்", hi: "पढ़ने की लकीर", te: "చదువు వరుస", kn: "ಓದುವ ಸರಣಿ", ml: "വായനാ തുടർച്ച" }),
  streakLengthSubtitle: (days: number) =>
    days === 1
      ? pick("day streak", { ta: "நாள் தொடர்", hi: "दिन की लकीर", te: "రోజు వరుస", kn: "ದಿನದ ಸರಣಿ", ml: "ദിവസ തുടർച്ച" })
      : pick("days streak", { ta: "நாட்கள் தொடர்", hi: "दिनों की लकीर", te: "రోజుల వరుస", kn: "ದಿನಗಳ ಸರಣಿ", ml: "ദിവസ തുടർച്ച" }),
  streakStatusActive: () => pick("🔥 Active", { ta: "🔥 செயலில்", hi: "🔥 सक्रिय", te: "🔥 చురుకుగా", kn: "🔥 ಸಕ್ರಿಯ", ml: "🔥 സജീവം" }),
  streakBestLabel: () => pick("Best streak", { ta: "சிறந்த தொடர்", hi: "सबसे लंबी लकीर", te: "అత్యుత్తమ వరుస", kn: "ಅತ್ಯುತ್ತಮ ಸರಣಿ", ml: "ഏറ്റവും മികച്ച തുടർച്ച" }),
  streakBestDays: (n: number) =>
    pick(n === 1 ? "1 day" : `${n} days`, { ta: `${n} நாட்கள்`, hi: `${n} दिन`, te: n === 1 ? "1 రోజు" : `${n} రోజులు`, kn: n === 1 ? "1 ದಿನ" : `${n} ದಿನಗಳು`, ml: n === 1 ? "1 ദിവസം" : `${n} ദിവസം` }),
  streakLastReadLabel: () => pick("Last listened", { ta: "கடைசியாகக் கேட்டது", hi: "आख़िरी बार सुना", te: "చివరిగా విన్నది", kn: "ಕೊನೆಯದಾಗಿ ಕೇಳಿದ್ದು", ml: "അവസാനം കേട്ടത്" }),
  streakNoDataYet: () => pick("No streak data yet. Start listening to build one!", { ta: "இன்னும் தொடர் தரவு இல்லை. கதை கேட்டுத் தொடங்குங்கள்!", hi: "अभी कोई स्ट्रीक डेटा नहीं। सुनना शुरू करें!", te: "ఇంకా వరుస వివరాలు లేవు. వినడం మొదలుపెట్టి వరుస పెంచుకో!", kn: "ಇನ್ನೂ ಸರಣಿ ಮಾಹಿತಿ ಇಲ್ಲ. ಸರಣಿ ಕಟ್ಟಲು ಕೇಳಲು ಶುರುಮಾಡಿ!", ml: "ഇതുവരെ തുടർച്ച വിവരങ്ങളില്ല. ഒരെണ്ണം ഉണ്ടാക്കാൻ കേട്ടുതുടങ്ങൂ!" }),

  /** Profile page title ("Me"). */
  profile: () => pick("Me", { ta: "நான்", hi: "मैं", te: "నేను", kn: "ನಾನು", ml: "ഞാൻ" }),
  quickActions: () => pick("Quick Actions", { ta: "விரைவு செயல்கள்", hi: "त्वरित क्रियाएँ", te: "త్వరిత చర్యలు", kn: "ತ್ವರಿತ ಕ್ರಿಯೆಗಳು", ml: "പെട്ടെന്നുള്ള പ്രവർത്തനങ്ങൾ" }),
  tabMyVoiceAndAvatar: () => pick("My voice & Avatar", { ta: "குரல் & அவதாரம்", hi: "आवाज़ और अवतार", te: "నా వాయిస్ & అవతార్", kn: "ನನ್ನ ಧ್ವನಿ & ಅವತಾರ", ml: "എന്റെ ശബ്ദവും അവതാറും" }),
  settingsAndMore: () => pick("Settings & More", { ta: "அமைப்புகள் மற்றும் மேலும்", hi: "सेटिंग्स और अधिक", te: "సెట్టింగ్‌లు & మరిన్ని", kn: "ಸೆಟ್ಟಿಂಗ್ಸ್ & ಇನ್ನಷ್ಟು", ml: "ക്രമീകരണങ്ങളും മറ്റും" }),
  premiumSubscription: () => pick("Premium Subscription", { ta: "பிரீமியம் சந்தா", hi: "प्रीमियम सदस्यता", te: "ప్రీమియం సబ్‌స్క్రిప్షన్", kn: "ಪ್ರೀಮಿಯಂ ಚಂದಾದಾರಿಕೆ", ml: "പ്രീമിയം സബ്സ്ക്രിപ്ഷൻ" }),
  crisisHelp: () => pick("Crisis help", { ta: "அவசர உதவிக்கு", hi: "संकट सहायता", te: "సంక్షోభ సహాయం", kn: "ತುರ್ತು ಸಹಾಯ", ml: "അടിയന്തര സഹായം" }),
  lifeReadinessMenuItem: () => pick("Life readiness snapshot", { ta: "வாழ்க்கைத் தயார்நிலை (விளக்கப்படம்)", hi: "जीवन तैयारी (चार्ट)", te: "జీవన సంసిద్ధత సారాంశం", kn: "ಜೀವನ ಸಿದ್ಧತೆಯ ಸಾರಾಂಶ", ml: "ജീവിത തയ്യാറെടുപ്പ് ചിത്രം" }),
  settings: () => pick("Settings", { ta: "அமைப்புகள்", hi: "सेटिंग्स", te: "సెట్టింగ్‌లు", kn: "ಸೆಟ್ಟಿಂಗ್‌ಗಳು", ml: "ക്രമീകരണങ്ങൾ" }),
  profileLearningProgressSection: () => pick("Learning & progress", { ta: "கற்றல் மற்றும் முன்னேற்றம்", hi: "सीखने और प्रगति", te: "నేర్చుకోవడం & పురోగతి", kn: "ಕಲಿಕೆ ಮತ್ತು ಪ್ರಗತಿ", ml: "പഠനവും പുരോഗതിയും" }),
  forParentsSectionTitle: () => pick("For parents", { ta: "பெற்றோருக்கு", hi: "अभिभावकों के लिए", te: "తల్లిదండ్రుల కోసం", kn: "ಪೋಷಕರಿಗಾಗಿ", ml: "മാതാപിതാക്കൾക്ക്" }),
  stories: () => pick("Stories", { ta: "கதைகள்", hi: "कहानियाँ", te: "కథలు", kn: "ಕಥೆಗಳು", ml: "കഥകൾ" }),
  tabVoiceUpload: () => pick("Voice", { ta: "குரல்", hi: "आवाज़", te: "వాయిస్", kn: "ಧ್ವನಿ", ml: "ശബ്ദം" }),
  tabStoryTellingAvatar: () => pick("Avatar", { ta: "அவதாரம்", hi: "अवतार", te: "అవతార్", kn: "ಅವತಾರ", ml: "അവതാർ" }),
  /** Not a mobile string (mobile has no parent dashboard); translated here. */
  parentDashboard: () => pick("Parent dashboard", { ta: "பெற்றோர் டாஷ்போர்டு", hi: "अभिभावक डैशबोर्ड", te: "తల్లిదండ్రుల డాష్‌బోర్డ్", kn: "ಪೋಷಕರ ಡ್ಯಾಶ್‌ಬೋರ್ಡ್", ml: "രക്ഷിതാവിന്റെ ഡാഷ്ബോർഡ്" }),
  name: () => pick("Name", { ta: "பெயர்", hi: "नाम", te: "పేరు", kn: "ಹೆಸರು", ml: "പേര്" }),
  nickname: () => pick("Nickname", { ta: "புனைப்பெயர்", hi: "उपनाम", te: "ముద్దుపేరు", kn: "ಅಡ್ಡಹೆಸರು", ml: "വിളിപ്പേര്" }),
  nicknameHint: () => pick("Your name or nickname (shown instead of mobile number)", { ta: "உங்கள் பெயர் அல்லது புனைப்பெயர் (மொபைல் எண்ணுக்கு பதிலாக காட்டப்படும்)", hi: "आपका नाम या उपनाम (मोबाइल नंबर के बजाय दिखाया जाएगा)", te: "మీ పేరు లేదా ముద్దుపేరు (మొబైల్ నంబర్‌కు బదులుగా చూపబడుతుంది)", kn: "ನಿಮ್ಮ ಹೆಸರು ಅಥವಾ ಅಡ್ಡಹೆಸರು (ಮೊಬೈಲ್ ಸಂಖ್ಯೆಯ ಬದಲು ತೋರಿಸಲಾಗುತ್ತದೆ)", ml: "നിങ്ങളുടെ പേര് അല്ലെങ്കിൽ വിളിപ്പേര് (മൊബൈൽ നമ്പറിനു പകരം കാണിക്കും)" }),
  cancel: () => pick("Cancel", { ta: "ரத்து", hi: "रद्द करें", te: "రద్దు", kn: "ರದ್ದುಮಾಡಿ", ml: "റദ്ദാക്കുക" }),
  save: () => pick("Save", { ta: "சேமி", hi: "सहेजें", te: "సేవ్ చేయండి", kn: "ಉಳಿಸಿ", ml: "സേവ് ചെയ്യുക" }),
  edit: () => pick("Edit", { ta: "திருத்து", hi: "संपादित करें", te: "మార్చండి", kn: "ತಿದ್ದಿ", ml: "എഡിറ്റ് ചെയ്യുക" }),
  somethingWentWrong: () => pick("Something went wrong. Please try again.", { ta: "ஏதோ தவறியது. மீண்டும் முயற்சிக்கவும்.", hi: "कुछ गलत हो गया। फिर कोशिश करें।", te: "ఏదో పొరపాటు జరిగింది. దయచేసి మళ్ళీ ప్రయత్నించండి.", kn: "ಏನೋ ತಪ್ಪಾಗಿದೆ. ದಯವಿಟ್ಟು ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ.", ml: "എന്തോ പിഴച്ചു. ദയവായി വീണ്ടും ശ്രമിക്കുക." }),
  logout: () => pick("Logout", { ta: "வெளியேறு", hi: "लॉग आउट", te: "లాగౌట్", kn: "ಲಾಗ್ ಔಟ್", ml: "ലോഗൗട്ട്" }),
  logoutConfirmTitle: () => pick("Log out?", { ta: "வெளியேறவா?", hi: "लॉग आउट करें?", te: "లాగౌట్ చేయాలా?", kn: "ಲಾಗ್ ಔಟ್ ಮಾಡಬೇಕೇ?", ml: "ലോഗൗട്ട് ചെയ്യണോ?" }),
  logoutConfirmMessage: () => pick("You will be signed out. Sign in again to continue.", { ta: "நீங்கள் வெளியேறுவீர்கள். மீண்டும் உள்நுழைய நீங்கள் உள்நுழைய வேண்டும்.", hi: "आप लॉग आउट हो जाएंगे। दोबारा प्रवेश करने के लिए साइन इन करें।", te: "మీరు సైన్ అవుట్ అవుతారు. కొనసాగడానికి మళ్ళీ సైన్ ఇన్ చేయండి.", kn: "ನಿಮ್ಮನ್ನು ಸೈನ್ ಔಟ್ ಮಾಡಲಾಗುತ್ತದೆ. ಮುಂದುವರಿಸಲು ಮತ್ತೆ ಸೈನ್ ಇನ್ ಮಾಡಿ.", ml: "നിങ്ങൾ സൈൻ ഔട്ട് ആകും. തുടരാൻ വീണ്ടും സൈൻ ഇൻ ചെയ്യുക." }),
  language: () => pick("Language", { ta: "மொழி", hi: "भाषा", te: "భాష", kn: "ಭಾಷೆ", ml: "ഭാഷ" }),
  languageSelectionSubtitle: () => pick("Library, narration, and activities follow this language. Change anytime in Settings.", { ta: "நூலகம், விளக்கம் மற்றும் செயல்பாடுகள் இந்த மொழியில். அமைப்புகளில் எப்போதும் மாற்றலாம்.", hi: "लाइब्रेरी, बोलकर सुनाना और गतिविधियाँ इसी भाषा में। सेटिंग्स में कभी भी बदलें।", te: "లైబ్రరీ, కథనం (నేరేషన్) మరియు కార్యకలాపాలు ఈ భాషలో ఉంటాయి. సెట్టింగ్‌లలో ఎప్పుడైనా మార్చుకోవచ్చు.", kn: "ಲೈಬ್ರರಿ, ನಿರೂಪಣೆ ಮತ್ತು ಚಟುವಟಿಕೆಗಳು ಈ ಭಾಷೆಯಲ್ಲಿರುತ್ತವೆ. ಸೆಟ್ಟಿಂಗ್‌ಗಳಲ್ಲಿ ಯಾವಾಗ ಬೇಕಾದರೂ ಬದಲಿಸಬಹುದು.", ml: "ലൈബ്രറി, വിവരണവും പ്രവർത്തനങ്ങളും ഈ ഭാഷയിലായിരിക്കും. ക്രമീകരണങ്ങളിൽ എപ്പോൾ വേണമെങ്കിലും മാറ്റാം." }),
  selected: () => pick("Selected", { ta: "தேர்ந்தெடுக்கப்பட்டது", hi: "चयनित", te: "ఎంచుకున్నది", kn: "ಆಯ್ಕೆಮಾಡಲಾಗಿದೆ", ml: "തിരഞ്ഞെടുത്തു" }),

  categoryTales: () => "Kadhaikalam",
  categoryRhymes: () => pick("Rhymes", { ta: "பாடல்கள்", hi: "कविताएँ", te: "పాటలు", kn: "ಶಿಶುಗೀತೆಗಳು", ml: "പാട്ടുകൾ" }),
  categoryLearnWithTamixa: () => pick("Learn with Tamixa", { ta: "Tamixa உடன் கற்போம்", hi: "Tamixa के साथ सीखें", te: "Tamixa తో నేర్చుకుందాం", kn: "Tamixa ಜೊತೆ ಕಲಿಯೋಣ", ml: "Tamixa-യോടൊപ്പം പഠിക്കാം" }),
  categoryPovStories: () => "Kadhaiyodu Vilayaadu",
  categorySeriesStories: () => "Neethi Kadhaikal",
  categoriesTab: () => pick("Categories", { ta: "வகைகள்", hi: "श्रेणियाँ", te: "వర్గాలు", kn: "ವರ್ಗಗಳು", ml: "വിഭാഗങ്ങൾ" }),
  libraryCategoriesPrompt: () => pick("Which story world shall we visit today?", { ta: "இன்று எந்தக் கதை உலகத்துக்குப் போகலாம்?", hi: "आज किस कहानी की दुनिया में चलें?", te: "ఈ రోజు ఏ కథా లోకానికి వెళ్దాం?", kn: "ಇಂದು ಯಾವ ಕಥಾ ಲೋಕಕ್ಕೆ ಹೋಗೋಣ?", ml: "ഇന്ന് ഏത് കഥാലോകത്തേക്ക് പോകാം?" }),
  libraryCategoryComingSoon: () => pick("Coming soon", { ta: "விரைவில்", hi: "जल्द आ रहा है", te: "త్వరలో", kn: "ಶೀಘ್ರದಲ್ಲೇ", ml: "ഉടൻ വരുന്നു" }),
  libraryCategoryStoryCount: (n: number) =>
    pick(n === 1 ? "1 story" : `${n} stories`, { ta: `${n} கதைகள்`, hi: `${n} कहानियाँ`, te: `${n} కథలు`, kn: `${n} ಕಥೆಗಳು`, ml: `${n} കഥകൾ` }),
};

/** mobile `AppearanceStrings` */
export const AppearanceStrings = {
  appearance: () => pick("Appearance", { ta: "தோற்றம்", hi: "रूप-रंग", te: "రూపం", kn: "ನೋಟ", ml: "രൂപഭാവം" }),
  dark: () => pick("Dark", { ta: "இருண்ட", hi: "डार्क", te: "డార్క్", kn: "ಡಾರ್ಕ್", ml: "ഡാർക്ക്" }),
  darkHint: () => pick("Plum and rose gold, cosy for bedtime", { ta: "இரவுக்கு இதமான கத்தரி நிறமும் ரோஜாத் தங்கமும்", hi: "रात के लिए आरामदायक बैंगनी और रोज़ गोल्ड", te: "రాత్రికి హాయిగా ప్లమ్ మరియు రోజ్ గోల్డ్", kn: "ರಾತ್ರಿಗೆ ಹಿತವಾದ ಪ್ಲಮ್ ಮತ್ತು ರೋಸ್ ಗೋಲ್ಡ್", ml: "രാത്രിക്ക് സുഖകരമായ പ്ലം നിറവും റോസ് ഗോൾഡും" }),
  light: () => pick("Light", { ta: "ஒளிர்", hi: "लाइट", te: "లైట్", kn: "ಲೈಟ್", ml: "ലൈറ്റ്" }),
  lightHint: () => pick("Bright and clear for daytime", { ta: "பகலுக்குப் பிரகாசமாக, தெளிவாக", hi: "दिन के लिए उजला और साफ़", te: "పగటిపూట కోసం ప్రకాశవంతంగా, స్పష్టంగా", kn: "ಹಗಲಿಗೆ ಪ್ರಕಾಶಮಾನ ಮತ್ತು ಸ್ಪಷ್ಟ", ml: "പകലിനായി തെളിച്ചവും വ്യക്തവും" }),
  modern: () => pick("Modern", { ta: "நவீனம்", hi: "आधुनिक", te: "ఆధునికం", kn: "ಆಧುನಿಕ", ml: "ആധുനികം" }),
  modernHint: () => pick("Pastel sky", { ta: "வண்ண வானம்", hi: "हल्का आसमानी", te: "లేత ఆకాశం", kn: "ತಿಳಿ ಬಣ್ಣದ ಆಕಾಶ", ml: "പാസ്റ്റൽ ആകാശം" }),
  ancient: () => pick("Ancient", { ta: "பாரம்பரியம்", hi: "प्राचीन", te: "ప్రాచీనం", kn: "ಪ್ರಾಚೀನ", ml: "പുരാതനം" }),
  ancientHint: () => pick("Tamil heritage", { ta: "தமிழ் மரபு", hi: "तमिल विरासत", te: "తమిళ వారసత్వం", kn: "ತಮಿಳು ಪರಂಪರೆ", ml: "തമിഴ് പൈതൃകം" }),
  selected: () => pick("Selected", { ta: "தேர்ந்தெடுக்கப்பட்டது", hi: "चुना गया", te: "ఎంచుకోబడింది", kn: "ಆಯ್ಕೆ ಮಾಡಲಾಗಿದೆ", ml: "തിരഞ്ഞെടുത്തു" }),
};

/** Labels from other mobile string objects used by the Profile / All games screens. */
export const OtherStrings = {
  myCreations: () => pick("My Creations", { ta: "என் படைப்புகள்", hi: "मेरी रचनाएँ", te: "నా తయారీలు", kn: "ನನ್ನ ರಚನೆಗಳು", ml: "എന്റെ സൃഷ്ടികൾ" }),
  myDiscoveries: () => pick("My Discoveries", { ta: "என் கண்டுபிடிப்புகள்", hi: "मेरी खोजें", te: "నా ఆవిష్కరణలు", kn: "ನನ್ನ ಅನ್ವೇಷಣೆಗಳು", ml: "എന്റെ കണ്ടെത്തലുകൾ" }),
};

/** All-games hub copy (mobile `PuzzleStrings`, `MemoryMatchStrings`, `TangramStrings`, `RhymeCatcherStrings`, `UiStrings`). */
export const GameStrings = {
  levelsCount: (n: number) => pick(`${n} levels`, { ta: `${n} நிலைகள்`, hi: `${n} स्तर`, te: `${n} స్థాయిలు`, kn: `${n} ಹಂತಗಳು`, ml: `${n} ലെവലുകൾ` }),
  play: () => pick("Play", { ta: "விளையாடு", hi: "खेलो", te: "ఆడు", kn: "ಆಡು", ml: "കളിക്കൂ" }),
  levelsCompleted: (done: number, total: number) =>
    pick(`${done} of ${total} levels completed!`, { ta: `${total} இல் ${done} நிலைகள் முடிந்தன!`, hi: `${total} में से ${done} स्तर पूरे!`, te: `${total} లో ${done} స్థాయిలు పూర్తయ్యాయి!`, kn: `${total} ರಲ್ಲಿ ${done} ಹಂತಗಳು ಮುಗಿದಿವೆ!`, ml: `${total} ൽ ${done} ലെവലുകൾ പൂർത്തിയായി!` }),
  abacusSubtitle: () => pick("Think Fast. Move Beads. Master Maths!", { ta: "வேகமாக யோசி. மணிகளை நகர்த்து. கணக்கில் வல்லவர் ஆகு!", hi: "तेज़ सोचो। मनके चलाओ। गणित में माहिर बनो!", te: "వేగంగా ఆలోచించు. పూసలు కదుపు. లెక్కల్లో మేటి అవ్వు!", kn: "ವೇಗವಾಗಿ ಯೋಚಿಸು. ಮಣಿಗಳನ್ನು ಸರಿಸು. ಗಣಿತವನ್ನು ಗೆಲ್ಲು!", ml: "വേഗം ചിന്തിക്കൂ. മുത്തുകൾ നീക്കൂ. കണക്കിൽ മിടുക്കരാകൂ!" }),
  abacusDescription: () => pick("Learn the Soroban and solve every question by moving its beads: 20 levels and 4 game modes.", { ta: "சொரோபானைக் கற்று, அதன் மணிகளை நகர்த்தி ஒவ்வொரு கேள்வியையும் தீர்: 20 நிலைகளும் 4 விளையாட்டு முறைகளும்.", hi: "सोरोबान सीखो और हर सवाल उसके मनके चलाकर हल करो: 20 लेवल और 4 खेल मोड।", te: "సొరొబాన్ నేర్చుకుని, దాని పూసలు కదిపి ప్రతి ప్రశ్నకూ జవాబు కనుక్కో: 20 స్థాయిలు, 4 ఆట రకాలు.", kn: "ಸೊರೊಬಾನ್ ಕಲಿ ಮತ್ತು ಅದರ ಮಣಿಗಳನ್ನು ಸರಿಸಿ ಪ್ರತಿ ಪ್ರಶ್ನೆಯನ್ನೂ ಬಿಡಿಸು: 20 ಲೆವೆಲ್‌ಗಳು ಮತ್ತು 4 ಆಟದ ವಿಧಗಳು.", ml: "സൊറോബാൻ പഠിച്ച്, മുത്തുകൾ നീക്കി ഓരോ ചോദ്യവും ചെയ്യൂ: 20 ലെവലുകളും 4 ഗെയിം രീതികളും." }),
  memoryTitle: () => pick("Memory Match", { ta: "நினைவுப் பொருத்தம்", hi: "मेमोरी मैच", te: "జ్ఞాపక జోడీ", kn: "ನೆನಪಿನ ಜೋಡಿ", ml: "ഓർമ്മ ജോടി" }),
  memorySubtitle: () => pick("Flip, remember, and match!", { ta: "திருப்பு, நினைவில் வை, பொருத்து!", hi: "पलटो, याद रखो, मिलाओ!", te: "తిప్పు, గుర్తుంచుకో, జత చేయి!", kn: "ತಿರುಗಿಸು, ನೆನಪಿಡು, ಜೋಡಿಸು!", ml: "മറിക്കൂ, ഓർക്കൂ, ജോടിയാക്കൂ!" }),
  memoryDescription: () => pick("Find matching picture cards, collect stars, and train your memory!", { ta: "ஒரே மாதிரியான படங்களைக் கண்டுபிடி, நட்சத்திரங்களைச் சேகரி, நினைவாற்றலை வளர்!", hi: "एक जैसी तस्वीरें ढूँढो, सितारे जमा करो और याददाश्त बढ़ाओ!", te: "ఒకేలాంటి బొమ్మలను కనుగొను, నక్షత్రాలు సేకరించు, జ్ఞాపకశక్తిని పెంచుకో!", kn: "ಒಂದೇ ರೀತಿಯ ಚಿತ್ರಗಳನ್ನು ಹುಡುಕು, ನಕ್ಷತ್ರಗಳನ್ನು ಸಂಗ್ರಹಿಸು, ನೆನಪನ್ನು ಬೆಳೆಸು!", ml: "ഒരുപോലുള്ള ചിത്രങ്ങൾ കണ്ടെത്തൂ, നക്ഷത്രങ്ങൾ നേടൂ, ഓർമ്മ വളർത്തൂ!" }),
  tangramTitle: () => pick("Tangram", { ta: "டேங்க்ராம்", hi: "टैनग्राम", te: "టాంగ్రామ్", kn: "ಟ್ಯಾಂಗ್ರಾಮ್", ml: "ടാൻഗ്രാം" }),
  tangramSubtitle: () => pick("Build shapes with 7 pieces!", { ta: "வடிவங்களை உருவாக்கு!", hi: "आकृतियाँ बनाओ!", te: "ఆకారాలు చేయి!", kn: "ಆಕಾರಗಳನ್ನು ಮಾಡು!", ml: "രൂപങ്ങൾ ഉണ്ടാക്കൂ!" }),
  tangramDescription: () => pick("Fill the shape with all 7 pieces!", { ta: "7 துண்டுகளால் வடிவத்தை நிரப்பு!", hi: "7 टुकड़ों से आकृति भरो!", te: "7 ముక్కలతో ఆకారాన్ని నింపు!", kn: "7 ತುಂಡುಗಳಿಂದ ಆಕಾರವನ್ನು ತುಂಬು!", ml: "7 കഷണങ്ങൾ കൊണ്ട് രൂപം നിറയ്ക്കൂ!" }),
  rhymeTitle: () => pick("Rhymes Catcher", { ta: "ரைம்ஸ் கேட்சர்", hi: "राइम्स कैचर", te: "రైమ్స్ క్యాచర్", kn: "ರೈಮ್ಸ್ ಕ್ಯಾಚರ್", ml: "റൈംസ് ക്യാച്ചർ" }),
  rhymeSubtitle: () => pick("Listen. Sing. Catch the Missing Words!", { ta: "கேள். பாடு. விடுபட்ட சொற்களைப் பிடி!", hi: "सुनो। गाओ। छूटे शब्द पकड़ो!", te: "విను. పాడు. తప్పిన పదాలను పట్టుకో!", kn: "ಕೇಳು. ಹಾಡು. ಬಿಟ್ಟ ಪದಗಳನ್ನು ಹಿಡಿ!", ml: "കേൾക്കൂ. പാടൂ. വിട്ടുപോയ വാക്കുകൾ പിടിക്കൂ!" }),
  rhymeDescription: () => pick("Sing along with your AI friend, catch missing words, and collect magical stars!", { ta: "உன் AI நண்பனுடன் சேர்ந்து பாடு, விடுபட்ட சொற்களைப் பிடி, மாய நட்சத்திரங்களைச் சேகரி!", hi: "अपने AI दोस्त के साथ गाओ, छूटे शब्द पकड़ो और जादुई सितारे जमा करो!", te: "నీ AI స్నేహితుడితో కలిసి పాడు, తప్పిన పదాలను పట్టుకో, మాయా నక్షత్రాలు సేకరించు!", kn: "ನಿನ್ನ AI ಗೆಳೆಯನ ಜೊತೆ ಹಾಡು, ಬಿಟ್ಟ ಪದಗಳನ್ನು ಹಿಡಿ, ಮಾಯಾ ನಕ್ಷತ್ರಗಳನ್ನು ಸಂಗ್ರಹಿಸು!", ml: "നിന്റെ AI കൂട്ടുകാരനൊപ്പം പാടൂ, വിട്ടുപോയ വാക്കുകൾ പിടിക്കൂ, മാന്ത്രിക നക്ഷത്രങ്ങൾ നേടൂ!" }),
  /** Mobile `WordDetectiveStrings` only has English and Tamil (Tamil when the app language is Tamil). */
  wordDetectiveTitle: () => "Word Detective · சொல் வேட்டை",
  wordDetectiveSubtitle: () => (getLanguage() === "ta" ? "கண்டுபிடி. திறந்து பார். கற்றுக்கொள்!" : "Find it. Reveal it. Learn it!"),
  wordDetectiveDescription: () =>
    getLanguage() === "ta"
      ? "குட்டி சொல் துப்பறிவாளர் ஆகு! மறைந்திருக்கும் சொற்களைக் கண்டுபிடி, மாயப் படங்களைத் திறந்து பார், அவற்றின் பெயர்களைக் கேட்டு, புதிய சொற்களின் உலகைச் சுற்றிப் பார்!"
      : "Become a little word detective! Discover hidden words, unlock magical pictures, hear their names and explore a world of new words.",
};
