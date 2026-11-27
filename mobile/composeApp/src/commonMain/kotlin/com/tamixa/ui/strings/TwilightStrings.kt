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

    // Ocean Breeze home (2026-11-23)
    fun hello(name: String?) = if (name.isNullOrBlank()) t("வணக்கம்!", "Hello!", hi = "नमस्ते!", te = "నమస్తే!", kn = "ನಮಸ್ಕಾರ!", ml = "നമസ്കാരം!") else t("வணக்கம், $name", "Hello, $name", hi = "नमस्ते, $name", te = "నమస్తే, $name", kn = "ನಮಸ್ಕಾರ, $name", ml = "നമസ്കാരം, $name")
    fun heroQuestion() = t("இன்று ஒரு புதிய கதை கேட்போமா?", "Shall we hear a new story today?", hi = "आज एक नई कहानी सुनें?", te = "ఈ రోజు ఒక కొత్త కథ విందామా?", kn = "ಇಂದು ಒಂದು ಹೊಸ ಕಥೆ ಕೇಳೋಣವೇ?", ml = "ഇന്ന് ഒരു പുതിയ കഥ കേൾക്കാമോ?")
    fun searchHint() = t("கதைகள், பாடங்கள் தேடு…", "Search stories and lessons…", hi = "कहानियाँ, पाठ खोजो…", te = "కథలు, పాఠాలు వెతుకు…", kn = "ಕಥೆಗಳು, ಪಾಠಗಳನ್ನು ಹುಡುಕು…", ml = "കഥകൾ, പാഠങ്ങൾ തിരയൂ…")
    fun featuredStories() = t("கதைக்களம்", "Featured Stories", hi = "खास कहानियाँ", te = "ప్రత్యేక కథలు", kn = "ವಿಶೇಷ ಕಥೆಗಳು", ml = "പ്രത്യേക കഥകൾ")
    fun generalKnowledge() = t("பொது அறிவு", "General Knowledge", hi = "सामान्य ज्ञान", te = "సాధారణ జ్ఞానం", kn = "ಸಾಮಾನ್ಯ ಜ್ಞಾನ", ml = "പൊതുവിജ്ഞാനം")
    fun starJourney() = t("இன்றைய நட்சத்திரப் பயணம்", "Today's Star Journey", hi = "आज की तारा यात्रा", te = "ఈ రోజు నక్షత్ర ప్రయాణం", kn = "ಇಂದಿನ ನಕ್ಷತ್ರ ಪಯಣ", ml = "ഇന്നത്തെ നക്ഷത്രയാത്ര")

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
    /** Bottom-bar centre button (no visible label; read by TalkBack). */
    fun contextLens() = t("கேள்வி லென்ஸ்", "Context Lens")
    /** Bottom-bar centre Family button (no visible label; read by TalkBack). */
    fun family() = t("குடும்பம்", "Family")
    fun familyComingSoon() = t("குடும்பத்துடன் சேர்ந்து கற்கும் புதிய பகுதி விரைவில் வருகிறது!", "A new space to learn together as a family is coming soon!")

    // Tamixa AI chooser (centre star)
    fun aiChooserTitle() = t("Tamixa AI உடன் என்ன செய்வோம்?", "What shall we do with Tamixa AI?", hi = "Tamixa AI के साथ क्या करें?", te = "Tamixa AI తో ఏం చేద్దాం?", kn = "Tamixa AI ಜೊತೆ ಏನು ಮಾಡೋಣ?", ml = "Tamixa AI-യോടൊപ്പം എന്ത് ചെയ്യാം?")
    fun aiMakeStory() = t("கதை உருவாக்கு", "Make a story", hi = "कहानी बनाओ", te = "కథ తయారు చేయి", kn = "ಕಥೆ ರಚಿಸು", ml = "കഥ ഉണ്ടാക്കൂ")
    /** Bottom-bar tab: opens கதைக்களம் (the category grid வகைகள் was removed, 2026-11-27). */
    fun navLibrary() = t("கதைக்களம்", "Story Arena", hi = "कहानी मंच", te = "కథా వేదిక", kn = "ಕಥಾ ವೇದಿಕೆ", ml = "കഥാവേദി")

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

    // Marutham home (2026-11-25, matching the website home)
    fun maruthamTitleTop() = t("ஒரு உலகத்துக்குள் நுழை,", "Enter a World,")
    fun maruthamTitleGold() = t("அனுபவித்து வாழ்", "Live the Experience")
    fun maruthamIntro() = t(
        "மருதத்துக்குள் நுழைந்து, அதன் மக்களைச் சந்தித்து, உண்மையான சவால்களை ஆராய்ந்து, நல்ல முடிவுகள் எடு.",
        "Step into Marutham, meet its people, explore real challenges, and make meaningful decisions.",
    )
    fun maruthamSignName() = t("மருதம்", "Marutham")
    fun maruthamSignSub() = t("எல்லா வயலுக்கும் தண்ணீர்", "Water for Every Field")
    fun enterWorld() = t("உலகத்துக்குள் நுழை", "Enter World")
    fun cardImmersive() = t("மூழ்கும் அனுபவம்", "Immersive Experience")
    fun cardImmersiveText() = t("அழகான, ஊடாடும் அனுபவங்களோடு மருதத்துக்குள் நுழை.", "Step inside Marutham through rich, interactive experiences.")
    fun cardStories() = t("கதைக்களம்", "Story Arena")
    fun storyArenaSub() = t("கதையை எப்படி ரசிக்க வேண்டும்? தேர்ந்தெடு!", "Pick how you want to enjoy a story!")
    fun storyArenaPlaySub() = t("படிவம் நிரப்பு, போன் செய்… கதையில் நீயே செய்து பார்!", "Fill a form, make a call… try it yourself in the story!")
    fun cardStoriesText() = t("மருத மக்களின் குரல்கள், பார்வைகள், வாழ்க்கை அனுபவங்களைக் கேள்.", "Hear real voices, diverse viewpoints, and lived experiences from the people of Marutham.")
    fun cardLens() = t("கேள்வி லென்ஸ்", "Context Lens")
    fun cardLensText() = t("\"ஏன்\" என்று ஆழமாகத் தேடு: தரவு, வரலாறு, உலக அறிவு.", "Dig deeper into the \"why\": explore data, history, systems, and real-world context.")
    fun cardFamily() = t("குடும்ப வட்டம்", "Family Circle")
    fun cardFamilyText() = t("தலைமுறைகள் சேர்ந்து ஆராய்ந்து, பேசி, கற்போம்.", "Explore, discuss, and learn together across generations.")

    // Emerald Heritage home (2026-11-25)
    fun heritageGreeting(name: String?) = if (name.isNullOrBlank()) t("வணக்கம்!", "Vanakkam!") else t("வணக்கம், $name!", "Vanakkam, $name!")
    fun streakDays(days: Int) = t("$days நாள்", "$days days")
    fun todaysAdventure() = t("இன்றைய சாகசம்", "Today's Adventure")
    fun heritageHeroFallback() = t("காவிரியின் பயணம்", "The River of Kaveri")
    fun continueLabel() = t("தொடரு", "Continue")
    fun percentDone(p: Int) = t("$p% முடிந்தது", "$p% done")
    fun cardStoriesSub() = t("ஒரு கதை, பல பார்வைகள்", "One story, many eyes")
    fun cardFamilySub() = t("குடும்பத்துடன் கதைகள்", "Stories together")
    fun tagNew() = t("புதிது", "NEW")
    fun tagSoon() = t("விரைவில்", "SOON")

    // My Family hub (2026-11-25)
    fun myFamily() = t("என் குடும்பம்", "My Family")
    fun myFamilySub() = t("குடும்பத்துடன் சேர்ந்து கதைகள் உருவாக்கு, கேள், விளையாடு", "Create, listen and play stories together")
    fun familyVoice() = t("குரல் உருவாக்கம்", "Voice Creation")
    fun familyVoiceSub() = t("உங்கள் குரலில் கதைகள்", "Stories in your voice")
    fun familyAvatar() = t("அவதார் உருவாக்கம்", "Avatar Creation")
    fun familyAvatarSub() = t("உங்கள் கதாபாத்திரம்", "Your own character")
    fun familyMoralSub() = t("நல்ல பாடம் சொல்லும் கதைகள்", "Stories with a lesson")
    fun familyPlaySub() = t("கதையின் பாத்திரமாகு", "Become a character")
    fun familyComingTitle() = t("விரைவில்", "Coming Soon")
    fun familyComingSub() = t("புதிய குடும்ப அம்சம் விரைவில் வருகிறது", "A new family feature is on its way")

    // ---------- Family Circle (private family graph; relationships worked out by the server) ----------
    fun fcCreateTitle() = t("உன் குடும்ப வட்டத்தைத் தொடங்கு", "Start your Family Circle")
    fun fcCreateHint() = t("அப்பா, அம்மா, தாத்தா, சித்தப்பா… யாரைச் சேர்த்தாலும், உறவு முறையை Tamixa தானே கண்டுபிடிக்கும்.", "Add your father, mother, grandparents, uncles… Tamixa works out how everyone is related.")
    fun fcCircleName() = t("வட்டத்தின் பெயர் (எ.கா. ராமன் குடும்பம்)", "Circle name (e.g. Raman family)")
    fun fcMyName() = t("உன் பெயர்", "Your name")
    fun fcName() = t("பெயர்", "Name")
    fun fcBirthYear() = t("பிறந்த ஆண்டு (விருப்பம்)", "Birth year (optional)")
    fun fcBirthYearWhy() = t("பெரியப்பாவா சித்தப்பாவா என்று தெரிய பிறந்த ஆண்டு உதவும்.", "Birth years tell elder from younger (பெரியப்பா vs சித்தப்பா).")
    fun fcMale() = t("ஆண்", "Male")
    fun fcFemale() = t("பெண்", "Female")
    fun fcCreate() = t("தொடங்கு", "Start")
    fun fcAddRelative() = t("உறவினரைச் சேர்", "Add relative")
    fun fcRelativeOf() = t("யாருக்கு?", "Relative of")
    fun fcRelationIs() = t("இவர் அவருக்கு…", "This person is their…")
    fun fcDeceased() = t("மறைந்தவர்", "Passed away")
    fun fcSave() = t("சேமி", "Save")
    fun fcCancel() = t("ரத்து", "Cancel")
    fun fcEdit() = t("மாற்று", "Edit")
    fun fcRemove() = t("நீக்கு", "Remove")
    fun fcRemoveConfirm(name: String) = t("$name-ஐ வட்டத்திலிருந்து நீக்கவா?", "Remove $name from the circle?")
    fun fcViewAs() = t("இவர் பார்வையில் பார்", "See as this person")
    fun fcViewingAs(name: String) = t("$name பார்வையில்", "As seen by $name")
    fun fcBackToMe() = t("என் பார்வைக்குத் திரும்பு", "Back to my view")
    fun fcNotConnected() = t("உறவு இன்னும் இணையவில்லை", "Not connected yet")
    fun fcMembers(count: Int) = t("$count பேர்", if (count == 1) "1 person" else "$count people")
    fun fcLoadFailed() = t("குடும்ப வட்டத்தைத் திறக்க முடியவில்லை.", "Couldn't open the Family Circle.")
    fun fcRetry() = t("மீண்டும் முயற்சி", "Try again")
    fun fcSaveFailed() = t("சேமிக்க முடியவில்லை. மீண்டும் முயற்சி செய்.", "Couldn't save. Please try again.")
    fun fcRelation(code: String) = when (code) {
        "FATHER" -> t("அப்பா", "Father"); "MOTHER" -> t("அம்மா", "Mother")
        "SON" -> t("மகன்", "Son"); "DAUGHTER" -> t("மகள்", "Daughter")
        "HUSBAND" -> t("கணவர்", "Husband"); "WIFE" -> t("மனைவி", "Wife")
        "BROTHER" -> t("சகோதரன்", "Brother"); "SISTER" -> t("சகோதரி", "Sister")
        else -> code
    }
}
