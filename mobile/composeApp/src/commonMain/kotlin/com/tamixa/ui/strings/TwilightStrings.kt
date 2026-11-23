package com.tamixa.ui.strings

/** Twilight (Open World) home, bottom bar and the Open World coming-soon screen. */
object TwilightStrings {
    private fun t(ta: String, en: String, hi: String? = null, te: String? = null, kn: String? = null, ml: String? = null) =
        Strings.pick(en, ta, hi, te, kn, ml)

    fun tagline() = t("கதை · கல்வி · ஆட்டம் · வளர்ச்சி", "Stories · Learn · Play · Grow", hi = "कहानी · सीखो · खेलो · बढ़ो", te = "కథలు · నేర్చుకో · ఆడు · ఎదుగు", kn = "ಕಥೆ · ಕಲಿ · ಆಡು · ಬೆಳೆ", ml = "കഥ · പഠിക്കൂ · കളിക്കൂ · വളരൂ")
    fun openWorldBadge() = t("Tamixa திறந்த உலகம்", "Tamixa Open World", hi = "Tamixa खुली दुनिया", te = "Tamixa ఓపెన్ వరల్డ్", kn = "Tamixa ತೆರೆದ ಜಗತ್ತು", ml = "Tamixa തുറന്ന ലോകം")

    // Quick tiles
    fun stories() = t("கதைகள்", "Stories", hi = "कहानियाँ", te = "కథలు", kn = "ಕಥೆಗಳು", ml = "കഥകൾ")
    fun play() = t("விளையாடு", "Play", hi = "खेलो", te = "ఆడు", kn = "ಆಡು", ml = "കളിക്കൂ")
    fun learn() = t("கற்போம்", "Learn", hi = "सीखो", te = "నేర్చుకో", kn = "ಕಲಿ", ml = "പഠിക്കൂ")
    fun quizzes() = t("வினா", "Quizzes", hi = "क्विज़", te = "క్విజ్‌లు", kn = "ರಸಪ್ರಶ್ನೆ", ml = "ക്വിസ്")
    fun audio() = t("பாடல்கள்", "Audio", hi = "ऑडियो", te = "ఆడియో", kn = "ಆಡಿಯೋ", ml = "ഓഡിയോ")
    fun progress() = t("முன்னேற்றம்", "Progress", hi = "प्रगति", te = "పురోగతి", kn = "ಪ್ರಗತಿ", ml = "പുരോഗതി")
    fun more() = t("மேலும்", "More", hi = "और", te = "మరిన్ని", kn = "ಇನ್ನಷ್ಟು", ml = "കൂടുതൽ")

    // Sections
    fun continueJourney() = t("பயணத்தைத் தொடரு", "Continue Your Journey", hi = "अपनी यात्रा जारी रखो", te = "నీ ప్రయాణం కొనసాగించు", kn = "ನಿನ್ನ ಪ್ರಯಾಣ ಮುಂದುವರಿಸು", ml = "യാത്ര തുടരൂ")
    fun featured() = t("சிறப்புக் கற்றல் அனுபவங்கள்", "Featured Learning Experiences", hi = "खास सीखने के अनुभव", te = "ప్రత్యేక అభ్యాస అనుభవాలు", kn = "ವಿಶೇಷ ಕಲಿಕಾ ಅನುಭವಗಳು", ml = "പ്രത്യേക പഠന അനുഭവങ്ങൾ")
    fun moralStories() = t("நீதிக் கதைகள்", "Moral Stories", hi = "नीति कथाएँ", te = "నీతి కథలు", kn = "ನೀತಿ ಕಥೆಗಳು", ml = "ഗുണപാഠ കഥകൾ")
    fun listen() = t("கேள்", "Listen", hi = "सुनो", te = "విను", kn = "ಕೇಳು", ml = "കേൾക്കൂ")
    fun exploreByTheme() =t("தலைப்பு வாரியாக ஆராய்", "Explore by Theme", hi = "विषय से खोजो", te = "అంశాల వారీగా అన్వేషించు", kn = "ವಿಷಯವಾರು ಅನ್ವೇಷಿಸು", ml = "വിഷയമനുസരിച്ച് കണ്ടെത്തൂ")
    fun themeHeritage() = t("தமிழ் மரபு", "Tamil Heritage", hi = "तमिल विरासत", te = "తమిళ వారసత్వం", kn = "ತಮಿಳು ಪರಂಪರೆ", ml = "തമിഴ് പൈതൃകം")
    fun themeFolktales() = t("நாட்டுப்புறக் கதைகள்", "Folktales", hi = "लोककथाएँ", te = "జానపద కథలు", kn = "ಜಾನಪದ ಕಥೆಗಳು", ml = "നാടോടിക്കഥകൾ")
    fun themeLifeSkills() = t("வாழ்க்கைத் திறன்கள்", "Life Skills", hi = "जीवन कौशल", te = "జీవన నైపుణ్యాలు", kn = "ಜೀವನ ಕೌಶಲಗಳು", ml = "ജീവിത നൈപുണ്യങ്ങൾ")
    fun themeGames() = t("விளையாட்டும் புதிரும்", "Games & Puzzles", hi = "खेल और पहेलियाँ", te = "ఆటలు & పజిల్స్", kn = "ಆಟಗಳು & ಒಗಟುಗಳು", ml = "കളികളും പസിലുകളും")
    fun themeActivities() = t("செயல்பாடுகள்", "Activities", hi = "गतिविधियाँ", te = "కార్యకలాపాలు", kn = "ಚಟುವಟಿಕೆಗಳು", ml = "പ്രവർത്തനങ്ങൾ")
    fun playTheStory() = t("கதையோடு விளையாடு", "Play the Story", hi = "कहानी खेलो", te = "కథతో ఆడు", kn = "ಕಥೆಯೊಂದಿಗೆ ಆಡು", ml = "കഥയോടൊപ്പം കളിക്കൂ")
    /** Home section heading for the Play the Story row. */
    fun storyArena() = t("கதைக்களம்", "Story Arena", hi = "कहानी मंच", te = "కథా వేదిక", kn = "ಕಥಾ ವೇದಿಕೆ", ml = "കഥാവേദി")
    fun rhymes() = t("பாடல்கள்", "Rhymes", hi = "कविताएँ", te = "పాటలు", kn = "ಪದ್ಯಗಳು", ml = "പാട്ടുകൾ")
    fun learnWithTamixa() = t("Tamixa உடன் கற்போம்", "Learn with Tamixa", hi = "Tamixa के साथ सीखो", te = "Tamixa తో నేర్చుకో", kn = "Tamixa ಜೊತೆ ಕಲಿ", ml = "Tamixa-യോടൊപ്പം പഠിക്കൂ")
    fun thirukkural() = t("திருக்குறள்", "Thirukkural", hi = "तिरुक्कुरल", te = "తిరుక్కురళ్", kn = "ತಿರುಕ್ಕುರಳ್", ml = "തിരുക്കുറൾ")
    fun interactive() = t("ஊடாடும்", "Interactive", hi = "इंटरैक्टिव", te = "ఇంటరాక్టివ్", kn = "ಸಂವಾದಾತ್ಮಕ", ml = "ഇന്ററാക്ടീവ്")
    fun music() = t("இசை", "Music", hi = "संगीत", te = "సంగీతం", kn = "ಸಂಗೀತ", ml = "സംഗീതം")
    fun lifeSkill() = t("வாழ்க்கைத் திறன்", "Life Skill", hi = "जीवन कौशल", te = "జీవన నైపుణ్యం", kn = "ಜೀವನ ಕೌಶಲ", ml = "ജീവിത നൈപുണ്യം")
    fun wisdom() = t("அறம்", "Wisdom", hi = "ज्ञान", te = "జ్ఞానం", kn = "ಜ್ಞಾನ", ml = "ജ്ഞാനം")

    // Bottom bar
    fun navExplore() = t("ஆராய்", "Explore", hi = "खोजो", te = "అన్వేషణ", kn = "ಅನ್ವೇಷಣೆ", ml = "കണ്ടെത്തൂ")
    fun navTamixaAi() = t("Tamixa AI", "Tamixa AI")

    // Tamixa AI chooser (centre star)
    fun aiChooserTitle() = t("Tamixa AI உடன் என்ன செய்வோம்?", "What shall we do with Tamixa AI?", hi = "Tamixa AI के साथ क्या करें?", te = "Tamixa AI తో ఏం చేద్దాం?", kn = "Tamixa AI ಜೊತೆ ಏನು ಮಾಡೋಣ?", ml = "Tamixa AI-യോടൊപ്പം എന്ത് ചെയ്യാം?")
    fun aiMakeStory() = t("கதை உருவாக்கு", "Make a story", hi = "कहानी बनाओ", te = "కథ తయారు చేయి", kn = "ಕಥೆ ರಚಿಸು", ml = "കഥ ഉണ്ടാക്കൂ")
    fun navLibrary() = t("நூலகம்", "Library", hi = "पुस्तकालय", te = "గ్రంథాలయం", kn = "ಗ್ರಂಥಾಲಯ", ml = "ലൈബ്രറി")

    // Open World coming soon
    fun comingSoonTitle() = t("விரைவில் வருகிறது!", "Coming soon!", hi = "जल्द आ रहा है!", te = "త్వరలో వస్తోంది!", kn = "ಶೀಘ್ರದಲ್ಲೇ ಬರುತ್ತಿದೆ!", ml = "ഉടൻ വരുന്നു!")
    fun comingSoonBody() = t(
        "முல்லைக் காடு, பழைய கோயில்கள், அருவிகள் — Tamixa உடன் தமிழ் உலகைச் சுற்றிப் பார்க்கும் பெரிய சாகசம் தயாராகிக்கொண்டிருக்கிறது.",
        "Forests, old temples and waterfalls — a big adventure through the Tamil world with Tamixa is being built.",
        hi = "जंगल, पुराने मंदिर और झरने — Tamixa के साथ तमिल दुनिया की बड़ी यात्रा तैयार हो रही है।",
        te = "అడవులు, పాత ఆలయాలు, జలపాతాలు — Tamixa తో తమిళ ప్రపంచంలో పెద్ద సాహసం తయారవుతోంది.",
        kn = "ಕಾಡುಗಳು, ಹಳೆಯ ದೇವಾಲಯಗಳು, ಜಲಪಾತಗಳು — Tamixa ಜೊತೆ ತಮಿಳು ಜಗತ್ತಿನ ದೊಡ್ಡ ಸಾಹಸ ಸಿದ್ಧವಾಗುತ್ತಿದೆ.",
        ml = "കാടുകൾ, പഴയ ക്ഷേത്രങ്ങൾ, വെള്ളച്ചാട്ടങ്ങൾ — Tamixa-യോടൊപ്പം തമിഴ് ലോകത്തിലൂടെയുള്ള വലിയ സാഹസം ഒരുങ്ങുന്നു.",
    )
    fun meanwhile() = t("இப்போது கதை விளையாடு", "Play a story now", hi = "तब तक कहानी खेलो", te = "అప్పటివరకు కథతో ఆడు", kn = "ಅಲ್ಲಿಯವರೆಗೆ ಕಥೆಯೊಂದಿಗೆ ಆಡು", ml = "അതുവരെ ഒരു കഥ കളിക്കൂ")
    fun back() = t("பின் செல்", "Back", hi = "वापस", te = "వెనక్కి", kn = "ಹಿಂದೆ", ml = "തിരികെ")

    // Open World demo content (shown until the Godot game reports real progress).
    fun missionTitle() = t("முல்லைப் பகுதியை ஆராய்", "Explore Mullai Region", hi = "मुल्लै क्षेत्र खोजो", te = "ముల్లై ప్రాంతాన్ని అన్వేషించు", kn = "ಮುಲ್ಲೈ ಪ್ರದೇಶ ಅನ್ವೇಷಿಸು", ml = "മുല്ലൈ പ്രദേശം കണ്ടെത്തൂ")
    fun missionHint() = t("பழைய கோயிலைக் கண்டுபிடி", "Find the ancient shrine", hi = "पुराना मंदिर ढूँढो", te = "పాత ఆలయాన్ని కనుగొను", kn = "ಹಳೆಯ ದೇವಾಲಯ ಹುಡುಕು", ml = "പഴയ ക്ഷേത്രം കണ്ടെത്തൂ")
    fun level(n: Int) = t("நிலை $n", "Lv. $n", hi = "स्तर $n", te = "స్థాయి $n", kn = "ಹಂತ $n", ml = "ലെവൽ $n")
    fun openWorldTitle() = t("Tamixa திறந்த உலகம்", "Tamixa Open World", hi = "Tamixa खुली दुनिया", te = "Tamixa ఓపెన్ వరల్డ్", kn = "Tamixa ತೆರೆದ ಜಗತ್ತು", ml = "Tamixa തുറന്ന ലോകം")
    fun minutes(n: Int) = t("$n நிமி", "$n min", hi = "$n मिनट", te = "$n ని", kn = "$n ನಿಮಿ", ml = "$n മിനി")

    // Featured learning experiences
    fun cholaKing() = t("சோழ மன்னனின் பயணம்", "The Chola King's Journey", hi = "चोल राजा की यात्रा", te = "చోళ రాజు ప్రయాణం", kn = "ಚೋಳ ರಾಜನ ಪಯಣ", ml = "ചോള രാജാവിന്റെ യാത്ര")
    fun cleverElephant() = t("புத்திசாலி யானை", "The Clever Elephant", hi = "चतुर हाथी", te = "తెలివైన ఏనుగు", kn = "ಜಾಣ ಆನೆ", ml = "ബുദ്ധിമാനായ ആന")
    fun solarSystem() = t("நம் சூரியக் குடும்பம்", "Our Solar System", hi = "हमारा सौरमंडल", te = "మన సౌర వ్యవస్థ", kn = "ನಮ್ಮ ಸೌರವ್ಯೂಹ", ml = "നമ്മുടെ സൗരയൂഥം")
    fun magicBook() = t("மாயப் புத்தகம்", "The Magic Book", hi = "जादुई किताब", te = "మాయా పుస్తకం", kn = "ಮಾಯಾ ಪುಸ್ತಕ", ml = "മാന്ത്രിക പുസ്തകം")
    fun tagHistory() = t("வரலாறு", "History", hi = "इतिहास", te = "చరిత్ర", kn = "ಇತಿಹಾಸ", ml = "ചരിത്രം")
    fun tagNature() = t("இயற்கை", "Nature", hi = "प्रकृति", te = "ప్రకృతి", kn = "ಪ್ರಕೃತಿ", ml = "പ്രകൃതി")
    fun tagScience() = t("அறிவியல்", "Science", hi = "विज्ञान", te = "విజ్ఞానం", kn = "ವಿಜ್ಞಾನ", ml = "ശാസ്ത്രം")
    fun themeNature() = t("இயற்கையும் சூழலும்", "Nature & Environment", hi = "प्रकृति और पर्यावरण", te = "ప్రకృతి & పర్యావరణం", kn = "ಪ್ರಕೃತಿ & ಪರಿಸರ", ml = "പ്രകൃതിയും പരിസ്ഥിതിയും")
    fun themeScience() = t("அறிவியலும் விண்வெளியும்", "Science & Space", hi = "विज्ञान और अंतरिक्ष", te = "విజ్ఞానం & అంతరిక్షం", kn = "ವಿಜ್ಞಾನ & ಬಾಹ್ಯಾಕಾಶ", ml = "ശാസ്ത്രവും ബഹിരാകാശവും")

    // Home book (one spread per category)
    fun bookEducation() = t("கல்வி", "Learning", hi = "शिक्षा", te = "విద్య", kn = "ಶಿಕ್ಷಣ", ml = "പഠനം")
    fun bookEducationSub() = t("விளையாடிக் கற்போம்!", "Let's learn by playing!")
    fun bookEducationAction() = t("கற்போம்", "Learn", hi = "सीखो", te = "నేర్చుకో", kn = "ಕಲಿ", ml = "പഠിക്കൂ")
    fun bookKnowledge() = t("பொது அறிவு", "General Knowledge", hi = "सामान्य ज्ञान", te = "సాధారణ జ్ఞానం", kn = "ಸಾಮಾನ್ಯ ಜ್ಞಾನ", ml = "പൊതുവിജ്ഞാനം")
    fun bookKnowledgeSub() = t("உலகத்தை அறிந்து கொள்வோம்!", "Let's get to know the world!")
    fun bookKnowledgeAction() = t("ஆராயலாம்", "Explore")
    fun bookStories() = t("கதைகள்", "Stories", hi = "कहानियाँ", te = "కథలు", kn = "ಕಥೆಗಳು", ml = "കഥകൾ")
    fun bookStoriesSub() = t("கதைகளின் உலகில் பயணிப்போம்!", "Let's travel into the world of stories!")
    fun bookStoriesAction() = t("கதைகள் கேட்கலாம்", "Listen to stories")
    fun bookPlay() = t("கதையோடு விளையாடு", "Play the Story")
    fun bookPlaySub() = t("கதைக்குள் சென்று விளையாடலாம்!", "Step into the story and play!")
    fun bookPlayAction() = t("விளையாடலாம்", "Let's play")
    fun bookQuiz() = t("வினா", "Quiz", hi = "क्विज़", te = "క్విజ్", kn = "ರಸಪ್ರಶ್ನೆ", ml = "ക്വിസ്")
    fun bookQuizSub() = t("யோசித்து விடை சொல்வோம்!", "Think and answer!")
    fun bookQuizAction() = t("விடை சொல்லலாம்", "Answer now")
    fun bookSongs() = t("பாடல்கள்", "Songs", hi = "गाने", te = "పాటలు", kn = "ಹಾಡುಗಳು", ml = "പാട്ടുകൾ")
    fun bookSongsSub() = t("பாடி மகிழ்வோம்!", "Let's sing and have fun!")
    fun bookSongsAction() = t("கேட்கலாம்", "Listen")
}
